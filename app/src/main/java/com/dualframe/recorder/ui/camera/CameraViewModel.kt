package com.dualframe.recorder.ui.camera

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dualframe.recorder.data.AppDatabase
import com.dualframe.recorder.data.SessionRepository
import com.dualframe.recorder.data.SettingsRepository
import com.dualframe.recorder.domain.RecordingSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class CameraViewModel(
    private val sessionRepository: SessionRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingDurationSeconds = MutableStateFlow(0)
    val recordingDurationSeconds: StateFlow<Int> = _recordingDurationSeconds.asStateFlow()

    private val _isFlashOn = MutableStateFlow(false)
    val isFlashOn: StateFlow<Boolean> = _isFlashOn.asStateFlow()

    private val _lensFacing = MutableStateFlow(CameraSelector.DEFAULT_BACK_CAMERA)
    val lensFacing: StateFlow<CameraSelector> = _lensFacing.asStateFlow()

    private var activeRecording: Recording? = null
    private var timerJob: Job? = null
    private var currentRecordingFile: File? = null

    // For navigation after record completes
    private val _navigationTrigger = MutableStateFlow<Pair<Long, String>?>(null)
    val navigationTrigger: StateFlow<Pair<Long, String>?> = _navigationTrigger.asStateFlow()

    fun resetNavigationTrigger() {
        _navigationTrigger.value = null
    }

    fun flipCamera() {
        if (_isRecording.value) return // Disable flipping while tracking record
        _lensFacing.value = if (_lensFacing.value == CameraSelector.DEFAULT_BACK_CAMERA) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }
        _isFlashOn.value = false // Reset flash state
    }

    fun toggleFlash(cameraProvider: ProcessCameraProvider) {
        _isFlashOn.value = !_isFlashOn.value
    }

    @SuppressLint("MissingPermission")
    fun startVideoRecording(context: Context, videoCapture: VideoCapture<Recorder>) {
        if (_isRecording.value) return

        val timestamp = System.currentTimeMillis()
        val outputFile = File(context.cacheDir, "Raw_Recording_$timestamp.mp4")
        currentRecordingFile = outputFile

        val fileOutputOptions = FileOutputOptions.Builder(outputFile).build()

        val recorderOutput = videoCapture.output
        activeRecording = recorderOutput.prepareRecording(context, fileOutputOptions)
            .withAudioEnabled()
            .start(ContextCompat.getMainExecutor(context)) { recordEvent ->
                when (recordEvent) {
                    is VideoRecordEvent.Start -> {
                        _isRecording.value = true
                        _recordingDurationSeconds.value = 0
                        startTimer()
                    }
                    is VideoRecordEvent.Finalize -> {
                        _isRecording.value = false
                        stopTimer()
                        if (!recordEvent.hasError()) {
                            Log.d("CameraViewModel", "Video saved successfully to Cache: ${outputFile.absolutePath}")
                            handleFinishedRecording(outputFile)
                        } else {
                            Log.e("CameraViewModel", "Video recording error code: ${recordEvent.error}")
                        }
                    }
                }
            }
    }

    fun stopVideoRecording() {
        activeRecording?.stop()
        activeRecording = null
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _recordingDurationSeconds.value += 1
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun handleFinishedRecording(file: File) {
        viewModelScope.launch {
            val durationMs = _recordingDurationSeconds.value * 1000L
            val resolution = settingsRepository.getSavedResolution()
            val fps = settingsRepository.getSavedFps()

            val session = RecordingSession(
                title = "Session - " + System.currentTimeMillis().toString().takeLast(6),
                durationMs = if (durationMs > 0) durationMs else 2000L, // Mock minimum fallback
                originalPath = file.absolutePath,
                landscapePath = null,
                portraitPath = null,
                resolution = resolution,
                fps = fps,
                isExported = false
            )

            val sessionId = sessionRepository.insert(session)
            Log.d("CameraViewModel", "Saved new session with id: $sessionId")
            _navigationTrigger.value = Pair(sessionId, file.absolutePath)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
        activeRecording?.close()
    }

    class Factory(
        private val context: Context
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val database = AppDatabase.getDatabase(context)
            val sessionRepo = SessionRepository(database.sessionDao())
            val settingsRepo = SettingsRepository(context)
            @Suppress("UNCHECKED_CAST")
            return CameraViewModel(sessionRepo, settingsRepo) as T
        }
    }
}

