package com.example.ime.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.BrowserBookmark
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardPreferences
import com.example.data.KeyboardTheme
import com.example.data.PreferencesRepository
import com.example.ime.engine.BanglaPhoneticEngine

private enum class BrowserTypingTarget {
    NONE,
    ADDRESS_BAR,
    WEBPAGE_ACTIVE_INPUT
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InKeyboardBrowserPanel(
    preferences: KeyboardPreferences,
    theme: KeyboardTheme,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onCloseBrowser: () -> Unit,
    onCommitToHostApp: (String) -> Unit,
    onSaveBookmark: (String, String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onSaveClipboard: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSpeedDial by remember { mutableStateOf(true) }
    var currentUrl by remember { mutableStateOf(preferences.searchEngine.homeUrl) }
    var pageTitle by remember { mutableStateOf(preferences.searchEngine.displayName) }
    var loadingProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var typingTarget by remember { mutableStateOf(BrowserTypingTarget.NONE) }
    var addressInput by remember { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    @SuppressLint("ClickableViewAccessibility")
    fun getOrCreateWebView(): WebView {
        webViewInstance?.let { return it }
        val created = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            isFocusable = true
            isFocusableInTouchMode = true
            isVerticalScrollBarEnabled = true
            isHorizontalScrollBarEnabled = false
            isNestedScrollingEnabled = true
            overScrollMode = View.OVER_SCROLL_ALWAYS
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN,
                    MotionEvent.ACTION_MOVE -> {
                        var parent = view.parent
                        while (parent != null) {
                            parent.requestDisallowInterceptTouchEvent(true)
                            parent = parent.parent
                        }
                    }
                    MotionEvent.ACTION_UP,
                    MotionEvent.ACTION_CANCEL -> {
                        var parent = view.parent
                        while (parent != null) {
                            parent.requestDisallowInterceptTouchEvent(false)
                            parent = parent.parent
                        }
                    }
                }
                false
            }
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
                builtInZoomControls = true
                displayZoomControls = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val url = request?.url?.toString() ?: return false
                    return !(url.startsWith("http://") || url.startsWith("https://"))
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    isLoading = true
                    if (!url.isNullOrBlank()) {
                        currentUrl = url
                    }
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    isLoading = false
                    if (!url.isNullOrBlank()) {
                        currentUrl = url
                    }
                    pageTitle = view?.title?.takeIf { it.isNotBlank() } ?: currentUrl
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        isLoading = false
                        val desc = error?.description?.toString()?.takeIf { it.isNotBlank() } ?: "Unable to load page"
                        statusBanner = desc
                    }
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?
                ): Boolean {
                    isLoading = false
                    showSpeedDial = true
                    webViewInstance = null
                    statusBanner = "Browser renderer reset — tap a bookmark to reload"
                    return true
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loadingProgress = newProgress
                    isLoading = newProgress in 1..99
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        pageTitle = title
                    }
                }
            }
        }
        webViewInstance = created
        return created
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewInstance?.stopLoading()
            webViewInstance?.destroy()
            webViewInstance = null
        }
    }

    fun navigateToInput(rawInput: String) {
        val query = rawInput.trim()
        if (query.isEmpty()) return
        val looksLikeUrl = !query.contains(" ") && (
            query.startsWith("http://", ignoreCase = true) ||
                query.startsWith("https://", ignoreCase = true) ||
                query.contains(".")
            )
        val targetUrl = if (looksLikeUrl) {
            PreferencesRepository.normalizeUrl(query)
        } else {
            preferences.searchEngine.queryUrlPrefix + Uri.encode(query)
        }
        currentUrl = targetUrl
        showSpeedDial = false
        typingTarget = BrowserTypingTarget.NONE
        statusBanner = null
        getOrCreateWebView().loadUrl(targetUrl)
    }

    fun openBookmark(url: String) {
        currentUrl = url
        showSpeedDial = false
        typingTarget = BrowserTypingTarget.NONE
        statusBanner = null
        getOrCreateWebView().loadUrl(url)
    }

    val isBookmarked = preferences.bookmarks.any { it.url.equals(currentUrl, ignoreCase = true) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(theme.background)
    ) {
        // Top Browser Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.toolbarSurface)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = onCloseBrowser,
                color = theme.accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("browser_back_to_keys_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = "Back to Keyboard",
                        tint = theme.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Keys",
                        color = theme.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Address / Search Pill
            Surface(
                onClick = {
                    addressInput = if (showSpeedDial) "" else currentUrl
                    typingTarget = if (typingTarget == BrowserTypingTarget.ADDRESS_BAR) {
                        BrowserTypingTarget.NONE
                    } else {
                        BrowserTypingTarget.ADDRESS_BAR
                    }
                },
                color = theme.keySurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .border(
                        width = if (typingTarget == BrowserTypingTarget.ADDRESS_BAR) 1.5.dp else 0.5.dp,
                        color = if (typingTarget == BrowserTypingTarget.ADDRESS_BAR) theme.accent else theme.dividerColor,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .testTag("browser_address_pill")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (typingTarget == BrowserTypingTarget.ADDRESS_BAR) Icons.Rounded.Search else Icons.Rounded.Public,
                        contentDescription = null,
                        tint = theme.hintText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = when {
                            typingTarget == BrowserTypingTarget.ADDRESS_BAR ->
                                addressInput.ifEmpty { "Search or type URL…" }
                            showSpeedDial -> "Search ${preferences.searchEngine.displayName} or URL…"
                            else -> currentUrl.removePrefix("https://").removePrefix("http://")
                        },
                        color = if (typingTarget == BrowserTypingTarget.ADDRESS_BAR && addressInput.isNotEmpty()) {
                            theme.keyText
                        } else {
                            theme.hintText
                        },
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            IconButton(
                onClick = {
                    if (showSpeedDial) {
                        openBookmark(currentUrl)
                    } else {
                        showSpeedDial = true
                        typingTarget = BrowserTypingTarget.NONE
                    }
                },
                modifier = Modifier
                    .size(34.dp)
                    .testTag("browser_home_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = "Bookmarks Home",
                    tint = if (showSpeedDial) theme.accent else theme.keyText,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onToggleExpand,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("browser_expand_btn")
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                    contentDescription = if (isExpanded) "Collapse Browser" else "Expand Browser",
                    tint = theme.keyText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Loading bar
        if (isLoading && !showSpeedDial) {
            LinearProgressIndicator(
                progress = { (loadingProgress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = theme.accent,
                trackColor = theme.toolbarSurface
            )
        }

        // Secondary Action Bar (Navigation + Chat Insertion Actions)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.background)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            BrowserMiniActionIcon(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                enabled = !showSpeedDial && canGoBack,
                theme = theme,
                onClick = { webViewInstance?.goBack() }
            )
            BrowserMiniActionIcon(
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Forward",
                enabled = !showSpeedDial && canGoForward,
                theme = theme,
                onClick = { webViewInstance?.goForward() }
            )
            BrowserMiniActionIcon(
                icon = if (isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                contentDescription = if (isLoading) "Stop" else "Reload",
                enabled = !showSpeedDial,
                theme = theme,
                onClick = {
                    if (isLoading) webViewInstance?.stopLoading() else webViewInstance?.reload()
                }
            )

            // Type directly into webpage input toggle
            if (!showSpeedDial) {
                BrowserActionChip(
                    label = if (typingTarget == BrowserTypingTarget.WEBPAGE_ACTIVE_INPUT) "Hide Keys" else "Web Type",
                    icon = Icons.Rounded.Keyboard,
                    highlighted = typingTarget == BrowserTypingTarget.WEBPAGE_ACTIVE_INPUT,
                    theme = theme,
                    onClick = {
                        typingTarget = if (typingTarget == BrowserTypingTarget.WEBPAGE_ACTIVE_INPUT) {
                            BrowserTypingTarget.NONE
                        } else {
                            BrowserTypingTarget.WEBPAGE_ACTIVE_INPUT
                        }
                    }
                )
            }

            // One-tap paste URL into host app
            BrowserActionChip(
                label = "Send Link",
                icon = Icons.AutoMirrored.Rounded.Send,
                highlighted = true,
                theme = theme,
                onClick = {
                    onCommitToHostApp("$currentUrl ")
                    statusBanner = "Link inserted into text field"
                }
            )

            // Paste highlighted web selection into host app
            if (!showSpeedDial) {
                BrowserActionChip(
                    label = "Paste Selection",
                    icon = Icons.Rounded.ContentPasteGo,
                    highlighted = false,
                    theme = theme,
                    onClick = {
                        webViewInstance?.evaluateJavascript("(function(){return window.getSelection().toString();})()") { raw ->
                            val cleaned = raw
                                ?.removeSurrounding("\"")
                                ?.replace("\\n", "\n")
                                ?.replace("\\\"", "\"")
                                ?.trim()
                                .orEmpty()
                            if (cleaned.isNotEmpty() && cleaned != "null") {
                                onCommitToHostApp(cleaned)
                                onSaveClipboard(cleaned)
                                statusBanner = "Inserted selected text"
                            } else {
                                statusBanner = "Select text on the page first"
                            }
                        }
                    }
                )
            }

            BrowserActionChip(
                label = "Copy URL",
                icon = Icons.Rounded.ContentCopy,
                highlighted = false,
                theme = theme,
                onClick = {
                    onSaveClipboard(currentUrl)
                    statusBanner = "Saved URL to keyboard clipboard"
                }
            )

            if (!showSpeedDial) {
                BrowserMiniActionIcon(
                    icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Toggle Bookmark",
                    enabled = true,
                    theme = theme,
                    tintOverride = if (isBookmarked) theme.accent else null,
                    onClick = {
                        val existing = preferences.bookmarks.firstOrNull { it.url.equals(currentUrl, ignoreCase = true) }
                        if (existing != null) {
                            onRemoveBookmark(existing.id)
                            statusBanner = "Bookmark removed"
                        } else {
                            onSaveBookmark(pageTitle, currentUrl)
                            statusBanner = "Bookmarked $pageTitle"
                        }
                    }
                )
            }
        }

        AnimatedVisibility(visible = statusBanner != null) {
            statusBanner?.let { msg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(theme.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = msg, color = theme.accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = theme.accent,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { statusBanner = null }
                    )
                }
            }
        }

        // Main Browser Viewport (Speed Dial or WebView)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(theme.background)
        ) {
            if (showSpeedDial) {
                SpeedDialHome(
                    bookmarks = preferences.bookmarks,
                    searchEngineName = preferences.searchEngine.displayName,
                    theme = theme,
                    onOpenBookmark = { openBookmark(it.url) },
                    onStartSearch = {
                        addressInput = ""
                        typingTarget = BrowserTypingTarget.ADDRESS_BAR
                    }
                )
            } else {
                AndroidView(
                    factory = {
                        val active = getOrCreateWebView()
                        (active.parent as? ViewGroup)?.removeView(active)
                        active
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // In-Browser Mini Keyboard Overlay when typing URL or typing into webpage input
        AnimatedVisibility(visible = typingTarget != BrowserTypingTarget.NONE) {
            InBrowserMiniKeyboard(
                theme = theme,
                modeLabel = if (typingTarget == BrowserTypingTarget.ADDRESS_BAR) {
                    "URL / Search (${preferences.searchEngine.displayName})"
                } else {
                    "Typing into Webpage Input"
                },
                onKey = { ch ->
                    if (typingTarget == BrowserTypingTarget.ADDRESS_BAR) {
                        addressInput += ch
                    } else {
                        webViewInstance?.let { injectCharIntoWebPage(it, ch) }
                    }
                },
                onBackspace = {
                    if (typingTarget == BrowserTypingTarget.ADDRESS_BAR) {
                        if (addressInput.isNotEmpty()) {
                            addressInput = addressInput.dropLast(1)
                        }
                    } else {
                        webViewInstance?.let { backspaceWebPageInput(it) }
                    }
                },
                onEnter = {
                    if (typingTarget == BrowserTypingTarget.ADDRESS_BAR) {
                        navigateToInput(addressInput)
                    } else {
                        webViewInstance?.let { submitWebPageInput(it) }
                    }
                },
                onClose = { typingTarget = BrowserTypingTarget.NONE }
            )
        }
    }
}

@Composable
private fun SpeedDialHome(
    bookmarks: List<BrowserBookmark>,
    searchEngineName: String,
    theme: KeyboardTheme,
    onOpenBookmark: (BrowserBookmark) -> Unit,
    onStartSearch: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onStartSearch,
            color = theme.keySurface,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .border(1.dp, theme.accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .testTag("speed_dial_search_box")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = theme.accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Search $searchEngineName or enter URL…",
                    color = theme.hintText,
                    fontSize = 13.sp
                )
            }
        }

        Text(
            text = "দ্রুত ব্রাউজ (Quick Bookmarks)",
            color = theme.hintText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(bookmarks, key = { it.id }) { bookmark ->
                Surface(
                    onClick = { onOpenBookmark(bookmark) },
                    color = theme.keySurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .border(0.5.dp, theme.dividerColor, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(theme.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = bookmark.title,
                            color = theme.keyText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InBrowserMiniKeyboard(
    theme: KeyboardTheme,
    modeLabel: String,
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onClose: () -> Unit
) {
    var shifted by remember { mutableStateOf(false) }
    var banglaMode by remember { mutableStateOf(false) }
    var phoneticBuffer by remember { mutableStateOf("") }

    fun emitChar(raw: String) {
        if (banglaMode && raw.length == 1 && raw[0].isLetter()) {
            val prevBangla = BanglaPhoneticEngine.transliterate(phoneticBuffer)
            repeat(prevBangla.length) { onBackspace() }
            phoneticBuffer += raw
            val nextBangla = BanglaPhoneticEngine.transliterate(phoneticBuffer)
            nextBangla.forEach { onKey(it.toString()) }
        } else {
            phoneticBuffer = ""
            onKey(raw)
        }
    }

    val rows = remember(shifted) {
        listOf(
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
            listOf("z", "x", "c", "v", "b", "n", "m", ".", "/")
        ).map { row ->
            if (shifted) row.map { it.uppercase() } else row
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.toolbarSurface)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = modeLabel,
                color = theme.hintText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = {
                        banglaMode = !banglaMode
                        phoneticBuffer = ""
                    },
                    color = if (banglaMode) theme.accent else theme.chipSurface,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (banglaMode) "বাংলা" else "EN",
                        color = if (banglaMode) theme.onAccent else theme.keyText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Mini Keyboard",
                    tint = theme.hintText,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onClose)
                )
            }
        }

        rows.forEachIndexed { idx, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (idx == 2) {
                    MiniKeyButton(
                        label = "⇧",
                        theme = theme,
                        isSpecial = true,
                        highlighted = shifted,
                        modifier = Modifier.weight(1.2f),
                        onClick = { shifted = !shifted }
                    )
                }
                row.forEach { key ->
                    MiniKeyButton(
                        label = key,
                        theme = theme,
                        isSpecial = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            emitChar(key)
                            if (shifted) shifted = false
                        }
                    )
                }
                if (idx == 2) {
                    MiniKeyButton(
                        label = "⌫",
                        theme = theme,
                        isSpecial = true,
                        modifier = Modifier.weight(1.2f),
                        onClick = {
                            if (banglaMode && phoneticBuffer.isNotEmpty()) {
                                val prevBangla = BanglaPhoneticEngine.transliterate(phoneticBuffer)
                                repeat(prevBangla.length) { onBackspace() }
                                phoneticBuffer = phoneticBuffer.dropLast(1)
                                val nextBangla = BanglaPhoneticEngine.transliterate(phoneticBuffer)
                                nextBangla.forEach { onKey(it.toString()) }
                            } else {
                                onBackspace()
                            }
                        }
                    )
                }
            }
        }

        // Bottom row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MiniKeyButton(
                label = ".com",
                theme = theme,
                isSpecial = true,
                modifier = Modifier.weight(1.2f),
                onClick = {
                    phoneticBuffer = ""
                    onKey(".com")
                }
            )
            MiniKeyButton(
                label = "Space",
                theme = theme,
                isSpecial = false,
                modifier = Modifier.weight(3.2f),
                onClick = {
                    phoneticBuffer = ""
                    onKey(" ")
                }
            )
            MiniKeyButton(
                label = "Go ↵",
                theme = theme,
                isSpecial = true,
                highlighted = true,
                modifier = Modifier.weight(1.5f),
                onClick = {
                    phoneticBuffer = ""
                    onEnter()
                }
            )
        }
    }
}

@Composable
private fun MiniKeyButton(
    label: String,
    theme: KeyboardTheme,
    isSpecial: Boolean,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = when {
            highlighted -> theme.accent
            isSpecial -> theme.specialKeySurface
            else -> theme.keySurface
        },
        shape = RoundedCornerShape(7.dp),
        modifier = modifier.height(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (highlighted) theme.onAccent else theme.keyText,
                fontSize = 13.sp,
                fontWeight = if (isSpecial) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun BrowserMiniActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    theme: KeyboardTheme,
    tintOverride: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = { if (enabled) onClick() },
        color = theme.chipSurface.copy(alpha = if (enabled) 1f else 0.4f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.size(30.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tintOverride ?: if (enabled) theme.keyText else theme.hintText.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun BrowserActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    theme: KeyboardTheme,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (highlighted) theme.accent else theme.chipSurface,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.height(30.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) theme.onAccent else theme.keyText,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                color = if (highlighted) theme.onAccent else theme.keyText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

private fun injectCharIntoWebPage(webView: WebView, ch: String) {
    val escaped = ch.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\n")
    val js = """
        (function(){
          var el = document.activeElement;
          if (!el || (el.tagName !== 'INPUT' && el.tagName !== 'TEXTAREA' && !el.isContentEditable)) {
            el = document.querySelector('[contenteditable="true"], [role="textbox"], input[type="search"], input[type="text"], input:not([type]), textarea');
            if (el) el.focus();
          }
          if (!el) return;
          if (el.isContentEditable) {
            document.execCommand('insertText', false, '$escaped');
          } else {
            var start = el.selectionStart || el.value.length;
            var end = el.selectionEnd || el.value.length;
            el.value = el.value.slice(0, start) + '$escaped' + el.value.slice(end);
            el.selectionStart = el.selectionEnd = start + '$escaped'.length;
            el.dispatchEvent(new Event('input', { bubbles: true }));
          }
        })();
    """.trimIndent()
    webView.evaluateJavascript(js, null)
}

private fun backspaceWebPageInput(webView: WebView) {
    val js = """
        (function(){
          var el = document.activeElement;
          if (!el) return;
          if (el.isContentEditable) {
            document.execCommand('delete', false, null);
          } else if (el.tagName === 'INPUT' || el.tagName === 'TEXTAREA') {
            var start = el.selectionStart || el.value.length;
            var end = el.selectionEnd || el.value.length;
            if (start !== end) {
              el.value = el.value.slice(0, start) + el.value.slice(end);
              el.selectionStart = el.selectionEnd = start;
            } else if (start > 0) {
              el.value = el.value.slice(0, start - 1) + el.value.slice(end);
              el.selectionStart = el.selectionEnd = start - 1;
            }
            el.dispatchEvent(new Event('input', { bubbles: true }));
          }
        })();
    """.trimIndent()
    webView.evaluateJavascript(js, null)
}

private fun submitWebPageInput(webView: WebView) {
    val js = """
        (function(){
          var el = document.activeElement;
          if (el && el.form) {
            el.form.submit();
          } else if (el) {
            var evtInit = { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true, cancelable: true };
            el.dispatchEvent(new KeyboardEvent('keydown', evtInit));
            el.dispatchEvent(new KeyboardEvent('keypress', evtInit));
            el.dispatchEvent(new KeyboardEvent('keyup', evtInit));
          }
        })();
    """.trimIndent()
    webView.evaluateJavascript(js, null)
}
