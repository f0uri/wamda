package com.wamda.app.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.wamda.app.R

val PlexAr = FontFamily(
    Font(R.font.plex_ar_regular, FontWeight.Normal),
    Font(R.font.plex_ar_medium, FontWeight.Medium),
    Font(R.font.plex_ar_semibold, FontWeight.SemiBold),
    Font(R.font.plex_ar_bold, FontWeight.Bold)
)

object Wamda {
    val Green = Color(0xFF30D158)
    val GreenSoft = Color(0xFF7DF0AE)
    val GreenInk = Color(0xFF0B7A43)
    val Ink = Color(0xFFF5F7F8)
    val InkDim = Color(0x9EF5F7F8)
    val Paper = Color(0xFF0A0C0E)
    val PaperDim = Color(0x8C0A0C0E)
}

private val darkScheme = darkColorScheme(
    primary = Wamda.Green,
    background = Color(0xFF05070A),
    surface = Color(0xFF0B0F12),
    onBackground = Wamda.Ink,
    onSurface = Wamda.Ink
)

private val lightScheme = lightColorScheme(
    primary = Wamda.GreenInk,
    background = Color(0xFFEDF0F3),
    surface = Color(0xFFFFFFFF),
    onBackground = Wamda.Paper,
    onSurface = Wamda.Paper
)

@Composable
fun WamdaTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) darkScheme else lightScheme,
        typography = Typography()
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = PlexAr),
            content = content
        )
    }
}
