package com.alge.quickcard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Tarih teması: İznik çinisi.
 * Temel motif, iki karenin üst üste binmesiyle oluşan sekiz köşeli Selçuklu yıldızıdır.
 * Yıldızlar yan yana dizilince aralarında haç biçimli karolar kalır (yıldız-haç çini düzeni).
 */
object Ornament {
    const val CARD_RADIUS_DP = 18f

    /** İç köşelerin dış köşelere oranı (iki karenin kesişimi). */
    private const val INNER = 0.7654f

    fun star(cx: Float, cy: Float, r: Float, turn: Float = 0f): Path = Path().apply {
        for (i in 0 until 16) {
            val radius = if (i % 2 == 0) r else r * INNER
            val a = -PI / 2 + i * PI / 8 + turn
            val x = cx + radius * cos(a).toFloat()
            val y = cy + radius * sin(a).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    fun emblemPath(cx: Float, cy: Float, r: Float): Path = star(cx, cy, r)
}

private fun Context.paint(color: Int, stroke: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = ContextCompat.getColor(this@paint, color)
    if (stroke > 0f) {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        strokeJoin = Paint.Join.MITER
    }
}

/** Yavaşça kayan yıldız-haç çini döşemesi ve arada parlayan yıldızlar. */
class BackgroundPattern(context: Context, private val w: Float, private val h: Float) {

    private val d = context.resources.displayMetrics.density
    private val size = (92 * d).toInt().coerceAtLeast(8)
    private val matrix = Matrix()
    private val shader: BitmapShader
    private val tilePaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val glint = context.paint(R.color.glint)
    private val glintStar = Ornament.star(0f, 0f, size / 2f)

    init {
        val s = size.toFloat()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        c.drawPath(Ornament.star(s / 2, s / 2, s / 2), context.paint(R.color.tile_fill))
        c.drawPath(Ornament.star(s / 2, s / 2, s / 2), context.paint(R.color.tile_line, 1.2f * d))
        c.drawPath(Ornament.star(s / 2, s / 2, s * 0.24f), context.paint(R.color.tile_line, 1f * d))
        shader = BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        tilePaint.shader = shader
    }

    fun draw(canvas: Canvas, seconds: Float) {
        val shift = seconds * 4f * d % size
        matrix.setTranslate(-shift, -shift)
        shader.setLocalMatrix(matrix)
        canvas.drawRect(0f, 0f, w, h, tilePaint)

        // Her an birkaç yıldız sırayla hafifçe ışıldar.
        val columns = (w / size).toInt() + 2
        val rows = (h / size).toInt() + 2
        for (i in 0 until 5) {
            val clock = seconds / 4f + i * 0.2f
            val round = clock.toInt()
            val t = clock - round
            val pick = ((round * 31 + i * 17) * 2654435761L ushr 7).toInt() and 0x7fffffff
            val x = (pick % columns + 0.5f) * size - shift
            val y = (pick / columns % rows + 0.5f) * size - shift
            glint.alpha = (sin(t * PI) * 38).toInt()
            canvas.save()
            canvas.translate(x, y)
            canvas.drawPath(glintStar, glint)
            canvas.restore()
        }
    }
}

/** Soru yüzü sırlı beyaz, cevap yüzü firuze; ikisinde de tezhip çerçevesi ve köşe yıldızları var. */
class CardFace(context: Context, private val w: Float, private val h: Float, front: Boolean) {

    private val d = context.resources.displayMetrics.density
    private val ground = context.paint(if (front) R.color.card_front else R.color.card_back)
    private val gold = context.paint(R.color.card_gold, 1.6f * d)
    private val line = context.paint(if (front) R.color.card_front_line else R.color.card_back_line, 1f * d)
    private val watermark = context.paint(if (front) R.color.card_front_mark else R.color.card_back_mark, 1.4f * d)
    private val cornerFill = context.paint(if (front) R.color.coral else R.color.bg)
    private val cornerCore = context.paint(R.color.card_gold)
    private val corners: List<Path>
    private val cores: List<Path>
    private val frame = Path()
    private val marks: List<Path>

    init {
        val outer = 12 * d
        val r = 15 * d
        val spots = listOf(
            outer + r to outer + r, w - outer - r to outer + r,
            outer + r to h - outer - r, w - outer - r to h - outer - r
        )
        corners = spots.map { (x, y) -> Ornament.star(x, y, r) }
        cores = spots.map { (x, y) -> Ornament.star(x, y, r * 0.42f) }

        // Çerçeve köşe yıldızlarında kesilir.
        val near = outer + r
        val gap = outer + 2 * r + 4 * d
        for (inset in listOf(near - 3 * d, near + 3 * d)) {
            frame.moveTo(gap, inset); frame.lineTo(w - gap, inset)
            frame.moveTo(gap, h - inset); frame.lineTo(w - gap, h - inset)
            frame.moveTo(inset, gap); frame.lineTo(inset, h - gap)
            frame.moveTo(w - inset, gap); frame.lineTo(w - inset, h - gap)
        }

        val big = minOf(w, h) * 0.36f
        marks = listOf(1f, 0.82f, 0.46f).map { Ornament.star(w / 2, h / 2, big * it) }
    }

    fun draw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, w, h, ground)
        marks.forEach { canvas.drawPath(it, watermark) }
        canvas.drawPath(frame, gold)
        corners.forEach {
            canvas.drawPath(it, cornerFill)
            canvas.drawPath(it, line)
        }
        cores.forEach { canvas.drawPath(it, cornerCore) }
    }
}

/** Sekiz çini parçası uçuşarak yıldızı kurar, ardından altın kontur çekilir. */
class LogoMark(context: Context, w: Float, h: Float) {

    private val d = context.resources.displayMetrics.density
    private val cx = w / 2
    private val cy = h / 2
    private val r = minOf(w, h) * 0.44f
    private val fills = listOf(context.paint(R.color.accent), context.paint(R.color.glaze))
    private val core = context.paint(R.color.coral)
    private val joint = context.paint(R.color.bg, 2f * d)
    private val outline = context.paint(R.color.gold, 3f * d)
    private val outlinePath = Ornament.star(cx, cy, r + 5 * d)
    private val corePath = Ornament.star(0f, 0f, r * 0.42f)
    private val measure = android.graphics.PathMeasure(outlinePath, false)
    private val segment = Path()

    /** Merkezden çıkan, ucu yıldız köşesi olan tek parça (yukarı bakar). */
    private val shard = Path().apply {
        val a = PI / 8
        val ix = (r * 0.7654f * sin(a)).toFloat()
        val iy = (r * 0.7654f * cos(a)).toFloat()
        moveTo(0f, 0f); lineTo(-ix, -iy); lineTo(0f, -r); lineTo(ix, -iy); close()
    }

    fun draw(canvas: Canvas, t: Float) {
        for (i in 0 until 8) {
            val local = ((t - i * 0.045f) / 0.45f).coerceIn(0f, 1f)
            val ease = 1f - (1f - local) * (1f - local) * (1f - local)
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(i * 45f + (1f - ease) * 110f)
            canvas.translate(0f, -(1f - ease) * r * 0.7f)
            val paint = fills[i % 2]
            paint.alpha = (ease * 255).toInt()
            joint.alpha = (ease * 255).toInt()
            canvas.drawPath(shard, paint)
            canvas.drawPath(shard, joint)
            canvas.restore()
        }
        val pop = ((t - 0.66f) / 0.2f).coerceIn(0f, 1f)
        if (pop > 0f) {
            canvas.save()
            canvas.translate(cx, cy)
            canvas.scale(pop, pop)
            canvas.rotate((1f - pop) * 90f)
            canvas.drawPath(corePath, core)
            canvas.restore()
        }
        val trace = ((t - 0.55f) / 0.45f).coerceIn(0f, 1f)
        if (trace > 0f) {
            segment.rewind()
            measure.getSegment(0f, measure.length * trace, segment, true)
            canvas.drawPath(segment, outline)
        }
    }
}

/** Mum mühür gibi dolu yıldız; bilinen kart firuze, tekrar edilecek kart mercan. */
class StampMark(context: Context) {

    private val d = context.resources.displayMetrics.density
    private val knownFill = context.paint(R.color.known)
    private val unknownFill = context.paint(R.color.unknown)
    private val ring = context.paint(R.color.gold, 3f * d)
    private val knownText = text(context, R.color.on_known)
    private val unknownText = text(context, R.color.on_unknown)

    private fun text(context: Context, color: Int) = context.paint(color).apply {
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(context, R.font.display)
    }

    fun draw(canvas: Canvas, w: Float, h: Float, known: Boolean) {
        val r = minOf(w, h) / 2f - 4 * d
        canvas.save()
        canvas.rotate(-10f, w / 2, h / 2)
        canvas.drawPath(Ornament.star(w / 2, h / 2, r), if (known) knownFill else unknownFill)
        canvas.drawPath(Ornament.star(w / 2, h / 2, r * 0.9f), ring)
        val p = if (known) knownText else unknownText
        p.textSize = w * 0.165f
        canvas.drawText(
            if (known) "Bildim" else "Tekrar", w / 2, h / 2 - (p.ascent() + p.descent()) / 2, p
        )
        canvas.restore()
    }
}
