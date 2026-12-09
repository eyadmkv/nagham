package com.eyadmkv.nagham.data.crash

import com.eyadmkv.nagham.ui.CrashActivity
import com.eyadmkv.nagham.ui.S

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.annotation.VisibleForTesting
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The crash report the app keeps on the device: the last uncaught exception, written to a file
 * before the process dies, then shown in [CrashActivity] so it can be copied, shared or fixed by
 * updating. Nothing leaves the device on its own.
 *
 * The screen lives in its own process (`:crash`, see the manifest) so it still opens when the main
 * process is the thing that broke, and the handler is never installed in that process, so a failure
 * inside the error screen ends with the system crash handling instead of a loop. The activity is
 * launched at most once per process, for the same reason.
 */
object CrashLog {

    private const val CRASH_PROCESS_SUFFIX = ":crash"
    private val launched = AtomicBoolean(false)

    fun file(context: Context): File = File(context.filesDir, "crash/last-crash.txt")

    fun exists(context: Context): Boolean = file(context).exists()

    fun read(context: Context): String =
        runCatching { file(context).readText() }.getOrDefault("")

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    /** Writes the report, opens the crash screen, then lets the process die. */
    fun install(context: Context) {
        val app = context.applicationContext
        if (isCrashProcess(app)) return
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(app, thread, error) }
            if (launched.compareAndSet(false, true)) {
                runCatching {
                    app.startActivity(
                        Intent(app, CrashActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            .putExtra(CrashActivity.EXTRA_SUMMARY, error.toString()),
                    )
                }
            }
            android.os.Process.killProcess(android.os.Process.myPid())
            kotlin.system.exitProcess(10)
        }
    }

    private fun isCrashProcess(context: Context): Boolean {
        val name: String? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Application.getProcessName()
        } else {
            val pid = android.os.Process.myPid()
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            manager.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName
        }
        return name?.endsWith(CRASH_PROCESS_SUFFIX) == true
    }

    @VisibleForTesting
    internal fun write(app: Context, thread: Thread, error: Throwable) {
        val target = file(app)
        target.parentFile?.mkdirs()
        val version = runCatching {
            app.packageManager.getPackageInfo(app.packageName, 0).versionName
        }.getOrNull().orEmpty()
        target.writeText(
            buildString {
                appendLine(S.s254)
                appendLine(
                    S.t_crash_time(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())),
                )
                appendLine(S.t_crash_thread(thread.name))
                appendLine(
                    S.t_crash_device(Build.MANUFACTURER + " " + Build.MODEL, Build.VERSION.RELEASE),
                )
                appendLine(S.t_crash_version(version))
                appendLine()
                appendLine(Log.getStackTraceString(error))
            },
        )
    }
}
