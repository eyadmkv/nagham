package com.eyadmkv.nagham.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** What the update manifest says about the build it is offering. */
data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val url: String,
    val sha256: String,
    val notes: String,
)

/**
 * The app's only network call: one GET of the manifest on the portfolio, compared against the
 * installed versionCode. No account, no telemetry, nothing else leaves the device.
 */
object UpdateGate {

    const val ManifestUrl = "https://eyadmkv.vercel.app/api/updates/nagham"

    suspend fun check(currentVersionCode: Int, userAgent: String): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(ManifestUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", userAgent)
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()
            val json = JSONObject(body)
            val info = UpdateInfo(
                versionCode = json.optInt("versionCode", 0),
                versionName = json.optString("versionName"),
                url = json.optString("url"),
                sha256 = json.optString("sha256"),
                notes = json.optString("notes"),
            )
            if (info.versionCode > currentVersionCode && info.url.isNotBlank()) info else null
        }.getOrNull()
    }
}
