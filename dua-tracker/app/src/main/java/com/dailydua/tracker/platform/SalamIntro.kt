package com.dailydua.tracker.platform

import android.graphics.Paint
import android.graphics.PathMeasure
import android.graphics.RectF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.dailydua.tracker.R
import com.dailydua.tracker.ui.rememberReduceMotion
import com.dailydua.tracker.ui.theme.DuaType
import com.dailydua.tracker.ui.theme.Tokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One closed outline of the lettering: when its trace starts and how long it takes, both 0..1. */
private class Contour(val path: android.graphics.Path, val length: Float, val start: Float, val span: Float)

private class Lettering(val fill: Path, val contours: List<Contour>, val bounds: RectF)

/** The greeting as outlines, merged where letters join, centred in the given area. */
private fun lettering(typeface: android.graphics.Typeface?, width: Float, height: Float): Lettering {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 200f; this.typeface = typeface }
    val text = "السلام عليكم"
    val path = android.graphics.Path()
    paint.getTextPath(text, 0, text.length, 0f, 0f, path)
    path.op(android.graphics.Path(), android.graphics.Path.Op.UNION)
    val b = RectF()
    path.computeBounds(b, true)
    val scale = width * 0.6f / b.width().coerceAtLeast(1f)
    path.transform(
        android.graphics.Matrix().apply {
            setTranslate(-b.centerX(), -b.centerY())
            postScale(scale, scale)
            postTranslate(width / 2f, height * 0.47f)
        },
    )
    path.computeBounds(b, true)
    val contours = mutableListOf<Contour>()
    val measure = PathMeasure(path, false)
    do {
        if (measure.length <= 0f) continue
        val piece = android.graphics.Path()
        measure.getSegment(0f, measure.length, piece, true)
        val r = RectF()
        piece.computeBounds(r, true)
        // Arabic is written from the right, so what lies further right is traced earlier.
        contours += Contour(piece, measure.length, (b.right - r.right) / b.width() * 0.85f, 0.10f + 0.5f * r.width() / b.width())
    } while (measure.nextContour())
    return Lettering(path.asComposePath(), contours, b)
}

/**
 * Opening greeting, once per start: a fine pen line traces "السلام عليكم" from right to left and the
 * letters fill with ink behind it, then its meaning appears and the page fades into the app. Nothing
 * else on screen. A tap skips it.
 */
@Composable
fun SalamIntro(show: Boolean, onDone: () -> Unit) {
    if (!show) return
    val c = Tokens.colors
    val context = LocalContext.current
    val reduceMotion = rememberReduceMotion()
    val typeface = remember { runCatching { ResourcesCompat.getFont(context, R.font.amiri_quran) }.getOrNull() }
    val pen = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val ink = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val meaning = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val veil = remember { Animatable(1f) }
    var skipped by remember { mutableStateOf(false) }

    LaunchedEffect(skipped) {
        if (!skipped) {
            if (!reduceMotion) {
                delay(250)
                launch { pen.animateTo(1f, tween(2600, easing = LinearEasing)) }
                delay(600)
                ink.animateTo(1f, tween(2500, easing = LinearEasing))
                meaning.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
            }
            delay(1000)
        }
        veil.animateTo(0f, tween(if (skipped) 220 else 650, easing = FastOutSlowInEasing))
        onDone()
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .testTag("salamIntro")
            .graphicsLayer { alpha = veil.value }
            .background(c.surface100)
            .pointerInput(Unit) { detectTapGestures { skipped = true } },
    ) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val word = remember(w, h) { lettering(typeface, w, h) }
        val segment = remember { android.graphics.Path() }
        val measure = remember { PathMeasure() }
        Canvas(Modifier.fillMaxSize()) {
            val b = word.bounds
            // The outline steps back once the ink has covered it.
            val line = 0.75f * (1f - ((ink.value - 0.8f) * 5f).coerceIn(0f, 1f))
            if (line > 0f) {
                val stroke = Stroke(1.1f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
                word.contours.forEach { k ->
                    val u = ((pen.value - k.start) / k.span).coerceIn(0f, 1f)
                    if (u > 0f) {
                        segment.rewind()
                        measure.setPath(k.path, false)
                        measure.getSegment(0f, k.length * u * u * (3f - 2f * u), segment, true)
                        drawPath(segment.asComposePath(), c.ink, alpha = line, style = stroke)
                    }
                }
            }
            if (ink.value > 0f) {
                // Ink follows the pen with a wide soft edge instead of a hard wipe.
                val feather = b.width() * 0.28f
                val edge = b.right - (b.width() + feather) * ink.value
                drawPath(
                    word.fill,
                    Brush.horizontalGradient(listOf(c.ink.copy(alpha = 0f), c.ink), startX = edge, endX = edge + feather),
                )
            }
        }
        Text(
            "Peace be upon you",
            style = DuaType.caption.copy(fontSize = 15.sp, letterSpacing = 0.4.sp, textAlign = TextAlign.Center),
            color = c.inkMuted,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, (word.bounds.bottom + 26f * density).toInt()) }
                .graphicsLayer { alpha = meaning.value },
        )
    }
}
