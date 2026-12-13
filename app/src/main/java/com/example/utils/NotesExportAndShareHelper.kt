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
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NotesExportAndShareHelper {

    /**
     * Génère le texte structuré complet des notes personnelles (Plan biblique + Culte familial + Étude individuelle).
     */
    fun buildFormattedNotesText(
        bibleNotes: List<BibleReadingEntity>,
        familyNotes: List<StudySessionEntity>,
        personalNotes: List<StudySessionEntity>,
        calendarNotes: List<BibleCalendarNoteEntity> = emptyList(),
        themeMaterialNotes: List<ThemeMaterialNoteEntity> = emptyList()
    ): String {
        val dateStr = SimpleDateFormat("dd/MM/yyyy à HH:mm", Locale.FRENCH).format(Date())
        val sb = StringBuilder()
        sb.appendLine("==================================================")
        sb.appendLine("   CULTE ET ÉTUDE - JOURNAL DE NOTES PERSONNELLES")
        sb.appendLine("==================================================")
        sb.appendLine("Exporté le $dateStr")
        sb.appendLine()

        sb.appendLine("1. NOTES DE LECTURE DE LA BIBLE (${bibleNotes.size})")
        sb.appendLine("--------------------------------------------------")
        if (bibleNotes.isEmpty()) {
            sb.appendLine("Aucune note enregistrée pour la lecture biblique.")
        } else {
            bibleNotes.forEach { r ->
                val status = if (r.isCompleted) "[Lu ✓]" else "[À lire]"
                sb.appendLine("• Lecture #${r.id} : ${r.book} ${r.chapters} $status (${r.sectionName})")
                sb.appendLine("  Réflexion : ${r.notes?.trim().orEmpty()}")
                sb.appendLine()
            }
        }
        sb.appendLine()

        if (calendarNotes.isNotEmpty()) {
            sb.appendLine("1B. NOTES PAR CHAPITRE & DATE DU CALENDRIER (${calendarNotes.size})")
            sb.appendLine("--------------------------------------------------")
            calendarNotes.forEach { n ->
                val header = if (n.targetType == BibleCalendarNoteEntity.TYPE_CHAPTER && n.chapterLabel.isNotBlank()) {
                    "Chapitre : ${n.chapterLabel} (${n.dateIso})"
                } else {
                    "Date du calendrier : ${n.dateIso}"
                }
                sb.appendLine("• $header")
                sb.appendLine("  Note : ${n.content.trim()}")
                sb.appendLine()
            }
            sb.appendLine()
        }

        sb.appendLine("2. CULTE FAMILIAL - CE QUE NOUS AVONS APPRIS (${familyNotes.size})")
        sb.appendLine("--------------------------------------------------")
        if (familyNotes.isEmpty()) {
            sb.appendLine("Aucune note enregistrée pour le culte familial.")
        } else {
            familyNotes.forEach { s ->
                val status = if (s.isCompleted) "[Fait ✓]" else "[Prévu]"
                sb.appendLine("• ${s.monthName} (Semaine ${s.week} - ${s.mondayDateShortFr}) $status")
                sb.appendLine("  Thème : ${s.theme} (${s.objective})")
                if (s.chosenArticle.isNotBlank()) {
                    sb.appendLine("  Article choisi : ${s.chosenArticle}")
                }
                sb.appendLine("  Ce que nous avons appris : ${s.notes.trim()}")
                sb.appendLine()
            }
        }
        sb.appendLine()

        sb.appendLine("3. ÉTUDE INDIVIDUELLE - MES NOTES (${personalNotes.size})")
        sb.appendLine("--------------------------------------------------")
        if (personalNotes.isEmpty()) {
            sb.appendLine("Aucune note enregistrée pour l'étude individuelle.")
        } else {
            personalNotes.forEach { s ->
                val status = if (s.isCompleted) "[Fait ✓]" else "[Prévu]"
                sb.appendLine("• ${s.monthName} (Semaine ${s.week} - ${s.mondayDateShortFr}) $status")
                sb.appendLine("  Thème : ${s.theme} (${s.objective})")
                if (s.chosenArticle.isNotBlank()) {
                    sb.appendLine("  Article choisi : ${s.chosenArticle}")
                }
                sb.appendLine("  Ce que j'ai appris : ${s.notes.trim()}")
                sb.appendLine()
            }
        }
        sb.appendLine()
        sb.appendLine("4. THÈMES & MATIÈRES - RÉFLEXIONS PERSONNELLES (${themeMaterialNotes.size})")
        sb.appendLine("--------------------------------------------------")
        if (themeMaterialNotes.isEmpty()) {
            sb.appendLine("Aucune réflexion personnelle enregistrée sur les thèmes d'étude.")
        } else {
            val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.FRENCH)
            themeMaterialNotes.forEach { n ->
                val dateNote = if (n.updatedAt > 0L) " (${fmt.format(Date(n.updatedAt))})" else ""
                sb.appendLine("• Thème : ${n.themeTitle}$dateNote")
                sb.appendLine("  Matière : ${n.materialLabel}")
                sb.appendLine("  Réflexion : ${n.noteContent.trim()}")
                sb.appendLine()
            }
        }
        return sb.toString()
    }

    /**
     * Crée un fichier .txt dans le cache et renvoie son File.
     */
    fun createTextExportFile(
        context: Context,
        bibleNotes: List<BibleReadingEntity>,
        familyNotes: List<StudySessionEntity>,
        personalNotes: List<StudySessionEntity>,
        calendarNotes: List<BibleCalendarNoteEntity> = emptyList(),
        themeMaterialNotes: List<ThemeMaterialNoteEntity> = emptyList()
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val outFile = File(exportDir, "Mes_Notes_Culte_Etude_$stamp.txt")
        val content = buildFormattedNotesText(
            bibleNotes = bibleNotes,
            familyNotes = familyNotes,
            personalNotes = personalNotes,
            calendarNotes = calendarNotes,
            themeMaterialNotes = themeMaterialNotes
        )
        outFile.writeText(content, Charsets.UTF_8)
        return outFile
    }

    /**
     * Crée un fichier PDF multi-pages via android.graphics.pdf.PdfDocument.
     */
    fun createPdfExportFile(
        context: Context,
        bibleNotes: List<BibleReadingEntity>,
        familyNotes: List<StudySessionEntity>,
        personalNotes: List<StudySessionEntity>,
        calendarNotes: List<BibleCalendarNoteEntity> = emptyList(),
        themeMaterialNotes: List<ThemeMaterialNoteEntity> = emptyList()
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val outFile = File(exportDir, "Mes_Notes_Culte_Etude_$stamp.pdf")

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
                        canvas.drawText("Page $pageNumber", pageWidth - margin - 40f, pageHeight - 20f, mutedPaint)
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

            // En-tête du document PDF
            val dateStr = SimpleDateFormat("dd MMMM yyyy", Locale.FRENCH).format(Date())
            canvas.drawText("Culte et Étude — Journal de Notes", margin, y, titlePaint)
            y += 18f
            canvas.drawText("Généré hors-ligne le $dateStr", margin, y, mutedPaint)
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 20f

            // Section 1 : Notes de lecture biblique
            ensureSpace(32f)
            canvas.drawText("1. Notes de lecture biblique (${bibleNotes.size})", margin, y, sectionPaint)
            y += 18f
            if (bibleNotes.isEmpty()) {
                drawWrappedText("Aucune note personnelle sur le plan de lecture.", mutedPaint)
            } else {
                bibleNotes.forEach { r ->
                    ensureSpace(36f)
                    val badge = if (r.isCompleted) "✓ Lu" else "À lire"
                    drawWrappedText("#${r.id} • ${r.book} ${r.chapters} ($badge — ${r.sectionName})", boldBodyPaint)
                    drawWrappedText(r.notes?.trim().orEmpty(), bodyPaint, indent = 12f)
                    y += 6f
                }
            }

            if (calendarNotes.isNotEmpty()) {
                y += 10f
                ensureSpace(32f)
                canvas.drawText("Notes par chapitre & date du calendrier (${calendarNotes.size})", margin, y, sectionPaint)
                y += 18f
                calendarNotes.forEach { n ->
                    ensureSpace(34f)
                    val heading = if (n.targetType == BibleCalendarNoteEntity.TYPE_CHAPTER && n.chapterLabel.isNotBlank()) {
                        "${n.chapterLabel} (${n.dateIso})"
                    } else {
                        "Date : ${n.dateIso}"
                    }
                    drawWrappedText(heading, boldBodyPaint)
                    drawWrappedText(n.content.trim(), bodyPaint, indent = 12f)
                    y += 6f
                }
            }

            y += 10f
            // Section 2 : Culte familial
            ensureSpace(32f)
            canvas.drawText("2. Culte familial (${familyNotes.size})", margin, y, sectionPaint)
            y += 18f
            if (familyNotes.isEmpty()) {
                drawWrappedText("Aucune note enregistrée pour le culte familial.", mutedPaint)
            } else {
                familyNotes.forEach { s ->
                    ensureSpace(40f)
                    drawWrappedText("${s.monthName} (S${s.week}) — ${s.theme}", boldBodyPaint)
                    if (s.chosenArticle.isNotBlank()) {
                        drawWrappedText("Article : ${s.chosenArticle}", mutedPaint, indent = 12f)
                    }
                    drawWrappedText("Ce que nous avons appris : ${s.notes.trim()}", bodyPaint, indent = 12f)
                    y += 6f
                }
            }

            y += 10f
            // Section 3 : Étude individuelle
            ensureSpace(32f)
            canvas.drawText("3. Étude individuelle (${personalNotes.size})", margin, y, sectionPaint)
            y += 18f
            if (personalNotes.isEmpty()) {
                drawWrappedText("Aucune note enregistrée pour l'étude individuelle.", mutedPaint)
            } else {
                personalNotes.forEach { s ->
                    ensureSpace(40f)
                    drawWrappedText("${s.monthName} (S${s.week}) — ${s.theme}", boldBodyPaint)
                    if (s.chosenArticle.isNotBlank()) {
                        drawWrappedText("Article : ${s.chosenArticle}", mutedPaint, indent = 12f)
                    }
                    drawWrappedText("Ce que j'ai appris : ${s.notes.trim()}", bodyPaint, indent = 12f)
                    y += 6f
                }
            }

            y += 10f
            // Section 4 : Thèmes & Matières — Réflexions personnelles
            ensureSpace(32f)
            canvas.drawText("4. Thèmes & Matières (${themeMaterialNotes.size})", margin, y, sectionPaint)
            y += 18f
            if (themeMaterialNotes.isEmpty()) {
                drawWrappedText("Aucune réflexion personnelle enregistrée sur les thèmes d'étude.", mutedPaint)
            } else {
                themeMaterialNotes.forEach { n ->
                    ensureSpace(40f)
                    drawWrappedText(n.themeTitle, boldBodyPaint)
                    drawWrappedText("Matière : ${n.materialLabel}", mutedPaint, indent = 12f)
                    drawWrappedText("Réflexion : ${n.noteContent.trim()}", bodyPaint, indent = 12f)
                    y += 6f
                }
            }

                canvas.drawText("Page $pageNumber", pageWidth - margin - 40f, pageHeight - 20f, mutedPaint)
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
                    themeMaterialNotes = themeMaterialNotes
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
        themeMaterialNotes: List<ThemeMaterialNoteEntity> = emptyList()
    ): Boolean = runCatching {
        val content = buildFormattedNotesText(
            bibleNotes = bibleNotes,
            familyNotes = familyNotes,
            personalNotes = personalNotes,
            calendarNotes = calendarNotes,
            themeMaterialNotes = themeMaterialNotes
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
        themeMaterialNotes: List<ThemeMaterialNoteEntity> = emptyList()
    ): Boolean = runCatching {
        val tempPdf = createPdfExportFile(
            context = context,
            bibleNotes = bibleNotes,
            familyNotes = familyNotes,
            personalNotes = personalNotes,
            calendarNotes = calendarNotes,
            themeMaterialNotes = themeMaterialNotes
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

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Mes notes Culte et Étude")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String = "Notes Culte et Étude") {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Service d'impression non disponible.", Toast.LENGTH_SHORT).show()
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

    /**
     * Formate un message prêt à partager avec son conjoint pour une séance ou un mois entier.
     */
    fun buildSpouseShareMessage(session: StudySessionEntity): String {
        val label = if (session.profileType == "family") "Culte familial" else "Étude personnelle"
        val jwUrl = JwOrgContentService.buildSearchUrl(session.theme)
        return buildString {
            appendLine("📖 Programme $label — ${session.monthName} (Semaine ${session.week}, ${session.mondayDateShortFr})")
            appendLine("• Objectif : ${session.objective}")
            appendLine("• Thème : ${session.theme}")
            if (session.references.isNotBlank()) {
                appendLine("• Références : ${session.references}")
            }
            if (session.chosenArticle.isNotBlank()) {
                appendLine("• Article choisi : ${session.chosenArticle}")
            }
            if (session.notes.isNotBlank()) {
                appendLine("• Notes : ${session.notes}")
            }
            appendLine("🔗 Rechercher sur jw.org : $jwUrl")
        }.trim()
    }

    fun buildMonthSpouseShareMessage(monthName: String, sessions: List<StudySessionEntity>): String {
        val label = if (sessions.firstOrNull()?.profileType == "family") "Culte familial" else "Étude personnelle"
        return buildString {
            appendLine("📅 Programme $label — $monthName")
            appendLine()
            sessions.sortedBy { it.week }.forEach { s ->
                val done = if (s.isCompleted) "✅" else "⬜"
                appendLine("$done S${s.week} (${s.mondayDateShortFr}) [${s.objective}] : ${s.theme}")
                if (s.references.isNotBlank()) appendLine("   Réf : ${s.references}")
                if (s.chosenArticle.isNotBlank()) appendLine("   Article : ${s.chosenArticle}")
            }
        }.trim()
    }

    fun shareTextMessage(context: Context, message: String, packageHint: String? = null) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            putExtra(Intent.EXTRA_SUBJECT, "Programme d'étude Culte & Étude")
            if (!packageHint.isNullOrBlank()) {
                setPackage(packageHint)
            }
        }
        try {
            if (packageHint != null) {
                context.startActivity(sendIntent)
            } else {
                context.startActivity(Intent.createChooser(sendIntent, "Partager avec mon conjoint"))
            }
        } catch (_: Exception) {
            // Repli vers le sélecteur générique si WhatsApp/app ciblée absente
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(fallback, "Partager avec mon conjoint"))
        }
    }

    fun sendSmsToSpouse(context: Context, message: String) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
            putExtra("sms_body", message)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            shareTextMessage(context, message)
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "Programme copié dans le presse-papiers !", Toast.LENGTH_SHORT).show()
    }
}
