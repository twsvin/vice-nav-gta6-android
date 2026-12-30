package com.vicenav.gta6.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val latestVersion: String,
    val downloadUrl: String,
    val releaseNotes: String,
    val sizeBytes: Long
)

/**
 * In-App OTA Self-Updater backed by GitHub Releases (twsvin/vice-nav-gta6-android).
 * Checks latest release tag, compares semantic versions (x.y / x.y.z), streams the APK
 * with live progress, and triggers Android's native Package Installer right inside the app!
 */
object AppUpdater {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/twsvin/vice-nav-gta6-android/releases/latest"

    fun isNewerVersion(remoteRaw: String, currentRaw: String): Boolean {
        val rParts = remoteRaw.trim().removePrefix("v").removePrefix("V")
            .split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = currentRaw.trim().removePrefix("v").removePrefix("V")
            .split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size, 3)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val cv = cParts.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    suspend fun checkLatestRelease(currentVersion: String): Result<AppUpdateInfo?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "ViceNavGTA6-Android/$currentVersion")
                }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                conn.disconnect()
                if (code !in 200..299) {
                    throw IllegalStateException("GitHub API HTTP $code")
                }

                val json = JSONObject(body)
                val tag = json.optString("tag_name", "").trim()
                val latestVer = tag.removePrefix("v").removePrefix("V")
                if (latestVer.isBlank() || !isNewerVersion(latestVer, currentVersion)) {
                    return@runCatching null
                }

                val assets = json.optJSONArray("assets")
                var apkUrl = ""
                var apkSize = 0L
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        val name = a.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = a.optString("browser_download_url", "")
                            apkSize = a.optLong("size", 0L)
                            break
                        }
                    }
                }
                if (apkUrl.isBlank()) {
                    throw IllegalStateException("最新版本未附帶 APK 檔案")
                }

                AppUpdateInfo(
                    latestVersion = latestVer,
                    downloadUrl = apkUrl,
                    releaseNotes = json.optString("body", "").trim(),
                    sizeBytes = apkSize
                )
            }
        }

    suspend fun downloadAndInstallApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (Int) -> Unit
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Clean up any stale older APKs
            updatesDir.listFiles()?.forEach { it.delete() }

            val targetFile = File(updatesDir, "ViceNavGTA6-v${info.latestVersion}.apk")

            // Follow GitHub -> CDN redirects manually across protocols/hosts cleanly
            var currentUrl = info.downloadUrl
            var conn: HttpURLConnection? = null
            var redirects = 0
            while (redirects < 6) {
                val c = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "ViceNavGTA6-Android")
                }
                val status = c.responseCode
                if (status in 301..308) {
                    val loc = c.getHeaderField("Location") ?: break
                    c.disconnect()
                    currentUrl = loc
                    redirects++
                } else {
                    conn = c
                    break
                }
            }
            val activeConn = conn ?: throw IllegalStateException("下載連線逾時")
            if (activeConn.responseCode !in 200..299) {
                val sc = activeConn.responseCode
                activeConn.disconnect()
                throw IllegalStateException("下載失敗 (HTTP $sc)")
            }

            val totalBytes = activeConn.contentLengthLong.takeIf { it > 0 } ?: info.sizeBytes
            var downloaded = 0L
            var lastPct = -1
            activeConn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        if (totalBytes > 0) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastPct) {
                                lastPct = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }
            activeConn.disconnect()
            onProgress(100)

            // If Android 8+ unknown-sources install permission isn't granted yet, open the exact toggle screen
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(permIntent)
                return@runCatching false
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        }
    }
}
