package dev.pambudi.moka.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** The latest GitHub Release: [version] is the tag without `v`. */
data class Release(val tag: String, val version: String, val notes: String, val apkUrl: String, val shaUrl: String?)

class ChecksumException : Exception("checksum mismatch")

/** Updates Moka from GitHub Releases. Network and file work block: call off the main thread. */
object Updater {
    const val REPO = "GilangPambudi/moka"

    /** The latest release with an APK, or null when there is none (no release, only pre-releases). */
    fun latest(): Release? {
        val text = try {
            get("https://api.github.com/repos/$REPO/releases/latest", api = true).readText()
        } catch (_: FileNotFoundException) {
            return null
        }
        val json = JSONObject(text)
        val tag = json.getString("tag_name")
        val assets = json.getJSONArray("assets")
        var apk: String? = null
        var sha: String? = null
        for (i in 0 until assets.length()) {
            val a = assets.getJSONObject(i)
            val name = a.getString("name")
            when {
                name.endsWith(".apk") -> apk = a.getString("browser_download_url")
                name.endsWith(".apk.sha256") -> sha = a.getString("browser_download_url")
            }
        }
        return apk?.let { Release(tag, tag.removePrefix("v"), json.optString("body"), it, sha) }
    }

    /** True when [remote] ("0.2.0") is newer than [current] ("0.1.0", "0.1.0-debug"). */
    fun isNewer(remote: String, current: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val r = parts(remote)
        val c = parts(current)
        for (i in 0 until maxOf(r.size, c.size)) {
            val d = r.getOrElse(i) { 0 } - c.getOrElse(i) { 0 }
            if (d != 0) return d > 0
        }
        return false
    }

    /** Release notes cut to [max] characters for the dialog. */
    fun trimNotes(notes: String, max: Int = 600): String {
        val clean = notes.replace("\r\n", "\n").trim()
        return if (clean.length <= max) clean else clean.take(max).trimEnd() + "…"
    }

    /** Downloads the APK into `cacheDir/update` with progress 0..100, then checks its SHA-256. */
    fun download(context: Context, release: Release, onProgress: (Int) -> Unit): File {
        val shaUrl = release.shaUrl ?: throw ChecksumException()
        val expected = get(shaUrl).readText().trim().substringBefore(' ').lowercase()
        val dir = File(context.cacheDir, "update").apply { deleteRecursively(); mkdirs() }
        val file = File(dir, "update.apk")
        val digest = MessageDigest.getInstance("SHA-256")
        val conn = get(release.apkUrl)
        val total = conn.contentLengthLong
        conn.inputStream.use { input ->
            file.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                var last = -1
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    digest.update(buf, 0, n)
                    done += n
                    if (total > 0) {
                        val pct = (done * 100 / total).toInt()
                        if (pct != last) { last = pct; onProgress(pct) }
                    }
                }
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (expected != actual) {
            file.delete()
            throw ChecksumException()
        }
        return file
    }

    /** Hands the APK to Android; [UpdateReceiver] shows the confirm screen. */
    fun install(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("base.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val intent = Intent(context, UpdateReceiver::class.java)
            val pi = PendingIntent.getBroadcast(context, id, intent, flags)
            session.commit(pi.intentSender)
        }
    }

    private fun get(url: String, api: Boolean = false): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            if (api) setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Moka")
            // Release assets redirect to objects.githubusercontent.com.
            instanceFollowRedirects = true
        }

    private fun HttpURLConnection.readText() = inputStream.bufferedReader().use { it.readText() }
}
