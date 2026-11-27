package com.example.ev3controller.data

import android.content.Context
import android.content.SharedPreferences
import com.example.ev3controller.model.ButtonConfig
import com.example.ev3controller.model.ButtonType

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("ev3_settings", Context.MODE_PRIVATE)

    fun saveSpeed(speed: Int) = prefs.edit().putInt("speed", speed).apply()
    fun loadSpeed(): Int = prefs.getInt("speed", 75)

    fun saveButtonConfig(type: ButtonType, cfg: ButtonConfig) {
        prefs.edit()
            .putString("cfg_${type.name}_ports", cfg.motorPorts.joinToString(""))
            .putBoolean("cfg_${type.name}_rev", cfg.reverse)
            .apply()
    }

    fun loadButtonConfig(type: ButtonType): ButtonConfig {
        val ports = prefs.getString("cfg_${type.name}_ports", "") ?: ""
        val letters = ports.toCharArray().filter { it.isLetter() }
        return ButtonConfig(
            motorPorts = if (letters.size >= 2) letters else listOf('A', 'B'),
            reverse = prefs.getBoolean("cfg_${type.name}_rev", false)
        )
    }
}
