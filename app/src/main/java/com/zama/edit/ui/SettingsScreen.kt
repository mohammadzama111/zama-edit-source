package com.zama.edit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.zama.edit.data.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zama.edit.ui.theme.ZamaColors

@Composable
fun SettingsScreen(
    beginner: Boolean,
    onToggleMode: () -> Unit,
    autosave: Boolean,
    onToggleAutosave: () -> Unit,
    darkMode: Boolean = false,
    onToggleDark: () -> Unit = {},
    onBack: () -> Unit,
    exportHeight: Int = 1080,
    onToggleExportHeight: () -> Unit = {}
) {
    FeatureScaffold(title = "Settings", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            Section("Appearance") {
                SettingRow("Dark mode", "Soft white ya dark - dono ek hi design", trailing = { ZamaSwitch(darkMode, onToggleDark) })
            }
            Spacer(Modifier.height(12.dp))
            Section("Mode") {
                SettingRow(
                    title = "Beginner mode",
                    subtitle = "Home screen ki bhasha aasan - editor ke tools dono mode me khule hain",
                    trailing = { ZamaSwitch(beginner, onToggleMode) }
                )
                Text(
                    if (beginner) "Beginner mode on: home screen par aasan shabd (Pehli video banao)."
                    else "Beginner mode off: home screen par seedhe shabd (Naya project).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZamaColors.Muted
                )
            }
            Spacer(Modifier.height(12.dp))
            Section("Editing") {
                SettingRow("Auto-save", "On: har change turant save. Off: editor band karte waqt save", trailing = { ZamaSwitch(autosave, onToggleAutosave) })
                Line()
                SettingRow("Export quality", "Default resolution - tap to change", trailing = {
                    Box(modifier = Modifier.clickable { onToggleExportHeight() }) {
                        ValueChip(if (exportHeight >= 1080) "1080p" else "720p")
                    }
                })
            }

            Spacer(Modifier.height(12.dp))
            UpdateSection()
            Spacer(Modifier.height(12.dp))
            Section("About") {
                SettingRow("Version", "Zama Edit " + com.zama.edit.BuildConfig.VERSION_NAME, trailing = { ValueChip("Free") })
                Line()
                Row(modifier = Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PromiseChip("No ads")
                    PromiseChip("No watermark")
                    PromiseChip("No limit")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Poora offline chalta hai. Tumhari video aur project phone se bahar nahi jaate.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZamaColors.Muted
                )
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun UpdateSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<UpdateChecker.Result?>(null) }
    var busy by remember { mutableStateOf(false) }
    val current = com.zama.edit.BuildConfig.VERSION_CODE
    Section("Update") {
        SettingRow(
            title = "Naya version",
            subtitle = when (val s = state) {
                null -> "Aapke paas " + com.zama.edit.BuildConfig.VERSION_NAME + " hai"
                is UpdateChecker.Result.UpToDate -> "Aap latest par ho"
                is UpdateChecker.Result.Available -> "Naya version " + s.info.versionName + " - " + s.info.notes
                is UpdateChecker.Result.Failed -> "Check nahi ho paya: " + s.message
            },
            trailing = {
                val available = state as? UpdateChecker.Result.Available
                Box(
                    modifier = Modifier.clickable(enabled = !busy) {
                        if (available == null) {
                            busy = true
                            scope.launch {
                                val r = withContext(Dispatchers.IO) { UpdateChecker.check(current) }
                                state = r
                                busy = false
                            }
                        } else {
                            busy = true
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val apk = UpdateChecker.download(context, available.info)
                                        UpdateChecker.install(context, apk)
                                    }.isSuccess
                                }
                                if (!ok) state = UpdateChecker.Result.Failed("download fail")
                                busy = false
                            }
                        }
                    }
                ) {
                    ValueChip(if (busy) "..." else if (available != null) "Install" else "Check")
                }
            }
        )
        Text(
            "Sirf tab check hota hai jab aap Check dabao - background me kuch nahi chalta.",
            style = MaterialTheme.typography.bodyMedium,
            color = ZamaColors.Muted
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ZamaColors.PageAlt)
            .border(1.dp, ZamaColors.Line, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = ZamaColors.Muted)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = ZamaColors.Ink)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = ZamaColors.Muted)
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun ZamaSwitch(checked: Boolean, onChange: () -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = { onChange() },
        colors = SwitchDefaults.colors(
            checkedThumbColor = ZamaColors.AccentInk,
            checkedTrackColor = ZamaColors.Accent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color(0xFFD5D8DE),
            uncheckedBorderColor = ZamaColors.Line
        )
    )
}

@Composable
private fun ValueChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .border(1.dp, ZamaColors.Line, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = ZamaColors.Muted)
    }
}

@Composable
private fun PromiseChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFFE9F8F4))
            .border(1.dp, Color(0xFFC9EDE4), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = Color(0xFF15806B), fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Line() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(ZamaColors.Line))
}
