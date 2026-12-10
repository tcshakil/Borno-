package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardPreferences
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    preferences: KeyboardPreferences,
    onSelectDefaultLayout: (KeyboardLayoutMode) -> Unit,
    onToggleNumberRow: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onToggleKeyPopup: (Boolean) -> Unit,
    onTogglePhoneticHints: (Boolean) -> Unit,
    onBrowserHeightChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium
            )

            // Default Layout Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Default Keyboard Layout",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KeyboardLayoutMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.defaultLayout == mode,
                                onClick = { onSelectDefaultLayout(mode) },
                                label = { Text("${mode.labelBn} (${mode.labelEn})", fontSize = 11.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("default_layout_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Typing & Browser Preferences Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SettingToggleRow(
                        title = stringResource(R.string.setting_number_row),
                        subtitle = stringResource(R.string.setting_number_row_desc),
                        checked = preferences.showNumberRow,
                        testTag = "switch_number_row",
                        onCheckedChange = onToggleNumberRow
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingToggleRow(
                        title = stringResource(R.string.setting_haptic),
                        subtitle = stringResource(R.string.setting_haptic_desc),
                        checked = preferences.hapticFeedback,
                        testTag = "switch_haptic",
                        onCheckedChange = onToggleHaptic
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingToggleRow(
                        title = stringResource(R.string.setting_key_popup),
                        subtitle = stringResource(R.string.setting_key_popup_desc),
                        checked = preferences.keyPopup,
                        testTag = "switch_key_popup",
                        onCheckedChange = onToggleKeyPopup
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingToggleRow(
                        title = stringResource(R.string.setting_phonetic_hints),
                        subtitle = stringResource(R.string.setting_phonetic_hints_desc),
                        checked = preferences.showPhoneticHints,
                        testTag = "switch_phonetic_hints",
                        onCheckedChange = onTogglePhoneticHints
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.setting_browser_height),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${preferences.expandedBrowserHeightDp} dp",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = preferences.expandedBrowserHeightDp.toFloat(),
                            onValueChange = { onBrowserHeightChange(it.roundToInt()) },
                            valueRange = 340f..560f,
                            modifier = Modifier.testTag("slider_browser_height")
                        )
                    }
                }
            }

            // Avro Phonetic Cheat Sheet
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "অভ্র ফনেটিক গাইড (Phonetic Quick Guide)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    val guideRows = listOf(
                        "a = আ/া" to "o = অ, O = ও/ো",
                        "i / I = ই/ঈ" to "u / U = উ/ঊ",
                        "k, kh, g, gh" to "ক, খ, গ, ঘ",
                        "Ng = ঙ, NG = ঞ" to "ng = ং (bangla → বাংলা)",
                        "kSh = ক্ষ, jNG = জ্ঞ" to "rri = ঋ/ৃ, ^ = ঁ",
                        ". = । (dari)" to ".. = ., $ = ৳"
                    )
                    guideRows.forEach { (left, right) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(left, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text(right, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
