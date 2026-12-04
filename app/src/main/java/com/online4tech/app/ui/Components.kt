package com.online4tech.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.online4tech.app.ui.LocalPalette
import kotlin.random.Random

/** Small-caps grey section header (CONNECTION / TERMINAL / TOOLS / APP). */
@Composable
fun SectionHeader(text: String) {
    val p = LocalPalette.current
    Text(
        text = text,
        color = p.muted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.5.sp,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
    )
}

/** Rounded dark tile with an icon (or custom content) + label — tools grid / drawer item. */
@Composable
fun ToolTile(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color? = null,
    icon: @Composable () -> Unit
) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(p.card)
            .border(1.dp, p.border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(30.dp),
                contentAlignment = Alignment.Center
            ) { icon() }
            Text(
                text = label,
                color = p.text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2
            )
        }
    }
}

/** Subtle deterministic starfield (wallpaper option). */
@Composable
fun StarsBackground(modifier: Modifier = Modifier) {
    val stars = remember {
        val rnd = Random(42)
        List(90) { Triple(rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat() * 2f + 0.6f) }
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        stars.forEach { (x, y, r) ->
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = r,
                center = Offset(x * w, y * h)
            )
        }
    }
}

/** 4-bar signal indicator (right side of the status bar). */
@Composable
fun SignalBars(active: Boolean) {
    val p = LocalPalette.current
    val heights = listOf(6, 10, 14, 18)
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.height(20.dp)
    ) {
        heights.forEachIndexed { i, h ->
            val on = active && i < 3
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(h.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (on) p.accent else p.border)
            )
        }
    }
}

/** Rounded server logo tile — generic code mark, Online4Tech gold. */
@Composable
fun ServerLogo(modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF111111))
            .border(1.dp, p.border, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "</>",
            color = p.accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

/**
 * Render the terminal log with Telnet-7 style highlights:
 * server name + port in yellow, our own ">>>" status lines in cyan,
 * everything else light grey/white monospace.
 */
@Composable
fun highlightTerminalLog(log: String, serverName: String, port: Int): AnnotatedString {
    val p = LocalPalette.current
    return remember(log, serverName, port, p) {
        buildAnnotatedString {
            val yellow = SpanStyle(color = AccentYellow, fontFamily = FontFamily.Monospace)
            val cyan = SpanStyle(color = AccentCyan, fontFamily = FontFamily.Monospace)
            val base = SpanStyle(color = p.text, fontFamily = FontFamily.Monospace)
            val portStr = port.toString()
            val highlights = listOf(serverName, portStr).filter { it.isNotBlank() }
            log.split("\n").forEachIndexed { lineIdx, line ->
                if (lineIdx > 0) append("\n")
                val lineStyle = if (line.trimStart().startsWith(">>>")) cyan else base
                if (highlights.isEmpty()) {
                    withStyle(lineStyle) { append(line) }
                } else {
                    var pos = 0
                    while (pos < line.length) {
                        val next = highlights
                            .mapNotNull { h ->
                                val i = line.indexOf(h, pos)
                                if (i >= 0) i to h else null
                            }
                            .minByOrNull { it.first }
                        if (next == null) {
                            withStyle(lineStyle) { append(line.substring(pos)) }
                            break
                        }
                        val (idx, h) = next
                        if (idx > pos) withStyle(lineStyle) { append(line.substring(pos, idx)) }
                        withStyle(yellow) { append(h) }
                        pos = idx + h.length
                    }
                }
            }
        }
    }
}

@Composable
fun SpacerH(dp: Int) = Spacer(Modifier.height(dp.dp))

@Composable
fun SpacerW(dp: Int) = Spacer(Modifier.width(dp.dp))
