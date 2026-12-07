package com.acnesia.styleverse.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CollageLook(
    val style: String,
    val occasion: String,
    val score: Int,
    val clothes: List<ClothingEntity>
)

/** Produces a shareable image from the user's saved photos; it does not invent or generate garment imagery. */
object CollageExporter {
    fun create(context: Context, look: CollageLook): File {
        require(look.clothes.isNotEmpty()) { "Aucune photo n'est disponible pour ce look." }
        val width = 1024
        val height = 1536
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(247, 245, 240))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
        val ink = Color.rgb(36, 38, 35)
        val olive = Color.rgb(92, 104, 85)
        val clay = Color.rgb(179, 108, 89)

        paint.color = Color.rgb(236, 231, 222)
        canvas.drawCircle(910f, 60f, 190f, paint)
        paint.color = olive
        paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        paint.textSize = 31f
        canvas.drawText("STYLEVERSE  /  TON DRESSING", 56f, 84f, paint)
        paint.color = ink
        paint.textSize = 61f
        canvas.drawText(look.style.take(22), 56f, 155f, paint)
        paint.color = Color.rgb(101, 101, 95)
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        paint.textSize = 29f
        canvas.drawText(look.occasion.take(28), 56f, 205f, paint)

        val scoreBox = RectF(820f, 123f, 968f, 190f)
        paint.color = olive
        canvas.drawRoundRect(scoreBox, 34f, 34f, paint)
        paint.color = Color.WHITE
        paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        paint.textSize = 29f
        val scoreText = "${look.score}%"
        canvas.drawText(scoreText, scoreBox.centerX() - paint.measureText(scoreText) / 2f, scoreBox.centerY() + 10f, paint)

        val rows = (look.clothes.size + 1) / 2
        val cardHeight = if (rows >= 3) 320f else 390f
        val imageHeight = cardHeight - 78f
        val cardWidth = 454f
        val left = 56f
        val gapX = 22f
        val gapY = 20f
        val firstY = 250f
        look.clothes.take(6).forEachIndexed { index, item ->
            val row = index / 2
            val column = index % 2
            val x = left + column * (cardWidth + gapX)
            val y = firstY + row * (cardHeight + gapY)
            drawCard(canvas, paint, item, RectF(x, y, x + cardWidth, y + cardHeight), imageHeight, ink)
        }

        val footerY = 1452f
        paint.color = clay
        canvas.drawRect(56f, footerY - 38f, 130f, footerY - 33f, paint)
        paint.color = ink
        paint.textSize = 25f
        canvas.drawText("${look.clothes.size} pièces de ton dressing  ·  ${SimpleDateFormat("d MMM yyyy", Locale.FRANCE).format(Date())}", 56f, footerY + 10f, paint)
        paint.color = Color.rgb(101, 101, 95)
        paint.textSize = 20f
        canvas.drawText("Association calculée à partir de tes vêtements", 56f, footerY + 48f, paint)

        val directory = File(context.cacheDir, "shared_looks").apply { mkdirs() }
        val existing = directory.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }.orEmpty()
        val now = System.currentTimeMillis()
        existing.filter { now - it.lastModified() > 30L * 24 * 60 * 60 * 1000 }
            .forEach { it.delete() }
        existing.filter { it.exists() }.drop(19).forEach { it.delete() }
        val output = File(directory, "styleverse-look-${System.currentTimeMillis()}.png")
        FileOutputStream(output).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return output
    }

    private fun drawCard(canvas: Canvas, paint: Paint, item: ClothingEntity, card: RectF, imageHeight: Float, ink: Int) {
        paint.color = Color.WHITE
        paint.setShadowLayer(7f, 0f, 4f, 0x18000000)
        canvas.drawRoundRect(card, 28f, 28f, paint)
        paint.clearShadowLayer()
        val photo = RectF(card.left, card.top, card.right, card.top + imageHeight)
        val path = Path().apply { addRoundRect(photo, 28f, 28f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(path)
        val garment = decodePhoto(item.imagePath)
        if (garment != null) {
            val source = centerCrop(garment, photo.width(), photo.height())
            canvas.drawBitmap(garment, source, photo, paint)
            garment.recycle()
        } else {
            paint.color = Color.rgb(236, 231, 222)
            canvas.drawRect(photo, paint)
            paint.color = Color.rgb(92, 104, 85)
            paint.textSize = 25f
            canvas.drawText("Photo indisponible", photo.left + 24f, photo.centerY(), paint)
        }
        canvas.restore()
        paint.color = ink
        paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        paint.textSize = 25f
        canvas.drawText(item.name.take(27), card.left + 19f, photo.bottom + 33f, paint)
        paint.color = Color.rgb(101, 101, 95)
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        paint.textSize = 20f
        canvas.drawText("${item.category} · ${item.primaryColor}".take(35), card.left + 19f, photo.bottom + 61f, paint)
    }

    private fun decodePhoto(path: String): Bitmap? = PhotoDecoder.decode(path, maxDimension = 1800)

    private fun centerCrop(bitmap: Bitmap, targetWidth: Float, targetHeight: Float): Rect {
        val targetRatio = targetWidth / targetHeight
        val bitmapRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        return if (bitmapRatio > targetRatio) {
            val cropWidth = (bitmap.height * targetRatio).toInt().coerceAtLeast(1)
            val left = (bitmap.width - cropWidth) / 2
            Rect(left, 0, left + cropWidth, bitmap.height)
        } else {
            val cropHeight = (bitmap.width / targetRatio).toInt().coerceAtLeast(1)
            val top = (bitmap.height - cropHeight) / 2
            Rect(0, top, bitmap.width, top + cropHeight)
        }
    }
}
