package com.example.ui.bible

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/**
 * Découpe un texte en syllabes (optimisé pour le français, compatible EN/ES)
 * et colore chaque syllabe en alternant bleu et rouge pour faciliter la lecture
 * des enfants dyslexiques.
 */
object SyllableColorizer {

    private val VOWELS = setOf(
        'a', 'e', 'i', 'o', 'u', 'y',
        'à', 'â', 'ä', 'á', 'é', 'è', 'ê', 'ë',
        'î', 'ï', 'í', 'ô', 'ö', 'ó', 'ù', 'û', 'ü', 'ú', 'ÿ',
        'œ', 'æ'
    )

    private val SEPARATING_ACCENTED_VOWELS = setOf(
        'é', 'è', 'ê', 'ë', 'ï', 'î', 'à', 'ù', 'ü', 'á', 'í', 'ó', 'ú'
    )

    private val INSEPARABLE_DIGRAPHS = setOf(
        "ch", "ph", "gn", "th", "sh"
    )

    private val INSEPARABLE_CLUSTERS = setOf(
        "bl", "br", "cl", "cr", "dr", "fl", "fr", "gl", "gr",
        "pl", "pr", "tr", "vr", "kr"
    )

    private fun isVowel(c: Char): Boolean = VOWELS.contains(c.lowercaseChar())

    private fun isWordLetter(c: Char): Boolean = c.isLetter()

    /**
     * Découpe un mot (lettres uniquement) en syllabes graphiques lisibles.
     */
    fun splitWordIntoSyllables(word: String): List<String> {
        if (word.length <= 2) return listOf(word)

        val lower = word.lowercase()
        val nuclei = mutableListOf<IntRange>()
        var i = 0
        while (i < lower.length) {
            if (isVowel(lower[i])) {
                // Traiter 'qu' / 'gu' avant une voyelle comme consonne d'attaque (ex: qui, guerre)
                val prev = if (i > 0) lower[i - 1] else ' '
                val prevPrev = if (i > 1) lower[i - 2] else ' '
                val isSilentU = lower[i] == 'u' &&
                    (prev == 'q' || (prev == 'g' && prevPrev != 'o')) &&
                    i + 1 < lower.length &&
                    isVowel(lower[i + 1])
                if (isSilentU) {
                    i++
                    continue
                }

                val start = i
                i++
                while (i < lower.length && isVowel(lower[i])) {
                    val cPrev = lower[i - 1]
                    val cCurr = lower[i]
                    // Séparer deux voyelles lorsqu'il s'agit d'un hiatus marqué (ex: No-é, po-è-me, ma-ï-s)
                    val shouldSplitHiatus = (SEPARATING_ACCENTED_VOWELS.contains(cCurr) && cCurr != cPrev) ||
                        (cPrev == 'é' && cCurr != 'e' && cCurr != 's') ||
                        (cPrev == 'i' && (cCurr == 'a' || cCurr == 'o') && i == start + 1 && lower.length > 4 && cPrev !in setOf('e'))
                    if (shouldSplitHiatus) {
                        break
                    }
                    // Garder les digrammes/trigrammes vocaliques courants (au, eau, ou, oi, ai, ei, eu, œu, ui)
                    i++
                }
                nuclei += start until i
            } else {
                i++
            }
        }

        if (nuclei.size <= 1) return listOf(word)

        val boundaries = mutableListOf<Int>()
        for (n in 0 until nuclei.size - 1) {
            val endPrevVowel = nuclei[n].last + 1
            val startNextVowel = nuclei[n + 1].first
            val consonantLen = startNextVowel - endPrevVowel

            val splitIndex = when {
                consonantLen <= 0 -> startNextVowel
                consonantLen == 1 -> endPrevVowel
                consonantLen == 2 -> {
                    val pair = lower.substring(endPrevVowel, startNextVowel)
                    if (pair in INSEPARABLE_DIGRAPHS || pair in INSEPARABLE_CLUSTERS) {
                        endPrevVowel
                    } else if (pair == "qu" || pair == "gu") {
                        endPrevVowel
                    } else {
                        endPrevVowel + 1
                    }
                }
                else -> {
                    val lastTwo = lower.substring(startNextVowel - 2, startNextVowel)
                    if (lastTwo in INSEPARABLE_DIGRAPHS || lastTwo in INSEPARABLE_CLUSTERS || lastTwo == "qu" || lastTwo == "gu") {
                        startNextVowel - 2
                    } else {
                        startNextVowel - 1
                    }
                }
            }
            boundaries += splitIndex.coerceIn(1, word.length - 1)
        }

        val result = mutableListOf<String>()
        var cursor = 0
        for (b in boundaries.distinct().sorted()) {
            if (b > cursor && b < word.length) {
                result += word.substring(cursor, b)
                cursor = b
            }
        }
        if (cursor < word.length) {
            result += word.substring(cursor)
        }
        return if (result.isEmpty()) listOf(word) else result
    }

    /**
     * Retourne un AnnotatedString où chaque syllabe alterne entre [blueColor] et [redColor].
     * La ponctuation et les espaces conservent la couleur [punctuationColor].
     */
    fun colorizeText(
        text: String,
        blueColor: Color,
        redColor: Color,
        punctuationColor: Color,
        boldSyllables: Boolean = true
    ): AnnotatedString = buildAnnotatedString {
        var syllableIndex = 0
        var i = 0
        while (i < text.length) {
            if (isWordLetter(text[i])) {
                val start = i
                while (i < text.length && isWordLetter(text[i])) {
                    i++
                }
                val word = text.substring(start, i)
                val syllables = splitWordIntoSyllables(word)
                syllables.forEach { syllable ->
                    val color = if (syllableIndex % 2 == 0) blueColor else redColor
                    withStyle(
                        SpanStyle(
                            color = color,
                            fontWeight = if (boldSyllables) FontWeight.Medium else FontWeight.Normal
                        )
                    ) {
                        append(syllable)
                    }
                    syllableIndex++
                }
            } else {
                val start = i
                while (i < text.length && !isWordLetter(text[i])) {
                    i++
                }
                withStyle(SpanStyle(color = punctuationColor)) {
                    append(text.substring(start, i))
                }
            }
        }
    }
}
