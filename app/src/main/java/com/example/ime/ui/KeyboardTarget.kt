package com.example.ime.ui

import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection

/**
 * Abstraction over Android's InputConnection (inside BornoInputMethodService)
 * and the in-app Compose sandbox editor (inside MainActivity).
 */
interface KeyboardTarget {
    fun setComposingText(text: String)
    fun commitText(text: String)
    fun finishComposingText()
    fun deleteBackward()
    fun performEnterAction()
    fun enterActionLabel(): String
    fun openAppSettings()
    fun switchToNextIme()
}

class ImeKeyboardTarget(
    private val inputConnectionProvider: () -> InputConnection?,
    private val editorInfoProvider: () -> EditorInfo?,
    private val onOpenSettings: () -> Unit,
    private val onSwitchIme: () -> Unit
) : KeyboardTarget {

    override fun setComposingText(text: String) {
        inputConnectionProvider()?.setComposingText(text, 1)
    }

    override fun commitText(text: String) {
        inputConnectionProvider()?.commitText(text, 1)
    }

    override fun finishComposingText() {
        inputConnectionProvider()?.finishComposingText()
    }

    override fun deleteBackward() {
        val ic = inputConnectionProvider() ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
    }

    override fun performEnterAction() {
        val ic = inputConnectionProvider() ?: return
        val info = editorInfoProvider()
        val imeAction = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val multiLine = (info?.inputType ?: 0) and android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0
        if (!multiLine && imeAction != EditorInfo.IME_ACTION_NONE && imeAction != EditorInfo.IME_ACTION_UNSPECIFIED) {
            if (!ic.performEditorAction(imeAction)) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        } else {
            ic.commitText("\n", 1)
        }
    }

    override fun enterActionLabel(): String {
        val info = editorInfoProvider()
        val imeAction = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        return when (imeAction) {
            EditorInfo.IME_ACTION_SEARCH -> "সার্চ"
            EditorInfo.IME_ACTION_SEND -> "পাঠান"
            EditorInfo.IME_ACTION_GO -> "যান"
            EditorInfo.IME_ACTION_NEXT -> "পরবর্তী"
            EditorInfo.IME_ACTION_DONE -> "সম্পন্ন"
            else -> "↵"
        }
    }

    override fun openAppSettings() = onOpenSettings()

    override fun switchToNextIme() = onSwitchIme()
}
