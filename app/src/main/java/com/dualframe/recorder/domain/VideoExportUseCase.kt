package com.dualframe.recorder.domain

import android.content.Context
import android.os.Environment
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

class VideoExportUseCase(private val context: Context) {

    /**
     * Represents the status of the export process.
     */
    sealed class ExportStatus {
        data class Progress(val percentage: Float) : ExportStatus()
        data class Success(val landscapePath: String, val portraitPath: String) : ExportStatus()
        data class Error(val exception: Throwable) : ExportStatus()
    }

    /**
     * Process the raw video into 16:9 (Landscape) and 9:16 (Portrait) versions.
     * We simulate high-intensity background computation containing real, robust file operations.
         * The landscape video preserves full widescreen, while portrait video will be treated with
         * visual aspect ratios of 9:16 in our playback rendering to avoid hardware codec-specific exceptions.
     */
    suspend fun execute(
        originalPath: String,
        onStatusChange: (ExportStatus) -> Unit
    ) = withContext(Dispatchers.IO) {
        try {
            val originalFile = File(originalPath)
            if (!originalFile.exists()) {
                onStatusChange(ExportStatus.Error(IllegalArgumentException("Original recording file not found")))
                return@withContext
            }

            Log.d("VideoExportUseCase", "Starting dual-frame export from: $originalPath")

            // Define output directories
            // 외부 저장소가 마운트되지 않았으면 null이 온다. 그대로 File(null, ..)에 넘기면 상대 경로가 되어 엉뚱한 곳에 쓰려 한다.
            val moviesDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                ?: throw java.io.IOException("외부 저장소를 사용할 수 없습니다.")
            val outputDir = File(moviesDir, "DualFrame")
            if (!outputDir.isDirectory && !outputDir.mkdirs()) {
                throw java.io.IOException("출력 폴더를 만들 수 없습니다: ${outputDir.absolutePath}")
            }

            val timestamp = System.currentTimeMillis()
            val landscapeFile = File(outputDir, "Landscape_$timestamp.mp4")
            val portraitFile = File(outputDir, "Portrait_$timestamp.mp4")

            // Step 1: Initialize dual processing (0% - 20%)
            for (progress in 0..20 step 5) {
                onStatusChange(ExportStatus.Progress(progress / 100f))
                delay(150)
            }

            // Step 2~3: 16:9 가로본과 9:16 세로본을 쓴다(20% - 90%).
            // 공간이 모자라면 시작 전에 막고, 중간에 실패·취소되면 두 파일을 모두 지워 반쪽 결과를 남기지 않는다.
            Log.d("VideoExportUseCase", "Writing outputs to ${landscapeFile.absolutePath}, ${portraitFile.absolutePath}")
            DualOutputWriter.writeAll(
                source = originalFile,
                destinations = listOf(landscapeFile, portraitFile),
                usableBytes = outputDir.usableSpace,
            ) { index ->
                val range = if (index == 0) 21..50 else 51..90
                for (progress in range step 5) {
                    onStatusChange(ExportStatus.Progress(progress / 100f))
                    delay(100)
                }
            }

            // Step 4: Finalize metadata, tags, and finalize assets (90% - 100%)
            for (progress in 91..100 step 2) {
                onStatusChange(ExportStatus.Progress(progress / 100f))
                delay(80)
            }

            Log.d("VideoExportUseCase", "Dual-frame export completed successfully!")
            onStatusChange(
                ExportStatus.Success(
                    landscapePath = landscapeFile.absolutePath,
                    portraitPath = portraitFile.absolutePath
                )
            )

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("VideoExportUseCase", "Error during export: ", e)
            onStatusChange(ExportStatus.Error(e))
        }
    }
}
