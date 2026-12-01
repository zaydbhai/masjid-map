package com.example.sharing

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.ArabicFontOption
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin

enum class ShareCardStyle(val label: String) {
    PARCHMENT("Ivory Parchment"),
    EMERALD("Royal Emerald")
}

data class ShareCardPayload(
    val categoryBadge: String,
    val title: String,
    val arabicText: String? = null,
    val secondaryHeading: String? = null,
    val bodyText: String,
    val isBodyRtl: Boolean = false,
    val footerAttribution: String,
    val plainShareText: String
)

/**
 * Renders high-resolution Islamic share cards (1080×1350 PNG) using crisp procedural geometric
 * Khatam lattice, double-ruled illumination borders, and corner Rub el Hizb medallions.
 */
object IslamicShareCardGenerator {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350

    fun renderBitmap(
        context: Context,
        payload: ShareCardPayload,
        style: ShareCardStyle = ShareCardStyle.PARCHMENT,
        arabicFontOption: ArabicFontOption = ArabicFontOption.AMIRI
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val isDark = style == ShareCardStyle.EMERALD

        // 1. Crisp geometric illumination backdrop (zero raster JPEG noise)
        drawGeometricIlluminationBackground(canvas, isDark)

        // 2. Calm inner reading card with subtle gold double-frame
        val scrimRect = RectF(76f, 118f, WIDTH - 76f, HEIGHT - 118f)
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) Color.argb(226, 6, 52, 38) else Color.argb(238, 252, 249, 242)
        }
        canvas.drawRoundRect(scrimRect, 38f, 38f, scrimPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = if (isDark) Color.argb(145, 227, 190, 102) else Color.argb(130, 156, 109, 26)
        }
        canvas.drawRoundRect(scrimRect, 38f, 38f, borderPaint)

        val innerTrimRect = RectF(
            scrimRect.left + 12f,
            scrimRect.top + 12f,
            scrimRect.right - 12f,
            scrimRect.bottom - 12f
        )
        val innerTrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = if (isDark) Color.argb(72, 227, 190, 102) else Color.argb(70, 156, 109, 26)
        }
        canvas.drawRoundRect(innerTrimRect, 30f, 30f, innerTrimPaint)

        // Corner Rub el Hizb medallions on the card frame
        val medallionColor = if (isDark) Color.argb(145, 227, 190, 102) else Color.argb(135, 156, 109, 26)
        val cornerOffsets = listOf(
            scrimRect.left + 36f to scrimRect.top + 36f,
            scrimRect.right - 36f to scrimRect.top + 36f,
            scrimRect.left + 36f to scrimRect.bottom - 36f,
            scrimRect.right - 36f to scrimRect.bottom - 36f
        )
        val medallionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 1.8f
            color = medallionColor
        }
        cornerOffsets.forEach { (cx, cy) ->
            canvas.drawPath(buildEightPointStarPath(cx, cy, 15f, 7.5f), medallionPaint)
        }

        val primaryTextColor = if (isDark) Color.WHITE else Color.parseColor("#121C18")
        val mutedTextColor = if (isDark) Color.parseColor("#D6EDE3") else Color.parseColor("#3E4C46")
        val accentColor = if (isDark) Color.parseColor("#F1D28A") else Color.parseColor("#0B5B43")
        val goldColor = if (isDark) Color.parseColor("#E3BF6B") else Color.parseColor("#9C6D1A")

        val arabicTypeface = runCatching {
            ResourcesCompat.getFont(context, arabicFontOption.fontResId)
        }.getOrNull() ?: Typeface.SERIF
        val bodyTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.SANS_SERIF

        val contentLeft = 132
        val contentWidth = WIDTH - 264
        var cursorY = 176f

        // 3. Category Badge Pill
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) Color.parseColor("#083B2C") else Color.parseColor("#FFFFFF")
            textSize = 26f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val badgeLabel = payload.categoryBadge.uppercase()
        val badgeTextWidth = badgePaint.measureText(badgeLabel)
        val badgePadH = 26f
        val badgeWidth = badgeTextWidth + badgePadH * 2f
        val badgeRect = RectF(
            (WIDTH - badgeWidth) / 2f,
            cursorY,
            (WIDTH + badgeWidth) / 2f,
            cursorY + 52f
        )
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
        }
        canvas.drawRoundRect(badgeRect, 26f, 26f, badgeBgPaint)
        canvas.drawText(
            badgeLabel,
            badgeRect.left + badgePadH,
            badgeRect.top + 35f,
            badgePaint
        )
        cursorY += 86f

        // 4. Title
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 36f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder.obtain(payload.title, 0, payload.title.length, titlePaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()
        drawLayout(canvas, titleLayout, contentLeft.toFloat(), cursorY)
        cursorY += titleLayout.height + 24f

        // Measure remaining height for Arabic + Body
        val footerReserve = 128f
        val bottomLimit = scrimRect.bottom - footerReserve
        val availableHeight = (bottomLimit - cursorY).coerceAtLeast(240f)

        val arabicText = payload.arabicText?.trim().orEmpty()
        val secondaryHeading = payload.secondaryHeading?.trim().orEmpty()
        val bodyText = payload.bodyText.trim()

        // 5. Arabic Text (auto-sized smoothly to fit long verses cleanly)
        if (arabicText.isNotEmpty()) {
            val arabicMaxHeight = if (bodyText.isNotEmpty()) availableHeight * 0.46f else availableHeight * 0.85f
            var arabicSize = when {
                arabicText.length > 260 -> 38f
                arabicText.length > 150 -> 44f
                else -> 54f
            }
            var arabicLayout: StaticLayout
            do {
                val ap = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = primaryTextColor
                    textSize = arabicSize
                    typeface = arabicTypeface
                }
                arabicLayout = StaticLayout.Builder.obtain(arabicText, 0, arabicText.length, ap, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(6f, 1.35f)
                    .build()
                if (arabicLayout.height <= arabicMaxHeight || arabicSize <= 28f) break
                arabicSize -= 3f
            } while (true)

            drawLayout(canvas, arabicLayout, contentLeft.toFloat(), cursorY)
            cursorY += arabicLayout.height + 24f
        }

        // Ornamental geometric divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor.let { Color.argb(150, Color.red(it), Color.green(it), Color.blue(it)) }
            strokeWidth = 2f
        }
        val divHalf = 115f
        canvas.drawLine(WIDTH / 2f - divHalf, cursorY, WIDTH / 2f - 14f, cursorY, divPaint)
        canvas.drawLine(WIDTH / 2f + 14f, cursorY, WIDTH / 2f + divHalf, cursorY, divPaint)
        canvas.drawPath(
            buildEightPointStarPath(WIDTH / 2f, cursorY, 8f, 4f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldColor }
        )
        cursorY += 28f

        // 6. Optional secondary heading (e.g., narrator)
        if (secondaryHeading.isNotEmpty()) {
            val secPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 27f
                typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            }
            val secLayout = StaticLayout.Builder.obtain(secondaryHeading, 0, secondaryHeading.length, secPaint, contentWidth)
                .setAlignment(if (payload.isBodyRtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .build()
            drawLayout(canvas, secLayout, contentLeft.toFloat(), cursorY)
            cursorY += secLayout.height + 16f
        }

        // 7. Body text (English or RTL Urdu translation / Hadith / Dua / Masjid timings)
        if (bodyText.isNotEmpty()) {
            val remainingForBody = (bottomLimit - cursorY).coerceAtLeast(120f)
            var bodySize = when {
                bodyText.length > 480 -> 26f
                bodyText.length > 260 -> 30f
                else -> 34f
            }
            var bodyLayout: StaticLayout
            do {
                val bp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = mutedTextColor
                    textSize = bodySize
                    typeface = if (payload.isBodyRtl) arabicTypeface else bodyTypeface
                }
                bodyLayout = StaticLayout.Builder.obtain(bodyText, 0, bodyText.length, bp, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(4f, if (payload.isBodyRtl) 1.45f else 1.32f)
                    .build()
                if (bodyLayout.height <= remainingForBody || bodySize <= 21f) break
                bodySize -= 2f
            } while (true)

            val maxLinesFit = ((remainingForBody / (bodyLayout.height.toFloat() / bodyLayout.lineCount.coerceAtLeast(1))).toInt())
                .coerceAtLeast(2)
            val finalLayout = if (bodyLayout.height > remainingForBody) {
                val bp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = mutedTextColor
                    textSize = bodySize
                    typeface = if (payload.isBodyRtl) arabicTypeface else bodyTypeface
                }
                StaticLayout.Builder.obtain(bodyText, 0, bodyText.length, bp, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(4f, if (payload.isBodyRtl) 1.45f else 1.32f)
                    .setMaxLines(maxLinesFit)
                    .setEllipsize(android.text.TextUtils.TruncateAt.END)
                    .build()
            } else {
                bodyLayout
            }

            drawLayout(canvas, finalLayout, contentLeft.toFloat(), cursorY)
        }

        // 8. Footer Attribution
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 24f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
        }
        val footerLayout = StaticLayout.Builder.obtain(
            payload.footerAttribution,
            0,
            payload.footerAttribution.length,
            footerPaint,
            contentWidth
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()
        drawLayout(canvas, footerLayout, contentLeft.toFloat(), scrimRect.bottom - 88f)

        return bitmap
    }

    private fun drawGeometricIlluminationBackground(canvas: Canvas, isDark: Boolean) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                WIDTH.toFloat(),
                HEIGHT.toFloat(),
                if (isDark) Color.parseColor("#0D6248") else Color.parseColor("#FAF6EC"),
                if (isDark) Color.parseColor("#04291E") else Color.parseColor("#EDE3CE"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Subtle radial glow behind center card
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                WIDTH / 2f,
                HEIGHT * 0.42f,
                WIDTH * 0.65f,
                if (isDark) Color.argb(65, 22, 138, 102) else Color.argb(90, 255, 252, 245),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), glowPaint)

        // Crisp tiled Khatam 8-point geometric lattice
        val latticePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = if (isDark) Color.argb(46, 227, 190, 102) else Color.argb(42, 156, 109, 26)
        }
        val cell = 135f
        var y = 0f
        while (y <= HEIGHT + cell) {
            var x = 0f
            while (x <= WIDTH + cell) {
                canvas.drawPath(buildEightPointStarPath(x, y, 44f, 19f), latticePaint)
                canvas.drawCircle(x, y, 8f, latticePaint)
                x += cell
            }
            y += cell
        }

        // Outer architectural frame border
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = if (isDark) Color.argb(120, 227, 190, 102) else Color.argb(110, 156, 109, 26)
        }
        canvas.drawRoundRect(RectF(34f, 34f, WIDTH - 34f, HEIGHT - 34f), 48f, 48f, outerBorder)

        // Top arch crest motif above the reading card
        val crestPath = Path().apply {
            moveTo(WIDTH / 2f - 120f, 118f)
            cubicTo(WIDTH / 2f - 70f, 68f, WIDTH / 2f - 26f, 64f, WIDTH / 2f, 52f)
            cubicTo(WIDTH / 2f + 26f, 64f, WIDTH / 2f + 70f, 68f, WIDTH / 2f + 120f, 118f)
        }
        canvas.drawPath(crestPath, outerBorder)
        canvas.drawPath(
            buildEightPointStarPath(WIDTH / 2f, 84f, 13f, 6f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) Color.argb(175, 227, 190, 102) else Color.argb(165, 156, 109, 26)
            }
        )
    }

    private fun buildEightPointStarPath(cx: Float, cy: Float, outerR: Float, innerR: Float): Path {
        val path = Path()
        val points = 16
        val step = (Math.PI * 2.0 / points)
        for (i in 0 until points) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = i * step - Math.PI / 2.0
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    fun exportAndShareImage(
        context: Context,
        payload: ShareCardPayload,
        style: ShareCardStyle,
        arabicFontOption: ArabicFontOption
    ) {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - 3_600_000L
        dir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) file.delete()
        }

        val outFile = File(dir, "islamic_card_${System.currentTimeMillis()}.png")
        val bmp = renderBitmap(context, payload, style, arabicFontOption)
        try {
            FileOutputStream(outFile).use { stream ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, stream)
            }
        } finally {
            bmp.recycle()
        }

        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, payload.plainShareText)
            clipData = ClipData.newUri(context.contentResolver, payload.title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Share ${payload.categoryBadge}"))
        }
    }

    fun sharePlainText(context: Context, payload: ShareCardPayload) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, payload.plainShareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Share ${payload.categoryBadge}"))
        }
    }

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}
