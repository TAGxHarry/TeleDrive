package com.teledrive.app.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.teledrive.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class OtaReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String,
    val changelog: List<String> = emptyList(),
    val isCompulsory: Boolean = false
)

sealed class OtaState {
    data object Idle : OtaState()
    data object Checking : OtaState()
    data class UpToDate(val currentVersion: String) : OtaState()
    data class UpdateAvailable(val release: OtaReleaseInfo) : OtaState()
    data class Downloading(val progress: Float) : OtaState()
    data class Error(val message: String) : OtaState()
}

class OtaUpdater(private val context: Context) {

    suspend fun checkForUpdate(githubRepoOrUrl: String, silentIfCurrentOrError: Boolean = false): OtaState = withContext(Dispatchers.IO) {
        val raw = githubRepoOrUrl.trim().ifBlank {
            "https://raw.githubusercontent.com/TAGxHarry/TeleDrive/main/version.json"
        }

        if (raw.startsWith("http://", ignoreCase = true)) {
            return@withContext if (silentIfCurrentOrError) OtaState.Idle else OtaState.Error("HTTPS is required for update URLs")
        }
        val apiUrl = if (raw.startsWith("https://", ignoreCase = true)) {
            raw
        } else {
            "https://api.github.com/repos/$raw/releases/latest"
        }

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "TeleDrive-Android")
            }

            if (conn.responseCode !in 200..299) {
                return@withContext if (silentIfCurrentOrError) OtaState.Idle else OtaState.Error("HTTP ${conn.responseCode}")
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)

            // Support version.json format (versionCode + versionName + graceDays + forceUpdate + apkUrl + changelog)
            val remoteCode = json.optInt("versionCode", 0)
            val remoteTag = json.optString(
                "versionName",
                json.optString("tag_name", json.optString("version", ""))
            ).removePrefix("v").trim()
            val notes = json.optString("body", json.optString("notes", ""))
            val changelog = json.optJSONArray("changelog")?.let { arr ->
                List(arr.length()) { i -> arr.optString(i).trim() }.filter { it.isNotBlank() }
            } ?: notes.lines().map { it.trim() }.filter { it.isNotBlank() }

            var apkUrl = json.optString("apkUrl", json.optString("apk_url", ""))
            if (apkUrl.isBlank() && json.has("assets")) {
                val assets = json.getJSONArray("assets")
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val dlUrl = asset.optString("browser_download_url", "")
                    if (dlUrl.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = dlUrl
                        break
                    }
                }
            }

            if (remoteTag.isBlank() || apkUrl.isBlank()) {
                return@withContext if (silentIfCurrentOrError) OtaState.Idle else OtaState.Error("No APK asset found in release")
            }
            if (!apkUrl.startsWith("https://", ignoreCase = true)) {
                return@withContext if (silentIfCurrentOrError) OtaState.Idle else OtaState.Error("Insecure APK download URL (HTTPS required)")
            }

            val hasUpdate = if (remoteCode > 0) {
                remoteCode > BuildConfig.VERSION_CODE
            } else {
                isNewerVersion(remoteTag, BuildConfig.VERSION_NAME)
            }

            if (hasUpdate) {
                val trackKey = if (remoteCode > 0) "first_seen_code_$remoteCode" else "first_seen_ver_$remoteTag"
                val graceDays = json.optInt("graceDays", 7).coerceAtLeast(1)
                val forceUpdate = json.optBoolean("forceUpdate", false)
                val prefs = context.getSharedPreferences("teledrive_update_prefs", Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                val firstSeen = prefs.getLong(trackKey, 0L).let { saved ->
                    if (saved == 0L) {
                        prefs.edit().putLong(trackKey, now).apply()
                        now
                    } else saved
                }
                val daysPassed = (now - firstSeen) / (24L * 60L * 60L * 1000L)
                val compulsory = forceUpdate || daysPassed >= graceDays

                OtaState.UpdateAvailable(
                    OtaReleaseInfo(
                        versionCode = remoteCode,
                        versionName = remoteTag,
                        apkUrl = apkUrl,
                        notes = notes,
                        changelog = changelog,
                        isCompulsory = compulsory
                    )
                )
            } else {
                if (silentIfCurrentOrError) OtaState.Idle else OtaState.UpToDate(BuildConfig.VERSION_NAME)
            }
        } catch (e: Exception) {
            if (silentIfCurrentOrError) OtaState.Idle else OtaState.Error(e.message ?: "Update check failed")
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadAndInstall(
        apkUrl: String,
        onProgress: (Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!apkUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("HTTPS is required for APK download"))
        }
        val otaDir = File(context.cacheDir, "ota").apply { mkdirs() }
        val outFile = File(otaDir, "teledrive_update.apk")
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 30000
            }
            if (conn.responseCode !in 200..299) {
                outFile.delete()
                return@withContext Result.failure(java.io.IOException("HTTP ${conn.responseCode}"))
            }
            val total = conn.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L

            conn.inputStream.use { inp ->
                FileOutputStream(outFile).use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = inp.read(buf)
                        if (read == -1) break
                        out.write(buf, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            outFile.delete()
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = remote.split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
