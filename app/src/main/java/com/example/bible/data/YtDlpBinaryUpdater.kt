package com.example.bible.data

import android.content.Context
import android.util.Log
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Запасное обновление yt-dlp напрямую с GitHub Releases.
 * Штатный апдейтер библиотеки ходит в api.github.com с коротким таймаутом
 * и часто не успевает скачать бинарник, из‑за чего остаётся сборка из APK 2025 года.
 */
internal object YtDlpBinaryUpdater {

    private const val TAG = "YtDlpBinaryUpdater"
    private const val USER_AGENT = "BibleApp-yt-dlp-updater"
    private const val CONNECT_TIMEOUT_MS = 30_000
    private const val READ_TIMEOUT_MS = 120_000

    fun binaryFile(context: Context): File {
        val dir = File(File(context.noBackupFilesDir, "youtubedl-android"), "yt-dlp")
        dir.mkdirs()
        return File(dir, "yt-dlp")
    }

    fun installLatest(context: Context): Boolean {
        return installFromUrl(context, YoutubeDownloadSupport.NIGHTLY_BINARY_URL) ||
            installFromUrl(context, YoutubeDownloadSupport.STABLE_BINARY_URL)
    }

    fun installFromUrl(context: Context, url: String): Boolean {
        val target = binaryFile(context)
        val tmp = File(context.cacheDir, "yt-dlp-download.bin")
        return try {
            download(url, tmp)
            val header = tmp.inputStream().use { input ->
                val buf = ByteArray(64)
                val read = input.read(buf).coerceAtLeast(0)
                buf.copyOf(read)
            }
            if (!YoutubeDownloadSupport.looksLikeYtDlpBinary(header, tmp.length())) {
                Log.w(TAG, "downloaded file is not a yt-dlp binary: ${tmp.length()} bytes from $url")
                tmp.delete()
                false
            } else {
                target.parentFile?.mkdirs()
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
                target.setReadable(true, false)
                target.setExecutable(true, false)
                context.getSharedPreferences("youtubedl-android", Context.MODE_PRIVATE)
                    .edit()
                    .putString("dlpVersion", "direct")
                    .putString("dlpVersionName", YoutubeDownloadSupport.MIN_YTDLP_DAY)
                    .apply()
                Log.i(TAG, "yt-dlp binary updated from $url (${target.length()} bytes)")
                true
            }
        } catch (e: Exception) {
            Log.w(TAG, "direct yt-dlp download failed from $url: ${e.message}")
            tmp.delete()
            false
        }
    }

    private fun download(url: String, dest: File) {
        dest.parentFile?.mkdirs()
        var current = url
        repeat(5) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "*/*")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val next = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("redirect without Location")
                    current = if (next.startsWith("http")) next else URL(URL(current), next).toString()
                    return@repeat
                }
                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code for $current")
                }
                conn.inputStream.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                return
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("too many redirects for $url")
    }
}
