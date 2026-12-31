package com.coderming.minevraphone.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.coderming.minevraphone.data.model.ThemeMode
import com.coderming.minevraphone.data.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("minevra_phone_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private fun loadSettings(): UserSettings {
        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name) ?: ThemeMode.DARK.name
        val themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK)
        return UserSettings(
            themeMode = themeMode,
            dialpadTonesEnabled = prefs.getBoolean(KEY_DIALPAD_TONES, true),
            hapticFeedbackEnabled = prefs.getBoolean(KEY_HAPTIC_FEEDBACK, true),
            t9SearchEnabled = prefs.getBoolean(KEY_T9_SEARCH, true),
            autoRecordEnabled = prefs.getBoolean(KEY_AUTO_RECORD, false),
            identifyNumbersEnabled = prefs.getBoolean(KEY_IDENTIFY_NUMBERS, true),
            showLocationEnabled = prefs.getBoolean(KEY_SHOW_LOCATION, true),
            autoAnswerEnabled = prefs.getBoolean(KEY_AUTO_ANSWER, false),
            raiseToAnswerEnabled = prefs.getBoolean(KEY_RAISE_TO_ANSWER, false),
            preferredSimHandleId = prefs.getString(KEY_PREFERRED_SIM, null)
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setDialpadTonesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DIALPAD_TONES, enabled).apply()
        _settings.value = _settings.value.copy(dialpadTonesEnabled = enabled)
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC_FEEDBACK, enabled).apply()
        _settings.value = _settings.value.copy(hapticFeedbackEnabled = enabled)
    }

    fun setT9SearchEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_T9_SEARCH, enabled).apply()
        _settings.value = _settings.value.copy(t9SearchEnabled = enabled)
    }

    fun setAutoRecordEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_RECORD, enabled).apply()
        _settings.value = _settings.value.copy(autoRecordEnabled = enabled)
    }

    fun setIdentifyNumbersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IDENTIFY_NUMBERS, enabled).apply()
        _settings.value = _settings.value.copy(identifyNumbersEnabled = enabled)
    }

    fun setShowLocationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_LOCATION, enabled).apply()
        _settings.value = _settings.value.copy(showLocationEnabled = enabled)
    }

    fun setAutoAnswerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_ANSWER, enabled).apply()
        _settings.value = _settings.value.copy(autoAnswerEnabled = enabled)
    }

    fun setRaiseToAnswerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_RAISE_TO_ANSWER, enabled).apply()
        _settings.value = _settings.value.copy(raiseToAnswerEnabled = enabled)
    }

    fun setPreferredSimHandleId(handleId: String?) {
        prefs.edit().putString(KEY_PREFERRED_SIM, handleId).apply()
        _settings.value = _settings.value.copy(preferredSimHandleId = handleId)
    }

    fun hasCompletedOnboarding(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingCompleted(done: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply()
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DIALPAD_TONES = "dialpad_tones"
        private const val KEY_HAPTIC_FEEDBACK = "haptic_feedback"
        private const val KEY_T9_SEARCH = "t9_search"
        private const val KEY_AUTO_RECORD = "auto_record"
        private const val KEY_IDENTIFY_NUMBERS = "identify_numbers"
        private const val KEY_SHOW_LOCATION = "show_location"
        private const val KEY_AUTO_ANSWER = "auto_answer"
        private const val KEY_RAISE_TO_ANSWER = "raise_to_answer"
        private const val KEY_PREFERRED_SIM = "preferred_sim"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
    }
}
