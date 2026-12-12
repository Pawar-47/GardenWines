package com.bloombound.progression

import android.content.Context
import android.content.SharedPreferences

class ProgressManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("bloombound_prefs", Context.MODE_PRIVATE)

    var highestUnlockedLevel: Int
        get() = prefs.getInt(KEY_HIGHEST_UNLOCKED, 1).coerceAtLeast(1)
        set(value) = prefs.edit().putInt(KEY_HIGHEST_UNLOCKED, value).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND_ENABLED, value).apply()

    var musicEnabled: Boolean
        get() = prefs.getBoolean(KEY_MUSIC_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_MUSIC_ENABLED, value).apply()

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, value).apply()

    fun isLevelCompleted(levelId: Int): Boolean =
        prefs.getBoolean("level_${levelId}_completed", false)

    fun getStars(levelId: Int): Int =
        prefs.getInt("level_${levelId}_stars", 0)

    fun recordLevelWin(levelId: Int, totalLevels: Int, stars: Int) {
        val prevStars = getStars(levelId)
        val editor = prefs.edit()
        editor.putBoolean("level_${levelId}_completed", true)
        if (stars > prevStars) {
            editor.putInt("level_${levelId}_stars", stars)
        }
        val nextUnlock = (levelId + 1).coerceAtMost(totalLevels)
        if (nextUnlock > highestUnlockedLevel) {
            editor.putInt(KEY_HIGHEST_UNLOCKED, nextUnlock)
        }
        editor.apply()
    }

    companion object {
        private const val KEY_HIGHEST_UNLOCKED = "highest_unlocked_level"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_MUSIC_ENABLED = "music_enabled"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
    }
}
