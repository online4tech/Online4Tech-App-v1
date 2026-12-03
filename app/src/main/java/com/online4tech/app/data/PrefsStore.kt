package com.online4tech.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class BoxConfig(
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

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("o4t_prefs", Context.MODE_PRIVATE)

    fun loadConfig(): BoxConfig = BoxConfig(
        name = prefs.getString("box_name", "Vu+ Enigma2") ?: "Vu+ Enigma2",
        ip = prefs.getString("box_ip", "192.168.1.7") ?: "192.168.1.7",
        telnetPort = prefs.getInt("telnet_port", 23),
        user = prefs.getString("tn_user", "root") ?: "root",
        pass = prefs.getString("tn_pass", "") ?: "",
        webifPort = prefs.getInt("webif_port", 80),
        panelPort = prefs.getInt("panel_port", 2020),
        autoLogin = prefs.getBoolean("auto_login", true)
    )

    fun saveConfig(cfg: BoxConfig) {
        prefs.edit()
            .putString("box_name", cfg.name)
            .putString("box_ip", cfg.ip.trim())
            .putInt("telnet_port", cfg.telnetPort)
            .putString("tn_user", cfg.user.trim())
            .putString("tn_pass", cfg.pass)
            .putInt("webif_port", cfg.webifPort)
            .putInt("panel_port", cfg.panelPort)
            .putBoolean("auto_login", cfg.autoLogin)
            .apply()
    }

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
}
