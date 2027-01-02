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
package com.music.spotui.update

import android.app.Activity
import android.app.Dialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.spotui.dj.DjScreens
import com.music.spotui.playlistedit.onAccent
import com.music.spotui.stream.Lang
import com.music.spotui.ui.components.MenuGlyphs
import com.music.spotui.ui.theme.ZiroBackground
import com.music.spotui.ui.theme.ZiroRed
import com.music.spotui.ui.theme.ZiroTextPrimary
import com.music.spotui.ui.theme.ZiroTextSecondary
import com.music.spotui.ui.window.backgroundToEdge

/** One subject of the release notes: a mark, a heading and what is new, a few words for each. */
internal class NotesPart(val icon: ImageVector, val title: String, vararg val points: String)

/** What the release brings, shown once after the update by [com.music.spotui.stream.WhatsNew]. */
internal object ReleaseNotes {
    val new: List<NotesPart> by lazy {
        listOf(
            NotesPart(
                MenuGlyphs.PlusCircle, "New",
                "Friends hear the same song in sync",
                "A new store with top charts",
                "Smart playlists that follow your rules",
                "Albums play without pauses",
                "Bit-perfect output for USB DACs",
                "An alarm that plays your music",
                "Identify songs around you",
                "Hold your profile picture to switch accounts",
                "Tap the song title to open its album",
            ),
            NotesPart(
                MenuGlyphs.Checked, "Fixed",
                "A notice when Spotify signs you out",
                "Songs that looked paused while they played",
                "Silence between songs",
                "The order of Recents in Your Library",
                "Your wallpaper on the lock screen",
            ),
        )
    }
}

/** Opens the notes of [version] over [activity]; [onClosed] runs once the listener closes them. */
internal fun openReleaseNotes(activity: Activity, version: String, onClosed: Runnable): Dialog =
    DjScreens.open(activity, onClosed::run) { close -> ReleaseNotesPage(version, close) }

@Composable
internal fun ReleaseNotesPage(version: String, close: () -> Unit) {
    Column(Modifier.fillMaxSize().backgroundToEdge(ZiroBackground).systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.weight(1f).widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Text(Lang.name("Musify $version"), color = ZiroRed, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(
                "What's new", Modifier.padding(top = 6.dp, bottom = 4.dp).semantics { heading() },
                color = ZiroTextPrimary, fontSize = 32.sp, fontWeight = FontWeight.Black,
            )
            ReleaseNotes.new.forEach { Part(it) }
        }
        Box(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp).clip(CircleShape).background(ZiroRed)
                .clickable(role = Role.Button, onClick = close).heightIn(min = 52.dp),
            Alignment.Center,
        ) {
            Text("Continue", color = onAccent(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Part(part: NotesPart) {
    Column(Modifier.padding(top = 26.dp)) {
        Heading(part)
        Points(part)
    }
}

@Composable
private fun Heading(part: NotesPart, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(part.icon, null, Modifier.size(24.dp), ZiroRed)
        Text(
            part.title, Modifier.padding(start = 16.dp).semantics { heading() },
            color = ZiroTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold,
        )
    }
}

/** The points stand below the heading, in line with its words. */
@Composable
private fun Points(part: NotesPart) {
    Column(Modifier.padding(start = 40.dp)) {
        for (point in part.points) Text(point, Modifier.padding(top = 8.dp), color = ZiroTextSecondary, fontSize = 15.sp, lineHeight = 20.sp)
    }
}
