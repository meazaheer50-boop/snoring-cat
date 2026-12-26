package com.dailydua.tracker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.dailydua.tracker.ui.theme.DuaColors
import com.dailydua.tracker.ui.theme.QuranFont
import com.dailydua.tracker.ui.theme.Tokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val TAU = 6.2831855f

/** Shapes that do not change from frame to frame, kept until the screen size changes. */
class BackdropCache {
    private val kept = HashMap<String, Any>()
    private var size = Size.Zero
    fun fit(s: Size) { if (s != size) { size = s; kept.clear() } }
    @Suppress("UNCHECKED_CAST")
    fun <T : Any> keep(key: String, make: () -> T): T = kept.getOrPut(key, make) as T
}

/**
 * Draws one background design. [ms] is a running clock, [voice] how loud the recitation is (0 to 1) and
 * [play] fades in while something plays. The same drawing makes the moving backdrop and the small previews.
 */
class Backdrop(
    private val scope: DrawScope,
    private val w: Float,
    private val h: Float,
    private val ms: Long,
    private val voice: Float,
    private val play: Float,
    private val style: BackgroundStyle,
    colors: DuaColors,
    private val textMeasurer: TextMeasurer,
    private val cache: BackdropCache,
) : DrawScope by scope {
    private val dark = colors.isDark
    private val gold = colors.gold
    private val custom = style.id != "emerald"
    private val orbA = if (custom) style.a.copy(alpha = if (dark) 0.28f else 0.22f) else colors.orbPrimary
    private val orbB = if (custom) style.b.copy(alpha = if (dark) 0.20f else 0.18f) else colors.orbSecondary
    private val orbC = if (custom) style.c.copy(alpha = if (dark) 0.20f else 0.16f) else colors.orbTertiary
    private val dA = sin((ms % 15000L) / 15000f * TAU)
    private val dB = -sin((ms % 19000L) / 19000f * TAU)
    /** The common beat of waves, twinkling and drifting: one turn every 18 seconds. */
    private val t = (ms % 18000L) / 18000f * TAU
    private val cream = Color(0xFFFFF4D6)

    /** Silhouette colour: near black at night, a deep tone of the theme by day. */
    private val shade = if (dark) lerp(style.a, Color.Black, 0.90f) else lerp(style.a, Color.Black, 0.35f)

    private fun Color.a(alpha: Float) = copy(alpha = alpha.coerceIn(0f, 1f))
    private fun Color.x(k: Float) = copy(alpha = (alpha * k).coerceIn(0f, 1f))
    private fun pick(night: Float, day: Float) = if (dark) night else day
    /** Steady scatter: the same number for the same [i], from 0 to 1. */
    private fun rnd(i: Int, salt: Int = 0): Float { val v = sin(i * 12.9898f + salt * 78.233f) * 43758.547f; return v - kotlin.math.floor(v) }
    private fun wave(period: Float, phase: Float = 0f) = sin(ms % (period * 1000f).toLong().coerceAtLeast(1L) / (period * 1000f) * TAU + phase)

    // Same as the DrawScope versions, but the block can go on using this class's own drawing helpers.
    private fun rotate(degrees: Float, pivot: Offset, block: () -> Unit) = scope.rotate(degrees, pivot) { block() }
    private fun scale(x: Float, y: Float, pivot: Offset, block: () -> Unit) = scope.scale(x, y, pivot) { block() }
    private fun translate(x: Float, y: Float, block: () -> Unit) = scope.translate(x, y) { block() }
    private fun clipPath(path: Path, block: () -> Unit) = scope.clipPath(path) { block() }

    private fun orb(color: Color, x: Float, y: Float, radius: Float) {
        if (radius <= 0f) return
        drawCircle(Brush.radialGradient(listOf(color, color.a(color.alpha * 0.35f), color.a(0f)), Offset(x, y), radius), radius, Offset(x, y))
    }

    fun draw(design: String) {
        cache.fit(Size(w, h))
        orb(orbB, w * (0.90f + 0.05f * dA), h * (0.08f + 0.03f * dB), w * 0.70f * (1f + 0.22f * voice))
        orb(orbA, w * (0.06f + 0.06f * dB), h * (0.30f + 0.04f * dA), w * 0.78f * (1f + 0.18f * voice))
        when (design) {
            "contour" -> contour()
            "veil" -> veil()
            "rain" -> rain()
            "moon" -> moonOverSea()
            "layl" -> nightSky()
            "hira" -> mountain()
            "mihrab" -> mihrab()
            "girih" -> girih()
            "lanterns" -> lanterns()
            "hilal" -> crescent()
            "tasbih" -> tasbih()
            "minarets" -> minarets()
            "madinah" -> madinah()
            "quds" -> quds()
            "kiswah" -> kiswah()
            "kaaba" -> kaaba()
            "mushaf" -> mushaf()
            "sakura" -> sakura()
            "palms" -> palms()
            "huruf" -> letters()
            else -> dunes()
        }
    }

    /** A small flock crossing the sky, wings beating. Each crossing starts at another height. */
    private fun birds(n: Int, period: Float, top: Float, bottom: Float, size: Float, col: Color, seed: Int = 0, leftward: Boolean = false) {
        val beat = ms / (period * 1000f) + rnd(seed, 60)
        val turn = beat.toInt(); val u = beat - turn
        val lead = Offset(w * (-0.25f + 1.5f * u), h * (top + (bottom - top) * rnd(turn, 61 + seed)) - h * 0.05f * sin(u * PI.toFloat()))
        val p = Path()
        for (i in 0 until n) {
            // A loose V behind the leader, each bird riding the air a little differently.
            val row = (i + 1) / 2; val side = if (i % 2 == 0) 1f else -1f
            var x = lead.x - row * w * (0.055f + 0.02f * rnd(i, 62)); if (leftward) x = w - x
            val y = lead.y + side * row * h * 0.014f + h * 0.006f * sin(t * 3f + i * 1.4f)
            val s = w * size * (0.8f + 0.4f * rnd(i, 63))
            val flap = sin(ms % 100000L * (0.0085f + 0.002f * rnd(i, 64)) + i * 1.9f)
            p.moveTo(x - s, y - s * 0.55f * flap); p.quadraticTo(x - s * 0.45f, y - s * (0.35f + 0.25f * flap), x, y)
            p.quadraticTo(x + s * 0.45f, y - s * (0.35f + 0.25f * flap), x + s, y - s * 0.55f * flap)
        }
        drawPath(p, col, style = Stroke(w * size * 0.17f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    /** Thin clouds sliding across at different speeds. */
    private fun clouds(n: Int, top: Float, gap: Float, col: Color, seconds: Float = 34f) {
        for (k in 0 until n) {
            val span = seconds * (1f + 0.35f * k)
            val x = w * (((ms / (span * 1000f)) + k * 0.41f) % 1f * 1.9f - 0.45f)
            val y = h * (top + gap * k)
            for ((dx, dy, r) in listOf(Triple(0f, 0f, 0.36f), Triple(0.16f, -0.012f, 0.22f), Triple(-0.17f, 0.008f, 0.20f)))
                scale(1f, 0.17f, Offset(x + w * dx, y + h * dy)) { orb(col, x + w * dx, y + h * dy, w * r) }
        }
    }

    /** Quietens the bright pictures behind a page of text; [base] is the page colour. Previews skip this. */
    fun soften(design: String, base: Color) {
        val k = when (design) {
            "quds", "mushaf" -> pick(0.36f, 0.22f)
            "madinah", "minarets", "palms" -> pick(0.28f, 0.18f)
            "kaaba" -> pick(0.24f, 0.42f)
            "sakura", "lanterns", "moon" -> pick(0.20f, 0.16f)
            "girih", "tasbih" -> pick(0.20f, 0.16f)
            else -> 0.05f
        }
        drawRect(base.a(k), Offset.Zero, Size(w, h))
    }

    /** A hill line across the screen, filled below. [crest] is the light along its top edge. */
    private fun hill(base: Float, ampIn: Float, k1: Float, k2: Float, phase: Float, dir: Float, fill: Color, crest: Color, depth: Float = 0.30f, floor: Float = 0f) {
        val amp = ampIn * (1f + 2.2f * voice + 0.25f * play)
        fun y(x: Float): Float { val u = x / w; return base + amp * sin(u * TAU * k1 + dir * t + phase) + amp * 0.45f * sin(u * TAU * k2 - 2f * dir * t + phase * 1.7f) }
        val top = Path()
        val step = w / 40f
        top.moveTo(0f, y(0f))
        for (i in 1..40) top.lineTo(i * step, y(i * step))
        val body = Path().apply { addPath(top); lineTo(w, h); lineTo(0f, h); close() }
        val f = fill.x(1f + 0.9f * voice)
        drawPath(body, Brush.verticalGradient(listOf(f, f.x(0.35f + floor), f.a(f.alpha * floor)), startY = base - amp * 1.4f, endY = base + h * depth))
        // Lit from the right: the crest fades out toward the shaded side.
        drawPath(top, Brush.horizontalGradient(listOf(crest.x(0.25f), crest, crest.x(0.45f)), 0f, w), style = Stroke(1.3f * density))
    }

    private val crest = Color.White.a(pick(0.16f, 0.75f))

    private fun dunes() {
        // Three ranges of sand under a low sun, the nearest one with wind ripples.
        orb(style.b.a(pick(0.20f, 0.20f) * (1f + voice)), w * 0.74f, h * 0.60f, w * 0.62f)
        drawCircle(cream.a(pick(0.16f, 0.55f)), w * 0.085f, Offset(w * 0.74f, h * (0.565f + 0.004f * dA)))
        birds(5, 19f, 0.30f, 0.48f, 0.020f, (if (dark) cream else shade).a(pick(0.45f, 0.55f)))
        hill(h * (0.64f + 0.008f * dA), h * 0.050f, 0.55f, 1.2f, 0.5f, 1f, orbB.x(1.9f), crest, floor = 0.10f)
        hill(h * (0.76f + 0.008f * dB), h * 0.050f, 0.7f, 1.5f, 2.4f, -1f, orbC.x(2.0f), crest, floor = 0.15f)
        hill(h * (0.88f + 0.008f * dA), h * 0.040f, 0.9f, 1.8f, 4.1f, 1f, orbA.x(2.2f), crest, floor = 0.30f)
        for (j in 0 until 5) {
            val y0 = h * (0.915f + 0.017f * j)
            val p = Path()
            for (i in 0..30) { val u = i / 30f; val yy = y0 + h * 0.006f * sin(u * TAU * 1.6f + t + j * 0.7f); if (i == 0) p.moveTo(0f, yy) else p.lineTo(w * u, yy) }
            drawPath(p, crest.x(0.45f - 0.06f * j), style = Stroke(1f * density))
        }
        // Sand lifted off the ridges by the wind, in low streaks.
        for (i in 0 until 14) {
            val p = (ms * (0.00009f + 0.00006f * rnd(i, 65)) + rnd(i, 66)) % 1f
            val x = w * (-0.2f + 1.4f * p); val y = h * (0.66f + 0.30f * rnd(i, 67) + 0.010f * sin(p * 14f + i))
            val len = w * (0.06f + 0.10f * rnd(i, 68)); val a = sin(p * PI.toFloat()) * pick(0.34f, 0.85f)
            drawLine(Brush.linearGradient(listOf(cream.a(0f), cream.a(a)), Offset(x - len, y), Offset(x, y)), Offset(x - len, y), Offset(x, y), 1.4f * density, StrokeCap.Round)
        }
    }

    private fun contour() {
        // Map lines around two slow hills: rings close in the middle and open out toward the edges.
        val cols = listOf(orbA, orbC, orbB)
        for (g in 0 until 2) {
            val cx = w * (if (g == 0) 0.22f + 0.03f * dA else 0.86f + 0.03f * dB)
            val cy = h * (if (g == 0) 0.30f else 0.74f)
            for (j in 0 until 9) {
                // The rings travel outward, one step at a time, so the map seems to breathe.
                val step = (ms % 9000L) / 9000f
                val r = w * (0.03f + 0.085f * (j + step))
                val p = Path()
                for (i in 0..80) {
                    val a = i / 80f * TAU
                    val wob = 1f + 0.10f * sin(a * 3f + t + (j + step) * 0.22f + g) + 0.06f * (1f + 2f * voice) * sin(a * 5f - 2f * t + (j + step) * 0.35f)
                    val x = cx + r * wob * cos(a) * 1.05f
                    val y = cy + r * wob * sin(a) * 1.25f
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                val main = (j - (ms / 9000L).toInt()).mod(4) == 0
                val fade = if (j == 0) step else if (j == 8) 1f - step else 1f
                drawPath(p, cols[((j - (ms / 9000L).toInt()).mod(12) / 2 + g) % 3].x((if (main) 2.6f else 1.5f) * (1f - 0.065f * (j + step)) * fade), style = Stroke((if (main) 1.8f else 1f) * density))
            }
        }
    }

    private fun veil() {
        // Sheer cloth hung in soft pleats, stirring in a slow breeze.
        val n = 11
        for (i in 0 until n) {
            val u = (i + 0.5f) / n
            val col = when (i % 3) { 0 -> orbA; 1 -> orbC; else -> orbB }
            val sway = w * 0.075f * (1f + 1.2f * voice)
            fun x(edge: Float, v: Float) = w * (u + edge * (0.055f + 0.035f * v)) + sway * v * sin(t * 2f + u * 5f + v * 2.6f)
            val p = Path()
            p.moveTo(x(-1f, 0f), -2f)
            for (k in 1..14) p.lineTo(x(-1f, k / 14f), h * k / 14f)
            for (k in 14 downTo 0) p.lineTo(x(1f, k / 14f), h * k / 14f)
            p.close()
            val a = col.x(1.25f + 0.5f * sin(t + i * 1.3f) + voice)
            val mid = x(0f, 0.5f)
            drawPath(p, Brush.horizontalGradient(listOf(a.a(0f), a, a.x(0.3f)), mid - w * 0.09f, mid + w * 0.09f))
            val fold = Path().apply { moveTo(x(0.15f, 0f), 0f); for (k in 1..14) lineTo(x(0.15f, k / 14f), h * k / 14f) }
            drawPath(fold, Color.White.a(pick(0.07f, 0.45f)), style = Stroke(1.2f * density))
        }
    }

    private fun rain() {
        // Mercy falling: three depths of rain, and rings where the drops meet the water.
        drawRect(Brush.verticalGradient(listOf(orbC.a(0f), orbC.x(1.8f)), h * 0.70f, h), Offset(0f, h * 0.70f), Size(w, h * 0.30f))
        for (i in 0 until 54) {
            val near = i % 3
            val speed = 0.00022f + near * 0.00014f
            val prog = (ms * speed * (1f + 0.15f * rnd(i)) + rnd(i, 1)) % 1f
            val x = w * (1.10f * rnd(i, 2)) - w * 0.05f * prog
            val y = h * (-0.10f + 1.05f * prog)
            val len = h * (0.022f + 0.022f * near) * (1f + 0.8f * voice)
            val col = if (i % 5 == 0) style.b else if (i % 2 == 0) style.a else style.c
            val a = pick(0.20f, 0.24f) + 0.13f * near
            val end = Offset(x, y)
            val start = Offset(x + len * 0.06f, y - len)
            drawLine(Brush.linearGradient(listOf(col.a(0f), col.a(a)), start, end), start, end, (0.9f + 0.5f * near) * density, StrokeCap.Round)
        }
        for (i in 0 until 9) {
            val life = (ms * 0.00042f + rnd(i, 3) * 7f)
            val turn = life.toInt()
            val p = life - turn
            val x = w * rnd(i * 31 + turn, 4)
            val y = h * (0.80f + 0.18f * rnd(i * 17 + turn, 5))
            val r = w * (0.01f + 0.075f * p) * (0.6f + (y / h - 0.8f) * 4f)
            drawOval(style.a.a((1f - p) * pick(0.55f, 0.5f)), Offset(x - r, y - r * 0.30f), Size(2f * r, 0.6f * r), style = Stroke(1.2f * density))
        }
    }

    private fun stars(n: Int, top: Float, bottom: Float, strength: Float) {
        // Three sets that twinkle in turn. Each set is one drawing call, so many stars cost little.
        val col = if (dark) Color.White else lerp(style.a, Color.Black, 0.15f)
        for (g in 0 until 3) {
            val pts = cache.keep("stars$n-$g-$top") { List(n / 3) { i -> Offset(w * rnd(i * 3 + g, 6), h * (top + (bottom - top) * rnd(i * 3 + g, 7))) } }
            val tw = 0.65f + 0.35f * sin(t * (4f + g) + g * 2.1f)
            drawPoints(pts, PointMode.Points, col.a(strength * tw * (1f - 0.22f * g)), (2.6f - 0.7f * g) * density, StrokeCap.Round)
        }
    }

    private fun sparkle(x: Float, y: Float, r: Float, col: Color) {
        val p = Path().apply {
            moveTo(x, y - r); quadraticTo(x, y, x + r, y); quadraticTo(x, y, x, y + r); quadraticTo(x, y, x - r, y); quadraticTo(x, y, x, y - r); close()
        }
        drawPath(p, col)
    }

    private fun nightSky() {
        // A clear night: the river of stars across the sky, bright ones breathing, now and then a falling star.
        val wheel = 7f * wave(80f)
        rotate(-32f + wheel, Offset(w * 0.5f, h * 0.42f)) {
            for (k in 0 until 4) {
                val y = h * (0.42f + 0.022f * sin(k * 2.3f))
                scale(1f, 0.20f + 0.05f * k, Offset(w * 0.5f, y)) {
                    orb((if (k % 2 == 0) style.c else style.a).a(pick(0.17f, 0.15f) * (1f + 0.7f * voice)), w * (0.05f + 0.30f * k), y, w * 0.62f)
                }
            }
        }
        // The whole sky wheels slowly around a point low on the page.
        rotate(wheel, Offset(w * 0.5f, h * 0.42f)) { stars(210, -0.08f, 1.08f, pick(0.75f, 0.42f)) }
        val river = cache.keep("river") {
            List(170) { i ->
                val u = rnd(i, 8) * 1.7f - 0.35f
                val off = (rnd(i, 9) + rnd(i, 10) + rnd(i, 11) - 1.5f) * 0.17f
                Offset(w * (u + off * 0.6f), h * (0.42f - (u - 0.5f) * 0.625f * w / h) + h * off * 0.75f)
            }
        }
        rotate(wheel, Offset(w * 0.5f, h * 0.42f)) { drawPoints(river, PointMode.Points, (if (dark) cream else style.a).a(pick(0.50f, 0.36f)), 1.3f * density, StrokeCap.Round) }
        for (i in 0 until 9) {
            val glow = 0.5f + 0.5f * sin(t * 4f + i * 1.9f)
            val x = w * (0.06f + 0.88f * rnd(i, 12)); val y = h * (0.03f + 0.90f * rnd(i, 13))
            orb((if (i % 3 == 0) style.b else style.c).a(pick(0.30f, 0.26f) * glow), x, y, w * 0.055f)
            sparkle(x, y, w * (0.013f + 0.012f * glow + 0.01f * voice), (if (dark) Color.White else lerp(style.b, Color.Black, 0.1f)).a(0.40f + 0.35f * glow))
        }
        val cycle = (ms % 5500L) / 5500f
        if (cycle < 0.20f) {
            val p = cycle / 0.20f
            val turn = (ms / 5500L).toInt()
            val sx = w * (0.35f + 0.55f * rnd(turn, 14)); val sy = h * (0.05f + 0.25f * rnd(turn, 15))
            val head = Offset(sx - w * 0.55f * p, sy + w * 0.36f * p)
            val tail = Offset(head.x + w * 0.20f, head.y - w * 0.131f)
            val col = if (dark) Color.White else style.b
            drawLine(Brush.linearGradient(listOf(col.a(0f), col.a(0.9f * sin(p * PI.toFloat()))), tail, head), tail, head, 1.8f * density, StrokeCap.Round)
        }
    }

    private fun moonOverSea() {
        // A full moon over calm water, its light broken into a moving path.
        val mx = w * 0.70f
        val my = h * 0.17f
        val sea = h * 0.66f
        stars(66, 0f, 0.55f, pick(0.55f, 0.20f))
        orb(style.c.a(pick(0.30f, 0.24f)), mx, my, w * (0.72f + 0.22f * voice))
        orb(cream.a(pick(0.28f, 0.75f)), mx, my, w * 0.24f)
        val r = w * 0.092f
        drawCircle(Brush.radialGradient(listOf(Color.White, cream, lerp(cream, style.c, 0.35f)), Offset(mx - r * 0.3f, my - r * 0.3f), r * 1.7f), r, Offset(mx, my), alpha = 0.96f)
        val sea1 = lerp(style.a, Color.Black, 0.45f).a(0.18f)
        for ((x, y, s) in listOf(Triple(-0.30f, -0.18f, 0.22f), Triple(0.28f, 0.22f, 0.28f), Triple(-0.05f, 0.45f, 0.14f), Triple(0.34f, -0.36f, 0.13f)))
            drawCircle(sea1, r * s, Offset(mx + r * x, my + r * y))
        for (k in 0 until 3) {
            val cx = w * (((ms / (26000f + k * 9000f)) + k * 0.41f) % 1.8f - 0.4f)
            val y = h * (0.20f + 0.075f * k)
            scale(1f, 0.16f, Offset(cx, y)) { orb(Color.White.a(pick(0.13f, 0.60f)), cx, y, w * (0.34f + 0.08f * k)) }
        }
        drawRect(Brush.verticalGradient(listOf(orbA.x(2.2f), orbC.x(1.4f), orbA.x(0.5f)), sea, h), Offset(0f, sea), Size(w, h - sea))
        drawLine(Brush.horizontalGradient(listOf(crest.x(0.3f), crest.x(1.8f), crest.x(0.4f)), 0f, w * 1.3f), Offset(0f, sea), Offset(w, sea), 1f * density)
        for (i in 0 until 26) {
            val d = i / 25f
            val y = sea + (h - sea) * (0.02f + 0.96f * d * d)
            val half = w * (0.035f + 0.17f * d) * (0.55f + 0.45f * sin(t * 6f + i * 1.7f)) * (1f + 0.6f * voice)
            val x = mx + w * 0.022f * (1f + 2f * d) * sin(t * 4f + i * 2.3f)
            drawLine((if (dark) cream else Color.White).a(pick(0.62f, 0.95f) * (1f - 0.55f * d)), Offset(x - half, y), Offset(x + half, y), (1f + 1.8f * d) * density, StrokeCap.Round)
        }
        for (i in 0 until 12) {
            val y = sea + (h - sea) * rnd(i, 16)
            val x = w * ((rnd(i, 17) + ms / 60000f * (0.6f + rnd(i, 18))) % 1.2f - 0.1f)
            drawLine(crest.x(0.55f), Offset(x, y), Offset(x + w * 0.07f, y), 1f * density, StrokeCap.Round)
        }
        // A dhow sailing past on the swell.
        val sail = (ms / 46000f + 0.25f) % 1f
        val bx = w * (1.15f - 1.3f * sail); val by = sea + h * 0.030f + h * 0.0035f * sin(t * 4f); val b = w * 0.075f
        rotate(3f * sin(t * 4f + 0.8f), Offset(bx, by)) {
            val hullCol = if (dark) Color(0xFF04100D) else lerp(shade, Color.White, 0.10f)
            drawPath(Path().apply { moveTo(bx - b, by - b * 0.16f); quadraticTo(bx, by + b * 0.42f, bx + b * 0.95f, by - b * 0.26f); lineTo(bx + b * 0.72f, by - b * 0.02f); quadraticTo(bx, by + b * 0.62f, bx - b * 0.72f, by + b * 0.12f); close() }, hullCol)
            drawLine(hullCol, Offset(bx - b * 0.05f, by + b * 0.2f), Offset(bx - b * 0.12f, by - b * 1.55f), 1.6f * density, StrokeCap.Round)
            drawPath(Path().apply { moveTo(bx - b * 0.80f, by - b * 0.42f); lineTo(bx + b * 0.42f, by - b * 1.95f); quadraticTo(bx + b * 0.62f, by - b * 0.95f, bx + b * 0.50f, by - b * 0.22f); quadraticTo(bx - b * 0.1f, by - b * 0.16f, bx - b * 0.80f, by - b * 0.42f); close() }, Brush.horizontalGradient(listOf(lerp(cream, style.b, 0.35f).a(0.95f), cream.a(0.98f)), bx - b, bx + b))
        }
    }

    private fun ridge(key: String, base: Float, height: Float, seed: Int, peak: Float? = null): Path = cache.keep("ridge$key") {
        // Broken mountain outline: big shapes first, then smaller ones on top.
        val n = 72
        Path().apply {
            moveTo(0f, h); 
            for (i in 0..n) {
                val u = i / n.toFloat()
                var v = 0f; var amp = 0.5f; var f = 3
                for (o in 0 until 4) { val q = u * f; val k = q.toInt(); val m = q - k; v += amp * (rnd(k + o * 91, seed) * (1 - m) + rnd(k + 1 + o * 91, seed) * m); amp *= 0.5f; f *= 2 }
                if (peak != null) {
                    // Steep on one side, a long shoulder on the other, rounded at the top.
                    val d = if (u < peak) (peak - u) * 1.75f else (u - peak) * 2.9f
                    val dome = 1f - d * d / (0.10f + d)
                    val shoulder = (1f - abs(u - peak + 0.27f) * 4.2f).coerceAtLeast(0f) * 0.20f
                    v = v * 0.30f + 0.95f * dome.coerceAtLeast(0f) + shoulder
                }
                lineTo(w * u, base - height * v)
            }
            lineTo(w, h); close()
        }
    }

    private fun mountain() {
        // The Mountain of Light: rays opening from behind the summit, mist resting between the ranges.
        val px = w * 0.60f
        val py = h * 0.475f
        val lit = 1f + 0.9f * voice
        orb(style.b.a(pick(0.34f, 0.36f) * lit), px, py, w * 0.95f)
        orb(cream.a(pick(0.20f, 0.80f) * lit), px, py, w * 0.36f)
        for (i in 0 until 8) {
            val ang = -PI.toFloat() * (0.10f + 0.80f * i / 7f) + 0.10f * sin(t + i * 0.7f)
            val len = h * (0.34f + 0.16f * rnd(i, 18)) * (0.80f + 0.25f * sin(t * 2f + i * 1.7f) + 0.35f * voice)
            val wide = 0.055f + 0.060f * rnd(i, 19)
            val p = Path().apply {
                moveTo(px, py); lineTo(px + len * cos(ang - wide), py + len * sin(ang - wide)); lineTo(px + len * cos(ang + wide), py + len * sin(ang + wide)); close()
            }
            drawPath(p, Brush.radialGradient(listOf(cream.a(pick(0.13f, 0.42f)), style.b.a(pick(0.05f, 0.10f)), style.b.a(0f)), Offset(px, py), len))
        }
        fun range(p: Path, y: Float, night: Float, day: Float) {
            val top = lerp(shade, style.b, if (dark) 0.10f else 0.25f)
            drawPath(p, Brush.verticalGradient(listOf(top.a(pick(night, day)), shade.a(pick(night, day))), y, y + h * 0.35f))
        }
        range(ridge("far", h * 0.66f, h * 0.11f, 21), h * 0.55f, 0.35f, 0.13f)
        val main = ridge("main", h * 0.74f, h * 0.24f, 22, 0.60f)
        range(main, h * 0.48f, 0.72f, 0.26f)
        drawPath(main, Brush.radialGradient(listOf(cream.a(pick(0.75f, 0.95f) * lit), cream.a(0f)), Offset(px, py), w * 0.34f), style = Stroke(1.5f * density, join = StrokeJoin.Round))
        for (k in 0 until 3) {
            val y = h * (0.70f + 0.07f * k)
            val x = w * (0.5f + 0.45f * sin(t * (1f + 0f * k) + k * 2.2f))
            scale(1f, 0.10f, Offset(x, y)) { orb((if (dark) lerp(style.c, Color.White, 0.5f) else Color.White).a(pick(0.20f, 0.85f)), x, y, w * 0.75f) }
        }
        birds(7, 23f, 0.20f, 0.36f, 0.017f, (if (dark) cream else shade).a(pick(0.55f, 0.60f)), 3)
        range(ridge("near", h * 0.90f, h * 0.13f, 24), h * 0.78f, 0.85f, 0.34f)
    }

    /** A pointed arch standing on [base]. */
    private fun arch(cx: Float, hw: Float, spring: Float, top: Float, base: Float, closed: Boolean = false) = Path().apply {
        moveTo(cx - hw, base); lineTo(cx - hw, spring)
        cubicTo(cx - hw, spring - (spring - top) * 0.62f, cx - hw * 0.30f, top + (spring - top) * 0.12f, cx, top)
        cubicTo(cx + hw * 0.30f, top + (spring - top) * 0.12f, cx + hw, spring - (spring - top) * 0.62f, cx + hw, spring)
        lineTo(cx + hw, base)
        if (closed) close()
    }

    private fun mihrab() {
        // The niche: arch within arch, light held inside, a lamp hanging at its heart.
        val cx = w * 0.5f
        val breathe = 0.5f + 0.5f * wave(16f)
        val lit = 0.8f + 0.3f * breathe + 0.9f * voice
        for (k in 0 until 5) {
            val hw = w * (0.47f - 0.075f * k)
            val spring = h * (0.40f + 0.055f * k)
            val top = h * (0.115f + 0.070f * k)
            val a = arch(cx, hw, spring, top, h * 1.02f, true)
            val glow = if (k % 2 == 0) style.b else style.a
            // Light passing from the outer arch to the inner one and starting again.
            val pass = (1f - abs((ms % 6000L) / 6000f * 7f - 1f - k)).coerceAtLeast(0f)
            drawPath(a, glow.a(pick(0.16f, 0.20f) * pass))
            drawPath(a, lerp(glow, Color.White, 0.5f).a(0.75f * pass), style = Stroke(3f * density))
            drawPath(a, Brush.verticalGradient(listOf(glow.a(pick(0.050f, 0.070f) * lit), glow.a(pick(0.11f, 0.13f) * lit), glow.a(0f)), top, h))
            val line = Brush.verticalGradient(listOf(lerp(glow, Color.White, 0.35f).a(pick(0.75f, 0.85f) * (1f - 0.10f * k)), glow.a(pick(0.22f, 0.32f))), top, h * 0.9f)
            drawPath(a, line, style = Stroke((if (k == 0) 2.2f else 1.2f) * density))
        }
        // Columns either side of the outer arch.
        for (s in intArrayOf(-1, 1)) {
            val x = cx + s * w * 0.47f
            drawLine(style.b.a(pick(0.35f, 0.40f)), Offset(x - w * 0.02f, h * 0.40f), Offset(x + w * 0.02f, h * 0.40f), 3f * density, StrokeCap.Round)
        }
        val top = h * (0.115f + 0.070f * 4)
        val swing = w * 0.038f * wave(6f)
        val ly = top + h * 0.115f
        val lamp = Offset(cx + swing, ly)
        val q = w * 0.062f
        drawLine(gold.a(0.60f), Offset(cx, top), Offset(lamp.x, ly - q * 1.9f), 1.1f * density)
        for (k in -1..1) drawLine(gold.a(0.60f), Offset(lamp.x, ly - q * 1.9f), Offset(lamp.x + k * q * 0.62f, ly - q * 0.95f), 1f * density)
        orb(style.b.a(pick(0.55f, 0.48f) * lit), lamp.x, ly, w * (0.26f + 0.10f * voice))
        // Flared neck, round body and a foot, as mosque lamps are blown.
        val lp = Path().apply {
            moveTo(lamp.x - q * 0.70f, ly - q); lineTo(lamp.x + q * 0.70f, ly - q)
            quadraticTo(lamp.x + q * 0.30f, ly - q * 0.62f, lamp.x + q * 0.36f, ly - q * 0.34f)
            cubicTo(lamp.x + q * 0.98f, ly - q * 0.10f, lamp.x + q * 0.92f, ly + q * 0.55f, lamp.x + q * 0.26f, ly + q * 0.74f)
            lineTo(lamp.x + q * 0.40f, ly + q * 0.95f); lineTo(lamp.x - q * 0.40f, ly + q * 0.95f); lineTo(lamp.x - q * 0.26f, ly + q * 0.74f)
            cubicTo(lamp.x - q * 0.92f, ly + q * 0.55f, lamp.x - q * 0.98f, ly - q * 0.10f, lamp.x - q * 0.36f, ly - q * 0.34f)
            quadraticTo(lamp.x - q * 0.30f, ly - q * 0.62f, lamp.x - q * 0.70f, ly - q); close()
        }
        drawPath(lp, Brush.radialGradient(listOf(Color.White.a(0.95f), lerp(gold, Color.White, 0.3f).a(0.90f), style.b.a(0.70f)), Offset(lamp.x, ly + q * 0.2f), q * 1.3f))
        drawPath(lp, gold, style = Stroke(1.2f * density, join = StrokeJoin.Round))
        drawLine(gold, Offset(lamp.x - q * 0.36f, ly - q * 0.34f), Offset(lamp.x + q * 0.36f, ly - q * 0.34f), 1.2f * density)
        drawLine(gold.a(0.8f), Offset(lamp.x - q * 0.80f, ly + q * 0.20f), Offset(lamp.x + q * 0.80f, ly + q * 0.20f), 1f * density)
        scale(1f, 0.18f, Offset(cx, h * 0.93f)) { orb(style.b.a(pick(0.40f, 0.36f) * lit), cx, h * 0.93f, w * 0.40f) }
    }

    private fun girih() {
        // Star-and-cross tilework, as on a carved screen, with light passing slowly behind it.
        val r = w / 6f
        fun star(cx: Float, cy: Float, rad: Float, p: Path) {
            for (i in 0 until 16) {
                val a = i * TAU / 16f
                val q = if (i % 2 == 0) rad else rad * 0.7654f
                val x = cx + q * cos(a); val y = cy + q * sin(a)
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
        }
        val rows = (h / (2f * r)).toInt() + 1
        val lines = cache.keep("girih") {
            Path().apply {
                for (j in 0..rows) for (i in 0..3) {
                    val cx = 2f * r * i; val cy = 2f * r * j
                    star(cx, cy, r, this); star(cx, cy, r * 0.62f, this)
                    // The small square at the middle of each cross.
                    val mx = cx + r; val my = cy + r; val q = r * 0.20f
                    moveTo(mx, my - q); lineTo(mx + q, my); lineTo(mx, my + q); lineTo(mx - q, my); close()
                }
            }
        }
        val fills = cache.keep("girihFill") { Path().apply { for (j in 0..rows) for (i in 0..3) star(2f * r * i, 2f * r * j, r * 0.62f, this) } }
        val small = cache.keep("girihSmall") { Path().apply { star(0f, 0f, r * 0.42f, this) } }
        val sweep = ((ms % 11000L) / 11000f) * 2.2f - 0.6f
        val from = Offset(w * (sweep - 0.55f), h * (sweep - 0.35f)); val to = Offset(w * (sweep + 0.55f), h * (sweep + 0.35f))
        val hot = (0.75f + 0.5f * voice)
        drawPath(fills, orbA.x(1.1f))
        drawPath(fills, Brush.linearGradient(listOf(style.b.a(0f), style.b.a(pick(0.34f, 0.34f) * hot), style.b.a(0f)), from, to))
        drawPath(lines, lerp(style.a, gold, 0.55f).a(pick(0.26f, 0.42f)), style = Stroke(1.1f * density, join = StrokeJoin.Round))
        drawPath(lines, Brush.linearGradient(listOf(gold.a(0f), lerp(gold, Color.White, 0.35f).a(hot), gold.a(0f)), from, to), style = Stroke(1.7f * density, join = StrokeJoin.Round))
        // A smaller star turns inside each large one, neighbours in opposite directions.
        for (j in 0..rows) for (i in 0..3) {
            val turn = (ms % 24000L) / 24000f * 360f * (if ((i + j) % 2 == 0) 1f else -1f)
            translate(2f * r * i, 2f * r * j) { rotate(turn, Offset.Zero) {
                drawPath(small, style.b.a(pick(0.16f, 0.22f) + 0.12f * sin(t * 2f + i + j * 1.3f)))
                drawPath(small, lerp(gold, Color.White, 0.2f).a(pick(0.55f, 0.70f)), style = Stroke(1.2f * density, join = StrokeJoin.Round))
            } }
        }
    }

    private fun lanterns() {
        // Ramadan lanterns on their chains, coloured glass lit from inside.
        val xs = floatArrayOf(0.13f, 0.39f, 0.64f, 0.88f)
        val drops = floatArrayOf(0.31f, 0.13f, 0.21f, 0.27f)
        val sizes = floatArrayOf(1.0f, 1.25f, 0.85f, 1.1f)
        for (i in 0 until 4) {
            val px = w * xs[i]; val ly = h * drops[i]; val s = w * 0.062f * sizes[i]
            val glass = when (i) { 0 -> style.b; 1 -> style.a; 2 -> style.c; else -> style.b }
            rotate(7.5f * wave(5.2f + i * 0.8f, i * 1.7f), Offset(px, 0f)) {
                val flick = 0.84f + 0.16f * wave(1.9f + 0.3f * i, i.toFloat())
                drawLine(gold.a(0.55f), Offset(px, 0f), Offset(px, ly - s * 2.15f), 1.2f * density)
                orb(glass.a(pick(0.42f, 0.34f) * flick * (1f + voice)), px, ly, s * 4.6f)
                drawCircle(gold.a(0.9f), s * 0.20f, Offset(px, ly - s * 2.15f), style = Stroke(1.4f * density))
                val cap = Path().apply { moveTo(px, ly - s * 1.98f); quadraticTo(px + s * 0.25f, ly - s * 1.35f, px + s * 0.85f, ly - s * 1.12f); lineTo(px - s * 0.85f, ly - s * 1.12f); quadraticTo(px - s * 0.25f, ly - s * 1.35f, px, ly - s * 1.98f); close() }
                val body = Path().apply { moveTo(px - s * 0.70f, ly - s * 1.05f); lineTo(px + s * 0.70f, ly - s * 1.05f); lineTo(px + s * 0.98f, ly + s * 0.10f); lineTo(px + s * 0.62f, ly + s * 1.12f); lineTo(px - s * 0.62f, ly + s * 1.12f); lineTo(px - s * 0.98f, ly + s * 0.10f); close() }
                drawPath(body, Brush.radialGradient(listOf(Color.White.a(0.95f * flick), lerp(glass, Color.White, 0.25f).a(0.85f), glass.a(0.55f)), Offset(px, ly + s * 0.15f), s * 1.35f))
                val metal = lerp(gold, Color.Black, 0.12f)
                drawPath(cap, Brush.verticalGradient(listOf(gold, metal), ly - s * 2f, ly - s * 1.1f))
                drawPath(body, metal, style = Stroke(1.6f * density, join = StrokeJoin.Round))
                for (k in intArrayOf(-1, 1)) {
                    drawPath(Path().apply { moveTo(px + k * s * 0.25f, ly - s * 1.05f); lineTo(px + k * s * 0.36f, ly + s * 0.10f); lineTo(px + k * s * 0.22f, ly + s * 1.12f) }, metal, style = Stroke(1f * density))
                }
                drawLine(metal, Offset(px - s * 0.98f, ly + s * 0.10f), Offset(px + s * 0.98f, ly + s * 0.10f), 1f * density)
                drawRoundRect(metal, Offset(px - s * 0.72f, ly + s * 1.10f), Size(s * 1.44f, s * 0.22f), CornerRadius(s * 0.1f))
                drawLine(gold.a(0.8f), Offset(px, ly + s * 1.32f), Offset(px, ly + s * 1.75f), 1.2f * density)
                drawCircle(gold, s * 0.10f, Offset(px, ly + s * 1.82f))
            }
        }
        scale(1f, 0.30f, Offset(w * 0.5f, h * 0.98f)) { orb(style.b.a(pick(0.26f, 0.26f) * (1f + voice)), w * 0.5f, h * 0.98f, w * 0.8f) }
    }

    private fun crescentShape(mx: Float, my: Float, r: Float, key: String) = cache.keep("hilal$key") {
        Path().apply {
            op(Path().apply { addOval(Rect(Offset(mx, my), r)) }, Path().apply { addOval(Rect(Offset(mx + r * 0.40f, my - r * 0.20f), r * 0.86f)) }, PathOperation.Difference)
        }
    }

    private fun crescent() {
        // The new moon seen at dusk, one star beside it, over quiet hills.
        val mx = w * 0.70f; val my = h * 0.18f; val r = w * 0.115f
        drawRect(Brush.verticalGradient(listOf(style.b.a(0f), style.b.a(pick(0.20f, 0.22f)), style.b.a(0f)), h * 0.38f, h * 0.88f), Offset(0f, h * 0.38f), Size(w, h * 0.50f))
        stars(48, 0f, 0.45f, pick(0.60f, 0.25f))
        orb(cream.a(pick(0.24f, 0.65f) * (1f + 0.6f * voice)), mx, my, w * 0.44f)
        drawCircle(cream.a(pick(0.05f, 0.20f)), r * 0.98f, Offset(mx, my))
        drawPath(crescentShape(mx, my, r, "sky"), Brush.linearGradient(listOf(Color.White, if (dark) cream else gold), Offset(mx - r, my - r), Offset(mx + r, my + r)))
        clouds(3, 0.22f, 0.11f, (if (dark) lerp(style.b, Color.White, 0.6f) else Color.White).a(pick(0.13f, 0.70f)), 24f)
        birds(6, 21f, 0.36f, 0.55f, 0.018f, (if (dark) cream else shade).a(pick(0.50f, 0.55f)), 5, leftward = true)
        val g = 0.6f + 0.4f * wave(3.2f)
        orb(cream.a(0.4f * g), mx + r * 1.05f, my - r * 0.35f, r * 0.8f)
        sparkle(mx + r * 1.05f, my - r * 0.35f, r * (0.20f + 0.07f * g), if (dark) Color.White else gold)
        hill(h * 0.71f, h * 0.030f, 0.45f, 1.0f, 0.4f, 0f, shade.a(pick(0.30f, 0.13f)), crest.x(0.7f), 0.4f, 0.8f)
        hill(h * 0.80f, h * 0.034f, 0.60f, 1.3f, 2.6f, 0f, shade.a(pick(0.45f, 0.17f)), crest.x(0.6f), 0.4f, 0.8f)
        hill(h * 0.90f, h * 0.026f, 0.80f, 1.6f, 4.4f, 0f, shade.a(pick(0.60f, 0.22f)), crest.x(0.5f), 0.4f, 0.9f)
    }

    private fun tasbih() {
        // Thirty-three beads on a slow swing; the light moves along them one at a time.
        val n = 33
        val sway = w * 0.075f * wave(7f)
        fun at(u: Float) = Offset(w * (0.06f + 0.88f * u) + sway * sin(PI.toFloat() * u), h * (-0.02f + 0.40f * 4f * u * (1f - u)))
        val cord = Path()
        for (k in 0..44) { val p = at(k / 44f); if (k == 0) cord.moveTo(p.x, p.y) else cord.lineTo(p.x, p.y) }
        drawPath(cord, gold.a(0.45f), style = Stroke(1.2f * density))
        val pos = (ms % (n * 900L)) / 900f
        val r = w * 0.0195f
        for (k in 0 until n) {
            // Each count draws the string on by one bead.
            val slide = ((pos - pos.toInt() - 0.55f) / 0.45f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
            val p = at((k + 0.5f - slide) / n)
            val gap = minOf(abs(k - pos), n - abs(k - pos))
            val on = (1f - gap).coerceAtLeast(0f)
            val big = r * (1f + 0.28f * on + 0.3f * on * voice)
            if (on > 0f) orb(style.b.a(0.60f * on), p.x, p.y, r * 6f)
            val base = lerp(style.a, style.b, 0.25f + 0.75f * on)
            drawCircle(Brush.radialGradient(listOf(lerp(base, Color.White, 0.65f), base, lerp(base, Color.Black, 0.55f)), Offset(p.x - big * 0.35f, p.y - big * 0.4f), big * 1.6f), big, p)
            drawCircle(Color.White.a(0.75f), big * 0.20f, Offset(p.x - big * 0.35f, p.y - big * 0.42f))
        }
        val m = at(0.5f)
        val lean = sway * 0.5f
        drawRoundRect(Brush.horizontalGradient(listOf(lerp(gold, Color.Black, 0.3f), lerp(gold, Color.White, 0.4f), lerp(gold, Color.Black, 0.3f)), m.x - w * 0.012f, m.x + w * 0.012f), Offset(m.x - w * 0.012f + lean * 0.1f, m.y + r), Size(w * 0.024f, h * 0.045f), CornerRadius(w * 0.012f))
        val ty = m.y + r + h * 0.045f
        drawCircle(gold, w * 0.015f, Offset(m.x + lean * 0.15f, ty + w * 0.012f))
        for (k in -4..4) {
            val top = Offset(m.x + lean * 0.15f, ty + w * 0.022f)
            val p = Path().apply { moveTo(top.x, top.y); quadraticTo(top.x + k * w * 0.007f, top.y + h * 0.025f, top.x + k * w * 0.0065f + lean * 0.5f, top.y + h * 0.065f) }
            drawPath(p, style.b.a(0.85f), style = Stroke(1.5f * density, cap = StrokeCap.Round))
        }
    }

    /** A dome with its pointed crown and finial. */
    private fun domePath(cx: Float, base: Float, r: Float, tall: Float = 1.15f, bulge: Float = 1.16f) = Path().apply {
        moveTo(cx - r * 0.92f, base)
        cubicTo(cx - r * bulge, base - r * 0.50f * tall, cx - r * 0.66f, base - r * 1.02f * tall, cx, base - r * 1.22f * tall)
        cubicTo(cx + r * 0.66f, base - r * 1.02f * tall, cx + r * bulge, base - r * 0.50f * tall, cx + r * 0.92f, base)
        close()
    }

    private fun finial(cx: Float, y: Float, s: Float, col: Color) {
        drawLine(col, Offset(cx, y + s * 0.2f), Offset(cx, y - s * 1.1f), 1.3f * density, StrokeCap.Round)
        drawCircle(col, s * 0.17f, Offset(cx, y - s * 0.35f))
        val m = Offset(cx, y - s * 1.55f)
        drawArc(col, -50f, 280f, false, Offset(m.x - s * 0.42f, m.y - s * 0.42f), Size(s * 0.84f, s * 0.84f), style = Stroke(1.5f * density, cap = StrokeCap.Round))
    }

    private fun minaretPath(cx: Float, base: Float, height: Float, mw: Float) = Path().apply {
        // Tiers from the ground up, then the pointed cap.
        addRect(Rect(cx - mw * 0.62f, base - height * 0.55f, cx + mw * 0.62f, base))
        addRect(Rect(cx - mw, base - height * 0.575f, cx + mw, base - height * 0.55f))
        addRect(Rect(cx - mw * 0.48f, base - height * 0.82f, cx + mw * 0.48f, base - height * 0.57f))
        addRect(Rect(cx - mw * 0.82f, base - height * 0.84f, cx + mw * 0.82f, base - height * 0.82f))
        addRect(Rect(cx - mw * 0.32f, base - height * 0.92f, cx + mw * 0.32f, base - height * 0.83f))
        moveTo(cx - mw * 0.42f, base - height * 0.92f); quadraticTo(cx - mw * 0.36f, base - height * 0.965f, cx, base - height); quadraticTo(cx + mw * 0.36f, base - height * 0.965f, cx + mw * 0.42f, base - height * 0.92f); close()
    }

    private fun minarets() {
        // A city at Maghrib: domes and minarets in two distances, windows coming alight.
        orb(style.b.a(pick(0.40f, 0.42f) * (1f + 0.6f * voice)), w * 0.5f, h * 0.80f, w * 1.05f)
        drawCircle(Brush.verticalGradient(listOf(cream.a(pick(0.80f, 0.95f)), style.b.a(pick(0.55f, 0.65f))), h * 0.60f, h * 0.76f), w * 0.15f, Offset(w * 0.5f, h * 0.685f))
        fun city(key: String, base: Float, k: Float, dx: Float, col: Brush) {
            val p = cache.keep("city$key") {
                val parts = mutableListOf<Path>()
                fun part(p: Path) { parts += p }
                fun box(r: Rect) = part(Path().apply { this.addRect(r) })
                run {
                    box(Rect(-w * 0.1f, base, w * 1.1f, h))
                    box(Rect(w * (0.5f - 0.23f * k), base - h * 0.045f * k, w * (0.5f + 0.23f * k), base + 2f))
                    part(domePath(w * 0.50f, base - h * 0.044f * k, w * 0.150f * k))
                    part(domePath(w * 0.24f, base + 1f, w * 0.075f * k)); part(domePath(w * 0.76f, base + 1f, w * 0.075f * k))
                    part(domePath(w * 0.02f, base + 1f, w * 0.10f * k)); part(domePath(w * 0.985f, base + 1f, w * 0.10f * k))
                    part(minaretPath(w * 0.125f, base + 1f, h * 0.30f * k, w * 0.030f * k)); part(minaretPath(w * 0.875f, base + 1f, h * 0.30f * k, w * 0.030f * k))
                    part(minaretPath(w * 0.335f, base + 1f, h * 0.20f * k, w * 0.022f * k)); part(minaretPath(w * 0.665f, base + 1f, h * 0.20f * k, w * 0.022f * k))
                }
                // Joined into one outline, so overlapping parts do not cut holes in each other.
                parts.reduce { a, b -> Path().apply { op(a, b, PathOperation.Union) } }
            }
            translate(dx, 0f) { drawPath(p, col) }
        }
        clouds(2, 0.50f, 0.10f, (if (dark) style.b else Color.White).a(pick(0.12f, 0.55f)), 28f)
        birds(9, 17f, 0.40f, 0.56f, 0.017f, (if (dark) lerp(shade, style.b, 0.35f) else shade).a(pick(0.95f, 0.75f)), 7)
        city("far", h * 0.80f, 0.68f, w * 0.10f + w * 0.02f * dA, Brush.verticalGradient(listOf(shade.a(pick(0.42f, 0.16f)), shade.a(pick(0.22f, 0.06f))), h * 0.60f, h * 0.90f))
        city("near", h * 0.875f, 1f, 0f, Brush.verticalGradient(listOf(shade.a(pick(0.92f, 0.36f)), shade.a(pick(0.80f, 0.22f))), h * 0.60f, h))
        finial(w * 0.5f, h * 0.875f - h * 0.044f - w * 0.150f * 1.40f, w * 0.022f, gold.a(0.9f))
        for (i in 0 until 26) {
            val on = 0.5f + 0.5f * sin(t * 3f + i * 2.4f)
            val x = w * (0.03f + 0.94f * rnd(i, 25)); val y = h * (0.893f + 0.09f * rnd(i, 26)); val s = w * 0.0075f
            drawPath(arch(x, s, y, y - s * 1.5f, y + s * 1.8f, true), gold.a(pick(0.30f, 0.45f) + 0.55f * on))
        }
    }

    private fun madinah() {
        // The Green Dome of the Prophet's Mosque beside its minaret, over the row of arches.
        val base = h * 0.825f
        orb(cream.a(pick(0.22f, 0.70f) * (1f + 0.7f * voice)), w * 0.42f, h * 0.60f, w * 0.75f)
        orb(style.b.a(pick(0.22f, 0.26f)), w * 0.42f, h * 0.70f, w * 0.60f)
        stars(36, 0f, 0.40f, pick(0.55f, 0.15f))
        val stone = if (dark) Color(0xFF2B3A36) else Color(0xFFF3E9D6)
        val stoneLow = if (dark) Color(0xFF111B18) else Color(0xFFD9CDB5)
        val line = if (dark) gold.a(0.45f) else Color(0xFF8A7650).a(0.65f)
        fun tower(cx: Float, height: Float, mw: Float) {
            val p = minaretPath(cx, base, height, mw)
            drawPath(p, Brush.horizontalGradient(listOf(stoneLow, stone, stoneLow), cx - mw, cx + mw))
            for (k in floatArrayOf(0.5625f, 0.83f)) drawLine(line, Offset(cx - mw, base - height * k), Offset(cx + mw, base - height * k), 1.4f * density)
            finial(cx, base - height, mw * 0.62f, gold)
            orb(Color(0xFF7CF2B4).a(0.40f * (0.7f + 0.3f * wave(4f))), cx, base - height * 0.87f, mw * 3.2f)
        }
        tower(w * 0.845f, h * 0.42f, w * 0.040f)
        tower(w * 0.055f, h * 0.31f, w * 0.032f)
        // Drum and dome.
        val cx = w * 0.42f; val r = w * 0.185f; val drum = base - h * 0.052f
        drawRect(Brush.horizontalGradient(listOf(stoneLow, stone, stoneLow), cx - r, cx + r), Offset(cx - r * 0.93f, drum - h * 0.034f), Size(r * 1.86f, h * 0.06f))
        for (k in -3..3) { val x = cx + k * r * 0.25f; drawPath(arch(x, r * 0.065f, drum - h * 0.012f, drum - h * 0.024f, drum + h * 0.004f, true), (if (dark) gold else Color(0xFF6B5A38)).a(0.75f)) }
        val dBase = drum - h * 0.033f
        val dome = domePath(cx, dBase, r, 1.12f, 1.05f)
        drawPath(dome, Brush.radialGradient(listOf(Color(0xFF5FD39A), Color(0xFF1E9A62), Color(0xFF0A5135)), Offset(cx - r * 0.38f, dBase - r * 0.95f), r * 1.75f))
        clipPath(dome) {
            for (k in -4..4) {
                val u = k / 4.6f
                val rib = Path().apply { moveTo(cx + r * 0.95f * u, dBase); cubicTo(cx + r * 1.08f * u, dBase - r * 0.55f, cx + r * 0.70f * u, dBase - r * 1.12f, cx, dBase - r * 1.36f) }
                drawPath(rib, Color(0xFF06402A).a(0.45f), style = Stroke(1.1f * density))
            }
        }
        finial(cx, dBase - r * 1.37f, r * 0.22f, gold)
        birds(6, 15f, 0.42f, 0.56f, 0.019f, (if (dark) Color.White else lerp(shade, Color.White, 0.15f)).a(pick(0.80f, 0.70f)), 9)
        birds(4, 21f, 0.50f, 0.62f, 0.014f, (if (dark) Color.White else shade).a(pick(0.60f, 0.55f)), 11, leftward = true)
        // The long arcade in front.
        drawRect(Brush.verticalGradient(listOf(stone, stoneLow), base - h * 0.05f, h), Offset(0f, base - h * 0.05f), Size(w, h - base + h * 0.05f))
        drawLine(line, Offset(0f, base - h * 0.05f), Offset(w, base - h * 0.05f), 2f * density)
        val n = 9
        for (k in 0 until n) {
            val x = w * (k + 0.5f) / n; val hw = w / n * 0.36f
            val a = arch(x, hw, base + h * 0.012f, base - h * 0.028f, h * 1.02f, true)
            drawPath(a, Brush.verticalGradient(listOf(style.b.a(pick(0.85f, 0.70f) * (0.75f + 0.25f * sin(t * 3f + k) + 0.4f * voice)), (if (dark) Color(0xFF07110E) else Color(0xFFD9C08A)).a(0.75f)), base - h * 0.03f, h * 0.97f))
            drawPath(a, line, style = Stroke(1.2f * density))
        }
    }

    private fun quds() {
        // The Dome of the Rock in Al-Quds: gold dome, tiled octagon, olive trees and hills around it.
        val base = h * 0.845f; val cx = w * 0.5f
        orb(cream.a(pick(0.26f, 0.75f) * (1f + 0.7f * voice)), cx, h * 0.62f, w * 0.80f)
        hill(h * 0.735f, h * 0.018f, 0.7f, 1.7f, 1.2f, 0f, shade.a(pick(0.35f, 0.12f)), crest.x(0.4f), 0.35f, 0.7f)
        hill(h * 0.785f, h * 0.014f, 0.9f, 2.1f, 3.6f, 0f, shade.a(pick(0.45f, 0.14f)), crest.x(0.4f), 0.35f, 0.7f)
        val r = w * 0.195f
        val wallTop = base - h * 0.088f
        // Octagon: the front face and the two that turn away.
        val fx = w * 0.170f; val sx = w * 0.325f
        val tile = if (dark) Color(0xFF1C4F7A) else Color(0xFF3E86B8)
        val marble = if (dark) Color(0xFF9FB0B2) else Color(0xFFF7F3EA)
        fun face(x0: Float, x1: Float, drop0: Float, drop1: Float, dim: Float) {
            fun q(a: Float, b: Float) = Path().apply { moveTo(x0, a + drop0); lineTo(x1, a + drop1); lineTo(x1, b + drop1); lineTo(x0, b + drop0); close() }
            val mid = base - h * 0.036f
            drawPath(q(wallTop, mid), lerp(tile, Color.Black, dim)); drawPath(q(mid, base), lerp(marble, Color.Black, dim + if (dark) 0.30f else 0f))
            drawPath(q(wallTop, wallTop + h * 0.010f), lerp(gold, Color.Black, dim)); drawPath(q(mid, mid + h * 0.003f), lerp(gold, Color.Black, dim))
        }
        val dy = -h * 0.012f
        face(cx - sx, cx - fx, dy, 0f, 0.30f); face(cx + fx, cx + sx, 0f, dy, 0.38f); face(cx - fx, cx + fx, 0f, 0f, 0f)
        for (k in -2..2) {
            val x = cx + k * fx * 0.385f; val hw = fx * 0.125f
            val a = arch(x, hw, wallTop + h * 0.036f, wallTop + h * 0.018f, base - h * (if (k == 0) 0.004f else 0.040f), true)
            drawPath(a, Brush.verticalGradient(listOf(style.b.a(0.95f), lerp(tile, Color.Black, 0.55f)), wallTop + h * 0.018f, base)); drawPath(a, gold.a(0.85f), style = Stroke(1f * density))
        }
        for (s in intArrayOf(-1, 1)) for (k in 0 until 3) {
            val x = cx + s * (fx + (sx - fx) * (0.20f + 0.30f * k)); val d = dy * (0.20f + 0.30f * k)
            drawPath(arch(x, fx * 0.075f, wallTop + h * 0.036f + d, wallTop + h * 0.021f + d, base - h * 0.042f + d, true), style.b.a(0.65f))
        }
        // Drum and golden dome.
        val dTop = wallTop - h * 0.040f
        drawRect(Brush.horizontalGradient(listOf(lerp(tile, Color.Black, 0.45f), lerp(tile, Color.White, 0.15f), lerp(tile, Color.Black, 0.45f)), cx - r, cx + r), Offset(cx - r * 0.93f, dTop), Size(r * 1.86f, wallTop - dTop))
        for (k in -4..4) { val x = cx + r * 0.90f * sin(k * 0.34f); drawPath(arch(x, r * 0.05f * cos(k * 0.30f), dTop + h * 0.018f, dTop + h * 0.010f, wallTop - h * 0.007f, true), gold.a(0.85f)) }
        val dome = domePath(cx, dTop, r, 1.02f, 1.02f)
        drawPath(dome, Brush.radialGradient(listOf(Color(0xFFFFF3C4), Color(0xFFF2B830), Color(0xFF9A6410)), Offset(cx - r * 0.35f, dTop - r * 0.85f), r * 1.8f))
        clipPath(dome) {
            val g = ((ms % 7000L) / 7000f) * 3.4f - 1.7f
            drawRect(Brush.linearGradient(listOf(Color.White.a(0f), Color.White.a(0.45f), Color.White.a(0f)), Offset(cx + r * (g - 0.35f), dTop - r), Offset(cx + r * (g + 0.35f), dTop - r * 0.7f)), Offset(cx - r * 1.3f, dTop - r * 1.4f), Size(r * 2.6f, r * 1.5f))
            for (k in -4..4) { val u = k / 4.6f; drawPath(Path().apply { moveTo(cx + r * 0.95f * u, dTop); cubicTo(cx + r * 1.05f * u, dTop - r * 0.5f, cx + r * 0.70f * u, dTop - r * 1.02f, cx, dTop - r * 1.24f) }, Color(0xFF7A4B08).a(0.30f), style = Stroke(1f * density)) }
        }
        finial(cx, dTop - r * 1.25f, r * 0.20f, gold)
        birds(6, 16f, 0.40f, 0.55f, 0.019f, (if (dark) Color.White else shade).a(pick(0.80f, 0.65f)), 13)
        birds(3, 23f, 0.50f, 0.62f, 0.014f, (if (dark) cream else shade).a(pick(0.60f, 0.50f)), 15, leftward = true)
        // Platform, steps and olive trees.
        val plat = if (dark) Color(0xFF16211F) else Color(0xFFE9DFC9)
        drawRect(Brush.verticalGradient(listOf(plat, (if (dark) lerp(plat, Color.Black, 0.35f) else lerp(plat, style.a, 0.22f)).a(0.80f)), base, h), Offset(0f, base), Size(w, h - base))
        for (k in 0 until 5) drawLine(crest.x(0.75f), Offset(cx - w * (0.14f + 0.022f * k), base + h * 0.012f * (k + 1)), Offset(cx + w * (0.14f + 0.022f * k), base + h * 0.012f * (k + 1)), 1.2f * density)
        for ((x, s) in listOf(0.055f to 1.0f, 0.955f to 1.1f, 0.165f to 0.62f, 0.855f to 0.58f)) olive(w * x, base + h * 0.012f * s, w * 0.095f * s, x * 9f)
    }

    private fun olive(x: Float, base: Float, s: Float, ph: Float) {
        val sw = s * 0.13f * wave(5f, ph)
        drawPath(Path().apply { moveTo(x - s * 0.10f, base); quadraticTo(x, base - s * 0.5f, x + sw - s * 0.05f, base - s); lineTo(x + sw + s * 0.06f, base - s); quadraticTo(x + s * 0.02f, base - s * 0.5f, x + s * 0.12f, base); close() }, lerp(shade, Color(0xFF5B4630), 0.45f))
        val leaf = lerp(Color(0xFF6E8B4E), Color.Black, if (dark) 0.62f else 0.12f)
        for ((dx, dy, r) in listOf(Triple(-0.42f, -1.05f, 0.44f), Triple(0.40f, -1.10f, 0.46f), Triple(0f, -1.42f, 0.52f), Triple(-0.05f, -1.0f, 0.46f)))
            drawCircle(Brush.radialGradient(listOf(lerp(leaf, cream, 0.28f), leaf), Offset(x + sw + s * (dx - 0.12f), base + s * (dy - 0.15f)), s * r), s * r, Offset(x + sw + s * dx, base + s * dy))
    }

    private fun kiswah() {
        // Black-and-gold brocade: rows of woven script passing each other, with a sheen crossing the cloth.
        val layout = textMeasurer.measure("لَا إِلَٰهَ إِلَّا ٱللَّهُ", TextStyle(fontFamily = QuranFont, fontSize = (w * 0.066f).toSp()))
        val tileW = layout.size.width + w * 0.11f
        val rowH = layout.size.height * 0.80f + h * 0.016f
        val rows = (h / rowH).toInt() + 2
        val sheen = ((ms % 9000L) / 9000f) * 1.8f - 0.4f
        val base = pick(0.32f, 0.42f) * (1f + 0.6f * voice)
        val thread = if (dark) gold else lerp(gold, Color(0xFF7A5200), 0.35f)
        for (r in 0 until rows) {
            // The cloth ripples as if a hand had brushed it.
            val y = r * rowH + rowH * 0.13f * sin(t * 3f + r * 0.75f)
            val near = 1f - abs(y / h - sheen) * 3.2f
            val a = (base + 0.42f * near.coerceAtLeast(0f)).coerceAtMost(0.85f)
            val off = ((ms % 26000L) / 26000f * tileW * (if (r % 2 == 0) 1f else -1f)) + (if (r % 2 == 0) 0f else tileW / 2f)
            var x = -tileW + (off % tileW)
            while (x < w) {
                drawText(layout, color = thread, topLeft = Offset(x, y - layout.size.height * 0.10f), alpha = a)
                val d = Offset(x - w * 0.055f, y + rowH * 0.5f); val q = w * 0.011f
                drawPath(Path().apply { moveTo(d.x, d.y - q); lineTo(d.x + q, d.y); lineTo(d.x, d.y + q); lineTo(d.x - q, d.y); close() }, thread.a(a))
                x += tileW
            }
            for (k in 0..1) drawLine(thread.a(a * (0.65f - 0.25f * k)), Offset(0f, y + rowH - 3f * density * k), Offset(w, y + rowH - 3f * density * k), 1f * density)
        }
    }

    private fun mushaf() {
        // An open mushaf on its stand, light rising from the pages.
        val cx = w * 0.5f; val y = h * 0.760f; val pw = w * 0.36f
        val lit = 0.80f + 0.20f * wave(9f) + 0.8f * voice
        val beam = Path().apply { moveTo(cx - pw * 0.75f, y); lineTo(cx - w * 0.62f, 0f); lineTo(cx + w * 0.62f, 0f); lineTo(cx + pw * 0.75f, y); close() }
        drawPath(beam, Brush.verticalGradient(listOf(cream.a(0f), cream.a(pick(0.13f, 0.40f) * lit), cream.a(pick(0.32f, 0.75f) * lit)), 0f, y))
        for (i in 0 until 7) {
            val u = (i - 3) / 3f
            val k = 0.5f + 0.5f * sin(t * 4f + i * 1.9f)
            val top = Offset(cx + w * 0.62f * u, h * 0.04f); val foot = Offset(cx + pw * 0.55f * u, y)
            drawLine(Brush.linearGradient(listOf(cream.a(0f), (if (dark) cream else gold).a(pick(0.20f, 0.30f) * k * lit)), top, foot), top, foot, (3f + 7f * k) * density)
        }
        orb(style.b.a(pick(0.45f, 0.40f) * lit), cx, y, w * 0.62f)
        // Crossed stand.
        val wood = lerp(Color(0xFF8A5A2B), Color.Black, if (dark) 0.35f else 0.05f)
        for (s in intArrayOf(-1, 1)) {
            val leg = Path().apply { moveTo(cx - s * pw * 0.62f, y + h * 0.004f); lineTo(cx - s * pw * 0.44f, y + h * 0.004f); lineTo(cx + s * pw * 0.55f, y + h * 0.135f); lineTo(cx + s * pw * 0.33f, y + h * 0.135f); close() }
            drawPath(leg, Brush.linearGradient(listOf(lerp(wood, cream, 0.22f), wood), Offset(cx - s * pw * 0.6f, y), Offset(cx + s * pw * 0.5f, y + h * 0.13f)))
            drawPath(leg, gold.a(0.45f), style = Stroke(1f * density))
        }
        // Cover, page edges and the two pages, curving down into the spine.
        fun page(s: Int, lift: Float) = Path().apply {
            moveTo(cx, y + h * 0.010f - lift)
            cubicTo(cx + s * pw * 0.25f, y - h * 0.034f - lift, cx + s * pw * 0.70f, y - h * 0.030f - lift, cx + s * pw, y - h * 0.012f - lift)
            lineTo(cx + s * pw * 1.05f, y + h * 0.030f - lift)
            cubicTo(cx + s * pw * 0.72f, y + h * 0.010f - lift, cx + s * pw * 0.26f, y + h * 0.008f - lift, cx, y + h * 0.052f - lift); close()
        }
        for (s in intArrayOf(-1, 1)) {
            drawPath(page(s, -h * 0.010f), lerp(Color(0xFF0F5C43), Color.Black, 0.15f)); drawPath(page(s, -h * 0.010f), gold.a(0.8f), style = Stroke(1.2f * density))
            for (k in 3 downTo 1) drawPath(page(s, -h * 0.0022f * k), lerp(cream, Color(0xFFB79A62), 0.16f * k))
            val p = page(s, 0f)
            drawPath(p, Brush.horizontalGradient(if (s > 0) listOf(Color(0xFFD9C08A), Color(0xFFFFFBEF), Color(0xFFFFF4D6)) else listOf(Color(0xFFFFF4D6), Color(0xFFFFFBEF), Color(0xFFD9C08A)), if (s > 0) cx else cx - pw, if (s > 0) cx + pw else cx))
            for (k in 0 until 5) {
                val d = h * (0.0045f + 0.0065f * k)
                val l = Path().apply { moveTo(cx + s * pw * 0.13f, y - h * 0.004f + d); cubicTo(cx + s * pw * 0.32f, y - h * 0.023f + d, cx + s * pw * 0.68f, y - h * 0.021f + d, cx + s * pw * (0.92f + 0.008f * k), y - h * 0.008f + d) }
                drawPath(l, Color(0xFF4A3B22).a(0.55f), style = Stroke(1.3f * density, cap = StrokeCap.Round))
            }
            drawPath(p, gold.a(0.55f), style = Stroke(1f * density))
        }
        // Every few seconds a page turns, from the left to the right as an Arabic book is read.
        val leaf = ((ms % 7000L) / 7000f - 0.55f) / 0.45f
        if (leaf > 0f) {
            val e = leaf * leaf * (3f - 2f * leaf)
            val c = -cos(e * PI.toFloat()); val lift = h * 0.075f * sin(e * PI.toFloat())
            val tip = cx + pw * c
            val turning = Path().apply {
                moveTo(cx, y + h * 0.010f)
                quadraticTo(cx + pw * c * 0.45f, y - h * 0.030f - lift * 0.75f, tip, y - h * 0.012f - lift)
                lineTo(cx + pw * 1.05f * c, y + h * 0.030f - lift * 0.86f)
                quadraticTo(cx + pw * c * 0.45f, y + h * 0.012f - lift * 0.62f, cx, y + h * 0.052f); close()
            }
            drawPath(turning, Brush.horizontalGradient(listOf(Color(0xFFE2CC9A), Color(0xFFFFFBEF)), minOf(cx, tip) - 1f, maxOf(cx, tip) + 1f))
            drawPath(turning, gold.a(0.7f), style = Stroke(1.1f * density))
        }
        for (i in 0 until 16) {
            val p = (ms * (0.000045f + 0.00003f * rnd(i, 27)) + rnd(i, 28)) % 1f
            val x = cx + (pw * 1.5f * (rnd(i, 29) - 0.5f)) * (1f + 0.9f * p) + w * 0.02f * sin(p * 9f + i)
            drawCircle((if (dark) cream else gold).a(0.85f * sin(p * PI.toFloat())), (0.9f + 1.1f * rnd(i, 30)) * density, Offset(x, y - h * 0.03f - h * 0.62f * p))
        }
    }

    private fun palms() {
        // Date palms at an oasis in the last light.
        val sx = w * 0.56f; val horizon = h * 0.80f
        orb(style.b.a(pick(0.42f, 0.42f) * (1f + 0.6f * voice)), sx, h * 0.72f, w * 0.95f)
        drawCircle(Brush.verticalGradient(listOf(cream.a(pick(0.85f, 0.95f)), style.b.a(pick(0.55f, 0.65f))), h * 0.61f, h * 0.76f), w * 0.135f, Offset(sx, h * 0.69f))
        hill(horizon, h * 0.012f, 0.6f, 1.3f, 0.9f, 0f, shade.a(pick(0.50f, 0.18f)), crest.x(0.5f), 0.2f, 0.6f)
        for (i in 0 until 14) {
            val d = i / 13f; val y = h * (0.835f + 0.15f * d * d)
            val half = w * (0.05f + 0.10f * d) * (0.6f + 0.4f * sin(t * 5f + i * 1.9f))
            drawLine(cream.a(pick(0.42f, 0.85f) * (1f - 0.5f * d)), Offset(sx - half, y), Offset(sx + half, y), (1f + 1.5f * d) * density, StrokeCap.Round)
        }
        birds(6, 18f, 0.44f, 0.60f, 0.019f, (if (dark) lerp(shade, style.b, 0.35f) else shade).a(pick(0.95f, 0.75f)), 17)
        val ink = shade.a(pick(0.94f, 0.46f))
        fun palm(x: Float, topY: Float, lean: Float, sc: Float, ph: Float) {
            val tx = x + lean
            val foot = h * 1.01f; val tw = w * 0.011f * sc
            val trunk = cache.keep("trunk$x") {
                Path().apply {
                    moveTo(x - tw * 1.5f, foot); quadraticTo(x + lean * 0.15f - tw, (foot + topY) / 2f, tx - tw * 0.7f, topY); lineTo(tx + tw * 0.7f, topY)
                    quadraticTo(x + lean * 0.15f + tw, (foot + topY) / 2f, x + tw * 1.5f, foot); close()
                }
            }
            // The fronds are worked out once; the breeze only turns them a little.
            val crown = cache.keep("crown$x") {
                Path().apply {
                    for (k in 0 until 11) {
                        val ang = -PI.toFloat() * (-0.12f + 1.24f * k / 10f)
                        val len = w * (0.215f + 0.030f * (1f - abs(k - 5) / 5f)) * sc
                        val c1 = Offset(tx + len * 0.52f * cos(ang), topY + len * 0.75f * sin(ang) - len * 0.18f)
                        val e = Offset(tx + len * cos(ang) * 1.04f + len * 0.10f * (k - 5) / 5f * -1f, topY + len * sin(ang) * 0.95f + len * 0.28f)
                        moveTo(tx, topY); quadraticTo(c1.x, c1.y, e.x, e.y)
                        for (m in 3..14) {
                            val u = m / 14f; val v = 1f - u
                            val px = v * v * tx + 2f * v * u * c1.x + u * u * e.x; val py = v * v * topY + 2f * v * u * c1.y + u * u * e.y
                            val gx = 2f * v * (c1.x - tx) + 2f * u * (e.x - c1.x); val gy = 2f * v * (c1.y - topY) + 2f * u * (e.y - c1.y)
                            val g = kotlin.math.sqrt(gx * gx + gy * gy).coerceAtLeast(1f)
                            val ll = len * 0.20f * sin(PI.toFloat() * (0.20f + 0.75f * u))
                            for (d in intArrayOf(-1, 1)) {
                                moveTo(px, py)
                                lineTo(px + ll * (0.80f * gx / g - d * 0.55f * gy / g), py + ll * (0.80f * gy / g + d * 0.55f * gx / g) + ll * 0.28f)
                            }
                        }
                    }
                }
            }
            drawPath(trunk, ink)
            rotate(5f * wave(5.5f, ph) + 1.5f * wave(2.3f, ph), Offset(tx, topY)) { drawPath(crown, ink, style = Stroke(w * 0.0052f * sc, cap = StrokeCap.Round)) }
            for (k in -1..1) drawCircle(lerp(shade, style.b, 0.55f).a(0.9f), w * 0.011f * sc, Offset(tx + k * w * 0.016f * sc, topY + w * 0.020f * sc))
        }
        palm(w * 0.14f, h * 0.36f, w * 0.055f, 1.15f, 0f)
        palm(w * 0.30f, h * 0.53f, -w * 0.02f, 0.80f, 1.3f)
        palm(w * 0.90f, h * 0.44f, -w * 0.06f, 1.0f, 2.6f)
        hill(h * 0.955f, h * 0.012f, 0.9f, 1.9f, 2.0f, 0f, shade.a(pick(0.92f, 0.42f)), crest.x(0.3f), 0.2f, 1f)
    }

    private class Tree(val wood: Path, val glow: List<Offset>, val puffs: List<List<Offset>>, val flowers: List<Path>, val hearts: List<Offset>)

    /** Grows the tree once: each limb tapers and splits into thinner ones, and blossom crowds the outer limbs. */
    private fun growSakura(): Tree {
        val wood = Path()
        val glow = mutableListOf<Offset>()
        val puffs = List(3) { mutableListOf<Offset>() }
        val spots = mutableListOf<Offset>()
        val widths = floatArrayOf(0.078f, 0.040f, 0.022f, 0.012f, 0.0065f, 0.003f)
        var n = 0
        fun limb(from: Offset, ang: Float, len: Float, level: Int) {
            val id = n++
            val bend = (rnd(id, 40) - 0.5f) * (if (level == 0) 0.9f else 0.8f)
            val mid = Offset(from.x + len * 0.5f * cos(ang - bend), from.y + len * 0.5f * sin(ang - bend))
            val end = Offset(from.x + len * cos(ang), from.y + len * sin(ang))
            val r0 = widths[level] * w / 2f; val r1 = widths[level + 1] * w / 2f; val rm = (r0 + r1) / 2f
            val sx = -sin(ang); val sy = cos(ang)
            // Down one side and back up the other, so every limb winds the same way and they join cleanly.
            wood.moveTo(from.x + sx * r0, from.y + sy * r0); wood.quadraticTo(mid.x + sx * rm, mid.y + sy * rm, end.x + sx * r1, end.y + sy * r1)
            wood.lineTo(end.x + cos(ang) * r1, end.y + sin(ang) * r1)
            wood.lineTo(end.x - sx * r1, end.y - sy * r1); wood.quadraticTo(mid.x - sx * rm, mid.y - sy * rm, from.x - sx * r0, from.y - sy * r0); wood.close()
            if (level == 2) glow += end
            if (level >= 2) {
                val many = if (level == 2) 20 else 26
                for (k in 0 until many) {
                    val u = if (level == 2) 0.35f + 0.65f * k / many else (k + 0.5f) / many
                    val v = 1f - u
                    val q = Offset(v * v * from.x + 2f * v * u * mid.x + u * u * end.x, v * v * from.y + 2f * v * u * mid.y + u * u * end.y)
                    val spin = rnd(id * 31 + k, 44) * TAU; val far = w * 0.085f * rnd(id * 31 + k, 45)
                    val at = Offset(q.x + far * cos(spin), q.y + far * sin(spin) * 0.85f)
                    puffs[k % 3] += at
                    if (k % 7 == 1) spots += at
                }
            }
            if (level == 4) return
            val kids = if (level < 2) 3 else 2
            for (k in 0 until kids) {
                val spread = k / (kids - 1f) - 0.5f
                val turn = ang + spread * (if (level == 0) 1.20f else 1.65f - 0.15f * level) + (rnd(id * 5 + k, 42) - 0.5f) * 0.40f
                // Limbs reach outward and level off, as cherry trees do.
                limb(end, turn + 0.12f * cos(turn), len * (0.64f + 0.16f * rnd(id * 5 + k, 43)), level + 1)
            }
        }
        limb(Offset(w * 0.83f, h * 1.01f), -PI.toFloat() * 0.60f, w * 0.66f, 0)
        val flowers = List(3) { Path() }
        val hearts = mutableListOf<Offset>()
        spots.forEachIndexed { i, c -> if (i % 2 == 0) { flower(flowers[i / 2 % 3], c, w * (0.013f + 0.010f * rnd(i, 48)), rnd(i, 49) * TAU); hearts += c } }
        return Tree(wood, glow, puffs, flowers, hearts)
    }

    /** Five notched petals. */
    private fun flower(p: Path, c: Offset, r: Float, turn: Float) {
        for (k in 0 until 5) petal(p, c, r, turn + k * TAU / 5f, 0.52f)
    }

    private fun petal(p: Path, c: Offset, len: Float, ang: Float, wide: Float) {
        fun at(f: Float, s: Float) = Offset(c.x + len * (f * cos(ang) - s * sin(ang)), c.y + len * (f * sin(ang) + s * cos(ang)))
        val a = at(0.35f, wide); val b = at(0.95f, wide * 0.9f); val l = at(1f, 0.16f); val m = at(0.88f, 0f); val l2 = at(1f, -0.16f); val b2 = at(0.95f, -wide * 0.9f); val a2 = at(0.35f, -wide)
        p.moveTo(c.x, c.y); p.cubicTo(a.x, a.y, b.x, b.y, l.x, l.y); p.lineTo(m.x, m.y); p.lineTo(l2.x, l2.y); p.cubicTo(b2.x, b2.y, a2.x, a2.y, c.x, c.y); p.close()
    }

    private fun sakura() {
        // A cherry tree in full bloom, letting its petals go on a light wind.
        val rose = Color(0xFFFF8FB4); val blush = Color(0xFFFFB9D0); val pale = Color(0xFFFFE6EE)
        val dim = if (dark) 0.34f else 0f
        orb(rose.a(pick(0.20f, 0.30f) * (1f + 0.6f * voice)), w * 0.62f, h * 0.36f, w * 0.95f)
        orb(style.b.a(pick(0.12f, 0.14f)), w * 0.20f, h * 0.80f, w * 0.60f)
        scale(1f, 0.16f, Offset(w * 0.7f, h * 0.985f)) { orb(blush.a(pick(0.38f, 0.75f)), w * 0.70f, h * 0.985f, w * 0.85f) }
        val tree = cache.keep("sakura") { growSakura() }
        val night = Color(0xFF2A1018)
        rotate(1.5f * wave(6.5f) + 0.5f * wave(2.7f), Offset(w * 0.83f, h)) {
            for (g in tree.glow) orb(rose.a(pick(0.16f, 0.24f)), g.x, g.y, w * 0.24f)
            // Blossom behind the limbs, the limbs, then paler blossom and open flowers in front.
            drawPoints(tree.puffs[0], PointMode.Points, lerp(lerp(rose, Color(0xFFE0608E), 0.35f), night, dim * 1.2f).a(pick(0.80f, 0.55f)), w * 0.044f, StrokeCap.Round)
            drawPath(tree.wood, Brush.horizontalGradient(if (dark) listOf(Color(0xFF553A40), Color(0xFF2E1B1F)) else listOf(Color(0xFFA68484), Color(0xFF7C5A5A)), w * 0.45f, w))
            drawPoints(tree.puffs[1], PointMode.Points, lerp(rose, night, dim).a(pick(0.55f, 0.50f)), w * 0.031f, StrokeCap.Round)
            drawPoints(tree.puffs[2], PointMode.Points, lerp(blush, night, dim * 0.8f).a(pick(0.65f, 0.80f)), w * 0.020f, StrokeCap.Round)
            tree.flowers.forEachIndexed { i, p -> drawPath(p, lerp(listOf(blush, pale, lerp(rose, blush, 0.4f))[i], night, dim * 0.5f).a(0.95f)) }
            drawPoints(tree.hearts, PointMode.Points, Color(0xFFD6386F).a(0.75f), w * 0.0065f, StrokeCap.Round)
        }
        for (i in 0 until 40) {
            val near = rnd(i, 50)
            val prog = (ms * (0.000075f + 0.00007f * near) + rnd(i, 51)) % 1f
            // Falling, sliding left on the wind and turning over.
            val x = w * (1.45f * rnd(i, 52) - 0.60f * prog) + w * 0.06f * sin(prog * 11f + i)
            val y = h * (0.06f + 0.98f * prog)
            val flip = 0.35f + 0.65f * abs(sin(prog * 16f + i * 1.3f))
            val r = w * (0.014f + 0.016f * near) * (1f + 0.3f * voice)
            val p = Path().apply { petal(this, Offset(x, y), r, prog * 9f + i, 0.55f * flip) }
            drawPath(p, lerp(if (i % 3 == 0) pale else blush, Color(0xFF2A1018), dim * 0.4f).a((0.55f + 0.4f * near) * sin(prog * PI.toFloat()).coerceAtLeast(0f)))
        }
        for (i in 0 until 26) {
            val c = Offset(w * rnd(i, 53), h * (0.955f + 0.04f * rnd(i, 54)))
            drawOval((if (i % 2 == 0) blush else rose).a(pick(0.55f, 0.75f)), Offset(c.x - w * 0.010f, c.y - w * 0.004f), Size(w * 0.020f, w * 0.008f))
        }
    }

    private fun letters() {
        // Letters rising and fading like breath on cold air; the nearer ones are larger and clearer.
        val letters = listOf("ا", "ل", "م", "ص", "ر", "ك", "ه", "ي", "ع", "ط", "س", "ح", "ق", "ن")
        for (i in 0 until 18) {
            val near = i % 3
            val prog = (ms * (0.000040f + near * 0.000018f) + i / 18f) % 1f
            val turn = (ms * (0.000040f + near * 0.000018f) + i / 18f).toInt()
            val x = w * (0.02f + ((i * 7 + turn * 5) % 18) / 18f * 0.88f) + w * 0.012f * sin(prog * 7f + i)
            val y = h * (1.0f - 1.15f * prog)
            val layout = textMeasurer.measure(letters[(i + turn) % letters.size], TextStyle(fontFamily = QuranFont, fontSize = (w * (0.075f + 0.055f * near)).toSp()))
            val fade = sin(prog * PI.toFloat())
            val col = when (i % 3) { 0 -> style.a; 1 -> style.c; else -> style.b }
            val a = (pick(0.24f, 0.24f) + 0.13f * near) * fade * (1f + 0.6f * voice)
            if (near == 2) orb(col.a(0.14f * fade), x + layout.size.width / 2f, y + layout.size.height / 2f, w * 0.16f)
            drawText(layout, color = col, topLeft = Offset(x, y), alpha = a.coerceIn(0f, 1f))
        }
    }

    private fun kaaba() {
        // The Kaaba at night: black kiswah with its gold belt and door, the white marble base, the
        // minarets of the Haram behind it and pilgrims circling in rings.
        val gold = gold
        val cx = w * 0.5f
        val glow = 1f + 0.9f * voice
        val night = Color(0xFF07070A)
        val baseY = h * 0.58f
        val fw = w * 0.34f
        val fh = fw * 1.10f
        val depth = fw * 0.52f
        val x0 = cx - (fw + depth) / 2f
        val x1 = x0 + fw
        val x2 = x1 + depth
        val top = baseY - fh
        val farTop = top + fh * 0.035f
        val farBot = baseY - fh * 0.045f
        orb(Color.White.copy(alpha = ((if (dark) 0.14f else 0.28f) * glow).coerceAtMost(0.5f)), cx, h * 0.30f, w * 1.0f)
        orb(orbB.copy(alpha = (orbB.alpha * 2f).coerceAtMost(1f)), cx, h * 0.56f, w * 0.8f)
        // a soft column of light rising from the house
        scale(0.42f, 1f, Offset(cx, top)) { orb(gold.a((pick(0.26f, 0.30f) * glow).coerceAtMost(0.5f)), cx, top, h * 0.40f) }
        // minarets of the Haram
        fun minaret(x: Float, hgt: Float, sc: Float) {
            val sh = (if (dark) night else shade).copy(alpha = if (dark) 0.70f else 0.42f)
            val base = baseY - fh * 0.12f
            val bw = w * 0.011f * sc
            drawPath(Path().apply { moveTo(x - bw, base); lineTo(x - bw * 0.7f, base - hgt); lineTo(x + bw * 0.7f, base - hgt); lineTo(x + bw, base); close() }, sh)
            for (k in 1..3) drawRect(sh, Offset(x - bw * 1.8f, base - hgt * (0.42f + 0.17f * k)), Size(bw * 3.6f, h * 0.0035f))
            drawPath(Path().apply { moveTo(x - bw * 1.0f, base - hgt); quadraticTo(x, base - hgt - bw * 3.6f, x + bw * 1.0f, base - hgt); close() }, sh)
            orb(gold.copy(alpha = (0.20f * glow).coerceAtMost(0.4f)), x, base - hgt - bw * 3.4f, w * 0.05f)
            drawCircle(gold.copy(alpha = 0.85f), bw * 0.30f, Offset(x, base - hgt - bw * 3.6f))
        }
        minaret(w * 0.09f, h * 0.30f, 1.25f)
        minaret(w * 0.23f, h * 0.21f, 1f)
        minaret(w * 0.77f, h * 0.21f, 1f)
        minaret(w * 0.91f, h * 0.30f, 1.25f)
        birds(7, 16f, 0.16f, 0.30f, 0.018f, (if (dark) Color.White else shade).a(pick(0.75f, 0.65f)), 19)
        birds(4, 22f, 0.22f, 0.34f, 0.014f, (if (dark) Color.White else shade).a(pick(0.55f, 0.50f)), 21, leftward = true)
        // the mataf: marble floor and the rings the pilgrims walk
        val gy = baseY + fh * 0.02f
        drawOval(
            Brush.radialGradient(listOf(Color.White.copy(alpha = if (dark) 0.10f else 0.26f), Color.Transparent), center = Offset(cx, gy), radius = w * 0.52f),
            topLeft = Offset(cx - w * 0.52f, gy - w * 0.09f), size = Size(w * 1.04f, w * 0.18f),
        )
        for (k in 0 until 3) {
            val rx = w * (0.30f + 0.07f * k)
            drawOval(gold.copy(alpha = 0.14f - 0.03f * k), Offset(cx - rx, gy - rx * 0.17f), Size(rx * 2f, rx * 0.34f), style = Stroke(1f * density))
        }
        fun pilgrim(ring: Int, i: Int, behind: Boolean) {
            val n = 26 + ring * 8
            val a = i * 6.2831855f / n + ring * 0.4f - ms * (0.00026f - 0.00005f * ring)
            val d = kotlin.math.sin(a)
            if ((d < 0f) != behind) return
            val rx = w * (0.30f + 0.07f * ring)
            val px = cx + rx * kotlin.math.cos(a)
            val py = gy + rx * 0.17f * d
            val sc = 0.8f + 0.5f * d
            val body = Color.White.copy(alpha = (0.45f + 0.4f * d).coerceIn(0.3f, 0.9f))
            val bw = 1.5f * density * sc
            val bh = 5.2f * density * sc
            drawRoundRect(body, Offset(px - bw, py - bh), Size(bw * 2f, bh), CornerRadius(bw))
            drawCircle(body, bw * 0.95f, Offset(px, py - bh - bw * 0.9f))
        }
        for (ring in 0 until 3) for (i in 0 until 26 + ring * 8) pilgrim(ring, i, true)
        // the house: front and right faces of black cloth
        val front = Path().apply { moveTo(x0, top); lineTo(x1, top); lineTo(x1, baseY); lineTo(x0, baseY); close() }
        val side = Path().apply { moveTo(x1, top); lineTo(x2, farTop); lineTo(x2, farBot); lineTo(x1, baseY); close() }
        drawPath(front, Brush.verticalGradient(listOf(Color(0xFF15151A), Color(0xFF050507)), startY = top, endY = baseY))
        drawPath(side, Brush.horizontalGradient(listOf(Color(0xFF1E1E25), Color(0xFF0D0D11)), startX = x1, endX = x2))
        // folds in the cloth, swaying a little
        for (k in 1..10) {
            val fx = x0 + fw * k / 11f
            val sway = 1.1f * density * kotlin.math.sin(ms / 1900f + k)
            drawLine(Color.White.copy(alpha = 0.045f), Offset(fx + sway, top), Offset(fx - sway, baseY), strokeWidth = 1.2f * density)
        }
        for (k in 1..5) {
            val t = k / 6f
            val fx = x1 + depth * t
            drawLine(Color.White.copy(alpha = 0.035f), Offset(fx, top + (farTop - top) * t), Offset(fx, baseY + (farBot - baseY) * t), strokeWidth = 1.1f * density)
        }
        // the hizam: gold belt with the name of Allah woven along it
        val bTop = top + fh * 0.20f
        val bBot = top + fh * 0.34f
        val beltBrush = Brush.horizontalGradient(
            listOf(gold.copy(alpha = 0.70f), gold.copy(alpha = 0.95f), gold.copy(alpha = 0.72f), gold.copy(alpha = 0.95f)), startX = x0, endX = x1,
        )
        drawRect(beltBrush, Offset(x0, bTop), Size(fw, bBot - bTop))
        val beltSide = Path().apply {
            moveTo(x1, bTop); lineTo(x2, farTop + (bTop - top) * 0.86f); lineTo(x2, farTop + (bBot - top) * 0.86f); lineTo(x1, bBot); close()
        }
        drawPath(beltSide, gold.copy(alpha = 0.58f))
        drawLine(night.copy(alpha = 0.55f), Offset(x0, bTop + 2.5f * density), Offset(x1, bTop + 2.5f * density), 1f * density)
        drawLine(night.copy(alpha = 0.55f), Offset(x0, bBot - 2.5f * density), Offset(x1, bBot - 2.5f * density), 1f * density)
        val word = textMeasurer.measure(
            "ٱللَّهُ",
            TextStyle(fontFamily = QuranFont, fontSize = ((bBot - bTop) * 0.62f).toSp()),
        )
        val step = word.size.width + fw * 0.05f
        var wx = x0 + fw * 0.03f
        while (wx + word.size.width < x1 - fw * 0.02f) {
            drawText(word, color = night, topLeft = Offset(wx, (bTop + bBot) / 2f - word.size.height / 2f), alpha = 0.78f)
            wx += step
        }
        var sx = x1 + depth * 0.10f
        while (sx < x2 - depth * 0.06f) {
            val t = (sx - x1) / depth
            val yMid = (bTop + bBot) / 2f + (farTop - top) * t * 0.86f
            drawCircle(night.copy(alpha = 0.6f), 1.6f * density, Offset(sx, yMid))
            sx += depth * 0.16f
        }
        // the embroidered panel and the golden door
        val pw = fw * 0.30f
        val px = x0 + fw * 0.58f
        drawRect(gold.copy(alpha = 0.40f), Offset(px, bBot + fh * 0.04f), Size(pw, fh * 0.20f), style = Stroke(1.2f * density))
        drawRect(gold.copy(alpha = 0.22f), Offset(px + pw * 0.07f, bBot + fh * 0.07f), Size(pw * 0.86f, fh * 0.14f), style = Stroke(1f * density))
        val dw = fw * 0.18f
        val dh = fh * 0.36f
        val dx = px + (pw - dw) / 2f
        val dy = baseY - fh * 0.06f - dh
        drawRoundRect(
            Brush.verticalGradient(listOf(gold, gold.copy(alpha = 0.7f)), startY = dy, endY = dy + dh),
            Offset(dx, dy), Size(dw, dh), CornerRadius(dw * 0.16f),
        )
        for (r in 0 until 3) for (k in 0 until 2) {
            drawRect(
                night.copy(alpha = 0.45f),
                Offset(dx + dw * (0.10f + 0.46f * k), dy + dh * (0.07f + 0.31f * r)), Size(dw * 0.38f, dh * 0.25f), style = Stroke(1f * density),
            )
        }
        orb(gold.copy(alpha = (0.18f * glow).coerceAtMost(0.4f)), dx + dw / 2f, dy + dh * 0.5f, w * 0.12f)
        // white marble base (shadharwan) and the gold hem of the cloth
        drawRect(Color.White.copy(alpha = 0.55f), Offset(x0, baseY - fh * 0.035f), Size(fw, fh * 0.035f))
        drawPath(Path().apply { moveTo(x1, baseY - fh * 0.035f); lineTo(x2, farBot - fh * 0.03f); lineTo(x2, farBot); lineTo(x1, baseY); close() }, Color.White.copy(alpha = 0.38f))
        drawLine(gold.copy(alpha = 0.55f), Offset(x0, baseY - fh * 0.05f), Offset(x1, baseY - fh * 0.05f), 1.2f * density)
        // the Black Stone corner, set in silver
        val bs = Offset(x0 + fw * 0.035f, baseY - fh * 0.22f)
        drawCircle(Color(0xFFCFCFD6).copy(alpha = 0.85f), fw * 0.026f, bs)
        drawCircle(Color(0xFF0B0B0D), fw * 0.017f, bs)
        drawPath(front, gold.copy(alpha = 0.30f), style = Stroke(1f * density))
        drawPath(side, gold.copy(alpha = 0.20f), style = Stroke(1f * density))
        for (ring in 0 until 3) for (i in 0 until 26 + ring * 8) pilgrim(ring, i, false)
        orb(gold.copy(alpha = if (dark) 0.07f else 0.16f), cx, gy + h * 0.02f, w * 0.55f)
    }
}

/** A still picture of a design at any size, for choosing one in Settings. */
@Composable
fun BackdropPreview(design: String, style: BackgroundStyle, modifier: Modifier = Modifier) {
    val c = Tokens.colors
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val cache = remember(design, style, c) { BackdropCache() }
    Canvas(modifier) {
        // Drawn at phone size and scaled down, so lines and letters keep their proportions.
        val vw = 380f * density
        val k = size.width / vw
        val vh = size.height / k
        clipRect {
            drawRect(Brush.verticalGradient(listOf(style.base(c) ?: c.surface100, style.base(c) ?: c.bgMid, style.base(c) ?: c.surface200)))
            scale(k, k, Offset.Zero) { Backdrop(this, vw, vh, 31000L, 0f, 0f, style, c, measurer, cache).draw(design) }
        }
    }
}

private fun BackgroundStyle.base(c: DuaColors): Color? = if (c.isDark) darkBase else lightBase
