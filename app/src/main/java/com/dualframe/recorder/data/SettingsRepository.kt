package com.dualframe.recorder.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        "dualframe_settings_prefs",
        Context.MODE_PRIVATE
    )

    private val _resolution = MutableStateFlow(getSavedResolution())
    val resolution: StateFlow<String> = _resolution.asStateFlow()

    private val _fps = MutableStateFlow(getSavedFps())
    val fps: StateFlow<Int> = _fps.asStateFlow()

    private val _useWatermark = MutableStateFlow(getSavedWatermark())
    val useWatermark: StateFlow<Boolean> = _useWatermark.asStateFlow()

    fun getSavedResolution(): String {
        return prefs.getString("key_resolution", "1080p") ?: "1080p"
    }

    fun setResolution(value: String) {
        prefs.edit().putString("key_resolution", value).apply()
        _resolution.value = value
    }

    fun getSavedFps(): Int {
        return prefs.getInt("key_fps", 30)
    }

    fun setFps(value: Int) {
        prefs.edit().putInt("key_fps", value).apply()
        _fps.value = value
    }

    fun getSavedWatermark(): Boolean {
        return prefs.getBoolean("key_watermark", false)
    }

    fun setWatermark(enabled: Boolean) {
        prefs.edit().putBoolean("key_watermark", enabled).apply()
        _useWatermark.value = enabled
    }
}

