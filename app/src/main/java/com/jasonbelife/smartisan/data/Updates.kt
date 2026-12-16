package com.jasonbelife.smartisan.data

import android.content.Context
import android.content.ContentValues
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import kotlin.coroutines.coroutineContext
import java.net.URL

// Primary source is GitHub; Gitee stays as the domestic fallback because
// GitHub release downloads frequently stall or fail outright in mainland networks.
private const val GITEE = "https://gitee.com/jasonbelife/SmartisanOS-IconPack"
// Also the only source carrying an asset size, which the Gitee API omits.
private const val GITHUB_REPO = "hc0410/SmartisanOS-IconPack"
private const val USER_AGENT = "SmartisanIconPack"

// api.github.com and release downloads are frequently unreachable from
// mainland-China networks, so every request walks a list of routes: GitHub
// direct, then the GitHub acceleration proxies, then Gitee.
// The APK signature check by the system installer is the real guarantee that a
// proxied download is intact.
// 2026-12-16 起 GitHub release 是发布源（Gitee 有 100 MB 附件上限），Gitee 退为国内兜底。
private val API_URLS = listOf(
    "https://api.github.com/repos/$GITHUB_REPO/releases/latest",
    "https://ghfast.top/https://api.github.com/repos/$GITHUB_REPO/releases/latest",
    "https://gh-proxy.com/https://api.github.com/repos/$GITHUB_REPO/releases/latest",
    "https://gitee.com/api/v5/repos/jasonbelife/SmartisanOS-IconPack/releases/latest",
)
// Measured 2026-12-13: direct ~12KB/s, gh-proxy ~6KB/s, ghfast ~374KB/s from the
// dev machine, and direct is often blocked outright on mainland networks, so the
// fastest accelerator leads; the size check still guards every route.
private val DOWNLOAD_PREFIXES = listOf(
    "https://ghfast.top/",
    "",
    "https://gh-proxy.com/",
)

data class ReleaseInfo(
    val version: String,
    val url: String,
    val notes: String?,
    val size: Long,
)

suspend fun fetchLatestRelease(): ReleaseInfo? = withContext(Dispatchers.IO) {
    for (api in API_URLS) {
        val info = httpGetJson(api)?.let(::parseRelease)
        if (info != null) return@withContext info
    }
    null
}

private fun httpGetJson(url: String): String? = runCatching {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.instanceFollowRedirects = true
    conn.setRequestProperty("Accept", "application/json")
    conn.setRequestProperty("User-Agent", USER_AGENT)
    conn.connectTimeout = 10_000
    conn.readTimeout = 15_000
    val code = conn.responseCode
    val body = (if (code == 200) conn.inputStream else conn.errorStream)
        ?.bufferedReader()?.use { it.readText() }.orEmpty()
    conn.disconnect()
    if (code == 200) body else null
}.getOrNull()

private fun parseRelease(body: String): ReleaseInfo? = runCatching {
    val json = JSONObject(body)
    val version = json.getString("tag_name").trim().removePrefix("v").removePrefix("V")
    val notes = json.optString("body").ifBlank { null }
    val assets = json.optJSONArray("assets") ?: return@runCatching null
    for (i in 0 until assets.length()) {
        val asset = assets.getJSONObject(i)
        if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
            return@runCatching ReleaseInfo(
                version = version,
                url = asset.getString("browser_download_url"),
                notes = notes,
                size = asset.optLong("size"),
            )
        }
    }
    null
}.getOrNull()

fun isNewerVersion(remote: String, local: String): Boolean {
    val r = versionParts(remote)
    val l = versionParts(local)
    if (r.isEmpty() || l.isEmpty()) return remote.trim() != local.trim()
    for (i in 0 until maxOf(r.size, l.size)) {
        val a = r.getOrElse(i) { 0 }
        val b = l.getOrElse(i) { 0 }
        if (a != b) return a > b
    }
    return false
}

private fun versionParts(version: String): List<Int> =
    version.trim().removePrefix("v").removePrefix("V")
        .split('.', '-', '_', ' ')
        .mapNotNull { part -> part.takeWhile(Char::isDigit).toIntOrNull() }

suspend fun downloadUpdate(
    context: Context,
    url: String,
    expectedSize: Long = 0L,
    onProgress: (Float) -> Unit,
): File? = withContext(Dispatchers.IO) {
    val dest = File(context.cacheDir, "update.apk")
    // The GitHub accelerators only understand github.com URLs; a Gitee link is
    // already served from a domestic CDN and must be fetched as-is.
    val prefixes = if (url.startsWith(GITEE)) listOf("") else DOWNLOAD_PREFIXES
    for (prefix in prefixes) {
        coroutineContext.ensureActive()
        onProgress(0f)
        val ok = runCatching { downloadOnce(dest, prefix + url, onProgress) }.getOrDefault(false)
        coroutineContext.ensureActive()
        if (ok && (expectedSize <= 0L || dest.length() == expectedSize)) return@withContext dest
    }
    dest.delete()
    null
}

private suspend fun downloadOnce(dest: File, url: String, onProgress: (Float) -> Unit): Boolean {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.instanceFollowRedirects = true
    conn.setRequestProperty("User-Agent", USER_AGENT)
    conn.connectTimeout = 15_000
    conn.readTimeout = 30_000
    return try {
        if (conn.responseCode != 200) return false
        conn.inputStream.use { input ->
            val total = conn.contentLengthLong
            FileOutputStream(dest).use { out ->
                val buffer = ByteArray(64 * 1024)
                var done = 0L
                while (true) {
                    coroutineContext.ensureActive()
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    done += n
                    coroutineContext.ensureActive()
                    if (total > 0) onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                }
                // Gitee does not report an asset size in its release JSON, so the
                // served Content-Length is the only completeness signal on that route.
                if (total > 0 && done != total) return false
            }
        }
        true
    } finally {
        conn.disconnect()
    }
}

enum class InstallResult { Started, NeedsPermission, Failed }

// Keeps a user-visible copy of the release APK; the in-app updater itself only
// uses cacheDir, which the system may clear at any time.
fun saveApkToDownloads(context: Context, apk: File, name: String): Boolean = runCatching {
    if (Build.VERSION.SDK_INT >= 29) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return@runCatching false
        context.contentResolver.openOutputStream(uri, "wt")
            ?.use { out -> apk.inputStream().use { it.copyTo(out) } }
            ?: return@runCatching false
        true
    } else {
        @Suppress("DEPRECATION")
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        dir.mkdirs()
        val dest = File(dir, name)
        apk.copyTo(dest, overwrite = true)
        MediaScannerConnection.scanFile(
            context,
            arrayOf(dest.absolutePath),
            arrayOf("application/vnd.android.package-archive"),
            null,
        )
        true
    }
}.getOrDefault(false)

fun installUpdate(context: Context, apk: File): InstallResult {
    if (!context.packageManager.canRequestPackageInstalls()) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
        return InstallResult.NeedsPermission
    }
    return runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        InstallResult.Started
    }.getOrDefault(InstallResult.Failed)
}
