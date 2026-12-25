package com.ilham.app.hadith

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HadithParserTest {
    private val file = File("src/main/assets/${HadithParser.ASSET_PATH}")
    private val collection by lazy { HadithParser.parse(file.readText(Charsets.UTF_8)) }

    @Test fun `bundled file has 103 hadiths`() {
        assertEquals(103, collection.hadiths.size)
        assertEquals(103, collection.total)
    }

    @Test fun `book 15 has 57 and book 16 has 46`() {
        assertEquals(57, collection.ofBook(15).size)
        assertEquals(46, collection.ofBook(16).size)
    }

    @Test fun `every hadith has complete required text`() {
        assertTrue(collection.hadiths.all {
            it.arabic.isNotBlank() && it.english.isNotBlank() && it.narrator.isNotBlank() &&
                it.title.isNotBlank() && it.localNum.isNotBlank()
        })
    }

    @Test fun `only books 15 and 16 are present`() {
        assertTrue(collection.hadiths.all { it.bookNum == 15 || it.bookNum == 16 })
    }

    @Test fun `file missing hadiths is rejected`() {
        val short = """{"source":"x","sourceUrl":"u","attribution":"a","total":103,"books":[15,16],"hadiths":[]}"""
        assertTrue(runCatching { HadithParser.parse(short) }.isFailure)
    }
}
