package com.wamda.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wamda.app.BuildConfig
import com.wamda.app.R
import com.wamda.app.data.Prefs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    dark: Boolean,
    themeMode: String,
    prefs: Prefs,
    onTheme: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ink = if (dark) Wamda.Ink else Wamda.Paper
    val dim = if (dark) Wamda.InkDim else Wamda.PaperDim
    val view = LocalView.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = null
    ) {
        Glass(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = 18.dp),
            CircleShape,
            dark
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(stringResource(R.string.settings), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = ink)
                Spacer(Modifier.height(18.dp))
                Text(stringResource(R.string.theme), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = dim)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeChip(stringResource(R.string.theme_system), themeMode == "system", dark) { onTheme("system") }
                    ThemeChip(stringResource(R.string.theme_dark), themeMode == "dark", dark) { onTheme("dark") }
                    ThemeChip(stringResource(R.string.theme_light), themeMode == "light", dark) { onTheme("light") }
                }
                Spacer(Modifier.height(18.dp))
                ToggleRow(stringResource(R.string.tap_sound), prefs.sound, dark) {
                    prefs.sound = it
                    Feedback.sound = it
                    Feedback.tap(view)
                }
                ToggleRow(stringResource(R.string.haptic), prefs.haptics, dark) {
                    prefs.haptics = it
                    Feedback.haptics = it
                    Feedback.tap(view)
                }
                ToggleRow(stringResource(R.string.boot_reconnect), prefs.bootReconnect, dark) {
                    prefs.bootReconnect = it
                    Feedback.tap(view)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(R.string.version, BuildConfig.VERSION_NAME),
                    fontSize = 10.5.sp,
                    color = dim.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun ThemeChip(label: String, active: Boolean, dark: Boolean, onClick: () -> Unit) {
    val view = LocalView.current
    val ink = if (dark) Wamda.Ink else Wamda.Paper
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (active) Wamda.Green.copy(alpha = 0.18f) else Color.White.copy(alpha = if (dark) 0.07f else 0.5f))
            .border(1.dp, if (active) Wamda.Green.copy(alpha = 0.55f) else Color.White.copy(alpha = if (dark) 0.14f else 0.8f), CircleShape)
            .clickable { Feedback.tap(view); onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = if (active) (if (dark) Wamda.GreenSoft else Wamda.GreenInk) else ink.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, dark: Boolean, onChange: (Boolean) -> Unit) {
    val view = LocalView.current
    val ink = if (dark) Wamda.Ink else Wamda.Paper
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { Feedback.tap(view); onChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = ink, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = { onChange(it) },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Wamda.Green,
                uncheckedThumbColor = Color.White.copy(alpha = 0.9f),
                uncheckedTrackColor = Color.White.copy(alpha = if (dark) 0.18f else 0.55f)
            )
        )
    }
}
