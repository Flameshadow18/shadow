package com.example.data.local

import android.content.Context
import com.example.i18n.AppLanguage
import com.example.i18n.BibleLocalization
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import java.util.Calendar
import kotlin.math.roundToInt

enum class BiblePlanDuration(
    val code: String,
    val labelFr: String,
    val shortLabelFr: String,
    val totalDays: Int,
    val paceHintFr: String
) {
    SIX_MONTHS(
        code = "6_months",
        labelFr = "6 mois",
        shortLabelFr = "6 mois",
        totalDays = 182,
        paceHintFr = "2 portions chaque jour (~6-7 chapitres/jour) · Fin en 182 jours"
    ),
    ONE_YEAR(
        code = "1_year",
        labelFr = "1 an",
        shortLabelFr = "1 an",
        totalDays = 364,
        paceHintFr = "1 portion chaque jour (~3-4 chapitres/jour) · Fin en 364 jours"
    ),
    EIGHTEEN_MONTHS(
        code = "18_months",
        labelFr = "18 mois",
        shortLabelFr = "18 mois",
        totalDays = 546,
        paceHintFr = "~2 chapitres chaque jour · Fin en 546 jours"
    ),
    TWO_YEARS(
        code = "2_years",
        labelFr = "2 ans",
        shortLabelFr = "2 ans",
        totalDays = 728,
        paceHintFr = "1 à 2 chapitres chaque jour · Fin en 728 jours"
    );

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        SIX_MONTHS -> txt("6 mois", "6 months", "6 meses", lang)
        ONE_YEAR -> txt("1 an", "1 year", "1 año", lang)
        EIGHTEEN_MONTHS -> txt("18 mois", "18 months", "18 meses", lang)
        TWO_YEARS -> txt("2 ans", "2 years", "2 años", lang)
    }

    fun localizedShortLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        localizedLabel(lang)

    fun localizedPaceHint(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        SIX_MONTHS -> txt(
            paceHintFr,
            "2 portions every day (~6-7 chapters/day) · Ends in 182 days",
            "2 porciones cada día (~6-7 capítulos/día) · Termina en 182 días",
            lang
        )
        ONE_YEAR -> txt(
            paceHintFr,
            "1 portion every day (~3-4 chapters/day) · Ends in 364 days",
            "1 porción cada día (~3-4 capítulos/día) · Termina en 364 días",
            lang
        )
        EIGHTEEN_MONTHS -> txt(
            paceHintFr,
            "~2 chapters every day · Ends in 546 days",
            "~2 capítulos cada día · Termina en 546 días",
            lang
        )
        TWO_YEARS -> txt(
            paceHintFr,
            "1 to 2 chapters every day · Ends in 728 days",
            "1 a 2 capítulos cada día · Termina en 728 días",
            lang
        )
    }

    companion object {
        fun fromCode(code: String?): BiblePlanDuration =
            entries.firstOrNull { it.code == code } ?: ONE_YEAR
    }
}

enum class BiblePlanOrder(
    val code: String,
    val labelFr: String,
    val descriptionFr: String
) {
    CANONICAL(
        code = "canonical",
        labelFr = "Ordre biblique",
        descriptionFr = "De la Genèse à la Révélation dans l'ordre classique des 66 livres"
    ),
    CHRONOLOGICAL(
        code = "chronological",
        labelFr = "Chronologique",
        descriptionFr = "Suit l'ordre historique des événements (Job avec les patriarches, Prophètes et Rois situés ensemble)"
    ),
    THEMATIC(
        code = "thematic",
        labelFr = "Thématique",
        descriptionFr = "Regroupe les livres par grands thèmes : Origines, Vie de Jésus, Sagesse, Histoire, Vie chrétienne, Prophéties"
    ),
    BALANCED_MIX(
        code = "balanced_mix",
        labelFr = "Équilibré (AT/NT)",
        descriptionFr = "Alterne régulièrement Histoire, Sagesse/Prophètes et Évangiles/Lettres"
    );

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        CANONICAL -> txt(labelFr, "Bible order", "Orden bíblico", lang)
        CHRONOLOGICAL -> txt(labelFr, "Chronological", "Cronológico", lang)
        THEMATIC -> txt(labelFr, "Thematic", "Temático", lang)
        BALANCED_MIX -> txt(labelFr, "Balanced (OT/NT)", "Equilibrado (AT/NT)", lang)
    }

    fun localizedDescription(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        CANONICAL -> txt(
            descriptionFr,
            "From Genesis to Revelation in the standard order of the 66 books",
            "De Génesis a Apocalipsis en el orden clásico de los 66 libros",
            lang
        )
        CHRONOLOGICAL -> txt(
            descriptionFr,
            "Follows historical order (Job with patriarchs, Prophets and Kings placed together)",
            "Sigue el orden histórico (Job con los patriarcas, Profetas y Reyes juntos)",
            lang
        )
        THEMATIC -> txt(
            descriptionFr,
            "Groups books by major themes: Origins, Life of Jesus, Wisdom, History, Christian Living, Prophecies",
            "Agrupa los libros por temas: Orígenes, Vida de Jesús, Sabiduría, Historia, Vida cristiana, Profecías",
            lang
        )
        BALANCED_MIX -> txt(
            descriptionFr,
            "Regularly alternates History, Wisdom/Prophets, and Gospels/Letters",
            "Alterna regularmente Historia, Sabiduría/Profetas y Evangelios/Cartas",
            lang
        )
    }

    companion object {
        fun fromCode(code: String?): BiblePlanOrder =
            entries.firstOrNull { it.code == code } ?: CANONICAL
    }
}

data class BiblePlanConfig(
    val duration: BiblePlanDuration = BiblePlanDuration.ONE_YEAR,
    val order: BiblePlanOrder = BiblePlanOrder.CANONICAL,
    val startDateMillis: Long = defaultStartDateMillis()
) {
    companion object {
        fun defaultStartDateMillis(): Long {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }
    }
}

class BiblePlanPreferences(context: Context) {
    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences("bible_plan_config_prefs", Context.MODE_PRIVATE)
    }

    companion object {
        private const val KEY_DURATION = "plan_duration"
        private const val KEY_ORDER = "plan_order"
        private const val KEY_START_DATE = "plan_start_millis"
        private const val KEY_COMPLETED_SLICES = "completed_slice_keys"
        private const val KEY_COMPLETED_CHAPTERS = "completed_chapter_keys"
        private const val KEY_HAS_EXPLICIT_CONFIG = "has_explicit_plan_config"
    }

    fun isPlanExplicitlyConfigured(): Boolean =
        prefs.getBoolean(KEY_HAS_EXPLICIT_CONFIG, false)

    fun markPlanExplicitlyConfigured(configured: Boolean = true) {
        prefs.edit().putBoolean(KEY_HAS_EXPLICIT_CONFIG, configured).apply()
    }

    fun loadConfig(): BiblePlanConfig {
        val dur = BiblePlanDuration.fromCode(prefs.getString(KEY_DURATION, BiblePlanDuration.ONE_YEAR.code))
        val order = BiblePlanOrder.fromCode(prefs.getString(KEY_ORDER, BiblePlanOrder.CANONICAL.code))
        val startMillis = prefs.getLong(KEY_START_DATE, -1L).let { stored ->
            if (stored > 0L) stored else BiblePlanConfig.defaultStartDateMillis()
        }
        return BiblePlanConfig(duration = dur, order = order, startDateMillis = startMillis)
    }

    fun saveConfig(config: BiblePlanConfig) {
        prefs.edit()
            .putString(KEY_DURATION, config.duration.code)
            .putString(KEY_ORDER, config.order.code)
            .putLong(KEY_START_DATE, config.startDateMillis)
            .apply()
    }

    fun loadCompletedSliceKeys(): Set<String> =
        prefs.getStringSet(KEY_COMPLETED_SLICES, emptySet())?.toSet() ?: emptySet()

    fun saveCompletedSliceKeys(keys: Set<String>) {
        prefs.edit()
            .putStringSet(KEY_COMPLETED_SLICES, keys.toSet())
            .apply()
    }

    fun loadCompletedChapterKeys(): Set<String> =
        prefs.getStringSet(KEY_COMPLETED_CHAPTERS, emptySet())?.toSet() ?: emptySet()

    fun saveCompletedChapterKeys(keys: Set<String>) {
        prefs.edit()
            .putStringSet(KEY_COMPLETED_CHAPTERS, keys.toSet())
            .apply()
    }
}

data class ScheduledBibleReading(
    val entity: BibleReadingEntity,
    val planPosition: Int,
    val dayOffset: Int,
    val themeGroupLabel: String,
    val displayBook: String = entity.book,
    val displayChapters: String = entity.chapters,
    val portionKey: String = "${entity.id}_1_1",
    val partIndex: Int = 1,
    val totalPartsForEntity: Int = 1
) {
    fun localizedDisplayBook(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        BibleLocalization.translateBook(displayBook, lang)

    fun localizedDisplayChapters(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        BibleLocalization.translateChapters(displayChapters, lang)

    fun localizedThemeGroupLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        BibleLocalization.translateThemeGroupLabel(themeGroupLabel, lang)

    fun localizedSectionName(lang: AppLanguage = LanguagePreferences.currentLanguage): String =
        BibleLocalization.translateSection(entity.sectionName, lang)
}

object BiblePlanEngine {

    private val CANONICAL_BOOK_RANK: Map<String, Int> = listOf(
        "Genèse", "Exode", "Lévitique", "Nombres", "Deutéronome",
        "Josué", "Juges", "Ruth", "1 Samuel", "2 Samuel",
        "1 Rois", "2 Rois", "1 Chroniques", "2 Chroniques",
        "Esdras", "Néhémie", "Esther",
        "Job", "Psaumes", "Proverbes", "Ecclésiaste", "Chant de Salomon",
        "Isaïe", "Jérémie", "Lamentations", "Ézéchiel", "Daniel",
        "Osée", "Joël", "Amos", "Abdias/Jonas", "Michée",
        "Nahum/Habacuc", "Sophonie/Aggée", "Zacharie", "Malachie",
        "Matthieu", "Marc", "Luc", "Jean",
        "Actes", "Romains", "1 Corinthiens", "2 Corinthiens",
        "Galates", "Éphésiens", "Philippiens", "Colossiens",
        "1 Thessaloniciens", "2 Thessaloniciens", "1 Timothée", "2 Timothée",
        "Tite/Philémon", "Hébreux", "Jacques", "1 Pierre", "2 Pierre",
        "1 Jean", "2 Jean/3 Jean/Jude", "Révélation"
    ).mapIndexed { idx, book -> book to idx }.toMap()

    // Ordre chronologique historique (Genèse -> Job (époque patriarcale) -> Exode..Rois -> Prophètes pré-exil -> Exil -> Retour -> Évangiles -> Actes/Épîtres -> Révélation)
    private val CHRONOLOGICAL_BOOK_RANK: Map<String, Int> = listOf(
        "Genèse", "Job", "Exode", "Lévitique", "Nombres", "Deutéronome",
        "Josué", "Juges", "Ruth", "1 Samuel", "2 Samuel", "Psaumes", "1 Chroniques",
        "Proverbes", "Ecclésiaste", "Chant de Salomon",
        "1 Rois", "2 Rois", "2 Chroniques",
        "Abdias/Jonas", "Joël", "Amos", "Osée", "Isaïe", "Michée",
        "Nahum/Habacuc", "Sophonie/Aggée", "Jérémie", "Lamentations",
        "Daniel", "Ézéchiel", "Esdras", "Esther", "Néhémie", "Zacharie", "Malachie",
        "Luc", "Matthieu", "Marc", "Jean",
        "Jacques", "Galates", "1 Thessaloniciens", "2 Thessaloniciens",
        "Actes", "1 Corinthiens", "2 Corinthiens", "Romains",
        "Éphésiens", "Philippiens", "Colossiens", "Tite/Philémon",
        "1 Timothée", "1 Pierre", "2 Pierre", "Hébreux", "2 Timothée",
        "1 Jean", "2 Jean/3 Jean/Jude", "Révélation"
    ).mapIndexed { idx, book -> book to idx }.toMap()

    private data class ThematicBucket(
        val rank: Int,
        val labelFr: String
    )

    private data class AtomicChapterUnit(
        val entity: BibleReadingEntity,
        val bookLabel: String,
        val chapterLabel: String,
        val numericChapter: Int? = null
    )

    private data class RawDailySlice(
        val entity: BibleReadingEntity,
        val dayOffset: Int,
        val displayBook: String,
        val displayChapters: String
    )

    private fun thematicBucketForBook(book: String): ThematicBucket {
        return when (book) {
            "Genèse", "Exode", "Lévitique", "Nombres", "Deutéronome" ->
                ThematicBucket(1, "Origines & Alliance de Dieu")
            "Matthieu", "Marc", "Luc", "Jean" ->
                ThematicBucket(2, "Vie & enseignements de Jésus")
            "Psaumes", "Proverbes", "Job", "Ecclésiaste", "Chant de Salomon" ->
                ThematicBucket(3, "Prière, Sagesse & Réconfort")
            "Josué", "Juges", "Ruth", "1 Samuel", "2 Samuel", "1 Rois", "2 Rois",
            "1 Chroniques", "2 Chroniques", "Esdras", "Néhémie", "Esther" ->
                ThematicBucket(4, "Foi & Histoire du peuple de Dieu")
            "Actes", "Romains", "1 Corinthiens", "2 Corinthiens", "Galates",
            "Éphésiens", "Philippiens", "Colossiens", "1 Thessaloniciens", "2 Thessaloniciens",
            "1 Timothée", "2 Timothée", "Tite/Philémon", "Hébreux", "Jacques",
            "1 Pierre", "2 Pierre", "1 Jean", "2 Jean/3 Jean/Jude" ->
                ThematicBucket(5, "Vie chrétienne & Ministère")
            "Isaïe", "Jérémie", "Lamentations", "Ézéchiel", "Daniel", "Osée", "Joël",
            "Amos", "Abdias/Jonas", "Michée", "Nahum/Habacuc", "Sophonie/Aggée",
            "Zacharie", "Malachie" ->
                ThematicBucket(6, "Prophéties & Promesses messianiques")
            else ->
                ThematicBucket(7, "Espérance & Royaume à venir")
        }
    }

    private fun themeLabelFor(entity: BibleReadingEntity, order: BiblePlanOrder): String {
        return when (order) {
            BiblePlanOrder.THEMATIC -> thematicBucketForBook(entity.book).labelFr
            BiblePlanOrder.CHRONOLOGICAL -> "Chronologie · ${entity.sectionName}"
            BiblePlanOrder.BALANCED_MIX -> "Mix équilibré · ${entity.sectionName}"
            BiblePlanOrder.CANONICAL -> entity.sectionName
        }
    }

    private fun expandEntityToUnits(entity: BibleReadingEntity): List<AtomicChapterUnit> {
        val raw = entity.chapters.trim()
        if (raw == "Livres entiers") {
            return when (entity.book) {
                "Abdias/Jonas" -> listOf(
                    AtomicChapterUnit(entity, "Abdias", "1", 1),
                    AtomicChapterUnit(entity, "Jonas", "1", 1),
                    AtomicChapterUnit(entity, "Jonas", "2", 2),
                    AtomicChapterUnit(entity, "Jonas", "3", 3),
                    AtomicChapterUnit(entity, "Jonas", "4", 4)
                )
                "Nahum/Habacuc" -> (1..3).map { AtomicChapterUnit(entity, "Nahum", "$it", it) } +
                    (1..3).map { AtomicChapterUnit(entity, "Habacuc", "$it", it) }
                "Sophonie/Aggée" -> (1..3).map { AtomicChapterUnit(entity, "Sophonie", "$it", it) } +
                    (1..2).map { AtomicChapterUnit(entity, "Aggée", "$it", it) }
                "Tite/Philémon" -> (1..3).map { AtomicChapterUnit(entity, "Tite", "$it", it) } +
                    listOf(AtomicChapterUnit(entity, "Philémon", "1", 1))
                "2 Jean/3 Jean/Jude" -> listOf(
                    AtomicChapterUnit(entity, "2 Jean", "1", 1),
                    AtomicChapterUnit(entity, "3 Jean", "1", 1),
                    AtomicChapterUnit(entity, "Jude", "1", 1)
                )
                else -> listOf(AtomicChapterUnit(entity, entity.book, raw, null))
            }
        }

        if (raw == "116-119:63") {
            return listOf(
                AtomicChapterUnit(entity, "Psaumes", "116", 116),
                AtomicChapterUnit(entity, "Psaumes", "117", 117),
                AtomicChapterUnit(entity, "Psaumes", "118", 118),
                AtomicChapterUnit(entity, "Psaumes", "119:1-63", null)
            )
        }

        if (raw == "119:64-176") {
            return listOf(
                AtomicChapterUnit(entity, "Psaumes", "119:64-120", null),
                AtomicChapterUnit(entity, "Psaumes", "119:121-176", null)
            )
        }

        val dashParts = raw.split("-")
        if (dashParts.size == 2) {
            val start = dashParts[0].trim().toIntOrNull()
            val end = dashParts[1].trim().toIntOrNull()
            if (start != null && end != null && end >= start) {
                return (start..end).map { ch ->
                    AtomicChapterUnit(entity, entity.book, ch.toString(), ch)
                }
            }
        }

        val singleNum = raw.toIntOrNull()
        return listOf(AtomicChapterUnit(entity, entity.book, raw, singleNum))
    }

    private fun formatMergedChapterGroup(units: List<AtomicChapterUnit>): String {
        if (units.size == 1) return units.first().chapterLabel
        val numericList = units.mapNotNull { it.numericChapter }
        if (numericList.size == units.size) {
            val isContiguous = numericList.zipWithNext().all { (a, b) -> b == a + 1 }
            return if (isContiguous) {
                "${numericList.first()}-${numericList.last()}"
            } else {
                numericList.joinToString(", ")
            }
        }
        val labels = units.map { it.chapterLabel }
        if (labels == listOf("116", "117", "118", "119:1-63")) return "116-119:63"
        if (labels == listOf("119:64-120", "119:121-176")) return "119:64-176"
        return "${labels.first()} – ${labels.last()}"
    }

    fun scheduleReadings(
        entities: List<BibleReadingEntity>,
        config: BiblePlanConfig
    ): List<ScheduledBibleReading> {
        if (entities.isEmpty()) return emptyList()

        val ordered: List<BibleReadingEntity> = when (config.order) {
            BiblePlanOrder.CANONICAL -> {
                entities.sortedWith(
                    compareBy<BibleReadingEntity> { CANONICAL_BOOK_RANK[it.book] ?: 999 }
                        .thenBy { it.id }
                )
            }
            BiblePlanOrder.CHRONOLOGICAL -> {
                entities.sortedWith(
                    compareBy<BibleReadingEntity> { CHRONOLOGICAL_BOOK_RANK[it.book] ?: 999 }
                        .thenBy { it.id }
                )
            }
            BiblePlanOrder.THEMATIC -> {
                entities.sortedWith(
                    compareBy<BibleReadingEntity> { thematicBucketForBook(it.book).rank }
                        .thenBy { CANONICAL_BOOK_RANK[it.book] ?: 999 }
                        .thenBy { it.id }
                )
            }
            BiblePlanOrder.BALANCED_MIX -> {
                // 3 flux équilibrés : (A) Loi & Histoire, (B) Sagesse & Prophètes, (C) Évangiles & Lettres
                val historyAndLaw = entities.filter { it.sectionId in 1..4 }.sortedBy { it.id }
                val wisdomAndProphets = entities.filter { it.sectionId in 5..6 }.sortedBy { it.id }
                val greekScriptures = entities.filter { it.sectionId in 7..10 }.sortedBy { it.id }
                val mixed = mutableListOf<BibleReadingEntity>()
                val maxLen = maxOf(historyAndLaw.size, wisdomAndProphets.size, greekScriptures.size)
                for (i in 0 until maxLen) {
                    if (i < historyAndLaw.size) mixed += historyAndLaw[i]
                    if (i < wisdomAndProphets.size) mixed += wisdomAndProphets[i]
                    if (i < greekScriptures.size) mixed += greekScriptures[i]
                }
                mixed
            }
        }

        // 6 mois (2 portions / jour) et 1 an (1 portion / jour) couvrent déjà chaque jour sans aucun jour vide
        if (config.duration == BiblePlanDuration.SIX_MONTHS || config.duration == BiblePlanDuration.ONE_YEAR) {
            return ordered.mapIndexed { idx, entity ->
                val dayOffset = if (config.duration == BiblePlanDuration.SIX_MONTHS) idx / 2 else idx
                ScheduledBibleReading(
                    entity = entity,
                    planPosition = idx + 1,
                    dayOffset = dayOffset,
                    themeGroupLabel = themeLabelFor(entity, config.order),
                    displayBook = entity.book,
                    displayChapters = entity.chapters,
                    portionKey = "${entity.id}_1_1",
                    partIndex = 1,
                    totalPartsForEntity = 1
                )
            }
        }

        // Pour 18 mois (546 jours) et 2 ans (728 jours) : découper en chapitres quotidiens
        // afin que CHAQUE jour sans exception possède au moins une portion à lire.
        val atomicUnits = ordered.flatMap { expandEntityToUnits(it) }
        val targetDays = if (ordered.size >= 364) {
            config.duration.totalDays.coerceAtMost(atomicUnits.size)
        } else {
            ((ordered.size.toDouble() / 364.0) * config.duration.totalDays)
                .roundToInt()
                .coerceIn(1, atomicUnits.size)
        }

        val rawSlices = mutableListOf<RawDailySlice>()
        for (day in 0 until targetDays) {
            val startIdx = (day * atomicUnits.size) / targetDays
            val endIdx = ((day + 1) * atomicUnits.size) / targetDays
            if (startIdx >= endIdx) continue

            val dayUnits = atomicUnits.subList(startIdx, endIdx)
            // Regrouper les chapitres consécutifs d'un même (entity.id, livre) sur cette journée
            var groupStart = 0
            while (groupStart < dayUnits.size) {
                val first = dayUnits[groupStart]
                var groupEnd = groupStart + 1
                while (
                    groupEnd < dayUnits.size &&
                    dayUnits[groupEnd].entity.id == first.entity.id &&
                    dayUnits[groupEnd].bookLabel == first.bookLabel
                ) {
                    groupEnd++
                }
                val sliceUnits = dayUnits.subList(groupStart, groupEnd)
                rawSlices += RawDailySlice(
                    entity = first.entity,
                    dayOffset = day,
                    displayBook = first.bookLabel,
                    displayChapters = formatMergedChapterGroup(sliceUnits)
                )
                groupStart = groupEnd
            }
        }

        val totalPerEntity = rawSlices.groupingBy { it.entity.id }.eachCount()
        val runningPerEntity = mutableMapOf<Int, Int>()

        return rawSlices.mapIndexed { idx, slice ->
            val partIdx = (runningPerEntity[slice.entity.id] ?: 0) + 1
            runningPerEntity[slice.entity.id] = partIdx
            val totalParts = totalPerEntity[slice.entity.id] ?: 1
            ScheduledBibleReading(
                entity = slice.entity,
                planPosition = idx + 1,
                dayOffset = slice.dayOffset,
                themeGroupLabel = themeLabelFor(slice.entity, config.order),
                displayBook = slice.displayBook,
                displayChapters = slice.displayChapters,
                portionKey = "${slice.entity.id}_${partIdx}_$totalParts",
                partIndex = partIdx,
                totalPartsForEntity = totalParts
            )
        }
    }
}
