package com.zama.edit.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-app patch update: reads one small JSON file from the project's own GitHub repo and, if a newer
 * versionCode is published, downloads that APK and hands it to the system installer.
 *
 * Nothing runs in the background: the check happens only when he taps the row in Settings, and the
 * APK download is the only network use in the whole app.
 */
object UpdateChecker {

    const val MANIFEST_URL =
        "https://raw.githubusercontent.com/mohammadzama111/zama-edit-source/main/update.json"

    data class Info(val versionCode: Int, val versionName: String, val apkUrl: String, val notes: String)

    sealed class Result {
        object UpToDate : Result()
        data class Available(val info: Info) : Result()
        data class Failed(val message: String) : Result()
    }

    fun parse(body: String): Info? = runCatching {
        val o = JSONObject(body)
        Info(
            versionCode = o.getInt("versionCode"),
            versionName = o.optString("versionName", ""),
            apkUrl = o.optString("apkUrl", ""),
            notes = o.optString("notes", "")
        )
    }.getOrNull()

    /** The whole update decision, kept pure so it can be unit tested without a network. */
    fun decide(info: Info?, currentVersionCode: Int): Result = when {
        info == null -> Result.Failed("update.json padh nahi paya")
        info.versionCode <= currentVersionCode -> Result.UpToDate
        info.apkUrl.isBlank() -> Result.Failed("Naya version hai par file abhi publish nahi hui")
        else -> Result.Available(info)
    }

    fun check(currentVersionCode: Int): Result = try {
        val conn = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("Accept", "application/json")
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        decide(parse(body), currentVersionCode)
    } catch (t: Throwable) {
        Result.Failed(t.message ?: "Internet nahi mila")
    }

    /** Downloads the published APK into cache and returns the file. Throws on any failure. */
    fun download(context: Context, info: Info): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apk = File(dir, "zama-edit-" + info.versionCode + ".apk")
        val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = true
        }
        conn.inputStream.use { input -> apk.outputStream().use { output -> input.copyTo(output) } }
        conn.disconnect()
        require(apk.length() > 100_000L) { "file chhoti hai" }
        return apk
    }

    /** Hands the downloaded APK to Android's installer; the user still confirms the install. */
    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
