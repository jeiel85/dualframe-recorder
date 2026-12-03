package com.dualframe.recorder.domain

import java.io.File
import java.io.IOException

/**
 * 원본 하나를 가로·세로 출력 파일 여러 개로 써 낸다. 전부 성공하거나, 하나라도 실패하면 이미 쓴 파일과
 * 잘린 파일까지 모두 지운 뒤 예외를 다시 던진다(반쪽 결과가 남지 않게).
 */
object DualOutputWriter {

    /** 파일 시스템 메타데이터·Room 등 다른 쓰기를 위해 남겨 둘 여유 공간. */
    const val SPACE_MARGIN_BYTES: Long = 50L * 1024 * 1024

    class InsufficientStorageException(val requiredBytes: Long, val availableBytes: Long) :
        IOException("저장 공간이 부족합니다(필요 ${requiredBytes / MB}MB, 남은 공간 ${availableBytes / MB}MB).")

    fun requiredBytes(sourceBytes: Long, outputCount: Int): Long =
        sourceBytes * outputCount + SPACE_MARGIN_BYTES

    /**
     * @param usableBytes 출력 폴더가 있는 볼륨의 남은 공간([File.getUsableSpace]).
     * @param onOutputWritten 출력 하나를 다 쓸 때마다 그 인덱스로 불린다(진행률 표시용).
     */
    suspend fun writeAll(
        source: File,
        destinations: List<File>,
        usableBytes: Long,
        copy: (File, File) -> Unit = ::copyFile,
        onOutputWritten: suspend (Int) -> Unit = {},
    ) {
        val required = requiredBytes(source.length(), destinations.size)
        if (usableBytes < required) throw InsufficientStorageException(required, usableBytes)

        try {
            destinations.forEachIndexed { index, destination ->
                copy(source, destination)
                onOutputWritten(index)
            }
        } catch (t: Throwable) {
            // 취소(CancellationException)를 포함해 어떤 이유로 끝나든 반쪽 결과를 지우고 그대로 다시 던진다.
            destinations.forEach { it.delete() }
            throw t
        }
    }

    fun copyFile(source: File, destination: File) {
        source.inputStream().use { input ->
            destination.outputStream().use { output ->
                input.copyTo(output, bufferSize = 1024 * 1024)
                output.flush()
                output.fd.sync()
            }
        }
    }

    private const val MB = 1024L * 1024L
}
