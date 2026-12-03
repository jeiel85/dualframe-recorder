package com.dualframe.recorder.domain

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class DualOutputWriterTest {

    @get:Rule val tmp = TemporaryFolder()

    private fun source(bytes: Int = 4096): File =
        tmp.newFile("raw.mp4").apply { writeBytes(ByteArray(bytes) { (it % 251).toByte() }) }

    @Test
    fun `writes every output when space is enough`() = runTest {
        val src = source()
        val outs = listOf(File(tmp.root, "L.mp4"), File(tmp.root, "P.mp4"))
        val written = mutableListOf<Int>()

        DualOutputWriter.writeAll(src, outs, usableBytes = Long.MAX_VALUE) { written += it }

        assertEquals(listOf(0, 1), written)
        outs.forEach { assertArrayEquals(src.readBytes(), it.readBytes()) }
    }

    @Test
    fun `refuses to start and writes nothing when space is short`() = runTest {
        val src = source(1000)
        val outs = listOf(File(tmp.root, "L.mp4"), File(tmp.root, "P.mp4"))
        val required = DualOutputWriter.requiredBytes(1000, 2)

        try {
            DualOutputWriter.writeAll(src, outs, usableBytes = required - 1)
            fail("expected InsufficientStorageException")
        } catch (e: DualOutputWriter.InsufficientStorageException) {
            assertEquals(required, e.requiredBytes)
        }
        outs.forEach { assertFalse(it.exists()) }
    }

    @Test
    fun `second output failing removes the first output and the truncated second`() = runTest {
        val src = source()
        val landscape = File(tmp.root, "L.mp4")
        val portrait = File(tmp.root, "P.mp4")
        var calls = 0
        val failingCopy: (File, File) -> Unit = { s, d ->
            calls++
            if (calls == 2) {
                d.writeBytes(ByteArray(10)) // 디스크가 차서 잘린 파일
                throw IOException("ENOSPC")
            }
            DualOutputWriter.copyFile(s, d)
        }

        try {
            DualOutputWriter.writeAll(src, listOf(landscape, portrait), Long.MAX_VALUE, failingCopy)
            fail("expected IOException")
        } catch (e: IOException) {
            assertEquals("ENOSPC", e.message)
        }
        assertFalse("반쪽 결과(가로본)가 남으면 안 된다", landscape.exists())
        assertFalse("잘린 세로본이 남으면 안 된다", portrait.exists())
    }

    @Test
    fun `cancellation after first output also cleans up and rethrows`() = runTest {
        val src = source()
        val outs = listOf(File(tmp.root, "L.mp4"), File(tmp.root, "P.mp4"))

        try {
            DualOutputWriter.writeAll(src, outs, Long.MAX_VALUE) { throw CancellationException("left screen") }
            fail("expected CancellationException")
        } catch (e: CancellationException) {
            assertTrue(e.message!!.contains("left screen"))
        }
        outs.forEach { assertFalse(it.exists()) }
    }

    @Test
    fun `required bytes covers every copy plus margin`() {
        assertEquals(2 * 500L + DualOutputWriter.SPACE_MARGIN_BYTES, DualOutputWriter.requiredBytes(500, 2))
    }
}
