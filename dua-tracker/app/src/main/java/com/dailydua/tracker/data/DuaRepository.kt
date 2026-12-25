package com.dailydua.tracker.data

import com.dailydua.tracker.platform.AppContext
import com.dailydua.tracker.platform.store
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.dailydua.tracker.reminders.ReminderScheduler
import com.dailydua.tracker.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val morningReminder: Boolean = false,
    val eveningReminder: Boolean = false,
    val arabicSize: Int = 32,
    val showTransliteration: Boolean = true,
    val showTranslation: Boolean = true,
    val keepScreenOn: Boolean = true,
    val salamIntro: Boolean = true,
    /** Days added to the calculated Islamic date, to match the local moon sighting. */
    val hijriAdjust: Int = 0,
    /** Target of the free tasbih counter. */
    val tasbihTarget: Int = 33,
    /** Mushaf page style: clean pages, or lined ones with a frame. */
    val cleanPages: Boolean = true,
    /** The Quran reader shows mushaf pages rather than flowing text; kept for every surah. */
    val pagesMode: Boolean = false,
    val background: String = "emerald",
    val design: String = "dunes",
)

class DuaRepository(internal val context: AppContext) {
    private val theme = stringPreferencesKey("theme")
    private val morning = booleanPreferencesKey("morning_reminder")
    private val evening = booleanPreferencesKey("evening_reminder")
    private val arabicSize = intPreferencesKey("arabic_size")
    private val translit = booleanPreferencesKey("show_transliteration")
    private val translation = booleanPreferencesKey("show_translation")
    private val keepOn = booleanPreferencesKey("keep_screen_on")
    private val salamKey = booleanPreferencesKey("salam_intro")
    private val pagesModeKey = booleanPreferencesKey("pages_mode")
    private val hijriKey = intPreferencesKey("hijri_adjust")
    private val tasbihKey = intPreferencesKey("tasbih_target")
    private val cleanKey = booleanPreferencesKey("clean_pages")
    private val backgroundKey = stringPreferencesKey("background")
    private val designKey = stringPreferencesKey("background_design")
    private val startedKey = booleanPreferencesKey("backup_started")
    private val introKey = booleanPreferencesKey("intro_seen")
    private val toneKey = intPreferencesKey("reading_tone3")
    /** Entries look like "2026-11-03|waking". */
    private val done = stringSetPreferencesKey("done")
    private val remindersKey = stringSetPreferencesKey("reminders")
    private val playlistKey = stringPreferencesKey("playlist")
    private val favoritesKey = stringSetPreferencesKey("favorites")

    val settings: Flow<Settings> = context.store.data.map { p ->
        Settings(
            theme = p[theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            morningReminder = p[morning] ?: false,
            eveningReminder = p[evening] ?: false,
            arabicSize = p[arabicSize] ?: 32,
            showTransliteration = p[translit] ?: true,
            showTranslation = p[translation] ?: true,
            keepScreenOn = p[keepOn] ?: true,
            salamIntro = p[salamKey] ?: true,
            hijriAdjust = p[hijriKey] ?: 0,
            tasbihTarget = p[tasbihKey] ?: 33,
            cleanPages = p[cleanKey] ?: true,
            pagesMode = p[pagesModeKey] ?: false,
            background = p[backgroundKey] ?: "emerald",
            design = p[designKey] ?: "dunes",
        )
    }

    val favorites: Flow<Set<String>> = context.store.data.map { it[favoritesKey] ?: emptySet() }

    suspend fun toggleFavorite(duaId: String) {
        context.store.edit { p ->
            val current = p[favoritesKey] ?: emptySet()
            p[favoritesKey] = if (duaId in current) current - duaId else current + duaId
        }
    }

    val doneEntries: Flow<Set<String>> = context.store.data.map { it[done] ?: emptySet() }

    suspend fun setTheme(mode: ThemeMode) { context.store.edit { it[theme] = mode.name } }
    suspend fun setMorningReminder(on: Boolean) {
        context.store.edit { it[morning] = on }
        ReminderScheduler.schedule(context, Reminder.morning.copy(enabled = on))
    }
    suspend fun setEveningReminder(on: Boolean) {
        context.store.edit { it[evening] = on }
        ReminderScheduler.schedule(context, Reminder.evening.copy(enabled = on))
    }
    suspend fun setArabicSize(size: Int) { context.store.edit { it[arabicSize] = size } }
    suspend fun setShowTransliteration(on: Boolean) { context.store.edit { it[translit] = on } }
    suspend fun setShowTranslation(on: Boolean) { context.store.edit { it[translation] = on } }
    suspend fun setKeepScreenOn(on: Boolean) { context.store.edit { it[keepOn] = on } }
    suspend fun setHijriAdjust(days: Int) { context.store.edit { it[hijriKey] = days } }
    suspend fun setTasbihTarget(n: Int) { context.store.edit { it[tasbihKey] = n.coerceIn(1, 100_000) } }
    suspend fun setSalamIntro(on: Boolean) { context.store.edit { it[salamKey] = on } }
    suspend fun setPagesMode(on: Boolean) { context.store.edit { it[pagesModeKey] = on } }
    suspend fun setCleanPages(on: Boolean) { context.store.edit { it[cleanKey] = on } }
    suspend fun setBackground(id: String) { context.store.edit { it[backgroundKey] = id } }
    suspend fun setDesign(id: String) { context.store.edit { it[designKey] = id } }

    suspend fun toggleDone(date: Day, duaId: String) {
        val entry = "$date|$duaId"
        context.store.edit { p ->
            val current = p[done] ?: emptySet()
            p[done] = if (entry in current) current - entry else current + entry
        }
    }

    val reminders: Flow<List<Reminder>> = context.store.data.map { p ->
        (p[remindersKey] ?: emptySet()).mapNotNull { Reminder.decode(it) }.sortedWith(compareBy({ it.hour }, { it.minute }, { it.id }))
    }

    suspend fun saveReminder(r: Reminder) {
        context.store.edit { p ->
            val current = (p[remindersKey] ?: emptySet()).filterNot { it.startsWith(r.id + "|") }.toSet()
            p[remindersKey] = current + r.encode()
        }
        ReminderScheduler.schedule(context, r)
    }

    suspend fun deleteReminder(r: Reminder) {
        context.store.edit { p -> p[remindersKey] = (p[remindersKey] ?: emptySet()).filterNot { it.startsWith(r.id + "|") }.toSet() }
        ReminderScheduler.cancel(context, r)
    }

    /** Called on app start and after a reboot so every enabled reminder has an alarm. */
    suspend fun rescheduleAll() {
        val s = settings.first()
        ReminderScheduler.schedule(context, Reminder.morning.copy(enabled = s.morningReminder))
        ReminderScheduler.schedule(context, Reminder.evening.copy(enabled = s.eveningReminder))
        reminders.first().forEach { ReminderScheduler.schedule(context, it) }
    }

    val playlist: Flow<List<String>> = context.store.data.map { p ->
        p[playlistKey]?.split(',')?.filter { it.isNotBlank() } ?: emptyList()
    }

    private fun pageKey(id: String) = intPreferencesKey("page_$id")

    private fun pageCleanKey(id: String) = booleanPreferencesKey("page_clean_$id")

    /** Last page read of each surah, and whether it was counted in clean pages. */
    val lastPages: Flow<Map<String, Pair<Int, Boolean>>> = context.store.data.map { p ->
        Mushaf.all.associate { it.id to ((p[pageKey(it.id)] ?: 0) to (p[pageCleanKey(it.id)] ?: false)) }
    }

    suspend fun setLastPage(id: String, page: Int, clean: Boolean) {
        context.store.edit { it[pageKey(id)] = page; it[pageCleanKey(id)] = clean }
    }

    private fun verseKey(id: String) = intPreferencesKey("verse_$id")

    /** Where the text view was left in each surah, as a verse index from 0. It holds at any text size. */
    val lastVerses: Flow<Map<String, Int>> = context.store.data.map { p ->
        Mushaf.all.associate { it.id to (p[verseKey(it.id)] ?: 0) }
    }

    suspend fun setLastVerse(id: String, verse: Int) { context.store.edit { it[verseKey(id)] = verse } }

    suspend fun setPlaylist(ids: List<String>) { context.store.edit { it[playlistKey] = ids.joinToString(",") } }

    /** True until the app has run once on this install (a restored cloud backup counts as already started). */
    suspend fun isFreshInstall(): Boolean = context.store.data.first().let { it[startedKey] != true && it.asMap().isEmpty() }
    /** Reading brightness: 0 light, 1 mid, 2 dark; -1 follows the app theme. */
    val readTone: Flow<Int> = context.store.data.map { it[toneKey] ?: -1 }
    suspend fun setReadTone(t: Int) { context.store.edit { it[toneKey] = t } }
    val introSeen: Flow<Boolean> = context.store.data.map { it[introKey] == true }
    suspend fun markIntroSeen() { context.store.edit { it[introKey] = true } }
    suspend fun markStarted() { context.store.edit { it[startedKey] = true } }
    fun changes(): Flow<Any> = context.store.data
}
