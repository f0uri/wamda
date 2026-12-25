package com.wamda.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wamda.app.R
import com.wamda.app.data.Prefs
import com.wamda.app.data.Resolvers
import com.wamda.app.dns.VpnState
import java.io.File

@Composable
fun WamdaApp(
    prefs: Prefs,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit,
    onInstall: (File) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { HomeState(context, prefs, scope) }
    val connected by VpnState.connected.collectAsState()
    var themeMode by remember { mutableStateOf(prefs.theme) }
    var settingsOpen by remember { mutableStateOf(false) }
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    LaunchedEffect(Unit) {
        Feedback.sound = prefs.sound
        Feedback.haptics = prefs.haptics
        state.onInstall = onInstall
        state.start()
    }
    LaunchedEffect(connected) { state.onConnectedChanged(connected) }

    WamdaTheme(dark) {
        Box(Modifier.fillMaxSize()) {
            Wash(dark)
            HomeContent(state, connected, dark, onConnect, onDisconnect) { settingsOpen = true }
            if (settingsOpen) {
                SettingsSheet(
                    dark = dark,
                    themeMode = themeMode,
                    prefs = prefs,
                    onTheme = { themeMode = it; prefs.theme = it },
                    onDismiss = { settingsOpen = false }
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeState,
    connected: Boolean,
    dark: Boolean,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit,
    onSettings: () -> Unit
) {
    val ink = if (dark) Wamda.Ink else Wamda.Paper
    val dim = if (dark) Wamda.InkDim else Wamda.PaperDim

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Header(ink, dark, onSettings)
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            StatePill(connected, dark)
        }
        Spacer(Modifier.height(18.dp))
        ConnectButton(connected, dark) {
            if (connected) onDisconnect() else onConnect(state.selectedId)
        }
        Spacer(Modifier.height(15.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            UnderLine(state, connected, dim)
        }
        Spacer(Modifier.height(30.dp))
        CompareCard(state, dim, dark)
        Spacer(Modifier.height(26.dp))
        SectionRow(dim, onRemeasure = { state.remeasure() })
        Spacer(Modifier.height(12.dp))
        ResolverList(state, dark)
        val update = state.update
        if (update != null) {
            Spacer(Modifier.height(16.dp))
            UpdateCard(state, dark)
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun Header(ink: Color, dark: Boolean, onSettings: () -> Unit) {
    val view = LocalView.current
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.White.copy(alpha = if (dark) 0.92f else 1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_bolt),
                    contentDescription = null,
                    tint = Color(0xFF0A0C0E),
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.width(9.dp))
            Text(stringResource(R.string.app_name), fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = ink)
        }
        Glass(
            modifier = Modifier
                .size(34.dp)
                .clickable { Feedback.tap(view); onSettings() },
            shape = CircleShape,
            dark = dark
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_gear),
                    contentDescription = stringResource(R.string.settings),
                    tint = ink.copy(alpha = 0.9f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StatePill(connected: Boolean, dark: Boolean) {
    val label = stringResource(if (connected) R.string.state_on else R.string.state_off)
    val color = when {
        connected && dark -> Wamda.GreenSoft
        connected -> Wamda.GreenInk
        dark -> Wamda.Ink.copy(alpha = 0.72f)
        else -> Wamda.Paper.copy(alpha = 0.55f)
    }
    Glass(Modifier.height(28.dp), CircleShape, dark) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (connected) Wamda.Green else color.copy(alpha = 0.6f))
            )
            Spacer(Modifier.width(7.dp))
            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = color)
        }
    }
}

@Composable
private fun ConnectButton(connected: Boolean, dark: Boolean, onClick: () -> Unit) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "press")
    val shape = CircleShape

    val fill = if (connected) {
        Brush.verticalGradient(listOf(Color(0xFF6EF5A5), Color(0xFF30D158), Color(0xFF1AA54E)))
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (dark) 0.17f else 0.92f),
                Color.White.copy(alpha = if (dark) 0.06f else 0.62f)
            )
        )
    }
    val label = if (connected) Wamda.Ink else if (dark) Wamda.Ink else Wamda.Paper
    val line = if (connected) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = if (dark) 0.18f else 0.9f)

    Box(
        Modifier
            .fillMaxWidth()
            .height(104.dp)
            .scale(scale)
            .shadow(
                elevation = if (connected) 22.dp else 10.dp,
                shape = shape,
                ambientColor = if (connected) Wamda.Green.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.3f),
                spotColor = if (connected) Wamda.Green.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.4f)
            )
            .clip(shape)
            .background(fill)
            .border(1.dp, line, shape)
            .clickable(interactionSource = interaction, indication = null) {
                Feedback.tap(view)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_power),
                contentDescription = null,
                tint = label,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(if (connected) R.string.action_disconnect else R.string.action_connect),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = label
            )
        }
    }
}

@Composable
private fun UnderLine(state: HomeState, connected: Boolean, dim: Color) {
    val name = when {
        connected -> state.selected.name
        state.systemLabel != null -> state.systemLabel!!
        else -> stringResource(R.string.network)
    }
    val ms = if (connected) state.dnsAfter else state.systemDnsMs
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = dim)
        Text("  ·  ", fontSize = 12.sp, color = dim.copy(alpha = 0.6f))
        Text(
            text = if (ms == null) "—" else "$ms ms",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = dim.copy(alpha = 1f)
        )
    }
}

@Composable
private fun CompareCard(state: HomeState, dim: Color, dark: Boolean) {
    Glass(Modifier.fillMaxWidth().height(104.dp), RoundedCornerShape(30.dp), dark) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Text(
                text = stringResource(R.string.site_start),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = dim.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                NumberCell(stringResource(R.string.before), state.siteBefore, dim, false)
                Box(
                    Modifier
                        .width(1.dp)
                        .height(40.dp)
                        .background(dim.copy(alpha = 0.25f))
                )
                NumberCell(stringResource(R.string.after), state.siteAfter, dim, true)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NumberCell(label: String, value: Long?, dim: Color, accent: Boolean) {
    Column(
        Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = dim.copy(alpha = 0.8f))
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = if (value == null) "—" else value.toString(),
                fontSize = if (value == null) 20.sp else 27.sp,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    value == null -> dim
                    accent -> Wamda.GreenSoft
                    else -> dim.copy(alpha = 1f)
                }
            )
            if (value != null) {
                Spacer(Modifier.width(4.dp))
                Text("ms", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = dim.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
private fun SectionRow(dim: Color, onRemeasure: () -> Unit) {
    val view = LocalView.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            stringResource(R.string.resolvers),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = dim
        )
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .clickable { Feedback.tap(view); onRemeasure() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_refresh),
                contentDescription = stringResource(R.string.retry),
                tint = dim,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun ResolverList(state: HomeState, dark: Boolean) {
    val view = LocalView.current
    Glass(Modifier.fillMaxWidth(), RoundedCornerShape(32.dp), dark) {
        Column(Modifier.fillMaxWidth()) {
            Resolvers.all.forEachIndexed { index, resolver ->
                if (index > 0) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .height(1.dp)
                            .background(if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f))
                    )
                }
                val selected = resolver.id == state.selectedId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable { Feedback.tap(view); state.pick(resolver.id) }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                resolver.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (dark) Wamda.Ink else Wamda.Paper
                            )
                            if (resolver.id == state.fastestId) {
                                Spacer(Modifier.width(7.dp))
                                FastestBadge(dark)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            resolver.ipv4,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = (if (dark) Wamda.Ink else Wamda.Paper).copy(alpha = 0.45f)
                        )
                    }
                    val ms = state.latencies[resolver.id]
                    Text(
                        text = if (ms == null) "—" else "$ms ms",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = (if (dark) Wamda.Ink else Wamda.Paper).copy(alpha = 0.9f)
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (selected) Wamda.Green else Color.Transparent)
                            .border(
                                1.4.dp,
                                if (selected) Wamda.Green else (if (dark) Color.White else Color.Black).copy(alpha = 0.28f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = Color(0xFF04150B),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FastestBadge(dark: Boolean) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(Wamda.Green.copy(alpha = if (dark) 0.14f else 0.12f))
            .border(1.dp, Wamda.Green.copy(alpha = 0.30f), CircleShape)
            .padding(horizontal = 7.dp, vertical = 1.dp)
    ) {
        Text(
            stringResource(R.string.fastest),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (dark) Wamda.GreenSoft else Wamda.GreenInk
        )
    }
}

@Composable
private fun UpdateCard(state: HomeState, dark: Boolean) {
    val view = LocalView.current
    Glass(Modifier.fillMaxWidth(), RoundedCornerShape(24.dp), dark) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.update_available),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (dark) Wamda.Ink else Wamda.Paper,
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(Wamda.Green)
                    .clickable { Feedback.tap(view); state.downloadUpdate() }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    if (state.updateBusy) "${state.updateProgress}%" else stringResource(R.string.download),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF04150B)
                )
            }
        }
    }
}
