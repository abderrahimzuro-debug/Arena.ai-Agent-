package com.ilham.app.adhkar

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdhkarParserTest {
    private val file = File("src/main/assets/${AdhkarParser.ASSET_PATH}")
    private val collection by lazy { AdhkarParser.parse(file.readText(Charsets.UTF_8)) }

    @Test fun `bundled adhkar has 22 entries`() {
        assertEquals(22, collection.items.size)
    }

    @Test fun `every entry has non-blank arabic text`() {
        assertTrue(collection.items.all { !it.primaryArabic.isNullOrBlank() })
    }

    @Test fun `entries are grouped by time`() {
        val total = AdhkarTime.entries.sumOf { collection.ofTime(it).size }
        assertEquals(22, total)
        assertEquals(3, collection.ofTime(AdhkarTime.MORNING).size)
        assertEquals(1, collection.ofTime(AdhkarTime.EVENING).size)
        assertEquals(1, collection.ofTime(AdhkarTime.DAY).size)
        assertEquals(17, collection.ofTime(AdhkarTime.BOTH).size)
    }

    @Test fun `multi-part entry keeps its sections`() {
        val quls = collection.byId("quls")
        assertTrue(quls != null && quls.sections.size == 3)
        assertEquals(3, quls?.count)
    }

    @Test fun `weak hadith entries are not present`() {
        val excluded = setOf("81", "82", "84", "90")
        assertFalse(collection.items.any { it.book.toString() in excluded })
    }

    @Test fun `single-recitation entry has target one`() {
        val kursi = collection.byId("kursi")
        assertEquals(1, kursi?.count)
    }

    @Test fun `parser rejects a file with a wrong count`() {
        val short = """{"source":"x","skipped":[],"adhkar":[{"id":"a","book":1,"when":"both","title":"t","ar":"x","en":"e","virtue":"v","grade":"g","refs":[],"count":1}]}"""
        assertTrue(runCatching { AdhkarParser.parse(short) }.isFailure)
    }
}
