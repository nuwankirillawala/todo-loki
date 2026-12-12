package com.todoloki.app.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("settings")

enum class AppTheme { MINIMAL, LOKI }
enum class DarkMode { LIGHT, DARK, SYSTEM }

data class Settings(
    val theme: AppTheme = AppTheme.MINIMAL,
    val darkMode: DarkMode = DarkMode.LIGHT,
    val accent: Long = 0xFF0A0A0A,
    val colorQuadrants: Boolean = false,
    val textScale: Float = 1f,
    val summaryMinutes: Int = 8 * 60,
    val summaryEnabled: Boolean = true,
    val snoozeMinutes: Int = 10,
    val reminderMinutes: Int = 10,
    val assistantName: String = "Tick",
    val showAssistant: Boolean = true,
    val assistantImage: String = "",
    val launchImage: String = "",
    val celebrationImage: String = "",
    val showSplash: Boolean = true,
    val askedPermissions: Boolean = false,
)

class Prefs(private val context: Context) {
    private object K {
        val theme = stringPreferencesKey("theme")
        val dark = stringPreferencesKey("dark")
        val accent = longPreferencesKey("accent")
        val cq = booleanPreferencesKey("cq")
        val scale = floatPreferencesKey("scale")
        val summary = intPreferencesKey("summary")
        val summaryOn = booleanPreferencesKey("summaryOn")
        val snooze = intPreferencesKey("snooze")
        val reminder = intPreferencesKey("reminder")
        val aName = stringPreferencesKey("aName")
        val aShow = booleanPreferencesKey("aShow")
        val aImg = stringPreferencesKey("aImg")
        val launchImg = stringPreferencesKey("launchImg")
        val celebImg = stringPreferencesKey("celebImg")
        val splash = booleanPreferencesKey("splash")
        val asked = booleanPreferencesKey("asked")
    }

    val flow: Flow<Settings> = context.store.data.map { it.toSettings() }
    suspend fun current(): Settings = flow.first()

    private fun Preferences.toSettings() = Settings(
        theme = runCatching { AppTheme.valueOf(this[K.theme] ?: "") }.getOrDefault(AppTheme.MINIMAL),
        darkMode = runCatching { DarkMode.valueOf(this[K.dark] ?: "") }.getOrDefault(DarkMode.LIGHT),
        accent = this[K.accent] ?: 0xFF0A0A0A,
        colorQuadrants = this[K.cq] ?: false,
        textScale = this[K.scale] ?: 1f,
        summaryMinutes = this[K.summary] ?: 8 * 60,
        summaryEnabled = this[K.summaryOn] ?: true,
        snoozeMinutes = this[K.snooze] ?: 10,
        reminderMinutes = this[K.reminder] ?: 10,
        assistantName = this[K.aName] ?: "Tick",
        showAssistant = this[K.aShow] ?: true,
        assistantImage = this[K.aImg] ?: "",
        launchImage = this[K.launchImg] ?: "",
        celebrationImage = this[K.celebImg] ?: "",
        showSplash = this[K.splash] ?: true,
        askedPermissions = this[K.asked] ?: false,
    )

    suspend fun update(block: (Settings) -> Settings) {
        context.store.edit { p ->
            val s = block(p.toSettings())
            p[K.theme] = s.theme.name
            p[K.dark] = s.darkMode.name
            p[K.accent] = s.accent
            p[K.cq] = s.colorQuadrants
            p[K.scale] = s.textScale
            p[K.summary] = s.summaryMinutes
            p[K.summaryOn] = s.summaryEnabled
            p[K.snooze] = s.snoozeMinutes
            p[K.reminder] = s.reminderMinutes
            p[K.aName] = s.assistantName
            p[K.aShow] = s.showAssistant
            p[K.aImg] = s.assistantImage
            p[K.launchImg] = s.launchImage
            p[K.celebImg] = s.celebrationImage
            p[K.splash] = s.showSplash
            p[K.asked] = s.askedPermissions
        }
    }
}
