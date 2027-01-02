package com.alge.quickcard

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        applySystemBarInsets()

        findViewById<LogoView>(R.id.logoView).play(1300)

        val offset = 18f * resources.displayMetrics.density
        listOf(R.id.tvAppName to 750L, R.id.tvTagline to 900L).forEach { (id, delay) ->
            findViewById<View>(id).apply {
                alpha = 0f
                translationY = offset
                animate().alpha(1f).translationY(0f).setStartDelay(delay).setDuration(400).start()
            }
        }

        handler.postDelayed({
            startActivity(Intent(this, MainActivity::class.java))
            @Suppress("DEPRECATION")
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }, if (animationsDisabled()) 600 else 1900)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
