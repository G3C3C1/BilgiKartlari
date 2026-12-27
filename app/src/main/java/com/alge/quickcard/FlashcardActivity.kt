package com.alge.quickcard

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.os.Bundle
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class FlashcardActivity : AppCompatActivity() {

    private var topicName: String = "RANDOM"
    private var mode: String = "NORMAL"

    private var baseCards: List<Flashcard> = emptyList()
    private var originalCards: List<Flashcard> = emptyList()
    private var cards: List<Flashcard> = emptyList()
    private var currentIndex = 0
    private var showingFront = true
    private var isShuffled = false

    private lateinit var cardContainer: FrameLayout
    private lateinit var tvCardText: TextView
    private lateinit var tvHint: TextView
    private lateinit var tvCounter: TextView
    private lateinit var tvTopicTitle: TextView
    private lateinit var tvStatsSummary: TextView
    private lateinit var tvBookmark: TextView
    private lateinit var btnShuffle: Button
    private lateinit var btnMarkKnown: Button
    private lateinit var btnMarkUnknown: Button
    private lateinit var btnResetStats: TextView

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

        originalCards = when (mode) {
            "KNOWN" -> baseCards.filter { StatsStore.getStatus(this, it) == true }
            "UNKNOWN" -> baseCards.filter { StatsStore.getStatus(this, it) == false }
            "SAVED" -> baseCards.filter { StatsStore.isSaved(this, it) }
            "DUE" -> StatsStore.dueCards(this, baseCards)
            else -> baseCards
        }

        isShuffled = (topicName == "RANDOM")
        cards = if (isShuffled) originalCards.shuffled() else originalCards

        cardContainer = findViewById(R.id.cardContainer)
        tvCardText = findViewById(R.id.tvCardText)
        tvHint = findViewById(R.id.tvHint)
        tvCounter = findViewById(R.id.tvCounter)
        tvTopicTitle = findViewById(R.id.tvTopicTitle)
        tvStatsSummary = findViewById(R.id.tvStatsSummary)
        tvBookmark = findViewById(R.id.tvBookmark)
        btnShuffle = findViewById(R.id.btnShuffle)
        btnMarkKnown = findViewById(R.id.btnMarkKnown)
        btnMarkUnknown = findViewById(R.id.btnMarkUnknown)
        btnResetStats = findViewById(R.id.btnResetStats)

        val modeLabel = when (mode) {
            "KNOWN" -> " · ✅ Bildiklerim"
            "UNKNOWN" -> " · ❌ Bilmediklerim"
            "SAVED" -> " · ⭐ Kaydettiklerim"
            "DUE" -> " · 🔔 Bugünün Tekrarı"
            else -> ""
        }
        val sessionTitle = when {
            topicName != "RANDOM" -> topicName
            mode == "DUE" -> "Bugünün Tekrarı — Rastgele"
            else -> "Kendini Dene — Rastgele"
        }
        tvTopicTitle.text = sessionTitle + modeLabel

        cardContainer.cameraDistance = 12000f * resources.displayMetrics.density

        updateShuffleButtonText()
        updateBookmarkButton()

        if (cards.isEmpty()) {
            tvCardText.text = when {
                mode == "NORMAL" -> "Bu konuda henüz kart yok."
                mode == "SAVED" -> "Henüz kaydedilmiş kart yok.\nBir karttaki yıldıza dokunarak kaydedebilirsin."
                mode == "DUE" -> "Bugün tekrar bekleyen kart yok.\nYeni kartları çalışıp işaretledikçe tekrar zamanı burada görünür."
                else -> "Bu modda hiç kart yok.\nÖnce normal modda kart işaretlemelisin."
            }
            btnMarkKnown.isEnabled = false
            btnMarkUnknown.isEnabled = false
            tvBookmark.isEnabled = false
            tvCounter.text = "0 / 0"
        } else {
            updateCardView()
        }

        updateStatsSummary()

        cardContainer.setOnClickListener {
            if (cards.isNotEmpty()) flipCard()
        }

        btnShuffle.setOnClickListener {
            toggleShuffle()
        }

        tvBookmark.setOnClickListener {
            toggleBookmark()
        }

        btnMarkKnown.setOnClickListener {
            if (cards.isNotEmpty()) markCurrentCard(true)
        }

        btnMarkUnknown.setOnClickListener {
            if (cards.isNotEmpty()) markCurrentCard(false)
        }

        btnResetStats.setOnClickListener {
            confirmReset()
        }

        findViewById<Button>(R.id.btnPrev).setOnClickListener {
            if (currentIndex > 0) {
                currentIndex--
                showingFront = true
                updateCardView()
            } else {
                Toast.makeText(this, "İlk karttasın", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnNext).setOnClickListener {
            if (currentIndex < cards.size - 1) {
                currentIndex++
                showingFront = true
                updateCardView()
            } else {
                Toast.makeText(this, "Son karttasın", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun markCurrentCard(known: Boolean) {
        val card = cards[currentIndex]
        StatsStore.recordAnswer(this, card, known)
        updateStatsSummary()

        if (mode == "DUE") {
            cards = cards.filterIndexed { index, _ -> index != currentIndex }
            originalCards = cards
            currentIndex = currentIndex.coerceAtMost((cards.size - 1).coerceAtLeast(0))
            showingFront = true
            if (cards.isEmpty()) {
                tvCardText.text = "Bugünkü tekrarlar tamamlandı."
                tvHint.text = "🔥 Seri: ${StatsStore.currentStreakDays(this)} gün"
                tvCounter.text = "0 / 0"
                btnMarkKnown.isEnabled = false
                btnMarkUnknown.isEnabled = false
                tvBookmark.isEnabled = false
            } else {
                updateCardView()
            }
            return
        }

        if (currentIndex < cards.size - 1) {
            currentIndex++
            showingFront = true
            updateCardView()
        } else {
            Toast.makeText(this, "Son karta ulaştın", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateStatsSummary() {
        val knownCount = baseCards.count { StatsStore.getStatus(this, it) == true }
        val unknownCount = baseCards.count { StatsStore.getStatus(this, it) == false }
        val answered = knownCount + unknownCount
        val percent = if (answered > 0) (knownCount * 100 / answered) else 0

        tvStatsSummary.text = "✅ $knownCount      ❌ $unknownCount      %$percent"
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle("Çalışma Verilerini Sıfırla")
            .setMessage(
                if (topicName == "RANDOM")
                    "Tüm işaretlemeler, tekrar planı ve günlük seri silinecek. Emin misin?"
                else
                    "\"$topicName\" konusundaki işaretlemeler ve tekrar planı silinecek. Emin misin?"
            )
            .setPositiveButton("Sıfırla") { _, _ ->
                if (topicName == "RANDOM") {
                    StatsStore.clearAll(this)
                } else {
                    StatsStore.clearAllForTopic(this, baseCards)
                }
                updateStatsSummary()
                if (mode == "DUE") {
                    originalCards = StatsStore.dueCards(this, baseCards)
                    cards = if (isShuffled) originalCards.shuffled() else originalCards
                    currentIndex = 0
                    showingFront = true
                    if (cards.isEmpty()) {
                        tvCardText.text = "Bugün tekrar bekleyen kart yok."
                        tvHint.text = ""
                        tvCounter.text = "0 / 0"
                        btnMarkKnown.isEnabled = false
                        btnMarkUnknown.isEnabled = false
                        tvBookmark.isEnabled = false
                    } else {
                        btnMarkKnown.isEnabled = true
                        btnMarkUnknown.isEnabled = true
                        tvBookmark.isEnabled = true
                        updateCardView()
                    }
                }
                Toast.makeText(this, "Sıfırlandı", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    private fun toggleShuffle() {
        isShuffled = !isShuffled
        cards = if (isShuffled) originalCards.shuffled() else originalCards
        currentIndex = 0
        showingFront = true
        updateShuffleButtonText()
        updateCardView()
        val mesaj = if (isShuffled) "Kartlar karıştırıldı" else "Sıralı moda geçildi"
        Toast.makeText(this, mesaj, Toast.LENGTH_SHORT).show()
    }

    private fun updateShuffleButtonText() {
        btnShuffle.text = if (isShuffled) "🔢 Sıralı Göster" else "🔀 Rastgele Karıştır"
    }

    private fun updateBookmarkButton() {
        val saved = cards.getOrNull(currentIndex)?.let { StatsStore.isSaved(this, it) } == true
        tvBookmark.text = if (saved) "★" else "☆"
        tvBookmark.contentDescription = if (saved) "Kaydedilenlerden çıkar" else "Kartı kaydet"
    }

    private fun toggleBookmark() {
        val card = cards.getOrNull(currentIndex) ?: return
        val saved = StatsStore.toggleSaved(this, card)
        if (mode == "SAVED" && !saved) {
            cards = cards.filterNot { it == card }
            originalCards = originalCards.filterNot { it == card }
            if (currentIndex >= cards.size) currentIndex = (cards.size - 1).coerceAtLeast(0)
            showingFront = true
        }

        updateBookmarkButton()
        if (cards.isEmpty()) {
            tvCardText.text = "Kaydedilen kart kalmadı."
            tvHint.text = ""
            tvCounter.text = "0 / 0"
            btnMarkKnown.isEnabled = false
            btnMarkUnknown.isEnabled = false
            tvBookmark.isEnabled = false
        } else {
            btnMarkKnown.isEnabled = true
            btnMarkUnknown.isEnabled = true
            updateCardView()
        }
        Toast.makeText(this, if (saved) "Kart kaydedildi" else "Kayıtlı kartlardan çıkarıldı", Toast.LENGTH_SHORT).show()
    }

    private fun updateCardView() {
        if (cards.isEmpty()) return
        val card = cards[currentIndex]
        updateBookmarkButton()
        tvCardText.text = if (showingFront) card.question else card.answer
        tvHint.text = if (showingFront) "Cevabı görmek için karta dokun" else "Soruya dönmek için tekrar dokun"
        tvCounter.text = "${currentIndex + 1} / ${cards.size}"

        cardContainer.setBackgroundResource(
            if (showingFront) R.drawable.bg_card_front else R.drawable.bg_card_back
        )
    }

    private fun flipCard() {
        val flipOut = ObjectAnimator.ofFloat(cardContainer, "scaleX", 1f, 0f)
        val flipIn = ObjectAnimator.ofFloat(cardContainer, "scaleX", 0f, 1f)
        flipOut.duration = 150
        flipIn.duration = 150

        flipOut.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                showingFront = !showingFront
                updateCardView()
                flipIn.start()
            }
        })

        val set = AnimatorSet()
        set.play(flipOut)
        set.start()
    }
}