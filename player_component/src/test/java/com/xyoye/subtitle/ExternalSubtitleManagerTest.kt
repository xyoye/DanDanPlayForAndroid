package com.xyoye.subtitle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * 外挂字幕解析与查找测试
 */
class ExternalSubtitleManagerTest {

    @get:Rule
    val folder = TemporaryFolder()

    /**
     * 验证序号不连续或重复时，每条字幕仍能显示。
     */
    @Test
    fun captionsAreKeptWhenNumbersSkipOrRepeat() {
        val manager = load(
            "video.srt",
            """
            2
            00:00:01,000 --> 00:00:02,000
            first

            3
            00:00:03,000 --> 00:00:04,000
            second

            3
            00:00:05,000 --> 00:00:06,000
            third

            7
            00:00:07,000 --> 00:00:08,000
            fourth

            """.trimIndent()
        )

        assertEquals("first", manager.textAt(1500))
        assertEquals("second", manager.textAt(3500))
        assertEquals("third", manager.textAt(5500))
        assertEquals("fourth", manager.textAt(7500))
    }

    /**
     * 验证文件末尾没有空行时，最后一条字幕仍能显示。
     */
    @Test
    fun lastCaptionIsKeptWithoutTrailingBlankLine() {
        val manager = load(
            "video.srt",
            """
            1
            00:00:01,000 --> 00:00:02,000
            first

            2
            00:00:03,000 --> 00:00:04,000
            last
            """.trimIndent()
        )

        assertEquals("first", manager.textAt(1500))
        assertEquals("last", manager.textAt(3500))
    }

    /**
     * 验证显示时间超过十秒的字幕，在结束时间前一直显示。
     */
    @Test
    fun longCaptionStaysUntilItsEnd() {
        val manager = load(
            "video.ass",
            """
            [Script Info]
            ScriptType: v4.00+

            [Events]
            Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
            Dialogue: 0,0:00:01.00,0:00:31.00,Default,,0,0,0,,long
            Dialogue: 0,0:00:20.00,0:00:22.00,Default,,0,0,0,,short
            Dialogue: 0,0:00:40.00,0:00:42.00,Default,,0,0,0,,last
            """.trimIndent()
        )

        assertEquals("", manager.textAt(500))
        assertEquals("long", manager.textAt(1000))
        assertEquals("long", manager.textAt(12000))
        assertEquals("long|short", manager.textAt(21000))
        assertEquals("long", manager.textAt(31000))
        assertEquals("", manager.textAt(32000))
        assertEquals("last", manager.textAt(41000))
        assertEquals("", manager.textAt(43000))
    }

    /**
     * 验证 ASS 文件头中的 Timer 不影响字幕时间，很多文件的值为 0。
     */
    @Test
    fun timerOfAssHeaderIsIgnored() {
        listOf("0.0000", "10.0000", "100.0000").forEach { timer ->
            val manager = load(
                "timer_$timer.ass",
                """
                [Script Info]
                ScriptType: v4.00+
                Timer: $timer

                [Events]
                Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
                Dialogue: 0,0:00:01.00,0:00:02.00,Default,,0,0,0,,first
                Dialogue: 0,0:00:03.00,0:00:04.00,Default,,0,0,0,,second
                """.trimIndent()
            )

            assertEquals(timer, "first", manager.textAt(1500))
            assertEquals(timer, "second", manager.textAt(3500))
        }
    }

    private fun load(fileName: String, content: String): ExternalSubtitleManager {
        val file = folder.newFile(fileName).apply { writeText(content) }
        return ExternalSubtitleManager().apply { assertTrue(loadSubtitle(file.absolutePath)) }
    }

    private fun ExternalSubtitleManager.textAt(position: Long): String {
        return getSubtitle(position)?.text.orEmpty()
            .map { it.text }
            .filter { it.isNotEmpty() }
            .joinToString("|")
    }
}
