package com.eyadmkv.nagham.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.eyadmkv.nagham.R
import com.eyadmkv.nagham.data.crash.CrashLog
import com.eyadmkv.nagham.data.update.UpdateGate
import com.eyadmkv.nagham.data.update.UpdateInfo
import com.eyadmkv.nagham.data.update.UpdateInstaller
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.Locale

/**
 * The screen shown when the app dies from an uncaught exception.
 *
 * It is a plain [Activity] with plain views on purpose: no Compose, no view model, no dependency
 * injection, no database, no cached state. Whatever broke the app is very likely in one of those,
 * and this screen has to work anyway. It runs in its own process (`:crash`) and leads with the
 * update, because the commonest thing a person can do about a crash is take the fix.
 *
 * Actions: update when there is one, otherwise open the app again; copy the whole report in one
 * tap; send it; retry the update check when the network was down.
 */
class CrashActivity : Activity() {

    private enum class State { Checking, UpdateAvailable, NoUpdate, Offline }

    private lateinit var root: LinearLayout
    private lateinit var statusLine: TextView
    private lateinit var primary: Button
    private lateinit var secondary: Button
    private lateinit var body: TextView
    private lateinit var detailsPanel: LinearLayout

    private var state = State.Checking
    private var update: UpdateInfo? = null
    private var checking = false
    private var busy = false
    private var logText = ""
    private var detailsShown = false

    private val main = Handler(Looper.getMainLooper())

    private val ink = Color.parseColor("#E4E2E0")
    private val soft = Color.parseColor("#CDC5BD")
    private val accent = Color.parseColor("#F5B975")
    private val onAccent = Color.parseColor("#462900")
    private val surface = Color.parseColor("#211F1D")
    private val edge = Color.parseColor("#4C463F")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        logText = CrashLog.read(this).ifBlank { intent.getStringExtra(EXTRA_SUMMARY).orEmpty() }
        runCatching { setContentView(build()) }.onFailure { finish() }
        render()
        checkForUpdate()
    }

    // ------------------------------------------------------------------ build

    private fun build(): View {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(34), dp(22), dp(26))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#151311"), Color.parseColor("#1D1B19")),
            )
        }

        root.addView(glyph())
        root.addView(
            TextView(this).apply {
                text = getString(R.string.crash_title)
                setTextColor(ink)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(0, dp(18), 0, 0)
            },
        )
        body = TextView(this).apply {
            setTextColor(soft)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            setLineSpacing(dp(6).toFloat(), 1f)
            setPadding(dp(4), dp(10), dp(4), dp(18))
        }
        root.addView(body)

        primary = Button(this).apply {
            isAllCaps = false
            setTextColor(onAccent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            background = GradientDrawable().apply {
                cornerRadius = dp(26).toFloat()
                setColor(accent)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54),
            )
            setOnClickListener { onPrimary() }
        }
        root.addView(primary)

        secondary = Button(this).apply {
            isAllCaps = false
            setTextColor(ink)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            background = GradientDrawable().apply {
                cornerRadius = dp(26).toFloat()
                setColor(Color.TRANSPARENT)
                setStroke(dp(1), edge)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50),
            ).apply { topMargin = dp(10) }
            setOnClickListener { onSecondary() }
        }
        root.addView(secondary)

        // The report itself, one tap away, whatever the update check is doing.
        root.addView(
            Button(this).apply {
                text = getString(R.string.crash_copy)
                isAllCaps = false
                setTextColor(accent)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                background = null
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(46),
                ).apply { topMargin = dp(4) }
                setOnClickListener { copyReport() }
            },
        )

        statusLine = TextView(this).apply {
            setTextColor(soft)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, 0)
            visibility = View.GONE
        }
        root.addView(statusLine)

        root.addView(
            TextView(this).apply {
                text = getString(R.string.crash_details_show)
                setTextColor(soft)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
                setPadding(0, dp(14), 0, 0)
                setOnClickListener {
                    detailsShown = !detailsShown
                    text = getString(
                        if (detailsShown) R.string.crash_details_hide else R.string.crash_details_show,
                    )
                    detailsPanel.visibility = if (detailsShown) View.VISIBLE else View.GONE
                }
            },
        )

        detailsPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(surface)
            }
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(240),
            ).apply { topMargin = dp(12) }
        }
        detailsPanel.addView(
            TextView(this).apply {
                text = versionLine()
                setTextColor(soft)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setPadding(0, 0, 0, dp(8))
            },
        )
        val trace = TextView(this).apply {
            text = logText.ifBlank { getString(R.string.crash_no_details) }
            setTextColor(ink)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        detailsPanel.addView(
            ScrollView(this).apply { addView(trace) },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { weight = 1f },
        )
        root.addView(detailsPanel)

        val scroll = ScrollView(this).apply { addView(root) }
        return scroll
    }

    private fun glyph(): View = TextView(this).apply {
        text = "!"
        setTextColor(accent)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#2C2927"))
            setStroke(dp(2), accent)
        }
        layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        }
    }

    private fun versionLine(): String = getString(
        R.string.crash_version,
        digits(
            runCatching {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0).versionName
            }.getOrNull().orEmpty(),
        ),
    )

    // ------------------------------------------------------------------ state

    private fun render() {
        body.text = getString(
            when (state) {
                State.Checking -> R.string.crash_body_checking
                State.UpdateAvailable -> R.string.crash_body_update
                State.NoUpdate -> R.string.crash_body_no_update
                State.Offline -> R.string.crash_body_offline
            },
        )
        primary.text = getString(
            if (state == State.UpdateAvailable) R.string.crash_update else R.string.crash_restart,
        )
        secondary.text = getString(
            when (state) {
                State.Offline -> R.string.crash_retry
                State.NoUpdate -> R.string.crash_share
                else -> R.string.crash_restart
            },
        )
        secondary.visibility = if (state == State.Checking) View.GONE else View.VISIBLE
        primary.isEnabled = !busy
    }

    private fun setStatus(text: String?) {
        statusLine.text = text.orEmpty()
        statusLine.visibility = if (text.isNullOrBlank()) View.GONE else View.VISIBLE
    }

    private fun checkForUpdate() {
        if (checking) return
        checking = true
        state = State.Checking
        render()
        Thread {
            val found = runCatching {
                runBlocking {
                    UpdateGate.check(currentVersionCode(), "Nagham")
                }
            }
            main.post {
                checking = false
                found.fold(
                    onSuccess = { info ->
                        update = info
                        state = if (info != null) State.UpdateAvailable else State.NoUpdate
                    },
                    onFailure = { state = State.Offline },
                )
                render()
            }
        }.start()
    }

    private fun onPrimary() {
        when (state) {
            State.UpdateAvailable -> startUpdate()
            else -> restart()
        }
    }

    private fun onSecondary() {
        when (state) {
            State.Offline -> checkForUpdate()
            State.NoUpdate -> share()
            else -> restart()
        }
    }

    /** Downloads the build the manifest points at, verifies its hash, then hands it to the installer. */
    private fun startUpdate() {
        val info = update ?: return restart()
        if (busy) return
        busy = true
        render()
        setStatus(getString(R.string.crash_downloading, digits("0")))
        Thread {
            val result = runCatching {
                runBlocking {
                    val apk: File = UpdateInstaller.download(this@CrashActivity, info) { percent ->
                        main.post {
                            setStatus(getString(R.string.crash_downloading, digits(percent.toString())))
                        }
                    }
                    apk
                }
            }
            main.post {
                busy = false
                render()
                result.fold(
                    onSuccess = { apk ->
                        setStatus(getString(R.string.crash_opening_installer))
                        runCatching { UpdateInstaller.install(this@CrashActivity, apk) }
                            .onFailure {
                                setStatus(getString(R.string.crash_install_failed))
                                state = State.NoUpdate
                                render()
                            }
                    },
                    onFailure = {
                        setStatus(getString(R.string.crash_install_failed))
                        state = State.Offline
                        render()
                    },
                )
            }
        }.start()
    }

    private fun copyReport() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("nagham crash", logText))
        Toast.makeText(this, R.string.crash_copied, Toast.LENGTH_SHORT).show()
    }

    private fun share() {
        runCatching {
            startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, getString(R.string.crash_share_subject))
                        putExtra(Intent.EXTRA_TEXT, logText)
                    },
                    getString(R.string.crash_share),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    /**
     * The report has been read, so it stops being "the last crash": nothing else ever deleted
     * the file, which is why About offered the same crash forever. It stays on disk while the
     * screen is up, so Share has something to send.
     */
    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) CrashLog.clear(this)
    }

    private fun restart() {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            runCatching { startActivity(launch) }
        }
        finish()
    }

    @Suppress("DEPRECATION")
    private fun currentVersionCode(): Int = runCatching {
        packageManager.getPackageInfo(packageName, 0).versionCode
    }.getOrDefault(0)

    private fun digits(text: String): String {
        if (!Locale.getDefault().language.equals("ar", ignoreCase = true)) return text
        return buildString {
            for (ch in text) append(if (ch in '0'..'9') ('\u0660' + (ch - '0')) else ch)
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    companion object {
        const val EXTRA_SUMMARY = "com.eyadmkv.nagham.extra.CRASH_SUMMARY"
    }
}
