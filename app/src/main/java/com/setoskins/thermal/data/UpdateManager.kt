package com.setoskins.thermal.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

object UpdateManager {
    private const val LATEST_RELEASE_URL = "https://api.github.com/repos/SetoSkins/SetoSkins_Thermal_App/releases/latest"
    private const val APK_MIME = "application/vnd.android.package-archive"
    private const val FILE_PROVIDER_SUFFIX = ".fileprovider"
    private const val APK_CACHE_DIR = "update"

    data class UpdateInfo(
        val hasUpdate: Boolean,
        val latestVersion: String,
        val releaseNotes: String,
        val downloadUrl: String,
        val apkUrl: String = "",
        val apkSize: Long = 0L
    )

    suspend fun checkAppUpdate(context: Context): UpdateInfo = withContext(Dispatchers.IO) {
        try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val currentVersion = packageInfo.versionName ?: "0.0.0"

            val connection = URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.setRequestProperty("Accept", "application/vnd.github.v3+json")
            connection.setRequestProperty("User-Agent", "SetoSkins-Thermal-App")

            if (connection.responseCode == 200) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)

                val tagName = json.optString("tag_name", "")
                val body = json.optString("body", "")
                val htmlUrl = json.optString("html_url", "")

                var apkUrl = ""
                var apkSize = 0L
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", "")
                            apkSize = asset.optLong("size", 0L)
                            break
                        }
                    }
                }

                val hasUpdate = isVersionGreater(tagName, currentVersion)

                UpdateInfo(
                    hasUpdate = hasUpdate,
                    latestVersion = tagName,
                    releaseNotes = body,
                    downloadUrl = htmlUrl,
                    apkUrl = apkUrl,
                    apkSize = apkSize
                )
            } else {
                UpdateInfo(false, "", "", "")
            }
        } catch (e: Exception) {
            UpdateInfo(false, "", "", "")
        }
    }

    /**
     * 下载 APK 到应用私有缓存目录，[onProgress] 在 IO 线程回调（已下载字节数 / 总字节数）。
     * 总长度未知时 total 为 0。
     */
    suspend fun downloadApk(
        context: Context,
        url: String,
        expectedSize: Long = 0L,
        onProgress: (downloaded: Long, total: Long) -> Unit = { _, _ -> }
    ): File = withContext(Dispatchers.IO) {
        val connection = openFollowingRedirects(url)

        try {
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: expectedSize
            val dir = File(context.cacheDir, APK_CACHE_DIR).apply { mkdirs() }
            dir.listFiles()?.forEach { if (it.isFile) it.delete() }
            val target = File(dir, "SetoSkins-Thermal-${System.currentTimeMillis()}.apk")

            try {
                connection.inputStream.use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var downloaded = 0L
                        var lastPercent = -1
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val percent = if (total > 0) ((downloaded * 100) / total).toInt() else -1
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(downloaded, total)
                            }
                        }
                        output.flush()
                    }
                }
                if (target.length() <= 0L) throw IllegalStateException("下载内容为空")
                onProgress(target.length(), if (total > 0) total else target.length())
                target
            } catch (e: Throwable) {
                target.delete()
                throw e
            }
        } catch (e: CancellationException) {
            throw e
        } finally {
            connection.disconnect()
        }
    }

    /** 手动跟随 3xx 跳转（GitHub Release 资源会跳到 objects.githubusercontent.com）。 */
    private fun openFollowingRedirects(url: String): HttpURLConnection {
        var currentUrl = url
        var redirects = 0
        while (true) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 20000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SetoSkins-Thermal-App")
                setRequestProperty("Accept", "application/octet-stream")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank() || ++redirects > 5) {
                    throw IllegalStateException("下载地址无效")
                }
                currentUrl = if (location.startsWith("http", ignoreCase = true)) {
                    location
                } else {
                    URL(URL(currentUrl), location).toString()
                }
                continue
            }
            if (code !in 200..299) {
                conn.disconnect()
                throw IllegalStateException("服务器返回 HTTP $code")
            }
            return conn
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    /** 引导用户开启「安装未知应用」权限。 */
    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun installApk(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(
            context,
            context.packageName + FILE_PROVIDER_SUFFIX,
            apk
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun isVersionGreater(latest: String, current: String): Boolean {
        val latestClean = latest.removePrefix("v").substringBefore("-")
        val currentClean = current.removePrefix("v").substringBefore("-")

        val latestParts = latestClean.split(".").mapNotNull { it.toIntOrNull() }
        val currentParts = currentClean.split(".").mapNotNull { it.toIntOrNull() }

        val length = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until length) {
            val l = latestParts.getOrNull(i) ?: 0
            val c = currentParts.getOrNull(i) ?: 0
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }
}
