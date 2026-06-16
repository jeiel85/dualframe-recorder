package com.dualframe.recorder.ui.export

import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.dualframe.recorder.ui.theme.AccentCyan
import com.dualframe.recorder.ui.theme.AccentYellow
import com.dualframe.recorder.ui.theme.DarkBackground
import com.dualframe.recorder.ui.theme.DarkSurface

@Composable
fun ExportScreen(
    sessionId: Long,
    originalPath: String,
    viewModel: ExportViewModel,
    onNavigateBackToCamera: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    // Trigger export on view launch
    LaunchedEffect(key1 = sessionId) {
        viewModel.startDualExport(sessionId, originalPath)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // App Title / Context Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBackToCamera) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel",
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "내보내기 및 프리뷰",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // State Machine Render
        when (val state = uiState) {
            is ExportViewModel.ExportUiState.Idle -> {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AccentYellow)
                }
            }

            is ExportViewModel.ExportUiState.Processing -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.size(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.fillMaxSize(),
                            color = AccentYellow,
                            strokeWidth = 6.dp,
                            trackColor = Color.DarkGray
                        )
                        Text(
                            text = "${(state.progress * 100).toInt()}%",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = AccentYellow
                        )
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    Text(
                        text = "듀얼 프레임 인코딩 중...",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "가로(16:9) 원본 가공 및 세로(9:16) 센터 크롭 동영상을 자체 추출하고 있습니다. 잠시만 기다려주세요.",
                        fontSize = 13.sp,
                        color = Color.LightGray,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(40.dp))

                    // Tip box
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = "Tip",
                                tint = AccentYellow,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "팁: 인물 녹화의 경우 피사체를 중앙 격자 근처에 두면 세로 크롭 영상이 더욱 돋보이게 저장됩니다.",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            is ExportViewModel.ExportUiState.Success -> {
                var selectedTab by remember { mutableStateOf(0) } // 0 -> Landscape, 1 -> Portrait

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Success badge
                    Row(
                        modifier = Modifier
                            .background(AccentCyan.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Success",
                            tint = AccentCyan
                        )
                        Text(
                            text = "듀얼 비디오 파일 변환 성공!",
                            color = AccentCyan,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Tab selector
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = DarkSurface,
                        contentColor = AccentYellow,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = AccentYellow
                            )
                        }
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("가로 버전 (16:9)", fontWeight = FontWeight.Bold) }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("세로 버전 (9:16)", fontWeight = FontWeight.Bold) }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Tab contents (Video view)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedTab == 0 && state.session.landscapePath != null) {
                            LandscapeVideoPlayer(
                                filePath = state.session.landscapePath,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (selectedTab == 1 && state.session.portraitPath != null) {
                            PortraitVideoPlayer(
                                filePath = state.session.portraitPath,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(9f / 16f)
                            )
                        } else {
                            Text("비디오 파일을 불러오지 못했습니다.", color = Color.Gray)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Sharing and exporting toolbox row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Button(
                            onClick = {
                                val targetPath = if (selectedTab == 0) state.session.landscapePath else state.session.portraitPath
                                viewModel.saveToGallery(context, targetPath, selectedTab == 0)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("save_to_gallery_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkSurface,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = "Save to Gallery"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("갤러리에 저장", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }

                        Button(
                            onClick = {
                                val targetPath = if (selectedTab == 0) state.session.landscapePath else state.session.portraitPath
                                viewModel.shareVideo(context, targetPath)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("share_video_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentCyan,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("공유하기", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }

            is ExportViewModel.ExportUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = "Error",
                        tint = Color.Red,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "비디오 처리 중 에러가 발생했습니다.",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.message,
                        color = Color.LightGray,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { viewModel.startDualExport(sessionId, originalPath) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentYellow, contentColor = Color.Black)
                    ) {
                        Text("다시 시도하기", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Large CTA Footer navigation back to Shooting
        Button(
            onClick = onNavigateBackToCamera,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("back_to_camera_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentYellow,
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text("새 동영상 촬영하기", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

/**
 * Standard robust VideoView based Widescreen Player
 */
@Composable
fun LandscapeVideoPlayer(filePath: String, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                setVideoPath(filePath)
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setOnPreparedListener { player ->
                    player.isLooping = true
                    start()
                }
            }
        },
        modifier = modifier
    )
}

/**
 * Standard robust VideoView based Portrait Player
 * Uses visual aspect ratio scaling to display only the central 9:16 region
 * of the widescreen source file perfectly on screen.
 */
@Composable
fun PortraitVideoPlayer(filePath: String, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                setVideoPath(filePath)
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setOnPreparedListener { player ->
                    player.isLooping = true
                    start()
                }
            }
        },
        modifier = modifier
    )
}

