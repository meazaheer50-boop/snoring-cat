package com.dailydua.tracker.ui

import androidx.compose.ui.geometry.isSpecified
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.rotate
import com.dailydua.tracker.platform.appContext
import com.dailydua.tracker.platform.reduceMotion
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.dailydua.tracker.playback.AudioLevel
import com.dailydua.tracker.playback.PlayerHub
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.animation.core.animate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dailydua.tracker.data.Dua
import com.dailydua.tracker.ui.theme.DuaType
import com.dailydua.tracker.ui.theme.QuranFont
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import com.dailydua.tracker.ui.theme.Tokens
import kotlinx.coroutines.delay

enum class GlassVariant {
    FROST,
    SOFT_EMERALD,
    EMERALD,
    GOLD,
    ELEVATED,
}

/**
 * Liquid glass press: the button swells and flattens a little like a drop of water, wobbles back,
 * and a soft light blooms from the point the finger touched.
 */
@Composable
fun Modifier.bounceClick(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
    role: Role? = null,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberReduceMotion()
    var touch by remember { mutableStateOf(Offset.Unspecified) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { if (it is PressInteraction.Press) touch = it.pressPosition }
    }
    val pressed = isPressed && enabled && !reduceMotion
    // Below 1 for small items keeps their old squeeze; the liquid swell is the same for all.
    val base = if (pressed) pressedScale else 1f
    val swellX by animateFloatAsState(
        targetValue = if (pressed) base * 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 420f),
        label = "liquidSwellX",
    )
    val swellY by animateFloatAsState(
        targetValue = if (pressed) base * 1.0f else 1f,
        animationSpec = spring(dampingRatio = 0.38f, stiffness = 360f),
        label = "liquidSwellY",
    )
    val glow by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = if (pressed) tween(120) else tween(420, easing = FastOutSlowInEasing),
        label = "liquidGlow",
    )
    return this
        .graphicsLayer {
            scaleX = swellX
            scaleY = swellY
            // While the glow shows, draw the button in its own layer so the glow lights only the
            // button, never the screen around it.
            compositingStrategy = if (glow > 0.01f) androidx.compose.ui.graphics.CompositingStrategy.Offscreen
            else androidx.compose.ui.graphics.CompositingStrategy.Auto
        }
        .drawWithContent {
            drawContent()
            if (glow > 0.01f) {
                val at = if (touch.isSpecified) touch else Offset(size.width / 2f, size.height / 2f)
                val r = maxOf(size.minDimension * 0.9f, 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.38f * glow), Color.Transparent),
                        center = at,
                        radius = r,
                    ),
                    radius = r,
                    center = at,
                    blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop,
                )
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            onClick = onClick,
        )
}

/** False once a screen has already played its entrance, so cards show instantly. */
val LocalEntrance = androidx.compose.runtime.compositionLocalOf { true }

/** Staggered entrance animation wrapper that fades and slides items upward into place. */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val animate = LocalEntrance.current
    var visible by remember { mutableStateOf(!animate) }
    LaunchedEffect(Unit) {
        if (animate) delay((index.coerceIn(0, 10) * 38L))
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (animate) tween(durationMillis = 360, easing = FastOutSlowInEasing) else snap(),
        label = "staggerAlpha",
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 28f,
        animationSpec = if (animate) spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ) else snap(),
        label = "staggerOffsetY",
    )
    Box(
        modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offsetY
        },
    ) {
        content()
    }
}

/** The colours of one glass surface. */
private data class GlassPaint(val top: Color, val bottom: Color, val rimTop: Color, val rimBottom: Color, val rim: Dp) {
    fun towards(o: GlassPaint, k: Float) = GlassPaint(
        lerp(top, o.top, k), lerp(bottom, o.bottom, k), lerp(rimTop, o.rimTop, k), lerp(rimBottom, o.rimBottom, k),
        androidx.compose.ui.unit.lerp(rim, o.rim, k),
    )
}

@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(24.dp),
    variant: GlassVariant = GlassVariant.FROST,
    borderWidth: Dp = 1.dp,
): Modifier {
    val c = Tokens.colors
    val (targetFillTop, targetFillBottom, targetBorderTop, targetBorderBottom) = when (variant) {
        GlassVariant.FROST -> listOf(c.glassFillTop, c.glassFillBottom, c.glassBorderTop, c.glassBorderBottom)
        GlassVariant.SOFT_EMERALD -> listOf(
            c.brandSoft,
            c.glassFillBottom,
            c.glassBrandBorder,
            c.glassBorderBottom,
        )
        GlassVariant.EMERALD -> listOf(
            c.glassBrandTop,
            c.glassBrandBottom,
            c.glassBrandBorder,
            c.glassBorderBottom,
        )
        GlassVariant.GOLD -> listOf(
            c.glassGoldTop,
            c.glassGoldBottom,
            c.glassGoldBorder,
            c.glassBorderBottom,
        )
        GlassVariant.ELEVATED -> listOf(
            c.glassElevatedTop,
            c.glassElevatedBottom,
            c.glassBorderTop,
            c.glassBorderBottom,
        )
    }
    val hl = c.glassHighlight
    val dark = c.isDark
    // Frosting under the tint. The background pictures move and have fine detail, so the glass must hide
    // enough of them for the letters on top to be read at a glance.
    val frost = when (variant) {
        GlassVariant.ELEVATED -> if (dark) lerp(c.surface200, c.surface100, 0.3f).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.55f)
        else -> if (dark) lerp(c.surface200, c.surface100, 0.3f).copy(alpha = 0.80f) else Color.White.copy(alpha = 0.66f)
    }
    // The tint is laid over the frosting once, so each surface is one coat of paint and not two.
    val target = GlassPaint(targetFillTop.compositeOver(frost), targetFillBottom.compositeOver(frost), targetBorderTop, targetBorderBottom, borderWidth)
    var paint by remember { mutableStateOf(target) }
    // One animation per surface, and only when its look changes; a screen holds dozens of these.
    LaunchedEffect(target) {
        val from = paint
        if (from != target) animate(0f, 1f, animationSpec = tween(320, easing = FastOutSlowInEasing)) { k, _ -> paint = from.towards(target, k) }
    }
    val borderTop = paint.rimTop
    val borderBottom = paint.rimBottom

    return this
        .clip(shape)
        .background(
            brush = Brush.linearGradient(
                colors = listOf(paint.top, paint.bottom),
                start = Offset(0f, 0f),
                end = Offset(900f, 900f),
            ),
            shape = shape,
        )
        .drawWithCache {
            // Liquid glass: light pools in the upper-left like a lens, a faint caustic gathers at the
            // lower-right, and the bottom edge darkens slightly to show the glass has thickness.
            // Built once per size, not on every frame.
            val big = maxOf(size.width, size.height)
            val lens = Brush.radialGradient(
                listOf(hl.copy(alpha = hl.alpha * if (dark) 0.55f else 0.26f), Color.Transparent),
                center = Offset(size.width * 0.16f, -size.height * 0.15f),
                radius = big * 0.85f + 1f,
            )
            val caustic = Brush.radialGradient(
                listOf(hl.copy(alpha = hl.alpha * if (dark) 0.22f else 0.18f), Color.Transparent),
                center = Offset(size.width * 0.94f, size.height * 1.05f),
                radius = minOf(size.width, size.height) * 1.1f + 1f,
            )
            val depth = Brush.verticalGradient(
                0.72f to Color.Transparent,
                1f to Color.Black.copy(alpha = if (dark) 0.16f else 0.05f),
            )
            onDrawWithContent {
                drawRect(lens)
                drawRect(caustic)
                drawRect(depth)
                drawContent()
            }
        }
        .border(
            width = paint.rim,
            // Specular rim: bright on the top-left and bottom-right edges, nearly gone between them,
            // sized to each surface so a wide bar and a small chip catch light the same way.
            brush = remember(borderTop, borderBottom) { object : ShaderBrush() {
                override fun createShader(size: Size): Shader = LinearGradientShader(
                    from = Offset.Zero,
                    to = Offset(size.width, size.height),
                    colors = listOf(
                        borderTop,
                        borderTop.copy(alpha = borderTop.alpha * 0.35f),
                        borderBottom,
                        borderTop.copy(alpha = borderTop.alpha * 0.3f),
                        borderTop.copy(alpha = borderTop.alpha * 0.75f),
                    ),
                    colorStops = listOf(0f, 0.22f, 0.5f, 0.8f, 1f),
                )
            } },
            shape = shape,
        )
}

/** True when the user has turned animations off in the phone settings. */
@Composable
fun rememberReduceMotion(): Boolean {
    LocalReduceMotion.current?.let { return it }
    val context = appContext()
    return remember { reduceMotion(context) }
}

/** The answer above, asked once for the whole app and not by every button. */
private val LocalReduceMotion = androidx.compose.runtime.staticCompositionLocalOf<Boolean?> { null }

/** Where the background's clock has got to, so a reader opening on top carries on from the same moment. */
private var sharedClock = 0L

/**
 * Living background behind the glass: drifting light orbs, a slow aurora ribbon, a faint rotating
 * eight-point star and soft rising motes. Animated values are only read while drawing, so the
 * screen content above is not recomposed every frame.
 */
@Composable
fun GlassBackground(hold: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val c = Tokens.colors
    val reduceMotion = rememberReduceMotion()
    // One clock drives every wave at the display's full refresh rate; it stops while the app is in the background.
    // While [hold] is true it stands still: the picture stays as it is and all the power goes to the moving screens.
    var clock by remember { mutableLongStateOf(sharedClock) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val still = reduceMotion || hold || LocalBackgroundDesign.current == "plain" || !LocalBackgroundStyle.current.waves
    LaunchedEffect(still) {
        if (still) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            // Counted from when the screen opened, so the numbers stay small and the motion stays smooth.
            val start = withFrameNanos { it } - clock * 1_000_000L
            while (true) {
                val n = withFrameNanos { it }
                val now = (n - start) / 1_000_000L
                // On 90 and 120 Hz screens every second frame is enough for movement this slow, at half the work.
                if (now - clock >= 13L) { clock = now; sharedClock = now }
            }
        }
    }

    // The background moves with the recitation: waves swell and glows brighten with the voice.
    // Only the on/off change is observed, so the position ticks do not recompose the whole app.
    val isPlaying by remember {
        PlayerHub.state.map { it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(false)
    val playGain by animateFloatAsState(if (isPlaying) 1f else 0f, tween(700), label = "playGain")

    val style = LocalBackgroundStyle.current
    val design = LocalBackgroundDesign.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 32)
    val cache = remember(design, style, c) { BackdropCache() }
    val base = if (c.isDark) style.darkBase else style.lightBase
    val bgTop by animateColorAsState(base ?: c.surface100, tween(450), label = "bgTop")
    val bgMid by animateColorAsState(base ?: c.bgMid, tween(450), label = "bgMid")
    val bgBot by animateColorAsState(base ?: c.surface200, tween(450), label = "bgBot")

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBot))),
    ) {
        // Own layer: the moving background redraws without re-drawing the screens on top, and vice versa.
        // It is kept as a finished picture, so frames where it does not change cost almost nothing.
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }) {
            if (!style.waves) return@Canvas
            // With animations off, one still moment is drawn.
            val ms = if (reduceMotion) 31000L else clock
            val voice = if (reduceMotion) 0f else AudioLevel.level * playGain
            Backdrop(this, size.width, size.height, ms, voice, playGain, style, c, textMeasurer, cache).run {
                draw(design)
                soften(design, bgMid)
            }
        }
        androidx.compose.runtime.CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
            Box(Modifier.fillMaxSize().graphicsLayer()) { content() }
        }
    }
}

/** A soft band of light that glides across a surface every few seconds. */
@Composable
fun Modifier.shimmerSweep(periodMs: Int = 6500): Modifier {
    if (rememberReduceMotion()) return this
    val c = Tokens.colors
    val progress = rememberInfiniteTransition(label = "shimmer").animateFloat(
        -0.6f, 1.6f, infiniteRepeatable(tween(periodMs, easing = LinearEasing)), label = "shimmerX",
    )
    return this.drawWithContent {
        drawContent()
        val x = progress.value * size.width
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = if (c.isDark) 0.06f else 0.22f), Color.Transparent),
                start = Offset(x - size.width * 0.25f, 0f),
                end = Offset(x + size.width * 0.25f, size.height),
            ),
        )
    }
}

/** For text that sits straight on the background: a soft halo in the page colour keeps it readable. */
@Composable
fun androidx.compose.ui.text.TextStyle.onPicture() =
    copy(shadow = androidx.compose.ui.graphics.Shadow(Tokens.colors.surface100, Offset.Zero, blurRadius = 14f))

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, badge: String? = null) {
    val c = Tokens.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text, style = DuaType.label.copy(fontSize = 13.sp, letterSpacing = 0.1.sp).onPicture(), color = c.inkMuted)
        if (badge != null) {
            Box(
                Modifier
                    .glassSurface(shape = CircleShape, variant = GlassVariant.FROST)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = badge,
                    transitionSpec = {
                        (slideInVertically { it / 2 } + fadeIn(tween(220)))
                            .togetherWith(slideOutVertically { -it / 2 } + fadeOut(tween(180)))
                            .using(SizeTransform(clip = false))
                    },
                    label = "sectionBadge",
                ) { targetBadge ->
                    Text(targetBadge, style = DuaType.label, color = c.brand)
                }
            }
        }
    }
}

@Composable
fun CheckCircle(done: Boolean) {
    val c = Tokens.colors
    val scale by animateFloatAsState(
        targetValue = if (done) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "checkScale",
    )
    val bgTop by animateColorAsState(
        targetValue = if (done) c.brand else c.glassFillTop,
        animationSpec = tween(280),
        label = "checkBgTop",
    )
    val bgBot by animateColorAsState(
        targetValue = if (done) c.brand.copy(alpha = 0.78f) else c.glassFillBottom,
        animationSpec = tween(280),
        label = "checkBgBot",
    )
    val borderColor by animateColorAsState(
        targetValue = if (done) c.glassBrandBorder else c.border,
        animationSpec = tween(280),
        label = "checkBorder",
    )
    Box(
        Modifier
            .size(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                Brush.linearGradient(colors = listOf(bgTop, bgBot)),
                CircleShape,
            )
            .border(if (done) 1.dp else 1.5.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = done,
            enter = scaleIn(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ) + fadeIn(tween(180)),
            exit = scaleOut(tween(150)) + fadeOut(tween(150)),
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = c.onBrand, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun DuaRow(dua: Dua, done: Boolean, favorite: Boolean = false, onFavorite: (() -> Unit)? = null, onClick: () -> Unit) {
    val c = Tokens.colors
    val hasAudio = dua.audioAsset != null
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 78.dp)
            .glassSurface(
                shape = RoundedCornerShape(24.dp),
                variant = if (done) GlassVariant.SOFT_EMERALD else GlassVariant.FROST,
            )
            .bounceClick(pressedScale = 0.97f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (onFavorite != null) FavoriteButton(favorite, onFavorite, size = 44.dp) else CheckCircle(done)
        Column(Modifier.weight(1f)) {
            Text(dua.title, style = DuaType.title, color = c.ink)
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    // Dark cards need a backing under the small text. Light cards are already white, where a white
                    // pill cannot be seen and only pushes the text out of line with the title.
                    if (c.isDark) Modifier
                        .clip(CircleShape)
                        .background(c.surface100.copy(alpha = 0.50f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                    else Modifier.padding(vertical = 2.dp),
                ) {
                    Text(dua.tag, style = DuaType.caption, color = c.inkMuted)
                }
                AnimatedVisibility(
                    visible = done,
                    enter = fadeIn(tween(220)) + expandHorizontally(tween(220)),
                    exit = fadeOut(tween(160)) + shrinkHorizontally(tween(160)),
                ) {
                    Text("· Done", style = DuaType.caption.copy(fontWeight = FontWeight.SemiBold), color = c.brand)
                }
            }
        }
        if (hasAudio) {
            Box(
                Modifier
                    .size(34.dp)
                    .glassSurface(shape = CircleShape, variant = GlassVariant.SOFT_EMERALD),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = c.brand,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Tokens.colors
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(c.brand, c.brand.copy(alpha = 0.82f)),
                ),
            )
            .border(1.dp, c.glassBrandBorder, CircleShape)
            .bounceClick(pressedScale = 0.96f, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically { it / 3 })
                    .togetherWith(fadeOut(tween(150)) + slideOutVertically { -it / 3 })
            },
            label = "primaryButtonText",
        ) { targetText ->
            Text(targetText, style = DuaType.body.copy(fontWeight = FontWeight.Bold), color = c.onBrand)
        }
    }
}

@Composable
fun OutlinedButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Tokens.colors
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .glassSurface(shape = CircleShape, variant = GlassVariant.FROST)
            .bounceClick(pressedScale = 0.96f, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = DuaType.body.copy(fontWeight = FontWeight.Bold), color = c.brand)
    }
}

/** Pill-shaped glassmorphic segmented selector with animated selection state. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = Tokens.colors
    Row(
        Modifier
            .fillMaxWidth()
            .glassSurface(shape = CircleShape, variant = GlassVariant.FROST)
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            val pillAlpha by animateFloatAsState(
                targetValue = if (on) 1f else 0f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                label = "segmentPillAlpha",
            )
            val pillScale by animateFloatAsState(
                targetValue = if (on) 1f else 0.95f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "segmentPillScale",
            )
            val textColor by animateColorAsState(
                targetValue = if (on) c.onBrand else c.ink,
                animationSpec = tween(220),
                label = "segmentTextColor",
            )
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                c.brand.copy(alpha = pillAlpha),
                                c.brand.copy(alpha = 0.85f * pillAlpha),
                            ),
                        ),
                        CircleShape,
                    )
                    .border(1.dp, c.glassBrandBorder.copy(alpha = pillAlpha), CircleShape)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(i) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = DuaType.body.copy(fontWeight = FontWeight.SemiBold),
                    color = textColor,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Glassmorphic toggle switch visual with spring physics. The row that contains it carries the toggle semantics. */
@Composable
fun SwitchVisual(checked: Boolean) {
    val c = Tokens.colors
    val x by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "switchThumbX",
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "switchThumbScale",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) (if (c.isDark) c.brand else c.onBrand) else c.inkMuted.copy(alpha = 0.65f),
        animationSpec = tween(240),
        label = "switchThumbColor",
    )
    Box(
        Modifier
            .size(width = 52.dp, height = 32.dp)
            .glassSurface(
                shape = CircleShape,
                variant = if (checked) GlassVariant.EMERALD else GlassVariant.FROST,
            ),
    ) {
        Box(
            Modifier
                .offset(x = x, y = 4.dp)
                .size(24.dp)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .clip(CircleShape)
                .background(thumbColor)
                .border(1.dp, c.glassHighlight, CircleShape),
        )
    }
}


/** A heart that fills in gold when the dua is a favourite. */
@Composable
fun FavoriteButton(favorite: Boolean, onClick: () -> Unit, size: androidx.compose.ui.unit.Dp = 44.dp) {
    val c = Tokens.colors
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (favorite) 1.12f else 1f,
        spring(dampingRatio = 0.35f, stiffness = 400f),
        label = "heart",
    )
    Box(
        Modifier
            .size(size)
            .testTag("favorite")
            .glassSurface(shape = CircleShape, variant = if (favorite) GlassVariant.GOLD else GlassVariant.FROST)
            .bounceClick(pressedScale = 0.88f, role = Role.Button, onClickLabel = if (favorite) "Remove from favourites" else "Add to favourites", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (favorite) "Favourite" else "Not a favourite",
            tint = if (favorite) c.goldInk else c.ink,
            modifier = Modifier
                .size(size * 0.5f)
                .graphicsLayer { scaleX = scale; scaleY = scale },
        )
    }
}

/** A- and A+ buttons that make the Arabic text smaller or larger. */
@Composable
fun TextSizeControl(size: Int, onChange: (Int) -> Unit) {
    val c = Tokens.colors
    Row(
        Modifier
            .glassSurface(shape = CircleShape, variant = GlassVariant.FROST)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        @Composable
        fun step(label: String, big: Boolean, enabled: Boolean, delta: Int) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .graphicsLayer { alpha = if (enabled) 1f else 0.35f }
                    .testTag(if (big) "sizeUp" else "sizeDown")
                    .bounceClick(pressedScale = 0.88f, role = Role.Button, onClickLabel = label) { if (enabled) onChange(delta) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (big) "A+" else "A\u2212",
                    style = DuaType.body.copy(fontWeight = FontWeight.Bold, fontSize = if (big) 18.sp else 14.sp),
                    color = c.ink,
                )
            }
        }
        step("Smaller text", false, size > MIN_ARABIC, -2)
        Text("$size", style = DuaType.caption, color = c.inkMuted, modifier = Modifier.padding(horizontal = 6.dp))
        step("Larger text", true, size < MAX_ARABIC, 2)
    }
}

/** A clock button that opens the reminder dialog for the dua being read. */
@Composable
fun ReminderButton(onClick: () -> Unit, size: androidx.compose.ui.unit.Dp = 44.dp) {
    val c = Tokens.colors
    Box(
        Modifier
            .size(size)
            .testTag("setReminder")
            .glassSurface(shape = CircleShape, variant = GlassVariant.FROST)
            .bounceClick(pressedScale = 0.88f, role = Role.Button, onClickLabel = "Set a reminder", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(AppIcons.Clock, contentDescription = "Set a reminder", tint = c.ink, modifier = Modifier.size(size * 0.5f))
    }
}

/** What is playing, without the position. The position ticks four times a second; most screens do not need it. */
@Composable
fun rememberPlayer(): androidx.compose.runtime.State<PlayerHub.PState> = remember {
    PlayerHub.state.map { it.copy(positionMs = 0) }.distinctUntilChanged()
}.collectAsStateWithLifecycle(remember { PlayerHub.state.value.copy(positionMs = 0) })

/** Repeat control: choose how many rounds to play. Shows the current round while playing. */
@Composable
fun RepeatButton(modifier: Modifier = Modifier, alwaysLabel: Boolean = false) {
    val c = Tokens.colors
    val ps by rememberPlayer()
    var open by remember { mutableStateOf(false) }
    val on = ps.rounds != 1
    val total = if (ps.rounds == 0) "\u221E" else "${ps.rounds}"
    val label = when {
        !on -> "Repeat"
        ps.queueIds.isNotEmpty() -> "${ps.round} / $total"
        else -> if (ps.rounds == 0) "\u221E" else "${ps.rounds}\u00D7"
    }
    Box(modifier) {
        Row(
            Modifier
                .heightIn(min = 44.dp)
                .testTag("repeat")
                .glassSurface(shape = CircleShape, variant = if (on) GlassVariant.SOFT_EMERALD else GlassVariant.FROST)
                .bounceClick(pressedScale = 0.92f, role = Role.Button, onClickLabel = "Choose how many times to repeat") { open = true }
                .padding(horizontal = if (on || alwaysLabel) 14.dp else 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(AppIcons.Repeat, contentDescription = "Repeat", tint = if (on) c.brand else c.ink, modifier = Modifier.size(18.dp))
            if (on || alwaysLabel) Text(label, style = DuaType.caption.copy(fontWeight = FontWeight.Bold), color = if (on) c.brand else c.ink, maxLines = 1)
        }
        androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.background(c.surface200)) {
            listOf(1, 2, 3, 5, 7, 10, 33, 0).forEach { n ->
                androidx.compose.material3.DropdownMenuItem(
                    text = {
                        Text(
                            when (n) { 1 -> "No repeat"; 0 -> "Repeat forever"; else -> "Repeat $n times" },
                            color = if (n == ps.rounds) c.brand else c.ink,
                            fontWeight = if (n == ps.rounds) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = { com.dailydua.tracker.playback.PlayerHub.setRounds(n); open = false },
                )
            }
        }
    }
}
