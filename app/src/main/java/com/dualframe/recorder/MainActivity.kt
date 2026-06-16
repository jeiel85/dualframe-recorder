package com.dualframe.recorder

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.dualframe.recorder.data.SettingsRepository
import com.dualframe.recorder.ui.camera.CameraScreen
import com.dualframe.recorder.ui.camera.CameraViewModel
import com.dualframe.recorder.ui.export.ExportScreen
import com.dualframe.recorder.ui.export.ExportViewModel
import com.dualframe.recorder.ui.history.HistoryScreen
import com.dualframe.recorder.ui.history.HistoryViewModel
import com.dualframe.recorder.ui.navigation.Screen
import com.dualframe.recorder.ui.onboarding.OnboardingScreen
import com.dualframe.recorder.ui.settings.SettingsScreen
import com.dualframe.recorder.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                // Instantiate Repositories
                val settingsRepository = remember { SettingsRepository(applicationContext) }

                // Check initial permissions
                val initialHasPermissions = remember {
                    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                }

                // Router State
                var currentScreen by remember {
                    mutableStateOf<Screen>(
                        if (initialHasPermissions) Screen.Camera else Screen.Onboarding
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (val screen = currentScreen) {
                            is Screen.Onboarding -> {
                                OnboardingScreen(
                                    onPermissionsGranted = {
                                        currentScreen = Screen.Camera
                                    }
                                )
                            }

                            is Screen.Camera -> {
                                val cameraViewModel: CameraViewModel by viewModels {
                                    CameraViewModel.Factory(applicationContext)
                                }
                                CameraScreen(
                                    viewModel = cameraViewModel,
                                    onNavigateToHistory = {
                                        currentScreen = Screen.History
                                    },
                                    onNavigateToSettings = {
                                        currentScreen = Screen.Settings
                                    },
                                    onNavigateToExport = { sessionId, path ->
                                        currentScreen = Screen.Export(sessionId, path)
                                    }
                                )
                            }

                            is Screen.Export -> {
                                val exportViewModel: ExportViewModel by viewModels {
                                    ExportViewModel.Factory(applicationContext)
                                }
                                ExportScreen(
                                    sessionId = screen.sessionId,
                                    originalPath = screen.originalPath,
                                    viewModel = exportViewModel,
                                    onNavigateBackToCamera = {
                                        currentScreen = Screen.Camera
                                    }
                                )
                            }

                            is Screen.History -> {
                                val historyViewModel: HistoryViewModel by viewModels {
                                    HistoryViewModel.Factory(applicationContext)
                                }
                                HistoryScreen(
                                    viewModel = historyViewModel,
                                    onNavigateBackToCamera = {
                                        currentScreen = Screen.Camera
                                    }
                                )
                            }

                            is Screen.Settings -> {
                                SettingsScreen(
                                    settingsRepository = settingsRepository,
                                    onNavigateBackToCamera = {
                                        currentScreen = Screen.Camera
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

