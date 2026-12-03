package com.online4tech.app

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.online4tech.app.data.BoxConfig
import com.online4tech.app.data.PrefsStore
import com.online4tech.app.data.SavedCommand
import com.online4tech.app.network.BoxApiClient
import com.online4tech.app.network.ChannelItem
import com.online4tech.app.network.TelnetClient
import com.online4tech.app.service.KeepAliveService
import com.online4tech.app.ui.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = PrefsStore(this)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Online4TechTheme {
                    MainScreen(store)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(store: PrefsStore) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var config by remember { mutableStateOf(store.loadConfig()) }
    var commands by remember { mutableStateOf(store.loadCommands()) }
    val isConnected by TelnetClient.connected.collectAsState()

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark),
                title = {
                    Column {
                        Text("Online4Tech", color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            text = if (isConnected) "متصل • ${config.ip}" else "غير متصل • ${config.ip}",
                            color = if (isConnected) GreenOk else TextMuted,
                            fontSize = 12.sp
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (isConnected) {
                            TelnetClient.disconnect()
                            context.stopService(Intent(context, KeepAliveService::class.java))
                        } else {
                            TelnetClient.connect(config)
                            val svc = Intent(context, KeepAliveService::class.java)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                context.startForegroundService(svc)
                            } else {
                                context.startService(svc)
                            }
                        }
                    }) {
                        Icon(
                            imageVector = if (isConnected) Icons.Default.Close else Icons.Default.PlayArrow,
                            contentDescription = "اتصال",
                            tint = if (isConnected) RedErr else GoldPrimary
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = SurfaceDark) {
                val items = listOf(
                    Triple("التيرمنال", Icons.Default.Build, 0),
                    Triple("القنوات", Icons.Default.List, 1),
                    Triple("البانل 2020", Icons.Default.Home, 2),
                    Triple("الإعدادات", Icons.Default.Settings, 3)
                )
                items.forEach { (label, icon, idx) ->
                    NavigationBarItem(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = GoldPrimary,
                            indicatorColor = GoldPrimary,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                0 -> TerminalTab(
                    commands = commands,
                    onSaveCommands = {
                        commands = it
                        store.saveCommands(it)
                    }
                )
                1 -> ChannelsTab(config)
                2 -> PanelWebTab(config)
                3 -> SettingsTab(config) { updated ->
                    config = updated
                    store.saveConfig(updated)
                    Toast.makeText(context, "تم حفظ الإعدادات", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

@Composable
fun TerminalTab(
    commands: List<SavedCommand>,
    onSaveCommands: (List<SavedCommand>) -> Unit
) {
    val logText by TelnetClient.log.collectAsState()
    var inputCmd by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()

    LaunchedEffect(logText) {
        scroll.animateScrollTo(scroll.maxValue)
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssistChip(
                onClick = { showAddDialog = true },
                label = { Text("+ أمر جديد", color = Color.Black) },
                colors = AssistChipDefaults.assistChipColors(containerColor = GoldPrimary)
            )
            AssistChip(
                onClick = { TelnetClient.clearLog() },
                label = { Text("مسح الشاشة", color = TextLight) },
                colors = AssistChipDefaults.assistChipColors(containerColor = CardDark)
            )
            commands.forEach { item ->
                AssistChip(
                    onClick = { TelnetClient.sendCommand(item.command) },
                    label = { Text(item.title, color = GoldPrimary) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = CardDark)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF09090B), RoundedCornerShape(10.dp))
                    .padding(10.dp)
                    .verticalScroll(scroll)
            ) {
                Text(
                    text = logText,
                    color = Color(0xFF2ECC71),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = inputCmd,
                onValueChange = { inputCmd = it },
                placeholder = { Text("اكتب أمر Telnet هنا...", color = TextMuted) },
                singleLine = true,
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
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary)
            ) {
                Icon(Icons.Default.Send, contentDescription = "إرسال", tint = Color.Black)
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var cmd by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = SurfaceDark,
            title = { Text("إضافة أمر محفوظ", color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("اسم الأمر") })
                    OutlinedTextField(value = cmd, onValueChange = { cmd = it }, label = { Text("الأمر البرمجي") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank() && cmd.isNotBlank()) {
                        onSaveCommands(commands + SavedCommand(title.trim(), cmd.trim()))
                        showAddDialog = false
                    }
                }) { Text("حفظ", color = GoldPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء", color = TextMuted) }
            }
        )
    }
}

@Composable
fun ChannelsTab(config: BoxConfig) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentCh by remember { mutableStateOf("جاري القراءة...") }
    var channels by remember { mutableStateOf<List<ChannelItem>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    fun load() {
        scope.launch {
            loading = true
            currentCh = BoxApiClient.getCurrentChannel(config)
            try {
                channels = BoxApiClient.getAllChannels(config)
            } catch (e: Exception) {
                Toast.makeText(context, "فشل جلب القنوات: ${e.message}", Toast.LENGTH_SHORT).show()
            }
            loading = false
        }
    }

    LaunchedEffect(config.ip) { load() }

    val filtered = remember(channels, query) {
        if (query.isBlank()) channels.take(200)
        else channels.filter { it.name.contains(query, ignoreCase = true) || it.bouquet.contains(query, ignoreCase = true) }.take(200)
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("القناة الحالية", color = TextMuted, fontSize = 11.sp)
                    Text(currentCh, color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                IconButton(onClick = { load() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "تحديث", tint = GoldPrimary)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("ابحث عن قناة أو باقة...", color = TextMuted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GoldPrimary)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered) { ch ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        modifier = Modifier.fillMaxWidth().clickable {
                            scope.launch {
                                val ok = BoxApiClient.zapChannel(config, ch.ref)
                                if (ok) {
                                    currentCh = ch.name
                                    Toast.makeText(context, "تم التحويل إلى ${ch.name}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(ch.name, color = TextLight, fontWeight = FontWeight.Medium)
                            Text(ch.bouquet, color = TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PanelWebTab(config: BoxConfig) {
    var useOpenWebif by remember { mutableStateOf(false) }
    val targetUrl = if (useOpenWebif) "http://${config.ip}:${config.webifPort}" else "http://${config.ip}:${config.panelPort}"

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().background(CardDark).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(targetUrl, color = GoldPrimary, fontSize = 12.sp)
            TextButton(onClick = { useOpenWebif = !useOpenWebif }) {
                Text(if (useOpenWebif) "العودة لـ Panel 2020" else "فتح OpenWebif", color = TextLight, fontSize = 12.sp)
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = WebViewClient()
                    loadUrl(targetUrl)
                }
            },
            update = { webView ->
                if (webView.url != targetUrl) {
                    webView.loadUrl(targetUrl)
                }
            }
        )
    }
}

@Composable
fun SettingsTab(config: BoxConfig, onSave: (BoxConfig) -> Unit) {
    var name by remember { mutableStateOf(config.name) }
    var ip by remember { mutableStateOf(config.ip) }
    var telnetPort by remember { mutableStateOf(config.telnetPort.toString()) }
    var user by remember { mutableStateOf(config.user) }
    var pass by remember { mutableStateOf(config.pass) }
    var webifPort by remember { mutableStateOf(config.webifPort.toString()) }
    var panelPort by remember { mutableStateOf(config.panelPort.toString()) }
    var autoLogin by remember { mutableStateOf(config.autoLogin) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("إعدادات الرسيفر", color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الرسيفر") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = ip, onValueChange = { ip = it }, label = { Text("عنوان IP الرسيفر") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = telnetPort, onValueChange = { telnetPort = it }, label = { Text("بورت Telnet") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = webifPort, onValueChange = { webifPort = it }, label = { Text("بورت OpenWebif") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = panelPort, onValueChange = { panelPort = it }, label = { Text("بورت Panel") }, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("اسم المستخدم (Telnet)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("كلمة المرور (Telnet)") }, modifier = Modifier.fillMaxWidth())

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("تسجيل دخول تلقائي (Auto-Login)", color = TextLight)
            Switch(checked = autoLogin, onCheckedChange = { autoLogin = it })
        }

        Button(
            onClick = {
                onSave(
                    BoxConfig(
                        name = name,
                        ip = ip,
                        telnetPort = telnetPort.toIntOrNull() ?: 23,
                        user = user,
                        pass = pass,
                        webifPort = webifPort.toIntOrNull() ?: 80,
                        panelPort = panelPort.toIntOrNull() ?: 2020,
                        autoLogin = autoLogin
                    )
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("حفظ الإعدادات", color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}
