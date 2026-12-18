package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.PlanGoal
import com.example.model.UserCapacityProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "qawam_settings")

enum class ByoApiProvider(val id: String, val labelEn: String, val labelAr: String, val defaultModel: String) {
    GEMINI("gemini", "Google Gemini", "Google Gemini", "gemini-2.5-flash"),
    OPENAI("openai", "OpenAI Compatible", "OpenAI المتوافق", "gpt-4o-mini")
}

data class UserSettingsState(
    val language: AppLanguage = AppLanguage.ARABIC,
    val darkTheme: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val selectedGoal: PlanGoal = PlanGoal.HYPERTROPHY,
    val googleFitConnected: Boolean = false,
    val provider: ByoApiProvider = ByoApiProvider.GEMINI,
    val apiKey: String = "",
    val customModel: String = "",
    val capacity: UserCapacityProfile = UserCapacityProfile()
) {
    val isArabic: Boolean get() = language == AppLanguage.ARABIC
    val effectiveModel: String get() = customModel.ifBlank { provider.defaultModel }
}

class PreferencesStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val SELECTED_GOAL = stringPreferencesKey("selected_goal")
        val GOOGLE_FIT_CONNECTED = booleanPreferencesKey("google_fit_connected")
        val API_PROVIDER = stringPreferencesKey("byo_api_provider")
        val API_KEY = stringPreferencesKey("byo_api_key")
        val CUSTOM_MODEL = stringPreferencesKey("byo_custom_model")
        val CAP_PUSHUPS = intPreferencesKey("cap_pushups")
        val CAP_BENCH = floatPreferencesKey("cap_bench_kg")
        val CAP_SQUAT = floatPreferencesKey("cap_squat_kg")
        val CAP_ROW = floatPreferencesKey("cap_row_kg")
        val CAP_DAYS = intPreferencesKey("cap_days")
        val CAP_LIMITS = stringPreferencesKey("cap_limits")
    }

    val settingsFlow: Flow<UserSettingsState> = context.dataStore.data.map { prefs ->
        val langStr = prefs[Keys.LANGUAGE] ?: AppLanguage.ARABIC.name
        val lang = AppLanguage.entries.firstOrNull { it.name == langStr } ?: AppLanguage.ARABIC
        val providerStr = prefs[Keys.API_PROVIDER] ?: ByoApiProvider.GEMINI.id
        val provider = ByoApiProvider.entries.firstOrNull { it.id == providerStr } ?: ByoApiProvider.GEMINI
        val goalStr = prefs[Keys.SELECTED_GOAL] ?: PlanGoal.HYPERTROPHY.id
        val goal = PlanGoal.entries.firstOrNull { it.id == goalStr } ?: PlanGoal.HYPERTROPHY

        UserSettingsState(
            language = lang,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            selectedGoal = goal,
            googleFitConnected = prefs[Keys.GOOGLE_FIT_CONNECTED] ?: false,
            provider = provider,
            apiKey = prefs[Keys.API_KEY] ?: "",
            customModel = prefs[Keys.CUSTOM_MODEL] ?: "",
            capacity = UserCapacityProfile(
                maxPushUps = prefs[Keys.CAP_PUSHUPS] ?: 15,
                maxBenchKg = prefs[Keys.CAP_BENCH] ?: 50f,
                maxSquatKg = prefs[Keys.CAP_SQUAT] ?: 70f,
                maxRowKg = prefs[Keys.CAP_ROW] ?: 50f,
                availableDays = prefs[Keys.CAP_DAYS] ?: 3,
                sorenessOrLimits = prefs[Keys.CAP_LIMITS] ?: ""
            )
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun setGoogleFitConnected(connected: Boolean) {
        context.dataStore.edit { it[Keys.GOOGLE_FIT_CONNECTED] = connected }
    }

    suspend fun completeOnboarding(goal: PlanGoal) {
        context.dataStore.edit {
            it[Keys.ONBOARDING_DONE] = true
            it[Keys.SELECTED_GOAL] = goal.id
        }
    }

    suspend fun saveCapacityProfile(capacity: UserCapacityProfile) {
        context.dataStore.edit {
            it[Keys.CAP_PUSHUPS] = capacity.maxPushUps
            it[Keys.CAP_BENCH] = capacity.maxBenchKg
            it[Keys.CAP_SQUAT] = capacity.maxSquatKg
            it[Keys.CAP_ROW] = capacity.maxRowKg
            it[Keys.CAP_DAYS] = capacity.availableDays
            it[Keys.CAP_LIMITS] = capacity.sorenessOrLimits.trim()
        }
    }

    suspend fun saveByoApiConfig(provider: ByoApiProvider, apiKey: String, customModel: String) {
        context.dataStore.edit {
            it[Keys.API_PROVIDER] = provider.id
            it[Keys.API_KEY] = apiKey.trim()
            it[Keys.CUSTOM_MODEL] = customModel.trim()
        }
    }

    suspend fun clearApiKey() {
        context.dataStore.edit {
            it.remove(Keys.API_KEY)
        }
    }
}
