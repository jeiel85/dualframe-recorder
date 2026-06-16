package com.dualframe.recorder.ui.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dualframe.recorder.data.AppDatabase
import com.dualframe.recorder.data.SessionRepository
import com.dualframe.recorder.domain.RecordingSession
import com.dualframe.recorder.domain.VideoExportUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class ExportViewModel(
    private val sessionRepository: SessionRepository,
    private val exportUseCase: VideoExportUseCase
) : ViewModel() {

    sealed class ExportUiState {
        object Idle : ExportUiState()
        data class Processing(val progress: Float) : ExportUiState()
        data class Success(val session: RecordingSession) : ExportUiState()
        data class Error(val message: String) : ExportUiState()
    }

    private val _uiState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val uiState: StateFlow<ExportUiState> = _uiState.asStateFlow()

    private val _isSavingToGallery = MutableStateFlow(false)
    val isSavingToGallery: StateFlow<Boolean> = _isSavingToGallery.asStateFlow()

    fun startDualExport(sessionId: Long, originalPath: String) {
        viewModelScope.launch {
            _uiState.value = ExportUiState.Processing(0f)

            exportUseCase.execute(originalPath) { status ->
                when (status) {
                    is VideoExportUseCase.ExportStatus.Progress -> {
                        _uiState.value = ExportUiState.Processing(status.percentage)
                    }
                    is VideoExportUseCase.ExportStatus.Success -> {
                        saveExportPathsToDatabase(sessionId, status.landscapePath, status.portraitPath)
                    }
                    is VideoExportUseCase.ExportStatus.Error -> {
                        _uiState.value = ExportUiState.Error(status.exception.localizedMessage ?: "Export failed")
                    }
                }
            }
        }
    }

    private fun saveExportPathsToDatabase(sessionId: Long, landscapePath: String, portraitPath: String) {
        viewModelScope.launch {
            val exSession = sessionRepository.getSessionById(sessionId)
            if (exSession != null) {
                val updated = exSession.copy(
                    landscapePath = landscapePath,
                    portraitPath = portraitPath,
                    isExported = true
                )
                sessionRepository.update(updated)
                _uiState.value = ExportUiState.Success(updated)
            } else {
                _uiState.value = ExportUiState.Error("Session record not found in Database")
            }
        }
    }

    /**
     * Copy are file into Android public Gallery via MediaStore.
     */
    fun saveToGallery(context: Context, videoPath: String?, isLandscape: Boolean) {
        if (videoPath == null) return
        val file = File(videoPath)
        if (!file.exists()) return

        viewModelScope.launch {
            _isSavingToGallery.value = true
            try {
                val displayName = if (isLandscape) "DualFrame_Widescreen_${System.currentTimeMillis()}" else "DualFrame_Vertical_${System.currentTimeMillis()}"
                val contentValues = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, "$displayName.mp4")
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/DualFrame")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                }

                val resolver = context.contentResolver
                val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                val uri = resolver.insert(collection, contentValues)

                if (uri != null) {
                    resolver.openOutputStream(uri).use { outputStream ->
                        if (outputStream != null) {
                            FileInputStream(file).use { inputStream ->
                                inputStream.copyTo(outputStream)
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        contentValues.clear()
                        contentValues.put(MediaStore.Video.Media.IS_PENDING, 0)
                        resolver.update(uri, contentValues, null, null)
                    }

                    Toast.makeText(context, "갤러리에 저장 완료!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "용량이 부족하거나 미디어 저장소를 사용할 수 없습니다.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("ExportViewModel", "Saving to gallery error: ", e)
                Toast.makeText(context, "갤러리 저장 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                _isSavingToGallery.value = false
            }
        }
    }

    /**
     * Shares the video file utilizing FileProvider
     */
    fun shareVideo(context: Context, videoPath: String?) {
        if (videoPath == null) return
        val file = File(videoPath)
        if (!file.exists()) return

        try {
            val authority = "${context.packageName}.fileprovider"
            val uri: Uri = FileProvider.getUriForFile(context, authority, file)

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "비디오 공유하기"))
        } catch (e: Exception) {
            Log.e("ExportViewModel", "Sharing error: ", e)
            Toast.makeText(context, "공유 실패: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    class Factory(
        private val context: Context
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val database = AppDatabase.getDatabase(context)
            val sessionRepo = SessionRepository(database.sessionDao())
            val exportUseCase = VideoExportUseCase(context)
            @Suppress("UNCHECKED_CAST")
            return ExportViewModel(sessionRepo, exportUseCase) as T
        }
    }
}

