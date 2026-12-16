package dev.blinklike

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewTreeObserver
import android.widget.LinearLayout
import android.widget.TextView

/** One-circle screen: tap it to fix whatever setup is missing, then to turn watching on and off. */
class MainActivity : Activity() {

    private lateinit var circle: TextView
    private lateinit var hint: TextView
    private lateinit var cameraRow: TextView
    private lateinit var tapRow: TextView
    private var breathing: ObjectAnimator? = null
    private var lastTapAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(BG)

        circle = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 40f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setOnClickListener { onCircleTapped() }
        }
        hint = text(15f, MUTED).apply { gravity = Gravity.CENTER }
        cameraRow = row { askCamera() }
        tapRow = row { openAutoTapSettings() }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(72), dp(24), dp(32))
            addView(text(28f, Color.WHITE).apply { text = "Blink Like"; typeface = Typeface.DEFAULT_BOLD })
            addView(text(15f, MUTED).apply { text = "Blink once for the next post, twice to like" })
            addView(circle, LinearLayout.LayoutParams(dp(220), dp(220)).apply {
                topMargin = dp(56); bottomMargin = dp(24)
            })
            addView(hint, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(40)
            })
            addView(cameraRow, rowParams())
            addView(tapRow, rowParams())
        })
        if (savedInstanceState == null) holdSplashForAnimation() // rotation etc. rebuild the screen with no splash
    }

    /** The app is ready in ~0.3 s, which would cut the 1 s blink animation short; hold the first frame until it ends. */
    private fun holdSplashForAnimation() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return // no system splash screen before Android 12
        val shownAt = SystemClock.uptimeMillis()
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (SystemClock.uptimeMillis() - shownAt < 1000) return false
                content.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) render() // e.g. after Pause/Stop in the notification shade
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, perms, results)
        render()
    }

    private fun cameraAllowed() =
        checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    private fun autoTapOn() = TapService.instance != null

    /** The circle does the next thing needed: allow camera, turn on auto-tap, or switch watching. */
    private fun onCircleTapped() {
        // the service flips its flags asynchronously, so a fast second tap would undo the first
        if (SystemClock.uptimeMillis() - lastTapAt < 500) return // keep longer than the 400 ms render below
        lastTapAt = SystemClock.uptimeMillis()
        val intent = Intent(this, BlinkService::class.java)
        when {
            // the notification can be swiped away on Android 14+, so resume must work from here too
            BlinkService.running && BlinkService.paused -> startService(intent.setAction(BlinkService.ACTION_RESUME))
            BlinkService.running -> startService(intent.setAction(BlinkService.ACTION_STOP))
            !cameraAllowed() -> askCamera()
            !autoTapOn() -> openAutoTapSettings()
            else -> startForegroundService(intent)
        }
        circle.postDelayed(::render, 400) // service flips its flag asynchronously
    }

    private fun askCamera() =
        requestPermissions(arrayOf(Manifest.permission.CAMERA, Manifest.permission.POST_NOTIFICATIONS), 1)

    private fun openAutoTapSettings() = startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    private fun render() {
        val camera = cameraAllowed()
        val tap = autoTapOn()
        val on = BlinkService.running // the rows below show what's missing; ON matches the notification

        circle.text = if (on) "ON" else "OFF"
        circle.contentDescription = "Blink Like " + (if (on) "on" else "off")
        circle.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            if (on) {
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf(0xFFF58529.toInt(), 0xFFDD2A7B.toInt(), 0xFF8134AF.toInt())
            } else {
                setColor(SURFACE)
                setStroke(dp(3), 0xFF3A3A46.toInt())
            }
        }
        circle.setTextColor(if (on) Color.WHITE else MUTED)
        breathe(on)

        hint.text = when {
            on && BlinkService.paused -> "Paused. Tap the circle to resume."
            on && camera && tap -> "Ready. The camera turns on only in Instagram."
            on -> "Fix the row below, or tap the circle to stop"
            !camera -> "Tap the circle to allow the camera"
            !tap -> "Tap the circle, then turn on Blink Like"
            else -> "Tap the circle to start"
        }
        status(cameraRow, camera, "Camera allowed", "Camera: tap to allow")
        status(tapRow, tap, "Auto-tap on", "Auto-tap: tap to turn on")
    }

    private fun status(row: TextView, ok: Boolean, okText: String, fixText: String) {
        row.text = if (ok) "✓   $okText" else "!   $fixText"
        row.setTextColor(if (ok) 0xFF5BD68A.toInt() else 0xFFFFB547.toInt())
        row.isClickable = !ok
    }

    /** Slow pulse while watching; follows the system animation setting, so "remove animations" turns it off. */
    private fun breathe(on: Boolean) {
        if (on && breathing == null) {
            breathing = ObjectAnimator.ofPropertyValuesHolder(
                circle,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.05f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.05f),
            ).apply {
                duration = 1400
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                start()
            }
        } else if (!on) {
            breathing?.cancel()
            breathing = null
            circle.scaleX = 1f
            circle.scaleY = 1f
        }
    }

    private fun text(size: Float, color: Int) = TextView(this).apply {
        textSize = size
        setTextColor(color)
    }

    private fun row(onFix: () -> Unit) = text(16f, Color.WHITE).apply {
        setPadding(dp(20), dp(16), dp(20), dp(16))
        background = GradientDrawable().apply {
            cornerRadius = dp(16).toFloat()
            setColor(SURFACE)
        }
        setOnClickListener { onFix() }
    }

    private fun rowParams() =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(12) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val BG = 0xFF0F0F14.toInt()
        private const val SURFACE = 0xFF1C1C24.toInt()
        private const val MUTED = 0xFF9A9AA8.toInt()
    }
}
