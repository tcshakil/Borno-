package com.example.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardPreferences
import com.example.data.KeyboardTheme
import com.example.ime.engine.BanglaPhoneticEngine
import com.example.ime.engine.KeyAction
import com.example.ime.engine.KeySpec
import com.example.ime.engine.KeyboardLayouts
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class KeyboardSubPanel {
    LETTERS,
    SYMBOLS,
    SYMBOLS_ALT,
    EMOJI,
    CLIPBOARD,
    BROWSER
}

@Composable
fun BornoKeyboardPanel(
    preferences: KeyboardPreferences,
    target: KeyboardTarget,
    showSettingsButton: Boolean,
    applyNavigationBarInsets: Boolean,
    onSaveBookmark: (String, String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onSaveClipboard: (String) -> Unit,
    onDeleteClipboard: (String) -> Unit,
    onLayoutChanged: (KeyboardLayoutMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = preferences.theme
    val haptic = LocalHapticFeedback.current
    var activeLayout by remember(preferences.defaultLayout) { mutableStateOf(preferences.defaultLayout) }
    var subPanel by remember { mutableStateOf(KeyboardSubPanel.LETTERS) }
    var isShifted by remember { mutableStateOf(false) }
    var isCapsLock by remember { mutableStateOf(false) }
    var phoneticBuffer by remember { mutableStateOf("") }
    var browserExpanded by remember { mutableStateOf(false) }
    var previewKeyLabel by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(previewKeyLabel) {
        if (previewKeyLabel != null) {
            delay(140)
            previewKeyLabel = null
        }
    }

    fun triggerHaptic() {
        if (preferences.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun flushPhoneticBuffer() {
        if (phoneticBuffer.isNotEmpty()) {
            target.finishComposingText()
            phoneticBuffer = ""
        }
    }

    fun commitCandidate(candidate: String) {
        triggerHaptic()
        target.commitText("$candidate ")
        phoneticBuffer = ""
    }

    fun handleBackspace() {
        triggerHaptic()
        if (activeLayout == KeyboardLayoutMode.BANGLA_PHONETIC &&
            subPanel == KeyboardSubPanel.LETTERS &&
            phoneticBuffer.isNotEmpty()
        ) {
            phoneticBuffer = phoneticBuffer.dropLast(1)
            if (phoneticBuffer.isEmpty()) {
                target.setComposingText("")
                target.finishComposingText()
            } else {
                target.setComposingText(BanglaPhoneticEngine.transliterate(phoneticBuffer))
            }
        } else {
            target.deleteBackward()
        }
    }

    fun handleKeyTap(key: KeySpec) {
        triggerHaptic()
        when (key.specialAction) {
            KeyAction.SHIFT -> {
                if (isShifted && !isCapsLock) {
                    isCapsLock = true
                } else {
                    isShifted = !isShifted
                    isCapsLock = false
                }
            }
            KeyAction.BACKSPACE -> handleBackspace()
            KeyAction.SYMBOLS -> {
                flushPhoneticBuffer()
                subPanel = KeyboardSubPanel.SYMBOLS
            }
            KeyAction.SYMBOLS_ALT -> {
                flushPhoneticBuffer()
                subPanel = KeyboardSubPanel.SYMBOLS_ALT
            }
            KeyAction.ABC_SWITCH -> {
                subPanel = KeyboardSubPanel.LETTERS
            }
            KeyAction.MODE_SWITCH -> {
                flushPhoneticBuffer()
                val modes = KeyboardLayoutMode.entries
                val next = modes[(modes.indexOf(activeLayout) + 1) % modes.size]
                activeLayout = next
                onLayoutChanged(next)
            }
            KeyAction.SPACE -> {
                if (phoneticBuffer.isNotEmpty()) {
                    val converted = BanglaPhoneticEngine.transliterate(phoneticBuffer)
                    target.commitText("$converted ")
                    phoneticBuffer = ""
                } else {
                    target.commitText(" ")
                }
            }
            KeyAction.ENTER -> {
                if (phoneticBuffer.isNotEmpty()) {
                    val converted = BanglaPhoneticEngine.transliterate(phoneticBuffer)
                    target.commitText(converted)
                    phoneticBuffer = ""
                }
                target.performEnterAction()
            }
            null -> {
                val upperActive = isShifted || isCapsLock
                val textToUse = if (upperActive) key.shiftCommitText else key.commitText
                if (preferences.keyPopup) {
                    previewKeyLabel = if (upperActive) key.shiftPrimary else key.primary
                }

                if (activeLayout == KeyboardLayoutMode.BANGLA_PHONETIC &&
                    subPanel == KeyboardSubPanel.LETTERS &&
                    textToUse.length == 1 &&
                    (textToUse[0].isLetter() || textToUse[0] in listOf(':', '^', '`'))
                ) {
                    phoneticBuffer += textToUse
                    target.setComposingText(BanglaPhoneticEngine.transliterate(phoneticBuffer))
                } else if (activeLayout == KeyboardLayoutMode.BANGLA_PHONETIC &&
                    subPanel == KeyboardSubPanel.LETTERS &&
                    phoneticBuffer.isNotEmpty() &&
                    textToUse == "."
                ) {
                    // "." commits current word + "।"
                    val converted = BanglaPhoneticEngine.transliterate(phoneticBuffer)
                    target.commitText("${converted}।")
                    phoneticBuffer = ""
                } else {
                    flushPhoneticBuffer()
                    target.commitText(textToUse)
                }

                if (isShifted && !isCapsLock) {
                    isShifted = false
                }
            }
        }
    }

    val containerModifier = modifier
        .fillMaxWidth()
        .background(theme.background)
        .let { if (applyNavigationBarInsets) it.navigationBarsPadding() else it }

    if (subPanel == KeyboardSubPanel.BROWSER) {
        val browserHeight = if (browserExpanded) preferences.expandedBrowserHeightDp.dp else 325.dp
        InKeyboardBrowserPanel(
            preferences = preferences,
            theme = theme,
            isExpanded = browserExpanded,
            onToggleExpand = { browserExpanded = !browserExpanded },
            onCloseBrowser = {
                browserExpanded = false
                subPanel = KeyboardSubPanel.LETTERS
            },
            onCommitToHostApp = { text ->
                flushPhoneticBuffer()
                target.commitText(text)
            },
            onSaveBookmark = onSaveBookmark,
            onRemoveBookmark = onRemoveBookmark,
            onSaveClipboard = onSaveClipboard,
            modifier = containerModifier.height(browserHeight)
        )
        return
    }

    val candidates = remember(phoneticBuffer, activeLayout, preferences.clipboardHistory) {
        when (activeLayout) {
            KeyboardLayoutMode.BANGLA_PHONETIC -> BanglaPhoneticEngine.getCandidates(phoneticBuffer)
            KeyboardLayoutMode.BANGLA_NATIONAL -> BanglaPhoneticEngine.DefaultQuickBanglaWords
            KeyboardLayoutMode.ENGLISH_QWERTY -> listOf("Hello", "Thanks", "Okay", "Please", "Sorry")
        }
    }

    Box(modifier = containerModifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        ) {
            // Top Smart Toolbar: Layout Switcher + Browser Option + Emoji + Clipboard + Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(theme.toolbarSurface)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                KeyboardLayoutMode.entries.forEach { mode ->
                    val selected = activeLayout == mode && subPanel == KeyboardSubPanel.LETTERS
                    Surface(
                        onClick = {
                            triggerHaptic()
                            flushPhoneticBuffer()
                            activeLayout = mode
                            subPanel = KeyboardSubPanel.LETTERS
                            isShifted = false
                            isCapsLock = false
                            onLayoutChanged(mode)
                        },
                        color = if (selected) theme.accent else theme.chipSurface,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("toolbar_mode_${mode.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.shortBadge,
                                color = if (selected) theme.onAccent else theme.keyText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Prominent In-Keyboard Browser Button
                Surface(
                    onClick = {
                        triggerHaptic()
                        flushPhoneticBuffer()
                        subPanel = KeyboardSubPanel.BROWSER
                    },
                    color = theme.accent.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(30.dp)
                        .border(1.dp, theme.accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .testTag("toolbar_browser_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = "Open In-Keyboard Browser",
                            tint = theme.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "ব্রাউজার",
                            color = theme.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = {
                        triggerHaptic()
                        flushPhoneticBuffer()
                        subPanel = if (subPanel == KeyboardSubPanel.EMOJI) KeyboardSubPanel.LETTERS else KeyboardSubPanel.EMOJI
                    },
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("toolbar_emoji_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEmotions,
                        contentDescription = "Emoji",
                        tint = if (subPanel == KeyboardSubPanel.EMOJI) theme.accent else theme.keyText,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = {
                        triggerHaptic()
                        flushPhoneticBuffer()
                        subPanel = if (subPanel == KeyboardSubPanel.CLIPBOARD) KeyboardSubPanel.LETTERS else KeyboardSubPanel.CLIPBOARD
                    },
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("toolbar_clipboard_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = "Clipboard",
                        tint = if (subPanel == KeyboardSubPanel.CLIPBOARD) theme.accent else theme.keyText,
                        modifier = Modifier.size(17.dp)
                    )
                }

                if (showSettingsButton) {
                    IconButton(
                        onClick = { target.openAppSettings() },
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("toolbar_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Keyboard Settings",
                            tint = theme.hintText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            when (subPanel) {
                KeyboardSubPanel.EMOJI -> {
                    EmojiDrawerPanel(
                        theme = theme,
                        onEmojiSelected = { emoji ->
                            triggerHaptic()
                            target.commitText(emoji)
                        },
                        onBackspace = { handleBackspace() },
                        onBackToKeys = { subPanel = KeyboardSubPanel.LETTERS }
                    )
                }
                KeyboardSubPanel.CLIPBOARD -> {
                    ClipboardDrawerPanel(
                        items = preferences.clipboardHistory,
                        theme = theme,
                        onPasteItem = { snippet ->
                            triggerHaptic()
                            target.commitText(snippet)
                        },
                        onDeleteItem = onDeleteClipboard,
                        onBackToKeys = { subPanel = KeyboardSubPanel.LETTERS }
                    )
                }
                KeyboardSubPanel.LETTERS,
                KeyboardSubPanel.SYMBOLS,
                KeyboardSubPanel.SYMBOLS_ALT -> {
                    // Suggestion / Candidate Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .background(theme.background)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (activeLayout == KeyboardLayoutMode.BANGLA_PHONETIC && phoneticBuffer.isNotEmpty()) {
                            Surface(
                                color = theme.accent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Text(
                                    text = phoneticBuffer,
                                    color = theme.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        candidates.forEachIndexed { idx, word ->
                            Surface(
                                onClick = { commitCandidate(word) },
                                color = if (idx == 0 && phoneticBuffer.isNotEmpty()) theme.accent.copy(alpha = 0.22f) else theme.chipSurface,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = word,
                                    color = if (idx == 0 && phoneticBuffer.isNotEmpty()) theme.accent else theme.keyText,
                                    fontSize = 13.sp,
                                    fontWeight = if (idx == 0 && phoneticBuffer.isNotEmpty()) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Optional Number Row
                    if (preferences.showNumberRow && subPanel == KeyboardSubPanel.LETTERS) {
                        val nums = if (activeLayout == KeyboardLayoutMode.ENGLISH_QWERTY) {
                            KeyboardLayouts.englishNumberRow
                        } else {
                            KeyboardLayouts.banglaNumberRow
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            nums.forEach { num ->
                                Surface(
                                    onClick = {
                                        triggerHaptic()
                                        flushPhoneticBuffer()
                                        target.commitText(num)
                                    },
                                    color = theme.keySurface.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(7.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = num,
                                            color = theme.keyText,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val rows = when (subPanel) {
                        KeyboardSubPanel.SYMBOLS -> KeyboardLayouts.symbolsPrimaryRows
                        KeyboardSubPanel.SYMBOLS_ALT -> KeyboardLayouts.symbolsAltRows
                        else -> when (activeLayout) {
                            KeyboardLayoutMode.BANGLA_PHONETIC -> KeyboardLayouts.phoneticBanglaRows
                            KeyboardLayoutMode.BANGLA_NATIONAL -> KeyboardLayouts.nationalBanglaRows
                            KeyboardLayoutMode.ENGLISH_QWERTY -> KeyboardLayouts.englishQwertyRows
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        rows.forEachIndexed { rowIdx, rowKeys ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = if (rowIdx == 1 && rowKeys.size == 9) 12.dp else 0.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rowKeys.forEach { key ->
                                    val isBackspace = key.specialAction == KeyAction.BACKSPACE
                                    val isEnter = key.specialAction == KeyAction.ENTER
                                    val isShift = key.specialAction == KeyAction.SHIFT
                                    val isSpace = key.specialAction == KeyAction.SPACE
                                    val isSpecial = key.specialAction != null && !isSpace

                                    val displayLabel = when {
                                        isEnter -> target.enterActionLabel()
                                        isShift && isCapsLock -> "⇪"
                                        (isShifted || isCapsLock) && !isSpecial && !isSpace -> key.shiftPrimary
                                        else -> key.primary
                                    }

                                    val showHint = preferences.showPhoneticHints &&
                                        activeLayout == KeyboardLayoutMode.BANGLA_PHONETIC &&
                                        subPanel == KeyboardSubPanel.LETTERS &&
                                        key.hint.isNotEmpty()

                                    val showNationalShiftHint = activeLayout == KeyboardLayoutMode.BANGLA_NATIONAL &&
                                        subPanel == KeyboardSubPanel.LETTERS &&
                                        !isSpecial && !isSpace &&
                                        key.shiftPrimary.isNotEmpty()

                                    KeyboardKeyCap(
                                        label = displayLabel,
                                        hint = when {
                                            showHint -> key.hint
                                            showNationalShiftHint -> key.shiftPrimary
                                            else -> ""
                                        },
                                        theme = theme,
                                        isSpecial = isSpecial,
                                        isAccent = isEnter || (isShift && (isShifted || isCapsLock)),
                                        isSpace = isSpace,
                                        isBackspace = isBackspace,
                                        modifier = Modifier
                                            .weight(key.weight)
                                            .height(46.dp),
                                        onTap = { handleKeyTap(key) },
                                        onBackspaceRepeat = {
                                            scope.launch { handleBackspace() }
                                        },
                                        onSpaceLongPress = {
                                            if (isSpace) {
                                                triggerHaptic()
                                                target.switchToNextIme()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                KeyboardSubPanel.BROWSER -> Unit
            }
        }

        // Floating Key Preview Popup Bubble
        previewKeyLabel?.let { label ->
            Surface(
                color = theme.accent,
                shape = RoundedCornerShape(12.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 42.dp)
                    .widthIn(min = 48.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = theme.onAccent,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyboardKeyCap(
    label: String,
    hint: String,
    theme: KeyboardTheme,
    isSpecial: Boolean,
    isAccent: Boolean,
    isSpace: Boolean,
    isBackspace: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
    onBackspaceRepeat: () -> Unit,
    onSpaceLongPress: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val keyScope = rememberCoroutineScope()

    val bgColor = when {
        pressed -> theme.keyPressedSurface
        isAccent -> theme.accent
        isSpecial -> theme.specialKeySurface
        else -> theme.keySurface
    }
    val fgColor = if (isAccent && !pressed) theme.onAccent else theme.keyText

    Box(
        modifier = modifier
            .shadow(1.dp, RoundedCornerShape(8.dp))
            .background(bgColor, RoundedCornerShape(8.dp))
            .border(
                width = 0.5.dp,
                color = theme.dividerColor.copy(alpha = 0.7f),
                shape = RoundedCornerShape(8.dp)
            )
            .pointerInput(isBackspace, isSpace) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        var repeatJob: kotlinx.coroutines.Job? = null
                        if (isBackspace) {
                            repeatJob = keyScope.launch {
                                delay(380)
                                while (true) {
                                    onBackspaceRepeat()
                                    delay(65)
                                }
                            }
                        }
                        tryAwaitRelease()
                        repeatJob?.cancel()
                        pressed = false
                    },
                    onLongPress = {
                        if (isSpace) {
                            onSpaceLongPress()
                        }
                    },
                    onTap = { onTap() }
                )
            }
            .padding(horizontal = 3.dp, vertical = 2.dp)
    ) {
        if (hint.isNotEmpty()) {
            Text(
                text = hint,
                color = theme.hintText,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 2.dp, top = 1.dp)
            )
        }

        if (isSpace) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = theme.hintText,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "  $label",
                    color = theme.hintText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        } else {
            Text(
                text = label,
                color = fgColor,
                fontSize = if (isSpecial) 13.sp else 18.sp,
                fontWeight = if (isSpecial) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}
