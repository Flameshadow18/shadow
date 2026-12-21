package com.example.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.local.BibleCalendarNoteEntity
import com.example.data.local.BibleReadingEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.ThemeMaterialNoteEntity
import com.example.data.remote.JwOrgContentService
import com.example.i18n.AppDateLocalization
import com.example.i18n.AppLanguage
import com.example.i18n.BibleLocalization
import com.example.i18n.LanguagePreferences
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NotesExportAndShareHelper {

    fun buildFormattedNotesText(
        bibleNotes: List<BibleReadingEntity>,
        familyNotes: List<StudySessionEntity>,
        personalNotes: List<StudySessionEntity>,
        calendarNotes: List<BibleCalendarNoteEntity> = emptyList(),
        themeMaterialNotes: List<ThemeMaterialNoteEntity> = emptyList(),
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        val dateStr = AppDateLocalization.formatExportTimestamp(System.currentTimeMillis(), lang)
        val sb = StringBuilder()
        sb.appendLine("==================================================")
        sb.appendLine(
            txt(
                "   CULTE ET ÉTUDE - JOURNAL DE NOTES PERSONNELLES",
                "   WORSHIP & STUDY - PERSONAL NOTES JOURNAL",
                "   ADORACIÓN Y ESTUDIO - DIARIO DE NOTAS PERSONALES",
                lang
            )
        )
        sb.appendLine("==================================================")
        sb.appendLine(txt("Exporté le $dateStr", "Exported on $dateStr", "Exportado el $dateStr", lang))
        sb.appendLine()

        sb.appendLine(
            txt(
                "1. NOTES DE LECTURE DE LA BIBLE (${bibleNotes.size})",
                "1. BIBLE READING NOTES (${bibleNotes.size})",
                "1. NOTAS DE LECTURA BÍBLICA (${bibleNotes.size})",
                lang
            )
        )
        sb.appendLine("--------------------------------------------------")
        if (bibleNotes.isEmpty()) {
            sb.appendLine(
                txt(
                    "Aucune note enregistrée pour la lecture biblique.",
                    "No notes recorded for Bible reading.",
                    "No hay notas guardadas para la lectura bíblica.",
                    lang
                )
            )
        } else {
            bibleNotes.forEach { r ->
                val status = if (r.isCompleted) {
                    txt("[Lu ✓]", "[Read ✓]", "[Leído ✓]", lang)
                } else {
                    txt("[À lire]", "[To read]", "[Por leer]", lang)
                }
                val book = BibleLocalization.translateBook(r.book, lang)
                val chapters = BibleLocalization.translateChapters(r.chapters, lang)
                val section = BibleLocalization.translateSection(r.sectionName, lang)
                val readPrefix = txt("Lecture", "Reading", "Lectura", lang)
                val reflLabel = txt("Réflexion", "Reflection", "Reflexión", lang)
                sb.appendLine("• $readPrefix #${r.id} : $book $chapters $status ($section)")
                sb.appendLine("  $reflLabel : ${r.notes?.trim().orEmpty()}")
                sb.appendLine()
            }
        }
        sb.appendLine()

        if (calendarNotes.isNotEmpty()) {
            sb.appendLine(
                txt(
                    "1B. NOTES PAR CHAPITRE & DATE DU CALENDRIER (${calendarNotes.size})",
                    "1B. CHAPTER & CALENDAR DATE NOTES (${calendarNotes.size})",
                    "1B. NOTAS POR CAPÍTULO Y FECHA DEL CALENDARIO (${calendarNotes.size})",
                    lang
                )
            )
            sb.appendLine("--------------------------------------------------")
            calendarNotes.forEach { n ->
                val header = if (n.targetType == BibleCalendarNoteEntity.TYPE_CHAPTER && n.chapterLabel.isNotBlank()) {
                    txt(
                        "Chapitre : ${n.chapterLabel} (${n.dateIso})",
                        "Chapter: ${n.chapterLabel} (${n.dateIso})",
                        "Capítulo: ${n.chapterLabel} (${n.dateIso})",
                        lang
                    )
                } else {
                    txt(
                        "Date du calendrier : ${n.dateIso}",
                        "Calendar date: ${n.dateIso}",
                        "Fecha del calendario: ${n.dateIso}",
                        lang
                    )
                }
                sb.appendLine("• $header")
                sb.appendLine("  ${txt("Note", "Note", "Nota", lang)} : ${n.content.trim()}")
                sb.appendLine()
            }
            sb.appendLine()
        }

        sb.appendLine(
            txt(
                "2. CULTE FAMILIAL - CE QUE NOUS AVONS APPRIS (${familyNotes.size})",
                "2. FAMILY WORSHIP - WHAT WE LEARNED (${familyNotes.size})",
                "2. ADORACIÓN EN FAMILIA - LO QUE APRENDIMOS (${familyNotes.size})",
                lang
            )
        )
        sb.appendLine("--------------------------------------------------")
        if (familyNotes.isEmpty()) {
            sb.appendLine(
                txt(
                    "Aucune note enregistrée pour le culte familial.",
                    "No notes recorded for Family Worship.",
                    "No hay notas guardadas para la Adoración en familia.",
                    lang
                )
            )
        } else {
            val weekWord = txt("Semaine", "Week", "Semana", lang)
            val themeWord = txt("Thème", "Theme", "Tema", lang)
            val articleWord = txt("Article choisi", "Selected material", "Material elegido", lang)
            val learnedWord = txt("Ce que nous avons appris", "What we learned", "Lo que aprendimos", lang)
            familyNotes.forEach { s ->
                val status = if (s.isCompleted) {
                    txt("[Fait ✓]", "[Done ✓]", "[Hecho ✓]", lang)
                } else {
                    txt("[Prévu]", "[Planned]", "[Previsto]", lang)
                }
                val monthLoc = AppDateLocalization.formatMonthYear(s.year, s.month, lang).ifBlank { s.monthName }
                val dateLoc = AppDateLocalization.formatShortDateFromIso(s.mondayDateIso, s.mondayDateShortFr, lang)
                val themeLoc = StudyContentLocalization.translateTheme(s.theme, lang)
                val objLoc = StudyContentLocalization.translateObjective(s.objective, lang)
                sb.appendLine("• $monthLoc ($weekWord ${s.week} - $dateLoc) $status")
                sb.appendLine("  $themeWord : $themeLoc ($objLoc)")
                if (s.chosenArticle.isNotBlank()) {
                    sb.appendLine("  $articleWord : ${s.chosenArticle}")
                }
                sb.appendLine("  $learnedWord : ${s.notes.trim()}")
                sb.appendLine()
            }
        }
        sb.appendLine()

        sb.appendLine(
            txt(
                "3. ÉTUDE INDIVIDUELLE - MES NOTES (${personalNotes.size})",
                "3. PERSONAL STUDY - MY NOTES (${personalNotes.size})",
                "3. ESTUDIO PERSONAL - MIS NOTAS (${personalNotes.size})",
                lang
            )
        )
        sb.appendLine("--------------------------------------------------")
        if (personalNotes.isEmpty()) {
            sb.appendLine(
                txt(
                    "Aucune note enregistrée pour l'étude individuelle.",
                    "No notes recorded for Personal Study.",
                    "No hay notas guardadas para el Estudio personal.",
                    lang
                )
            )
        } else {
            val weekWord = txt("Semaine", "Week", "Semana", lang)
            val themeWord = txt("Thème", "Theme", "Tema", lang)
            val articleWord = txt("Article choisi", "Selected material", "Material elegido", lang)
            val learnedWord = txt("Ce que j'ai appris", "What I learned", "Lo que aprendí", lang)
            personalNotes.forEach { s ->
                val status = if (s.isCompleted) {
                    txt("[Fait ✓]", "[Done ✓]", "[Hecho ✓]", lang)
                } else {
                    txt("[Prévu]", "[Planned]", "[Previsto]", lang)
                }
                val monthLoc = AppDateLocalization.formatMonthYear(s.year, s.month, lang).ifBlank { s.monthName }
                val dateLoc = AppDateLocalization.formatShortDateFromIso(s.mondayDateIso, s.mondayDateShortFr, lang)
                val themeLoc = StudyContentLocalization.translateTheme(s.theme, lang)
                val objLoc = StudyContentLocalization.translateObjective(s.objective, lang)
                sb.appendLine("• $monthLoc ($weekWord ${s.week} - $dateLoc) $status")
                sb.appendLine("  $themeWord : $themeLoc ($objLoc)")
                if (s.chosenArticle.isNotBlank()) {
                    sb.appendLine("  $articleWord : ${s.chosenArticle}")
                }
                sb.appendLine("  $learnedWord : ${s.notes.trim()}")
                sb.appendLine()
            }
        }
        sb.appendLine()
        sb.appendLine(
            txt(
                "4. THÈMES & MATIÈRES - RÉFLEXIONS PERSONNELLES (${themeMaterialNotes.size})",
                "4. THEMES & MATERIALS - PERSONAL REFLECTIONS (${themeMaterialNotes.size})",
                "4. TEMAS Y MATERIALES - REFLEXIONES PERSONALES (${themeMaterialNotes.size})",
                lang
            )
        )
        sb.appendLine("--------------------------------------------------")
        if (themeMaterialNotes.isEmpty()) {
            sb.appendLine(
                txt(
                    "Aucune réflexion personnelle enregistrée sur les thèmes d'étude.",
                    "No personal reflections recorded on study themes.",
                    "No hay reflexiones personales guardadas sobre los temas de estudio.",
                    lang
                )
            )
        } else {
            val fmt = SimpleDateFormat("dd/MM/yyyy", lang.locale)
            val themeWord = txt("Thème", "Theme", "Tema", lang)
            val matWord = txt("Matière", "Material", "Material", lang)
            val reflWord = txt("Réflexion", "Reflection", "Reflexión", lang)
            themeMaterialNotes.forEach { n ->
                val dateNote = if (n.updatedAt > 0L) " (${fmt.format(Date(n.updatedAt))})" else ""
                val titleLoc = StudyContentLocalization.translateTheme(n.themeTitle, lang)
                val matLoc = StudyContentLocalization.translateMaterials(n.materialLabel, lang)
                sb.appendLine("• $themeWord : $titleLoc$dateNote")
                sb.appendLine("  $matWord : $matLoc")
                sb.appendLine("  $reflWord : ${n.noteContent.trim()}")
                sb.appendLine()
            }
        }
        return sb.toString()
    }

    fun createTextExportFile(
        context: Context,
        bibleNotes: List<BibleReadingEntity>,
        familyNotes: List<StudySessionEntity>,
        personalNotes: List<StudySessionEntity>,
        calendarNotes: List<BibleCalendarNoteEntity> = emptyList(),
        themeMaterialNotes: List<ThemeMaterialNoteEntity> = emptyList(),
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val prefix = txt("Mes_Notes_Culte_Etude", "My_Notes_Worship_Study", "Mis_Notas_Adoracion_Estudio", lang)
        val outFile = File(exportDir, "${prefix}_$stamp.txt")
        val content = buildFormattedNotesText(
            bibleNotes = bibleNotes,
            familyNotes = familyNotes,
            personalNotes = personalNotes,
            calendarNotes = calendarNotes,
            themeMaterialNotes = themeMaterialNotes,
            lang = lang
        )
        outFile.writeText(content, Charsets.UTF_8)
        return outFile
    }

    fun createPdfExportFile(
        context: Context,
        bibleNotes: List<BibleReadingEntity>,
        familyNotes: List<StudySessionEntity>,
        personalNotes: List<StudySessionEntity>,
        calendarNotes: List<BibleCalendarNoteEntity> = emptyList(),
        themeMaterialNotes: List<ThemeMaterialNoteEntity> = emptyList(),
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val prefix = txt("Mes_Notes_Culte_Etude", "My_Notes_Worship_Study", "Mis_Notas_Adoracion_Estudio", lang)
        val outFile = File(exportDir, "${prefix}_$stamp.pdf")

        val nativeSuccess = runCatching {
            val pdfDocument = PdfDocument()
            var currentPage: PdfDocument.Page? = null
            try {
                val pageWidth = 595 // A4 pt
                val pageHeight = 842
                val margin = 42f
                val maxLineWidth = pageWidth - (margin * 2)

                val titlePaint = Paint().apply {
                    color = Color.rgb(30, 58, 95)
                    textSize = 18f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                val sectionPaint = Paint().apply {
                    color = Color.rgb(30, 64, 175)
                    textSize = 13f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                val boldBodyPaint = Paint().apply {
                    color = Color.rgb(28, 25, 23)
                    textSize = 10.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                val bodyPaint = Paint().apply {
                    color = Color.rgb(68, 64, 60)
                    textSize = 10f
                    isAntiAlias = true
                }
                val mutedPaint = Paint().apply {
                    color = Color.rgb(120, 113, 108)
                    textSize = 9f
                    isAntiAlias = true
                }
                val linePaint = Paint().apply {
                    color = Color.rgb(226, 221, 211)
                    strokeWidth = 1f
                }

                var pageNumber = 1
                var activePage = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                currentPage = activePage
                var canvas = activePage.canvas
                var y = margin + 10f

                fun ensureSpace(neededHeight: Float) {
                    if (y + neededHeight > pageHeight - margin) {
                        canvas.drawText(
                            txt("Page $pageNumber", "Page $pageNumber", "Página $pageNumber", lang),
                            pageWidth - margin - 45f,
                            pageHeight - 20f,
                            mutedPaint
                        )
                        pdfDocument.finishPage(activePage)
                        currentPage = null
                        pageNumber++
                        activePage = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                        currentPage = activePage
                        canvas = activePage.canvas
                        y = margin
                    }
                }

                fun drawWrappedText(text: String, paint: Paint, indent: Float = 0f, lineHeight: Float = 14f) {
                    val usableWidth = maxLineWidth - indent
                    text.split("\n").forEach { paragraph ->
                        if (paragraph.isBlank()) {
                            y += lineHeight * 0.5f
                        } else {
                            val words = paragraph.split(" ")
                            var line = ""
                            for (word in words) {
                                val candidate = if (line.isEmpty()) word else "$line $word"
                                if (paint.measureText(candidate) <= usableWidth) {
                                    line = candidate
                                } else {
                                    ensureSpace(lineHeight)
                                    canvas.drawText(line, margin + indent, y, paint)
                                    y += lineHeight
                                    line = word
                                }
                            }
                            if (line.isNotEmpty()) {
                                ensureSpace(lineHeight)
                                canvas.drawText(line, margin + indent, y, paint)
                                y += lineHeight
                            }
                        }
                    }
                }

                val dateStr = AppDateLocalization.formatDayMonthYearMillis(System.currentTimeMillis(), lang)
                canvas.drawText(
                    txt(
                        "Culte et Étude — Journal de Notes",
                        "Worship & Study — Notes Journal",
                        "Adoración y Estudio — Diario de Notas",
                        lang
                    ),
                    margin,
                    y,
                    titlePaint
                )
                y += 18f
                canvas.drawText(
                    txt(
                        "Généré hors-ligne le $dateStr",
                        "Generated offline on $dateStr",
                        "Generado sin conexión el $dateStr",
                        lang
                    ),
                    margin,
                    y,
                    mutedPaint
                )
                y += 10f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 20f

                ensureSpace(32f)
                canvas.drawText(
                    txt(
                        "1. Notes de lecture biblique (${bibleNotes.size})",
                        "1. Bible Reading Notes (${bibleNotes.size})",
                        "1. Notas de lectura bíblica (${bibleNotes.size})",
                        lang
                    ),
                    margin,
                    y,
                    sectionPaint
                )
                y += 18f
                if (bibleNotes.isEmpty()) {
                    drawWrappedText(
                        txt(
                            "Aucune note personnelle sur le plan de lecture.",
                            "No personal notes on the reading schedule.",
                            "No hay notas personales en el plan de lectura.",
                            lang
                        ),
                        mutedPaint
                    )
                } else {
                    bibleNotes.forEach { r ->
                        ensureSpace(36f)
                        val badge = if (r.isCompleted) {
                            txt("✓ Lu", "✓ Read", "✓ Leído", lang)
                        } else {
                            txt("À lire", "To read", "Por leer", lang)
                        }
                        val book = BibleLocalization.translateBook(r.book, lang)
                        val chapters = BibleLocalization.translateChapters(r.chapters, lang)
                        val section = BibleLocalization.translateSection(r.sectionName, lang)
                        drawWrappedText("#${r.id} • $book $chapters ($badge — $section)", boldBodyPaint)
                        drawWrappedText(r.notes?.trim().orEmpty(), bodyPaint, indent = 12f)
                        y += 6f
                    }
                }

                if (calendarNotes.isNotEmpty()) {
                    y += 10f
                    ensureSpace(32f)
                    canvas.drawText(
                        txt(
                            "Notes par chapitre & date du calendrier (${calendarNotes.size})",
                            "Chapter & Calendar Date Notes (${calendarNotes.size})",
                            "Notas por capítulo y fecha del calendario (${calendarNotes.size})",
                            lang
                        ),
                        margin,
                        y,
                        sectionPaint
                    )
                    y += 18f
                    calendarNotes.forEach { n ->
                        ensureSpace(34f)
                        val heading = if (n.targetType == BibleCalendarNoteEntity.TYPE_CHAPTER && n.chapterLabel.isNotBlank()) {
                            "${n.chapterLabel} (${n.dateIso})"
                        } else {
                            txt("Date : ${n.dateIso}", "Date: ${n.dateIso}", "Fecha: ${n.dateIso}", lang)
                        }
                        drawWrappedText(heading, boldBodyPaint)
                        drawWrappedText(n.content.trim(), bodyPaint, indent = 12f)
                        y += 6f
                    }
                }

                y += 10f
                ensureSpace(32f)
                canvas.drawText(
                    txt(
                        "2. Culte familial (${familyNotes.size})",
                        "2. Family Worship (${familyNotes.size})",
                        "2. Adoración en familia (${familyNotes.size})",
                        lang
                    ),
                    margin,
                    y,
                    sectionPaint
                )
                y += 18f
                if (familyNotes.isEmpty()) {
                    drawWrappedText(
                        txt(
                            "Aucune note enregistrée pour le culte familial.",
                            "No notes recorded for Family Worship.",
                            "No hay notas guardadas para la Adoración en familia.",
                            lang
                        ),
                        mutedPaint
                    )
                } else {
                    val wPrefix = txt("S", "W", "S", lang)
                    val artPrefix = txt("Article", "Material", "Material", lang)
                    val learnedPrefix = txt("Ce que nous avons appris", "What we learned", "Lo que aprendimos", lang)
                    familyNotes.forEach { s ->
                        ensureSpace(40f)
                        val monthLoc = AppDateLocalization.formatMonthYear(s.year, s.month, lang).ifBlank { s.monthName }
                        val themeLoc = StudyContentLocalization.translateTheme(s.theme, lang)
                        drawWrappedText("$monthLoc ($wPrefix${s.week}) — $themeLoc", boldBodyPaint)
                        if (s.chosenArticle.isNotBlank()) {
                            drawWrappedText("$artPrefix : ${s.chosenArticle}", mutedPaint, indent = 12f)
                        }
                        drawWrappedText("$learnedPrefix : ${s.notes.trim()}", bodyPaint, indent = 12f)
                        y += 6f
                    }
                }

                y += 10f
                ensureSpace(32f)
                canvas.drawText(
                    txt(
                        "3. Étude individuelle (${personalNotes.size})",
                        "3. Personal Study (${personalNotes.size})",
                        "3. Estudio personal (${personalNotes.size})",
                        lang
                    ),
                    margin,
                    y,
                    sectionPaint
                )
                y += 18f
                if (personalNotes.isEmpty()) {
                    drawWrappedText(
                        txt(
                            "Aucune note enregistrée pour l'étude individuelle.",
                            "No notes recorded for Personal Study.",
                            "No hay notas guardadas para el Estudio personal.",
                            lang
                        ),
                        mutedPaint
                    )
                } else {
                    val wPrefix = txt("S", "W", "S", lang)
                    val artPrefix = txt("Article", "Material", "Material", lang)
                    val learnedPrefix = txt("Ce que j'ai appris", "What I learned", "Lo que aprendí", lang)
                    personalNotes.forEach { s ->
                        ensureSpace(40f)
                        val monthLoc = AppDateLocalization.formatMonthYear(s.year, s.month, lang).ifBlank { s.monthName }
                        val themeLoc = StudyContentLocalization.translateTheme(s.theme, lang)
                        drawWrappedText("$monthLoc ($wPrefix${s.week}) — $themeLoc", boldBodyPaint)
                        if (s.chosenArticle.isNotBlank()) {
                            drawWrappedText("$artPrefix : ${s.chosenArticle}", mutedPaint, indent = 12f)
                        }
                        drawWrappedText("$learnedPrefix : ${s.notes.trim()}", bodyPaint, indent = 12f)
                        y += 6f
                    }
                }

                y += 10f
                ensureSpace(32f)
                canvas.drawText(
                    txt(
                        "4. Thèmes & Matières (${themeMaterialNotes.size})",
                        "4. Themes & Materials (${themeMaterialNotes.size})",
                        "4. Temas y Materiales (${themeMaterialNotes.size})",
                        lang
                    ),
                    margin,
                    y,
                    sectionPaint
                )
                y += 18f
                if (themeMaterialNotes.isEmpty()) {
                    drawWrappedText(
                        txt(
                            "Aucune réflexion personnelle enregistrée sur les thèmes d'étude.",
                            "No personal reflections recorded on study themes.",
                            "No hay reflexiones personales guardadas sobre los temas de estudio.",
                            lang
                        ),
                        mutedPaint
                    )
                } else {
                    val matPrefix = txt("Matière", "Material", "Material", lang)
                    val reflPrefix = txt("Réflexion", "Reflection", "Reflexión", lang)
                    themeMaterialNotes.forEach { n ->
                        ensureSpace(40f)
                        drawWrappedText(StudyContentLocalization.translateTheme(n.themeTitle, lang), boldBodyPaint)
                        drawWrappedText(
                            "$matPrefix : ${StudyContentLocalization.translateMaterials(n.materialLabel, lang)}",
                            mutedPaint,
                            indent = 12f
                        )
                        drawWrappedText("$reflPrefix : ${n.noteContent.trim()}", bodyPaint, indent = 12f)
                        y += 6f
                    }
                }

                canvas.drawText(
                    txt("Page $pageNumber", "Page $pageNumber", "Página $pageNumber", lang),
                    pageWidth - margin - 45f,
                    pageHeight - 20f,
                    mutedPaint
                )
                pdfDocument.finishPage(activePage)
                currentPage = null

                FileOutputStream(outFile).use { fos ->
                    pdfDocument.writeTo(fos)
                }
            } finally {
                currentPage?.let { runCatching { pdfDocument.finishPage(it) } }
                runCatching { pdfDocument.close() }
            }
        }.isSuccess

        if (!nativeSuccess) {
            writeMinimalPdfFallback(
                outFile = outFile,
                content = buildFormattedNotesText(
                    bibleNotes = bibleNotes,
                    familyNotes = familyNotes,
                    personalNotes = personalNotes,
                    calendarNotes = calendarNotes,
                    themeMaterialNotes = themeMaterialNotes,
                    lang = lang
                )
            )
        }
        return outFile
    }

    fun writeTextExportToUri(
        context: Context,
        targetUri: Uri,
        bibleNotes: List<BibleReadingEntity>,
        familyNotes: List<StudySessionEntity>,
        personalNotes: List<StudySessionEntity>,
        calendarNotes: List<BibleCalendarNoteEntity> = emptyList(),
        themeMaterialNotes: List<ThemeMaterialNoteEntity> = emptyList(),
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): Boolean = runCatching {
        val content = buildFormattedNotesText(
            bibleNotes = bibleNotes,
            familyNotes = familyNotes,
            personalNotes = personalNotes,
            calendarNotes = calendarNotes,
            themeMaterialNotes = themeMaterialNotes,
            lang = lang
        )
        context.contentResolver.openOutputStream(targetUri)?.use { os ->
            os.write(content.toByteArray(Charsets.UTF_8))
            os.flush()
            true
        } ?: false
    }.getOrDefault(false)

    fun writePdfExportToUri(
        context: Context,
        targetUri: Uri,
        bibleNotes: List<BibleReadingEntity>,
        familyNotes: List<StudySessionEntity>,
        personalNotes: List<StudySessionEntity>,
        calendarNotes: List<BibleCalendarNoteEntity> = emptyList(),
        themeMaterialNotes: List<ThemeMaterialNoteEntity> = emptyList(),
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): Boolean = runCatching {
        val tempPdf = createPdfExportFile(
            context = context,
            bibleNotes = bibleNotes,
            familyNotes = familyNotes,
            personalNotes = personalNotes,
            calendarNotes = calendarNotes,
            themeMaterialNotes = themeMaterialNotes,
            lang = lang
        )
        context.contentResolver.openOutputStream(targetUri)?.use { os ->
            FileInputStream(tempPdf).use { input ->
                input.copyTo(os)
            }
            os.flush()
            true
        } ?: false
    }.getOrDefault(false)

    private fun writeMinimalPdfFallback(outFile: File, content: String) {
        val lines = content.lines().take(48).map { line ->
            line.replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)")
        }
        val streamBody = buildString {
            appendLine("BT")
            appendLine("/F1 10 Tf")
            appendLine("42 800 Td")
            appendLine("14 TL")
            lines.forEach { line ->
                appendLine("($line) Tj T*")
            }
            appendLine("ET")
        }
        val pdfBytes = buildString {
            appendLine("%PDF-1.4")
            appendLine("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj")
            appendLine("2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj")
            appendLine("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >> endobj")
            appendLine("4 0 obj << /Length ${streamBody.toByteArray(Charsets.ISO_8859_1).size} >> stream")
            append(streamBody)
            appendLine("endstream endobj")
            appendLine("5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj")
            appendLine("trailer << /Root 1 0 R >>")
            appendLine("%%EOF")
        }
        outFile.writeText(pdfBytes, Charsets.ISO_8859_1)
    }

    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                txt("Mes notes Culte et Étude", "My Worship & Study Notes", "Mis notas de Adoración y Estudio", lang)
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }

    fun printPdfFile(
        context: Context,
        pdfFile: File,
        lang: AppLanguage = LanguagePreferences.currentLanguage,
        jobName: String = txt("Notes Culte et Étude", "Worship & Study Notes", "Notas Adoración y Estudio", lang)
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(
                context,
                txt(
                    "Service d'impression non disponible.",
                    "Print service unavailable.",
                    "Servicio de impresión no disponible.",
                    lang
                ),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    fun buildSpouseShareMessage(
        session: StudySessionEntity,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        val label = if (session.profileType == "family") {
            txt("Culte familial", "Family Worship", "Adoración en familia", lang)
        } else {
            txt("Étude personnelle", "Personal Study", "Estudio personal", lang)
        }
        val monthLoc = AppDateLocalization.formatMonthYear(session.year, session.month, lang).ifBlank { session.monthName }
        val dateLoc = AppDateLocalization.formatShortDateFromIso(session.mondayDateIso, session.mondayDateShortFr, lang)
        val objLoc = StudyContentLocalization.translateObjective(session.objective, lang)
        val themeLoc = StudyContentLocalization.translateTheme(session.theme, lang)
        val refsLoc = StudyContentLocalization.translateReferences(session.references, lang)
        val jwUrl = JwOrgContentService.buildSearchUrl(themeLoc, lang)
        val weekWord = txt("Semaine", "Week", "Semana", lang)
        val programWord = txt("Programme", "Schedule", "Programa", lang)
        return buildString {
            appendLine("📖 $programWord $label — $monthLoc ($weekWord ${session.week}, $dateLoc)")
            appendLine("• ${txt("Objectif", "Goal", "Objetivo", lang)} : $objLoc")
            appendLine("• ${txt("Thème", "Theme", "Tema", lang)} : $themeLoc")
            if (refsLoc.isNotBlank()) {
                appendLine("• ${txt("Références", "References", "Referencias", lang)} : $refsLoc")
            }
            if (session.chosenArticle.isNotBlank()) {
                appendLine("• ${txt("Article choisi", "Selected material", "Material elegido", lang)} : ${session.chosenArticle}")
            }
            if (session.notes.isNotBlank()) {
                appendLine("• ${txt("Notes", "Notes", "Notas", lang)} : ${session.notes}")
            }
            appendLine("🔗 ${txt("Rechercher sur jw.org", "Search on jw.org", "Buscar en jw.org", lang)} : $jwUrl")
        }.trim()
    }

    fun buildMonthSpouseShareMessage(
        monthName: String,
        sessions: List<StudySessionEntity>,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): String {
        val first = sessions.firstOrNull()
        val label = if (first?.profileType == "family") {
            txt("Culte familial", "Family Worship", "Adoración en familia", lang)
        } else {
            txt("Étude personnelle", "Personal Study", "Estudio personal", lang)
        }
        val monthLoc = if (first != null) {
            AppDateLocalization.formatMonthYear(first.year, first.month, lang).ifBlank { monthName }
        } else monthName
        val wPrefix = txt("S", "W", "S", lang)
        val refWord = txt("Réf", "Ref", "Ref", lang)
        val artWord = txt("Article", "Material", "Material", lang)
        val programWord = txt("Programme", "Schedule", "Programa", lang)
        return buildString {
            appendLine("📅 $programWord $label — $monthLoc")
            appendLine()
            sessions.sortedBy { it.week }.forEach { s ->
                val done = if (s.isCompleted) "✅" else "⬜"
                val dateLoc = AppDateLocalization.formatShortDateFromIso(s.mondayDateIso, s.mondayDateShortFr, lang)
                val objLoc = StudyContentLocalization.translateObjective(s.objective, lang)
                val themeLoc = StudyContentLocalization.translateTheme(s.theme, lang)
                val refsLoc = StudyContentLocalization.translateReferences(s.references, lang)
                appendLine("$done $wPrefix${s.week} ($dateLoc) [$objLoc] : $themeLoc")
                if (refsLoc.isNotBlank()) appendLine("   $refWord : $refsLoc")
                if (s.chosenArticle.isNotBlank()) appendLine("   $artWord : ${s.chosenArticle}")
            }
        }.trim()
    }

    fun shareTextMessage(
        context: Context,
        message: String,
        packageHint: String? = null,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ) {
        val chooserTitle = txt(
            "Partager avec mon conjoint",
            "Share with my spouse",
            "Compartir con mi cónyuge",
            lang
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            putExtra(
                Intent.EXTRA_SUBJECT,
                txt("Programme d'étude Culte & Étude", "Worship & Study Schedule", "Programa de Adoración y Estudio", lang)
            )
            if (!packageHint.isNullOrBlank()) {
                setPackage(packageHint)
            }
        }
        try {
            if (packageHint != null) {
                context.startActivity(sendIntent)
            } else {
                context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
            }
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(fallback, chooserTitle))
        }
    }

    fun sendSmsToSpouse(
        context: Context,
        message: String,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
            putExtra("sms_body", message)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            shareTextMessage(context, message, lang = lang)
        }
    }

    fun copyToClipboard(
        context: Context,
        label: String,
        text: String,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(
            context,
            txt(
                "Programme copié dans le presse-papiers !",
                "Schedule copied to clipboard!",
                "¡Programa copiado al portapapeles!",
                lang
            ),
            Toast.LENGTH_SHORT
        ).show()
    }
}
