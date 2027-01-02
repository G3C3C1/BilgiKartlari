package com.alge.quickcard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.os.SystemClock
import android.util.AttributeSet
import android.view.Choreographer
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.exp
import kotlin.math.sin

/**
 * Ana ekranın arkasındaki tarihî resim (`drawable-nodpi/hero.webp`).
 * Resim çok yavaş yaklaşıp uzaklaşır, [SWAYS] içindeki bölgeler rüzgârda hafifçe oynar
 * ve aşağı doğru zemin rengine karışır.
 *
 * Resim değişirse [FOCUS_Y] ve [SWAYS] yeni resme göre ayarlanmalı. Fotoğrafta [SWAYS] boş
 * bırakılmalı; yüz ve beden bükülmez, yalnızca yavaş yaklaşma kalır.
 */
class HeroSceneView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    /** Resim üzerinde 0..1 konum ve yarıçap; [dx], [dy] resim genişliğine göre en çok oynama. */
    private class Sway(
        val x: Float, val y: Float, val rx: Float, val ry: Float,
        val dx: Float, val dy: Float, val speed: Float, val phase: Float
    )

    private val image: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.hero)
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val veil = Paint()
    private val base = FloatArray((MESH + 1) * (MESH + 1) * 2)
    private val mesh = FloatArray(base.size)
    private val weights = Array(SWAYS.size) { FloatArray((MESH + 1) * (MESH + 1)) }
    private var side = 0f
    private val visible = Rect()
    private val still = context.animationsDisabled()
    private var running = false

    private val ticker = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            // Liste kaydırılıp resim kaybolunca boşuna çizilmez.
            if (alpha > 0f && getGlobalVisibleRect(visible)) invalidate()
            Choreographer.getInstance().postFrameCallback(this)
        }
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
        if (next) Choreographer.getInstance().postFrameCallback(ticker)
        else Choreographer.getInstance().removeFrameCallback(ticker)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w == 0 || h == 0) return
        // Kenarlar oynarken boşluk görünmesin diye resim biraz taşar.
        side = maxOf(w.toFloat(), h * image.width / image.height.toFloat()) * 1.05f
        val tall = side * image.height / image.width
        val left = (w - side) / 2
        val top = (h * FOCUS_AT - tall * FOCUS_Y).coerceIn(h - tall, 0f)
        for (row in 0..MESH) for (col in 0..MESH) {
            val i = row * (MESH + 1) + col
            val u = col / MESH.toFloat()
            val v = row / MESH.toFloat()
            base[i * 2] = left + u * side
            base[i * 2 + 1] = top + v * tall
            SWAYS.forEachIndexed { s, sway ->
                val a = (u - sway.x) / sway.rx
                val b = (v - sway.y) / sway.ry
                weights[s][i] = exp(-(a * a + b * b))
            }
        }
        val bg = ContextCompat.getColor(context, R.color.bg)
        val clear = bg and 0x00FFFFFF
        // Üstte yazı okunsun diye ince bir tül, altta zemine tam geçiş
        veil.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(clear or (0xB0 shl 24), clear or (0x66 shl 24), clear, clear, bg),
            floatArrayOf(0f, 0.28f, 0.42f, 0.66f, 0.98f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        if (side == 0f) return
        val t = if (still) 0f else (SystemClock.uptimeMillis() % 3_600_000L) / 1000f
        base.copyInto(mesh)
        SWAYS.forEachIndexed { s, sway ->
            val w = weights[s]
            for (i in w.indices) {
                if (w[i] < 0.02f) continue
                // Dalga soldan sağa ilerler; kumaş ve yele böyle dalgalanır.
                val u = (i % (MESH + 1)) / MESH.toFloat()
                val wave = sin(t * sway.speed - u * 13f + sway.phase) * w[i] * side
                mesh[i * 2] += wave * sway.dx
                mesh[i * 2 + 1] += wave * sway.dy
            }
        }
        val zoom = 1.015f + 0.015f * sin(t * 0.3f)
        canvas.save()
        canvas.scale(zoom, zoom, width / 2f, height * FOCUS_AT)
        canvas.drawBitmapMesh(image, MESH, MESH, mesh, 0, null, 0, imagePaint)
        canvas.restore()
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), veil)
    }

    private companion object {
        const val MESH = 32

        /** Resmin odak satırı ve bunun görünümde duracağı yükseklik (0..1). */
        const val FOCUS_Y = 0.50f
        const val FOCUS_AT = 0.56f

        // Delacroix, Atilla: yele, pelerin, sancak, kuyruk, gürz zinciri, bulutlar
        val SWAYS = listOf(
            Sway(.24f, .44f, .20f, .07f, .003f, .009f, 2.6f, 0f),
            Sway(.85f, .60f, .11f, .08f, .004f, .012f, 2.3f, 1f),
            Sway(.97f, .46f, .09f, .11f, .010f, .006f, 2.8f, 2f),
            Sway(.95f, .79f, .12f, .08f, .004f, .012f, 2.0f, .5f),
            Sway(.70f, .27f, .10f, .05f, .002f, .008f, 1.7f, 0f),
            Sway(.45f, .08f, .45f, .10f, .016f, .002f, .45f, 0f)
        )
    }
}
