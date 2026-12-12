package com.bloombound.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import com.bloombound.R

/**
 * The sunlit garden photograph behind every screen, centre-cropped to the view and
 * softened with a warm parchment veil so cream panels stay readable on top of it.
 */
class MeadowDrawable(context: Context, private val veil: Int = 0) : Drawable() {

    private val bitmap: Bitmap? = load(context)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val veilPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dst = RectF()

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val image = bitmap
        if (image == null || image.width == 0 || image.height == 0) {
            canvas.drawColor(Style.SURFACE)
            return
        }

        // Centre-crop the photo so it fills the screen without stretching
        val scale = maxOf(b.width().toFloat() / image.width, b.height().toFloat() / image.height)
        val w = image.width * scale
        val h = image.height * scale
        val left = b.left + (b.width() - w) / 2f
        val top = b.top + (b.height() - h) / 2f
        dst.set(left, top, left + w, top + h)
        canvas.drawBitmap(image, null, dst, paint)

        if (veil > 0) {
            canvas.drawColor(Color.argb(veil, 251, 240, 217))
        }
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    override fun getOpacity(): Int = PixelFormat.OPAQUE

    private companion object {
        /** Decoded once and shared by every screen that shows the garden. */
        private var cached: Bitmap? = null

        fun load(context: Context): Bitmap? {
            cached?.let { return it }
            val decoded = try {
                BitmapFactory.decodeResource(context.resources, R.drawable.garden_meadow)
            } catch (e: Exception) {
                null
            }
            cached = decoded
            return decoded
        }
    }
}
