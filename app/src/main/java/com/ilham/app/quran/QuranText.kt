package com.ilham.app.quran

import java.io.InputStream

/** Surah metadata. [revelation] is "M" (Makkī) or "D" (Madanī), as in the Tanzil metadata. */
data class Surah(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val ayahCount: Int,
    val revelation: String,
)

/** One verse. Text is the Tanzil Uthmani text, kept verbatim. */
data class Ayah(
    val surah: Int,
    val number: Int,
    val page: Int,
    val juz: Int,
    val text: String,
)

class QuranText(val surahs: List<Surah>, val ayahs: List<Ayah>) {
    private val bySurah: Map<Int, List<Ayah>> = ayahs.groupBy { it.surah }

    fun surah(number: Int): Surah? = surahs.getOrNull(number - 1)?.takeIf { it.number == number }

    fun ayahsOf(surah: Int): List<Ayah> = bySurah[surah].orEmpty()
}

object QuranParser {
    const val ASSET_PATH = "quran/quran_uthmani_v1.json"
    const val EXPECTED_SURAHS = 114
    const val EXPECTED_AYAHS = 6236

    fun parse(json: String): QuranText {
        val root = MiniJson.parse(json) as? Map<*, *> ?: error("Quran file root must be an object")
        require((root["format"] as? Number)?.toInt() == 1) { "Unsupported Quran file format" }

        val surahs = (root["surahs"] as? List<*> ?: error("Missing surahs")).mapIndexed { index, raw ->
            val row = raw as? List<*> ?: error("Invalid surah row")
            Surah(
                number = index + 1,
                nameAr = row[0] as String,
                nameEn = row[1] as String,
                ayahCount = (row[2] as Number).toInt(),
                revelation = row[3] as String,
            )
        }
        val ayahs = (root["ayahs"] as? List<*> ?: error("Missing ayahs")).map { raw ->
            val row = raw as? List<*> ?: error("Invalid ayah row")
            Ayah(
                surah = (row[0] as Number).toInt(),
                number = (row[1] as Number).toInt(),
                page = (row[2] as Number).toInt(),
                juz = (row[3] as Number).toInt(),
                text = row[4] as String,
            )
        }
        val text = QuranText(surahs, ayahs)
        validate(text)
        return text
    }

    fun load(input: InputStream): QuranText = parse(input.bufferedReader(Charsets.UTF_8).use { it.readText() })

    private fun validate(text: QuranText) {
        require(text.surahs.size == EXPECTED_SURAHS) { "Expected $EXPECTED_SURAHS surahs, found ${text.surahs.size}" }
        require(text.ayahs.size == EXPECTED_AYAHS) { "Expected $EXPECTED_AYAHS ayahs, found ${text.ayahs.size}" }
        require(text.ayahs.all { it.text.isNotBlank() }) { "Empty ayah text found" }
        for (surah in text.surahs) {
            val count = text.ayahsOf(surah.number).size
            require(count == surah.ayahCount) { "Surah ${surah.number}: expected ${surah.ayahCount} ayahs, found $count" }
        }
    }
}
