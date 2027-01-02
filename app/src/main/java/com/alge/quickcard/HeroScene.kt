package com.alge.quickcard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.util.AttributeSet
import android.view.Choreographer
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Ana ekranın üstündeki sahne: dörtnala giden atlı okçu ve sancaktar.
 * Arkalarından çadırlar, kümbet, kale ve cami silüetleri geçer. Hepsi kodla çizilir, resim dosyası yoktur.
 */
class HeroSceneView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val d = resources.displayMetrics.density
    private val rider = Rider(context)
    private val land = Landscape(context)
    private val still = context.animationsDisabled()
    private val startedAt = SystemClock.uptimeMillis()
    private var running = false

    private val ticker = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            // Liste kaydırılıp sahne ekrandan çıkınca boşuna çizilmez.
            if (getGlobalVisibleRect(visibleRect)) invalidate()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }
    private val visibleRect = android.graphics.Rect()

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

    override fun onDraw(canvas: Canvas) {
        val t = (SystemClock.uptimeMillis() - startedAt) / 1000f
        val w = width / d
        val h = height / d
        val ground = h - 10f
        canvas.save()
        canvas.scale(d, d)
        land.draw(canvas, w, ground, t)

        // Sancaktar geride ve biraz küçük, okçu önde.
        canvas.save()
        canvas.translate(w * 0.26f + 5f * sin(t * 0.5f), ground - 3f)
        canvas.scale(0.66f, 0.66f)
        rider.draw(canvas, t + 0.21f, archer = false)
        canvas.restore()

        canvas.save()
        canvas.translate(w * 0.65f + 7f * sin(t * 0.37f + 1f), ground)
        canvas.scale(0.84f, 0.84f)
        rider.draw(canvas, t, archer = true)
        canvas.restore()
        canvas.restore()
    }
}

private fun Context.fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = ContextCompat.getColor(this@fill, color)
}

/** Uzak tepeler, ufuktaki yapılar ve altlarından akan zemin çizgileri (birim: dp). */
class Landscape(context: Context) {

    private val far = context.fill(R.color.scene_far)
    private val near = context.fill(R.color.scene_near)
    private val buildings = context.fill(R.color.scene_building)
    private val line = context.fill(R.color.scene_line).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val skyline = buildSkyline()

    fun draw(canvas: Canvas, w: Float, ground: Float, t: Float) {
        hills(canvas, w, ground, far, 46f, 20f, 210f, t * 5f)
        val shift = (t * 13f) % SKYLINE
        var x = -shift
        while (x < w) {
            canvas.save()
            canvas.translate(x, ground - 12f)
            canvas.drawPath(skyline, buildings)
            canvas.restore()
            x += SKYLINE
        }
        hills(canvas, w, ground, near, 17f, 7f, 150f, t * 24f)
        canvas.drawLine(0f, ground, w, ground, line)
        // Hız hissi veren kısa zemin çizgileri
        for (i in 0 until 7) {
            val span = w + 60f
            val gx = span - ((t * 150f + i * 83f) % span) - 30f
            canvas.drawLine(gx, ground + 4f + i % 3 * 2.2f, gx + 9f + i % 2 * 8f, ground + 4f + i % 3 * 2.2f, line)
        }
    }

    fun hills(c: Canvas, w: Float, base: Float, paint: Paint, height: Float, amp: Float, length: Float, shift: Float) {
        path.rewind()
        path.moveTo(0f, base)
        var x = 0f
        while (x <= w + 8f) {
            val a = (x + shift) / length * 2 * PI
            path.lineTo(x, base - height - (amp * (0.65 * sin(a) + 0.35 * sin(a * 0.43 + 1.3))).toFloat())
            x += 8f
        }
        path.lineTo(w + 8f, base)
        path.close()
        c.drawPath(path, paint)
    }

    fun drawQuietHills(canvas: Canvas, w: Float, base: Float, t: Float) {
        hills(canvas, w, base, far, 46f, 20f, 210f, t * 4f)
    }

    private fun buildSkyline() = Path().apply {
        fun box(l: Float, top: Float, r: Float) = addRect(l, -top, r, 4f, Path.Direction.CW)
        fun poly(vararg p: Float) {
            moveTo(p[0], -p[1])
            for (i in 2 until p.size step 2) lineTo(p[i], -p[i + 1])
            close()
        }
        fun dome(cx: Float, base: Float, r: Float) {
            moveTo(cx - r, -base + 0.5f)
            cubicTo(cx - r, -base - r * 0.95f, cx - r * 0.35f, -base - r * 1.05f, cx, -base - r * 1.25f)
            cubicTo(cx + r * 0.35f, -base - r * 1.05f, cx + r, -base - r * 0.95f, cx + r, -base + 0.5f)
            close()
        }
        // Otağlar
        for ((x, s) in listOf(40f to 1f, 78f to 0.75f, 108f to 1.15f)) {
            poly(x - 15 * s, -4f, x - 15 * s, 13 * s, x - 5 * s, 23 * s, x + 5 * s, 23 * s, x + 15 * s, 13 * s, x + 15 * s, -4f)
            box(x - 0.6f, 31 * s, x + 0.6f)
            poly(x, 31 * s, x - 9 * s, 28 * s, x, 25 * s)
        }
        // Kümbet ve taç kapı
        box(232f, 30f, 258f); poly(229f, 30f, 245f, 56f, 261f, 30f)
        box(278f, 24f, 340f); box(296f, 38f, 322f)
        // Kale
        box(452f, 26f, 566f)
        for (x in listOf(446f, 496f, 548f)) {
            box(x, 42f, x + 24f)
            for (k in 0..2) box(x + k * 9.4f, 47f, x + k * 9.4f + 5.2f)
        }
        for (k in 0..11) box(454f + k * 9.5f, 30f, 454f + k * 9.5f + 5f)
        // Cami
        box(700f, 24f, 790f); dome(745f, 30f, 25f); box(722f, 31f, 768f)
        dome(710f, 23f, 11f); dome(780f, 23f, 11f)
        for (x in listOf(688f, 798f)) {
            box(x, 62f, x + 5f); box(x - 1.6f, 46f, x + 6.6f)
            poly(x - 0.6f, 62f, x + 2.5f, 78f, x + 5.6f, 62f)
        }
    }

    private companion object {
        const val SKYLINE = 880f
    }
}

/**
 * Eklemli at ve binici. Bacak açıları dörtnalın bir turundaki anahtar karelerden hesaplanır.
 * Koordinatlar atın sırtına göredir; yer çizgisi y = 0 olacak şekilde yukarı taşınır.
 */
class Rider(context: Context) {

    private val body = context.fill(R.color.navy)
    private val shade = context.fill(R.color.navy_light)
    private val accent = context.fill(R.color.coral)
    private val skin = context.fill(R.color.skin)
    private val stroke = context.fill(R.color.navy).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val ribbon = FloatArray(40)
    private var ex = 0f
    private var ey = 0f

    fun draw(c: Canvas, t: Float, archer: Boolean) {
        val p = t / STRIDE_SECONDS
        val turn = (2 * PI * (p - p.toInt())).toFloat()
        c.save()
        c.translate(0f, -48f - 2.2f * sin(turn + 0.94f))
        c.rotate(4f * sin(turn + 3.46f))

        foreLeg(c, 29f, 0f, p + 0.52f, shade)
        hindLeg(c, -31f, -3f, p + 0.12f, shade)
        ribbon(c, -42f, -9f, 34f, 5f, turn, 3.5f, 4f, 6f, 7, body)
        hindLeg(c, -31f, -2f, p, body)
        blob(c, HORSE, body)
        path.rewind(); path.moveTo(43f, -41f); path.lineTo(44.5f, -49f); path.lineTo(48.5f, -42.5f); path.close()
        c.drawPath(path, body)
        foreLeg(c, 30f, 1f, p + 0.40f, body)
        for (i in 0 until 5) ribbon(c, 22f + i * 5.2f, -20f - i * 5f, 13f, 2.2f, turn + i, 2.6f, 1.2f, 2f, 4, body)
        blob(c, SADDLE, accent)

        c.translate(0f, -1.5f * sin(turn + 1.88f))
        if (archer) archer(c, t, turn) else bannerman(c, turn)
        c.restore()
    }

    private fun archer(c: Canvas, t: Float, turn: Float) {
        // Yayı gerer, bekler, bırakır; ok ileri uçar.
        val cycle = t % SHOT_SECONDS
        val pull = when {
            cycle < 1f -> 0f
            cycle < 2.4f -> ((cycle - 1f) / 1.4f).let { it * it * (3 - 2 * it) }
            cycle < 3.2f -> 1f
            else -> (1f - (cycle - 3.2f) / 0.08f).coerceAtLeast(0f)
        }
        ribbon(c, -5f, -38f, 26f, 4f, turn + 1f, 5f, 8f, 10f, 7, accent)
        leg(c)
        blob(c, TORSO, body)
        head(c, 0f)

        val hx = 28f
        val hy = -40f
        val sx = hx - 5f - pull * 15f
        limb(c, 4f, -37f, 97f, 24f, 2.8f, 2f, body)
        path.rewind()
        path.moveTo(hx - 5, hy - 19)
        path.quadTo(hx - 2, hy - 15, hx - 1.5f, hy - 11); path.quadTo(hx + 5, hy - 5, hx, hy)
        path.quadTo(hx + 5, hy + 5, hx - 1.5f, hy + 11); path.quadTo(hx - 2, hy + 15, hx - 5, hy + 19)
        stroke.strokeWidth = 2.1f; c.drawPath(path, stroke)
        path.rewind(); path.moveTo(hx - 5, hy - 19); path.lineTo(sx, hy); path.lineTo(hx - 5, hy + 19)
        stroke.strokeWidth = 0.8f; c.drawPath(path, stroke)
        if (cycle in 0.5f..3.2f) arrow(c, sx, hy)
        else if (cycle > 3.2f) arrow(c, hx + (cycle - 3.2f) * 420f, hy - (cycle - 3.2f) * 26f)
        path.rewind(); path.moveTo(0f, -37f); path.lineTo(sx - 7, hy - 1f + 3f * pull); path.lineTo(sx, hy)
        stroke.strokeWidth = 4.4f; c.drawPath(path, stroke)
        path.rewind(); path.moveTo(-12f, -22f); path.lineTo(-7f, -24f); path.lineTo(-3f, -6f); path.lineTo(-8f, -4f); path.close()
        c.drawPath(path, shade)
    }

    private fun arrow(c: Canvas, x: Float, y: Float) {
        stroke.strokeWidth = 1.2f
        c.drawLine(x, y, x + 30f, y, stroke)
        path.rewind(); path.moveTo(x + 29f, y - 2.2f); path.lineTo(x + 35f, y); path.lineTo(x + 29f, y + 2.2f); path.close()
        c.drawPath(path, body)
    }

    private fun bannerman(c: Canvas, turn: Float) {
        leg(c)
        stroke.strokeWidth = 1.8f
        c.drawLine(13f, -8f, 17f, -84f, stroke)
        path.rewind(); path.moveTo(15.3f, -83f); path.lineTo(17.3f, -93f); path.lineTo(19f, -83f); path.close()
        c.drawPath(path, body)
        // Çatal uçlu sancak
        path.rewind()
        var tipTop = 0f
        for (i in 0..8) {
            val u = i / 8f
            val y = -81f + 3 * u + 3.5f * u.pow(0.6f) * sin(turn - u * 5.5f)
            if (i == 0) path.moveTo(16.5f, y) else path.lineTo(16.5f - 44 * u, y)
            if (i == 6) tipTop = y
        }
        path.lineTo(-14.5f, tipTop + 9.7f)
        for (i in 8 downTo 0) {
            val u = i / 8f
            path.lineTo(17f - 44 * u, -60f + u + 3.5f * u.pow(0.6f) * sin(turn - u * 5.5f))
        }
        path.close()
        c.drawPath(path, accent)
        blob(c, TORSO, body)
        head(c, 1f)
        path.rewind(); path.moveTo(4f, -35f); path.lineTo(10f, -25f); path.lineTo(14.3f, -31f)
        stroke.strokeWidth = 4.4f; c.drawPath(path, stroke)
    }

    private fun leg(c: Canvas) {
        limb(c, -2f, -14f, 38f, 17f, 5f, 4f, body)
        limb(c, 8.5f, -0.6f, -22f, 15f, 4f, 2.8f, body)
        blob(c, BOOT, body)
    }

    private fun head(c: Canvas, dx: Float) {
        c.save(); c.translate(dx, 0f)
        blob(c, FACE, skin)
        path.rewind()
        path.moveTo(-5f, -48f); path.quadTo(-4f, -56f, 2f, -62f); path.quadTo(8f, -56f, 8.5f, -48.5f); path.lineTo(-5f, -47f); path.close()
        c.drawPath(path, body)
        stroke.strokeWidth = 1.3f; c.drawLine(2f, -61f, 2f, -66f, stroke)
        c.restore()
    }

    private fun foreLeg(c: Canvas, x: Float, y: Float, p: Float, paint: Paint) {
        var a = key(p, FORE_UPPER)
        limb(c, x, y, a, 19f, 6.2f, 3f, paint)
        a += key(p, FORE_KNEE); limb(c, ex, ey, a, 16f, 2.9f, 1.7f, paint)
        a += key(p, FORE_FOOT); limb(c, ex, ey, a, 4.5f, 1.8f, 1.7f, paint)
        hoof(c, a, paint)
    }

    private fun hindLeg(c: Canvas, x: Float, y: Float, p: Float, paint: Paint) {
        var a = key(p, HIND_THIGH)
        limb(c, x, y, a, 19f, 9f, 5f, paint)
        a += key(p, HIND_GASKIN); limb(c, ex, ey, a, 17f, 4.9f, 2.4f, paint)
        a += key(p, HIND_CANNON); limb(c, ex, ey, a, 14f, 2.5f, 1.7f, paint)
        a += key(p, HIND_FOOT); limb(c, ex, ey, a, 4f, 1.8f, 1.7f, paint)
        hoof(c, a, paint)
    }

    /** Ucu incelen uzuv; [angle] aşağı yönden ileri doğru derece. Bitiş noktası ex, ey'ye yazılır. */
    private fun limb(c: Canvas, x: Float, y: Float, angle: Float, length: Float, w0: Float, w1: Float, paint: Paint) {
        val dx = sin(angle * RAD)
        val dy = cos(angle * RAD)
        ex = x + dx * length
        ey = y + dy * length
        path.rewind()
        path.moveTo(x + dy * w0, y - dx * w0)
        path.lineTo(ex + dy * w1, ey - dx * w1)
        path.lineTo(ex - dy * w1, ey + dx * w1)
        path.lineTo(x - dy * w0, y + dx * w0)
        path.close()
        c.drawPath(path, paint)
        c.drawCircle(x, y, w0, paint)
        c.drawCircle(ex, ey, w1, paint)
    }

    private fun hoof(c: Canvas, angle: Float, paint: Paint) {
        c.save()
        c.translate(ex, ey)
        c.rotate(-angle)
        path.rewind(); path.moveTo(-1.6f, -1f); path.lineTo(1.7f, -1f); path.lineTo(3.6f, 4.2f); path.lineTo(-1.8f, 4.2f); path.close()
        c.drawPath(path, paint)
        c.restore()
    }

    /** Kuyruk, yele ve pelerin için geriye doğru dalgalanan şerit. */
    private fun ribbon(
        c: Canvas, x: Float, y: Float, length: Float, amp: Float, phase: Float,
        w0: Float, w1: Float, droop: Float, n: Int, paint: Paint
    ) {
        val count = (n + 1) * 2
        for (i in 0..n) {
            val u = i / n.toFloat()
            val cx = x - length * u
            val cy = y + droop * u * u + amp * u.pow(0.7f) * sin(phase - u * 5)
            val half = if (i == n) 0.3f else w0 + (w1 - w0) * u
            ribbon[i * 2] = cx; ribbon[i * 2 + 1] = cy - half
            val j = count - 1 - i
            ribbon[j * 2] = cx; ribbon[j * 2 + 1] = cy + half
        }
        blob(c, ribbon, paint, count)
    }

    /** Noktalardan geçen kapalı yumuşak eğri (Catmull-Rom). */
    private fun blob(c: Canvas, p: FloatArray, paint: Paint, n: Int = p.size / 2) {
        path.rewind()
        path.moveTo(p[0], p[1])
        for (i in 0 until n) {
            val a = (i + n - 1) % n * 2
            val b = i * 2
            val e = (i + 1) % n * 2
            val f = (i + 2) % n * 2
            path.cubicTo(
                p[b] + (p[e] - p[a]) / 6, p[b + 1] + (p[e + 1] - p[a + 1]) / 6,
                p[e] - (p[f] - p[b]) / 6, p[e + 1] - (p[f + 1] - p[b + 1]) / 6,
                p[e], p[e + 1]
            )
        }
        path.close()
        c.drawPath(path, paint)
    }

    /** (zaman, açı) çiftleri arasında yumuşak geçiş; bir tur 0..1 arasıdır ve başa sarar. */
    private fun key(phase: Float, k: FloatArray): Float {
        val p = phase - phase.toInt()
        val n = k.size / 2
        for (i in 0 until n) {
            val t0 = k[i * 2]
            val v0 = k[i * 2 + 1]
            val last = i == n - 1
            val t1 = if (last) k[0] + 1f else k[i * 2 + 2]
            val v1 = if (last) k[1] else k[i * 2 + 3]
            if (p in t0..t1) {
                val u = (p - t0) / (t1 - t0)
                return v0 + (v1 - v0) * (u * u * (3 - 2 * u))
            }
        }
        return k[1]
    }

    private companion object {
        const val STRIDE_SECONDS = 0.62f
        const val SHOT_SECONDS = 5.2f
        const val RAD = (PI / 180).toFloat()

        val FORE_UPPER = floatArrayOf(0f, 38f, .30f, -38f, .42f, -30f, .62f, 18f, .80f, 52f)
        val FORE_KNEE = floatArrayOf(0f, 0f, .30f, -4f, .45f, -95f, .62f, -105f, .80f, -30f, .92f, 0f)
        val FORE_FOOT = floatArrayOf(0f, 18f, .28f, 10f, .40f, -50f, .62f, -50f, .85f, 0f)
        val HIND_THIGH = floatArrayOf(0f, 42f, .30f, -22f, .42f, -18f, .65f, 30f, .85f, 52f)
        val HIND_GASKIN = floatArrayOf(0f, -42f, .30f, -26f, .45f, -62f, .65f, -78f, .85f, -62f)
        val HIND_CANNON = floatArrayOf(0f, 38f, .30f, 10f, .45f, 40f, .65f, 62f, .85f, 50f)
        val HIND_FOOT = floatArrayOf(0f, 10f, .28f, 5f, .42f, -50f, .65f, -35f, .9f, 0f)

        val HORSE = floatArrayOf(
            -43f, -8f, -36f, -15f, -24f, -15f, -8f, -11f, 8f, -12f, 18f, -16f, 28f, -25f, 37f, -35f, 43f, -41f,
            47f, -43f, 52f, -40f, 59f, -33f, 66f, -27f, 66f, -23.5f, 62f, -21.5f, 56f, -23f, 50f, -25.5f, 46f, -25f,
            42f, -17f, 39f, -6f, 36f, 4f, 28f, 10f, 14f, 11f, -4f, 9f, -18f, 6f, -28f, 8f, -38f, 8f, -44f, 1f
        )
        val SADDLE = floatArrayOf(-16f, -15f, -4f, -13f, 8f, -14f, 10f, -4f, 8f, 5f, -4f, 7f, -16f, 5f, -18f, -5f)
        val TORSO = floatArrayOf(-8f, -13f, -9f, -25f, -6f, -37f, 0f, -41f, 6f, -38f, 8f, -28f, 7f, -13f)
        val FACE = floatArrayOf(-4f, -46f, -3f, -52f, 2f, -54f, 7f, -51f, 7.5f, -46f, 5f, -42f, -1f, -41f)
        val BOOT = floatArrayOf(1f, 12f, 6f, 11f, 12f, 13.5f, 11f, 16f, 2f, 16f)
    }
}
