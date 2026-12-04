package com.gamebooster.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One saved profile with name, date-time and sensitivity values. */
data class StoredProfile(
    val name: String,
    val date: String,
    val profile: SensitivityProfile
)

/**
 * Saves profiles in SharedPreferences as a JSON array.
 * JSON keys: name, date, general, redDot, scope2x, scope4x, sniper, freeLook, gyro.
 * When constructing SensitivityProfile from JSON, the argument order MUST match
 * SensitivityProfile constructor order:
 * general, redDot, scope2x, scope4x, sniper, freeLook, gyro.
 */
class ProfileStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveProfile(name: String, profile: SensitivityProfile) {
        val array = readArray()
        val obj = JSONObject()
        obj.put(KEY_NAME, name)
        obj.put(KEY_DATE, currentDateTime())
        // Write in the same order as SensitivityProfile constructor.
        obj.put(KEY_GENERAL, profile.general)
        obj.put(KEY_RED_DOT, profile.redDot)
        obj.put(KEY_SCOPE_2X, profile.scope2x)
        obj.put(KEY_SCOPE_4X, profile.scope4x)
        obj.put(KEY_SNIPER, profile.sniper)
        obj.put(KEY_FREE_LOOK, profile.freeLook)
        obj.put(KEY_GYRO, profile.gyro)
        array.put(obj)
        writeArray(array)
    }

    fun getProfiles(): List<StoredProfile> {
        val array = readArray()
        val result = mutableListOf<StoredProfile>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: JSONObject()
            val name = obj.optString(KEY_NAME, "")
            val date = obj.optString(KEY_DATE, "")
            // Constructor order: general, redDot, scope2x, scope4x, sniper, freeLook, gyro.
            val profile = SensitivityProfile(
                general = obj.optInt(KEY_GENERAL, 95),
                redDot = obj.optInt(KEY_RED_DOT, 90),
                scope2x = obj.optInt(KEY_SCOPE_2X, 65),
                scope4x = obj.optInt(KEY_SCOPE_4X, 50),
                sniper = obj.optInt(KEY_SNIPER, 20),
                freeLook = obj.optInt(KEY_FREE_LOOK, 95),
                gyro = obj.optInt(KEY_GYRO, 70)
            )
            result.add(StoredProfile(name = name, date = date, profile = profile))
        }
        return result
    }

    fun getProfile(index: Int): StoredProfile? {
        val list = getProfiles()
        if (index < 0 || index >= list.size) return null
        return list[index]
    }

    fun deleteProfile(index: Int) {
        val array = readArray()
        if (index < 0 || index >= array.length()) return
        val newArray = JSONArray()
        for (i in 0 until array.length()) {
            if (i != index) {
                val item = array.optJSONObject(i)
                if (item != null) newArray.put(item)
            }
        }
        writeArray(newArray)
    }

    private fun readArray(): JSONArray {
        val raw = prefs.getString(KEY_PROFILES_JSON, null)
        if (raw.isNullOrBlank()) return JSONArray()
        return try {
            JSONArray(raw)
        } catch (e: Exception) {
            JSONArray()
        }
    }

    private fun writeArray(array: JSONArray) {
        prefs.edit().putString(KEY_PROFILES_JSON, array.toString()).apply()
    }

    private fun currentDateTime(): String {
        val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return format.format(Date())
    }

    companion object {
        private const val PREFS_NAME = "game_booster_prefs"
        private const val KEY_PROFILES_JSON = "profiles_json"
        private const val KEY_NAME = "name"
        private const val KEY_DATE = "date"
        private const val KEY_GENERAL = "general"
        private const val KEY_RED_DOT = "redDot"
        private const val KEY_SCOPE_2X = "scope2x"
        private const val KEY_SCOPE_4X = "scope4x"
        private const val KEY_SNIPER = "sniper"
        private const val KEY_FREE_LOOK = "freeLook"
        private const val KEY_GYRO = "gyro"
    }
}
