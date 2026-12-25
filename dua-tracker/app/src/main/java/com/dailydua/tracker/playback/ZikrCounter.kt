package com.dailydua.tracker.playback

import androidx.compose.runtime.mutableStateMapOf
import com.dailydua.tracker.data.Adhkar.TASBIH
import com.dailydua.tracker.platform.AppContext
import com.dailydua.tracker.platform.saveTasbih
import com.dailydua.tracker.platform.savedTasbih

/** Counts for the zikr being recited, shared by the sheet and the screen-off counter. */
object ZikrCounter {
    private val counts = mutableStateMapOf<String, Int>()

    fun count(id: String) = counts[id] ?: 0
    fun reset(id: String) { counts.remove(id); keep(id) }

    private var saved: AppContext? = null

    /** Brings back the free tasbih count, so a long count is not lost if the phone closes the app. */
    fun restore(context: AppContext) {
        if (saved != null) return
        saved = context
        savedTasbih(context).takeIf { it > 0 }?.let { counts[TASBIH] = it }
    }

    private fun keep(id: String) {
        if (id == TASBIH) saved?.let { saveTasbih(it, count(id)) }
    }

    /** Adds one. Returns false once the total is reached, so extra presses never overrun. */
    fun add(id: String, total: Int): Boolean {
        val n = count(id)
        if (n >= total) return false
        counts[id] = n + 1
        keep(id)
        return true
    }
}
