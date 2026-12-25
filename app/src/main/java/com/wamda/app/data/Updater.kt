package com.wamda.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** In-app update from GitHub Releases: the release tag carries the version code as apk-vN. */
object Updater {

    data class Info(val versionCode: Int, val url: String, val size: Long)

    suspend fun check(repo: String, currentCode: Int): Info? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Wamda")
            }
            if (connection.responseCode != 200) return@withContext null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name")
            val code = tag.substringAfterLast('v').toIntOrNull() ?: return@withContext null
            if (code <= currentCode) return@withContext null
            val assets = json.optJSONArray("assets") ?: return@withContext null
            for (index in 0 until assets.length()) {
                val asset = assets.getJSONObject(index)
                val name = asset.optString("name")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    return@withContext Info(code, asset.optString("browser_download_url"), asset.optLong("size"))
                }
            }
            null
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun download(context: Context, info: Info, onProgress: (Int) -> Unit): File? =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(info.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 20000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Wamda")
                }
                if (connection.responseCode !in 200..299) return@withContext null
                val total = connection.contentLengthLong.takeIf { it > 0 } ?: info.size
                val target = File(context.cacheDir, "wamda-update.apk")
                connection.inputStream.use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var written = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            written += read
                            if (total > 0) onProgress(((written * 100) / total).toInt())
                        }
                    }
                }
                target
            } catch (_: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }
}
