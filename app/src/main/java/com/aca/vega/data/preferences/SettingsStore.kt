package com.aca.vega.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.aca.vega.domain.model.AiProvider
import com.aca.vega.domain.model.AppMode
import com.aca.vega.domain.model.NormalViewType
import com.aca.vega.domain.model.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VegaSettingsSnapshot(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val aiProvider: AiProvider = AiProvider.GEMINI,
    val apiKey: String = "",
    val modelName: String = AiProvider.GEMINI.defaultModel,
    val lastAppMode: AppMode = AppMode.NORMAL,
    val lastNormalViewType: NormalViewType = NormalViewType.LIST,
    val showSpaceLabels: Boolean = true,
    val showSpaceSectorGuides: Boolean = true
) {
    val hasValidApiKey: Boolean
        get() = apiKey.trim().isNotEmpty()
}

class SettingsStore(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _themePreference = MutableStateFlow(readThemePreference())
    val themePreference: StateFlow<ThemePreference> = _themePreference.asStateFlow()

    private val _aiProvider = MutableStateFlow(readAiProvider())
    val aiProvider: StateFlow<AiProvider> = _aiProvider.asStateFlow()

    private val _apiKey = MutableStateFlow(readApiKey())
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _modelName = MutableStateFlow(readModelName(_aiProvider.value))
    val modelName: StateFlow<String> = _modelName.asStateFlow()

    private val _lastAppMode = MutableStateFlow(readLastAppMode())
    val lastAppMode: StateFlow<AppMode> = _lastAppMode.asStateFlow()

    private val _lastNormalViewType = MutableStateFlow(readLastNormalViewType())
    val lastNormalViewType: StateFlow<NormalViewType> = _lastNormalViewType.asStateFlow()

    private val _showSpaceLabels = MutableStateFlow(prefs.getBoolean(KEY_SHOW_SPACE_LABELS, true))
    val showSpaceLabels: StateFlow<Boolean> = _showSpaceLabels.asStateFlow()

    private val _showSpaceSectorGuides = MutableStateFlow(prefs.getBoolean(KEY_SHOW_SPACE_SECTOR_GUIDES, true))
    val showSpaceSectorGuides: StateFlow<Boolean> = _showSpaceSectorGuides.asStateFlow()

    private val _settingsSnapshot = MutableStateFlow(buildSnapshot())
    val settingsSnapshot: StateFlow<VegaSettingsSnapshot> = _settingsSnapshot.asStateFlow()

    fun hasValidApiKey(): Boolean {
        return _apiKey.value.trim().isNotEmpty()
    }

    fun getCurrentProvider(): AiProvider = _aiProvider.value

    fun getCurrentApiKey(): String = _apiKey.value.trim()

    fun getCurrentModelName(): String {
        val current = _modelName.value.trim()
        return if (current.isNotEmpty()) current else _aiProvider.value.defaultModel
    }

    fun setThemePreference(preference: ThemePreference) {
        prefs.edit().putString(KEY_THEME_PREFERENCE, preference.name).apply()
        _themePreference.value = preference
        refreshSnapshot()
    }

    fun setAiProvider(provider: AiProvider, updateModelToDefaultIfMatchingOld: Boolean = true) {
        val previousProvider = _aiProvider.value
        val currentModel = _modelName.value.trim()
        val storedProviderModel = prefs.getString(providerModelKey(provider), null)?.trim().orEmpty()

        val nextModel = when {
            storedProviderModel.isNotEmpty() -> storedProviderModel
            updateModelToDefaultIfMatchingOld &&
                (currentModel.isEmpty() || currentModel == previousProvider.defaultModel ||
                    previousProvider.suggestedModels.contains(currentModel)) -> provider.defaultModel
            currentModel.isNotEmpty() -> currentModel
            else -> provider.defaultModel
        }

        val savedKeyForProvider = prefs.getString(providerApiKeyKey(provider), null)
        val nextKey = savedKeyForProvider ?: _apiKey.value

        prefs.edit()
            .putString(KEY_AI_PROVIDER, provider.name)
            .putString(KEY_MODEL_NAME, nextModel)
            .putString(providerModelKey(provider), nextModel)
            .putString(KEY_API_KEY, nextKey)
            .apply()

        _aiProvider.value = provider
        _modelName.value = nextModel
        _apiKey.value = nextKey
        refreshSnapshot()
    }

    fun setApiKey(rawKey: String) {
        val trimmed = rawKey.trim()
        val currentProvider = _aiProvider.value
        prefs.edit()
            .putString(KEY_API_KEY, trimmed)
            .putString(providerApiKeyKey(currentProvider), trimmed)
            .apply()
        _apiKey.value = trimmed
        refreshSnapshot()
    }

    fun clearApiKey() {
        val currentProvider = _aiProvider.value
        prefs.edit()
            .remove(KEY_API_KEY)
            .remove(providerApiKeyKey(currentProvider))
            .apply()
        _apiKey.value = ""
        refreshSnapshot()
    }

    fun setModelName(rawModelName: String) {
        val provider = _aiProvider.value
        val resolved = rawModelName.trim().ifEmpty { provider.defaultModel }
        prefs.edit()
            .putString(KEY_MODEL_NAME, resolved)
            .putString(providerModelKey(provider), resolved)
            .apply()
        _modelName.value = resolved
        refreshSnapshot()
    }

    fun saveAiConfiguration(provider: AiProvider, apiKey: String, modelName: String) {
        val cleanKey = apiKey.trim()
        val cleanModel = modelName.trim().ifEmpty { provider.defaultModel }
        prefs.edit()
            .putString(KEY_AI_PROVIDER, provider.name)
            .putString(KEY_API_KEY, cleanKey)
            .putString(providerApiKeyKey(provider), cleanKey)
            .putString(KEY_MODEL_NAME, cleanModel)
            .putString(providerModelKey(provider), cleanModel)
            .apply()

        _aiProvider.value = provider
        _apiKey.value = cleanKey
        _modelName.value = cleanModel
        refreshSnapshot()
    }

    fun setLastAppMode(mode: AppMode) {
        prefs.edit().putString(KEY_LAST_APP_MODE, mode.name).apply()
        _lastAppMode.value = mode
        refreshSnapshot()
    }

    fun setLastNormalViewType(viewType: NormalViewType) {
        prefs.edit().putString(KEY_LAST_NORMAL_VIEW_TYPE, viewType.name).apply()
        _lastNormalViewType.value = viewType
        refreshSnapshot()
    }

    fun setShowSpaceLabels(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_SPACE_LABELS, show).apply()
        _showSpaceLabels.value = show
        refreshSnapshot()
    }

    fun setShowSpaceSectorGuides(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_SPACE_SECTOR_GUIDES, show).apply()
        _showSpaceSectorGuides.value = show
        refreshSnapshot()
    }

    fun suggestedModelsForCurrentProvider(): List<String> {
        return _aiProvider.value.suggestedModels
    }

    private fun readThemePreference(): ThemePreference {
        val raw = prefs.getString(KEY_THEME_PREFERENCE, ThemePreference.SYSTEM.name)
        return ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.SYSTEM
    }

    private fun readAiProvider(): AiProvider {
        val raw = prefs.getString(KEY_AI_PROVIDER, AiProvider.GEMINI.name)
        return AiProvider.entries.firstOrNull { it.name == raw } ?: AiProvider.GEMINI
    }

    private fun readApiKey(): String {
        val provider = readAiProvider()
        val providerSpecific = prefs.getString(providerApiKeyKey(provider), null)
        if (!providerSpecific.isNullOrBlank()) {
            return providerSpecific.trim()
        }
        return prefs.getString(KEY_API_KEY, "")?.trim().orEmpty()
    }

    private fun readModelName(provider: AiProvider): String {
        val providerSpecific = prefs.getString(providerModelKey(provider), null)?.trim()
        if (!providerSpecific.isNullOrEmpty()) {
            return providerSpecific
        }
        val stored = prefs.getString(KEY_MODEL_NAME, null)?.trim()
        return if (!stored.isNullOrEmpty()) stored else provider.defaultModel
    }

    private fun readLastAppMode(): AppMode {
        val raw = prefs.getString(KEY_LAST_APP_MODE, AppMode.NORMAL.name)
        return AppMode.entries.firstOrNull { it.name == raw } ?: AppMode.NORMAL
    }

    private fun readLastNormalViewType(): NormalViewType {
        val raw = prefs.getString(KEY_LAST_NORMAL_VIEW_TYPE, NormalViewType.LIST.name)
        return NormalViewType.entries.firstOrNull { it.name == raw } ?: NormalViewType.LIST
    }

    private fun providerApiKeyKey(provider: AiProvider): String = "${KEY_API_KEY}_${provider.name}"

    private fun providerModelKey(provider: AiProvider): String = "${KEY_MODEL_NAME}_${provider.name}"

    private fun buildSnapshot(): VegaSettingsSnapshot {
        return VegaSettingsSnapshot(
            themePreference = _themePreference.value,
            aiProvider = _aiProvider.value,
            apiKey = _apiKey.value,
            modelName = _modelName.value,
            lastAppMode = _lastAppMode.value,
            lastNormalViewType = _lastNormalViewType.value,
            showSpaceLabels = _showSpaceLabels.value,
            showSpaceSectorGuides = _showSpaceSectorGuides.value
        )
    }

    private fun refreshSnapshot() {
        _settingsSnapshot.value = buildSnapshot()
    }

    companion object {
        private const val PREFS_NAME = "vega_local_settings"
        private const val KEY_THEME_PREFERENCE = "theme_preference"
        private const val KEY_AI_PROVIDER = "ai_provider"
        private const val KEY_API_KEY = "byok_api_key"
        private const val KEY_MODEL_NAME = "byok_model_name"
        private const val KEY_LAST_APP_MODE = "last_app_mode"
        private const val KEY_LAST_NORMAL_VIEW_TYPE = "last_normal_view_type"
        private const val KEY_SHOW_SPACE_LABELS = "show_space_labels"
        private const val KEY_SHOW_SPACE_SECTOR_GUIDES = "show_space_sector_guides"
    }
}