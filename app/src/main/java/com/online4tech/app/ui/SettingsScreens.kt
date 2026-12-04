package com.online4tech.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.online4tech.app.data.BoxConfig
import com.online4tech.app.data.GrabMode
import com.online4tech.app.data.TelnetSettings
import com.online4tech.app.ui.LocalPalette

// ---------- shared dropdown ----------

@Composable
fun DropdownField(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPalette.current
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = p.muted) },
            modifier = Modifier.fillMaxWidth().clickable { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt, color = p.text) },
                    onClick = { onSelect(opt); expanded = false }
                )
            }
        }
    }
}

// ---------- server form (Add / Edit server) ----------

@Composable
fun ServerForm(
    initial: BoxConfig,
    onSave: (BoxConfig) -> Unit,
    onCancel: () -> Unit
) {
    val p = LocalPalette.current
    var name by remember { mutableStateOf(initial.name) }
    var ip by remember { mutableStateOf(initial.ip) }
    var telnetPort by remember { mutableStateOf(initial.telnetPort.toString()) }
    var user by remember { mutableStateOf(initial.user) }
    var pass by remember { mutableStateOf(initial.pass) }
    var webifPort by remember { mutableStateOf(initial.webifPort.toString()) }
    var panelPort by remember { mutableStateOf(initial.panelPort.toString()) }
    var autoLogin by remember { mutableStateOf(initial.autoLogin) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            Text("تسجيل دخول تلقائي (Auto-Login)", color = p.text)
            Switch(checked = autoLogin, onCheckedChange = { autoLogin = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("إلغاء", color = p.muted)
            }
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim().ifBlank { "Vu+ Enigma2" },
                            ip = ip.trim(),
                            telnetPort = telnetPort.toIntOrNull() ?: 23,
                            user = user.trim().ifBlank { "root" },
                            pass = pass,
                            webifPort = webifPort.toIntOrNull() ?: 80,
                            panelPort = panelPort.toIntOrNull() ?: 2020,
                            autoLogin = autoLogin
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = p.accent),
                modifier = Modifier.weight(1f)
            ) {
                Text("حفظ", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ---------- Telnet Settings screen ----------

private val FONT_OPTIONS = listOf("Ubuntu Mono", "Monospace", "Cascadia Mono")
private val THEME_OPTIONS = listOf("Cyan", "Yellow", "Green")
private val WALLPAPER_OPTIONS = listOf("stars", "none")

@Composable
fun TelnetSettingsScreen(
    settings: TelnetSettings,
    serverName: String,
    onSave: (TelnetSettings) -> Unit,
    onCancel: () -> Unit,
    onRemoveServer: () -> Unit
) {
    val p = LocalPalette.current
    var grabMode by remember { mutableStateOf(settings.grabMode) }
    var font by remember { mutableStateOf(settings.terminalFont) }
    var theme by remember { mutableStateOf(settings.accent) }
    var darkMode by remember { mutableStateOf(settings.darkMode) }
    var wallpaper by remember { mutableStateOf(settings.wallpaper) }
    var confirmRemove by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Telnet Settings", color = p.text, fontWeight = FontWeight.Bold, fontSize = 22.sp)

        Text("Screen Shot captures", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        DropdownField(
            label = "وضع اللقطة",
            options = GrabMode.values().map { it.labelAr },
            selected = grabMode.labelAr,
            onSelect = { label -> grabMode = GrabMode.values().first { it.labelAr == label } }
        )

        Text("Terminal font", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        DropdownField(label = "الخط", options = FONT_OPTIONS, selected = font, onSelect = { font = it })

        // Live preview of terminal output in cyan monospace
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.backgroundDeep, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "root@sf8008:~# opkg update\n[1234] OK  1.1.100  o0\n[✓] Signal 87%  BER 0",
                color = AccentCyan,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }

        Text("App theme", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        DropdownField(label = "السمة", options = THEME_OPTIONS, selected = theme, onSelect = { theme = it })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = darkMode, onCheckedChange = { darkMode = it })
            Text("Dark mode (dark lists & dialogs)", color = p.text)
        }
        DropdownField(
            label = "Wallpaper",
            options = WALLPAPER_OPTIONS.map { if (it == "stars") "Wallpaper: stars" else "Wallpaper: none" },
            selected = if (wallpaper == "stars") "Wallpaper: stars" else "Wallpaper: none",
            onSelect = { wallpaper = if (it.contains("stars")) "stars" else "none" }
        )

        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onCancel,
                colors = ButtonDefaults.buttonColors(containerColor = p.card),
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = RedErr)
                    Text("Cancel", color = RedErr, fontSize = 11.sp)
                }
            }
            Button(
                onClick = { confirmRemove = true },
                colors = ButtonDefaults.buttonColors(containerColor = p.card),
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = p.muted)
                    Text("Remove", color = p.muted, fontSize = 11.sp)
                }
            }
            Button(
                onClick = {
                    onSave(
                        TelnetSettings(
                            grabMode = grabMode,
                            terminalFont = font,
                            accent = theme,
                            darkMode = darkMode,
                            wallpaper = wallpaper
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                modifier = Modifier.weight(1f).height(52.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black)
                    Text("OK", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            containerColor = p.surface,
            title = { Text("حذف الرسيفر؟", color = p.text) },
            text = { Text("سيتم حذف \"$serverName\" من قائمة الرسيفرات.", color = p.muted) },
            confirmButton = {
                TextButton(onClick = { confirmRemove = false; onRemoveServer() }) {
                    Text("حذف", color = RedErr)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) { Text("إلغاء", color = p.muted) }
            }
        )
    }
}
