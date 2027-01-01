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

import android.app.Application
import android.os.Looper
import android.preference.PreferenceManager
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** When the last song goes on in the car. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CarResumeTest {
    private val app = RuntimeEnvironment.getApplication()
    private var busy = false
    private var plays = 0
    private val resume = CarResume(app, { busy }) { plays++ }

    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(CarResume.SETTLE_MS + 100))

    @Test
    fun theSongGoesOnOnceForEachConnection() {
        resume.carChanged(true)
        assertEquals("the sound goes to the car first", 0, plays)
        settle()
        resume.carChanged(true)
        settle()
        assertEquals(1, plays)
        resume.carChanged(false)
        settle()
        assertEquals(1, plays)
        resume.carChanged(true)
        settle()
        assertEquals(2, plays)
    }

    @Test
    fun nothingStartsOverOtherMusicOrAfterTheCarLeft() {
        busy = true
        resume.carChanged(true)
        settle()
        busy = false
        resume.carChanged(false)
        resume.carChanged(true)
        resume.carChanged(false)
        settle()
        resume.carChanged(true)
        resume.release()
        settle()
        assertEquals(0, plays)
    }

    @Test
    fun theListenerCanTurnItOff() {
        @Suppress("DEPRECATION")
        PreferenceManager.getDefaultSharedPreferences(app).edit().putBoolean(CarResume.KEY, false).commit()
        resume.carChanged(true)
        settle()
        assertEquals(0, plays)
    }
}
