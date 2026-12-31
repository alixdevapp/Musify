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
import android.app.AlertDialog
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Looper
import com.music.spotui.stream.Lang
import com.music.spotui.stream.WhatsNew
import java.net.ServerSocket
import java.time.Duration
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlertDialog
import org.robolectric.util.ReflectionHelpers

/** The window that tells about a new version, at the start of the app and from the About page. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class UpdateWindowTest {
    private val context: Application get() = RuntimeEnvironment.getApplication()
    private var server: ServerSocket? = null

    @Before
    fun start() {
        reset()
        WhatsNew.markNotesShown(context)
        // The pages that open by themselves count as closed, whatever the date is.
        ReflectionHelpers.setStaticField(WhatsNew::class.java, "closedOne", true)
        ShadowAlertDialog.reset()
    }

    @After
    fun stop() {
        server?.close()
        UpdateNotice.stopped()
        reset()
        ReflectionHelpers.setStaticField(UpdateNotice::class.java, "current", null as String?)
        ReflectionHelpers.setStaticField(WhatsNew::class.java, "closedOne", false)
    }

    private fun reset() {
        // The tests have no assets, where the app finds its own number.
        mapOf<String, Any?>("current" to "2.3.2", "feed" to UpdateNotice.FEED, "offered" to "", "dismissed" to "", "told" to "", "link" to "", "sum" to "", "checkedNow" to false, "running" to false, "asked" to null)
            .forEach { (name, value) -> ReflectionHelpers.setStaticField(UpdateNotice::class.java, name, value) }
    }

    /** Starts the app with a feed that names [version]; without one the feed answers with an error. */
    private fun open(version: String?): Activity {
        val socket = ServerSocket(0).also { server = it }
        val body = """{"version": "$version"}"""
        val answer = if (version == null) "HTTP/1.1 500 No\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
        else "HTTP/1.1 200 OK\r\nContent-Length: ${body.length}\r\nConnection: close\r\n\r\n$body"
        thread(isDaemon = true) {
            runCatching {
                while (true) socket.accept().use { call ->
                    val asked = call.getInputStream().bufferedReader()
                    while (!asked.readLine().isNullOrEmpty()) Unit
                    call.getOutputStream().apply { write(answer.toByteArray()); flush() }
                }
            }
        }
        val intent = Intent().putExtra("musify_update_feed", "http://127.0.0.1:${socket.localPort}/feed.json")
        val activity = Robolectric.buildActivity(Activity::class.java, intent).setup().get()
        UpdateNotice.attach(activity)
        UpdateNotice.started(activity)
        settle()
        return activity
    }

    private fun settle() {
        val end = System.currentTimeMillis() + 5_000L
        do {
            Thread.sleep(20)
            shadowOf(Looper.getMainLooper()).idle()
        } while (ReflectionHelpers.getStaticField<Boolean>(UpdateNotice::class.java, "running") && System.currentTimeMillis() < end)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
    }

    private fun window(): AlertDialog? = ShadowAlertDialog.getLatestAlertDialog()

    private fun ask(activity: Context): String? {
        var answer: String? = null
        UpdateNotice.checkNow(activity) { answer = it }
        settle()
        return answer
    }

    @Test
    fun aNewVersionIsToldOnceInAStart() {
        val activity = open("99.0.0")
        val window = checkNotNull(window())
        assertTrue(window.isShowing)
        assertEquals(Lang.view("Musify v99.0.0 is available").toString(), shadowOf(window).title.toString())
        window.getButton(AlertDialog.BUTTON_NEGATIVE).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(window.isShowing)
        assertTrue("the button on Home stays", UpdateNotice.hasOffer())
        ShadowAlertDialog.reset()
        UpdateNotice.started(activity)
        settle()
        assertNull(window())
        // Who asks for it is told again.
        assertEquals("", ask(activity))
        assertNotNull(window())
    }

    @Test
    fun theInstalledVersionIsNoNews() {
        val activity = open(UpdateNotice.current(context))
        assertNull(window())
        assertEquals("Musify is up to date", ask(activity))
        assertNull(window())
    }

    @Test
    fun aFeedThatCannotBeReadIsNotCalledUpToDate() = assertEquals("Couldn't check for updates", ask(open(null)))

    @Test
    fun withoutAnAddressTheListenerIsTold() {
        ReflectionHelpers.setStaticField(UpdateNotice::class.java, "feed", "")
        assertEquals("No update address is set yet", ask(context))
    }
}
