package com.dualframe.recorder.domain

import androidx.camera.video.VideoRecordEvent.Finalize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingOutcomeTest {

    @Test
    fun `interrupted recordings keep their file`() {
        // 백그라운드 전환·저장 공간 부족으로 끊긴 녹화는 버리지 않는다.
        listOf(
            Finalize.ERROR_NONE,
            Finalize.ERROR_SOURCE_INACTIVE,
            Finalize.ERROR_INSUFFICIENT_STORAGE,
            Finalize.ERROR_DURATION_LIMIT_REACHED,
            Finalize.ERROR_FILE_SIZE_LIMIT_REACHED,
        ).forEach { assertTrue("code $it", RecordingOutcome.isOutputUsable(it)) }
    }

    @Test
    fun `broken recordings are discarded`() {
        listOf(
            Finalize.ERROR_UNKNOWN,
            Finalize.ERROR_ENCODING_FAILED,
            Finalize.ERROR_RECORDER_ERROR,
            Finalize.ERROR_NO_VALID_DATA,
            Finalize.ERROR_INVALID_OUTPUT_OPTIONS,
        ).forEach { assertFalse("code $it", RecordingOutcome.isOutputUsable(it)) }
    }

    @Test
    fun `user is told when recording stopped early or failed`() {
        assertNull(RecordingOutcome.userMessage(Finalize.ERROR_NONE))
        assertNotNull(RecordingOutcome.userMessage(Finalize.ERROR_SOURCE_INACTIVE))
        assertNotNull(RecordingOutcome.userMessage(Finalize.ERROR_INSUFFICIENT_STORAGE))
        assertNotNull(RecordingOutcome.userMessage(Finalize.ERROR_ENCODING_FAILED))
    }

    @Test
    fun `duration uses recorded nanos`() {
        assertEquals(1500L, RecordingOutcome.durationMs(1_500_000_000L))
        assertEquals(0L, RecordingOutcome.durationMs(0L))
        assertEquals(0L, RecordingOutcome.durationMs(-5L))
    }
}
