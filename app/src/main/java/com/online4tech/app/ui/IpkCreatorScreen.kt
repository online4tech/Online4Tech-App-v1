package com.online4tech.app.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.online4tech.app.ipk.IpkBuilder
import com.online4tech.app.ipk.IpkFile
import com.online4tech.app.ipk.IpkMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PickedFile(val uri: Uri, val name: String, var destDir: String)

private val ARCH_OPTIONS = listOf("all", "arm64-v8a", "armeabi-v7a", "mipsel", "x86_64")

@Composable
fun IpkCreatorScreen(onBack: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pkg by remember { mutableStateOf("enigma2-plugin-extensions-online4tech") }
    var version by remember { mutableStateOf("1.0") }
    var arch by remember { mutableStateOf("all") }
    var maintainer by remember { mutableStateOf("Online4Tech <info@online4tech>") }
    var description by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("extra") }
    var files by remember { mutableStateOf<List<PickedFile>>(emptyList()) }
    var building by remember { mutableStateOf(false) }
    var builtUri by remember { mutableStateOf<Uri?>(null) }
    var builtName by remember { mutableStateOf("") }

    fun defaultDestDir(): String =
        "/usr/lib/enigma2/python/Plugins/Extensions/${pkg.substringAfterLast("-").ifBlank { "myplugin" }}/"

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val added = uris.mapNotNull { uri ->
            val name = queryDisplayName(context, uri) ?: return@mapNotNull null
            PickedFile(uri, name, defaultDestDir())
        }
        if (added.isNotEmpty()) files = files + added
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = p.text)
            }
            Text("IPK Creator", color = p.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }

        Text(
            "ابنِ ملف .ipk حقيقي قابل للتثبيت على الرسيفر من ملفات البلجن.",
            color = p.muted, fontSize = 13.sp
        )

        OutlinedTextField(value = pkg, onValueChange = { pkg = it }, label = { Text("اسم الحزمة (Package)") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = version, onValueChange = { version = it }, label = { Text("الإصدار") }, modifier = Modifier.weight(1f))
            Column(modifier = Modifier.weight(1f)) {
                DropdownField(label = "المعمارية", options = ARCH_OPTIONS, selected = arch, onSelect = { arch = it })
            }
        }
        OutlinedTextField(value = maintainer, onValueChange = { maintainer = it }, label = { Text("المسؤول (Maintainer)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("الوصف") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("القسم (Section)") }, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(4.dp))
        Text("الملفات (${files.size})", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)

        files.forEachIndexed { idx, f ->
            Column(
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(f.name, color = p.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { files = files.filterIndexed { i, _ -> i != idx } }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = RedErr)
                    }
                }
                OutlinedTextField(
                    value = f.destDir,
                    onValueChange = { v ->
                        files = files.mapIndexed { i, old -> if (i == idx) old.copy(destDir = v) else old }
                    },
                    label = { Text("مسار التثبيت على الرسيفر") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        OutlinedButton(
            onClick = { picker.launch(arrayOf("*/*")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = p.accent)
            Text(" إضافة ملفات", color = p.accent)
        }

        Button(
            onClick = {
                if (files.isEmpty()) {
                    Toast.makeText(context, "أضف ملفاً واحداً على الأقل", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                if (pkg.isBlank() || version.isBlank()) {
                    Toast.makeText(context, "اكتب اسم الحزمة والإصدار", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                building = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val ipkFiles = files.map { f ->
                                val bytes = context.contentResolver.openInputStream(f.uri)?.use { it.readBytes() }
                                    ?: throw IllegalStateException("تعذر قراءة ${f.name}")
                                IpkFile(f.name, f.destDir, bytes)
                            }
                            val meta = IpkMeta(
                                packageName = pkg.trim(),
                                version = version.trim(),
                                architecture = arch,
                                maintainer = maintainer.trim(),
                                description = description.trim(),
                                section = section.trim()
                            )
                            val ipkBytes = IpkBuilder.build(meta, ipkFiles)
                            val fileName = "${meta.packageName}_${meta.version}_${meta.architecture}.ipk"
                            val uri = saveIpkToDownloads(context, ipkBytes, fileName)
                            fileName to uri
                        }
                    }
                    building = false
                    result.onSuccess { (name, uri) ->
                        builtName = name
                        builtUri = uri
                        Toast.makeText(context, "تم إنشاء $name", Toast.LENGTH_LONG).show()
                    }.onFailure { e ->
                        Toast.makeText(context, "فشل إنشاء الـ IPK: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            },
            enabled = !building,
            colors = ButtonDefaults.buttonColors(containerColor = p.accent),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text(if (building) "جارٍ البناء..." else "بناء ملف .ipk", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        if (builtUri != null) {
            Text("تم الحفظ: $builtName", color = GreenOk, fontSize = 13.sp)
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/octet-stream"
                        putExtra(Intent.EXTRA_STREAM, builtUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "مشاركة ملف IPK"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = p.card2),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = p.accent)
                Text(" مشاركة ملف IPK", color = p.text)
            }
        }
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: uri.lastPathSegment
    } catch (_: Exception) {
        uri.lastPathSegment
    }
}

private fun saveIpkToDownloads(context: Context, bytes: ByteArray, fileName: String): Uri {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, "Download/Online4Tech")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("تعذر إنشاء الملف")
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            ?: throw IllegalStateException("تعذر كتابة الملف")
        uri
    } else {
        @Suppress("DEPRECATION")
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Online4Tech")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, fileName)
        file.writeBytes(bytes)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
