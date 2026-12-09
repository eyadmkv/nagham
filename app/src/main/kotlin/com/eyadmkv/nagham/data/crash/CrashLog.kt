package com.eyadmkv.nagham.data.crash

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The crash report the app keeps on the device: the last uncaught exception, written to a file
 * before the process dies so the About screen can show it. Nothing leaves the device.
 */
object CrashLog {

    fun file(context: Context): File = File(context.filesDir, "crash/last-crash.txt")

    fun exists(context: Context): Boolean = file(context).exists()

    fun read(context: Context): String =
        runCatching { file(context).readText() }.getOrDefault("")

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    /** Writes the report, then lets the platform handler finish the crash as usual. */
    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val target = file(app)
                target.parentFile?.mkdirs()
                val version = runCatching {
                    app.packageManager.getPackageInfo(app.packageName, 0).versionName
                }.getOrNull().orEmpty()
                target.writeText(
                    buildString {
                        appendLine("نغم — تقرير عطل")
                        appendLine(
                            "الوقت: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()),
                        )
                        appendLine("الخيط: " + thread.name)
                        appendLine(
                            "الجهاز: " + Build.MANUFACTURER + " " + Build.MODEL +
                                " · أندرويد " + Build.VERSION.RELEASE,
                        )
                        appendLine("الإصدار: " + version)
                        appendLine()
                        appendLine(Log.getStackTraceString(error))
                    },
                )
            }
            previous?.uncaughtException(thread, error)
        }
    }
}
