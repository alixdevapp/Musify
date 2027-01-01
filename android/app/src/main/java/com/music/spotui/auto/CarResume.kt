/*
 * Spotishit - an open music player framework.
 * Copyright (C) 2026 Spotishit contributors. Portions are derived from the
 * upstream projects listed in NOTICE.md, whose authors retain their copyright.
 *
 * This file is part of Spotishit and is distributed under the terms of the
 * GNU Affero General Public License version 3. See LICENSE and NOTICE.md in
 * the project root. Spotishit is not affiliated with, endorsed by, or
 * sponsored by any music streaming service.
 */

package com.music.spotui.auto

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.preference.PreferenceManager

/**
 * Plays the last song again, where it stopped, when a car connects (Settings > Playback, on by
 * default). Android Auto shows nothing for a song that is only stored, so without this the listener
 * had to look the song up after each stop.
 *
 * It happens once for each connection, and only when nothing plays by then: not when the listener
 * chose something else, and not over the sound of another app. [carChanged] runs on the main thread.
 *
 * @param busy whether music plays or starts already, in Musify or in another app
 * @param play plays the selected song, when there is one
 */
class CarResume(private val context: Context, private val busy: () -> Boolean, private val play: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private var inCar = false
    private val resume = Runnable { if (inCar && enabled(context) && !busy()) play() }

    /** Called when a car connected or disconnected, also when nothing changed. */
    fun carChanged(connected: Boolean) {
        if (connected == inCar) return
        inCar = connected
        main.removeCallbacks(resume)
        if (connected) main.postDelayed(resume, SETTLE_MS)
    }

    /** Ends a start that still waits. */
    fun release() {
        inCar = false
        main.removeCallbacks(resume)
    }

    companion object {
        const val KEY = "resume_in_car"

        /** Time for the phone to send its sound to the car; before that the song would start on the phone's speaker. */
        const val SETTLE_MS = 3_000L

        @JvmStatic
        fun enabled(context: Context): Boolean =
            @Suppress("DEPRECATION") PreferenceManager.getDefaultSharedPreferences(context).getBoolean(KEY, true)
    }
}
