package com.gamebooster.app

import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs

/**
 * Ping result. [avgMs] and [jitterMs] are null when no connection succeeded.
 * [verdict] is one of: "ভালো", "মোটামুটি", "খারাপ", "সংযোগ পাওয়া যায়নি".
 */
data class PingResult(
    val avgMs: Double?,
    val jitterMs: Double?,
    val lossPercent: Int,
    val successCount: Int,
    val total: Int,
    val verdict: Int
)

/**
 * Measures TCP connect time to a public server (1.1.1.1:443).
 * This is NOT the exact Free Fire server ping.
 * Callback runs on a background thread; caller must post to UI thread.
 */
object PingChecker {

    private const val HOST = "1.1.1.1"
    private const val PORT = 443
    private const val TIMEOUT_MS = 1500
    private const val ATTEMPTS = 10
    private const val PAUSE_MS = 200L

    fun checkPing(callback: (PingResult) -> Unit) {
        Thread {
            val times = mutableListOf<Long>()
            for (i in 0 until ATTEMPTS) {
                val socket = Socket()
                try {
                    val start = System.nanoTime()
                    socket.connect(InetSocketAddress(HOST, PORT), TIMEOUT_MS)
                    val elapsedMs = (System.nanoTime() - start) / 1_000_000L
                    times.add(elapsedMs)
                } catch (e: Exception) {
                    // Failed attempt counts as packet loss. Do nothing.
                } finally {
                    try {
                        socket.close()
                    } catch (ignored: Exception) {
                    }
                }
                if (i < ATTEMPTS - 1) {
                    try {
                        Thread.sleep(PAUSE_MS)
                    } catch (ignored: InterruptedException) {
                    }
                }
            }

            val success = times.size
            val loss = if (ATTEMPTS == 0) 100 else ((ATTEMPTS - success) * 100 / ATTEMPTS)

            if (success == 0) {
                callback(
                    PingResult(
                        avgMs = null,
                        jitterMs = null,
                        lossPercent = loss,
                        successCount = 0,
                        total = ATTEMPTS,
                        verdict = R.string.ping_no_connection
                    )
                )
                return@Thread
            }

            val avg = times.average()
            val jitter = if (times.size < 2) {
                0.0
            } else {
                var sum = 0.0
                for (i in 1 until times.size) {
                    sum += abs(times[i].toDouble() - times[i - 1].toDouble())
                }
                sum / (times.size - 1)
            }

            val verdict = when {
                avg < 50 && jitter < 10 && loss == 0 -> R.string.ping_verdict_good
                avg < 100 && jitter < 25 && loss <= 2 -> R.string.ping_verdict_ok
                else -> R.string.ping_verdict_bad
            }

            callback(
                PingResult(
                    avgMs = avg,
                    jitterMs = jitter,
                    lossPercent = loss,
                    successCount = success,
                    total = ATTEMPTS,
                    verdict = verdict
                )
            )
        }.start()
    }
}
