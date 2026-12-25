package com.dailydua.tracker.playback

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

/** How loud the recitation is right now, from 0 to 1. The background reads this to move with the voice. */
object AudioLevel {
    var level by mutableFloatStateOf(0f)
}
