package com.online4tech.app.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val version = remember {
        try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.0.0"
        } catch (_: PackageManager.NameNotFoundException) {
            "2.0.0"
        }
    }

    fun openUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = p.text)
            }
            Text("About", color = p.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ServerLogo()
            Column {
                Text("Online4Tech", color = p.text, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Text("الإصدار $version", color = p.accent, fontSize = 13.sp)
            }
        }

        Text(
            "تطبيق التحكم في رسيفرات Enigma2 (Vu+ و Dreambox) من موبايلك — تيرمنال Telnet، أوامر محفوظة، قائمة قنوات، لقطات شاشة، تسجيل فيديو لشاشة الرسيفر، وبناء ملفات IPK — كل ده بالعربي.",
            color = p.text,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )

        Text(
            "المميزات: تيرمنال Telnet مع تسجيل دخول تلقائي، عدة رسيفرات، قائمة قنوات من OpenWebif، OpenWebif وبانل Online4Tech داخل التطبيق، Screen Shot، VideoRec (فيديو فقط)، IPK Creator، مشاركة الأوامر من أي تطبيق.",
            color = p.muted,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        Spacer(Modifier.height(8.dp))

        val links = listOf(
            "تيليجرام" to "https://t.me/Online4tech",
            "واتساب" to "https://wa.me/201006699169",
            "الموقع" to "https://online4tech.github.io/online4Tech/",
            "المتجر" to "https://sllr.co/online4tech"
        )
        links.forEach { (label, url) ->
            Button(
                onClick = { openUrl(url) },
                colors = ButtonDefaults.buttonColors(containerColor = p.card),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(label, color = p.text, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "صُنع بحب ❤️ بواسطة Online4Tech — متجر رسيفرات Enigma2 (Vu+ / Dreambox) في مصر.",
            color = p.muted,
            fontSize = 12.sp
        )
    }
}
