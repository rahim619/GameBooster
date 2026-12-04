package com.gamebooster.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Aim Trainer: 10 rounds. Measures overshoot/undershoot ratio, time and hit.
 * On "প্রয়োগ করো" returns the suggested scale to MainActivity via Activity Result.
 * This trainer measures in its own scale, not the real Free Fire engine.
 */
class AimTrainerActivity : AppCompatActivity() {

    private data class RoundResult(
        val hit: Boolean,
        val ratio: Float,
        val timeMs: Long
    )

    private lateinit var aimView: AimTrainerView
    private lateinit var aimStatusText: TextView
    private lateinit var aimResultText: TextView
    private lateinit var applyButton: Button
    private lateinit var playAgainButton: Button

    private val results = mutableListOf<RoundResult>()
    private var currentRound: Int = 0
    private var suggestedScale: Float = 1f
    private var sensitivity: Int = 95

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_aim_trainer)

        sensitivity = intent.getIntExtra(EXTRA_SENSITIVITY, 95)

        aimView = findViewById(R.id.aimView)
        aimStatusText = findViewById(R.id.aimStatusText)
        aimResultText = findViewById(R.id.aimResultText)
        applyButton = findViewById(R.id.applyButton)
        playAgainButton = findViewById(R.id.playAgainButton)

        applyButton.isEnabled = false
        playAgainButton.isEnabled = false
        aimView.sensitivity = sensitivity
        aimView.onRoundFinished = { hit, ratio, timeMs ->
            onRoundFinished(hit, ratio, timeMs)
        }

        applyButton.setOnClickListener {
            val resultIntent = Intent()
            resultIntent.putExtra(EXTRA_SCALE, suggestedScale)
            setResult(Activity.RESULT_OK, resultIntent)
            finish()
        }

        playAgainButton.setOnClickListener {
            applyButton.isEnabled = false
            playAgainButton.isEnabled = false
            results.clear()
            currentRound = 0
            aimResultText.text = ""
            startRound()
        }

        // Wait until the view is laid out before placing the first target.
        aimView.post {
            startRound()
        }
    }

    private fun startRound() {
        if (currentRound >= TOTAL_ROUNDS) {
            showFinalResult()
            return
        }
        if (aimView.width <= 0 || aimView.height <= 0) {
            return
        }

        aimStatusText.text = getString(R.string.aim_status, currentRound + 1, TOTAL_ROUNDS)
        aimResultText.text = ""

        val density = resources.displayMetrics.density
        val marginPx = minOf(32f * density, aimView.width / 4f, aimView.height / 4f)
        val radiusPx = minOf(24f * density, marginPx)
        val minDistPx = 80f * density
        val maxDistPx = 260f * density

        val centerX = aimView.width / 2f
        val centerY = aimView.height / 2f
        val angle = Random.nextDouble(0.0, 2.0 * PI).toFloat()
        val dist = Random.nextFloat() * (maxDistPx - minDistPx) + minDistPx

        var tx = centerX + cos(angle) * dist
        var ty = centerY + sin(angle) * dist
        // Keep target inside the view with margin.
        tx = tx.coerceIn(marginPx, aimView.width - marginPx)
        ty = ty.coerceIn(marginPx, aimView.height - marginPx)

        aimView.resetForNewRound(tx, ty, radiusPx)
    }

    private fun onRoundFinished(hit: Boolean, ratio: Float, timeMs: Long) {
        results.add(RoundResult(hit = hit, ratio = ratio, timeMs = timeMs))
        currentRound++
        if (currentRound >= TOTAL_ROUNDS) {
            showFinalResult()
        } else {
            startRound()
        }
    }

    private fun showFinalResult() {
        applyButton.isEnabled = true
        playAgainButton.isEnabled = true
        aimStatusText.text = getString(R.string.aim_result_title)

        val total = results.size
        if (total == 0) {
            aimResultText.text = ""
            return
        }

        val hits = results.count { it.hit }
        val avgTime = results.map { it.timeMs }.average().toLong()
        val avgRatio = results.map { it.ratio.toDouble() }.average().toFloat()

        val verdict = when {
            avgRatio > 0.08f -> getString(R.string.aim_verdict_overshoot)
            avgRatio < -0.08f -> getString(R.string.aim_verdict_undershoot)
            else -> getString(R.string.aim_verdict_ok)
        }

        val clampedRatio = avgRatio.coerceIn(-0.4f, 0.5f)
        suggestedScale = 1f / (1f + clampedRatio)

        val ratioPercent = String.format(java.util.Locale.getDefault(), "%.1f", avgRatio * 100f)
        aimResultText.text = getString(
            R.string.aim_result_format,
            hits,
            total,
            avgTime,
            ratioPercent,
            verdict,
            suggestedScale
        )
    }

    companion object {
        const val EXTRA_SENSITIVITY = "sensitivity"
        const val EXTRA_SCALE = "scale"
        private const val TOTAL_ROUNDS = 10
    }
}
