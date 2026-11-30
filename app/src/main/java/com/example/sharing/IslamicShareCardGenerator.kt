package com.example.sharing

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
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
 * Renders high-resolution Islamic share cards (1080×1350 PNG) compositing bundled Islamic
 * geometric/architectural artwork with a calm translucent center scrim so text stays crystal-clear.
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

        // 1. Background Islamic artwork scaled center-crop
        val bgRes = when (style) {
            ShareCardStyle.PARCHMENT -> R.drawable.img_islamic_share_card
            ShareCardStyle.EMERALD -> R.drawable.img_islamic_hero_arch
        }
        val bgBmp = runCatching {
            BitmapFactory.decodeResource(context.resources, bgRes)
        }.getOrNull()

        if (bgBmp != null) {
            drawCenterCropBitmap(canvas, bgBmp, WIDTH, HEIGHT)
            bgBmp.recycle()
        } else {
            canvas.drawColor(
                if (style == ShareCardStyle.PARCHMENT) Color.parseColor("#FAF7F0") else Color.parseColor("#0B5B43")
            )
        }

        // 2. Calm translucent inner reading card so background art frames the card without interfering
        val isDark = style == ShareCardStyle.EMERALD
        val scrimRect = RectF(76f, 118f, WIDTH - 76f, HEIGHT - 118f)
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) Color.argb(198, 7, 64, 47) else Color.argb(214, 252, 249, 243)
        }
        canvas.drawRoundRect(scrimRect, 42f, 42f, scrimPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = if (isDark) Color.argb(110, 212, 175, 92) else Color.argb(115, 156, 109, 26)
        }
        canvas.drawRoundRect(scrimRect, 42f, 42f, borderPaint)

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

        // Ornamental divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor.let { Color.argb(145, Color.red(it), Color.green(it), Color.blue(it)) }
            strokeWidth = 2f
        }
        val divHalf = 110f
        canvas.drawLine(WIDTH / 2f - divHalf, cursorY, WIDTH / 2f + divHalf, cursorY, divPaint)
        canvas.drawCircle(WIDTH / 2f, cursorY, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldColor })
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

    fun exportAndShareImage(
        context: Context,
        payload: ShareCardPayload,
        style: ShareCardStyle,
        arabicFontOption: ArabicFontOption
    ) {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        // Prune old share cards (> 1 hour)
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

    private fun drawCenterCropBitmap(canvas: Canvas, src: Bitmap, dstW: Int, dstH: Int) {
        val srcRatio = src.width.toFloat() / src.height.toFloat().coerceAtLeast(1f)
        val dstRatio = dstW.toFloat() / dstH.toFloat()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (src.height * dstRatio).toInt().coerceAtMost(src.width)
            val left = (src.width - cropW) / 2
            Rect(left, 0, left + cropW, src.height)
        } else {
            val cropH = (src.width / dstRatio).toInt().coerceAtMost(src.height)
            val top = (src.height - cropH) / 2
            Rect(0, top, src.width, top + cropH)
        }
        val dstRect = Rect(0, 0, dstW, dstH)
        canvas.drawBitmap(src, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
    }
}
