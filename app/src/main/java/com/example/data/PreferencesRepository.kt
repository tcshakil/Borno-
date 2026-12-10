package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.bornoDataStore: DataStore<Preferences> by preferencesDataStore(name = "bornokey_preferences")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val DEFAULT_LAYOUT = stringPreferencesKey("default_layout")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val KEY_POPUP = booleanPreferencesKey("key_popup")
        val PHONETIC_HINTS = booleanPreferencesKey("phonetic_hints")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val BROWSER_HEIGHT_DP = intPreferencesKey("browser_height_dp")
        val BOOKMARKS_JSON = stringPreferencesKey("bookmarks_json")
        val CLIPBOARD_JSON = stringPreferencesKey("clipboard_json")
        val GEMINI_SEEDED = booleanPreferencesKey("gemini_bookmark_seeded")
    }

    val preferencesFlow: Flow<KeyboardPreferences> = context.bornoDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME]?.let { name ->
            KeyboardTheme.entries.firstOrNull { it.name == name }
        } ?: KeyboardTheme.EMERALD_BANGLA

        val layout = prefs[Keys.DEFAULT_LAYOUT]?.let { name ->
            KeyboardLayoutMode.entries.firstOrNull { it.name == name }
        } ?: KeyboardLayoutMode.BANGLA_PHONETIC

        val engine = prefs[Keys.SEARCH_ENGINE]?.let { name ->
            SearchEngine.entries.firstOrNull { it.name == name }
        } ?: SearchEngine.GOOGLE

        val bookmarks = prefs[Keys.BOOKMARKS_JSON]?.let { decodeBookmarks(it) } ?: DefaultBookmarks
        val clipboard = prefs[Keys.CLIPBOARD_JSON]?.let { decodeStrings(it) } ?: DefaultClipboardSamples

        KeyboardPreferences(
            theme = theme,
            defaultLayout = layout,
            showNumberRow = prefs[Keys.SHOW_NUMBER_ROW] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            keyPopup = prefs[Keys.KEY_POPUP] ?: true,
            showPhoneticHints = prefs[Keys.PHONETIC_HINTS] ?: true,
            searchEngine = engine,
            expandedBrowserHeightDp = (prefs[Keys.BROWSER_HEIGHT_DP] ?: 440).coerceIn(340, 560),
            bookmarks = bookmarks,
            clipboardHistory = clipboard
        )
    }

    suspend fun setTheme(theme: KeyboardTheme) {
        context.bornoDataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setDefaultLayout(layout: KeyboardLayoutMode) {
        context.bornoDataStore.edit { it[Keys.DEFAULT_LAYOUT] = layout.name }
    }

    suspend fun setShowNumberRow(enabled: Boolean) {
        context.bornoDataStore.edit { it[Keys.SHOW_NUMBER_ROW] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.bornoDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setKeyPopup(enabled: Boolean) {
        context.bornoDataStore.edit { it[Keys.KEY_POPUP] = enabled }
    }

    suspend fun setShowPhoneticHints(enabled: Boolean) {
        context.bornoDataStore.edit { it[Keys.PHONETIC_HINTS] = enabled }
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.bornoDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setBrowserHeightDp(heightDp: Int) {
        context.bornoDataStore.edit { it[Keys.BROWSER_HEIGHT_DP] = heightDp.coerceIn(340, 560) }
    }

    suspend fun addBookmark(title: String, rawUrl: String) {
        val cleanTitle = title.trim().ifEmpty { rawUrl.trim() }
        val cleanUrl = normalizeUrl(rawUrl)
        if (cleanUrl.isBlank()) return
        context.bornoDataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKS_JSON]?.let { decodeBookmarks(it) } ?: DefaultBookmarks
            val filtered = current.filterNot { it.url.equals(cleanUrl, ignoreCase = true) }
            val updated = listOf(BrowserBookmark(UUID.randomUUID().toString(), cleanTitle, cleanUrl)) + filtered
            prefs[Keys.BOOKMARKS_JSON] = encodeBookmarks(updated.take(24))
        }
    }

    suspend fun removeBookmark(id: String) {
        context.bornoDataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKS_JSON]?.let { decodeBookmarks(it) } ?: DefaultBookmarks
            prefs[Keys.BOOKMARKS_JSON] = encodeBookmarks(current.filterNot { it.id == id })
        }
    }

    suspend fun ensureGeminiBookmark() {
        context.bornoDataStore.edit { prefs ->
            if (prefs[Keys.GEMINI_SEEDED] == true) return@edit
            val currentJson = prefs[Keys.BOOKMARKS_JSON]
            if (currentJson != null) {
                val current = decodeBookmarks(currentJson) ?: DefaultBookmarks
                val hasGemini = current.any { it.url.contains("gemini.google.com", ignoreCase = true) }
                if (!hasGemini) {
                    val gemini = BrowserBookmark("gemini", "Gemini", "https://gemini.google.com")
                    val updated = listOf(current.firstOrNull(), gemini)
                        .filterNotNull() + current.drop(1)
                    prefs[Keys.BOOKMARKS_JSON] = encodeBookmarks(updated)
                }
            }
            prefs[Keys.GEMINI_SEEDED] = true
        }
    }

    suspend fun addClipboardItem(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        context.bornoDataStore.edit { prefs ->
            val current = prefs[Keys.CLIPBOARD_JSON]?.let { decodeStrings(it) } ?: DefaultClipboardSamples
            val updated = (listOf(trimmed) + current.filterNot { it == trimmed }).take(20)
            prefs[Keys.CLIPBOARD_JSON] = encodeStrings(updated)
        }
    }

    suspend fun removeClipboardItem(text: String) {
        context.bornoDataStore.edit { prefs ->
            val current = prefs[Keys.CLIPBOARD_JSON]?.let { decodeStrings(it) } ?: DefaultClipboardSamples
            prefs[Keys.CLIPBOARD_JSON] = encodeStrings(current.filterNot { it == text })
        }
    }

    companion object {
        private val DefaultClipboardSamples = listOf(
            "আসসালামু আলাইকুম, কেমন আছেন?",
            "আমি বাংলায় গান গাই।",
            "https://bn.wikipedia.org"
        )

        fun normalizeUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            return if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "https://$trimmed"
            }
        }

        private fun encodeBookmarks(items: List<BrowserBookmark>): String {
            val array = JSONArray()
            items.forEach { item ->
                array.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("url", item.url)
                    }
                )
            }
            return array.toString()
        }

        private fun decodeBookmarks(json: String): List<BrowserBookmark>? {
            return runCatching {
                val array = JSONArray(json)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        add(
                            BrowserBookmark(
                                id = obj.optString("id", i.toString()),
                                title = obj.optString("title", "Site"),
                                url = obj.optString("url", "https://www.google.com")
                            )
                        )
                    }
                }
            }.getOrNull()
        }

        private fun encodeStrings(items: List<String>): String {
            val array = JSONArray()
            items.forEach { array.put(it) }
            return array.toString()
        }

        private fun decodeStrings(json: String): List<String>? {
            return runCatching {
                val array = JSONArray(json)
                buildList {
                    for (i in 0 until array.length()) {
                        add(array.getString(i))
                    }
                }
            }.getOrNull()
        }
    }
}
