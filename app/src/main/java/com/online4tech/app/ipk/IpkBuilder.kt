package com.online4tech.app.ipk

import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

/** One file to include in the .ipk payload. */
data class IpkFile(
    val fileName: String,
    /** Destination directory on the receiver, e.g. /usr/lib/enigma2/python/Plugins/Extensions/MyPlugin/ */
    val destDir: String,
    val bytes: ByteArray
)

data class IpkMeta(
    val packageName: String,
    val version: String,
    val architecture: String = "all",
    val maintainer: String = "Online4Tech <info@online4tech>",
    val description: String = "",
    val section: String = "extra",
    val priority: String = "optional"
)

/**
 * Builds a real, installable .ipk (Debian ar archive):
 *   debian-binary + control.tar.gz + data.tar.gz
 * Pure JDK — no new dependencies.
 */
object IpkBuilder {

    fun build(meta: IpkMeta, files: List<IpkFile>): ByteArray {
        val controlTarGz = gzipTar { tar ->
            val control = controlContent(meta).toByteArray(Charsets.UTF_8)
            tar.addFile("./control", control, 0x1A4) // 0644
        }
        val dataTarGz = gzipTar { tar ->
            val dirs = linkedSetOf<String>()
            files.forEach { f ->
                val dir = f.destDir.trim('/').let { if (it.isEmpty()) "" else "$it/" }
                // add parent directories first
                var acc = ""
                dir.split("/").filter { it.isNotEmpty() }.forEach { part ->
                    acc += "$part/"
                    if (dirs.add(acc)) tar.addDir(acc)
                }
                val path = if (dir.isEmpty()) f.fileName else dir + f.fileName
                tar.addFile(path, f.bytes, 0x1A4)
            }
        }
        val out = ByteArrayOutputStream()
        out.write("!<arch>\n".toByteArray(Charsets.US_ASCII))
        out.write(arMember("debian-binary/", "2.0\n".toByteArray(Charsets.US_ASCII)))
        out.write(arMember("control.tar.gz/", controlTarGz))
        out.write(arMember("data.tar.gz/", dataTarGz))
        return out.toByteArray()
    }

    fun controlContent(meta: IpkMeta): String = buildString {
        appendLine("Package: ${meta.packageName.trim()}")
        appendLine("Version: ${meta.version.trim()}")
        appendLine("Architecture: ${meta.architecture.trim()}")
        appendLine("Maintainer: ${meta.maintainer.trim()}")
        appendLine("Section: ${meta.section.trim()}")
        appendLine("Priority: ${meta.priority.trim()}")
        appendLine("Description: ${meta.description.trim().ifBlank { meta.packageName.trim() }}")
    }

    // ---------- ar ----------

    private fun arMember(name: String, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        val header = ByteArray(60) { ' '.code.toByte() }
        fun put(offset: Int, len: Int, value: String) {
            val bytes = value.toByteArray(Charsets.US_ASCII)
            val n = minOf(bytes.size, len)
            System.arraycopy(bytes, 0, header, offset, n)
        }
        put(0, 16, name)
        put(16, 12, (System.currentTimeMillis() / 1000).toString())
        put(28, 6, "0")
        put(34, 6, "0")
        put(40, 8, "100644")
        put(48, 10, content.size.toString())
        header[58] = 0x60
        header[59] = 0x0A
        out.write(header)
        out.write(content)
        if (content.size % 2 == 1) out.write('\n'.code)
        return out.toByteArray()
    }

    // ---------- tar.gz ----------

    private fun gzipTar(block: (TarWriter) -> Unit): ByteArray {
        val raw = ByteArrayOutputStream()
        GZIPOutputStream(raw).use { gz ->
            val tar = TarWriter(gz)
            block(tar)
            tar.finish()
        }
        return raw.toByteArray()
    }

    private class TarWriter(private val out: java.io.OutputStream) {
        fun addFile(path: String, data: ByteArray, mode: Int) {
            writeHeader(path, data.size.toLong(), mode, '0')
            out.write(data)
            pad(data.size.toLong())
        }

        fun addDir(path: String) {
            writeHeader(path.trimEnd('/') + "/", 0, 0x1ED, '5') // 0755
        }

        fun finish() {
            out.write(ByteArray(1024)) // two zero blocks
        }

        private fun pad(size: Long) {
            val rem = (512 - (size % 512)) % 512
            if (rem > 0) out.write(ByteArray(rem.toInt()))
        }

        private fun writeHeader(name: String, size: Long, mode: Int, typeflag: Char) {
            val header = ByteArray(512)
            fun put(offset: Int, len: Int, value: String) {
                val bytes = value.toByteArray(Charsets.US_ASCII)
                val n = minOf(bytes.size, len)
                System.arraycopy(bytes, 0, header, offset, n)
            }
            fun putOctal(offset: Int, len: Int, value: Long) {
                val s = value.toString(8).padStart(len - 1, '0') + "\u0000"
                put(offset, len, s)
            }
            put(0, 100, name)
            putOctal(100, 8, mode.toLong())
            putOctal(108, 8, 0)
            putOctal(116, 8, 0)
            putOctal(124, 12, size)
            putOctal(136, 12, System.currentTimeMillis() / 1000)
            // checksum field = spaces while computing
            for (i in 148 until 156) header[i] = ' '.code.toByte()
            header[156] = typeflag.code.toByte()
            put(257, 6, "ustar\u0000")
            put(263, 2, "00")
            put(265, 32, "root")
            put(297, 32, "root")
            putOctal(329, 8, 0)
            putOctal(337, 8, 0)
            var sum = 0
            for (b in header) sum += b.toInt() and 0xFF
            val chk = sum.toString(8).padStart(6, '0') + "\u0000 "
            put(148, 8, chk)
            out.write(header)
        }
    }
}
