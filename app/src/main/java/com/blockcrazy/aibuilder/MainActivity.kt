package com.blockcrazy.aibuilder

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.util.zip.ZipFile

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
            text = "Refresh game connection"
            setOnClickListener { refreshConnection() }
        })
        root.addView(Button(this).apply {
            text = "Emergency stop"
            setOnClickListener {
                GameAccessibilityService.stopAll()
                details.text = "All queued touch commands have been cleared."
            }
        })
        root.addView(Button(this).apply {
            text = "Open Accessibility settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        root.addView(Button(this).apply {
            text = "Scan installed games"
            setOnClickListener { details.text = scanInstalledGames() }
        })
        details = TextView(this).apply { textSize = 13f; setPadding(0, 20, 0, 16) }
        val scroll = ScrollView(this).apply { addView(details) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply {
            text = "Refresh blueprint status"
            setOnClickListener { details.text = blueprintSummary() }
        })
        root.addView(TextView(this).apply {
            text = "The controller now observes the active game window and has a guarded, serialized touch-command queue. Actual block placement is not enabled until the game's controls and coordinate system are calibrated."
            textSize = 12f
            setPadding(0, 16, 0, 0)
        })
        setContentView(root)
        refreshConnection()
    }

    private fun refreshConnection() {
        val prefs = getSharedPreferences("game_bridge_state", MODE_PRIVATE)
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.contains(packageName) == true
        val connected = prefs.getBoolean("service_connected", false)
        val foreground = prefs.getString("foreground_package", "not observed")
        val isGame = foreground == GameAccessibilityService.TARGET_GAME_PACKAGE
        status.text = buildString {
            append("Accessibility permission: ${if (enabled) "enabled" else "disabled"}\n")
            append("Controller service: ${if (connected) "connected" else "not connected"}\n")
            append("Foreground app: $foreground\n")
            append("Block Crazy active: ${if (isGame) "yes" else "not detected"}")
        }
        val window = prefs.getString("foreground_window", "").orEmpty()
        val tree = prefs.getString("visible_ui", "No game window has been observed yet.").orEmpty()
        details.text = "Latest window: $window\n\nVisible UI snapshot:\n$tree\n\n" + blueprintSummary()
    }

    private fun scanInstalledGames(): String {
        val pm = packageManager
        val apps = try { pm.getInstalledApplications(PackageManager.GET_META_DATA) } catch (e: Exception) {
            return "Could not list installed apps: ${e.message}"
        }
        val candidates = apps.mapNotNull { app ->
            val label = try { pm.getApplicationLabel(app).toString() } catch (_: Exception) { app.packageName }
            val isGame = app.category == ApplicationInfo.CATEGORY_GAME
            val looksRelevant = label.contains("block", true) || label.contains("crazy", true) ||
                app.packageName.contains("block", true) || app.packageName.contains("crazy", true)
            if (isGame || looksRelevant) Triple(app, label, isGame) else null
        }.sortedByDescending { it.third }

        if (candidates.isEmpty()) return "No installed games or apps with Block/Crazy in their names were found."
        val report = StringBuilder("Installed game scan\nApps visible to Android: ${apps.size}\nGame / likely matches: ${candidates.size}\n\n")
        candidates.take(15).forEachIndexed { index, (app, label, isGame) ->
            report.append("${index + 1}. $label\nPackage: ${app.packageName}\n")
            report.append("Game category: ${if (isGame) "yes" else "not declared"}\n")
            try {
                val info = pm.getPackageInfo(app.packageName, 0)
                report.append("Version: ${info.versionName ?: "unknown"} (${if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()})\n")
            } catch (_: Exception) { report.append("Version: unavailable\n") }
            report.append("APK: ${app.sourceDir ?: "not exposed"}\n")
            val matches = inspectApk(app.sourceDir)
            if (matches.isNotEmpty()) {
                report.append("Relevant APK entries:\n")
                matches.forEach { report.append(" • $it\n") }
            }
            report.append("\n")
        }
        report.append("APK resource names do not prove that a game API or world-file interface exists.")
        return report.toString()
    }

    private fun inspectApk(path: String?): List<String> {
        if (path.isNullOrBlank()) return emptyList()
        val terms = listOf("world", "save", "level", "block", "terrain", "chunk")
        return try {
            ZipFile(path).use { zip ->
                val found = mutableListOf<String>()
                val entries = zip.entries()
                while (entries.hasMoreElements() && found.size < 12) {
                    val name = entries.nextElement().name
                    if (terms.any { name.contains(it, true) }) found.add(name)
                }
                found
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun blueprintSummary(): String {
        val b = blueprint ?: return "No blueprint imported. Share a JSON blueprint to this app from Android."
        val d = b.getJSONObject("dimensions")
        return "Imported: ${b.optString("name")}\nSize: ${d.getInt("width")} x ${d.getInt("height")} x ${d.getInt("depth")}\nBlocks: ${b.getJSONArray("blocks").length()}\n\nValidated locally; game-specific placement calibration is still required."
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refreshConnection()
    }
}
