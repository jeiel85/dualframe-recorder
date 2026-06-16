package com.dualframe.recorder.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dualframe.recorder.data.SettingsRepository
import com.dualframe.recorder.ui.theme.AccentCyan
import com.dualframe.recorder.ui.theme.AccentYellow
import com.dualframe.recorder.ui.theme.DarkBackground
import com.dualframe.recorder.ui.theme.DarkSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsRepository: SettingsRepository,
    onNavigateBackToCamera: () -> Unit
) {
    val resolution by settingsRepository.resolution.collectAsStateWithLifecycle()
    val fps by settingsRepository.fps.collectAsStateWithLifecycle()
    val useWatermark by settingsRepository.useWatermark.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("카메라 환경 설정", fontWeight = FontWeight.Bold, color = Color.White) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // 1. Quality & Resolution
            Text(
                text = "레코딩 품질 사양",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AccentCyan
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Resolution Toggle
                    Column {
                        Text("동영상 촬영 해상도", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ResolutionButton(
                                text = "1080p (FHD)",
                                isSelected = resolution == "1080p",
                                modifier = Modifier.weight(1f),
                                onClick = { settingsRepository.setResolution("1080p") }
                            )

                            ResolutionButton(
                                text = "720p (HD)",
                                isSelected = resolution == "720p",
                                modifier = Modifier.weight(1f),
                                onClick = { settingsRepository.setResolution("720p") }
                            )
                        }
                    }

                    HorizontalDivider(color = Color.DarkGray, thickness = 0.5.dp)

                    // FPS Select
                    Column {
                        Text("녹화 프레임레이트 (FPS)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ResolutionButton(
                                text = "30 FPS",
                                isSelected = fps == 30,
                                modifier = Modifier.weight(1f),
                                onClick = { settingsRepository.setFps(30) }
                            )

                            ResolutionButton(
                                text = "60 FPS",
                                isSelected = fps == 60,
                                modifier = Modifier.weight(1f),
                                onClick = { settingsRepository.setFps(60) }
                            )
                        }
                    }
                }
            }

            // 2. Storage and paths information
            Text(
                text = "내보내기 및 미디어 관리",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AccentCyan
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = "Save path",
                            tint = AccentYellow,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("기본 갤러리 저장위치", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("영화 폴더 / DualFrame (Movies/DualFrame)", color = Color.LightGray, fontSize = 11.sp)
                        }
                    }

                    HorizontalDivider(color = Color.DarkGray, thickness = 0.5.dp)

                    // Watermark Toggle structure is ready as requested
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { settingsRepository.setWatermark(!useWatermark) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Watermark",
                                tint = AccentYellow,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("우하단 워터마크 표시", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("내보낸 영상 우하단에 브랜드 캡션 노출", color = Color.LightGray, fontSize = 11.sp)
                            }
                        }

                        Switch(
                            checked = useWatermark,
                            onCheckedChange = { settingsRepository.setWatermark(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = AccentYellow,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color.DarkGray
                            ),
                            modifier = Modifier.testTag("watermark_switch")
                        )
                    }
                }
            }

            // 3. Information details
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "DualFrame Recorder v1.0.0 (Beta)",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "모든 비디오 변환 가공인코딩 처리는 어떠한 클라우드 전송도 발생하지 않는 오프라인 온디바이스 독립형으로 안전하게 구동됩니다.",
                        color = Color.DarkGray,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ResolutionButton(
    text: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelected) AccentYellow else DarkBackground,
            contentColor = if (isSelected) Color.Black else Color.White
        ),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(text = text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

