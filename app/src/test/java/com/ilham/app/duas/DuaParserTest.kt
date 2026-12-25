package com.ilham.app.duas

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuaParserTest {
    private val file = File("src/main/assets/${DuaParser.ASSET_PATH}")
    private val collection by lazy { DuaParser.parse(file.readText(Charsets.UTF_8)) }

    @Test fun `bundled file has 7 segments`() {
        assertEquals(7, collection.segments.size)
    }

    @Test fun `bundled file has 36 categories, 170 titles and 367 duas`() {
        assertEquals(36, collection.categoryCount)
        assertEquals(170, collection.titleCount)
        assertEquals(367, collection.duaCount)
    }

    @Test fun `every dua has non-empty arabic, latin, translation and source`() {
        val duas = collection.segments.flatMap { s -> s.categories.flatMap { c -> c.titles.flatMap { it.duas } } }
        assertEquals(367, duas.size)
        assertTrue(duas.all { it.arabic.isNotBlank() && it.latin.isNotBlank() && it.translation.isNotBlank() && it.source.isNotBlank() })
    }

    @Test fun `every title has at least one dua`() {
        assertTrue(collection.segments.all { s -> s.categories.all { c -> c.titles.all { it.duas.isNotEmpty() } } })
    }

    @Test fun `segment and category ids are unique`() {
        assertEquals(7, collection.segments.map { it.id }.toSet().size)
        val categoryIds = collection.segments.flatMap { s -> s.categories.map { it.id } }
        assertEquals(categoryIds.size, categoryIds.toSet().size)
    }

    @Test fun `file missing a segment is rejected`() {
        val short = """{"segments":[{"segment_id":1,"segment_name":"A","categories":[]}]}"""
        assertTrue(runCatching { DuaParser.parse(short) }.isFailure)
    }
}
