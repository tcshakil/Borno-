package com.example.ui

import android.app.Application
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardPreferences
import com.example.data.KeyboardTheme
import com.example.data.PreferencesRepository
import com.example.data.SearchEngine
import com.example.ime.BornoInputMethodService
import com.example.ime.ui.KeyboardTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ImeStatus(
    val isEnabled: Boolean = false,
    val isSelected: Boolean = false
)

data class SandboxState(
    val committedText: String = "",
    val composingText: String = "",
    val lastActionNote: String = ""
)

class BornoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PreferencesRepository(application.applicationContext)

    val preferences: StateFlow<KeyboardPreferences> = repository.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KeyboardPreferences()
    )

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _sandboxState = MutableStateFlow(SandboxState())
    val sandboxState: StateFlow<SandboxState> = _sandboxState.asStateFlow()

    init {
        viewModelScope.launch { repository.ensureGeminiBookmark() }
        refreshImeStatus()
    }

    fun refreshImeStatus() {
        val ctx = getApplication<Application>().applicationContext
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val serviceClass = BornoInputMethodService::class.java.name
        val pkgName = ctx.packageName

        val enabled = imm?.enabledInputMethodList?.any {
            it.packageName == pkgName && it.serviceName == serviceClass
        } == true

        val defaultIme = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
        val selected = defaultIme.contains(pkgName) && defaultIme.contains("BornoInputMethodService")

        _imeStatus.value = ImeStatus(isEnabled = enabled, isSelected = selected)
    }

    fun setTheme(theme: KeyboardTheme) = viewModelScope.launch { repository.setTheme(theme) }
    fun setDefaultLayout(layout: KeyboardLayoutMode) = viewModelScope.launch { repository.setDefaultLayout(layout) }
    fun setShowNumberRow(enabled: Boolean) = viewModelScope.launch { repository.setShowNumberRow(enabled) }
    fun setHapticFeedback(enabled: Boolean) = viewModelScope.launch { repository.setHapticFeedback(enabled) }
    fun setKeyPopup(enabled: Boolean) = viewModelScope.launch { repository.setKeyPopup(enabled) }
    fun setShowPhoneticHints(enabled: Boolean) = viewModelScope.launch { repository.setShowPhoneticHints(enabled) }
    fun setSearchEngine(engine: SearchEngine) = viewModelScope.launch { repository.setSearchEngine(engine) }
    fun setBrowserHeightDp(heightDp: Int) = viewModelScope.launch { repository.setBrowserHeightDp(heightDp) }
    fun addBookmark(title: String, url: String) = viewModelScope.launch { repository.addBookmark(title, url) }
    fun removeBookmark(id: String) = viewModelScope.launch { repository.removeBookmark(id) }
    fun addClipboardItem(text: String) = viewModelScope.launch { repository.addClipboardItem(text) }
    fun removeClipboardItem(text: String) = viewModelScope.launch { repository.removeClipboardItem(text) }

    fun clearSandbox() {
        _sandboxState.value = SandboxState()
    }

    fun updateSandboxCommitted(text: String) {
        _sandboxState.update { it.copy(committedText = text, composingText = "") }
    }

    fun createSandboxTarget(
        onOpenSettingsTab: () -> Unit,
        onShowPicker: () -> Unit
    ): KeyboardTarget = object : KeyboardTarget {
        override fun setComposingText(text: String) {
            _sandboxState.update { it.copy(composingText = text, lastActionNote = "") }
        }

        override fun commitText(text: String) {
            _sandboxState.update { state ->
                state.copy(
                    committedText = state.committedText + text,
                    composingText = "",
                    lastActionNote = ""
                )
            }
        }

        override fun finishComposingText() {
            _sandboxState.update { state ->
                if (state.composingText.isEmpty()) state
                else state.copy(
                    committedText = state.committedText + state.composingText,
                    composingText = ""
                )
            }
        }

        override fun deleteBackward() {
            _sandboxState.update { state ->
                if (state.composingText.isNotEmpty()) {
                    state.copy(composingText = state.composingText.dropLast(1))
                } else if (state.committedText.isNotEmpty()) {
                    state.copy(committedText = state.committedText.dropLast(1))
                } else {
                    state
                }
            }
        }

        override fun performEnterAction() {
            _sandboxState.update { state ->
                state.copy(
                    committedText = state.committedText + state.composingText + "\n",
                    composingText = "",
                    lastActionNote = "Enter pressed"
                )
            }
        }

        override fun enterActionLabel(): String = "↵"

        override fun openAppSettings() = onOpenSettingsTab()

        override fun switchToNextIme() = onShowPicker()
    }
}
