package com.zororead.app.ui.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File

/**
 * Generates a crisp 1080x1350 PNG quote card suitable for WhatsApp / Instagram Stories
 * and launches Android's native share sheet.
 */
object QuoteCardGenerator {

    fun shareQuoteCard(
        context: Context,
        quote: String,
        bookTitle: String,
        author: String,
        note: String? = null,
        accentColorHex: Int = 0xFFF2B66D.toInt()
    ) {
        val width = 1080
        val height = 1350
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Deep literary gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF0E1117.toInt(), 0xFF1D2233.toInt(), 0xFF141118.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle outer border frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (accentColorHex and 0x00FFFFFF) or 0x55000000
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(56f, 56f, width - 56f, height - 56f, 36f, 36f, framePaint)

        // Decorative opening quote mark
        val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColorHex
            textSize = 180f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("“", 104f, 250f, markPaint)

        // Quote body
        val cleanQuote = quote.trim().take(360)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF4F1EA.toInt()
            textSize = if (cleanQuote.length > 220) 40f else 48f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val maxW = width - 216
        val quoteLayout = StaticLayout.Builder
            .obtain(cleanQuote, 0, cleanQuote.length, textPaint, maxW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(14f, 1.15f)
            .build()

        canvas.save()
        canvas.translate(108f, 280f)
        quoteLayout.draw(canvas)
        canvas.restore()

        var cursorY = 280f + quoteLayout.height + 56f

        if (!note.isNullOrBlank()) {
            val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColorHex
                textSize = 30f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            }
            val noteLayout = StaticLayout.Builder
                .obtain("Note: ${note.take(140)}", 0, note.take(140).length + 6, notePaint, maxW)
                .build()
            canvas.save()
            canvas.translate(108f, cursorY)
            noteLayout.draw(canvas)
            canvas.restore()
            cursorY += noteLayout.height + 40f
        }

        // Divider line
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColorHex
            strokeWidth = 5f
        }
        canvas.drawLine(108f, height - 290f, 260f, height - 290f, linePaint)

        // Book title & author
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF4F1EA.toInt()
            textSize = 38f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText(bookTitle.take(36), 108f, height - 220f, titlePaint)

        val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFA9B1C1.toInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(author.take(40), 108f, height - 172f, authorPaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (accentColorHex and 0x00FFFFFF) or 0xCC000000.toInt()
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("ZoroRead • By @I914900HX", 108f, height - 104f, footerPaint)

        val outDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val outFile = File(outDir, "zororead_quote.png")
        outFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "\"$cleanQuote\" — $bookTitle ($author)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Quote Card"))
    }
}
