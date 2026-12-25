package io.github.error404e2.hokkaido2027.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

@Serializable
data class AppVersionInfo(
    val versionCode: Int = 0,
    val versionName: String = "",
    val apkUrl: String = "",
    val notes: String = "",
    val publishedAt: String = "",
)

enum class InstallOutcome {
    LAUNCHED,
    NEED_PERMISSION,
    FAILED,
}

object AppUpdater {
    const val VERSION_JSON_URL =
        "https://github.com/error404e2/hokkaido-2027-android/releases/download/latest/version.json"

    suspend fun checkForUpdate(
        client: OkHttpClient,
        json: Json,
        currentVersionCode: Int,
    ): AppVersionInfo? = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("$VERSION_JSON_URL?t=${System.currentTimeMillis()}")
            .header("User-Agent", "Hokkaido2027Android/Updater")
            .header("Cache-Control", "no-cache")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val body = resp.body?.string() ?: throw IllegalStateException("Empty version.json")
            val info = json.decodeFromString<AppVersionInfo>(body)
            if (info.versionCode > currentVersionCode && info.apkUrl.startsWith("https://")) {
                info
            } else {
                null
            }
        }
    }

    suspend fun downloadApk(
        context: Context,
        client: OkHttpClient,
        apkUrl: String,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates")
        if (!dir.exists()) dir.mkdirs()
        val tmpFile = File(dir, "hokkaido-update.apk.tmp")
        val targetFile = File(dir, "hokkaido-update.apk")
        if (tmpFile.exists()) tmpFile.delete()

        val req = Request.Builder()
            .url(apkUrl)
            .header("User-Agent", "Hokkaido2027Android/Updater")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("下载失败 HTTP ${resp.code}")
            val body = resp.body ?: throw IllegalStateException("下载内容为空")
            val total = body.contentLength()
            var readTotal = 0L
            var lastReported = -1
            body.byteStream().use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        readTotal += n
                        if (total > 0L) {
                            val pct = ((readTotal * 100L) / total).toInt().coerceIn(0, 100)
                            if (pct != lastReported) {
                                lastReported = pct
                                onProgress(pct / 100f)
                            }
                        }
                    }
                    output.flush()
                }
            }
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tmpFile.renameTo(targetFile)) {
            tmpFile.copyTo(targetFile, overwrite = true)
            tmpFile.delete()
        }
        onProgress(1f)
        targetFile
    }

    fun installApk(context: Context, apkFile: File): InstallOutcome {
        if (!apkFile.exists()) return InstallOutcome.FAILED
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching {
                context.startActivity(permIntent)
                InstallOutcome.NEED_PERMISSION
            }.getOrDefault(InstallOutcome.FAILED)
        }

        val apkUri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        }.getOrNull() ?: return InstallOutcome.FAILED

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(installIntent)
            InstallOutcome.LAUNCHED
        }.getOrDefault(InstallOutcome.FAILED)
    }
}
