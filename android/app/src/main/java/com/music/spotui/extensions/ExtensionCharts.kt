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

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.music.spotui.threads.Workers
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Install counts for the extension store's Top charts.
 *
 * The site that publishes the extension catalog counts, for each extension, how many installations
 * listed it as installed in the last 30 days ([CHARTS_URL]). The store orders Top charts by these
 * counts and falls back to the figures in the catalog while none are known.
 *
 * Musify only reads the counts. The report of the installed extensions that Spotishit sends to the
 * same site was removed on purpose; do not port it back.
 */
object ExtensionCharts {
    private const val TAG = "MusifyCharts"

    /** Install counts of the last 30 days, sorted by count. */
    const val CHARTS_URL = "https://obeliskbots.us/spotishit/api/extensions/charts"

    private const val PREFS = "musify_extension_charts"
    private const val KEY_COUNTS = "counts"
    private const val KEY_FETCHED_AT = "fetched_at"

    /** The charts are fetched again after this time. */
    private const val CHARTS_MAX_AGE_MS = 10L * 60_000L

    private val worker = Workers.single("extension-charts")
    private val main by lazy { Handler(Looper.getMainLooper()) }

    @Volatile private var counts: Map<String, Long>? = null

    private val mutableRevision = MutableStateFlow(0)

    /** Changes whenever new counts arrive, so the store can order its lists again. */
    val revision: StateFlow<Int> = mutableRevision.asStateFlow()

    private fun prefs(context: Context): SharedPreferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The count of installations of [id] in Top charts, or [fallback] while the charts are unknown. */
    fun installs(context: Context, id: String, fallback: Long): Long = loaded(context)[id] ?: fallback

    private fun loaded(context: Context): Map<String, Long> {
        counts?.let { return it }
        val stored = prefs(context).getString(KEY_COUNTS, null)
        val parsed = stored?.let { runCatching { parseCharts(it) }.getOrNull() }.orEmpty()
        counts = parsed
        return parsed
    }

    /**
     * Fetches the charts when the stored copy is older than [CHARTS_MAX_AGE_MS] (or at once with
     * [force]) and calls [onUpdated] on the main thread when new counts arrived.
     */
    fun refresh(context: Context, force: Boolean = false, onUpdated: () -> Unit = {}) {
        val app = context.applicationContext
        val fetchedAt = prefs(app).getLong(KEY_FETCHED_AT, 0L)
        if (!force && System.currentTimeMillis() - fetchedAt in 0 until CHARTS_MAX_AGE_MS) return
        worker.execute {
            val text = runCatching { request(CHARTS_URL) }
                .onFailure { Log.i(TAG, "charts not fetched: ${it.message}") }
                .getOrNull()?.takeIf { it.first in 200..299 }?.second ?: return@execute
            val parsed = runCatching { parseCharts(text) }.getOrNull() ?: return@execute
            prefs(app).edit()
                .putString(KEY_COUNTS, text)
                .putLong(KEY_FETCHED_AT, System.currentTimeMillis())
                .apply()
            counts = parsed
            mutableRevision.value++
            main.post(onUpdated)
        }
    }

    /** Reads the charts document: `{"extensions": [{"id", "installs", "new7d"}, ...]}`. */
    internal fun parseCharts(text: String): Map<String, Long> {
        val list = JSONObject(text).optJSONArray("extensions") ?: return emptyMap()
        val out = LinkedHashMap<String, Long>()
        for (i in 0 until list.length()) {
            val item = list.optJSONObject(i) ?: continue
            val id = item.optString("id").trim()
            if (id.isEmpty() || !item.has("installs")) continue
            out[id] = item.optLong("installs", 0L).coerceAtLeast(0L)
        }
        return out
    }

    /** Sends one HTTPS request and returns the status code and body (at most 256 KB). */
    @Throws(IOException::class)
    private fun request(url: String): Pair<Int, String> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Spotishit-ExtensionStore")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    if (out.size() + n > 256 * 1024) throw IOException("charts response too large")
                    out.write(buffer, 0, n)
                }
                out.toString("UTF-8")
            }.orEmpty()
            return code to text
        } finally {
            conn.disconnect()
        }
    }
}
