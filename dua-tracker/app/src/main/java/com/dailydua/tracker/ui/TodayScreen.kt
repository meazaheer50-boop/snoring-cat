package com.dailydua.tracker.ui

import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dailydua.tracker.data.Dua
import com.dailydua.tracker.data.SampleDuas
import com.dailydua.tracker.data.TimeOfDay
import com.dailydua.tracker.ui.theme.DuaType
import com.dailydua.tracker.ui.theme.Tokens

@Composable
fun TodayScreen(ui: UiState, onOpen: (Dua) -> Unit, onFavorite: (String) -> Unit) {
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    // Leave the search field when a dua opens, so the keyboard closes and Back works on the first press.
    val open: (Dua) -> Unit = { focus.clearFocus(); onOpen(it) }
    val all = SampleDuas.all
    var query by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
    // Null shows every topic.
    var topic by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val q = query.trim()
    val results = if (q.isEmpty()) emptyList() else all.filter { d ->
        listOf(d.title, d.tag, d.translation, d.transliteration, d.category.orEmpty()).any { it.contains(q, ignoreCase = true) }
    }
    // Progress counts the daily morning and evening duas. The rest is a library to browse.
    val daily = all.filter { it.time != TimeOfDay.ANYTIME }
    val doneCount = daily.count { it.id in ui.doneToday }
    val groups = all.filter { it.category != null }.groupBy { it.category!! }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            StaggeredEntrance(index = 0) { Header(ui.streak, ui.settings.hijriAdjust) }
        }
        item(key = "hero") {
            StaggeredEntrance(index = 1) { Hero(doneCount, daily.size) }
        }
        item(key = "search") { SearchField(query) { query = it } }
        if (q.isEmpty()) {
            item(key = "topics") { TopicChips(listOf(DAY) + groups.keys, topic) { topic = it } }
        }
        if (q.isNotEmpty()) {
            if (results.isEmpty()) {
                item(key = "no-results") {
                    Text(
                        "No dua matches \u201c$q\u201d. Try a word from its title or meaning, like \u201cfood\u201d or \u201cforgive\u201d.",
                        style = DuaType.body,
                        color = Tokens.colors.inkMuted,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    )
                }
            } else {
                daySection("Results", results, ui, open, onFavorite)
            }
        } else {
            if (topic == null || topic == DAY) daySection(DAY, daily, ui, open, onFavorite)
            groups.forEach { (title, list) -> if (topic == null || topic == title) daySection(title, list, ui, open, onFavorite) }
        }
    }
}

private const val DAY = "Through the day"

/** One tap shows a single topic, so nobody has to scroll through the whole library. */
@Composable
private fun TopicChips(topics: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("topics"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Pill("All", filled = selected == null) { onSelect(null) }
        topics.forEach { t -> Pill(t, filled = selected == t) { onSelect(if (selected == t) null else t) } }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.daySection(
    title: String,
    list: List<Dua>,
    ui: UiState,
    onOpen: (Dua) -> Unit,
    onFavorite: (String) -> Unit,
) {
    item(key = "section-$title") {
        StaggeredEntrance(index = 2) {
            SectionLabel(
                text = title,
                modifier = Modifier.padding(top = 12.dp),
                badge = "${list.count { it.id in ui.doneToday }}/${list.size}",
            )
        }
    }
    itemsIndexed(list, key = { _, d -> "$title-${d.id}" }) { idx, d ->
        StaggeredEntrance(index = 3 + minOf(idx, 5)) {
            DuaRow(d, d.id in ui.doneToday, favorite = d.id in ui.favorites, onFavorite = { onFavorite(d.id) }) { onOpen(d) }
        }
    }
}

@Composable
private fun Header(streak: Int, hijriAdjust: Int) {
    val c = Tokens.colors
    // Read again whenever the app comes back to the front, so the date is never yesterday's.
    val life by androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val today = androidx.compose.runtime.remember(life) { java.time.LocalDate.now() }
    val date = today.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.ENGLISH))
    val islamic = com.dailydua.tracker.data.IslamicDate.text(today, hijriAdjust)
    val infinite = rememberInfiniteTransition(label = "streakDotPulse")
    val dotScale by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "streakDotScale",
    )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text("Assalamu alaikum", style = DuaType.caption, color = c.inkMuted)
            Text("Today", style = DuaType.displayMd, color = c.ink)
            Text(
                if (islamic.isEmpty()) date else "$islamic\n$date",
                style = DuaType.caption,
                color = c.inkMuted,
                modifier = Modifier.testTag("islamicDate"),
            )
        }
        Row(
            Modifier
                .heightIn(min = 36.dp)
                .glassSurface(shape = CircleShape, variant = GlassVariant.GOLD)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .graphicsLayer {
                        val s = if (streak > 0) dotScale else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(c.gold),
            )
            Spacer(Modifier.width(8.dp))
            AnimatedContent(
                targetState = if (streak > 0) "$streak day streak" else "Start your streak",
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn(tween(240)))
                        .togetherWith(slideOutVertically { -it / 2 } + fadeOut(tween(180)))
                        .using(SizeTransform(clip = false))
                },
                label = "streakText",
            ) { label ->
                Text(
                    label,
                    style = DuaType.caption.copy(fontWeight = FontWeight.Bold),
                    color = c.goldInk,
                )
            }
        }
    }
}

@Composable
private fun Hero(done: Int, total: Int) {
    val c = Tokens.colors
    val fraction by animateFloatAsState(
        targetValue = if (total == 0) 0f else done.toFloat() / total,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "progressFraction",
    )
    val pct = if (total == 0) 0 else (done * 100) / total
    val message = when {
        done == total -> "All done for today. Well done."
        done > 0 -> "Good progress. Take your time."
        else -> "A calm start. Tap a dua to read it."
    }
    Column(
        Modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(28.dp),
                variant = GlassVariant.EMERALD,
                borderWidth = 1.dp,
            )
            .shimmerSweep()
            .padding(22.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column {
                Text(
                    "Daily remembrance",
                    style = DuaType.label,
                    color = Color.White.copy(alpha = 0.76f),
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    AnimatedContent(
                        targetState = done,
                        transitionSpec = {
                            val up = targetState > initialState
                            (slideInVertically { if (up) it else -it } + fadeIn(tween(240)))
                                .togetherWith(slideOutVertically { if (up) -it else it } + fadeOut(tween(180)))
                                .using(SizeTransform(clip = false))
                        },
                        label = "doneCountRoll",
                    ) { count ->
                        Text("$count", style = DuaType.displayLg, color = Color.White)
                    }
                    Text(
                        " of $total duas done",
                        style = DuaType.body,
                        color = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = pct,
                    transitionSpec = {
                        val up = targetState > initialState
                        (slideInVertically { if (up) it else -it } + fadeIn(tween(240)))
                            .togetherWith(slideOutVertically { if (up) -it else it } + fadeOut(tween(180)))
                            .using(SizeTransform(clip = false))
                    },
                    label = "pctRoll",
                ) { targetPct ->
                    Text(
                        "$targetPct%",
                        style = DuaType.caption.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.20f))
                .border(0.5.dp, Color.White.copy(alpha = 0.30f), CircleShape),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.White, c.gold),
                        ),
                    ),
            )
        }
        Spacer(Modifier.height(14.dp))
        AnimatedContent(
            targetState = message,
            transitionSpec = {
                (slideInVertically { it / 2 } + fadeIn(tween(260)))
                    .togetherWith(slideOutVertically { -it / 2 } + fadeOut(tween(180)))
            },
            label = "heroMessage",
        ) { targetMessage ->
            Text(targetMessage, style = DuaType.caption, color = Color.White.copy(alpha = 0.90f))
        }
    }
}



@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val c = Tokens.colors
    androidx.compose.foundation.text.BasicTextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { focus.clearFocus() }),
        textStyle = DuaType.body.copy(color = c.ink),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(c.brand),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .testTag("search"),
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .glassSurface(shape = RoundedCornerShape(26.dp), variant = GlassVariant.FROST)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.Icon(
                    androidx.compose.material.icons.Icons.Rounded.Search,
                    contentDescription = null,
                    tint = c.inkMuted,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Search duas and adhkar", style = DuaType.body, color = c.inkMuted)
                    inner()
                }
                if (query.isNotEmpty()) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .bounceClick(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Clear search") { onChange(""); focus.clearFocus() },
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Icon(
                            androidx.compose.material.icons.Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = c.inkMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
    )
}
