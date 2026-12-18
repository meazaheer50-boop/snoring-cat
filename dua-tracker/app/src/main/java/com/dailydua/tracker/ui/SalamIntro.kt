package com.dailydua.tracker.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dailydua.tracker.ui.theme.QuranFont
import com.dailydua.tracker.ui.theme.Tokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Opening greeting, once per start. A gold eight-point rosette unfolds behind the words, then
 * "السلام عليكم" is written right to left with a glowing pen that sheds sparks, pausing between the
 * two words. A shimmer runs across the finished words, an ornament line is drawn beneath them, the
 * meaning appears, and the whole greeting lifts away. It never takes taps.
 */
@Composable
fun SalamIntro(show: Boolean, onDone: () -> Unit) {
    if (!show) return
    val c = Tokens.colors
    val gold = c.gold
    val reduceMotion = rememberReduceMotion()
    val rosette = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val write = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val shine = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val ornament = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val meaning = remember { Animatable(0f) }
    val veil = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            launch { rosette.animateTo(1f, tween(1600, easing = FastOutSlowInEasing)) }
            delay(500)
            // Like a hand writing: the first word, a lift of the pen, then the second word.
            write.animateTo(1f, keyframes {
                durationMillis = 3300
                0f at 0
                0.27f at 800 using LinearOutSlowInEasing
                0.53f at 1550 using LinearOutSlowInEasing
                0.55f at 1950
                0.8f at 2650 using LinearOutSlowInEasing
                1f at 3300 using LinearOutSlowInEasing
            })
            launch { shine.animateTo(1f, tween(1400, easing = LinearEasing)) }
            launch { ornament.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
            delay(350)
        }
        meaning.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
        delay(if (reduceMotion) 900 else 1300)
        veil.animateTo(0f, tween(900, easing = FastOutSlowInEasing))
        onDone()
    }

    val deep = lerp(c.brand, Color.Black, 0.55f)
    val night = lerp(c.brand, Color.Black, 0.86f)
    Box(
        Modifier
            .fillMaxSize()
            .testTag("salamIntro")
            .graphicsLayer { alpha = veil.value }
            .background(Brush.radialGradient(listOf(deep, night), radius = 1400f)),
        contentAlignment = Alignment.Center,
    ) {
        // Rosette: an eight-point star inside two rings, unfolding and turning slowly.
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.47f)
            val r = size.minDimension * 0.42f * (0.85f + 0.15f * rosette.value)
            val a = rosette.value
            drawCircle(
                Brush.radialGradient(listOf(gold.copy(alpha = 0.22f * a), Color.Transparent), center = center, radius = r * 1.1f),
                radius = r * 1.1f, center = center,
            )
            rotate(degrees = 22.5f * a + 10f * write.value, pivot = center) {
                val star = Path()
                for (k in 0 until 16) {
                    val ang = k * PI.toFloat() / 8f - PI.toFloat() / 2f
                    val rr = if (k % 2 == 0) r else r * 0.72f
                    val p = Offset(center.x + rr * cos(ang), center.y + rr * sin(ang))
                    if (k == 0) star.moveTo(p.x, p.y) else star.lineTo(p.x, p.y)
                }
                star.close()
                drawPath(star, gold.copy(alpha = 0.30f * a), style = Stroke(1.2.dp.toPx()))
                // two interlaced squares, the classic khatam
                for (turn in listOf(0f, 45f)) {
                    rotate(turn, center) {
                        val s = r * 0.62f
                        drawRect(
                            gold.copy(alpha = 0.18f * a),
                            topLeft = Offset(center.x - s, center.y - s),
                            size = androidx.compose.ui.geometry.Size(s * 2, s * 2),
                            style = Stroke(1.dp.toPx()),
                        )
                    }
                }
            }
            drawCircle(gold.copy(alpha = 0.22f * a), r * 1.04f, center, style = Stroke(1.dp.toPx()))
            drawCircle(gold.copy(alpha = 0.12f * a), r * 1.12f, center, style = Stroke(0.8.dp.toPx()))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 24.dp)) {
            Text(
                "السَّلَامُ عَلَيْكُمْ",
                style = TextStyle(
                    fontFamily = QuranFont,
                    fontSize = 54.sp,
                    lineHeight = 108.sp,
                    textAlign = TextAlign.Center,
                    shadow = Shadow(gold.copy(alpha = 0.55f), blurRadius = 28f),
                ),
                color = gold,
                modifier = Modifier
                    .graphicsLayer {
                        val s = 0.95f + 0.05f * write.value
                        scaleX = s; scaleY = s
                        translationY = (1f - veil.value) * -28f
                        // Its own layer, so the shimmer lights only the letters, not the screen behind.
                        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        val w = write.value
                        val edge = size.width * (1f - w)
                        // Reveal from the right edge leftwards, the direction Arabic is written.
                        clipRect(left = edge) { this@drawWithContent.drawContent() }
                        // A band of light passes over the finished words, right to left.
                        if (shine.value in 0.001f..0.999f) {
                            val x = size.width * (1.2f - 1.4f * shine.value)
                            clipRect(left = edge) {
                                drawRect(
                                    Brush.linearGradient(
                                        listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                                        start = Offset(x - 60.dp.toPx(), 0f),
                                        end = Offset(x + 60.dp.toPx(), size.height),
                                    ),
                                    blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop,
                                )
                            }
                        }
                        if (w in 0.01f..0.99f) {
                            val mid = size.height * 0.55f
                            // Sparks shed by the pen, rising and fading behind it.
                            for (k in 0 until 18) {
                                val born = k / 18f
                                val age = (w - born) / 0.12f
                                if (age !in 0f..1f) continue
                                val sx = size.width * (1f - born) + sin(k * 12.9f) * 10.dp.toPx() * age
                                val sy = mid + cos(k * 7.3f) * 14.dp.toPx() - age * 34.dp.toPx()
                                drawCircle(gold.copy(alpha = 0.9f * (1f - age)), (2.6f - 1.6f * age).dp.toPx(), Offset(sx, sy))
                            }
                            val tip = Offset(edge, size.height * (0.55f + 0.14f * sin(w * 60f)))
                            drawCircle(
                                Brush.radialGradient(listOf(gold.copy(alpha = 0.95f), Color.Transparent), center = tip, radius = 38.dp.toPx()),
                                radius = 38.dp.toPx(), center = tip,
                            )
                            drawCircle(Color.White, 3.2.dp.toPx(), tip)
                        }
                    },
            )
            // Ornament: gold lines drawn out from a small diamond.
            Canvas(Modifier.width(240.dp).height(18.dp)) {
                val cy = size.height / 2f
                val cx = size.width / 2f
                val o = ornament.value
                val half = (size.width / 2f - 14.dp.toPx()) * o
                val fade = Brush.horizontalGradient(
                    listOf(Color.Transparent, gold.copy(alpha = 0.85f), gold.copy(alpha = 0.85f), Color.Transparent),
                    startX = cx - half - 14.dp.toPx(), endX = cx + half + 14.dp.toPx(),
                )
                drawLine(fade, Offset(cx - 12.dp.toPx() - half, cy), Offset(cx - 12.dp.toPx(), cy), 1.2.dp.toPx())
                drawLine(fade, Offset(cx + 12.dp.toPx(), cy), Offset(cx + 12.dp.toPx() + half, cy), 1.2.dp.toPx())
                val d = 6.dp.toPx() * o
                val diamond = Path().apply {
                    moveTo(cx, cy - d); lineTo(cx + d, cy); lineTo(cx, cy + d); lineTo(cx - d, cy); close()
                }
                drawPath(diamond, gold.copy(alpha = o))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Peace be upon you",
                style = TextStyle(fontFamily = FontFamily.Serif, fontSize = 17.sp, letterSpacing = 1.5.sp, textAlign = TextAlign.Center),
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.graphicsLayer {
                    alpha = meaning.value
                    translationY = (1f - meaning.value) * 14f
                },
            )
        }
    }
}
