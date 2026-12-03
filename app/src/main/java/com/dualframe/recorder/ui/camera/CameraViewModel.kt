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
import com.dualframe.recorder.domain.RecordingOutcome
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

    // 녹화 시작 실패·중단 같은 안내 문구(화면에서 한 번 보여 주고 consumeRecordingMessage로 지운다)
    private val _recordingMessage = MutableStateFlow<String?>(null)
    val recordingMessage: StateFlow<String?> = _recordingMessage.asStateFlow()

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
        activeRecording = try {
            recorderOutput.prepareRecording(context, fileOutputOptions)
                .withAudioEnabled()
                .start(ContextCompat.getMainExecutor(context)) { recordEvent ->
                    when (recordEvent) {
                        is VideoRecordEvent.Start -> {
                            _isRecording.value = true
                            _recordingDurationSeconds.value = 0
                            startTimer()
                        }
                        is VideoRecordEvent.Finalize -> onRecordingFinalized(recordEvent, outputFile)
                    }
                }
        } catch (e: RuntimeException) {
            // 마이크 권한이 회수됐거나(SecurityException) 이미 다른 녹화가 진행 중이면(IllegalStateException) 여기서 던진다.
            Log.e("CameraViewModel", "Failed to start recording", e)
            outputFile.delete()
            currentRecordingFile = null
            _recordingMessage.value = "녹화를 시작하지 못했습니다: ${e.message ?: e.javaClass.simpleName}"
            null
        }
    }

    private fun onRecordingFinalized(event: VideoRecordEvent.Finalize, outputFile: File) {
        _isRecording.value = false
        stopTimer()
        activeRecording = null
        currentRecordingFile = null

        val errorCode = event.error
        _recordingMessage.value = RecordingOutcome.userMessage(errorCode)
        // 백그라운드 전환(ERROR_SOURCE_INACTIVE)·저장 공간 부족 등으로 끊긴 녹화도 파일은 정상이라 세션으로 살린다.
        if (RecordingOutcome.isOutputUsable(errorCode) && outputFile.length() > 0L) {
            if (errorCode != VideoRecordEvent.Finalize.ERROR_NONE) {
                Log.w("CameraViewModel", "Recording interrupted (error $errorCode), keeping partial file", event.cause)
            }
            val durationMs = RecordingOutcome.durationMs(event.recordingStats.recordedDurationNanos)
            handleFinishedRecording(outputFile, durationMs)
        } else {
            Log.e("CameraViewModel", "Video recording error code: $errorCode", event.cause)
            // 쓰다 만 파일이 캐시에 남지 않게 지운다.
            outputFile.delete()
        }
    }

    fun onCameraBindFailed(e: Exception) {
        _recordingMessage.value = "카메라를 열지 못했습니다: ${e.message ?: e.javaClass.simpleName}"
    }

    fun consumeRecordingMessage() {
        _recordingMessage.value = null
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

    private fun handleFinishedRecording(file: File, recordedDurationMs: Long) {
        viewModelScope.launch {
            // 1초 단위 타이머 대신 CameraX가 잰 실제 녹화 길이를 쓴다. 값이 없으면 타이머 값으로 대신한다.
            val durationMs = if (recordedDurationMs > 0L) recordedDurationMs else _recordingDurationSeconds.value * 1000L
            val resolution = settingsRepository.getSavedResolution()
            val fps = settingsRepository.getSavedFps()

            val session = RecordingSession(
                title = "Session - " + System.currentTimeMillis().toString().takeLast(6),
                durationMs = durationMs,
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

