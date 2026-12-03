package com.dualframe.recorder.domain

import androidx.camera.video.VideoRecordEvent

/**
 * CameraX 녹화가 끝났을 때(Finalize) 결과 파일을 세션으로 살릴지 판단한다.
 *
 * CameraX 문서상 아래 오류는 녹화가 "중간에 끊긴" 경우라 그때까지의 파일은 정상적으로 닫혀 재생 가능하다.
 * - ERROR_SOURCE_INACTIVE: 앱이 백그라운드로 가거나 카메라가 닫혀 녹화가 끊김
 * - ERROR_INSUFFICIENT_STORAGE: 저장 공간이 바닥나 녹화가 멈춤
 * - ERROR_DURATION_LIMIT_REACHED / ERROR_FILE_SIZE_LIMIT_REACHED: 설정한 한도에 닿음
 * 그 밖의 오류(인코딩 실패, 유효 데이터 없음, 잘못된 출력 옵션 등)는 파일이 없거나 깨져 있으므로 버린다.
 */
object RecordingOutcome {

    fun isOutputUsable(errorCode: Int): Boolean = when (errorCode) {
        VideoRecordEvent.Finalize.ERROR_NONE,
        VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE,
        VideoRecordEvent.Finalize.ERROR_INSUFFICIENT_STORAGE,
        VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED,
        VideoRecordEvent.Finalize.ERROR_FILE_SIZE_LIMIT_REACHED -> true
        else -> false
    }

    /** 사용자에게 보여 줄 짧은 안내. 정상 종료면 null. */
    fun userMessage(errorCode: Int): String? = when (errorCode) {
        VideoRecordEvent.Finalize.ERROR_NONE,
        VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED,
        VideoRecordEvent.Finalize.ERROR_FILE_SIZE_LIMIT_REACHED -> null
        VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE ->
            "카메라가 중단되어 녹화를 멈췄습니다. 그때까지 촬영한 영상은 저장했습니다."
        VideoRecordEvent.Finalize.ERROR_INSUFFICIENT_STORAGE ->
            "저장 공간이 부족해 녹화를 멈췄습니다. 그때까지 촬영한 영상은 저장했습니다."
        VideoRecordEvent.Finalize.ERROR_NO_VALID_DATA ->
            "녹화된 데이터가 없습니다. 다시 촬영해 주세요."
        else -> "녹화에 실패했습니다(오류 코드 $errorCode). 다시 촬영해 주세요."
    }

    /** CameraX가 잰 실제 녹화 길이(ns)를 ms로 바꾼다. 음수는 0으로 본다. */
    fun durationMs(recordedDurationNanos: Long): Long =
        if (recordedDurationNanos <= 0L) 0L else recordedDurationNanos / 1_000_000L
}
