package dev.pambudi.moka.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.serialization.json.Json

object AppStore {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private lateinit var prefs: SharedPreferences

    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    /** A link that came in through Share; the Clip tab picks it up and clears it. */
    private val _incoming = MutableStateFlow<String?>(null)
    val incoming: StateFlow<String?> = _incoming.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.getSharedPreferences("moka", Context.MODE_PRIVATE)
        val text = prefs.getString("settings", null)
        _settings.value = text?.let { runCatching { json.decodeFromString(Settings.serializer(), it) }.getOrNull() } ?: Settings()
    }

    fun languageOf(context: Context): String {
        val p = context.getSharedPreferences("moka", Context.MODE_PRIVATE)
        val text = p.getString("settings", null) ?: return "en"
        return runCatching { json.decodeFromString(Settings.serializer(), text).language }.getOrDefault("en")
    }

    fun updateSettings(change: (Settings) -> Settings) {
        val next = _settings.updateAndGet(change)
        prefs.edit().putString("settings", json.encodeToString(Settings.serializer(), next)).apply()
    }

    /** A tab another part of the app wants shown, e.g. History from a notification. */
    private val _tabRequest = MutableStateFlow<MainTab?>(null)
    val tabRequest: StateFlow<MainTab?> = _tabRequest.asStateFlow()
    fun requestTab(tab: MainTab?) { _tabRequest.value = tab }

    fun share(link: String) {
        _incoming.value = link
    }

    fun consumeIncoming(): String? {
        val v = _incoming.value
        _incoming.value = null
        return v
    }
}
