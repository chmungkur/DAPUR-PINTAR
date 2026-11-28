package com.dapurpintar.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())

    private fun dp(value: Int): Float =
        value * resources.displayMetrics.density

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val logo = findViewById<View>(R.id.splashLogo)
        val title = findViewById<View>(R.id.splashTitle)
        val divider = findViewById<View>(R.id.splashDivider)
        val tagline = findViewById<View>(R.id.splashTagline)
        val subtitle = findViewById<View>(R.id.splashSubtitle)
        val content = findViewById<View>(R.id.splashContent)

        val views = listOf(logo, title, divider, tagline, subtitle)

        views.forEach {
            it.alpha = 0f
            it.translationY = dp(20).toFloat()
        }

        logo.scaleX = 0.65f
        logo.scaleY = 0.65f
        divider.scaleX = 0.15f
        divider.pivotX = divider.width / 2f

        logo.animate()
            .alpha(1f)
            .translationY(0f)
            .scaleX(1.08f)
            .scaleY(1.08f)
            .setStartDelay(100L)
            .setDuration(650L)
            .setInterpolator(OvershootInterpolator(1.2f))
            .withEndAction {
                logo.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(180L)
                    .start()
            }
            .start()

        title.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(420L)
            .setDuration(550L)
            .start()

        divider.animate()
            .alpha(1f)
            .scaleX(1f)
            .setStartDelay(650L)
            .setDuration(550L)
            .start()

        tagline.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(850L)
            .setDuration(550L)
            .start()

        subtitle.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(1050L)
            .setDuration(550L)
            .start()

        handler.postDelayed({
            content.animate()
                .alpha(0f)
                .setDuration(350L)
                .withEndAction {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                    overridePendingTransition(0, 0)
                }
                .start()
        }, 3000L)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
