package com.dualframe.recorder.ui.navigation

import java.io.Serializable

sealed class Screen : Serializable {
    object Onboarding : Screen()
    object Camera : Screen()
    data class Export(val sessionId: Long, val originalPath: String) : Screen()
    object History : Screen()
    object Settings : Screen()
}

