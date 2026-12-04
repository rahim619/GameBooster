package com.gamebooster.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import kotlin.math.sqrt

/**
 * Custom view for Aim Trainer.
 * - Crosshair starts at the center each round.
 * - A red target appears at a random direction and distance.
 * - Dragging the finger moves the crosshair. Speed = sensitivity / 60.
 * - Lifting the finger (ACTION_UP) or cancelling (ACTION_CANCEL) ends the round.
 *
 * Callback: (hit, ratio, timeMs)
 *   hit = true if crosshair is inside the target on release.
 *   ratio = (travel - dist) / dist along the target direction.
 *   timeMs = time from target spawn to release.
 */
class AimTrainerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var sensitivity: Int = 95

    /** Called once per round when the finger is lifted or cancelled. */
    var onRoundFinished: ((hit: Boolean, ratio: Float, timeMs: Long) -> Unit)? = null

    private var crosshairX: Float = 0f
    private var crosshairY: Float = 0f
    private var targetX: Float = 0f
    private var targetY: Float = 0f
    private var targetRadiusPx: Float = 24f
    private var targetVisible: Boolean = false

    private var startX: Float = 0f
    private var startY: Float = 0f
    private var lastTouchX: Float = 0f
    private var lastTouchY: Float = 0f
    private var startTimeMs: Long = 0L
    private var touching: Boolean = false
    private var callbackFired: Boolean = false

    private val targetPaint = Paint().apply {
        color = 0xFFFF1744.toInt()
        style = Paint.Style.FILL
    }
    private val crosshairPaint = Paint().apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
    }

    /**
     * Start a new round: crosshair goes to center, target is placed at given position.
     * Call after the view is laid out (width/height > 0).
     */
    fun resetForNewRound(newTargetX: Float, newTargetY: Float, radiusPx: Float) {
        if (width <= 0 || height <= 0) return
        crosshairX = width / 2f
        crosshairY = height / 2f
        startX = crosshairX
        startY = crosshairY
        targetX = newTargetX
        targetY = newTargetY
        targetRadiusPx = radiusPx
        targetVisible = true
        touching = false
        callbackFired = false
        startTimeMs = SystemClock.elapsedRealtime()
        invalidate()
    }

    fun hideTarget() {
        targetVisible = false
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean {
        if (event == null) return false
        if (!targetVisible) return super.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touching = true
                lastTouchX = event.x
                lastTouchY = event.y
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!touching) return true
                val factor = sensitivity / 60f
                val dx = (event.x - lastTouchX) * factor
                val dy = (event.y - lastTouchY) * factor
                crosshairX = (crosshairX + dx).coerceIn(0f, width.toFloat())
                crosshairY = (crosshairY + dy).coerceIn(0f, height.toFloat())
                lastTouchX = event.x
                lastTouchY = event.y
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (touching) finishRound()
                touching = false
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                // Treat cancel as end of round (miss unless already inside target).
                if (touching) finishRound()
                touching = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun finishRound() {
        if (callbackFired) return
        callbackFired = true

        val dxTarget = targetX - startX
        val dyTarget = targetY - startY
        val dist = sqrt(dxTarget * dxTarget + dyTarget * dyTarget)

        val dxTravel = crosshairX - startX
        val dyTravel = crosshairY - startY

        val ratio: Float
        if (dist <= 0f) {
            ratio = 0f
        } else {
            val unitX = dxTarget / dist
            val unitY = dyTarget / dist
            val travel = dxTravel * unitX + dyTravel * unitY
            ratio = (travel - dist) / dist
        }

        val dxHit = crosshairX - targetX
        val dyHit = crosshairY - targetY
        val hitDist = sqrt(dxHit * dxHit + dyHit * dyHit)
        val hit = hitDist <= targetRadiusPx

        val timeMs = SystemClock.elapsedRealtime() - startTimeMs
        targetVisible = false
        invalidate()
        onRoundFinished?.invoke(hit, ratio, timeMs)
    }

    override fun onDraw(canvas: Canvas?) {
        super.onDraw(canvas)
        if (canvas == null) return

        if (targetVisible) {
            canvas.drawCircle(targetX, targetY, targetRadiusPx, targetPaint)
        }

        // Crosshair: circle + 4 lines.
        val arm = 18f
        canvas.drawCircle(crosshairX, crosshairY, 10f, crosshairPaint)
        canvas.drawLine(crosshairX - arm, crosshairY, crosshairX + arm, crosshairY, crosshairPaint)
        canvas.drawLine(crosshairX, crosshairY - arm, crosshairX, crosshairY + arm, crosshairPaint)
    }
}
