package com.gamebooster.app

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import java.util.Locale
import kotlin.math.sqrt

/**
 * Main screen: RAM status/boost, launch Free Fire, sensitivity suggestion,
 * Aim Trainer, Ping check, profile save/load, FF Lock helpers.
 * This app does NOT use overlay, AccessibilityService, auto-aim or game memory access.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var ramFreeText: TextView
    private lateinit var ramTotalText: TextView
    private lateinit var ramProgress: ProgressBar
    private lateinit var boostButton: Button
    private lateinit var boostLaunchButton: Button
    private lateinit var ffLockButton: Button
    private lateinit var dndButton: Button
    private lateinit var swipeGuideButton: Button
    private lateinit var sensitivityButton: Button
    private lateinit var sensitivityCard: MaterialCardView
    private lateinit var sensitivityResultText: TextView
    private lateinit var profileNameEdit: EditText
    private lateinit var saveProfileButton: Button
    private lateinit var aimTrainerButton: Button
    private lateinit var pingButton: Button
    private lateinit var pingResultText: TextView
    private lateinit var savedProfilesButton: Button
    private lateinit var logText: TextView

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var profileStore: ProfileStore
    @Volatile private var destroyed = false
    private var currentProfile: SensitivityProfile? = null

    private val aimTrainerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val scale = result.data?.getFloatExtra(AimTrainerActivity.EXTRA_SCALE, 1f) ?: 1f
            val current = currentProfile
            if (current != null) {
                currentProfile = current.scaledBy(scale)
                updateSensitivityCard()
                Toast.makeText(
                    this,
                    getString(R.string.toast_scale_applied, scale),
                    Toast.LENGTH_SHORT
                ).show()
                appendLog(getString(R.string.log_scale_applied, scale))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        profileStore = ProfileStore(this)

        ramFreeText = findViewById(R.id.ramFreeText)
        ramTotalText = findViewById(R.id.ramTotalText)
        ramProgress = findViewById(R.id.ramProgress)
        boostButton = findViewById(R.id.boostButton)
        boostLaunchButton = findViewById(R.id.boostLaunchButton)
        ffLockButton = findViewById(R.id.ffLockButton)
        dndButton = findViewById(R.id.dndButton)
        swipeGuideButton = findViewById(R.id.swipeGuideButton)
        sensitivityButton = findViewById(R.id.sensitivityButton)
        sensitivityCard = findViewById(R.id.sensitivityCard)
        sensitivityResultText = findViewById(R.id.sensitivityResultText)
        profileNameEdit = findViewById(R.id.profileNameEdit)
        saveProfileButton = findViewById(R.id.saveProfileButton)
        aimTrainerButton = findViewById(R.id.aimTrainerButton)
        pingButton = findViewById(R.id.pingButton)
        pingResultText = findViewById(R.id.pingResultText)
        savedProfilesButton = findViewById(R.id.savedProfilesButton)
        logText = findViewById(R.id.logText)

        boostButton.setOnClickListener { boostRam() }
        boostLaunchButton.setOnClickListener { boostAndLaunchGame() }
        ffLockButton.setOnClickListener { ffLockLaunch() }
        dndButton.setOnClickListener { toggleDnd() }
        swipeGuideButton.setOnClickListener { showSwipeGuide() }
        sensitivityButton.setOnClickListener { calculateSensitivity() }
        saveProfileButton.setOnClickListener { saveProfile() }
        aimTrainerButton.setOnClickListener { openAimTrainer() }
        pingButton.setOnClickListener { checkPing() }
        savedProfilesButton.setOnClickListener { showSavedProfiles() }

        updateRamInfo()
        updateDndButton()
    }

    override fun onResume() {
        super.onResume()
        updateRamInfo()
        updateDndButton()
    }

    override fun onDestroy() {
        destroyed = true
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    // ---------- RAM ----------

    private fun updateRamInfo() {
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(info)
        val total = info.totalMem
        val free = info.availMem
        ramFreeText.text = getString(R.string.ram_free, formatBytes(free))
        ramTotalText.text = getString(R.string.ram_total, formatBytes(total))
        if (total > 0) {
            val usedPercent = ((total - free) * 100 / total).toInt().coerceIn(0, 100)
            ramProgress.progress = usedPercent
        } else {
            ramProgress.progress = 0
        }
    }

    private fun getFreeMemoryBytes(): Long {
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(info)
        return info.availMem
    }

    private fun formatBytes(bytes: Long): String {
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 1.0) {
            String.format(Locale.getDefault(), "%.2f GB", gb)
        } else {
            val mb = bytes / (1024.0 * 1024.0)
            String.format(Locale.getDefault(), "%.0f MB", mb)
        }
    }

    @Suppress("DEPRECATION")
    private fun getLauncherPackage(): String? {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolveInfo = packageManager.resolveActivity(intent, 0)
            resolveInfo?.activityInfo?.packageName
        } catch (e: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun boostRam() {
        appendLog(getString(R.string.log_boost_start))
        val freeBefore = getFreeMemoryBytes()
        val launcherPkg = getLauncherPackage()
        if (launcherPkg == null) {
            appendLog(getString(R.string.log_launcher_unknown))
            return
        }
        val ownPkg = packageName
        val ffPackages = setOf("com.dts.freefireth", "com.dts.freefiremax")

        var sentCount = 0
        try {
            val installed = packageManager.getInstalledApplications(0)
            for (appInfo in installed) {
                val pkg = appInfo.packageName
                if (pkg == ownPkg) continue
                if (pkg == launcherPkg) continue
                if (ffPackages.contains(pkg)) continue
                try {
                    val activityManager =
                        getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                    activityManager.killBackgroundProcesses(pkg)
                    sentCount++
                } catch (e: Exception) {
                    // Ignore single-package failures and continue with the rest.
                }
            }
        } catch (e: Exception) {
            // If listing packages fails, still schedule the RAM re-measure below.
        }

        appendLog(getString(R.string.log_boost_sent, sentCount))

        // killBackgroundProcesses is asynchronous, so measure again after 1.5 seconds.
        handler.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            val freeAfter = getFreeMemoryBytes()
            val freed = freeAfter - freeBefore
            val freedText = formatBytes(if (freed < 0) 0 else freed)
            Toast.makeText(
                this,
                getString(R.string.toast_boost_sent, freedText),
                Toast.LENGTH_LONG
            ).show()
            updateRamInfo()
        }, 1500L)
    }

    // ---------- Launch Free Fire ----------

    private fun launchFreeFire(): Boolean {
        val candidates = listOf("com.dts.freefireth", "com.dts.freefiremax")
        for (pkg in candidates) {
            try {
                val intent = packageManager.getLaunchIntentForPackage(pkg)
                if (intent != null) {
                    startActivity(intent)
                    return true
                }
            } catch (e: Exception) {
                // Try the next candidate.
            }
        }
        return false
    }

    private fun boostAndLaunchGame() {
        boostRam()
        val launched = launchFreeFire()
        if (launched) {
            appendLog(getString(R.string.log_ff_launched))
        } else {
            Toast.makeText(this, getString(R.string.toast_no_ff), Toast.LENGTH_LONG).show()
            appendLog(getString(R.string.log_ff_not_found))
        }
    }

    private fun ffLockLaunch() {
        boostRam()
        val launched = launchFreeFire()
        if (launched) {
            appendLog(getString(R.string.log_ff_launched))
        } else {
            Toast.makeText(this, getString(R.string.toast_no_ff), Toast.LENGTH_LONG).show()
            appendLog(getString(R.string.log_ff_not_found))
        }
        appendLog(getString(R.string.log_pin_reminder))
    }

    // ---------- Sensitivity ----------

    @Suppress("DEPRECATION")
    private fun calculateSensitivity() {
        val metrics = resources.displayMetrics
        val xdpi = metrics.xdpi
        val ydpi = metrics.ydpi
        val screenInch: Double = if (xdpi > 0f && ydpi > 0f) {
            val widthInch = metrics.widthPixels / xdpi.toDouble()
            val heightInch = metrics.heightPixels / ydpi.toDouble()
            sqrt(widthInch * widthInch + heightInch * heightInch)
        } else {
            6.0
        }

        val screenAdj = when {
            screenInch >= 7.5 -> -10
            screenInch >= 6.7 -> -5
            screenInch <= 5.8 -> 5
            else -> 0
        }

        val refreshRate: Float = try {
            windowManager.defaultDisplay.refreshRate
        } catch (e: Exception) {
            60f
        }
        val refreshAdj = when {
            refreshRate >= 120f -> 8
            refreshRate >= 90f -> 4
            else -> 0
        }

        val adj = screenAdj + refreshAdj

        val sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val hasGyro = gyroSensor != null
        Toast.makeText(
            this,
            if (hasGyro) getString(R.string.toast_gyro_yes) else getString(R.string.toast_gyro_no),
            Toast.LENGTH_SHORT
        ).show()

        val gyro = (70 - adj).coerceIn(40, 100)

        // Constructor order: general, redDot, scope2x, scope4x, sniper, freeLook, gyro.
        val profile = SensitivityProfile(
            general = (95 + adj).coerceIn(60, 140),
            redDot = (90 + adj).coerceIn(60, 140),
            scope2x = (65 + adj).coerceIn(40, 100),
            scope4x = (50 + adj).coerceIn(30, 90),
            sniper = (20 + adj).coerceIn(0, 60),
            freeLook = (95 + adj).coerceIn(60, 140),
            gyro = gyro
        )

        currentProfile = profile
        updateSensitivityCard()
        appendLog(getString(R.string.log_sensitivity_done))
    }

    private fun updateSensitivityCard() {
        val profile = currentProfile ?: return
        sensitivityCard.visibility = View.VISIBLE
        sensitivityResultText.text = profile.toDisplayText(this)
    }

    // ---------- Profiles ----------

    private fun saveProfile() {
        val name = profileNameEdit.text.toString().trim()
        if (name.isEmpty()) {
            Toast.makeText(this, getString(R.string.toast_enter_name), Toast.LENGTH_SHORT).show()
            return
        }
        val profile = currentProfile
        if (profile == null) {
            Toast.makeText(this, getString(R.string.toast_calc_first), Toast.LENGTH_SHORT).show()
            return
        }
        profileStore.saveProfile(name, profile)
        Toast.makeText(this, getString(R.string.toast_profile_saved, name), Toast.LENGTH_SHORT).show()
        profileNameEdit.text.clear()
    }

    private fun showSavedProfiles() {
        val list = profileStore.getProfiles()
        if (list.isEmpty()) {
            Toast.makeText(this, getString(R.string.toast_no_profiles), Toast.LENGTH_SHORT).show()
            return
        }

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_profile_list, null)
        val recyclerView = dialogView.findViewById<RecyclerView>(R.id.profileRecyclerView)
        val emptyText = dialogView.findViewById<TextView>(R.id.profileEmptyText)
        emptyText.visibility = View.GONE
        recyclerView.layoutManager = LinearLayoutManager(this)

        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.profile_list_title))
            .setView(dialogView)
            .setPositiveButton(getString(R.string.close)) { d, _ -> d.dismiss() }
            .create()

        recyclerView.adapter = ProfileAdapter(list) { index ->
            dialog.dismiss()
            showProfileDetail(index)
        }

        dialog.show()
    }

    private fun showProfileDetail(index: Int) {
        val stored = profileStore.getProfile(index) ?: return
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_profile_detail, null)
        val detailText = dialogView.findViewById<TextView>(R.id.profileDetailText)
        val loadButton = dialogView.findViewById<Button>(R.id.loadProfileButton)
        val deleteButton = dialogView.findViewById<Button>(R.id.deleteProfileButton)

        detailText.text = getString(
            R.string.profile_detail_format,
            stored.name,
            stored.date,
            stored.profile.toDisplayText(this)
        )

        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.profile_detail_title))
            .setView(dialogView)
            .create()

        loadButton.setOnClickListener {
            currentProfile = stored.profile
            updateSensitivityCard()
            Toast.makeText(
                this,
                getString(R.string.toast_profile_loaded, stored.name),
                Toast.LENGTH_SHORT
            ).show()
            dialog.dismiss()
        }

        deleteButton.setOnClickListener {
            profileStore.deleteProfile(index)
            Toast.makeText(this, getString(R.string.toast_profile_deleted), Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    // ---------- Ping ----------

    private fun checkPing() {
        pingResultText.text = getString(R.string.ping_checking)
        appendLog(getString(R.string.log_ping_start))

        pingButton.isEnabled = false
        PingChecker.checkPing { result ->
            if (destroyed) return@checkPing
            handler.post {
                if (isFinishing || isDestroyed) return@post
                pingButton.isEnabled = true
                if (result.avgMs == null || result.jitterMs == null) {
                    pingResultText.text = getString(R.string.ping_no_connection) + "\n" +
                        getString(R.string.ping_disclaimer)
                } else {
                    val avgText = String.format(Locale.getDefault(), "%.0f", result.avgMs)
                    val jitterText = String.format(Locale.getDefault(), "%.0f", result.jitterMs)
                    val formatted = getString(
                        R.string.ping_result_format,
                        avgText,
                        jitterText,
                        result.lossPercent,
                        getString(result.verdict)
                    )
                    pingResultText.text = formatted + "\n" + getString(R.string.ping_disclaimer)
                }
            }
        }
    }

    // ---------- FF Lock: Screen Pinning guide ----------

    private fun showSwipeGuide() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.swipe_guide_title))
            .setMessage(getString(R.string.swipe_guide_body))
            .setPositiveButton(getString(R.string.open_settings)) { _, _ ->
                openSecuritySettings()
            }
            .setNegativeButton(getString(R.string.close)) { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun openSecuritySettings() {
        try {
            startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (ignored: Exception) {
            }
        }
    }

    // ---------- FF Lock: DND (optional) ----------

    @Suppress("DEPRECATION")
    private fun toggleDnd() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val granted = notificationManager.isNotificationPolicyAccessGranted

        if (!granted) {
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.dnd_permission_title))
                .setMessage(getString(R.string.dnd_permission_body))
                .setPositiveButton(getString(R.string.grant_permission)) { _, _ ->
                    try {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                    } catch (e: Exception) {
                        try {
                            startActivity(Intent(Settings.ACTION_SETTINGS))
                        } catch (ignored: Exception) {
                        }
                    }
                }
                .setNegativeButton(getString(R.string.cancel)) { dialog, _ -> dialog.dismiss() }
                .show()
            return
        }

        val prefs = getSharedPreferences("game_booster_prefs", Context.MODE_PRIVATE)
        val isActive = prefs.getBoolean("dnd_active", false)

        if (isActive) {
            var previous = prefs.getInt(
                "prev_interruption_filter",
                android.app.NotificationManager.INTERRUPTION_FILTER_ALL
            )
            if (previous == android.app.NotificationManager.INTERRUPTION_FILTER_UNKNOWN) {
                previous = android.app.NotificationManager.INTERRUPTION_FILTER_ALL
            }
            try {
                notificationManager.setInterruptionFilter(previous)
            } catch (e: Exception) {
                Toast.makeText(this, R.string.dnd_error, Toast.LENGTH_LONG).show()
                updateDndButton()
                return
            }
            prefs.edit().putBoolean("dnd_active", false).apply()
            appendLog(getString(R.string.log_dnd_off))
        } else {
            val currentFilter = try {
                notificationManager.currentInterruptionFilter
            } catch (e: Exception) {
                android.app.NotificationManager.INTERRUPTION_FILTER_ALL
            }
            // Default filter is ALARMS. If you want calls to come through, use PRIORITY instead.
            try {
                notificationManager.setInterruptionFilter(
                    android.app.NotificationManager.INTERRUPTION_FILTER_ALARMS
                )
            } catch (e: Exception) {
                Toast.makeText(this, R.string.dnd_error, Toast.LENGTH_LONG).show()
                updateDndButton()
                return
            }
            prefs.edit().putInt("prev_interruption_filter", currentFilter)
                .putBoolean("dnd_active", true).apply()
            appendLog(getString(R.string.log_dnd_on))
        }
        updateDndButton()
    }

    private fun updateDndButton() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val granted = notificationManager.isNotificationPolicyAccessGranted
        if (!granted) {
            dndButton.text = getString(R.string.dnd_button_no_permission)
            return
        }
        val prefs = getSharedPreferences("game_booster_prefs", Context.MODE_PRIVATE)
        val isActive = prefs.getBoolean("dnd_active", false) &&
            notificationManager.currentInterruptionFilter == android.app.NotificationManager.INTERRUPTION_FILTER_ALARMS
        dndButton.text = if (isActive) {
            getString(R.string.dnd_button_on)
        } else {
            getString(R.string.dnd_button_off)
        }
    }

    // ---------- Aim Trainer ----------

    private fun openAimTrainer() {
        if (currentProfile == null) calculateSensitivity()
        val intent = Intent(this, AimTrainerActivity::class.java)
        intent.putExtra(AimTrainerActivity.EXTRA_SENSITIVITY, currentProfile?.general ?: 95)
        aimTrainerLauncher.launch(intent)
    }

    // ---------- Log ----------

    private fun appendLog(message: String) {
        val current = logText.text.toString()
        logText.text = if (current.isEmpty()) message else current + "\n" + message
    }

    // ---------- RecyclerView adapter for profile list ----------

    private class ProfileAdapter(
        private val items: List<StoredProfile>,
        private val onItemClick: (Int) -> Unit
    ) : RecyclerView.Adapter<ProfileAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val textView: TextView = view.findViewById(R.id.profileItemText)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_profile, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.textView.text = item.name + "  (" + item.date + ")"
            holder.itemView.setOnClickListener {
                onItemClick(position)
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
