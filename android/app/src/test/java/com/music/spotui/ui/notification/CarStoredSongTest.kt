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
package com.music.spotui.ui.notification

import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.di.CurrentSongState
import com.music.spotui.di.SongPlayer
import com.music.spotui.di.TrackRepeat
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

/** A car shows the last song, paused where it stopped, and nothing plays by itself. */
@androidx.annotation.OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CarStoredSongTest {
    private val state = CurrentSongState()
    private val song = SongsModel(41, "Song", "Album", "Singer", "cover", "stored song", durationMs = 200_000)
    private lateinit var exo: ExoPlayer
    private lateinit var service: PlaybackService
    private lateinit var session: Player

    @Before
    fun restoreASong() {
        exo = ExoPlayer.Builder(RuntimeEnvironment.getApplication()).build()
        ReflectionHelpers.setField(SongPlayer, "player", exo)
        ReflectionHelpers.setField(SongPlayer, "currentRequest", "")
        ReflectionHelpers.setField(SongPlayer, "appCtx", RuntimeEnvironment.getApplication())
        SongPlayer.bindState(state)
        state.restoreQueue(listOf(song), null, false, TrackRepeat.OFF, fromSavedSession = true)
        state.updateSongState("cover", song.title, song.singer, false, song.id, 0, song.album)
        SongPlayer.setRestorePoint(song.url, 65_000L)
        service = Robolectric.buildService(PlaybackService::class.java).get().apply { currentSongState = state }
        session = PlaybackService::class.java.getDeclaredMethod("wrap", Player::class.java).apply { isAccessible = true }
            .invoke(service, exo) as Player
    }

    @After
    fun tearDown() {
        SongPlayer.unbindState(state)
        ReflectionHelpers.setField(SongPlayer, "player", null)
        ReflectionHelpers.setField(SongPlayer, "appCtx", null)
        exo.release()
    }

    private val cars get() = ReflectionHelpers.getField<MutableSet<String>>(service, "carControllers")

    @Test
    fun theStoredSongIsPausedWhereItStopped() {
        assertEquals("without a car nothing is reported", Player.STATE_IDLE, session.playbackState)
        assertTrue(session.currentTimeline.isEmpty)

        cars += "car"
        assertEquals(Player.STATE_READY, session.playbackState)
        assertFalse(session.playWhenReady)
        assertFalse(session.isPlaying)
        assertEquals(1, session.mediaItemCount)
        assertEquals("Song", session.currentMediaItem?.mediaMetadata?.title.toString())
        assertEquals(65_000L, session.currentPosition)
        assertEquals(200_000L, session.currentTimeline.getWindow(0, Timeline.Window()).durationMs)
        assertEquals("the phone's player was not started", Player.STATE_IDLE, exo.playbackState)

        cars.clear()
        assertEquals(Player.STATE_IDLE, session.playbackState)
        assertTrue(session.currentTimeline.isEmpty)
    }
}
