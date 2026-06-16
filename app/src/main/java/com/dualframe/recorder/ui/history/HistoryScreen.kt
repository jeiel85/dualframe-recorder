package com.dualframe.recorder.ui.history

import android.text.format.DateFormat
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dualframe.recorder.domain.RecordingSession
import com.dualframe.recorder.ui.export.LandscapeVideoPlayer
import com.dualframe.recorder.ui.export.PortraitVideoPlayer
import com.dualframe.recorder.ui.theme.AccentCyan
import com.dualframe.recorder.ui.theme.AccentYellow
import com.dualframe.recorder.ui.theme.DarkBackground
import com.dualframe.recorder.ui.theme.DarkSurface
import com.dualframe.recorder.ui.theme.RecordingRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onNavigateBackToCamera: () -> Unit
) {
    val sessions by viewModel.sessions.collectAsState()

    // Player Modal Dialog State
    var activePlayerSession by remember { mutableStateOf<RecordingSession?>(null) }
    var activePlayerType by remember { mutableStateOf(0) } // 0 -> 16:9, 1 -> 9:16

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("촬영 세션 히스토리", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBackToCamera) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBackground),
                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
            )
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            if (sessions.isEmpty()) {
                // Empty state
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.VideoCameraBack,
                        contentDescription = "Empty History",
                        tint = AccentYellow.copy(alpha = 0.5f),
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "아직 촬영기록이 없습니다",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "카메라 촬영 화면에서 녹화 버튼을 눌러\n첫 번째 듀얼 프레임 동영상을 생성해보세요.",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                    Button(
                        onClick = onNavigateBackToCamera,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentYellow, contentColor = Color.Black)
                    ) {
                        Text("녹화하러 가기", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
                ) {
                    items(sessions, key = { it.id }) { session ->
                        HistoryCard(
                            session = session,
                            onPlayLandscape = {
                                activePlayerSession = session
                                activePlayerType = 0
                            },
                            onPlayPortrait = {
                                activePlayerSession = session
                                activePlayerType = 1
                            },
                            onDelete = { viewModel.deleteSession(session) }
                        )
                    }
                }
            }
        }
    }

    // Interactive Replay Dialog Overlay
    activePlayerSession?.let { session ->
        val filePath = if (activePlayerType == 0) session.landscapePath else session.portraitPath
        val displayTitle = if (activePlayerType == 0) "Widescreen 16:9" else "Vertical 9:16"

        AlertDialog(
            onDismissRequest = { activePlayerSession = null },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { activePlayerSession = null }) {
                    Text("닫기", color = AccentYellow, fontWeight = FontWeight.Bold)
                }
            },
            title = {
                Text(
                    text = "${session.title} - $displayTitle",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (filePath != null) {
                        if (activePlayerType == 0) {
                            LandscapeVideoPlayer(
                                filePath = filePath,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            PortraitVideoPlayer(
                                filePath = filePath,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(9f / 16f)
                            )
                        }
                    } else {
                        Text("동영상 내보내기가 완료되지 않았습니다.", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
fun HistoryCard(
    session: RecordingSession,
    onPlayLandscape: () -> Unit,
    onPlayPortrait: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_item_card_${session.id}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(AccentCyan.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = "Session Video",
                            tint = AccentCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = session.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatTimestamp(session.timestamp),
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Export Status Badge
                    if (session.isExported) {
                        Row(
                            modifier = Modifier
                                .background(AccentCyan.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(modifier = Modifier.size(6.dp).background(AccentCyan, RoundedCornerShape(3.dp)))
                            Text("EXPORTED", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AccentCyan)
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .background(Color.DarkGray, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(modifier = Modifier.size(6.dp).background(Color.Gray, RoundedCornerShape(3.dp)))
                            Text("RAW ONLY", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        }
                    }

                    IconButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = RecordingRed)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Spec Info Grid
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SpecInfo(label = "길이", value = "${session.durationMs / 1000}초")
                SpecInfo(label = "해상도", value = session.resolution)
                SpecInfo(label = "프레임레이트", value = "${session.fps} FPS")
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action triggers to play
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onPlayLandscape,
                    enabled = session.landscapePath != null,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkBackground,
                        contentColor = Color.White,
                        disabledContainerColor = Color.DarkGray,
                        disabledContentColor = Color.Gray
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Play Landscape")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("가로 (16:9)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onPlayPortrait,
                    enabled = session.portraitPath != null,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkBackground,
                        contentColor = AccentYellow,
                        disabledContainerColor = Color.DarkGray,
                        disabledContentColor = Color.Gray
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Play Portrait")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("세로 (9:16)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SpecInfo(label: String, value: String) {
    Column {
        Text(text = label, fontSize = 10.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

fun formatTimestamp(timestamp: Long): String {
    return DateFormat.format("yyyy-MM-dd HH:mm:ss", timestamp).toString()
}

