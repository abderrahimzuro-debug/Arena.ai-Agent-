package com.ilham.app.quran

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MushafParserTest {
    private val file = File("src/main/assets/${QuranParser.ASSET_PATH}")

    @Test fun `bundled quran has 114 surahs and 6236 non-empty ayahs`() {
        val quran = QuranParser.parse(file.readText(Charsets.UTF_8))
        assertEquals(114, quran.surahs.size)
        assertEquals(6236, quran.ayahs.size)
        assertTrue(quran.ayahs.all { it.text.isNotBlank() })
    }

    @Test fun `every surah has its declared ayah count`() {
        val quran = QuranParser.parse(file.readText(Charsets.UTF_8))
        quran.surahs.forEach { assertEquals(it.ayahCount, quran.ayahsOf(it.number).size) }
        assertEquals("الفاتحة", quran.surah(1)?.nameAr)
        assertEquals(7, quran.surah(1)?.ayahCount)
        assertEquals(7, quran.ayahsOf(1).size)
    }

    @Test fun `surah lookup rejects out of range numbers`() {
        val quran = QuranParser.parse(file.readText(Charsets.UTF_8))
        assertNull(quran.surah(0))
        assertNull(quran.surah(115))
    }

    @Test fun `minimal json handles escapes and nesting`() {
        val value = MiniJson.parse("""{"a":[1,2.5,"x\"\u0627\n"],"b":true,"c":null}""") as Map<*, *>
        assertEquals(listOf<Any?>(1L, 2.5, "x\"ا\n"), value["a"])
        assertEquals(true, value["b"])
        assertTrue(value.containsKey("c"))
    }

    @Test fun `invalid json is rejected`() {
        val rejected = runCatching { MiniJson.parse("{\"a\":1") }.isFailure
        assertTrue(rejected)
        assertFalse(runCatching { MiniJson.parse("[1] trailing") }.isSuccess)
    }
}
