package com.alge.quickcard

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.OnBackPressedCallback
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    // BURAYI KENDİ BİLGİLERİNLE DEĞİŞTİR
    private val iletisimEmail = "alge@gmail.com"
    private val instagramKullaniciAdi = "gececi.yusuf"

    private var selectedMode = "NORMAL" // NORMAL, KNOWN, UNKNOWN
    private var showingParentTopics: String? = null
    private lateinit var parentBackCallback: OnBackPressedCallback

    private lateinit var rvTopics: RecyclerView
    private lateinit var cardRandom: LinearLayout
    private lateinit var tvHeaderSubtitle: TextView
    private lateinit var tvProgressSummary: TextView
    private lateinit var tvKnownSummary: TextView
    private lateinit var tvRandomTitle: TextView
    private lateinit var tvRandomSubtitle: TextView
    private lateinit var progressStudy: ProgressBar
    private lateinit var btnModeNormal: Button
    private lateinit var btnModeKnown: Button
    private lateinit var btnModeUnknown: Button
    private lateinit var btnModeSaved: Button
    private lateinit var btnModeDue: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        applySystemBarInsets()

        showingParentTopics = savedInstanceState?.getString(STATE_SHOWING_PARENT_TOPIC)
        rvTopics = findViewById(R.id.rvTopics)
        rvTopics.layoutManager = LinearLayoutManager(this)

        cardRandom = findViewById(R.id.cardRandom)
        tvHeaderSubtitle = findViewById(R.id.tvHeaderSubtitle)
        tvProgressSummary = findViewById(R.id.tvProgressSummary)
        tvKnownSummary = findViewById(R.id.tvKnownSummary)
        tvRandomTitle = findViewById(R.id.tvRandomTitle)
        tvRandomSubtitle = findViewById(R.id.tvRandomSubtitle)
        progressStudy = findViewById(R.id.progressStudy)
        btnModeNormal = findViewById(R.id.btnModeNormal)
        btnModeKnown = findViewById(R.id.btnModeKnown)
        btnModeUnknown = findViewById(R.id.btnModeUnknown)
        btnModeSaved = findViewById(R.id.btnModeSaved)
        btnModeDue = findViewById(R.id.btnModeDue)

        btnModeNormal.setOnClickListener { selectMode("NORMAL") }
        btnModeKnown.setOnClickListener { selectMode("KNOWN") }
        btnModeUnknown.setOnClickListener { selectMode("UNKNOWN") }
        btnModeSaved.setOnClickListener { selectMode("SAVED") }
        btnModeDue.setOnClickListener { selectMode("DUE") }

        tvHeaderSubtitle.setOnClickListener {
            if (showingParentTopics != null) {
                showingParentTopics = null
                updateHeaderSubtitle()
                refreshTopics()
            }
        }
        parentBackCallback = object : OnBackPressedCallback(showingParentTopics != null) {
            override fun handleOnBackPressed() {
                showingParentTopics = null
                updateHeaderSubtitle()
                refreshTopics()
            }
        }
        onBackPressedDispatcher.addCallback(this, parentBackCallback)

        selectMode("NORMAL")

        cardRandom.setOnClickListener {
            val intent = Intent(this, FlashcardActivity::class.java)
            intent.putExtra("TOPIC", "RANDOM")
            intent.putExtra("MODE", selectedMode)
            startActivity(intent)
        }

        findViewById<LinearLayout>(R.id.btnContact).setOnClickListener {
            showContactDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        // Flashcard ekranından dönünce işaretlemeler değişmiş olabilir, listeyi tazele
        refreshTopics()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_SHOWING_PARENT_TOPIC, showingParentTopics)
        super.onSaveInstanceState(outState)
    }

    private fun selectMode(mode: String) {
        selectedMode = mode

        btnModeNormal.setBackgroundResource(if (mode == "NORMAL") R.drawable.bg_button_shuffle else R.drawable.bg_button_pill)
        btnModeKnown.setBackgroundResource(if (mode == "KNOWN") R.drawable.bg_button_shuffle else R.drawable.bg_button_pill)
        btnModeUnknown.setBackgroundResource(if (mode == "UNKNOWN") R.drawable.bg_button_shuffle else R.drawable.bg_button_pill)
        btnModeSaved.setBackgroundResource(if (mode == "SAVED") R.drawable.bg_button_shuffle else R.drawable.bg_button_pill)
        btnModeDue.setBackgroundResource(if (mode == "DUE") R.drawable.bg_button_shuffle else R.drawable.bg_button_pill)

        updateHeaderSubtitle()

        refreshTopics()
    }

    private fun updateHeaderSubtitle() {
        tvHeaderSubtitle.text = if (showingParentTopics != null) {
            "‹ $showingParentTopics"
        } else when (selectedMode) {
            "KNOWN" -> "✅ Bildiğin kartlarla çalış"
            "UNKNOWN" -> "❌ Bilmediğin kartlarla çalış"
            "SAVED" -> "⭐ Kaydettiğin kartlarla çalış"
            "DUE" -> "🔔 Bugün tekrar etmen gereken kartlar"
            else -> "KPSS Tarih — Bilgi Kartları"
        }
        tvHeaderSubtitle.isClickable = showingParentTopics != null
        tvHeaderSubtitle.isFocusable = showingParentTopics != null
        parentBackCallback.isEnabled = showingParentTopics != null
    }

    private fun refreshTopics() {
        val selectedParent = showingParentTopics
        val topicsToShow = selectedParent?.let { CardRepository.subtopics(it) }
            ?: CardRepository.mainTopics
        val topics = topicsToShow.mapNotNull { topic ->
            val topicCards = topic.cards
            val count = when (selectedMode) {
                "KNOWN" -> topicCards.count { StatsStore.getStatus(this, it) == true }
                "UNKNOWN" -> topicCards.count { StatsStore.getStatus(this, it) == false }
                "SAVED" -> topicCards.count { StatsStore.isSaved(this, it) }
                "DUE" -> StatsStore.dueCards(this, topicCards).size
                else -> topicCards.size
            }
            if (selectedMode != "NORMAL" && count == 0) null else topic.name to count
        }

        rvTopics.adapter = TopicAdapter(topics) { selectedTopic ->
            if (CardRepository.subtopics(selectedTopic).isNotEmpty()) {
                showingParentTopics = selectedTopic
                updateHeaderSubtitle()
                refreshTopics()
                return@TopicAdapter
            }

            val intent = Intent(this, FlashcardActivity::class.java)
            intent.putExtra("TOPIC", selectedTopic)
            intent.putExtra("MODE", selectedMode)
            startActivity(intent)
        }

        val hicKartYok = selectedMode != "NORMAL" && topics.isEmpty()
        val dueCount = StatsStore.dueCards(this, CardRepository.allCards).size
        val streak = StatsStore.currentStreakDays(this)
        val totalCards = CardRepository.allCards.size
        val learnedCards = CardRepository.allCards.count { StatsStore.getStatus(this, it) == true }
        val learningPercent = if (totalCards == 0) 0 else (learnedCards * 100 / totalCards)

        tvProgressSummary.text = "$learnedCards / $totalCards kart öğrenildi"
        tvKnownSummary.text = "$learningPercent%"
        progressStudy.progress = learningPercent

        tvRandomTitle.text = when (selectedMode) {
            "KNOWN" -> "✅ Bildiklerini Çalış"
            "UNKNOWN" -> "❌ Zorlandıklarını Çalış"
            "SAVED" -> "⭐ Kaydettiklerini Çalış"
            "DUE" -> "🔔 Bugünün Tekrarı"
            else -> "🎲 Kendini Dene"
        }
        tvRandomSubtitle.text = if (selectedMode == "DUE") {
            "$dueCount kart sırada · 🔥 $streak gün seri"
        } else {
            "Rastgele kart · Bugün $dueCount tekrar · 🔥 $streak gün seri"
        }
        cardRandom.alpha = if (hicKartYok && selectedMode != "DUE") 0.4f else 1f
        cardRandom.isEnabled = !hicKartYok || selectedMode == "DUE"
    }

    companion object {
        private const val STATE_SHOWING_PARENT_TOPIC = "showing_parent_topic"
    }

    private fun showContactDialog() {
        val secenekler = arrayOf("📧 E-posta Gönder", "📸 Instagram'da Takip Et")

        AlertDialog.Builder(this)
            .setTitle("Bize Ulaşın")
            .setMessage(
                "Öneri, istek veya hata bildirimlerin için bizimle iletişime geç!\n" +
                        "e-posta: $iletisimEmail\n" +
                        "instagram: $instagramKullaniciAdi ile ulaşabilirsiniz."
            )
            .setItems(secenekler) { _, which ->
                when (which) {
                    0 -> sendEmail()
                    1 -> openInstagram()
                }
            }
            .setNegativeButton("Kapat", null)
            .show()
    }

    private fun sendEmail() {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$iletisimEmail")
            putExtra(Intent.EXTRA_SUBJECT, "QuickCard - Öneri / Hata Bildirimi")
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            android.widget.Toast.makeText(this, "E-posta uygulaması bulunamadı", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun openInstagram() {
        val intent = try {
            Intent(Intent.ACTION_VIEW, Uri.parse("instagram://user?username=$instagramKullaniciAdi"))
        } catch (e: Exception) {
            Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/$instagramKullaniciAdi"))
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/$instagramKullaniciAdi")))
        }
    }
}