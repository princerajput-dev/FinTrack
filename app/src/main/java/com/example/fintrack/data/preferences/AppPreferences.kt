package com.example.fintrack.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromStored(value: String?): AppThemeMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYSTEM
    }
}

interface FinTrackPreferences {
    val onboardingCompleted: Flow<Boolean>
    val currencyCode: Flow<String>
    val themeMode: Flow<AppThemeMode>
    val reminderHour: Flow<Int>
    val reminderMinute: Flow<Int>
    suspend fun isSampleDataSeeded(): Boolean
    suspend fun markSampleDataSeeded()
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setCurrencyCode(currencyCode: String)
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setReminderTime(hour: Int, minute: Int)
}

private val Context.finTrackDataStore by preferencesDataStore(name = "fintrack_preferences")

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) : FinTrackPreferences {
    override val onboardingCompleted: Flow<Boolean> =
        context.finTrackDataStore.data.map { it[ONBOARDING_COMPLETED] ?: false }

    override val currencyCode: Flow<String> =
        context.finTrackDataStore.data.map { it[CURRENCY_CODE] ?: "USD" }

    override val themeMode: Flow<AppThemeMode> =
        context.finTrackDataStore.data.map { AppThemeMode.fromStored(it[THEME_MODE]) }

    override val reminderHour: Flow<Int> =
        context.finTrackDataStore.data.map { (it[REMINDER_HOUR] ?: DEFAULT_REMINDER_HOUR).coerceIn(0, 23) }

    override val reminderMinute: Flow<Int> =
        context.finTrackDataStore.data.map { (it[REMINDER_MINUTE] ?: 0).coerceIn(0, 59) }

    override suspend fun isSampleDataSeeded(): Boolean =
        context.finTrackDataStore.data.first()[SAMPLE_DATA_SEEDED] ?: false

    override suspend fun markSampleDataSeeded() {
        context.finTrackDataStore.edit { it[SAMPLE_DATA_SEEDED] = true }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.finTrackDataStore.edit { it[ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun setCurrencyCode(currencyCode: String) {
        context.finTrackDataStore.edit { it[CURRENCY_CODE] = currencyCode }
    }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        context.finTrackDataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setReminderTime(hour: Int, minute: Int) {
        context.finTrackDataStore.edit {
            it[REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    companion object {
        const val DEFAULT_REMINDER_HOUR = 9
        private val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val SAMPLE_DATA_SEEDED = booleanPreferencesKey("sample_data_seeded")
        private val CURRENCY_CODE = stringPreferencesKey("currency_code")
        private val THEME_MODE = stringPreferencesKey("theme_mode")
        private val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        private val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    }
}
