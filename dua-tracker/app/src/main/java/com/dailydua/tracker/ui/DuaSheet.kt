package com.dailydua.tracker.ui

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import com.dailydua.tracker.data.Dua
import com.dailydua.tracker.data.Settings
import com.dailydua.tracker.ui.theme.DuaType
import com.dailydua.tracker.ui.theme.Tokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuaSheet(
    dua: Dua,
    done: Boolean,
    settings: Settings,
    favorite: Boolean,
    onToggleFavorite: () -> Unit,
    onReminder: () -> Unit,
    onSize: (Int) -> Unit,
    onTasbihTarget: (Int) -> Unit,
    onToggleDone: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Tokens.colors
    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    // Read from the activity, not the sheet's own window, where some phones report no status bar.
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // A tall sheet stops just below the status bar instead of running under the clock.
        modifier = Modifier.padding(top = statusBar + 8.dp),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        contentColor = c.ink,
        scrimColor = Color.Black.copy(alpha = 0.52f),
        shape = sheetShape,
        dragHandle = null,
    ) {
        // The dimmed screen shows behind the status bar, so its icons are light while the sheet is open.
        val view = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.LaunchedEffect(view) {
            (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let {
                androidx.core.view.WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = false
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                // A near-solid backing so the list behind the sheet does not show through the glass.
                .background(c.surface100.copy(alpha = 0.94f))
                .glassSurface(
                    shape = sheetShape,
                    variant = GlassVariant.ELEVATED,
                    borderWidth = 1.dp,
                )
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("sheetHandle")
                    .padding(bottom = 18.dp)
                    .size(width = 44.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(c.border),
            )

            StaggeredEntrance(index = 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(dua.title, style = DuaType.displayMd.copy(fontSize = 22.sp, lineHeight = 28.sp), color = c.ink)
                        Spacer(Modifier.height(2.dp))
                        Text(dua.tag, style = DuaType.caption, color = c.brand)
                    }
                    ReminderButton(onReminder)
                    Spacer(Modifier.width(8.dp))
                    FavoriteButton(favorite, onToggleFavorite)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { TextSizeControl(settings.arabicSize, onSize) }
            Spacer(Modifier.height(8.dp))

            // Frosted glass verse card. It takes only the room the rest leaves, so the buttons always show.
            Box(Modifier.weight(1f, fill = false)) {
            StaggeredEntrance(index = 1) {
                val scroll = rememberScrollState()
                Box(
                    Modifier
                        .fillMaxWidth()
                        .glassSurface(
                            shape = RoundedCornerShape(22.dp),
                            variant = if (done) GlassVariant.SOFT_EMERALD else GlassVariant.FROST,
                        )
                        .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        // Long duas scroll inside the card so the buttons stay on screen.
                        .fadeWhereMore(scroll)
                        .verticalScroll(scroll)
                        .padding(20.dp),
                ) {
                    Text(
                        dua.arabic,
                        style = DuaType.arabic(settings.arabicSize),
                        color = c.ink,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (settings.showTransliteration && dua.transliteration.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = c.hairline)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            dua.transliteration,
                            style = DuaType.body.copy(fontStyle = FontStyle.Italic),
                            color = c.inkMuted,
                        )
                    }
                    if (settings.showTranslation && dua.translation.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(dua.translation, style = DuaType.body, color = c.ink)
                    }
                    dua.source?.let {
                        Spacer(Modifier.height(14.dp))
                        Text(it, style = DuaType.caption, color = c.inkMuted)
                    }
                }
                MoreBelow(scroll, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
                }
            }
            }

            if (dua.repeat > 1) {
                Spacer(Modifier.height(14.dp))
                TapCounter(dua.id, dua.title, dua.repeat)
            }
            if (dua.id == com.dailydua.tracker.data.Adhkar.TASBIH) {
                Spacer(Modifier.height(14.dp))
                TargetPicker(settings.tasbihTarget, onTasbihTarget)
                Spacer(Modifier.height(10.dp))
                TapCounter(dua.id, dua.title, settings.tasbihTarget, canRestart = true)
            }

            Spacer(Modifier.height(16.dp))
            StaggeredEntrance(index = 2) {
                // Side by side, so the dua gets the room a second row of buttons would take.
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton("Close", onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryButton(
                        modifier = Modifier.weight(1.6f),
                        text = if (done) "Mark as not done" else "Mark as done",
                        onClick = {
                            onToggleDone()
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}



/** True while there is text left to scroll to; false until the height is known. */
private fun androidx.compose.foundation.ScrollState.hasMore() = maxValue != Int.MAX_VALUE && maxValue - value > 8

/** Fades the text out at an edge that hides more of it. */
private fun Modifier.fadeWhereMore(scroll: androidx.compose.foundation.ScrollState): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (scroll.value > 8) {
            val h = 28.dp.toPx()
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = h),
                size = Size(size.width, h),
                blendMode = BlendMode.DstIn,
            )
        }
        if (scroll.hasMore()) {
            val h = 84.dp.toPx().coerceAtMost(size.height / 2)
            val top = size.height - h
            drawRect(
                Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = top, endY = size.height - 12.dp.toPx()),
                topLeft = Offset(0f, top),
                size = Size(size.width, h),
                blendMode = BlendMode.DstIn,
            )
        }
    }

/** Says that the dua continues; a tap scrolls to the next part. It goes away at the end of the text. */
@Composable
private fun MoreBelow(scroll: androidx.compose.foundation.ScrollState, modifier: Modifier = Modifier) {
    val c = Tokens.colors
    val scope = rememberCoroutineScope()
    val more by remember(scroll) { derivedStateOf { scroll.hasMore() } }
    if (!more) return
    Row(
        modifier
            .testTag("moreBelow")
            .clip(CircleShape)
            .background(c.brand)
            .bounceClick(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Scroll down") {
                scope.launch { scroll.animateScrollTo(scroll.value + (scroll.viewportSize * 0.7f).toInt()) }
            }
            .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Scroll for more",
            style = DuaType.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
            color = c.onBrand,
        )
        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = c.onBrand, modifier = Modifier.size(20.dp))
    }
}

/**
 * Counts recitations: tap the ring, or press volume down, for each one. A light tick on every tap, a firmer
 * one when the count is complete; tap again after that to start over.
 */
@Composable
private fun TapCounter(id: String, title: String, total: Int, canRestart: Boolean = false) {
    val c = Tokens.colors
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val count = com.dailydua.tracker.playback.ZikrCounter.count(id)
    val complete = count >= total
    fun countOne() {
        if (!com.dailydua.tracker.playback.ZikrCounter.add(id, total)) return
        haptics.performHapticFeedback(
            if (com.dailydua.tracker.playback.ZikrCounter.count(id) >= total) androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress
            else androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove,
        )
    }
    // Volume down never restarts a finished count, so extra presses do no harm.
    VolumeDownCounts { countOne() }
    ScreenOffCounting(id, title, total)
    val progress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = count.toFloat() / total,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f),
        label = "counterProgress",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .glassSurface(shape = RoundedCornerShape(22.dp), variant = if (complete) GlassVariant.SOFT_EMERALD else GlassVariant.FROST)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(76.dp)
                .then(androidx.compose.ui.Modifier.testTag("tapCounter"))
                .bounceClick(pressedScale = 0.9f, role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Count one") {
                    if (complete) com.dailydua.tracker.playback.ZikrCounter.reset(id) else countOne()
                }
                .androidx_drawRing(progress, c.brand, c.hairline),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (complete) "\u2713" else "$count",
                style = DuaType.displayMd.copy(fontSize = 24.sp),
                color = c.brand,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (complete) "Done, all $total" else "$count of $total",
                style = DuaType.title,
                color = c.ink,
            )
            Text(
                if (complete) "Tap the circle to count again." else "Tap the circle or press volume down. Works with the screen off too.",
                style = DuaType.caption,
                color = c.inkMuted,
            )
        }
        if (canRestart && count > 0 && !complete) {
            Text(
                "Reset",
                style = DuaType.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                color = c.brand,
                modifier = Modifier
                    .testTag("tasbihReset")
                    .clip(CircleShape)
                    .bounceClick(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Start again from zero") {
                        com.dailydua.tracker.playback.ZikrCounter.reset(id)
                    }
                    .padding(horizontal = 12.dp, vertical = 16.dp),
            )
        }
    }
}

private val targets = listOf(33, 100, 300, 1000)

/** Common targets, or any number the user types. */
@Composable
private fun TargetPicker(target: Int, onTarget: (Int) -> Unit) {
    val c = Tokens.colors
    var typing by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val own = target !in targets
    Segmented(
        options = targets.map { "$it" } + if (own) "$target" else "Other",
        selected = if (own) targets.size else targets.indexOf(target),
        onSelect = { if (it < targets.size) onTarget(targets[it]) else typing = true },
    )
    if (typing) {
        var text by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(if (own) "$target" else "") }
        val number = text.toIntOrNull()?.takeIf { it in 1..100_000 }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { typing = false },
            containerColor = c.surface200,
            title = { Text("How many times?", style = DuaType.title, color = c.ink) },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = text,
                    onValueChange = { new -> text = new.filter { it in '0'..'9' }.take(6) },
                    singleLine = true,
                    label = { Text("1 to 100000") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.testTag("tasbihTarget"),
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { number?.let(onTarget); typing = false }, enabled = number != null) {
                    Text("Set target")
                }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { typing = false }) { Text("Cancel") } },
        )
    }
}

private fun Modifier.androidx_drawRing(progress: Float, color: Color, track: Color) = this.drawBehind {
    val stroke = 6.dp.toPx()
    val inset = stroke / 2f
    val sz = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
    val tl = androidx.compose.ui.geometry.Offset(inset, inset)
    drawArc(track, 0f, 360f, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
    drawArc(
        color, -90f, 360f * progress.coerceIn(0f, 1f), false, tl, sz,
        style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
    )
}


/** Keeps the screen-off counter ready while this zikr is open; leaving the app for another ends it. */
@Composable
private fun ScreenOffCounting(id: String, title: String, total: Int) {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(id, total, lifecycle) {
        val counter = com.dailydua.tracker.playback.ZikrCounter
        if (counter.count(id) >= total) counter.reset(id)
        val power = context.getSystemService(android.os.PowerManager::class.java)
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_START ->
                    com.dailydua.tracker.playback.ZikrCounterService.start(context, id, title, total)
                // Stopped with the screen still on means another app is in front.
                androidx.lifecycle.Lifecycle.Event.ON_STOP ->
                    if (power.isInteractive) com.dailydua.tracker.playback.ZikrCounterService.stop(context)
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            com.dailydua.tracker.playback.ZikrCounterService.stop(context)
        }
    }
}

/**
 * While shown, volume down calls [onPress] instead of changing the volume, and the screen stays on.
 * The sheet lives in its own window, so the key is caught there; volume up keeps its normal job.
 */
@Composable
private fun VolumeDownCounts(onPress: () -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    val press by androidx.compose.runtime.rememberUpdatedState(onPress)
    androidx.compose.runtime.DisposableEffect(view) {
        val window = generateSequence(view.parent) { it.parent }
            .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>().firstOrNull()?.window
        val original = window?.callback
        if (window != null && original != null) {
            window.callback = object : android.view.Window.Callback by original {
                override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
                    if (event.keyCode != android.view.KeyEvent.KEYCODE_VOLUME_DOWN) return original.dispatchKeyEvent(event)
                    // Holding the key counts once.
                    if (event.action == android.view.KeyEvent.ACTION_DOWN && event.repeatCount == 0) press()
                    return true
                }
            }
        }
        val keptOn = view.keepScreenOn
        view.keepScreenOn = true
        onDispose {
            if (original != null) window.callback = original
            view.keepScreenOn = keptOn
        }
    }
}
