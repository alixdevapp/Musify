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

package com.music.spotui.ui.navigation

import android.app.Application
import com.music.spotui.stream.Controls
import com.music.spotui.stream.LookUi
import com.music.spotui.stream.Looks
import com.music.spotui.stream.Restyle
import com.music.spotui.stream.SoundFx
import org.json.JSONArray
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

/** Checks the order of the tabs of the bottom bar: the listener's or the usual one. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ChosenTabsTest {
    private val app = RuntimeEnvironment.getApplication()
    private val saved = app.getSharedPreferences("musify_controls", 0)

    @Before
    fun oneRowOfTabs() {
        SoundFx.init(app)
        Looks.save(app, Looks.preset(0))
        LookUi.init(app)
    }

    @After
    fun nothingChosen() {
        Looks.prefs(app).edit().clear().commit()
        LookUi.init(app)
        saved.edit().clear().commit()
    }

    private fun shown(): List<String> =
        LookUi.tabs(Controls.tabs(listOf(Routes.Home, Routes.Search, Routes.Library))).map { it.route }

    private fun choose(vararg tabs: String) {
        ReflectionHelpers.callStaticMethod<Unit>(
            Controls::class.java, "setTabs",
            ReflectionHelpers.ClassParameter.from(android.content.Context::class.java, app),
            ReflectionHelpers.ClassParameter.from(List::class.java, tabs.toList()),
        )
    }

    /** An install from before 2.3.2 gets Home, Search and Library in that order; what is chosen since then stays. */
    @Test
    fun anOrderSavedByAnEarlierVersionIsPutBackOnce() {
        saved.edit().putString("tabs", JSONArray(listOf("library", "home", "search")).toString()).commit()
        assertEquals(listOf("home", "search", "library"), shown())
        choose("library", "home", "search")
        assertEquals(listOf("library", "home", "search"), shown())
        // Another set of tabs was put together on purpose, so it is left alone.
        saved.edit().clear().putString("tabs", JSONArray(listOf("search", "home")).toString()).commit()
        assertEquals(listOf("search", "home"), shown())
    }

    @Test
    fun theChosenTabsAreShownInTheirOrder() {
        choose("home", "search", "library", "liked", "history")
        assertEquals(listOf(Routes.Home, Routes.Search, Routes.Library, Routes.Liked, Routes.History).map { it.route }, shown())
        choose("home", "search", "library")
        assertEquals(listOf("home", "search", "library"), shown())
    }

    @Test
    fun everyLookShowsHomeSearchAndLibraryInThatOrder() {
        for (preset in Looks.PRESETS.indices) {
            val style = Looks.preset(preset)
            assertNotEquals(style.name, Looks.SPLIT, style.i(Looks.NAV_LAYOUT))
            for (layout in listOf(style.i(Looks.NAV_LAYOUT), Looks.SPLIT)) {
                Looks.save(app, style.copy(style.name).set(Looks.NAV_LAYOUT, layout.toFloat()))
                LookUi.init(app)
                assertEquals(style.name, listOf("home", "search", "library"), shown())
            }
        }
    }

    /** The bar of an install that saved its look before gets one row; a split bar chosen since then stays. */
    @Test
    fun aSplitBarSavedByAnEarlierVersionBecomesOneRow() {
        Looks.save(app, Looks.preset(1).set(Looks.NAV_LAYOUT, Looks.SPLIT.toFloat()))
        assertEquals(Looks.SPLIT, Looks.active(app).i(Looks.NAV_LAYOUT))
        Looks.prefs(app).edit().remove("one_row").commit()
        assertEquals(Looks.FLOATING, Looks.active(app).i(Looks.NAV_LAYOUT))
        assertEquals(Looks.ALWAYS, Looks.active(app).i(Looks.NAV_LABELS))
    }

    @Test
    fun theBarFollowsAChangeAtOnce() {
        val before = Restyle.count()
        choose("search", "home")
        assertNotEquals(before, Restyle.count())
        assertEquals(listOf("search", "home"), shown())
        assertEquals(JSONArray(listOf("search", "home")).toString(), saved.getString("tabs", ""))
    }
}
