package com.online4tech.app.network

import com.online4tech.app.data.BoxConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ChannelItem(
    val name: String,
    val ref: String,
    val bouquet: String
)

object BoxApiClient {

    private fun httpGet(urlStr: String): String {
        val conn = URL(urlStr).openConnection() as HttpURLConnection
        conn.connectTimeout = 5000
        conn.readTimeout = 8000
        conn.requestMethod = "GET"
        return try {
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun getCurrentChannel(cfg: BoxConfig): String = withContext(Dispatchers.IO) {
        try {
            val raw = httpGet("http://${cfg.ip}:${cfg.webifPort}/api/getcurrent")
            val obj = JSONObject(raw)
            obj.optJSONObject("info")?.optString("name")?.ifBlank { "غير معروف" } ?: "غير معروف"
        } catch (e: Exception) {
            "تعذر الاتصال بـ OpenWebif"
        }
    }

    suspend fun getAllChannels(cfg: BoxConfig): List<ChannelItem> = withContext(Dispatchers.IO) {
        val list = mutableListOf<ChannelItem>()
        val raw = httpGet("http://${cfg.ip}:${cfg.webifPort}/api/getallservices")
        val root = JSONObject(raw)
        val services = root.optJSONArray("services") ?: return@withContext list
        for (i in 0 until services.length()) {
            val bouquetObj = services.getJSONObject(i)
            val bouquetName = bouquetObj.optString("servicename", "Bouquet")
            val subs = bouquetObj.optJSONArray("subservices") ?: continue
            for (j in 0 until subs.length()) {
                val ch = subs.getJSONObject(j)
                val ref = ch.optString("servicereference", "")
                val name = ch.optString("servicename", "")
                if (ref.isNotBlank() && !ref.startsWith("1:64:") && name.isNotBlank()) {
                    list.add(ChannelItem(name = name, ref = ref, bouquet = bouquetName))
                }
            }
        }
        list
    }

    suspend fun zapChannel(cfg: BoxConfig, sRef: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(sRef, "UTF-8")
            httpGet("http://${cfg.ip}:${cfg.webifPort}/api/zap?sRef=$encoded")
            true
        } catch (_: Exception) {
            false
        }
    }
}
