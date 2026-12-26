package cz.jonas.bakaplus.ui.screens.marks

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import cz.jonas.bakaplus.data.model.CertificateMark
import cz.jonas.bakaplus.data.model.CertificateTerm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Exports a school-year classification summary ("Výpis z klasifikace") as a crisp white serif
 * PNG saved to Pictures/StudentPlus, matching the Svelte downloadCertificate() document layout.
 */
object CertificateExporter {

    private val nonDigitRegex = Regex("[^12]")

    private fun markSubjectLabel(m: CertificateMark): String =
        m.subjectName.trim().ifEmpty { m.subjectAbbrev.trim() }

    private fun semesterNumber(term: CertificateTerm): String =
        term.semester.replace(nonDigitRegex, "")

    suspend fun saveYearCertificatePng(
        context: Context,
        grade: String,
        terms: List<CertificateTerm>
    ): Result<String> = withContext(Dispatchers.Default) {
        runCatching {
            val gradeClean = grade.trim().removeSuffix(".").ifEmpty { "?" }
            val sem1 = terms.firstOrNull { semesterNumber(it) == "1" }
            val sem2 = terms.firstOrNull { semesterNumber(it) == "2" }

            val subjects = LinkedHashSet<String>()
            sem1?.marks?.forEach { m -> markSubjectLabel(m).takeIf { it.isNotEmpty() }?.let(subjects::add) }
            sem2?.marks?.forEach { m -> markSubjectLabel(m).takeIf { it.isNotEmpty() }?.let(subjects::add) }
            val subjectList = subjects.toList()
            require(subjectList.isNotEmpty()) { "Vysvědčení neobsahuje žádné známky" }

            val sem1Map = sem1?.marks?.associate { markSubjectLabel(it) to it.grade.trim() }.orEmpty()
            val sem2Map = sem2?.marks?.associate { markSubjectLabel(it) to it.grade.trim() }.orEmpty()

            // 800px logical layout rendered at 2x (1600px wide) matching Svelte html-to-image export
            val s = 2f
            val pageW = (800f * s).toInt()
            val padX = 60f * s
            val padTop = 80f * s
            val padBottom = 72f * s
            val contentW = pageW - padX * 2
            val colSubjW = contentW * 0.60f
            val colGradeW = contentW * 0.20f

            val serifRegular = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            val serifBoldItalic = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 36f * s
                typeface = serifBold
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.055f
            }
            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#333333")
                textSize = 22f * s
                typeface = serifRegular
                textAlign = Paint.Align.CENTER
            }
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 14f * s
                typeface = serifBold
                letterSpacing = 0.07f
            }
            val subjPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 16f * s
                typeface = serifBold
            }
            val gradePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 16f * s
                typeface = serifBoldItalic
                textAlign = Paint.Align.CENTER
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 18f * s
                typeface = serifBold
            }
            val footerItalicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 18f * s
                typeface = serifBoldItalic
            }
            val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#888888")
                textSize = 12f * s
                typeface = serifRegular
                textAlign = Paint.Align.CENTER
            }
            val thickLine = Paint().apply {
                color = Color.BLACK
                strokeWidth = 2f * s
            }
            val thinLine = Paint().apply {
                color = Color.parseColor("#CCCCCC")
                strokeWidth = 1f * s
            }

            // Pre-measure subject rows so wrapped names never clip or overlap
            val cellPadV = 14f * s
            val cellPadH = 8f * s
            val textW = (colSubjW - cellPadH * 2).toInt().coerceAtLeast(1)
            val rowLayouts = subjectList.map { subj ->
                val text = subj.uppercase(Locale.forLanguageTag("cs-CZ"))
                val layout = StaticLayout.Builder.obtain(text, 0, text.length, subjPaint, textW)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setIncludePad(false)
                    .setLineSpacing(2f * s, 1f)
                    .build()
                val rowH = (layout.height + cellPadV * 2).coerceAtLeast(46f * s)
                Triple(subj, layout, rowH)
            }

            val headerBlockH = 122f * s
            val tableHeaderH = 44f * s
            val rowsTotalH = rowLayouts.sumOf { it.third.toDouble() }.toFloat()
            val footerGapTop = 40f * s
            val footerRowH = 60f * s
            val captionGapTop = 52f * s
            val captionH = 20f * s
            val pageH = (padTop + headerBlockH + tableHeaderH + rowsTotalH + footerGapTop + footerRowH + captionGapTop + captionH + padBottom).toInt()

            val bmp = Bitmap.createBitmap(pageW, pageH, Bitmap.Config.ARGB_8888)
            try {
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.WHITE)

                // Title block
                var y = padTop + 34f * s
                canvas.drawText("VÝPIS Z KLASIFIKACE", pageW / 2f, y, titlePaint)
                y += 42f * s
                val subText = if (gradeClean != "?") "${gradeClean.uppercase(Locale.forLanguageTag("cs-CZ"))}. ROČNÍK" else "VYSVĚDČENÍ"
                canvas.drawText(subText, pageW / 2f, y, subtitlePaint)

                // Table header
                y = padTop + headerBlockH
                val thTextY = y + 24f * s
                headerPaint.textAlign = Paint.Align.LEFT
                canvas.drawText("PŘEDMĚT", padX + cellPadH, thTextY, headerPaint)
                headerPaint.textAlign = Paint.Align.CENTER
                canvas.drawText("1. POLOLETÍ", padX + colSubjW + colGradeW / 2f, thTextY, headerPaint)
                canvas.drawText("2. POLOLETÍ", padX + colSubjW + colGradeW + colGradeW / 2f, thTextY, headerPaint)
                y += tableHeaderH
                canvas.drawLine(padX, y, pageW - padX, y, thickLine)

                // Subject rows
                val fmGrade = gradePaint.fontMetrics
                val gradeCenterOffset = -(fmGrade.ascent + fmGrade.descent) / 2f
                rowLayouts.forEach { (subj, layout, rowH) ->
                    val rowTop = y
                    val layoutY = rowTop + (rowH - layout.height) / 2f
                    canvas.save()
                    canvas.translate(padX + cellPadH, layoutY)
                    layout.draw(canvas)
                    canvas.restore()

                    val g1 = sem1Map[subj]?.takeIf { it.isNotEmpty() } ?: "—"
                    val g2 = sem2Map[subj]?.takeIf { it.isNotEmpty() } ?: "—"
                    val gy = rowTop + rowH / 2f + gradeCenterOffset
                    canvas.drawText(g1, padX + colSubjW + colGradeW / 2f, gy, gradePaint)
                    canvas.drawText(g2, padX + colSubjW + colGradeW + colGradeW / 2f, gy, gradePaint)

                    y += rowH
                    canvas.drawLine(padX, y, pageW - padX, y, thinLine)
                }

                // Averages summary bar
                y += footerGapTop
                canvas.drawLine(padX, y, pageW - padX, y, thickLine)
                val avgY = y + 38f * s
                val avg1 = sem1?.average?.let { String.format(Locale.US, "%.2f", it) } ?: "—"
                val avg2 = sem2?.average?.let { String.format(Locale.US, "%.2f", it) } ?: "—"

                val label1 = "Průměr (1. pololetí): "
                footerPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(label1, padX + cellPadH, avgY, footerPaint)
                val label1W = footerPaint.measureText(label1)
                footerItalicPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(avg1, padX + cellPadH + label1W + 4f * s, avgY, footerItalicPaint)

                val label2 = "Průměr (2. pololetí): "
                val avg2W = footerItalicPaint.measureText(avg2)
                footerItalicPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(avg2, pageW - padX - cellPadH, avgY, footerItalicPaint)
                footerPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(label2, pageW - padX - cellPadH - avg2W - 4f * s, avgY, footerPaint)

                // Footer caption
                val dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("d. M. yyyy"))
                y += footerRowH + captionGapTop
                canvas.drawText("Vygenerováno aplikací Student+ dne $dateStr", pageW / 2f, y, captionPaint)

                withContext(Dispatchers.IO) {
                    val safeGrade = gradeClean.replace(Regex("[^0-9A-Za-z_-]"), "")
                        .ifEmpty { "vysvedceni" }
                    val fileName = "vysvedceni-$safeGrade-rocnik.png"
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/StudentPlus")
                    }
                    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: throw IOException("Nelze vytvořit soubor v Galerii")
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                                throw IOException("Export PNG selhal")
                            }
                        } ?: throw IOException("Nelze zapsat obrázek")
                    } catch (e: Exception) {
                        runCatching { context.contentResolver.delete(uri, null, null) }
                        throw e
                    }
                    fileName
                }
            } finally {
                bmp.recycle()
            }
        }
    }
}
