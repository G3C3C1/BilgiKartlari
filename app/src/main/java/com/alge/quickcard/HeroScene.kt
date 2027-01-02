package com.alge.quickcard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Ana ekranın üst sahnesi: krem zemin, akan altın giyoş dalgaları, sağda Atatürk portresi
 * (`drawable-nodpi/hero.webp`, zemini saydam) ve arkasında ters yönlere dönen iki giyoş rozeti.
 * Portrenin kendisi hareket etmez.
 */
class HeroSceneView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val d = resources.displayMetrics.density
    private val portrait: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.hero)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val ground = Paint()
    private val place = RectF()
    private val visible = Rect()
    private val still = context.animationsDisabled()
    private var waves: BackgroundPattern? = null
    private var rosette: Bitmap? = null
    private var ring: Bitmap? = null
    private var topInset = 0
    private var running = false

    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            // Liste kaydırılıp sahne kaybolunca boşuna çizilmez.
            if (alpha > 0f && getGlobalVisibleRect(visible)) invalidate()
            postDelayed(this, FRAME_MS)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        readInsets()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        readInsets()
    }

    /** İçerik durum çubuğunun altından başlar; portre de onunla hizalanır. */
    private fun readInsets() {
        val insets = ViewCompat.getRootWindowInsets(this) ?: return
        topInset = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        ).top
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        setRunning(visibility == VISIBLE)
    }

    override fun onDetachedFromWindow() {
        setRunning(false)
        super.onDetachedFromWindow()
    }

    private fun setRunning(on: Boolean) {
        val next = on && !still
        if (next == running) return
        running = next
        if (next) post(ticker) else removeCallbacks(ticker)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w == 0 || h == 0) return
        waves = BackgroundPattern(context, w.toFloat(), 900 * d, home = false)
        if (rosette == null) {
            rosette = render(Ornament.rosette(HALF * d, HALF * d, (HALF - 8) * d), 0.8f)
            ring = render(
                listOf(0f, 3.2f).map { Ornament.wave(HALF * d, HALF * d, (HALF - 5 - it) * d, 2.6f * d, 20, 0.0) }, 1.3f
            )
        }
        val cream = ContextCompat.getColor(context, R.color.cream)
        val bg = ContextCompat.getColor(context, R.color.bg)
        ground.shader = LinearGradient(
            0f, h * 0.62f, 0f, h.toFloat(), cream, bg, Shader.TileMode.CLAMP
        )
    }

    /** İnce çizgili desen bir kez resme dökülür; dönerken yalnızca resim döndürülür. */
    private fun render(paths: List<android.graphics.Path>, stroke: Float): Bitmap {
        val size = (HALF * 2 * d).toInt()
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke * d
            color = ContextCompat.getColor(context, R.color.gold)
        }
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas = Canvas(bitmap)
            paths.forEach { canvas.drawPath(it, line) }
        }
    }

    override fun onDraw(canvas: Canvas) {
        val t = if (still) 0f else (SystemClock.uptimeMillis() % 3_600_000L) / 1000f
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), ground)
        waves?.draw(canvas, t)

        val cx = width - 108 * d
        val cy = topInset + 66 * d
        rosette?.let { spin(canvas, it, cx, cy, t * 7f, 150) }
        ring?.let { spin(canvas, it, cx, cy, -t * 11f, 230) }

        val w = 156 * d
        val h = w * portrait.height / portrait.width
        place.set(cx - w / 2, cy + 88 * d - h, cx + w / 2, cy + 88 * d)
        bitmapPaint.alpha = 255
        canvas.drawBitmap(portrait, null, place, bitmapPaint)
    }

    private fun spin(canvas: Canvas, bitmap: Bitmap, cx: Float, cy: Float, degrees: Float, alpha: Int) {
        canvas.save()
        canvas.rotate(degrees, cx, cy)
        bitmapPaint.alpha = alpha
        canvas.drawBitmap(bitmap, cx - bitmap.width / 2f, cy - bitmap.height / 2f, bitmapPaint)
        canvas.restore()
    }

    private companion object {
        /** Rozetin yarı genişliği (dp). */
        const val HALF = 84

        /** Hareket ağır olduğu için saniyede 30 kare yeter, pil harcamaz. */
        const val FRAME_MS = 33L
    }
}
