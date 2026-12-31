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

package com.music.spotui.extensions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the documents exchanged with the Top charts service. */
class ExtensionChartsTest {

    @Test
    fun chartsAreReadInOrderAndMalformedEntriesAreLeftOut() {
        val text = """
            {"generatedAt":"2026-12-17T10:00:00Z","windowDays":30,"instances":12,
             "extensions":[
               {"id":"com.music.spotui.plugin.arcod","installs":9,"new7d":4},
               {"id":"com.music.spotui.plugin.cyan","installs":5,"new7d":1},
               {"id":"","installs":3},
               {"id":"no.count"},
               {"id":"negative","installs":-2},
               "not an object"
             ]}
        """.trimIndent()
        val counts = ExtensionCharts.parseCharts(text)
        assertEquals(listOf("com.music.spotui.plugin.arcod", "com.music.spotui.plugin.cyan", "negative"), counts.keys.toList())
        assertEquals(9L, counts["com.music.spotui.plugin.arcod"])
        assertEquals(0L, counts["negative"])
        assertFalse(counts.containsKey("no.count"))
    }

    @Test
    fun aDocumentWithoutExtensionsGivesNoCounts() {
        assertTrue(ExtensionCharts.parseCharts("""{"generatedAt":"x"}""").isEmpty())
    }
}
