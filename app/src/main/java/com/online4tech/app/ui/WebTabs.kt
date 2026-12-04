package com.online4tech.app.ui

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.online4tech.app.data.BoxConfig

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebTabScreen(config: BoxConfig, startWithOpenWebif: Boolean = false) {
    val p = LocalPalette.current
    var useOpenWebif by remember { mutableStateOf(startWithOpenWebif) }
    val targetUrl = if (useOpenWebif) "http://${config.ip}:${config.webifPort}" else "http://${config.ip}:${config.panelPort}"

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().background(p.card).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(targetUrl, color = p.accent, fontSize = 12.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = { useOpenWebif = !useOpenWebif }) {
                Text(if (useOpenWebif) "العودة لـ Panel 2020" else "فتح OpenWebif", color = p.text, fontSize = 12.sp)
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
