package com.online4tech.app.ui

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.online4tech.app.data.BoxConfig
import com.online4tech.app.network.BoxApiClient
import com.online4tech.app.network.ChannelItem
import kotlinx.coroutines.launch

@Composable
fun ChannelsScreen(config: BoxConfig) {
    val p = LocalPalette.current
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
        else channels.filter {
            it.name.contains(query, ignoreCase = true) || it.bouquet.contains(query, ignoreCase = true)
        }.take(200)
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = p.card),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("القناة الحالية", color = p.muted, fontSize = 11.sp)
                    Text(currentCh, color = p.accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                IconButton(onClick = { load() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "تحديث", tint = p.accent)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("ابحث عن قناة أو باقة...", color = p.muted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = p.accent)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered) { ch ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = p.surface),
                        shape = RoundedCornerShape(12.dp),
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
                            Text(ch.name, color = p.text, fontWeight = FontWeight.Medium)
                            Text(ch.bouquet, color = p.muted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
