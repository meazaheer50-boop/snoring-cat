package com.dailydua.tracker.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dailydua.tracker.ui.theme.DuaType
import com.dailydua.tracker.ui.theme.QuranFont
import com.dailydua.tracker.ui.theme.Tokens
import androidx.compose.animation.core.keyframes
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Greets the user once each time the app starts: "السلام عليكم" is written in gold from right to
 * left, as Arabic is written, with a glowing pen tip, then the greeting fades away to the app.
 * It never takes taps, so the app underneath is usable at once.
 */
@Composable
fun SalamIntro(show: Boolean, onDone: () -> Unit) {
    if (!show) return
    val c = Tokens.colors
    val reduceMotion = rememberReduceMotion()
    val write = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val meaning = remember { Animatable(0f) }
    val veil = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            delay(400)
            // Like a hand writing: the first word, a short lift of the pen, then the second word,
            // each stroke slowing a little as it ends.
            write.animateTo(1f, keyframes {
                durationMillis = 3300
                0f at 0
                0.27f at 800 using LinearOutSlowInEasing
                0.53f at 1550 using LinearOutSlowInEasing
                0.55f at 1950
                0.8f at 2650 using LinearOutSlowInEasing
                1f at 3300 using LinearOutSlowInEasing
            })
        }
        meaning.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
        delay(if (reduceMotion) 900 else 1400)
        veil.animateTo(0f, tween(900, easing = FastOutSlowInEasing))
        onDone()
    }
    val deep = lerp(c.brand, Color.Black, 0.72f)
    Box(
        Modifier
            .fillMaxSize()
            .testTag("salamIntro")
            .graphicsLayer { alpha = veil.value }
            .background(Brush.verticalGradient(listOf(deep, lerp(deep, Color.Black, 0.45f)))),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(
                "السَّلَامُ عَلَيْكُمْ",
                style = TextStyle(fontFamily = QuranFont, fontSize = 50.sp, lineHeight = 100.sp, textAlign = TextAlign.Center),
                color = c.gold,
                modifier = Modifier
                    .graphicsLayer {
                        val s = 0.94f + 0.06f * write.value
                        scaleX = s; scaleY = s
                        // the whole word rises a touch as it is written
                        translationY = (1f - veil.value) * -24f
                    }
                    .drawWithContent {
                        // Reveal from the right edge leftwards, the direction Arabic is written.
                        val edge = size.width * (1f - write.value)
                        clipRect(left = edge) { this@drawWithContent.drawContent() }
                        if (write.value in 0.01f..0.99f) {
                            // the pen tip moves up and down along the letters as it writes
                            val tip = Offset(edge, size.height * (0.55f + 0.14f * sin(write.value * 60f)))
                            drawCircle(
                                Brush.radialGradient(listOf(c.gold.copy(alpha = 0.9f), Color.Transparent), center = tip, radius = 34.dp.toPx()),
                                radius = 34.dp.toPx(), center = tip,
                            )
                            drawCircle(Color.White.copy(alpha = 0.95f), 3.dp.toPx(), tip)
                        }
                    },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Peace be upon you",
                style = DuaType.body,
                color = Color.White.copy(alpha = 0.82f),
                modifier = Modifier.graphicsLayer {
                    alpha = meaning.value
                    translationY = (1f - meaning.value) * 12f
                },
            )
        }
    }
}
