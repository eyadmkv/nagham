package com.eyadmkv.nagham.data.update

import com.eyadmkv.nagham.ui.S

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import com.eyadmkv.nagham.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * The second half of the update gate: fetch the APK the manifest points at, check it against the
 * hash in the manifest, then hand it to the system installer as a PackageInstaller session. The
 * unknown-sources prompt is the system's; a session that needs it comes back as
 * STATUS_PENDING_USER_ACTION and [UpdateInstallReceiver] opens that screen.
 */
object UpdateInstaller {

    const val ActionInstallResult = "com.eyadmkv.nagham.INSTALL_RESULT"

    suspend fun download(context: Context, info: UpdateInfo, onProgress: (Int) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, "nagham-${info.versionName}.apk")
            val connection = (URL(info.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 20000
                setRequestProperty("User-Agent", "Nagham")
                setRequestProperty("Accept", "application/vnd.android.package-archive")
            }
            try {
                val total = connection.contentLengthLong
                connection.inputStream.use { input ->
                    target.outputStream().use { out ->
                        val buffer = ByteArray(64 * 1024)
                        var read = 0L
                        var lastPercent = -1
                        while (true) {
                            val count = input.read(buffer)
                            if (count <= 0) break
                            out.write(buffer, 0, count)
                            read += count
                            if (total > 0) {
                                val percent = (read * 100 / total).toInt()
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    onProgress(percent)
                                }
                            }
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }
            val actual = sha256(target)
            if (info.sha256.isNotBlank() && !actual.equals(info.sha256, ignoreCase = true)) {
                target.delete()
                throw IllegalStateException(S.s142)
            }
            target
        }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count <= 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun install(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            session.openWrite("nagham.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { input -> input.copyTo(out) }
                session.fsync(out)
            }
            val intent = Intent(context, UpdateInstallReceiver::class.java).setAction(ActionInstallResult)
            val pending = PendingIntent.getBroadcast(
                context,
                sessionId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(pending.intentSender)
        }
    }
}

/**
 * What the last install did, for the screen that offered it.
 *
 * The session answers long after the download coroutine has returned, so its outcome needs a place
 * to land that the UI can still read. Nothing is shown for a successful hand-off: the system
 * installer is about to take over the screen.
 */
object UpdateInstallState {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun fail(text: String) {
        _message.value = text
    }

    fun clear() {
        _message.value = null
    }
}

/**
 * The system's answer to a committed session.
 *
 * The status arrives in [PackageInstaller.EXTRA_STATUS] ("android.content.pm.extra.STATUS") and the
 * screen the person has to confirm on arrives in [Intent.EXTRA_INTENT]. Reading the status from a
 * key of our own meant the pending-user-action case never matched, so the confirmation screen was
 * never opened and the update simply never installed - downloaded, then nothing.
 */
class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(confirm)
            }
            PackageInstaller.STATUS_SUCCESS -> UpdateInstallState.clear()
            else -> {
                val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                val line = context.getString(R.string.update_install_failed)
                UpdateInstallState.fail(if (detail.isNullOrBlank()) line else "$line ($detail)")
            }
        }
    }
}
