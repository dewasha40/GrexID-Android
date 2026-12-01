package com.grexid.securityexplorer.features.settings.model

import com.grexid.securityexplorer.core.model.AppColor
internal enum class AppTheme { DARK, LIGHT }
internal enum class TestScenario { NORMAL, CRITICAL, CONNECTION_FAILURE, PERMISSION_DENIED, RATE_LIMIT, EMPTY, RANDOM }
internal data class AppPreferences(val language: String = "es", val apiAllowed: Boolean = true,
    val testEnabled: Boolean = false, val scenario: TestScenario = TestScenario.NORMAL, val seed: Int = 42, val theme: AppTheme = AppTheme.DARK,
    val accentColor: AppColor = AppColor.BLUE, val tabColor: AppColor = AppColor.GREEN, val halosEnabled: Boolean = true)
internal interface PreferencesStore { fun read(): AppPreferences; fun write(value: AppPreferences) }
internal class MemoryPreferencesStore : PreferencesStore {
    private var value = AppPreferences()
    override fun read() = value
    override fun write(value: AppPreferences) { this.value = value }
}
