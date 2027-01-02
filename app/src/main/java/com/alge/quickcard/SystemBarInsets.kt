package com.alge.quickcard

import android.app.Activity
import android.graphics.Color
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Arka plan deseni ekranın tamamını kaplar; [R.id.contentRoot] içindeki içerik ise
 * durum ve gezinme çubuklarının dışında kalır.
 */
@Suppress("DEPRECATION")
fun Activity.applySystemBarInsets() {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    window.statusBarColor = Color.TRANSPARENT
    val light = resources.getBoolean(R.bool.light_system_bars)
    WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = light

    val content = findViewById<View>(R.id.contentRoot)
    val left = content.paddingLeft
    val top = content.paddingTop
    val right = content.paddingRight
    val bottom = content.paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        view.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom)
        WindowInsetsCompat.CONSUMED
    }
}
