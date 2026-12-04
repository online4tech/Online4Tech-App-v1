package com.online4tech.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class BoxConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Vu+ Enigma2",
    val ip: String = "192.168.1.7",
    val telnetPort: Int = 23,
    val user: String = "root",
    val pass: String = "",
    val webifPort: Int = 80,
    val panelPort: Int = 2020,
    val autoLogin: Boolean = true
)

data class SavedCommand(
    val title: String,
    val command: String
)

/** Screen Shot capture mode (Telnet Settings). */
enum class GrabMode(val labelAr: String) {
    FULL("الشاشة الكاملة (صورة + قائمة)"),
    VIDEO("الفيديو فقط"),
    OSD("القوائم فقط")
}

/** Telnet / app appearance settings (Telnet Settings screen). */
data class TelnetSettings(
    val grabMode: GrabMode = GrabMode.FULL,
    val terminalFont: String = "Ubuntu Mono",
    val accent: String = "Yellow",
    val darkMode: Boolean = true,
    val wallpaper: String = "stars"
)

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("o4t_prefs", Context.MODE_PRIVATE)

    // ---------- Servers (multi-server support) ----------

    fun loadServers(): List<BoxConfig> {
        val raw = prefs.getString("servers_json", null)
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    BoxConfig(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        name = o.optString("name", "Vu+ Enigma2"),
                        ip = o.optString("ip", "192.168.1.7"),
                        telnetPort = o.optInt("telnetPort", 23),
                        user = o.optString("user", "root"),
                        pass = o.optString("pass", ""),
                        webifPort = o.optInt("webifPort", 80),
                        panelPort = o.optInt("panelPort", 2020),
                        autoLogin = o.optBoolean("autoLogin", true)
                    )
                }
                if (list.isNotEmpty()) return list
            } catch (_: Exception) {
                // fall through to migration / default
            }
        }
        // Migrate the old single-server keys (v1.x) into a one-item list.
        val migrated = loadLegacyConfig()
        saveServers(listOf(migrated))
        saveActiveServerId(migrated.id)
        return listOf(migrated)
    }

    fun saveServers(list: List<BoxConfig>) {
        val arr = JSONArray()
        list.forEach { cfg ->
            arr.put(
                JSONObject()
                    .put("id", cfg.id)
                    .put("name", cfg.name)
                    .put("ip", cfg.ip.trim())
                    .put("telnetPort", cfg.telnetPort)
                    .put("user", cfg.user.trim())
                    .put("pass", cfg.pass)
                    .put("webifPort", cfg.webifPort)
                    .put("panelPort", cfg.panelPort)
                    .put("autoLogin", cfg.autoLogin)
            )
        }
        prefs.edit().putString("servers_json", arr.toString()).apply()
    }

    fun loadActiveServerId(): String? = prefs.getString("active_server_id", null)

    fun saveActiveServerId(id: String) {
        prefs.edit().putString("active_server_id", id).apply()
    }

    fun activeServer(): BoxConfig {
        val servers = loadServers()
        val activeId = loadActiveServerId()
        return servers.firstOrNull { it.id == activeId } ?: servers.first()
    }

    /** Old v1.x single-server prefs (kept for migration only). */
    private fun loadLegacyConfig(): BoxConfig = BoxConfig(
        name = prefs.getString("box_name", "Vu+ Enigma2") ?: "Vu+ Enigma2",
        ip = prefs.getString("box_ip", "192.168.1.7") ?: "192.168.1.7",
        telnetPort = prefs.getInt("telnet_port", 23),
        user = prefs.getString("tn_user", "root") ?: "root",
        pass = prefs.getString("tn_pass", "") ?: "",
        webifPort = prefs.getInt("webif_port", 80),
        panelPort = prefs.getInt("panel_port", 2020),
        autoLogin = prefs.getBoolean("auto_login", true)
    )

    /** Backwards-compatible single-config access (active server). */
    fun loadConfig(): BoxConfig = activeServer()

    fun saveConfig(cfg: BoxConfig) {
        val servers = loadServers().toMutableList()
        val idx = servers.indexOfFirst { it.id == cfg.id }
        if (idx >= 0) servers[idx] = cfg else servers.add(cfg)
        saveServers(servers)
        saveActiveServerId(cfg.id)
    }

    // ---------- Saved commands ----------

    fun loadCommands(): List<SavedCommand> {
        val raw = prefs.getString("saved_cmds", null)
        if (raw.isNullOrBlank()) return defaultCommands()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                SavedCommand(obj.getString("title"), obj.getString("command"))
            }
        } catch (_: Exception) {
            defaultCommands()
        }
    }

    fun saveCommands(list: List<SavedCommand>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("title", it.title).put("command", it.command))
        }
        prefs.edit().putString("saved_cmds", arr.toString()).apply()
    }

    private fun defaultCommands(): List<SavedCommand> = listOf(
        SavedCommand("إعادة تشغيل Enigma2", "killall -9 enigma2"),
        SavedCommand("تحديث القنوات", "wget -q -O /dev/null 'http://127.0.0.1/api/servicelistreload?mode=2'"),
        SavedCommand("فحص المساحة", "df -h"),
        SavedCommand("فحص الرام", "free -m"),
        SavedCommand("إعادة تشغيل الرسيفر", "reboot")
    )

    // ---------- Telnet / appearance settings ----------

    fun loadTelnetSettings(): TelnetSettings {
        val mode = try {
            GrabMode.valueOf(prefs.getString("grab_mode", GrabMode.FULL.name) ?: GrabMode.FULL.name)
        } catch (_: Exception) {
            GrabMode.FULL
        }
        return TelnetSettings(
            grabMode = mode,
            terminalFont = prefs.getString("terminal_font", "Ubuntu Mono") ?: "Ubuntu Mono",
            accent = prefs.getString("app_accent", "Yellow") ?: "Yellow",
            darkMode = prefs.getBoolean("dark_mode", true),
            wallpaper = prefs.getString("wallpaper", "stars") ?: "stars"
        )
    }

    fun saveTelnetSettings(s: TelnetSettings) {
        prefs.edit()
            .putString("grab_mode", s.grabMode.name)
            .putString("terminal_font", s.terminalFont)
            .putString("app_accent", s.accent)
            .putBoolean("dark_mode", s.darkMode)
            .putString("wallpaper", s.wallpaper)
            .apply()
    }
}
