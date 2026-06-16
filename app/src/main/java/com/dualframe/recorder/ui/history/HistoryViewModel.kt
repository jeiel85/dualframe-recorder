package com.dualframe.recorder.ui.history

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dualframe.recorder.data.AppDatabase
import com.dualframe.recorder.data.SessionRepository
import com.dualframe.recorder.domain.RecordingSession
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class HistoryViewModel(
    private val sessionRepository: SessionRepository
) : ViewModel() {

    // Expose flows directly from Room
    val sessions: StateFlow<List<RecordingSession>> = sessionRepository.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun deleteSession(session: RecordingSession) {
        viewModelScope.launch {
            // Remove local temporary video files
            try {
                session.originalPath.let { File(it).delete() }
                session.landscapePath?.let { File(it).delete() }
                session.portraitPath?.let { File(it).delete() }
            } catch (e: Exception) {
                // Suppress deletion errors
            }
            sessionRepository.delete(session)
        }
    }

    class Factory(
        private val context: Context
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val database = AppDatabase.getDatabase(context)
            val sessionRepo = SessionRepository(database.sessionDao())
            @Suppress("UNCHECKED_CAST")
            return HistoryViewModel(sessionRepo) as T
        }
    }
}

