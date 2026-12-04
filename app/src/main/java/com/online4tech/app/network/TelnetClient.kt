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

enum class ConnStatus { OFFLINE, CONNECTING, ONLINE }

object TelnetClient {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var socket: Socket? = null
    private var output: OutputStream? = null
    private var readJob: Job? = null

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected

    private val _status = MutableStateFlow(ConnStatus.OFFLINE)
    val status: StateFlow<ConnStatus> = _status

    private val _log = MutableStateFlow("جاهز للاتصال بالرسيفر...\n")
    val log: StateFlow<String> = _log

    private var sentUser = false
    private var sentPass = false

    fun connect(cfg: BoxConfig) {
        disconnect(silent = true)
        sentUser = false
        sentPass = false
        _status.value = ConnStatus.CONNECTING
        appendLog("Connecting to ${cfg.name} port ${cfg.telnetPort}, please wait...\n")

        readJob = scope.launch {
            try {
                val s = Socket()
                s.connect(InetSocketAddress(cfg.ip, cfg.telnetPort), 6000)
                s.keepAlive = true
                socket = s
                output = s.getOutputStream()
                val input: InputStream = s.getInputStream()
                _connected.value = true
                _status.value = ConnStatus.ONLINE
                appendLog(">>> تم الاتصال بنجاح!\n")

                val buf = ByteArray(2048)
                while (_connected.value) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    val clean = stripTelnetNegotiation(buf, n)
                    if (clean.isNotEmpty()) {
                        val text = String(clean, Charsets.UTF_8)
                            .replace(Regex("\u001B\\[[;\\d]*[ -/]*[@-~]"), "")
                        appendLog(text)
                        handleAutoLogin(text, cfg)
                    }
                }
            } catch (e: Exception) {
                _status.value = ConnStatus.OFFLINE
                appendLog("Failed to connect to ${cfg.name}: ${e.message}\n")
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

    /** Send raw bytes over the telnet socket (Ctrl keys, Tab, arrows). */
    fun sendBytes(bytes: ByteArray) {
        scope.launch {
            try {
                val out = output ?: return@launch
                out.write(bytes)
                out.flush()
            } catch (e: Exception) {
                appendLog(">>> فشل الإرسال: ${e.message}\n")
            }
        }
    }

    /** Ctrl+C (ETX, 0x03) — interrupt the running command. */
    fun sendCtrlC() = sendBytes(byteArrayOf(0x03))

    /** Ctrl+D (EOT, 0x04) — end of input / logout. */
    fun sendCtrlD() = sendBytes(byteArrayOf(0x04))

    /** Ctrl+^ (RS, 0x1E). */
    fun sendCtrlCaret() = sendBytes(byteArrayOf(0x1E))

    /** Tab (0x09) — shell auto-complete. */
    fun sendTab() = sendBytes(byteArrayOf(0x09))

    /** ANSI arrow keys: ESC [ A/B/C/D. */
    fun sendArrowUp() = sendBytes(byteArrayOf(0x1B, 0x5B, 'A'.code.toByte()))
    fun sendArrowDown() = sendBytes(byteArrayOf(0x1B, 0x5B, 'B'.code.toByte()))
    fun sendArrowRight() = sendBytes(byteArrayOf(0x1B, 0x5B, 'C'.code.toByte()))
    fun sendArrowLeft() = sendBytes(byteArrayOf(0x1B, 0x5B, 'D'.code.toByte()))

    fun clearLog() {
        _log.value = ""
    }

    fun disconnect(silent: Boolean = false) {
        val wasConnected = _connected.value
        _connected.value = false
        _status.value = ConnStatus.OFFLINE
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
            if (b == 255 && i + 2 < len) {
                val cmd = data[i + 1].toInt() and 0xFF
                val opt = data[i + 2].toInt() and 0xFF
                try {
                    val reply = when (cmd) {
                        253 -> byteArrayOf(255.toByte(), 252.toByte(), opt.toByte())
                        251 -> byteArrayOf(255.toByte(), 254.toByte(), opt.toByte())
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
