package com.ilham.app.hadith

import com.ilham.app.quran.MiniJson

data class Hadith(
    val srNo: String,
    val bookNum: Int,
    val englishTitle: String,
    val arabicTitle: String,
    val localNum: String,
    val title: String,
    val narrator: String,
    val arabic: String,
    val english: String,
)

data class HadithCollection(
    val source: String,
    val sourceUrl: String,
    val attribution: String,
    val total: Int,
    val books: List<Int>,
    val hadiths: List<Hadith>,
) {
    fun ofBook(book: Int): List<Hadith> = hadiths.filter { it.bookNum == book }

    fun byId(srNo: String): Hadith? = hadiths.firstOrNull { it.srNo == srNo }
}

/**
 * Parses the Riyad as-Salihin subset (books 15 and 16). Validates the count (103), the book
 * numbers (only 15 and 16, 57 and 46 hadiths), and that every hadith has its required text fields.
 */
object HadithParser {
    const val ASSET_PATH = "hadith/riyad-salihin-books15-16.json"
    const val EXPECTED_TOTAL = 103
    val EXPECTED_BOOKS = listOf(15, 16)
    const val EXPECTED_BOOK_15 = 57
    const val EXPECTED_BOOK_16 = 46

    fun parse(json: String): HadithCollection {
        val root = MiniJson.parse(json) as? Map<*, *> ?: error("Hadith file root must be an object")
        val books = (root["books"] as? List<*> ?: error("Missing books")).map { (it as? Number)?.toInt() ?: error("Invalid book") }
        val hadiths = (root["hadiths"] as? List<*> ?: error("Missing hadiths")).map { raw ->
            parseHadith(raw as? Map<*, *> ?: error("Invalid hadith"))
        }
        val collection = HadithCollection(
            source = root.str("source"),
            sourceUrl = root.str("sourceUrl"),
            attribution = root.str("attribution"),
            total = (root["total"] as? Number)?.toInt() ?: error("Missing total"),
            books = books,
            hadiths = hadiths,
        )
        validate(collection)
        return collection
    }

    private fun parseHadith(m: Map<*, *>): Hadith = Hadith(
        srNo = when (val raw = m["sr_no"]) {
            is String -> raw
            is Number -> raw.toLong().toString()
            else -> error("Missing sr_no")
        },
        bookNum = (m["book_num"] as? Number)?.toInt() ?: error("Missing book_num"),
        englishTitle = m.str("english_title"),
        arabicTitle = m.str("arabic_title"),
        localNum = m.str("local_num"),
        title = m.str("title"),
        narrator = m.str("narrator"),
        arabic = m.str("arabic"),
        english = m.str("english"),
    )

    private fun validate(collection: HadithCollection) {
        require(collection.total == EXPECTED_TOTAL) { "Expected total $EXPECTED_TOTAL, found ${collection.total}" }
        require(collection.hadiths.size == EXPECTED_TOTAL) { "Expected $EXPECTED_TOTAL hadiths, found ${collection.hadiths.size}" }
        require(collection.books == EXPECTED_BOOKS) { "Expected books $EXPECTED_BOOKS, found ${collection.books}" }
        require(collection.hadiths.all { it.bookNum in EXPECTED_BOOKS }) { "Hadith from an unexpected book" }
        require(collection.ofBook(15).size == EXPECTED_BOOK_15) { "Book 15 must have $EXPECTED_BOOK_15 hadiths" }
        require(collection.ofBook(16).size == EXPECTED_BOOK_16) { "Book 16 must have $EXPECTED_BOOK_16 hadiths" }
        require(collection.hadiths.map { it.srNo }.toSet().size == EXPECTED_TOTAL) { "Duplicate sr_no" }
    }

    private fun Map<*, *>.str(key: String): String =
        (this[key] as? String)?.takeIf { it.isNotBlank() } ?: error("Missing text '$key'")
}
