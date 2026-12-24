package com.fireplus.launcher

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var versions: LinearLayout
    private lateinit var refresh: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 24)
            setBackgroundColor(Color.rgb(18, 20, 27))
        }
        page.addView(TextView(this).apply {
            text = "Fireplus Launcher"
            textSize = 28f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }, matchWidth())
        page.addView(TextView(this).apply {
            text = "Minecraft Java • Android edition"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 24)
        }, matchWidth())

        status = TextView(this).apply {
            text = "Ready. Load the official Minecraft version list."
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 8, 0, 12)
        }
        page.addView(status, matchWidth())

        refresh = Button(this).apply {
            text = "Refresh Minecraft versions"
            setOnClickListener { loadVersions() }
        }
        page.addView(refresh, matchWidth())

        versions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 16, 0, 0)
        }
        page.addView(versions, matchWidth())

        page.addView(TextView(this).apply {
            text = "Account login, game installation, Java runtime, mod loaders and launching are still being ported."
            textSize = 13f
            setTextColor(Color.rgb(190, 195, 205))
            setPadding(0, 24, 0, 0)
        }, matchWidth())

        setContentView(ScrollView(this).apply { addView(page) })
        loadVersions()
    }

    private fun loadVersions() {
        refresh.isEnabled = false
        status.text = "Connecting to the official Mojang version manifest…"
        versions.removeAllViews()
        executor.execute {
            try {
                val connection = (URL("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 15000
                    requestMethod = "GET"
                }
                val json = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val root = JSONObject(json)
                val latest = root.getJSONObject("latest")
                val list = root.getJSONArray("versions")
                val rows = ArrayList<Pair<String, String>>()
                for (i in 0 until list.length()) {
                    val item = list.getJSONObject(i)
                    if (item.optString("type") == "release" && rows.size < 30) {
                        rows.add(item.getString("id") to item.optString("releaseTime").take(10))
                    }
                }
                runOnUiThread {
                    status.text = "Official manifest loaded • Latest release: ${latest.optString("release")} • Latest snapshot: ${latest.optString("snapshot")}"
                    rows.forEach { (id, date) ->
                        val row = TextView(this).apply {
                            text = "Minecraft $id    •    $date"
                            textSize = 15f
                            setTextColor(Color.WHITE)
                            setPadding(14, 13, 14, 13)
                            setBackgroundColor(Color.rgb(34, 38, 49))
                        }
                        val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                        params.setMargins(0, 0, 0, 7)
                        versions.addView(row, params)
                    }
                    refresh.isEnabled = true
                }
            } catch (error: Exception) {
                runOnUiThread {
                    status.text = "Could not load versions: ${error.localizedMessage ?: "network error"}"
                    refresh.isEnabled = true
                }
            }
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )
}
