package com.todoloki.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.ImageBitmap
import com.todoloki.app.R
import com.todoloki.app.settings.Settings
import com.todoloki.app.ui.rememberFileImage
import com.todoloki.app.ui.theme.Cinzel
import com.todoloki.app.ui.theme.LocalPalette
import kotlinx.coroutines.delay
import kotlin.math.sin

private val Gold = Color(0xFFD9B24C)
private val GoldLight = Color(0xFFF3E3A8)

/** The spinning crown: 48 frames rendered from a 3D model, packed 8 × 6 in one sheet. */
@Composable
fun CrownSpin(modifier: Modifier = Modifier) {
    val sheet = ImageBitmap.imageResource(R.drawable.crown_sheet)
    val t = rememberInfiniteTransition(label = "crown")
    val f by t.animateFloat(0f, 48f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "frame")
    val bob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "bob")
    Canvas(modifier.graphicsLayer { translationY = -8f * bob * density }) {
        val i = f.toInt().coerceIn(0, 47)
        val cell = sheet.width / 8
        drawImage(
            sheet,
            srcOffset = IntOffset((i % 8) * cell, (i / 8) * cell),
            srcSize = IntSize(cell, cell),
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
        )
    }
}

@Composable
fun LokiSplash(settings: Settings, onDone: () -> Unit) {
    val userImg = rememberFileImage(settings.launchImage)
    LaunchedEffect(Unit) { delay(2800); onDone() }
    val t = rememberInfiniteTransition(label = "splash")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "p")
    Box(
        Modifier.fillMaxSize().background(Color(0xFF050B08))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onDone)
    ) {
        if (userImg != null) Image(userImg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Image(painterResource(R.drawable.loki_mist), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        // energy streaks drifting upward
        Canvas(Modifier.fillMaxSize()) {
            for (k in 0 until 14) {
                val seed = k * 0.618f
                val x = size.width * ((seed * 7.3f) % 1f)
                val y = size.height * (1f - ((phase + seed) % 1f))
                val a = (0.15f + 0.35f * ((sin((phase * 6.28f) + k) + 1f) / 2f))
                drawLine(
                    Brush.verticalGradient(listOf(Color.Transparent, GoldLight.copy(alpha = a), Color.Transparent), y - 60f, y + 60f),
                    Offset(x, y - 60f), Offset(x + 6f, y + 60f), strokeWidth = 2.5f
                )
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x66050B08), Color.Transparent, Color(0xEE050B08)))))
        Column(
            Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(if (userImg != null) 1f else 0.9f))
            if (userImg == null) CrownSpin(Modifier.size(220.dp))
            Spacer(Modifier.height(18.dp))
            Text("TO-DO", fontFamily = Cinzel, fontWeight = FontWeight.Bold, fontSize = 44.sp, letterSpacing = 10.sp, color = GoldLight)
            Spacer(Modifier.height(6.dp))
            Text("Every task, in its time", fontFamily = Cinzel, fontSize = 14.sp, letterSpacing = 2.sp, color = Color(0xFFB9C7BC))
            Spacer(Modifier.weight(1f))
            Text("Tap to enter", fontSize = 12.sp, color = Color(0x99F1EBD8), letterSpacing = 1.sp)
        }
    }
}

/** Original hourglass helper: gold frame, falling sand and blinking eyes. */
@Composable
fun Hourglass(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "tick")
    val sand by t.animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "sand")
    val blink by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "blink")
    val sway by t.animateFloat(-1f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "sway")
    Canvas(modifier.graphicsLayer { rotationZ = sway * 4f }) {
        val w = size.width; val h = size.height
        val bar = h * 0.08f
        val glassTop = bar; val glassBot = h - bar; val mid = h / 2
        val l = w * 0.2f; val r = w * 0.8f; val neck = w * 0.06f
        // glass
        val glass = Path().apply {
            moveTo(l, glassTop); lineTo(r, glassTop)
            quadraticTo(r, mid - h * 0.08f, w / 2 + neck, mid)
            quadraticTo(r, mid + h * 0.08f, r, glassBot)
            lineTo(l, glassBot)
            quadraticTo(l, mid + h * 0.08f, w / 2 - neck, mid)
            quadraticTo(l, mid - h * 0.08f, l, glassTop)
            close()
        }
        drawPath(glass, Color(0x332E5A44))
        // sand top (shrinking) and bottom (growing)
        val top = 1f - sand
        val topY = mid - (mid - glassTop) * 0.75f * top
        drawPath(Path().apply {
            moveTo(w / 2 - (r - l) / 2 * 0.8f * top, topY); lineTo(w / 2 + (r - l) / 2 * 0.8f * top, topY)
            lineTo(w / 2, mid); close()
        }, Gold)
        val botH = (glassBot - mid) * 0.7f * sand
        drawPath(Path().apply {
            moveTo(l + w * 0.04f, glassBot); lineTo(r - w * 0.04f, glassBot)
            lineTo(w / 2 + w * 0.12f, glassBot - botH); lineTo(w / 2 - w * 0.12f, glassBot - botH); close()
        }, Gold)
        drawLine(Gold, Offset(w / 2, mid), Offset(w / 2, glassBot - botH), strokeWidth = w * 0.025f)
        drawPath(glass, GoldLight.copy(alpha = .8f), style = Stroke(w * 0.035f))
        // frame bars
        drawRoundRect(Gold, Offset(w * 0.08f, 0f), Size(w * 0.84f, bar), androidx.compose.ui.geometry.CornerRadius(bar / 2))
        drawRoundRect(Gold, Offset(w * 0.08f, h - bar), Size(w * 0.84f, bar), androidx.compose.ui.geometry.CornerRadius(bar / 2))
        // eyes
        val eyeH = if (blink > 0.94f) h * 0.01f else h * 0.055f
        val ey = glassTop + (mid - glassTop) * 0.38f
        listOf(w * 0.4f, w * 0.6f).forEach { ex ->
            drawOval(Color(0xFF0B1510), Offset(ex - w * 0.035f, ey - eyeH / 2), Size(w * 0.07f, eyeH))
        }
    }
}

/** Assistant card shown on Today in the Loki theme. */
@Composable
fun AssistantCard(settings: Settings, message: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val img = rememberFileImage(settings.assistantImage)
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF1B2C22), p.surface)))
            .border(1.dp, p.line, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (img != null) {
            Image(img, null, Modifier.size(52.dp).clip(CircleShape).border(1.5.dp, Gold, CircleShape), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0xFF0F1C15)).border(1.dp, p.line, CircleShape), contentAlignment = Alignment.Center) {
                Hourglass(Modifier.size(width = 30.dp, height = 40.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(settings.assistantName.ifBlank { "Tick" }, color = p.accent, fontFamily = Cinzel, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(2.dp))
            Text(message, color = p.text, fontSize = 14.sp, lineHeight = 19.sp)
        }
    }
}
