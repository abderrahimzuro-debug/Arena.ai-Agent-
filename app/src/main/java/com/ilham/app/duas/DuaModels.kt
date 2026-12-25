package com.ilham.app.duas

import com.ilham.app.quran.MiniJson

data class Dua(
    val id: Int,
    val arabic: String,
    val latin: String,
    val translation: String,
    val source: String,
    val benefits: String?,
)

data class DuaTitle(val id: Int, val name: String, val duas: List<Dua>)

data class DuaCategory(val id: Int, val name: String, val titles: List<DuaTitle>) {
    val duaCount: Int get() = titles.sumOf { it.duas.size }
}

data class DuaSegment(val id: Int, val name: String, val categories: List<DuaCategory>) {
    val duaCount: Int get() = categories.sumOf { it.duaCount }
}

data class DuaCollection(val segments: List<DuaSegment>) {
    val categoryCount: Int get() = segments.sumOf { it.categories.size }
    val titleCount: Int get() = segments.sumOf { seg -> seg.categories.sumOf { it.titles.size } }
    val duaCount: Int get() = segments.sumOf { it.duaCount }

    fun segment(id: Int): DuaSegment? = segments.firstOrNull { it.id == id }

    fun category(segmentId: Int, categoryId: Int): DuaCategory? =
        segment(segmentId)?.categories?.firstOrNull { it.id == categoryId }
}

/**
 * Parses the Hisnul Muslim duas file. Validates the expected structure (7 segments, 36 categories,
 * 170 titles, 367 duas), that every dua has Arabic text, and that segment/category ids are unique.
 * Dua ids and title ids are only unique within their parent: the source file reuses some values
 * across categories, and the file is kept verbatim.
 */
object DuaParser {
    const val ASSET_PATH = "duas/duas-adhkar-hisnul-muslim.json"
    const val EXPECTED_SEGMENTS = 7
    const val EXPECTED_CATEGORIES = 36
    const val EXPECTED_TITLES = 170
    const val EXPECTED_DUAS = 367

    fun parse(json: String): DuaCollection {
        val root = MiniJson.parse(json) as? Map<*, *> ?: error("Duas file root must be an object")
        val segments = (root["segments"] as? List<*> ?: error("Missing segments")).map { raw ->
            parseSegment(raw as? Map<*, *> ?: error("Invalid segment"))
        }
        val collection = DuaCollection(segments)
        validate(collection)
        return collection
    }

    private fun parseSegment(m: Map<*, *>): DuaSegment = DuaSegment(
        id = m.int("segment_id"),
        name = m.str("segment_name"),
        categories = (m["categories"] as? List<*> ?: error("Missing categories")).map { raw ->
            val c = raw as? Map<*, *> ?: error("Invalid category")
            DuaCategory(
                id = c.int("category_id"),
                name = c.str("category_name"),
                titles = (c["titles"] as? List<*> ?: error("Missing titles")).map { rawTitle ->
                    val t = rawTitle as? Map<*, *> ?: error("Invalid title")
                    DuaTitle(
                        id = t.int("title_id"),
                        name = t.str("title_name"),
                        duas = (t["duas"] as? List<*> ?: error("Missing duas")).map { rawDua ->
                            val d = rawDua as? Map<*, *> ?: error("Invalid dua")
                            Dua(
                                id = d.int("id"),
                                arabic = d.str("arabic"),
                                latin = d.str("latin"),
                                translation = d.str("translation"),
                                source = d.str("source"),
                                benefits = d["benefits"] as? String,
                            )
                        },
                    )
                },
            )
        },
    )

    private fun validate(collection: DuaCollection) {
        require(collection.segments.size == EXPECTED_SEGMENTS) { "Expected $EXPECTED_SEGMENTS segments" }
        require(collection.segments.map { it.id }.toSet().size == EXPECTED_SEGMENTS) { "Duplicate segment ids" }
        val categories = collection.segments.flatMap { it.categories }
        require(categories.size == EXPECTED_CATEGORIES) { "Expected $EXPECTED_CATEGORIES categories, found ${categories.size}" }
        require(categories.map { it.id }.toSet().size == categories.size) { "Duplicate category ids" }
        require(collection.titleCount == EXPECTED_TITLES) { "Expected $EXPECTED_TITLES titles, found ${collection.titleCount}" }
        require(collection.duaCount == EXPECTED_DUAS) { "Expected $EXPECTED_DUAS duas, found ${collection.duaCount}" }
        for (category in categories) {
            val titleIds = category.titles.map { it.id }
            require(titleIds.toSet().size == titleIds.size) { "Duplicate title ids in category ${category.id}" }
        }
        require(categories.all { c -> c.titles.all { t -> t.duas.isNotEmpty() } }) { "A title has no duas" }
    }

    private fun Map<*, *>.int(key: String): Int = (this[key] as? Number)?.toInt() ?: error("Missing number '$key'")

    private fun Map<*, *>.str(key: String): String =
        (this[key] as? String)?.takeIf { it.isNotBlank() } ?: error("Missing text '$key'")
}
