package dev.hztoggle

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var hzSwitch: Switch
    private lateinit var resolutionButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = dp(24)

        status = TextView(this).apply { setPadding(0, 0, 0, pad) }
        hzSwitch = Switch(this).apply {
            text = "120Hz in power saving"
            textSize = 18f
            setOnClickListener { attempt { HzControl.setKeepHighHz(this@MainActivity, isChecked) } }
        }
        resolutionButton = Button(this).apply {
            setOnClickListener { attempt { HzControl.setResolution(HzControl.otherResolution()) } }
        }

        setContentView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(pad, pad * 3, pad, pad)
                addView(status)
                addView(hzSwitch)
                addView(resolutionButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = pad })
            },
        )
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun attempt(action: () -> Unit) {
        try {
            action()
        } catch (e: Exception) {
            Log.e("HzToggle", "Action failed", e)
            val cause = (e.cause ?: e).let { "${it.javaClass.simpleName}: ${it.message}" }
            Toast.makeText(this, cause, Toast.LENGTH_LONG).show()
        }
        refresh()
    }

    private fun refresh() {
        val granted = HzControl.hasPermission(this)
        status.text = if (granted) {
            "Ready."
        } else {
            "Permission missing. Run:\nadb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"
        }
        hzSwitch.isEnabled = granted
        resolutionButton.isEnabled = granted
        hzSwitch.isChecked = HzControl.isKeepEnabled(this)
        KeepHzService.sync(this)
        resolutionButton.text = try {
            "Resolution: ${HzControl.currentResolution().label} (tap to switch to ${HzControl.otherResolution().label})"
        } catch (e: Exception) {
            resolutionButton.isEnabled = false
            "Resolution switching unavailable"
        }
        HzWidget.updateAll(this)
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()
}
