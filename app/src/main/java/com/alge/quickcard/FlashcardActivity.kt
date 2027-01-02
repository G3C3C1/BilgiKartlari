package com.alge.quickcard

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import kotlin.math.abs

class FlashcardActivity : AppCompatActivity() {

    private var topicName: String = "RANDOM"
    private var mode: String = "NORMAL"

    private var baseCards: List<Flashcard> = emptyList()
    private var originalCards: List<Flashcard> = emptyList()
    private var cards: List<Flashcard> = emptyList()
    private var currentIndex = 0
    private var showingFront = true
    private var isShuffled = false

    /** Kart hareket ederken gelen dokunuşlar yok sayılır. */
    private var animating = false

    private lateinit var cardContainer: CardFaceView
    private lateinit var deckBack1: View
    private lateinit var deckBack2: View
    private lateinit var stampView: StampView
    private lateinit var tvCardText: TextView
    private lateinit var tvHint: TextView
    private lateinit var tvCounter: TextView
    private lateinit var tvStatsSummary: TextView
    private lateinit var progressDeck: ProgressBar
    private lateinit var btnBookmark: ImageButton
    private lateinit var btnShuffle: Button
    private lateinit var btnMarkKnown: Button
    private lateinit var btnMarkUnknown: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_flashcard)
        applySystemBarInsets()

        topicName = intent.getStringExtra("TOPIC") ?: "RANDOM"
        mode = intent.getStringExtra("MODE") ?: "NORMAL"

        baseCards = if (topicName == "RANDOM") {
            CardRepository.allCards
        } else {
            CardRepository.cardsForTopic(topicName)
        }

        if (savedInstanceState == null || !restoreSession(savedInstanceState)) {
            originalCards = cardsForMode()
            isShuffled = topicName == "RANDOM"
            cards = if (isShuffled) originalCards.shuffled() else originalCards
        }

        cardContainer = findViewById(R.id.cardContainer)
        deckBack1 = findViewById(R.id.deckBack1)
        deckBack2 = findViewById(R.id.deckBack2)
        stampView = findViewById(R.id.stampView)
        tvCardText = findViewById(R.id.tvCardText)
        tvHint = findViewById(R.id.tvHint)
        tvCounter = findViewById(R.id.tvCounter)
        tvStatsSummary = findViewById(R.id.tvStatsSummary)
        progressDeck = findViewById(R.id.progressDeck)
        btnBookmark = findViewById(R.id.btnBookmark)
        btnShuffle = findViewById(R.id.btnShuffle)
        btnMarkKnown = findViewById(R.id.btnMarkKnown)
        btnMarkUnknown = findViewById(R.id.btnMarkUnknown)

        findViewById<TextView>(R.id.tvTopicTitle).text =
            if (topicName == "RANDOM") "Karışık çalışma" else TopicStyle.of(topicName).title ?: topicName
        findViewById<TextView>(R.id.tvModeTitle).apply {
            text = when (mode) {
                "KNOWN" -> "Bildiklerim"
                "UNKNOWN" -> "Bilmediklerim"
                "SAVED" -> "Kaydettiklerim"
                "DUE" -> "Bugünün tekrarı"
                else -> ""
            }
            visibility = if (mode == "NORMAL") View.GONE else View.VISIBLE
        }

        cardContainer.cameraDistance = 12000f * resources.displayMetrics.density

        updateShuffleButton()
        updateStatsSummary()
        showCurrentOrEmpty()

        setUpCardTouch()
        btnShuffle.setOnClickListener { toggleShuffle() }
        btnBookmark.setOnClickListener { toggleBookmark() }
        btnMarkKnown.setOnClickListener { markCurrentCard(true) }
        btnMarkUnknown.setOnClickListener { markCurrentCard(false) }
        findViewById<View>(R.id.btnReset).setOnClickListener { confirmReset() }
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnPrev).setOnClickListener { goTo(-1) }
        findViewById<View>(R.id.btnNext).setOnClickListener { goTo(1) }
    }

    @Suppress("DEPRECATION")
    override fun finish() {
        super.finish()
        overridePendingTransition(R.anim.screen_pop_enter, R.anim.screen_pop_exit)
    }

    private fun cardsForMode(): List<Flashcard> = when (mode) {
        "KNOWN" -> baseCards.filter { StatsStore.getStatus(this, it) == true }
        "UNKNOWN" -> baseCards.filter { StatsStore.getStatus(this, it) == false }
        "SAVED" -> baseCards.filter { StatsStore.isSaved(this, it) }
        "DUE" -> StatsStore.dueCards(this, baseCards)
        else -> baseCards
    }

    // region Ekran dönünce kalınan yer korunur

    override fun onSaveInstanceState(outState: Bundle) {
        val positions = baseCards.withIndex().associate { it.value to it.index }
        fun indices(list: List<Flashcard>) = list.mapNotNull { positions[it] }.toIntArray()
        outState.putIntArray(STATE_CARDS, indices(cards))
        outState.putIntArray(STATE_ORIGINAL, indices(originalCards))
        outState.putInt(STATE_INDEX, currentIndex)
        outState.putBoolean(STATE_FRONT, showingFront)
        outState.putBoolean(STATE_SHUFFLED, isShuffled)
        super.onSaveInstanceState(outState)
    }

    private fun restoreSession(state: Bundle): Boolean {
        val order = state.getIntArray(STATE_CARDS) ?: return false
        val original = state.getIntArray(STATE_ORIGINAL) ?: return false
        cards = order.toList().mapNotNull { baseCards.getOrNull(it) }
        originalCards = original.toList().mapNotNull { baseCards.getOrNull(it) }
        currentIndex = state.getInt(STATE_INDEX).coerceIn(0, (cards.size - 1).coerceAtLeast(0))
        showingFront = state.getBoolean(STATE_FRONT, true)
        isShuffled = state.getBoolean(STATE_SHUFFLED)
        return true
    }

    // endregion

    // region Kart içeriği

    private fun showCurrentOrEmpty() {
        val hasCards = cards.isNotEmpty()
        btnMarkKnown.isEnabled = hasCards
        btnMarkUnknown.isEnabled = hasCards
        btnShuffle.isEnabled = hasCards
        btnBookmark.visibility = if (hasCards) View.VISIBLE else View.GONE
        if (hasCards) updateCardView() else showEmptyCard()
        updateDeck()
    }

    private fun showEmptyCard() {
        cardContainer.front = true
        tvCardText.gravity = Gravity.CENTER
        tvCardText.setTextColor(ContextCompat.getColor(this, R.color.card_front_text))
        tvHint.setTextColor(ContextCompat.getColor(this, R.color.card_front_hint))
        tvCardText.text = when (mode) {
            "NORMAL" -> "Bu konuda henüz kart yok."
            "SAVED" -> "Kaydedilmiş kart yok. Bir kartın köşesindeki yer işaretine dokunarak kaydedebilirsin."
            "DUE" -> "Bugün tekrar bekleyen kart yok."
            else -> "Bu listede kart yok. Kartları işaretledikçe burada birikir."
        }
        val streak = StatsStore.currentStreakDays(this)
        tvHint.text = if (mode == "DUE" && streak > 0) "$streak gündür çalışıyorsun" else ""
        tvCounter.text = ""
        progressDeck.progress = 0
    }

    private fun updateCardView() {
        val card = cards.getOrNull(currentIndex) ?: return
        val text = if (showingFront) card.question else card.answer
        val textColor = ContextCompat.getColor(
            this, if (showingFront) R.color.card_front_text else R.color.card_back_text
        )
        val hintColor = ContextCompat.getColor(
            this, if (showingFront) R.color.card_front_hint else R.color.card_back_hint
        )
        cardContainer.front = showingFront
        tvCardText.text = text
        tvCardText.setTextColor(textColor)
        // Uzun cevaplar ortalanınca okunmuyor, sola yaslanır.
        tvCardText.gravity =
            if (text.length > LONG_TEXT) Gravity.CENTER_VERTICAL or Gravity.START else Gravity.CENTER
        tvHint.setTextColor(hintColor)
        tvHint.text = if (showingFront) "Cevap için dokun, geçmek için kaydır" else "Soruya dönmek için dokun"
        btnBookmark.setColorFilter(hintColor)
        updateBookmarkButton()

        tvCounter.text = "${currentIndex + 1} / ${cards.size}"
        progressDeck.max = cards.size
        progressDeck.progress = currentIndex + 1
    }

    private fun updateDeck() {
        val remaining = cards.size - currentIndex - 1
        deckBack1.visibility = if (remaining >= 1) View.VISIBLE else View.INVISIBLE
        deckBack2.visibility = if (remaining >= 2) View.VISIBLE else View.INVISIBLE
    }

    private fun updateStatsSummary() {
        val known = baseCards.count { StatsStore.getStatus(this, it) == true }
        val unknown = baseCards.count { StatsStore.getStatus(this, it) == false }
        tvStatsSummary.text = "$known bildim, $unknown tekrar"
    }

    private fun updateBookmarkButton() {
        val saved = cards.getOrNull(currentIndex)?.let { StatsStore.isSaved(this, it) } == true
        btnBookmark.setImageResource(if (saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark)
        btnBookmark.contentDescription = if (saved) "Kaydedilenlerden çıkar" else "Kartı kaydet"
    }

    private fun updateShuffleButton() {
        btnShuffle.text = if (isShuffled) "Sırala" else "Karıştır"
        btnShuffle.setCompoundDrawablesRelativeWithIntrinsicBounds(
            if (isShuffled) R.drawable.ic_ordered else R.drawable.ic_shuffle, 0, 0, 0
        )
    }

    // endregion

    // region Hareketler

    @SuppressLint("ClickableViewAccessibility")
    private fun setUpCardTouch() {
        cardContainer.setOnClickListener { flipCard() }

        val slop = ViewConfiguration.get(this).scaledTouchSlop
        val flingSpeed = 900f * resources.displayMetrics.density
        var startX = 0f
        var tracking = false
        var dragging = false
        var tracker: VelocityTracker? = null

        cardContainer.setOnTouchListener { view, event ->
            // Animasyon sırasında başlayan dokunuş, animasyon bitse de yok sayılır.
            if (event.actionMasked == MotionEvent.ACTION_DOWN) tracking = !animating && cards.isNotEmpty()
            if (!tracking || animating) return@setOnTouchListener true
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    dragging = false
                    tracker?.recycle()
                    tracker = VelocityTracker.obtain()
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startX
                    if (!dragging && abs(dx) > slop) {
                        dragging = true
                        view.isPressed = false
                    }
                    if (dragging) {
                        // Hız, kartla birlikte kaymayan ekran koordinatından ölçülür.
                        val raw = MotionEvent.obtain(event)
                        raw.setLocation(event.rawX, event.rawY)
                        tracker?.addMovement(raw)
                        raw.recycle()
                        view.translationX = dx
                        view.rotation = dx / view.width * 9f
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val dx = event.rawX - startX
                    tracker?.computeCurrentVelocity(1000)
                    val speed = tracker?.xVelocity ?: 0f
                    tracker?.recycle()
                    tracker = null
                    if (dragging) {
                        val far = abs(dx) > view.width * 0.28f
                        val fast = abs(speed) > flingSpeed && speed * dx > 0
                        val go = event.actionMasked == MotionEvent.ACTION_UP && (far || fast)
                        if (go) goTo(if (dx < 0) 1 else -1) else settleCard()
                    } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                        view.performClick()
                    }
                }
            }
            true
        }
    }

    private fun settleCard() {
        cardContainer.animate().translationX(0f).rotation(0f)
            .setDuration(260).setInterpolator(OvershootInterpolator(1.4f)).start()
    }

    private fun goTo(step: Int) {
        if (animating || cards.isEmpty()) return
        val target = currentIndex + step
        if (target !in cards.indices) {
            settleCard()
            Toast.makeText(
                this, if (step < 0) "İlk karttasın" else "Son karttasın", Toast.LENGTH_SHORT
            ).show()
            return
        }
        swapCard(exitTo = -step) { currentIndex = target }
    }

    /** Öndeki kartı [exitTo] yönüne (-1 sol, 1 sağ) uçurur, [change] sonrası yeni kartı desteden çıkarır. */
    private fun swapCard(exitTo: Int, change: () -> Unit) {
        animating = true
        val distance = cardContainer.width * 1.25f
        cardContainer.animate()
            .translationX(exitTo * distance)
            .rotation(exitTo * 12f)
            .setDuration(210)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                change()
                showingFront = true
                stampView.clear()
                showCurrentOrEmpty()
                cardContainer.apply {
                    translationX = 0f
                    rotation = 0f
                    scaleX = 0.94f
                    scaleY = 0.94f
                    translationY = 12f * resources.displayMetrics.density
                    alpha = 0.4f
                }
                cardContainer.animate()
                    .scaleX(1f).scaleY(1f).translationY(0f).alpha(1f)
                    .setDuration(230)
                    .setInterpolator(DecelerateInterpolator())
                    .withEndAction { animating = false }
                    .start()
            }
            .start()
    }

    private fun flipCard() {
        if (animating || cards.isEmpty()) return
        animating = true
        val lift = 0.95f
        cardContainer.animate()
            .rotationY(90f).scaleX(lift).scaleY(lift)
            .setDuration(170)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                showingFront = !showingFront
                updateCardView()
                cardContainer.rotationY = -90f
                cardContainer.animate()
                    .rotationY(0f).scaleX(1f).scaleY(1f)
                    .setDuration(260)
                    .setInterpolator(OvershootInterpolator(1.1f))
                    .withEndAction { animating = false }
                    .start()
            }
            .start()
    }

    // endregion

    // region İşlemler

    private fun markCurrentCard(known: Boolean) {
        if (animating) return
        val card = cards.getOrNull(currentIndex) ?: return
        animating = true
        StatsStore.recordAnswer(this, card, known)
        updateStatsSummary()
        cardContainer.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)

        stampView.press(known) {
            val direction = if (known) 1 else -1
            when {
                mode == "DUE" -> swapCard(direction) {
                    val marked = currentIndex
                    cards = cards.filterIndexed { index, _ -> index != marked }
                    originalCards = cards
                    currentIndex = currentIndex.coerceAtMost((cards.size - 1).coerceAtLeast(0))
                }
                currentIndex < cards.size - 1 -> swapCard(direction) { currentIndex++ }
                else -> {
                    stampView.clear()
                    animating = false
                    Toast.makeText(this, "Son karta ulaştın", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun toggleShuffle() {
        if (animating || cards.isEmpty()) return
        isShuffled = !isShuffled
        updateShuffleButton()
        fanDeck()
        swapCard(exitTo = -1) {
            cards = if (isShuffled) originalCards.shuffled() else originalCards
            currentIndex = 0
        }
    }

    /** Karıştırırken arkadaki kartlar yelpaze gibi açılıp kapanır. */
    private fun fanDeck() {
        listOf(deckBack1 to 7f, deckBack2 to -7f).forEach { (view, angle) ->
            view.animate().rotation(angle).setDuration(190)
                .withEndAction { view.animate().rotation(0f).setDuration(240).start() }
                .start()
        }
    }

    private fun toggleBookmark() {
        if (animating) return
        val card = cards.getOrNull(currentIndex) ?: return
        val saved = StatsStore.toggleSaved(this, card)
        if (mode == "SAVED" && !saved) {
            swapCard(exitTo = -1) {
                cards = cards.filterNot { it == card }
                originalCards = originalCards.filterNot { it == card }
                currentIndex = currentIndex.coerceAtMost((cards.size - 1).coerceAtLeast(0))
            }
        } else {
            updateBookmarkButton()
            btnBookmark.scaleX = 0.6f
            btnBookmark.scaleY = 0.6f
            btnBookmark.animate().scaleX(1f).scaleY(1f)
                .setDuration(320).setInterpolator(OvershootInterpolator(3f)).start()
        }
        Toast.makeText(
            this, if (saved) "Kart kaydedildi" else "Kaydedilenlerden çıkarıldı", Toast.LENGTH_SHORT
        ).show()
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle("Çalışma verilerini sıfırla")
            .setMessage(
                if (topicName == "RANDOM")
                    "Tüm işaretlemeler, tekrar planı ve günlük seri silinecek. Emin misin?"
                else
                    "\"${TopicStyle.of(topicName).title ?: topicName}\" konusundaki işaretlemeler ve tekrar planı silinecek. Emin misin?"
            )
            .setPositiveButton("Sıfırla") { _, _ ->
                if (topicName == "RANDOM") {
                    StatsStore.clearAll(this)
                } else {
                    StatsStore.clearAllForTopic(this, baseCards)
                }
                updateStatsSummary()
                if (mode == "DUE") {
                    originalCards = cardsForMode()
                    cards = if (isShuffled) originalCards.shuffled() else originalCards
                    currentIndex = 0
                    showingFront = true
                    showCurrentOrEmpty()
                }
                Toast.makeText(this, "Sıfırlandı", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    // endregion

    private companion object {
        const val LONG_TEXT = 170
        const val STATE_CARDS = "cards"
        const val STATE_ORIGINAL = "original"
        const val STATE_INDEX = "index"
        const val STATE_FRONT = "front"
        const val STATE_SHUFFLED = "shuffled"
    }
}
