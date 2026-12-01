package com.grexid.securityexplorer.features.settings.data
import android.content.Context
import androidx.core.content.edit
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.core.model.AppColor

internal class AndroidPreferencesStore(context: Context) : PreferencesStore {
    private val prefs = context.getSharedPreferences("grex-options", Context.MODE_PRIVATE)
    override fun read() = AppPreferences(
        language = prefs.getString("language", "es")?.takeIf { it in listOf("es", "en") } ?: "es",
        apiAllowed = prefs.getBoolean("apiAllowed", true), testEnabled = prefs.getBoolean("testEnabled", false),
        scenario = runCatching { TestScenario.valueOf(prefs.getString("scenario", "NORMAL")!!) }.getOrDefault(TestScenario.NORMAL),
        seed = prefs.getInt("seed", 42),
        theme = runCatching { AppTheme.valueOf(prefs.getString("theme", "DARK")!!) }.getOrDefault(AppTheme.DARK),
        accentColor = runCatching { AppColor.valueOf(prefs.getString("accentColor", "BLUE") ?: "BLUE") }.getOrDefault(AppColor.BLUE),
        tabColor = runCatching { AppColor.valueOf(prefs.getString("tabColor", "GREEN") ?: "GREEN") }.getOrDefault(AppColor.GREEN),
        halosEnabled = prefs.getBoolean("halosEnabled", true))
    override fun write(value: AppPreferences) {
        prefs.edit {
            putString("language", value.language).putBoolean("apiAllowed", value.apiAllowed)
            .putBoolean("testEnabled", value.testEnabled).putString("scenario", value.scenario.name)
            .putInt("seed", value.seed).putString("theme", value.theme.name)
            .putString("accentColor", value.accentColor.name).putString("tabColor", value.tabColor.name)
            .putBoolean("halosEnabled", value.halosEnabled)
        }
    }
}
