package com.example.data

import androidx.compose.ui.graphics.Color

enum class KeyboardLayoutMode(val labelBn: String, val labelEn: String, val shortBadge: String) {
    BANGLA_PHONETIC("অভ্র", "Phonetic", "অভ্র"),
    BANGLA_NATIONAL("জাতীয়", "Jatiya", "জাতীয়"),
    ENGLISH_QWERTY("English", "QWERTY", "EN")
}

enum class SearchEngine(val displayName: String, val queryUrlPrefix: String, val homeUrl: String) {
    GOOGLE("Google", "https://www.google.com/search?q=", "https://www.google.com"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=", "https://duckduckgo.com"),
    BING("Bing", "https://www.bing.com/search?q=", "https://www.bing.com"),
    WIKIPEDIA_BN("বাংলা উইকিপিডিয়া", "https://bn.wikipedia.org/w/index.php?search=", "https://bn.wikipedia.org")
}

enum class KeyboardTheme(
    val displayName: String,
    val subtitle: String,
    val background: Color,
    val toolbarSurface: Color,
    val keySurface: Color,
    val specialKeySurface: Color,
    val accent: Color,
    val onAccent: Color,
    val keyText: Color,
    val hintText: Color,
    val chipSurface: Color,
    val keyPressedSurface: Color,
    val dividerColor: Color
) {
    EMERALD_BANGLA(
        displayName = "Emerald Bangla",
        subtitle = "Deep forest green & mint",
        background = Color(0xFF0B1F19),
        toolbarSurface = Color(0xFF102A22),
        keySurface = Color(0xFF17382E),
        specialKeySurface = Color(0xFF122C24),
        accent = Color(0xFF2EE59D),
        onAccent = Color(0xFF062117),
        keyText = Color(0xFFF0FAF5),
        hintText = Color(0xFF83B8A4),
        chipSurface = Color(0xFF1B4337),
        keyPressedSurface = Color(0xFF235647),
        dividerColor = Color(0xFF1E473B)
    ),
    MIDNIGHT_SLATE(
        displayName = "Midnight Slate",
        subtitle = "OLED dark charcoal & cyan",
        background = Color(0xFF111318),
        toolbarSurface = Color(0xFF181B22),
        keySurface = Color(0xFF242934),
        specialKeySurface = Color(0xFF1C2029),
        accent = Color(0xFF5CE1E6),
        onAccent = Color(0xFF072226),
        keyText = Color(0xFFF3F5FA),
        hintText = Color(0xFF8E97AA),
        chipSurface = Color(0xFF2B313E),
        keyPressedSurface = Color(0xFF353D4E),
        dividerColor = Color(0xFF2A2F3B)
    ),
    DAYLIGHT_CRISP(
        displayName = "Daylight Crisp",
        subtitle = "Clean paper white & teal",
        background = Color(0xFFEDF1F4),
        toolbarSurface = Color(0xFFE2E8ED),
        keySurface = Color(0xFFFFFFFF),
        specialKeySurface = Color(0xFFD7E0E7),
        accent = Color(0xFF0B7A5C),
        onAccent = Color(0xFFFFFFFF),
        keyText = Color(0xFF161E24),
        hintText = Color(0xFF60717E),
        chipSurface = Color(0xFFDDE6EC),
        keyPressedSurface = Color(0xFFCDE5DC),
        dividerColor = Color(0xFFCFD8DF)
    ),
    OCEAN_INDIGO(
        displayName = "Ocean Indigo",
        subtitle = "Cobalt night & sky blue",
        background = Color(0xFF0F1629),
        toolbarSurface = Color(0xFF151F38),
        keySurface = Color(0xFF1E2C4D),
        specialKeySurface = Color(0xFF17223D),
        accent = Color(0xFF6EA8FF),
        onAccent = Color(0xFF071A38),
        keyText = Color(0xFFF1F5FF),
        hintText = Color(0xFF8CA4D4),
        chipSurface = Color(0xFF24355C),
        keyPressedSurface = Color(0xFF2C4273),
        dividerColor = Color(0xFF26375E)
    ),
    WARM_TERRACOTTA(
        displayName = "Bengal Terracotta",
        subtitle = "Earthy espresso & amber",
        background = Color(0xFF211613),
        toolbarSurface = Color(0xFF2B1D19),
        keySurface = Color(0xFF3A2822),
        specialKeySurface = Color(0xFF2F201B),
        accent = Color(0xFFFF9F68),
        onAccent = Color(0xFF2B1105),
        keyText = Color(0xFFFFF4EE),
        hintText = Color(0xFFC29B8A),
        chipSurface = Color(0xFF47312A),
        keyPressedSurface = Color(0xFF573C33),
        dividerColor = Color(0xFF442F28)
    )
}

data class BrowserBookmark(
    val id: String,
    val title: String,
    val url: String
)

data class KeyboardPreferences(
    val theme: KeyboardTheme = KeyboardTheme.EMERALD_BANGLA,
    val defaultLayout: KeyboardLayoutMode = KeyboardLayoutMode.BANGLA_PHONETIC,
    val showNumberRow: Boolean = true,
    val hapticFeedback: Boolean = true,
    val keyPopup: Boolean = true,
    val showPhoneticHints: Boolean = true,
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val expandedBrowserHeightDp: Int = 440,
    val bookmarks: List<BrowserBookmark> = DefaultBookmarks,
    val clipboardHistory: List<String> = emptyList()
)

val DefaultBookmarks = listOf(
    BrowserBookmark("google", "Google", "https://www.google.com"),
    BrowserBookmark("gemini", "Gemini", "https://gemini.google.com"),
    BrowserBookmark("bn_wiki", "বাংলা উইকি", "https://bn.wikipedia.org"),
    BrowserBookmark("prothom_alo", "প্রথম আলো", "https://www.prothomalo.com"),
    BrowserBookmark("translate", "Translate", "https://translate.google.com/?sl=bn&tl=en"),
    BrowserBookmark("duckduckgo", "DuckDuckGo", "https://duckduckgo.com"),
    BrowserBookmark("youtube", "YouTube", "https://m.youtube.com")
)
