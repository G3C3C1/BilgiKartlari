package com.alge.quickcard

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Tarih teması: Vatandaşlık uygulamasıyla aynı giyoş (banknot deseni) dili, altın ve lacivert renklerle.
 * Ana ekranın üstündeki portreli sahne HeroScene.kt içindedir.
 */
object Ornament {
    const val CARD_RADIUS_DP = 8f

    /** Kenarı tırtıklı mühür biçimi. */
    fun emblemPath(cx: Float, cy: Float, r: Float): Path =
        wave(cx, cy, r * 0.965f, r * 0.035f, 24, -PI / 2)

    /** [k] dalgalı kapalı eğri: yarıçap = base + amp * sin(k * açı + faz). */
    fun wave(cx: Float, cy: Float, base: Float, amp: Float, k: Int, phase: Double): Path = Path().apply {
        val steps = k * 16
        for (i in 0 until steps) {
            val a = i * 2 * PI / steps - PI / 2
            val r = base + amp * sin(k * a + phase).toFloat()
            val x = cx + r * cos(a).toFloat()
            val y = cy + r * sin(a).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    /** İç içe geçen dalgalardan giyoş rozeti. */
    fun rosette(cx: Float, cy: Float, r: Float): List<Path> =
        (0 until 8).map { wave(cx, cy, r * 0.72f, r * 0.28f, 9, it * PI / 4) } +
            (0 until 6).map { wave(cx, cy, r * 0.33f, r * 0.13f, 6, it * PI / 3) }
}

private fun Context.paint(color: Int, stroke: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = ContextCompat.getColor(this@paint, color)
    if (stroke > 0f) {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        strokeJoin = Paint.Join.ROUND
    }
}

/** Ekranın üstünde ağır ağır dalgalanan giyoş şeridi. Ana ekranda bunu [HeroSceneView] çizer. */
class BackgroundPattern(context: Context, private val w: Float, h: Float, private val home: Boolean) {

    private val d = context.resources.displayMetrics.density
    private val line = context.paint(R.color.guilloche, 0.9f * d)
    private val centre = minOf(h * 0.17f, 150 * d)
    private val steps = 72
    private val points = FloatArray(steps * 4)

    fun draw(canvas: Canvas, seconds: Float) {
        if (home) return
        for (i in 0 until LINES) {
            val p = i / LINES.toFloat()
            var px = 0f
            var py = y(0f, p, seconds)
            for (s in 1..steps) {
                val x = w * s / steps
                val y = y(s / steps.toFloat(), p, seconds)
                val o = (s - 1) * 4
                points[o] = px; points[o + 1] = py; points[o + 2] = x; points[o + 3] = y
                px = x; py = y
            }
            canvas.drawLines(points, line)
        }
    }

    private fun y(u: Float, p: Float, t: Float): Float {
        val envelope = 46 + 26 * sin(2 * PI * (u * 0.9 + t * 0.018))
        val weave = sin(2 * PI * (u * 1.6 + p) + t * 0.22)
        val drift = 24 * sin(2 * PI * (u * 0.7 - t * 0.012))
        return centre + ((envelope * weave + drift) * d).toFloat()
    }

    private companion object {
        const val LINES = 18
    }
}

/** Soru yüzü beyaz belge, cevap yüzü lacivert; ikisinde de giyoş rozeti ve çift çerçeve var. */
class CardFace(context: Context, private val w: Float, private val h: Float, front: Boolean) {

    private val d = context.resources.displayMetrics.density
    private val ground = context.paint(if (front) R.color.card_front else R.color.card_back)
    private val mark = context.paint(if (front) R.color.card_front_mark else R.color.card_back_mark, 0.9f * d)
    private val line = context.paint(if (front) R.color.card_front_line else R.color.card_back_line, 1.2f * d)
    private val rosette = Ornament.rosette(w / 2, h / 2, minOf(w, h) * 0.44f)
    private val border = (0 until 3).map { wavyFrame(it * 2 * PI / 3) }
    private val inner = RectF(24 * d, 24 * d, w - 24 * d, h - 24 * d)

    /** Kenar boyunca örülen dalgalı çerçeve; dalga sayısı kenara tam bölünür. */
    private fun wavyFrame(phase: Double) = Path().apply {
        val m = 16 * d
        val amp = 3.2f * d
        val step = 2 * d
        fun edge(length: Float, place: (Float, Float) -> Unit) {
            val waves = (length / (14 * d)).toInt().coerceAtLeast(1)
            var s = 0f
            while (s <= length) {
                place(s, amp * sin(2 * PI * waves * s / length + phase).toFloat())
                s += step
            }
        }
        fun side(length: Float, point: (Float, Float) -> Pair<Float, Float>) {
            var first = true
            edge(length) { s, o ->
                val (x, y) = point(s, o)
                if (first) moveTo(x, y) else lineTo(x, y)
                first = false
            }
        }
        side(w - 2 * m) { s, o -> m + s to m + o }
        side(h - 2 * m) { s, o -> w - m + o to m + s }
        side(w - 2 * m) { s, o -> m + s to h - m + o }
        side(h - 2 * m) { s, o -> m + o to m + s }
    }

    fun draw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, w, h, ground)
        rosette.forEach { canvas.drawPath(it, mark) }
        border.forEach { canvas.drawPath(it, line) }
        canvas.drawRect(inner, line)
    }
}

/** Altın giyoş rozeti çizgi çizgi işlenir, ardından önünde portre belirir. */
class LogoMark(context: Context, w: Float, h: Float) {

    private val d = context.resources.displayMetrics.density
    private val cx = w / 2
    private val cy = h / 2
    private val r = minOf(w, h) * 0.48f
    private val line = context.paint(R.color.gold, 1.1f * d)
    private val measures = Ornament.rosette(cx, cy, r).map { android.graphics.PathMeasure(it, true) }
    private val segment = Path()
    private val portrait = BitmapFactory.decodeResource(context.resources, R.drawable.hero)
    private val portraitPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val place = RectF().apply {
        val width = r * 1.72f
        val height = width * portrait.height / portrait.width
        set(cx - width / 2, cy + r - height, cx + width / 2, cy + r)
    }

    fun draw(canvas: Canvas, t: Float) {
        measures.forEachIndexed { i, m ->
            val local = ((t - i * 0.02f) / 0.5f).coerceIn(0f, 1f)
            val ease = local * local * (3 - 2 * local)
            if (ease > 0f) {
                segment.rewind()
                m.getSegment(0f, m.length * ease, segment, true)
                canvas.drawPath(segment, line)
            }
        }
        val show = ((t - 0.45f) / 0.4f).coerceIn(0f, 1f)
        if (show > 0f) {
            portraitPaint.alpha = (show * 255).toInt()
            canvas.drawBitmap(portrait, null, place, portraitPaint)
        }
    }
}

/** Lastik damga: çift çerçeveli, hafif eğik. Bilinen kart lacivert, tekrar edilecek kart al. */
class StampMark(context: Context) {

    private val d = context.resources.displayMetrics.density
    private val backing = context.paint(R.color.card_front).apply { alpha = 248 }
    private val known = inks(context, R.color.known)
    private val unknown = inks(context, R.color.unknown_edge)

    private class Inks(val thick: Paint, val thin: Paint, val text: Paint)

    private fun inks(context: Context, color: Int) = Inks(
        context.paint(color, 5f * d),
        context.paint(color, 1.6f * d),
        context.paint(color).apply {
            textAlign = Paint.Align.CENTER
            typeface = ResourcesCompat.getFont(context, R.font.display)
        }
    )

    fun draw(canvas: Canvas, w: Float, h: Float, isKnown: Boolean) {
        val ink = if (isKnown) known else unknown
        val box = RectF(14 * d, h / 2 - w * 0.2f, w - 14 * d, h / 2 + w * 0.2f)
        ink.text.textSize = w * 0.2f
        canvas.save()
        canvas.rotate(-13f, w / 2, h / 2)
        canvas.drawRoundRect(box, 10 * d, 10 * d, backing)
        canvas.drawRoundRect(box, 10 * d, 10 * d, ink.thick)
        box.inset(8 * d, 8 * d)
        canvas.drawRoundRect(box, 5 * d, 5 * d, ink.thin)
        canvas.drawText(
            if (isKnown) "Bildim" else "Tekrar",
            w / 2, h / 2 - (ink.text.ascent() + ink.text.descent()) / 2, ink.text
        )
        canvas.restore()
    }
}
