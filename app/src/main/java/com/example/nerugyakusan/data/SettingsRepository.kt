package com.example.nerugyakusan.data

import com.example.nerugyakusan.domain.UserSettings

interface SettingsRepository {
    fun load(): SettingsLoadResult

    fun save(settings: UserSettings)

    fun reset(): UserSettings
}

sealed interface SettingsLoadResult {
    data class Success(
        val settings: UserSettings,
        val fromDefaults: Boolean,
    ) : SettingsLoadResult

    data class Corrupt(
        val message: String,
    ) : SettingsLoadResult
}

class SettingsPersistenceException(message: String) : IllegalStateException(message)
