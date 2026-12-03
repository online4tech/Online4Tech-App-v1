package com.online4tech.app.network

import com.online4tech.app.data.BoxConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

object TelnetClient {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var socket: Socket? = null
    private var output: OutputStream? = null
    private var readJob: Job? = null

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected

    private val _log = MutableStateFlow("جاهز للاتصال بالرسيفر...\n")
    val log: StateFlow<String> = _log

    private var sentUser = false
    private var sentPass = false

    fun connect(cfg: BoxConfig) {
        disconnect(silent = true)
        sentUser = false
        sentPass = false
        appendLog(">>> جاري الاتصال بـ ${cfg.ip}:${cfg.telnetPort}...\n")

        readJob = scope.launch {
            try {
                val s = Socket()
                s.connect(InetSocketAddress(cfg.ip, cfg.telnetPort), 6000)
                s.keepAlive = true
                socket = s
                output = s.getOutputStream()
                val input: InputStream = s.getInputStream()
                _connected.value = true
                appendLog(">>> تم الاتصال بنجاح!\n")

                val buf = ByteArray(2048)
                while (_connected.value) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    val clean = stripTelnetNegotiation(buf, n)
                    if (clean.isNotEmpty()) {
                        val text = String(clean, Charsets.UTF_8)
                            .replace(Regex("\u001B\[[;\d]*[ -/]*[@-~]"), "")
                        appendLog(text)
                        handleAutoLogin(text, cfg)
                    }
                }
            } catch (e: Exception) {
                appendLog(">>> خطأ في الاتصال: ${e.message}\n")
            } finally {
                disconnect(silent = false)
            }
        }
    }

    private fun handleAutoLogin(chunk: String, cfg: BoxConfig) {
        if (!cfg.autoLogin) return
        val lower = chunk.lowercase()
        if (!sentUser && lower.contains("login:")) {
            sentUser = true
            sendCommand(cfg.user)
        } else if (!sentPass && lower.contains("password:")) {
            sentPass = true
            sendCommand(cfg.pass)
        }
    }

    fun sendCommand(cmd: String) {
        scope.launch {
            try {
                val out = output ?: return@launch
                out.write((cmd + "\r\n").toByteArray(Charsets.UTF_8))
                out.flush()
            } catch (e: Exception) {
                appendLog(">>> فشل إرسال الأمر: ${e.message}\n")
            }
        }
    }

    fun clearLog() {
        _log.value = ""
    }

    fun disconnect(silent: Boolean = false) {
        val wasConnected = _connected.value
        _connected.value = false
        try { socket?.close() } catch (_: Exception) {}
        socket = null
        output = null
        readJob?.cancel()
        readJob = null
        if (!silent && wasConnected) {
            appendLog("\n>>> تم قطع الاتصال.\n")
        }
    }

    private fun appendLog(text: String) {
        val current = _log.value + text
        _log.value = if (current.length > 25000) current.takeLast(20000) else current
    }

    private fun stripTelnetNegotiation(data: ByteArray, len: Int): ByteArray {
        val result = ArrayList<Byte>(len)
        var i = 0
        while (i < len) {
            val b = data[i].toInt() and 0xFF
            if (b == 255 && i + 2 < len) { // IAC
                val cmd = data[i + 1].toInt() and 0xFF
                val opt = data[i + 2].toInt() and 0xFF
                // Refuse negotiation politely (WONT / DONT)
                try {
                    val reply = when (cmd) {
                        253 -> byteArrayOf(255.toByte(), 252.toByte(), opt.toByte()) // DO -> WONT
                        251 -> byteArrayOf(255.toByte(), 254.toByte(), opt.toByte()) // WILL -> DONT
                        else -> null
                    }
                    if (reply != null) {
                        output?.write(reply)
                        output?.flush()
                    }
                } catch (_: Exception) {}
                i += 3
            } else {
                result.add(data[i])
                i++
            }
        }
        return result.toByteArray()
    }
}
