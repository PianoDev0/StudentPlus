package cz.jonas.bakaplus.ui.screens.timetable

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Environment
import android.provider.MediaStore
import cz.jonas.bakaplus.data.model.TimetableDay
import cz.jonas.bakaplus.data.model.TimetableHour
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

object TimetableExporter {

    suspend fun saveTimetablePng(
        context: Context,
        days: List<TimetableDay>,
        weekTitle: String,
        isDark: Boolean,
        isAmoled: Boolean
    ): Result<String> = withContext(Dispatchers.Default) {
        runCatching {
            val grid = buildTimetableGrid(days)
            require(grid.columns.isNotEmpty() && grid.rows.isNotEmpty()) { "Rozvrh je prázdný" }

            val scale = 2.5f
            val pad = 16f * scale
            val titleH = 38f * scale
            val dayColW = 54f * scale
            val headerH = 40f * scale
            val cell = 74f * scale
            val gap = 7f * scale

            val width = (pad * 2 + dayColW + gap + grid.columns.size * cell + (grid.columns.size - 1) * gap).toInt()
            val height = (pad * 2 + titleH + headerH + gap + grid.rows.size * cell + (grid.rows.size - 1) * gap).toInt()

            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when {
                    !isDark -> Color.parseColor("#F4F4F5")
                    isAmoled -> Color.BLACK
                    else -> Color.parseColor("#141414")
                }
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) Color.WHITE else Color.parseColor("#0F172A")
                textSize = 16f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Student+ • $weekTitle", pad, pad + 22f * scale, titlePaint)

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.2f * scale
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
            }

            val topY = pad + titleH
            val startX = pad + dayColW + gap

            // Header columns
            grid.columns.forEachIndexed { cIdx, col ->
                val x = startX + cIdx * (cell + gap)
                val rect = RectF(x, topY, x + cell, topY + headerH)
                cardPaint.color = if (isDark) Color.parseColor("#1E1E24") else Color.parseColor("#E2E8F0")
                canvas.drawRoundRect(rect, 9f * scale, 9f * scale, cardPaint)

                labelPaint.color = if (isDark) Color.parseColor("#CBD5E1") else Color.parseColor("#334155")
                labelPaint.textSize = 11.5f * scale
                canvas.drawText(col.label, rect.centerX(), rect.top + 16f * scale, labelPaint)

                subPaint.color = if (isDark) Color.parseColor("#94A3B8") else Color.parseColor("#64748B")
                subPaint.textSize = 8.5f * scale
                val clock = "${col.beginTime}${if (col.endTime.isNotEmpty()) "–${col.endTime}" else ""}"
                canvas.drawText(clock, rect.centerX(), rect.top + 30f * scale, subPaint)
            }

            // Rows
            grid.rows.forEachIndexed { rIdx, (day, cells) ->
                val y = topY + headerH + gap + rIdx * (cell + gap)
                val dayRect = RectF(pad, y, pad + dayColW, y + cell)
                cardPaint.color = if (isDark) Color.parseColor("#1A1A20") else Color.parseColor("#E2E8F0")
                canvas.drawRoundRect(dayRect, 11f * scale, 11f * scale, cardPaint)

                labelPaint.color = if (isDark) Color.parseColor("#E2E8F0") else Color.parseColor("#1E293B")
                labelPaint.textSize = 12.5f * scale
                canvas.drawText(day.dayName.take(2), dayRect.centerX(), dayRect.centerY() - 2f * scale, labelPaint)
                val dayNum = day.date?.split("-")?.getOrNull(2)?.toIntOrNull()?.toString().orEmpty()
                if (dayNum.isNotEmpty()) {
                    subPaint.color = if (isDark) Color.parseColor("#94A3B8") else Color.parseColor("#64748B")
                    subPaint.textSize = 9.5f * scale
                    canvas.drawText("$dayNum.", dayRect.centerX(), dayRect.centerY() + 13f * scale, subPaint)
                }

                if (day.isHoliday || cells.isEmpty()) {
                    val holRect = RectF(startX, y, width - pad, y + cell)
                    cardPaint.color = if (isDark) Color.parseColor("#18181D") else Color.parseColor("#F1F5F9")
                    canvas.drawRoundRect(holRect, 11f * scale, 11f * scale, cardPaint)
                    labelPaint.color = if (isDark) Color.parseColor("#94A3B8") else Color.parseColor("#64748B")
                    labelPaint.textSize = 12f * scale
                    canvas.drawText(day.description.ifBlank { "Volno" }, holRect.centerX(), holRect.centerY() + 4f * scale, labelPaint)
                } else {
                    cells.forEachIndexed { cIdx, group ->
                        val x = startX + cIdx * (cell + gap)
                        val rect = RectF(x, y, x + cell, y + cell)
                        val h: TimetableHour? = group?.firstOrNull()
                        if (h == null || (h.isEmpty && h.change == null)) {
                            strokePaint.color = if (isDark) Color.parseColor("#2A2A32") else Color.parseColor("#CBD5E1")
                            canvas.drawRoundRect(rect, 11f * scale, 11f * scale, strokePaint)
                        } else {
                            val canceled = isHourCanceledPublic(h)
                            val changed = h.change != null && !canceled
                            when {
                                canceled -> {
                                    cardPaint.color = if (isDark) Color.parseColor("#143022") else Color.parseColor("#D1FAE5")
                                    labelPaint.color = if (isDark) Color.parseColor("#4ADE80") else Color.parseColor("#047857")
                                }
                                changed -> {
                                    cardPaint.color = if (isDark) Color.parseColor("#35181C") else Color.parseColor("#FFE4E6")
                                    labelPaint.color = if (isDark) Color.parseColor("#F87171") else Color.parseColor("#BE123C")
                                }
                                h.recorded -> {
                                    cardPaint.color = if (isDark) Color.parseColor("#10293B") else Color.parseColor("#E0F2FE")
                                    labelPaint.color = if (isDark) Color.parseColor("#7DD3FC") else Color.parseColor("#075985")
                                }
                                else -> {
                                    cardPaint.color = if (isDark) Color.parseColor("#222228") else Color.WHITE
                                    labelPaint.color = if (isDark) Color.WHITE else Color.parseColor("#0F172A")
                                }
                            }
                            canvas.drawRoundRect(rect, 11f * scale, 11f * scale, cardPaint)
                            labelPaint.textSize = 14f * scale
                            val title = if (canceled) "Odpadá" else getTileSubjectPublic(h)
                            canvas.drawText(title.take(7), rect.centerX(), rect.centerY() + 4f * scale, labelPaint)
                            if (!canceled && h.room.isNotBlank()) {
                                subPaint.color = labelPaint.color
                                subPaint.alpha = 165
                                subPaint.textSize = 9.5f * scale
                                canvas.drawText(h.room, rect.centerX(), rect.bottom - 9f * scale, subPaint)
                            }
                        }
                    }
                }
            }

            withContext(Dispatchers.IO) {
                val fileName = "rozvrh_${System.currentTimeMillis()}.png"
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/StudentPlus")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IOException("Nelze vytvořit soubor v Galerii")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        throw IOException("Export PNG selhal")
                    }
                } ?: throw IOException("Nelze zapsat obrázek")
                bmp.recycle()
                fileName
            }
        }
    }
}
