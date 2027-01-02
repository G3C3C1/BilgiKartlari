package com.alge.quickcard

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.provider.Settings
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat

/*
 * İki uygulamada (Tarih / Vatandaşlık) aynı olan görünümler.
 * Temaya özel çizimlerin tamamı Ornament.kt içindedir; burada tema bilgisi yoktur.
 */

/** Kullanıcı telefonda animasyonları kapattıysa true. */
fun Context.animationsDisabled(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/** Ekran arkasında yavaşça hareket eden desen. */
class PatternBackgroundView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var pattern: BackgroundPattern? = null
    private val still = context.animationsDisabled()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        pattern = if (w > 0 && h > 0) BackgroundPattern(context, w.toFloat(), h.toFloat(), tag == "home") else null
    }

    override fun onDraw(canvas: Canvas) {
        val seconds = if (still) 0f else (SystemClock.uptimeMillis() % 3_600_000L) / 1000f
        pattern?.draw(canvas, seconds)
        // Görünmezken sistem çizim istemez, döngü kendiliğinden durur.
        if (!still && windowVisibility == VISIBLE) postInvalidateDelayed(FRAME_MS)
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) invalidate()
    }

    private companion object {
        const val FRAME_MS = 33L
    }
}

/** Bilgi kartının süslü zemini. [front] soru yüzünü, aksi cevap yüzünü çizer. */
class CardFaceView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    /** Yüzler ince çizgili; her karede yeniden çizmemek için bir kez resme dökülür. */
    private var frontFace: Bitmap? = null
    private var backFace: Bitmap? = null

    var front: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    init {
        setWillNotDraw(false)
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(
                    0, 0, view.width, view.height,
                    Ornament.CARD_RADIUS_DP * resources.displayMetrics.density
                )
            }
        }
        clipToOutline = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        frontFace = null
        backFace = null
    }

    private fun render(front: Boolean): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            CardFace(context, width.toFloat(), height.toFloat(), front).draw(Canvas(it))
        }

    override fun onDraw(canvas: Canvas) {
        if (width == 0 || height == 0) return
        val face = if (front) {
            frontFace ?: render(true).also { frontFace = it }
        } else {
            backFace ?: render(false).also { backFace = it }
        }
        canvas.drawBitmap(face, 0f, 0f, null)
    }
}

/** Konu amblemi: içinde yazı ya da ikon, kenarında öğrenme oranı kadar dolan çizgi. */
class EmblemView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val shape = Path()
    private val progressPath = Path()
    private val measure = PathMeasure()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.emblem_fill)
    }
    private val trackPaint = strokePaint(R.color.emblem_track)
    private val progressPaint = strokePaint(R.color.emblem_progress)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.emblem_content)
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(context, R.font.display)
    }

    private var label: String = ""
    private var icon: Drawable? = null
    private var progress = 0f
    private var animator: ValueAnimator? = null

    private fun strokePaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        this.color = ContextCompat.getColor(context, color)
    }

    fun bind(label: String?, @DrawableRes iconRes: Int?, target: Float, animate: Boolean) {
        this.label = label.orEmpty()
        icon = iconRes?.let { ContextCompat.getDrawable(context, it)?.mutate() }?.apply {
            setTint(ContextCompat.getColor(context, R.color.emblem_content))
        }
        animator?.cancel()
        val end = target.coerceIn(0f, 1f)
        if (animate && end != progress) {
            animator = ValueAnimator.ofFloat(progress, end).apply {
                duration = 900
                interpolator = DecelerateInterpolator(1.6f)
                addUpdateListener {
                    progress = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        } else {
            progress = end
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        animator?.end()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val stroke = if (minOf(w, h) > 80 * density) 5f * density else 2.5f * density
        trackPaint.strokeWidth = stroke
        progressPaint.strokeWidth = stroke
        shape.set(Ornament.emblemPath(w / 2f, h / 2f, minOf(w, h) / 2f - stroke))
        measure.setPath(shape, false)
    }

    override fun onDraw(canvas: Canvas) {
        val r = minOf(width, height) / 2f
        canvas.drawPath(shape, fillPaint)
        canvas.drawPath(shape, trackPaint)
        if (progress > 0f) {
            progressPath.rewind()
            measure.getSegment(0f, measure.length * progress, progressPath, true)
            canvas.drawPath(progressPath, progressPaint)
        }
        val drawable = icon
        if (drawable != null) {
            val half = (r * 0.42f).toInt()
            val cx = width / 2
            val cy = height / 2
            drawable.setBounds(cx - half, cy - half, cx + half, cy + half)
            drawable.draw(canvas)
        } else if (label.isNotEmpty()) {
            textPaint.textSize = r * if (label.length > 3) 0.5f else 0.58f
            val baseline = height / 2f - (textPaint.ascent() + textPaint.descent()) / 2f
            canvas.drawText(label, width / 2f, baseline, textPaint)
        }
    }
}

/** Açılış ekranındaki, kendi kendini kuran motif. */
class LogoView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var mark: LogoMark? = null
    private var t = 0f

    fun play(durationMs: Long) {
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = LinearInterpolator()
            addUpdateListener {
                t = it.animatedFraction
                invalidate()
            }
            start()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w > 0 && h > 0) mark = LogoMark(context, w.toFloat(), h.toFloat())
    }

    override fun onDraw(canvas: Canvas) {
        mark?.draw(canvas, t)
    }
}

/** Kart işaretlenince üstüne basılan mühür. */
class StampView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val stamp = StampMark(context)
    private var known = true

    fun press(known: Boolean, onDone: () -> Unit) {
        this.known = known
        contentDescription = if (known) "Bildim" else "Tekrar"
        invalidate()
        animate().cancel()
        visibility = VISIBLE
        alpha = 0f
        scaleX = 2.1f
        scaleY = 2.1f
        animate().alpha(1f).scaleX(1f).scaleY(1f)
            .setStartDelay(0)
            .setDuration(170)
            .withEndAction { postDelayed(onDone, 260) }
            .start()
    }

    fun clear() {
        animate().cancel()
        visibility = INVISIBLE
    }

    override fun onDraw(canvas: Canvas) {
        stamp.draw(canvas, width.toFloat(), height.toFloat(), known)
    }
}
