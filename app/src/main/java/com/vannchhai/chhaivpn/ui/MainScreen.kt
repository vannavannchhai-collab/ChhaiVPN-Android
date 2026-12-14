package com.vannchhai.chhaivpn.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vannchhai.chhaivpn.model.*
import com.vannchhai.chhaivpn.ui.theme.*

@Composable
fun MainScreen(
    viewModel: VpnViewModel,
    onRequestVpnPermissionAndConnect: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val state by viewModel.connectionState.collectAsState()
    val stats by viewModel.trafficStats.collectAsState()
    val servers by viewModel.servers.collectAsState()
    val selectedId by viewModel.selectedServerId.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val uiMessage by viewModel.uiMessage.collectAsState()
    val lastError by viewModel.lastError.collectAsState()
    val isTestingPing by viewModel.isTestingPing.collectAsState()
    val isUpdatingServers by viewModel.isUpdatingServers.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiMessage, lastError) {
        val msg = uiMessage ?: lastError
        if (msg != null) {
            snackbarHostState.showSnackbar(msg, withDismissAction = true)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CardSurface,
                    contentColor = TextPrimary,
                    actionColor = ElectricCyan,
                    dismissActionContentColor = TextMuted
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = CardSurface,
                contentColor = ElectricCyan
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Shield, contentDescription = null) },
                    label = { Text("ទំព័រដើម", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ElectricCyan,
                        selectedTextColor = ElectricCyan,
                        indicatorColor = ElectricCyan.copy(alpha = 0.14f),
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Dns, contentDescription = null) },
                    label = { Text("ម៉ាស៊ីនមេ", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ElectricCyan,
                        selectedTextColor = ElectricCyan,
                        indicatorColor = ElectricCyan.copy(alpha = 0.14f),
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                    label = { Text("ការកំណត់", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ElectricCyan,
                        selectedTextColor = ElectricCyan,
                        indicatorColor = ElectricCyan.copy(alpha = 0.14f),
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    )
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A1228), ObsidianBg, ObsidianBg)
                    )
                )
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 12 })
                        .togetherWith(fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 12 })
                },
                label = "tabTransition"
            ) { tab ->
                when (tab) {
                    0 -> HomeTab(
                        state = state,
                        stats = stats,
                        activeServer = servers.firstOrNull { it.id == selectedId } ?: servers.firstOrNull(),
                        onPowerClick = {
                            if (state == ConnectionState.DISCONNECTED) {
                                onRequestVpnPermissionAndConnect()
                            } else {
                                viewModel.toggleConnection()
                            }
                        },
                        onOpenServers = { selectedTab = 1 }
                    )
                    1 -> ServersTab(
                        servers = servers,
                        selectedId = selectedId,
                        isTestingPing = isTestingPing,
                        isUpdating = isUpdatingServers,
                        onSelect = { viewModel.selectServer(it) },
                        onDelete = { viewModel.deleteServer(it) },
                        onTestAll = { viewModel.testAllPings() },
                        onRefreshServers = { viewModel.refreshOwnerOrSubServers() },
                        onImportText = { viewModel.importFromText(it) },
                        onImportSub = { viewModel.importSubscription(it) }
                    )
                    else -> SettingsTab(
                        settings = settings,
                        onUpdate = { viewModel.updateSettings(it) }
                    )
                }
            }
        }
    }
}

@Composable
fun HomeTab(
    state: ConnectionState,
    stats: TrafficStats,
    activeServer: ServerProfile?,
    onPowerClick: () -> Unit,
    onOpenServers: () -> Unit
) {
    val isConnected = state == ConnectionState.CONNECTED
    val isConnecting = state == ConnectionState.CONNECTING

    val orbColor by animateColorAsState(
        targetValue = when (state) {
            ConnectionState.CONNECTED -> NeonEmerald
            ConnectionState.CONNECTING -> ElectricCyan
            else -> CyberIndigo
        },
        animationSpec = tween(500),
        label = "orbColor"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "cyberAnim")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isConnecting) 2200 else 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )
    val rippleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rippleProgress"
    )
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )
    val buttonScale by animateFloatAsState(
        targetValue = if (isConnected) 1.05f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "btnScale"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 620.dp
        val isNarrowWidth = maxWidth < 360.dp
        val outerOrbSize = if (isCompactHeight) 196.dp else 242.dp
        val innerOrbSize = if (isCompactHeight) 132.dp else 160.dp
        val iconSize = if (isCompactHeight) 42.dp else 52.dp
        val hPadding = if (isNarrowWidth) 14.dp else 20.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = hPadding, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    Text(
                        text = "ChhaiVPN",
                        color = TextPrimary,
                        fontSize = if (isNarrowWidth) 20.sp else 24.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ប្រព័ន្ធ Xray • VLESS / Reality / CDN",
                        color = TextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = orbColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, orbColor.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(orbColor.copy(alpha = if (isConnected || isConnecting) dotAlpha else 1f))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when (state) {
                                ConnectionState.CONNECTED -> "បានភ្ជាប់"
                                ConnectionState.CONNECTING -> "កំពុងភ្ជាប់..."
                                ConnectionState.DISCONNECTING -> "កំពុងផ្តាច់..."
                                ConnectionState.DISCONNECTED -> "មិនទាន់ភ្ជាប់"
                            },
                            color = orbColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(outerOrbSize)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseRadius = size.minDimension * 0.34f

                    if (isConnected || isConnecting) {
                        for (wave in 0..1) {
                            val p = (rippleProgress + wave * 0.5f) % 1f
                            val r = baseRadius + p * (size.minDimension * 0.16f)
                            drawCircle(
                                color = orbColor.copy(alpha = (1f - p) * 0.38f),
                                radius = r,
                                center = center,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }

                    rotate(orbitAngle, pivot = center) {
                        val arcRadius = baseRadius + 14.dp.toPx()
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.Transparent,
                                    orbColor.copy(alpha = 0.85f),
                                    ElectricCyan.copy(alpha = 0.6f),
                                    Color.Transparent
                                )
                            ),
                            startAngle = 0f,
                            sweepAngle = 220f,
                            useCenter = false,
                            topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                            size = androidx.compose.ui.geometry.Size(arcRadius * 2, arcRadius * 2),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    rotate(-orbitAngle * 1.4f, pivot = center) {
                        val innerR = baseRadius + 6.dp.toPx()
                        drawArc(
                            color = orbColor.copy(alpha = 0.45f),
                            startAngle = 40f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(center.x - innerR, center.y - innerR),
                            size = androidx.compose.ui.geometry.Size(innerR * 2, innerR * 2),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = orbColor.copy(alpha = 0.45f),
                            startAngle = 220f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(center.x - innerR, center.y - innerR),
                            size = androidx.compose.ui.geometry.Size(innerR * 2, innerR * 2),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(innerOrbSize)
                        .scale(buttonScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF1A284D), CardSurface)
                            )
                        )
                        .border(2.5.dp, orbColor, CircleShape)
                        .clickable(onClick = onPowerClick),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = "ភ្ជាប់ VPN",
                            tint = orbColor,
                            modifier = Modifier.size(iconSize)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = when (state) {
                                ConnectionState.CONNECTED -> formatDuration(stats.connectedSeconds)
                                ConnectionState.CONNECTING -> "កំពុងភ្ជាប់..."
                                ConnectionState.DISCONNECTING -> "កំពុងផ្តាច់..."
                                ConnectionState.DISCONNECTED -> "ចុចដើម្បីភ្ជាប់"
                            },
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.ArrowDownward,
                        accentColor = ElectricCyan,
                        label = "ល្បឿនទាញយក",
                        speed = formatSpeed(stats.downloadSpeedBps),
                        total = "សរុប៖ ${formatBytes(stats.totalDownloadBytes)}",
                        history = stats.downloadHistory
                    )
                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.ArrowUpward,
                        accentColor = NeonEmerald,
                        label = "ល្បឿនបង្ហោះ",
                        speed = formatSpeed(stats.uploadSpeedBps),
                        total = "សរុប៖ ${formatBytes(stats.totalUploadBytes)}",
                        history = stats.uploadHistory
                    )
                }

                Spacer(Modifier.height(12.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenServers),
                    color = CardSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeServer?.flag ?: "🌐",
                            fontSize = 26.sp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeServer?.name ?: "ជ្រើសរើសម៉ាស៊ីនមេ",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeServer?.let { "${it.protocol.label} • ${it.network.uppercase()} • ${it.security.uppercase()}" }
                                    ?: "ចុចដើម្បីបន្ថែមម៉ាស៊ីនមេ",
                                color = TextMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    label: String,
    speed: String,
    total: String,
    history: List<Float>
) {
    Surface(
        modifier = modifier,
        color = CardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(label, color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(6.dp))
            Text(speed, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(total, color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            ) {
                val maxVal = (history.maxOrNull() ?: 1f).coerceAtLeast(1024f)
                val stepX = size.width / (history.size - 1).coerceAtLeast(1)
                val path = Path()
                history.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = size.height - ((v / maxVal).coerceIn(0f, 1f) * size.height * 0.85f) - 2f
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = accentColor.copy(alpha = 0.85f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
fun ServersTab(
    servers: List<ServerProfile>,
    selectedId: String,
    isTestingPing: Boolean,
    isUpdating: Boolean,
    onSelect: (String) -> Unit,
    onDelete: (String) -> Unit,
    onTestAll: () -> Unit,
    onRefreshServers: () -> Unit,
    onImportText: (String) -> Unit,
    onImportSub: (String) -> Unit
) {
    var showImportDialog by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ម៉ាស៊ីនមេ (${servers.size})",
                color = TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(
                    onClick = onRefreshServers,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = CardSurface)
                ) {
                    if (isUpdating) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = NeonEmerald)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "ធ្វើបច្ចុប្បន្នភាព", tint = NeonEmerald)
                    }
                }
                FilledTonalIconButton(
                    onClick = onTestAll,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = CardSurface)
                ) {
                    if (isTestingPing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ElectricCyan)
                    } else {
                        Icon(Icons.Rounded.Speed, contentDescription = "តេស្តល្បឿន Ping", tint = ElectricCyan)
                    }
                }
                Button(
                    onClick = { showImportDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("បន្ថែម", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(servers, key = { it.id }) { server ->
                val isSelected = server.id == selectedId
                val cardScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.01f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                    label = "cardScale"
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(cardScale)
                        .clickable { onSelect(server.id) },
                    color = if (isSelected) Color(0xFF132240) else CardSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) ElectricCyan else CardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(server.flag, fontSize = 26.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = server.name,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${server.protocol.label} • ${server.network.uppercase()} • ${server.address}:${server.port}",
                                color = TextMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        server.pingMs?.let { ping ->
                            val pingColor = when {
                                ping < 0 -> CoralError
                                ping < 150 -> NeonEmerald
                                else -> AmberPing
                            }
                            Text(
                                text = if (ping < 0) "ផុតកំណត់" else "${ping}ms",
                                color = pingColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                        IconButton(onClick = { onDelete(server.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "លុប", tint = TextMuted)
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        var inputText by remember { mutableStateOf("") }
        var subUrl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = CardSurface,
            title = {
                Text("បន្ថែមម៉ាស៊ីនមេ (VLESS / VMess / Trojan)", color = TextPrimary)
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedButton(
                        onClick = {
                            val clip = clipboard.getText()?.text.orEmpty()
                            if (clip.isNotBlank()) inputText = clip
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("បិទភ្ជាប់ពី Clipboard")
                    }
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text("តំណ vless:// ឬ vmess:// ឬ trojan://") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subUrl,
                        onValueChange = { subUrl = it },
                        label = { Text("ឬតំណ Subscription (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subUrl.isNotBlank()) onImportSub(subUrl)
                        if (inputText.isNotBlank()) onImportText(inputText)
                        showImportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
                ) {
                    Text("នាំចូល", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("បោះបង់", color = TextMuted)
                }
            }
        )
    }
}

@Composable
fun SettingsTab(
    settings: AppSettings,
    onUpdate: (AppSettings) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "ការកំណត់ប្រព័ន្ធ",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Surface(
            color = CardSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("រំលងបណ្តាញក្នុងស្រុក (Bypass LAN)", color = TextPrimary, fontWeight = FontWeight.Medium)
                        Text("ប្រើអ៊ីនធឺណិតផ្ទាល់សម្រាប់ឧបករណ៍ Wi-Fi ក្នុងស្រុក", color = TextMuted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = settings.routingMode == RoutingMode.BYPASS_LAN,
                        onCheckedChange = {
                            onUpdate(settings.copy(routingMode = if (it) RoutingMode.BYPASS_LAN else RoutingMode.GLOBAL))
                        }
                    )
                }

                HorizontalDivider(color = CardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("បើកដំណើរការ IPv6", color = TextPrimary, fontWeight = FontWeight.Medium)
                        Text("បញ្ជូនចរាចរណ៍ IPv6 ឆ្លងកាត់ VPN", color = TextMuted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = settings.enableIpv6,
                        onCheckedChange = { onUpdate(settings.copy(enableIpv6 = it)) }
                    )
                }

                HorizontalDivider(color = CardBorder)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ម៉ាស៊ីនមេ DNS (កំពុងប្រើ៖ ${settings.dnsServer})", color = TextPrimary, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("1.1.1.1", "8.8.8.8", "9.9.9.9").forEach { dns ->
                            FilterChip(
                                selected = settings.dnsServer == dns,
                                onClick = { onUpdate(settings.copy(dnsServer = dns)) },
                                label = { Text(dns, fontSize = 12.sp, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return String.format("%02d:%02d:%02d", h, m, s)
}

private fun formatSpeed(bps: Long): String {
    return when {
        bps < 1024 -> "$bps B/s"
        bps < 1024 * 1024 -> "${bps / 1024} KB/s"
        else -> String.format("%.1f MB/s", bps / (1024.0 * 1024.0))
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024L * 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}
