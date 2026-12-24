package com.fireplus.launcher

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 36, 24, 24)
            setBackgroundColor(Color.rgb(18, 20, 27))
        }

        val title = TextView(this).apply {
            text = "Fireplus Launcher"
            textSize = 28f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        page.addView(title, matchWidth())

        val subtitle = TextView(this).apply {
            text = "Android port is in development"
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 28)
        }
        page.addView(subtitle, matchWidth())

        addSection(page, "Minecraft account", "Microsoft sign-in is not connected yet.")
        addSection(page, "Game versions", "Version discovery and downloads are not ported yet.")
        addSection(page, "Mod loaders", "Fabric, Forge, NeoForge and Quilt support is not ported yet.")
        addSection(page, "Game launch", "Android runtime and game launching are not implemented yet.")

        val note = TextView(this).apply {
            text = "This is the Android project foundation, not a working Minecraft launcher yet. The existing desktop backend must be ported feature by feature."
            textSize = 13f
            setTextColor(Color.rgb(190, 195, 205))
            setPadding(0, 24, 0, 0)
        }
        page.addView(note, matchWidth())

        val scroll = ScrollView(this).apply { addView(page) }
        setContentView(scroll)
    }

    private fun addSection(parent: LinearLayout, heading: String, detail: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 16, 18, 16)
            setBackgroundColor(Color.rgb(34, 38, 49))
        }
        val title = TextView(this).apply {
            text = heading
            textSize = 18f
            setTextColor(Color.WHITE)
        }
        val body = TextView(this).apply {
            text = detail
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 8, 0, 0)
        }
        card.addView(title, matchWidth())
        card.addView(body, matchWidth())
        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 10, 0, 0) }
        parent.addView(card, params)
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )
}
