package com.blockcrazy.aibuilder

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var details: TextView
    private var blueprint: JSONObject? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncoming(intent)
        render()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncoming(intent)
        render()
    }

    private fun handleIncoming(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type != "text/plain") return
        val raw = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
        try {
            val candidate = JSONObject(raw)
            require(candidate.has("name") && candidate.has("dimensions") && candidate.has("blocks"))
            val dimensions = candidate.getJSONObject("dimensions")
            require(dimensions.getInt("width") in 1..128)
            require(dimensions.getInt("height") in 1..128)
            require(dimensions.getInt("depth") in 1..128)
            require(candidate.getJSONArray("blocks").length() <= 10000)
            blueprint = candidate
        } catch (_: Exception) {
            blueprint = null
        }
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(28, 36, 28, 28)
        }
        root.addView(TextView(this).apply { text = "BlockCrazy AI Builder"; textSize = 24f })
        status = TextView(this).apply { textSize = 16f; setPadding(0, 24, 0, 12) }
        root.addView(status)
        root.addView(Button(this).apply {
            text = "Enable phone controller"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        details = TextView(this).apply { textSize = 15f; setPadding(0, 24, 0, 16); text = blueprintSummary() }
        root.addView(details, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply { text = "Refresh blueprint status"; setOnClickListener { details.text = blueprintSummary() } })
        root.addView(TextView(this).apply {
            text = "Safety: no game taps or block placement are executed in this build. Calibrate the game controls first."
            textSize = 13f
            setPadding(0, 20, 0, 0)
        })
        setContentView(root)
        refreshStatus()
    }

    private fun blueprintSummary(): String {
        val b = blueprint ?: return "No blueprint imported. Share a JSON blueprint to this app from Android."
        val d = b.getJSONObject("dimensions")
        return "Imported: " + b.optString("name") + "\nSize: " + d.getInt("width") + " x " + d.getInt("height") + " x " + d.getInt("depth") + "\nBlocks: " + b.getJSONArray("blocks").length() + "\n\nValidated locally. Execution remains disabled until game-specific calibration."
    }

    private fun refreshStatus() {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        status.text = if (enabled?.contains(packageName) == true) "Controller: accessibility enabled" else "Controller: not enabled"
    }

    override fun onResume() { super.onResume(); if (::status.isInitialized) refreshStatus() }
}
