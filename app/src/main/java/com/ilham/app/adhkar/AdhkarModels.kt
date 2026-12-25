package com.ilham.app.adhkar

import com.ilham.app.quran.MiniJson

enum class AdhkarTime(val key: String) {
    MORNING("morning"),
    EVENING("evening"),
    DAY("day"),
    BOTH("both");

    companion object {
        fun fromKey(key: String?): AdhkarTime? = entries.firstOrNull { it.key == key }
    }
}

data class Reference(val label: String, val url: String?)

data class AdhkarSection(val title: String?, val pre: String?, val ar: String, val en: String?)

data class VirtueItem(val label: String, val text: String)

data class Dhikr(
    val id: String,
    val book: Int,
    val time: AdhkarTime,
    val title: String,
    val pre: String?,
    val ar: String?,
    val arExtended: String?,
    val en: String?,
    val enExtended: String?,
    val quran: Boolean,
    val sections: List<AdhkarSection>,
    val virtue: String?,
    val virtues: List<VirtueItem>,
    val grade: String,
    val refs: List<Reference>,
    val count: Int,
    val note: String?,
) {
    /** Main Arabic text; for multi-part entries (e.g. the three Quls) the first section. */
    val primaryArabic: String? get() = ar ?: sections.firstOrNull()?.ar
}

data class AdhkarCollection(val source: String, val items: List<Dhikr>) {
    fun byId(id: String): Dhikr? = items.firstOrNull { it.id == id }

    fun ofTime(time: AdhkarTime): List<Dhikr> = items.filter { it.time == time }
}

object AdhkarParser {
    const val ASSET_PATH = "adhkar/fortress-of-the-muslim-adhkar.json"
    const val EXPECTED_COUNT = 22

    fun parse(json: String): AdhkarCollection {
        val root = MiniJson.parse(json) as? Map<*, *> ?: error("Adhkar file root must be an object")
        val source = root.str("source") ?: error("Missing source")
        val excludedBooks = (root["skipped"] as? List<*>).orEmpty()
            .mapNotNull { (it as? Map<*, *>)?.get("book") as? Number }
            .map { it.toInt() }
            .toSet()
        val items = (root["adhkar"] as? List<*> ?: error("Missing adhkar list")).map { raw ->
            parseDhikr(raw as? Map<*, *> ?: error("Invalid adhkar entry"))
        }
        require(items.size == EXPECTED_COUNT) { "Expected $EXPECTED_COUNT adhkar, found ${items.size}" }
        require(items.map { it.id }.toSet().size == items.size) { "Duplicate adhkar ids" }
        require(items.none { it.book in excludedBooks }) { "Excluded (weak) hadith present in adhkar list" }
        require(items.all { !it.primaryArabic.isNullOrBlank() }) { "Adhkar without Arabic text" }
        return AdhkarCollection(source, items)
    }

    private fun parseDhikr(m: Map<*, *>): Dhikr {
        val time = AdhkarTime.fromKey(m.str("when")) ?: error("Unknown time for ${m.str("id")}")
        val sections = (m["sections"] as? List<*>).orEmpty().mapNotNull { raw ->
            val section = raw as? Map<*, *> ?: return@mapNotNull null
            val ar = section.str("ar") ?: return@mapNotNull null
            AdhkarSection(section.str("title"), section.str("pre"), ar, section.str("en"))
        }
        val virtues = (m["virtues"] as? List<*>).orEmpty().mapNotNull { raw ->
            val pair = raw as? List<*> ?: return@mapNotNull null
            val label = pair.getOrNull(0) as? String ?: return@mapNotNull null
            val text = pair.getOrNull(1) as? String ?: return@mapNotNull null
            VirtueItem(label, text)
        }
        val refs = (m["refs"] as? List<*>).orEmpty().mapNotNull { raw ->
            val ref = raw as? Map<*, *> ?: return@mapNotNull null
            Reference(ref.str("label") ?: return@mapNotNull null, ref.str("url"))
        }
        return Dhikr(
            id = m.str("id") ?: error("Missing id"),
            book = (m["book"] as? Number)?.toInt() ?: 0,
            time = time,
            title = m.str("title") ?: "",
            pre = m.str("pre"),
            ar = m.str("ar"),
            arExtended = m.str("ar_e"),
            en = m.str("en"),
            enExtended = m.str("en_e"),
            quran = m["quran"] as? Boolean ?: false,
            sections = sections,
            virtue = m.str("virtue"),
            virtues = virtues,
            grade = m.str("grade") ?: "",
            refs = refs,
            count = (m["count"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1,
            note = m.str("note"),
        )
    }

    private fun Map<*, *>.str(key: String): String? = (this[key] as? String)?.takeIf { it.isNotBlank() }
}
