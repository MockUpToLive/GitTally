package dev.gitally.app.data

import android.content.Context
import android.content.SharedPreferences
import dev.gitally.app.ui.theme.AppSettings
import dev.gitally.app.ui.theme.ThemeMode

/** Stores tracked logins, the optional GitHub token and appearance settings on the phone. */
class TrackerStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("gittally_prefs", Context.MODE_PRIVATE)

    fun loadAccounts(): List<String> =
        prefs.getString(KEY_ACCOUNTS, "")!!
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    fun saveAccounts(logins: List<String>) {
        prefs.edit().putString(KEY_ACCOUNTS, logins.distinct().joinToString(",")).apply()
    }

    fun loadToken(): String = prefs.getString(KEY_TOKEN, "") ?: ""

    fun saveToken(token: String) {
        prefs.edit().putString(KEY_TOKEN, token.trim()).apply()
    }

    fun loadSettings(): AppSettings =
        AppSettings(
            themeMode =
                runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.System.name)!!) }
                    .getOrDefault(ThemeMode.System),
            dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, true),
            amoled = prefs.getBoolean(KEY_AMOLED, false),
        )

    fun saveSettings(settings: AppSettings) {
        prefs
            .edit()
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putBoolean(KEY_DYNAMIC_COLOR, settings.dynamicColor)
            .putBoolean(KEY_AMOLED, settings.amoled)
            .apply()
    }

    private companion object {
        const val KEY_ACCOUNTS = "accounts"
        const val KEY_TOKEN = "github_token"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_AMOLED = "amoled"
    }
}
