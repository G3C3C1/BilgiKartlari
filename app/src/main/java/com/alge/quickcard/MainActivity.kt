package com.alge.quickcard

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    // İletişim bilgileri res/values/strings.xml içinde; Instagram boş bırakılırsa gösterilmez.
    private val iletisimEmail by lazy { getString(R.string.contact_email) }
    private val instagramKullaniciAdi by lazy { getString(R.string.contact_instagram) }

    private var selectedMode = "NORMAL" // NORMAL, KNOWN, UNKNOWN, SAVED, DUE
    private var showingParentTopics: String? = null
    private lateinit var parentBackCallback: OnBackPressedCallback

    private lateinit var rvTopics: RecyclerView
    private lateinit var cardRandom: View
    private lateinit var emblemProgress: EmblemView
    private lateinit var tvProgressSummary: TextView
    private lateinit var tvStreak: TextView
    private lateinit var tvRandomTitle: TextView
    private lateinit var tvRandomSubtitle: TextView
    private lateinit var tvListTitle: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var modeButtons: Map<String, Button>

    private val topicAdapter = TopicAdapter(::openTopic)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        applySystemBarInsets()

        showingParentTopics = savedInstanceState?.getString(STATE_SHOWING_PARENT_TOPIC)
        selectedMode = savedInstanceState?.getString(STATE_MODE) ?: "NORMAL"

        rvTopics = findViewById(R.id.rvTopics)
        rvTopics.layoutManager = LinearLayoutManager(this)
        rvTopics.adapter = topicAdapter
        rvTopics.layoutAnimation = AnimationUtils.loadLayoutAnimation(this, R.anim.list_enter)

        cardRandom = findViewById(R.id.cardRandom)
        emblemProgress = findViewById(R.id.emblemProgress)
        tvProgressSummary = findViewById(R.id.tvProgressSummary)
        tvStreak = findViewById(R.id.tvStreak)
        tvRandomTitle = findViewById(R.id.tvRandomTitle)
        tvRandomSubtitle = findViewById(R.id.tvRandomSubtitle)
        tvListTitle = findViewById(R.id.tvListTitle)
        tvEmpty = findViewById(R.id.tvEmpty)

        modeButtons = mapOf(
            "NORMAL" to findViewById(R.id.btnModeNormal),
            "DUE" to findViewById(R.id.btnModeDue),
            "UNKNOWN" to findViewById(R.id.btnModeUnknown),
            "KNOWN" to findViewById(R.id.btnModeKnown),
            "SAVED" to findViewById(R.id.btnModeSaved)
        )
        modeButtons.forEach { (mode, button) ->
            button.setOnClickListener {
                selectedMode = mode
                refreshTopics(animate = true)
            }
        }

        parentBackCallback = object : OnBackPressedCallback(showingParentTopics != null) {
            override fun handleOnBackPressed() = showTopics(null)
        }
        onBackPressedDispatcher.addCallback(this, parentBackCallback)
        tvListTitle.setOnClickListener {
            if (showingParentTopics != null) showTopics(null)
        }

        cardRandom.setOnClickListener { openCards("RANDOM") }
        findViewById<View>(R.id.btnContact).setOnClickListener { showContactDialog() }
    }

    override fun onResume() {
        super.onResume()
        // Kart ekranından dönünce işaretlemeler değişmiş olabilir, listeyi tazele
        refreshTopics(animate = false)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_SHOWING_PARENT_TOPIC, showingParentTopics)
        outState.putString(STATE_MODE, selectedMode)
        super.onSaveInstanceState(outState)
    }

    private fun showTopics(parentName: String?) {
        showingParentTopics = parentName
        refreshTopics(animate = true)
    }

    private fun openTopic(name: String) {
        if (CardRepository.subtopics(name).isNotEmpty()) showTopics(name) else openCards(name)
    }

    private fun openCards(topic: String) {
        startActivity(
            Intent(this, FlashcardActivity::class.java)
                .putExtra("TOPIC", topic)
                .putExtra("MODE", selectedMode)
        )
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit)
    }

    private fun countFor(mode: String, cards: List<Flashcard>): Int = when (mode) {
        "KNOWN" -> cards.count { StatsStore.getStatus(this, it) == true }
        "UNKNOWN" -> cards.count { StatsStore.getStatus(this, it) == false }
        "SAVED" -> cards.count { StatsStore.isSaved(this, it) }
        "DUE" -> StatsStore.dueCards(this, cards).size
        else -> cards.size
    }

    private fun refreshTopics(animate: Boolean) {
        val parent = showingParentTopics
        parentBackCallback.isEnabled = parent != null
        tvListTitle.text = parent ?: "Konular"
        tvListTitle.isClickable = parent != null
        tvListTitle.isFocusable = parent != null
        tvListTitle.contentDescription = parent?.let { "$it, tüm konulara dön" }
        tvListTitle.setCompoundDrawablesRelativeWithIntrinsicBounds(
            if (parent != null) R.drawable.ic_back else 0, 0, 0, 0
        )

        val topics = parent?.let { CardRepository.subtopics(it) } ?: CardRepository.mainTopics
        val rows = topics.mapNotNull { topic ->
            val count = countFor(selectedMode, topic.cards)
            if (selectedMode != "NORMAL" && count == 0) null
            else TopicRow(
                topic.name, count, countFor("KNOWN", topic.cards), topic.cards.size,
                showKnown = selectedMode == "NORMAL"
            )
        }
        topicAdapter.submit(rows)
        if (animate) rvTopics.scheduleLayoutAnimation()

        tvEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        tvEmpty.text = when (selectedMode) {
            "DUE" -> "Bugün tekrar bekleyen kart yok. Kartları işaretledikçe tekrar günü gelenler burada listelenir."
            "SAVED" -> "Kaydedilmiş kart yok. Bir kartın köşesindeki yer işaretine dokunarak kaydedebilirsin."
            "UNKNOWN" -> "Bilmediğini işaretlediğin kart yok."
            else -> "Bildiğini işaretlediğin kart yok."
        }

        val all = CardRepository.allCards
        val learned = countFor("KNOWN", all)
        val due = countFor("DUE", all)
        val streak = StatsStore.currentStreakDays(this)
        val ratio = if (all.isEmpty()) 0f else learned / all.size.toFloat()

        emblemProgress.bind("%${(ratio * 100).toInt()}", null, ratio, animate = true)
        tvProgressSummary.text = "${all.size} karttan $learned tanesini öğrendin"
        tvStreak.text = when {
            streak > 0 && due > 0 -> "$streak gündür çalışıyorsun. Bugün $due kart tekrar bekliyor."
            streak > 0 -> "$streak gündür çalışıyorsun. Bugünkü tekrarlar tamam."
            due > 0 -> "Bugün $due kart tekrar bekliyor."
            else -> "İlk kartını işaretle, tekrar planın başlasın."
        }

        modeButtons.forEach { (mode, button) ->
            button.isSelected = mode == selectedMode
            val name = when (mode) {
                "KNOWN" -> "Bildiklerim"
                "UNKNOWN" -> "Bilmediklerim"
                "SAVED" -> "Kaydettiklerim"
                "DUE" -> "Bugünün tekrarı"
                else -> "Tümü"
            }
            val count = if (mode == "NORMAL") 0 else countFor(mode, all)
            button.text = if (count > 0) "$name  $count" else name
        }

        val available = countFor(selectedMode, all)
        tvRandomTitle.text = when (selectedMode) {
            "KNOWN" -> "Bildiklerini pekiştir"
            "UNKNOWN" -> "Zorlandıklarını çalış"
            "SAVED" -> "Kaydettiklerini çalış"
            "DUE" -> "Bugünün tekrarına başla"
            else -> "Kendini dene"
        }
        tvRandomSubtitle.text =
            if (available == 0) "Bu listede henüz kart yok" else "$available kart, karışık sırada"
        cardRandom.isEnabled = available > 0
        cardRandom.alpha = if (available > 0) 1f else 0.5f
    }

    private fun showContactDialog() {
        val secenekler = buildList {
            add("E-posta gönder\n$iletisimEmail")
            if (instagramKullaniciAdi.isNotBlank()) add("Instagram'da takip et\n@$instagramKullaniciAdi")
        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Bize ulaşın")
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
            putExtra(Intent.EXTRA_SUBJECT, "${getString(R.string.brand_name)} - Öneri / Hata Bildirimi")
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "E-posta uygulaması bulunamadı", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openInstagram() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("instagram://user?username=$instagramKullaniciAdi")))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/$instagramKullaniciAdi")))
            } catch (e: Exception) {
                Toast.makeText(this, "Instagram açılamadı", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private const val STATE_SHOWING_PARENT_TOPIC = "showing_parent_topic"
        private const val STATE_MODE = "mode"
    }
}
