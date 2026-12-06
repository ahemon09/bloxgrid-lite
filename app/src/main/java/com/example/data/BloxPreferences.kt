package com.example.data

import android.content.Context
import com.example.i18n.AppLanguage
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BloxPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("bloxgrid_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun getBest(): Int = prefs.getInt(KEY_BEST, 0)

    fun setBest(best: Int) {
        prefs.edit().putInt(KEY_BEST, best).apply()
    }

    fun getUnlocked(): Int = prefs.getInt(KEY_UNLOCKED, 1).coerceIn(1, 30)

    fun setUnlocked(level: Int) {
        prefs.edit().putInt(KEY_UNLOCKED, level.coerceIn(1, 30)).apply()
    }

    fun getStars(): Map<Int, Int> {
        val raw = prefs.getString(KEY_STARS, null) ?: return emptyMap()
        return try {
            json.decodeFromString<Map<Int, Int>>(raw)
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun setStars(stars: Map<Int, Int>) {
        prefs.edit().putString(KEY_STARS, json.encodeToString(stars)).apply()
    }

    fun isSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND, true)

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
    }

    fun getLanguage(): AppLanguage =
        AppLanguage.fromCode(prefs.getString(KEY_LANG, "en"))

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANG, lang.code).apply()
    }

    private companion object {
        const val KEY_BEST = "bloxgrid_best"
        const val KEY_UNLOCKED = "bloxgrid_unlocked"
        const val KEY_STARS = "bloxgrid_stars"
        const val KEY_SOUND = "bloxgrid_sound"
        const val KEY_LANG = "bloxgrid_lang"
    }
}
