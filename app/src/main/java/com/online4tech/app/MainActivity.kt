package com.online4tech.app

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.online4tech.app.data.BoxConfig
import com.online4tech.app.data.PrefsStore
import com.online4tech.app.data.SavedCommand
import com.online4tech.app.data.TelnetSettings
import com.online4tech.app.network.BoxApiClient
import com.online4tech.app.network.ConnStatus
import com.online4tech.app.network.TelnetClient
import com.online4tech.app.service.KeepAliveService
import com.online4tech.app.ui.AboutScreen
import com.online4tech.app.ui.AccentYellow
import com.online4tech.app.ui.AppAccent
import com.online4tech.app.ui.ChannelsScreen
import com.online4tech.app.ui.DropdownField
import com.online4tech.app.ui.GreenOk
import com.online4tech.app.ui.IpkCreatorScreen
import com.online4tech.app.ui.LocalPalette
import com.online4tech.app.ui.Online4TechTheme
import com.online4tech.app.ui.RedErr
import com.online4tech.app.ui.RedRec
import com.online4tech.app.ui.SectionHeader
import com.online4tech.app.ui.ServerForm
import com.online4tech.app.ui.ServerLogo
import com.online4tech.app.ui.SignalBars
import com.online4tech.app.ui.StarsBackground
import com.online4tech.app.ui.TelnetSettingsScreen
import com.online4tech.app.ui.ToolTile
import com.online4tech.app.ui.VideoRecScreen
import com.online4tech.app.ui.WebTabScreen
import com.online4tech.app.ui.highlightTerminalLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppScreen { TERMINAL, CHANNELS, WEB, VIDEOREC, IPK, ABOUT, TELNET_SETTINGS }

class MainActivity : ComponentActivity() {
    private var sharedTextState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleShareIntent(intent)
        val store = PrefsStore(this)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MainScreen(store, sharedTextState)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!text.isNullOrBlank()) {
                sharedTextState.value = text.trim()
            }
        }
    }
}

fun parseAccent(name: String): AppAccent = when (name) {
    "Cyan" -> AppAccent.CYAN
    "Green" -> AppAccent.GREEN
    else -> AppAccent.YELLOW
}

@Composable
fun MainScreen(store: PrefsStore, sharedTextState: androidx.compose.runtime.MutableState<String?>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var servers by remember { mutableStateOf(store.loadServers()) }
    var active by remember { mutableStateOf(store.activeServer()) }
    var commands by remember { mutableStateOf(store.loadCommands()) }
    var settings by remember { mutableStateOf(store.loadTelnetSettings()) }
    var screen by remember { mutableStateOf(AppScreen.TERMINAL) }
    var tabKeysOn by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var showToolsGrid by remember { mutableStateOf(false) }
    var showAddServer by remember { mutableStateOf(false) }
    var serverToEdit by remember { mutableStateOf<BoxConfig?>(null) }
    var showSavedDialog by remember { mutableStateOf(false) }
    var showAddCommandDialog by remember { mutableStateOf(false) }
    var showServerMenu by remember { mutableStateOf(false) }
    var shotBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var shotUri by remember { mutableStateOf<Uri?>(null) }

    val status by TelnetClient.status.collectAsState()
    val isConnected = status == ConnStatus.ONLINE

    fun refreshServers(newActive: BoxConfig? = null) {
        servers = store.loadServers()
        active = newActive ?: store.activeServer()
    }

    fun toggleConnection() {
        if (isConnected) {
            TelnetClient.disconnect()
            context.stopService(Intent(context, KeepAliveService::class.java))
        } else {
            TelnetClient.connect(active)
            val svc = Intent(context, KeepAliveService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(svc)
            } else {
                context.startService(svc)
            }
        }
    }

    fun switchServer(cfg: BoxConfig) {
        if (cfg.id == active.id) return
        if (isConnected) {
            TelnetClient.disconnect()
            context.stopService(Intent(context, KeepAliveService::class.java))
        }
        store.saveActiveServerId(cfg.id)
        active = cfg
    }

    fun removeActiveServer() {
        if (servers.size <= 1) {
            Toast.makeText(context, "لا يمكن حذف الرسيفر الوحيد", Toast.LENGTH_SHORT).show()
            return
        }
        if (isConnected) {
            TelnetClient.disconnect()
            context.stopService(Intent(context, KeepAliveService::class.java))
        }
        val remaining = servers.filter { it.id != active.id }
        store.saveServers(remaining)
        store.saveActiveServerId(remaining.first().id)
        refreshServers(remaining.first())
        screen = AppScreen.TERMINAL
        Toast.makeText(context, "تم حذف الرسيفر", Toast.LENGTH_SHORT).show()
    }

    fun openYouTube() {
        try {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.youtube.com/results?search_query=Online4Tech")
                )
            )
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر فتح يوتيوب", Toast.LENGTH_SHORT).show()
        }
    }

    fun takeScreenshot() {
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                try {
                    BoxApiClient.grabScreenshot(active, settings.grabMode)
                } catch (_: Exception) {
                    null
                }
            }
            if (bytes == null || bytes.size < 100) {
                Toast.makeText(context, "تعذر التقاط الصورة — تأكد أن OpenWebif يعمل على الرسيفر", Toast.LENGTH_LONG).show()
                return@launch
            }
            val name = "Shot_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
            val uri = withContext(Dispatchers.IO) { saveScreenshotToGallery(context, bytes, name) }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            shotBitmap = bmp
            shotUri = uri
            Toast.makeText(context, "تم حفظ اللقطة في المعرض", Toast.LENGTH_SHORT).show()
        }
    }

    fun navigateTo(s: AppScreen) {
        screen = s
        scope.launch { drawerState.close() }
        showToolsGrid = false
    }

    Online4TechTheme(dark = settings.darkMode, accent = parseAccent(settings.accent)) {
        val p = LocalPalette.current

        BackHandler(enabled = screen != AppScreen.TERMINAL) {
            screen = AppScreen.TERMINAL
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = p.background,
                    modifier = Modifier.fillMaxWidth(0.85f)
                ) {
                    DrawerContent(
                        servers = servers,
                        active = active,
                        isConnected = isConnected,
                        onSwitchServer = { cfg -> switchServer(cfg); scope.launch { drawerState.close() } },
                        onAddServer = { showAddServer = true; scope.launch { drawerState.close() } },
                        onEditServer = { cfg -> serverToEdit = cfg; scope.launch { drawerState.close() } },
                        onConnect = { toggleConnection(); scope.launch { drawerState.close() } },
                        onChannels = { navigateTo(AppScreen.CHANNELS) },
                        onTelnetSettings = { navigateTo(AppScreen.TELNET_SETTINGS) },
                        onSaved = { showSavedDialog = true; scope.launch { drawerState.close() } },
                        onScreenshot = { scope.launch { drawerState.close() }; takeScreenshot() },
                        onYouTube = { scope.launch { drawerState.close() }; openYouTube() },
                        onIpk = { navigateTo(AppScreen.IPK) },
                        onAbout = { navigateTo(AppScreen.ABOUT) }
                    )
                }
            }
        ) {
            Column(modifier = Modifier.fillMaxSize().background(p.background)) {
                if (screen != AppScreen.VIDEOREC) {
                    // Header bar (server + add + settings)
                    HeaderBar(
                        active = active,
                        servers = servers,
                        showServerMenu = showServerMenu,
                        onShowServerMenu = { showServerMenu = true },
                        onDismissServerMenu = { showServerMenu = false },
                        onSwitchServer = { switchServer(it); showServerMenu = false },
                        onAddServer = { showAddServer = true; showServerMenu = false },
                        onLogoClick = { scope.launch { drawerState.open() } },
                        onSettings = { navigateTo(AppScreen.TELNET_SETTINGS) }
                    )
                    // Status bar
                    StatusBar(status = status, onToggle = { toggleConnection() })
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (screen) {
                        AppScreen.TERMINAL -> TerminalScreen(
                            store = store,
                            active = active,
                            commands = commands,
                            settings = settings,
                            tabKeysOn = tabKeysOn,
                            onTabKeysToggle = { tabKeysOn = !tabKeysOn },
                            onOpenToolsGrid = { showToolsGrid = true },
                            onSaveCommands = { commands = it; store.saveCommands(it) },
                            onShowAddCommand = { showAddCommandDialog = true },
                            sharedTextState = sharedTextState
                        )
                        AppScreen.CHANNELS -> SubScreen("قائمة القنوات", { screen = AppScreen.TERMINAL }) {
                            ChannelsScreen(active)
                        }
                        AppScreen.WEB -> SubScreen("Panel 2020 / OpenWebif", { screen = AppScreen.TERMINAL }) {
                            WebTabScreen(active)
                        }
                        AppScreen.VIDEOREC -> VideoRecScreen(
                            config = active,
                            onBack = { screen = AppScreen.TERMINAL },
                            onOpenSettings = { screen = AppScreen.TELNET_SETTINGS }
                        )
                        AppScreen.IPK -> IpkCreatorScreen(onBack = { screen = AppScreen.TERMINAL })
                        AppScreen.ABOUT -> AboutScreen(onBack = { screen = AppScreen.TERMINAL })
                        AppScreen.TELNET_SETTINGS -> TelnetSettingsScreen(
                            settings = settings,
                            serverName = active.name,
                            onSave = {
                                settings = it
                                store.saveTelnetSettings(it)
                                Toast.makeText(context, "تم حفظ الإعدادات", Toast.LENGTH_SHORT).show()
                                screen = AppScreen.TERMINAL
                            },
                            onCancel = { screen = AppScreen.TERMINAL },
                            onRemoveServer = { removeActiveServer() }
                        )
                    }
                }
            }
        }

        // ---------- Tools grid overlay ----------
        if (showToolsGrid) {
            ToolsGridDialog(
                isConnected = isConnected,
                tabKeysOn = tabKeysOn,
                onDismiss = { showToolsGrid = false },
                onConnect = { toggleConnection(); showToolsGrid = false },
                onSaved = { showSavedDialog = true; showToolsGrid = false },
                onScreenshot = { showToolsGrid = false; takeScreenshot() },
                onCtrlC = { TelnetClient.sendCtrlC(); showToolsGrid = false },
                onCtrlD = { TelnetClient.sendCtrlD(); showToolsGrid = false },
                onCtrlCaret = { TelnetClient.sendCtrlCaret(); showToolsGrid = false },
                onTabKeys = { tabKeysOn = !tabKeysOn; showToolsGrid = false },
                onAbout = { navigateTo(AppScreen.ABOUT) },
                onAddServer = { showAddServer = true; showToolsGrid = false },
                onChannels = { navigateTo(AppScreen.CHANNELS) },
                onTelnetSettings = { navigateTo(AppScreen.TELNET_SETTINGS) },
                onYouTube = { showToolsGrid = false; openYouTube() },
                onIpk = { navigateTo(AppScreen.IPK) },
                onVideoRec = { navigateTo(AppScreen.VIDEOREC) }
            )
        }

        // ---------- Add server dialog ----------
        if (showAddServer) {
            AlertDialog(
                onDismissRequest = { showAddServer = false },
                containerColor = LocalPalette.current.surface,
                title = { Text("إضافة رسيفر", color = LocalPalette.current.text) },
                text = {
                    ServerForm(
                        initial = BoxConfig(),
                        onSave = { cfg ->
                            val list = servers + cfg
                            store.saveServers(list)
                            store.saveActiveServerId(cfg.id)
                            refreshServers(cfg)
                            showAddServer = false
                            Toast.makeText(context, "تمت إضافة ${cfg.name}", Toast.LENGTH_SHORT).show()
                        },
                        onCancel = { showAddServer = false }
                    )
                },
                confirmButton = {},
                dismissButton = {}
            )
        }

        // ---------- Edit server dialog ----------
        serverToEdit?.let { cfg ->
            AlertDialog(
                onDismissRequest = { serverToEdit = null },
                containerColor = LocalPalette.current.surface,
                title = { Text("تعديل الرسيفر", color = LocalPalette.current.text) },
                text = {
                    ServerForm(
                        initial = cfg,
                        onSave = { updated ->
                            store.saveConfig(updated)
                            refreshServers(updated)
                            serverToEdit = null
                            Toast.makeText(context, "تم حفظ التعديلات", Toast.LENGTH_SHORT).show()
                        },
                        onCancel = { serverToEdit = null }
                    )
                },
                confirmButton = {},
                dismissButton = {}
            )
        }

        // ---------- Saved commands dialog ----------
        if (showSavedDialog) {
            SavedCommandsDialog(
                commands = commands,
                onSend = { TelnetClient.sendCommand(it.command); showSavedDialog = false },
                onDelete = { item ->
                    val updated = commands - item
                    commands = updated
                    store.saveCommands(updated)
                },
                onAdd = { showSavedDialog = false; showAddCommandDialog = true },
                onDismiss = { showSavedDialog = false }
            )
        }

        // ---------- Add command dialog ----------
        if (showAddCommandDialog) {
            AddCommandDialog(
                onSave = { title, cmd ->
                    commands = commands + SavedCommand(title, cmd)
                    store.saveCommands(commands)
                    showAddCommandDialog = false
                },
                onDismiss = { showAddCommandDialog = false }
            )
        }

        // ---------- Screenshot viewer ----------
        shotBitmap?.let { bmp ->
            AlertDialog(
                onDismissRequest = { shotBitmap = null; shotUri = null },
                containerColor = LocalPalette.current.surface,
                title = { Text("لقطة شاشة", color = LocalPalette.current.text) },
                text = {
                    androidx.compose.foundation.Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "لقطة شاشة الرسيفر",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        shotUri?.let { uri ->
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/jpeg"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "مشاركة اللقطة"))
                        }
                    }) {
                        Text("مشاركة", color = LocalPalette.current.accent)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { shotBitmap = null; shotUri = null }) {
                        Text("إغلاق", color = LocalPalette.current.muted)
                    }
                }
            )
        }
    }
}

// ---------- Header + status bar ----------

@Composable
fun HeaderBar(
    active: BoxConfig,
    servers: List<BoxConfig>,
    showServerMenu: Boolean,
    onShowServerMenu: () -> Unit,
    onDismissServerMenu: () -> Unit,
    onSwitchServer: (BoxConfig) -> Unit,
    onAddServer: () -> Unit,
    onLogoClick: () -> Unit,
    onSettings: () -> Unit
) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.clickable(onClick = onLogoClick)) {
            ServerLogo()
        }
        Spacer(Modifier.width(10.dp))
        Box {
            Column(modifier = Modifier.clickable(onClick = onShowServerMenu)) {
                Text(active.name, color = p.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("${active.ip} : ${active.telnetPort}", color = p.muted, fontSize = 12.sp)
            }
            DropdownMenu(expanded = showServerMenu, onDismissRequest = onDismissServerMenu) {
                servers.forEach { s ->
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${s.name} · ${s.ip}", color = p.text)
                                if (s.id == active.id) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.Default.Check, contentDescription = null, tint = p.accent, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        onClick = { onSwitchServer(s) }
                    )
                }
                DropdownMenuItem(
                    text = { Text("+ إضافة رسيفر", color = p.accent) },
                    onClick = onAddServer
                )
            }
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onAddServer) {
            Icon(Icons.Default.Add, contentDescription = "إضافة رسيفر", tint = p.accent)
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Default.Settings, contentDescription = "الإعدادات", tint = p.text)
        }
    }
}

@Composable
fun StatusBar(status: ConnStatus, onToggle: () -> Unit) {
    val p = LocalPalette.current
    val (dotColor, text, textColor) = when (status) {
        ConnStatus.OFFLINE -> Triple(RedErr, "غير متصل · اضغط للاتصال", RedErr)
        ConnStatus.CONNECTING -> Triple(AccentYellow, "جارٍ الاتصال...", AccentYellow)
        ConnStatus.ONLINE -> Triple(GreenOk, "متصل", GreenOk)
    }
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clickable(onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor)
        )
        Spacer(Modifier.width(8.dp))
        Text(text, color = textColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        SignalBars(active = status == ConnStatus.ONLINE)
    }
}

// ---------- Sub-screen wrapper (back + title) ----------

@Composable
fun SubScreen(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = p.text)
            }
            Text(title, color = p.text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Box(modifier = Modifier.weight(1f)) { content() }
    }
}

// ---------- Terminal screen ----------

@Composable
fun TerminalScreen(
    store: PrefsStore,
    active: BoxConfig,
    commands: List<SavedCommand>,
    settings: TelnetSettings,
    tabKeysOn: Boolean,
    onTabKeysToggle: () -> Unit,
    onOpenToolsGrid: () -> Unit,
    onSaveCommands: (List<SavedCommand>) -> Unit,
    onShowAddCommand: () -> Unit,
    sharedTextState: androidx.compose.runtime.MutableState<String?>
) {
    val p = LocalPalette.current
    val logText by TelnetClient.log.collectAsState()
    var inputCmd by remember { mutableStateOf("") }
    val scroll = rememberScrollState()

    val shared = sharedTextState.value
    LaunchedEffect(shared) {
        if (!shared.isNullOrBlank()) {
            inputCmd = shared
            sharedTextState.value = null
        }
    }

    LaunchedEffect(logText) {
        scroll.animateScrollTo(scroll.maxValue)
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        // Quick chips row
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuickChip("reboot") { TelnetClient.sendCommand("reboot") }
            QuickChip("killall -9 enigma2") { TelnetClient.sendCommand("killall -9 enigma2") }
            commands.take(3).forEach { item ->
                QuickChip(item.title) { TelnetClient.sendCommand(item.command) }
            }
            QuickChip("+ أمر جديد") { onShowAddCommand() }
        }

        Spacer(Modifier.height(8.dp))

        // Terminal area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(p.backgroundDeep)
                .border(1.dp, p.border, RoundedCornerShape(14.dp))
        ) {
            if (settings.wallpaper == "stars") {
                StarsBackground()
            }
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(scroll).padding(12.dp)
            ) {
                androidx.compose.material3.Text(
                    text = highlightTerminalLog(logText, active.name, active.telnetPort),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            // Floating grid button (4 dots)
            Box(
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(p.card2)
                    .border(1.dp, p.border, CircleShape)
                    .clickable(onClick = onOpenToolsGrid),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    val r = 3.5f
                    val gap = 11f
                    val off = Offset(4f, 4f)
                    listOf(
                        off,
                        off + Offset(gap, 0f),
                        off + Offset(0f, gap),
                        off + Offset(gap, gap)
                    ).forEach { c ->
                        drawCircle(color = Color.White, radius = r, center = c)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Tab & arrow keys row
        if (tabKeysOn) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KeyButton("Tab", Modifier.weight(1f)) { TelnetClient.sendTab() }
                KeyButton("↑", Modifier.weight(1f)) { TelnetClient.sendArrowUp() }
                KeyButton("↓", Modifier.weight(1f)) { TelnetClient.sendArrowDown() }
                KeyButton("←", Modifier.weight(1f)) { TelnetClient.sendArrowLeft() }
                KeyButton("→", Modifier.weight(1f)) { TelnetClient.sendArrowRight() }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Command bar
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
            OutlinedTextField(
                value = inputCmd,
                onValueChange = { inputCmd = it },
                placeholder = { Text("اكتب أمراً...", color = p.muted) },
                singleLine = true,
                leadingIcon = {
                    Text(">", color = p.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                },
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    if (inputCmd.isNotBlank()) {
                        TelnetClient.sendCommand(inputCmd)
                        inputCmd = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = p.accent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(56.dp)
            ) {
                Text("⏎", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
        }
    }
}

@Composable
fun QuickChip(label: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(p.card)
            .border(1.dp, p.border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(label, color = p.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
fun KeyButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = p.card2),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.height(44.dp)
    ) {
        Text(label, color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

// ---------- Drawer ----------

data class DrawerItem(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
fun DrawerContent(
    servers: List<BoxConfig>,
    active: BoxConfig,
    isConnected: Boolean,
    onSwitchServer: (BoxConfig) -> Unit,
    onAddServer: () -> Unit,
    onEditServer: (BoxConfig) -> Unit,
    onConnect: () -> Unit,
    onChannels: () -> Unit,
    onTelnetSettings: () -> Unit,
    onSaved: () -> Unit,
    onScreenshot: () -> Unit,
    onYouTube: () -> Unit,
    onIpk: () -> Unit,
    onAbout: () -> Unit
) {
    val p = LocalPalette.current
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ServerLogo()
            Column {
                Text("Online4Tech", color = p.text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("التحكم في رسيفرات Enigma2", color = p.muted, fontSize = 11.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        SectionHeader("الرسيرفرات")
        Card(
            colors = CardDefaults.cardColors(containerColor = p.card),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(6.dp)) {
                servers.forEach { s ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSwitchServer(s) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Dns, contentDescription = null, tint = if (s.id == active.id) p.accent else p.muted, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.name, color = p.text, fontSize = 13.5.sp, fontWeight = if (s.id == active.id) FontWeight.Bold else FontWeight.Normal)
                            Text("${s.ip} : ${s.telnetPort}", color = p.muted, fontSize = 11.sp)
                        }
                        IconButton(onClick = { onEditServer(s) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = p.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onAddServer)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = p.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("+ إضافة رسيفر", color = p.accent, fontSize = 13.5.sp)
                }
            }
        }

        DrawerSection(
            "CONNECTION",
            listOf(
                DrawerItem(if (isConnected) "قطع الاتصال" else "اتصال", if (isConnected) Icons.Default.Stop else Icons.Default.PlayArrow, GreenOk, onConnect),
                DrawerItem("إضافة رسيفر", Icons.Default.Dns, Color(0xFF64B5F6), onAddServer),
                DrawerItem("قائمة القنوات", Icons.Default.Tv, Color(0xFFBA68C8), onChannels),
                DrawerItem("إعدادات Telnet", Icons.Default.Tune, p.muted, onTelnetSettings)
            )
        )
        DrawerSection(
            "TERMINAL",
            listOf(DrawerItem("الأوامر المحفوظة", Icons.Default.Save, AccentYellow, onSaved))
        )
        DrawerSection(
            "TOOLS",
            listOf(
                DrawerItem("لقطة شاشة", Icons.Default.PhotoCamera, Color(0xFF4DD0E1), onScreenshot),
                DrawerItem("يوتيوب", Icons.Default.PlayArrow, RedErr, onYouTube),
                DrawerItem("IPK Creator", Icons.Default.Build, Color(0xFFFF8A65), onIpk)
            )
        )
        DrawerSection(
            "APP",
            listOf(DrawerItem("حول التطبيق", Icons.Default.Home, p.muted, onAbout))
        )
    }
}

@Composable
fun DrawerSection(title: String, items: List<DrawerItem>) {
    val p = LocalPalette.current
    SectionHeader(title)
    Card(
        colors = CardDefaults.cardColors(containerColor = p.card),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            items.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { item ->
                        Row(
                            modifier = Modifier.weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = item.onClick)
                                .padding(horizontal = 10.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(item.icon, contentDescription = null, tint = item.tint, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(item.label, color = p.text, fontSize = 13.5.sp)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

// ---------- Tools grid overlay ----------

@Composable
fun ToolsGridDialog(
    isConnected: Boolean,
    tabKeysOn: Boolean,
    onDismiss: () -> Unit,
    onConnect: () -> Unit,
    onSaved: () -> Unit,
    onScreenshot: () -> Unit,
    onCtrlC: () -> Unit,
    onCtrlD: () -> Unit,
    onCtrlCaret: () -> Unit,
    onTabKeys: () -> Unit,
    onAbout: () -> Unit,
    onAddServer: () -> Unit,
    onChannels: () -> Unit,
    onTelnetSettings: () -> Unit,
    onYouTube: () -> Unit,
    onIpk: () -> Unit,
    onVideoRec: () -> Unit
) {
    val p = LocalPalette.current
    val context = LocalContext.current
    fun needConnection(action: () -> Unit) {
        if (isConnected) action()
        else Toast.makeText(context, "غير متصل بالرسيفر", Toast.LENGTH_SHORT).show()
    }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = p.surface),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().padding(8.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                val tiles = mutableListOf<@Composable () -> Unit>()
                tiles += {
                    ToolTile(if (isConnected) "قطع الاتصال" else "اتصال", onClick = onConnect, iconTint = GreenOk) {
                        Icon(if (isConnected) Icons.Default.WifiOff else Icons.Default.PlayArrow, contentDescription = null, tint = GreenOk, modifier = Modifier.size(26.dp))
                    }
                }
                tiles += {
                    ToolTile("الأوامر المحفوظة", onClick = onSaved) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = p.text, modifier = Modifier.size(26.dp))
                    }
                }
                tiles += {
                    ToolTile("لقطة شاشة", onClick = onScreenshot) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = p.text, modifier = Modifier.size(26.dp))
                    }
                }
                tiles += {
                    ToolTile("إرسال Ctrl+C", onClick = { needConnection(onCtrlC) }) {
                        CtrlBadge("C")
                    }
                }
                tiles += {
                    ToolTile("إرسال Ctrl+D", onClick = { needConnection(onCtrlD) }) {
                        CtrlBadge("D")
                    }
                }
                tiles += {
                    ToolTile("إرسال Ctrl+^", onClick = { needConnection(onCtrlCaret) }) {
                        CtrlBadge("^")
                    }
                }
                tiles += {
                    ToolTile(if (tabKeysOn) "إيقاف Tab والأسهم" else "تشغيل Tab والأسهم", onClick = onTabKeys) {
                        Icon(Icons.Default.Keyboard, contentDescription = null, tint = if (tabKeysOn) p.accent else p.text, modifier = Modifier.size(26.dp))
                    }
                }
                tiles += {
                    ToolTile("حول التطبيق", onClick = onAbout) {
                        Icon(Icons.Default.Home, contentDescription = null, tint = p.text, modifier = Modifier.size(26.dp))
                    }
                }
                tiles += {
                    ToolTile("إضافة رسيفر", onClick = onAddServer) {
                        Icon(Icons.Default.Dns, contentDescription = null, tint = p.text, modifier = Modifier.size(26.dp))
                    }
                }
                tiles += {
                    ToolTile("قائمة القنوات", onClick = onChannels) {
                        Icon(Icons.Default.Tv, contentDescription = null, tint = p.text, modifier = Modifier.size(26.dp))
                    }
                }
                tiles += {
                    ToolTile("إعدادات Telnet", onClick = onTelnetSettings) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = p.text, modifier = Modifier.size(26.dp))
                    }
                }
                tiles += {
                    ToolTile("يوتيوب", onClick = onYouTube) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = RedErr, modifier = Modifier.size(26.dp))
                    }
                }
                tiles += {
                    ToolTile("IPK Creator", onClick = onIpk) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = p.text, modifier = Modifier.size(26.dp))
                    }
                }
                tiles += {
                    ToolTile("VideoRec", onClick = onVideoRec) {
                        Icon(Icons.Default.Videocam, contentDescription = null, tint = RedRec, modifier = Modifier.size(26.dp))
                    }
                }
                items(tiles) { tile -> tile() }
            }
        }
    }
}

@Composable
fun CtrlBadge(letter: String) {
    val p = LocalPalette.current
    Box(
        modifier = Modifier.size(26.dp)
            .clip(RoundedCornerShape(7.dp))
            .border(1.5.dp, p.muted, RoundedCornerShape(7.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(letter, color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

// ---------- Saved commands dialog ----------

@Composable
fun SavedCommandsDialog(
    commands: List<SavedCommand>,
    onSend: (SavedCommand) -> Unit,
    onDelete: (SavedCommand) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        title = { Text("الأوامر المحفوظة", color = p.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                commands.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(p.card)
                            .clickable { onSend(item) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, color = p.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                            Text(item.command, color = p.muted, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace)
                        }
                        IconButton(onClick = { onDelete(item) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "حذف", tint = RedErr, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Button(
                    onClick = onAdd,
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ أمر جديد", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق", color = p.accent) }
        }
    )
}

@Composable
fun AddCommandDialog(onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    var title by remember { mutableStateOf("") }
    var cmd by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        title = { Text("إضافة أمر محفوظ", color = p.accent) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("اسم الأمر") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = cmd, onValueChange = { cmd = it }, label = { Text("الأمر البرمجي") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank() && cmd.isNotBlank()) onSave(title.trim(), cmd.trim())
            }) { Text("حفظ", color = p.accent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = p.muted) }
        }
    )
}

// ---------- Screenshot saving ----------

private fun saveScreenshotToGallery(context: android.content.Context, bytes: ByteArray, name: String): Uri? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Online4Tech")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return null
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            uri
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Online4Tech")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, name)
            file.writeBytes(bytes)
            Uri.fromFile(file)
        }
    } catch (_: Exception) {
        null
    }
}
