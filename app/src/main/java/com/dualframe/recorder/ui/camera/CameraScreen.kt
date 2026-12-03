package com.dualframe.recorder.ui.camera

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import android.util.Size
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.dualframe.recorder.ui.theme.AccentCyan
import com.dualframe.recorder.ui.theme.AccentYellow
import com.dualframe.recorder.ui.theme.RecordingRed

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToExport: (sessionId: Long, filePath: String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val isRecording by viewModel.isRecording.collectAsState()
    val recordingDuration by viewModel.recordingDurationSeconds.collectAsState()
    val isFlashOn by viewModel.isFlashOn.collectAsState()
    val lensFacing by viewModel.lensFacing.collectAsState()
    val navigationTrigger by viewModel.navigationTrigger.collectAsState()

    // CameraX instance holds
    val cameraProviderState = remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    // Init Camera provider
    LaunchedEffect(lensFacing) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            cameraProviderState.value = cameraProvider

            try {
                cameraProvider.unbindAll()

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val recorder = Recorder.Builder()
                    .build()
                val capture = VideoCapture.withOutput(recorder)
                videoCapture = capture

                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    lensFacing,
                    preview,
                    capture
                )

                // Flash toggle sync
                camera.cameraControl.enableTorch(isFlashOn)

            } catch (e: Exception) {
                // 다른 앱이 카메라를 쓰고 있거나 기기가 해당 렌즈·조합을 지원하지 않으면 여기로 온다.
                Log.e("CameraScreen", "Camera bind failed", e)
                videoCapture = null
                viewModel.onCameraBindFailed(e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // Toggle flash on state change
    LaunchedEffect(isFlashOn) {
        val provider = cameraProviderState.value
        if (provider != null) {
            try {
                // Find current camera and apply torch
                val camera = provider.bindToLifecycle(lifecycleOwner, lensFacing)
                camera.cameraControl.enableTorch(isFlashOn)
            } catch (e: Exception) {
                // Suppress bind errors
            }
        }
    }

    // 녹화 시작 실패·중단·카메라 연결 실패 안내
    val recordingMessage by viewModel.recordingMessage.collectAsState()
    LaunchedEffect(recordingMessage) {
        recordingMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.consumeRecordingMessage()
        }
    }

    // Capture navigation action complete
    LaunchedEffect(navigationTrigger) {
        navigationTrigger?.let { (id, path) ->
            onNavigateToExport(id, path)
            viewModel.resetNavigationTrigger()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 1. Camera View Preview Window
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Camera Overlay (16:9 Landscape Boundary and Center 9:16 Portrait Boundary)
        DualFrameOverlay(isRecording = isRecording)

        // 3. Top Action Instruments Appbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .windowInsetsPadding(WindowInsets.statusBars)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Flash Controller
            IconButton(
                onClick = { viewModel.toggleFlash(cameraProviderState.value ?: return@IconButton) },
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    .size(46.dp),
                colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
            ) {
                Icon(
                    imageVector = if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = "Flash Status",
                    tint = if (isFlashOn) AccentYellow else Color.White
                )
            }

            // Centralized Recording Active State Indicator
            if (isRecording) {
                Row(
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(RecordingRed, CircleShape)
                    )
                    Text(
                        text = "REC  " + formatDuration(recordingDuration),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("recording_duration_text")
                    )
                }
            } else {
                Text(
                    text = "DUAL FRAME",
                    color = AccentYellow,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            // Flip / Switch Camera
            IconButton(
                onClick = { viewModel.flipCamera() },
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    .size(46.dp),
                colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
            ) {
                Icon(
                    imageVector = Icons.Default.FlipCameraAndroid,
                    contentDescription = "Switch Camera"
                )
            }
        }

        // 4. Bottom Capture Operations Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // History Shortcut Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onNavigateToHistory() }
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = "History",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "기록",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Record Master Trigger Button
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                    .border(4.dp, Color.White, CircleShape)
                    .clip(CircleShape)
                    .clickable {
                        val capture = videoCapture
                        if (capture != null) {
                            if (isRecording) {
                                viewModel.stopVideoRecording()
                            } else {
                                viewModel.startVideoRecording(context, capture)
                            }
                        }
                    }
                    .testTag("record_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isRecording) 32.dp else 64.dp)
                        .background(RecordingRed, if (isRecording) RoundedCornerShape(8.dp) else CircleShape)
                )
            }

            // Core Settings Shortcut Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onNavigateToSettings() }
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "설정",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Beautiful Overlay Drawing demonstrating widescreen 16:9 boundaries
 * and the center cropped portrait 9:16 boundaries simultaneously.
 */
@Composable
fun DualFrameOverlay(isRecording: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val screenW = size.width
        val screenH = size.height

        // Calculate a 16:9 landscape box centered on the screen
        val landscapeW = screenW
        val landscapeH = screenW * 9f / 16f
        val landscapeTop = (screenH - landscapeH) / 2f
        val landscapeBottom = landscapeTop + landscapeH

        // Calculate a 9:16 portrait crop centered inside that 16:9 landscape box
        val portraitH = landscapeH
        val portraitW = landscapeH * 9f / 16f
        val portraitLeft = (screenW - portraitW) / 2f
        val portraitRight = portraitLeft + portraitW

        // 1. Draw solid dark mask on the outer non-16:9 space
        val rectTopMask = Rect(0f, 0f, screenW, landscapeTop)
        val rectBottomMask = Rect(0f, landscapeBottom, screenW, screenH)
        
        drawRect(
            color = Color.Black.copy(alpha = 0.70f),
            topLeft = Offset(rectTopMask.left, rectTopMask.top),
            size = androidx.compose.ui.geometry.Size(rectTopMask.width, rectTopMask.height)
        )
        drawRect(
            color = Color.Black.copy(alpha = 0.70f),
            topLeft = Offset(rectBottomMask.left, rectBottomMask.top),
            size = androidx.compose.ui.geometry.Size(rectBottomMask.width, rectBottomMask.height)
        )

        // 2. Draw 16:9 landscape boundaries (dashed Cyan line)
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
        drawRect(
            color = AccentCyan.copy(alpha = 0.85f),
            topLeft = Offset(0f, landscapeTop),
            size = androidx.compose.ui.geometry.Size(landscapeW, landscapeH),
            style = Stroke(width = 2.dp.toPx(), pathEffect = dashEffect)
        )

        // 3. Draw semi-transparent gray masks on elements outside the 9:16 portrait within 16:9
        drawRect(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(0f, landscapeTop),
            size = androidx.compose.ui.geometry.Size(portraitLeft, landscapeH)
        )
        drawRect(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(portraitRight, landscapeTop),
            size = androidx.compose.ui.geometry.Size(screenW - portraitRight, landscapeH)
        )

        // 4. Draw 9:16 portrait boundaries (glowing solid yellow/amber)
        drawRect(
            color = AccentYellow,
            topLeft = Offset(portraitLeft, landscapeTop),
            size = androidx.compose.ui.geometry.Size(portraitW, portraitH),
            style = Stroke(width = 2.dp.toPx())
        )

        // 5. Grid marks inside the active 9:16 area
        val thirdW = portraitW / 3f
        val thirdH = portraitH / 3f

        // Verticals in 9:16
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(portraitLeft + thirdW, landscapeTop),
            end = Offset(portraitLeft + thirdW, landscapeBottom),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(portraitLeft + thirdW * 2, landscapeTop),
            end = Offset(portraitLeft + thirdW * 2, landscapeBottom),
            strokeWidth = 1.dp.toPx()
        )

        // Horizontals in 9:16
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(portraitLeft, landscapeTop + thirdH),
            end = Offset(portraitRight, landscapeTop + thirdH),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(portraitLeft, landscapeTop + thirdH * 2),
            end = Offset(portraitRight, landscapeTop + thirdH * 2),
            strokeWidth = 1.dp.toPx()
        )
    }
}

fun formatDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", mins, secs)
}

