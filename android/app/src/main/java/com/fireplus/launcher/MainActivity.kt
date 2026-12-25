package com.fireplus.launcher

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var versions: LinearLayout
    private lateinit var refresh: Button
    private lateinit var filter: Button
    private lateinit var downloadMetadata: Button
    private lateinit var installFiles: Button
    private lateinit var downloadAssets: Button
    private lateinit var selectionInfo: TextView

    private var showSnapshots = false
    private var selectedVersion: String? = null
    private var manifest: JSONObject? = null
    private val versionUrls = linkedMapOf<String, String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bg = Color.rgb(10, 12, 19)
        val surface = Color.rgb(19, 23, 34)
        val panel = Color.rgb(26, 32, 46)
        val muted = Color.rgb(151, 163, 184)
        val accent = Color.rgb(255, 119, 55)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        fun label(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD
            }

        fun rounded(color: Int, radius: Float = 18f, stroke: Int? = null) =
            android.graphics.drawable.GradientDrawable().apply {
                setColor(color)
                cornerRadius = radius * resources.displayMetrics.density
                if (stroke != null) setStroke((1 * resources.displayMetrics.density).toInt(), stroke)
            }

        fun styledButton(value: String, filled: Boolean = false, action: () -> Unit): Button =
            Button(this).apply {
                text = value
                isAllCaps = false
                textSize = 13f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(if (filled) Color.WHITE else Color.rgb(225, 231, 242))
                background = rounded(if (filled) accent else panel, 14f,
                    if (filled) null else Color.rgb(48, 58, 77))
                setPadding(18, 7, 18, 7)
                setOnClickListener { action() }
            }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20, 18, 20, 16)
        }
        val brandColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brandColumn.addView(label("FIREPLUS", 11f, accent, true))
        brandColumn.addView(label("Launcher", 25f, Color.WHITE, true).apply { setPadding(0, 1, 0, 0) })
        brandColumn.addView(label("MINECRAFT JAVA • ANDROID", 9f, muted, true).apply { letterSpacing = 0.12f })
        header.addView(brandColumn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(label("FP", 14f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(54, 39, 43), 24f, Color.rgb(112, 67, 53))
            setPadding(13, 10, 13, 10)
        })
        root.addView(header, matchWidth())

        val navScroll = android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setBackgroundColor(surface)
        }
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(12, 7, 12, 7)
        }
        navScroll.addView(nav)
        root.addView(navScroll, matchWidth())

        val contentScroll = ScrollView(this).apply {
            clipToPadding = false
            isFillViewport = true
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 28)
        }
        contentScroll.addView(content)
        root.addView(contentScroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        fun addGap(height: Int = 14) {
            content.addView(View(this), LinearLayout.LayoutParams(1, height))
        }

        fun heading(title: String, subtitle: String) {
            content.addView(label(title, 23f, Color.WHITE, true))
            content.addView(label(subtitle, 12f, muted).apply { setPadding(0, 5, 0, 0) })
        }

        fun panel(title: String, subtitle: String, badge: String? = null, action: (() -> Unit)? = null) {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16, 15, 16, 15)
                background = rounded(panel, 18f, Color.rgb(39, 47, 65))
            }
            val top = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            top.addView(label(title, 15f, Color.WHITE, true),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (badge != null) top.addView(label(badge, 9f, accent, true).apply {
                background = rounded(Color.rgb(57, 37, 34), 20f)
                setPadding(9, 5, 9, 5)
            })
            box.addView(top)
            box.addView(label(subtitle, 11f, muted).apply { setPadding(0, 7, 0, 0) })
            if (action != null) {
                box.addView(styledButton("Open", false, action).apply {
                    setPadding(4, 0, 4, 0)
                }, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 9 })
            }
            content.addView(box, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 10 })
        }

        fun featureTile(title: String, detail: String, icon: String, action: () -> Unit) {
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(14, 14, 12, 14)
                background = rounded(surface, 16f, Color.rgb(38, 47, 65))
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
            }
            tile.addView(label(icon, 20f, accent, true))
            tile.addView(label(title, 13f, Color.WHITE, true).apply { setPadding(0, 10, 0, 0) })
            tile.addView(label(detail, 10f, muted).apply { setPadding(0, 4, 0, 0) })
            tile.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            tile.minimumHeight = (104 * resources.displayMetrics.density).toInt()
            tile.setPadding(14, 13, 10, 13)
            tile.tag = action
            tile.setOnClickListener { action() }
            tile.background = rounded(surface, 16f, Color.rgb(38, 47, 65))
            tile.setOnTouchListener { view, event ->
                if (event.action == android.view.MotionEvent.ACTION_UP) view.performClick()
                false
            }
            tile.setOnClickListener { action() }
            pendingTiles.add(tile)
        }

        fun rowTiles(first: View, second: View) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(first, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = 6
            })
            row.addView(second, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = 6
            })
            content.addView(row, matchWidth())
            addGap(10)
        }

        val pendingTiles = mutableListOf<View>()
        status = label("Connecting to Mojang…", 11f, muted)
        status.setPadding(0, 8, 0, 10)
        filter = styledButton("Show snapshots", false) {
            showSnapshots = !showSnapshots
            filter.text = if (showSnapshots) "Show releases" else "Show snapshots"
            renderVersions()
        }
        refresh = styledButton("Refresh versions", false) { loadManifest() }
        selectionInfo = label("Choose a Minecraft release to prepare your game.", 11f, muted)
        selectionInfo.setPadding(0, 10, 0, 8)
        downloadMetadata = styledButton("Get version metadata", true) { downloadSelectedMetadata() }.apply {
            isEnabled = false
        }
        installFiles = styledButton("Download game files", true) { downloadGameFiles() }.apply {
            isEnabled = false
        }
        downloadAssets = styledButton("Download assets", false) { downloadAssetObjects() }.apply {
            isEnabled = false
        }
        versions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun showPage(page: String) {
            content.removeAllViews()
            pendingTiles.clear()
            when (page) {
                "Home" -> {
                    heading("Your game starts here", "A fresh home for your Minecraft Java experience.")
                    addGap(16)
                    val hero = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(18, 20, 18, 18)
                        background = rounded(Color.rgb(42, 31, 36), 22f, Color.rgb(105, 59, 49))
                    }
                    hero.addView(label("FIREPLUS • GAME HUB", 10f, Color.rgb(255, 174, 128), true))
                    hero.addView(label("Ready for a new world?", 22f, Color.WHITE, true).apply {
                        setPadding(0, 9, 0, 4)
                    })
                    hero.addView(label("Select a version, prepare the game files and launch when the Android runtime is configured.", 11f, Color.rgb(218, 197, 193)))
                    hero.addView(styledButton("OPEN VERSION MANAGER", true) { showPage("Versions") }.apply {
                        setPadding(12, 3, 12, 3)
                    }, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = 15 })
                    content.addView(hero, matchWidth())
                    addGap(20)
                    content.addView(label("YOUR LAUNCHER", 10f, accent, true))
                    addGap(9)
                    val a = makeTile("Versions", "Releases & snapshots", "01") { showPage("Versions") }
                    val b = makeTile("Mods & packs", "Content library", "02") { showPage("Mods") }
                    rowTiles(a, b)
                    val c = makeTile("Skins", "Player appearance", "03") { showPage("Skins") }
                    val d = makeTile("Accounts", "Microsoft sign-in", "04") { showPage("Accounts") }
                    rowTiles(c, d)
                    addGap(8)
                    panel("Launcher status", "Official Minecraft version manifest and verified file downloads.", "ANDROID")
                    content.addView(status, matchWidth())
                }
                "Versions" -> {
                    heading("Version manager", "Choose the Minecraft release you want to prepare.")
                    addGap()
                    content.addView(status, matchWidth())
                    val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    controls.addView(filter, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        rightMargin = 6
                    })
                    controls.addView(refresh, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        leftMargin = 6
                    })
                    content.addView(controls, matchWidth())
                    addGap(8)
                    content.addView(selectionInfo, matchWidth())
                    content.addView(downloadMetadata, matchWidth())
                    content.addView(installFiles, matchWidth())
                    content.addView(downloadAssets, matchWidth())
                    addGap(12)
                    content.addView(label("AVAILABLE VERSIONS", 10f, accent, true))
                    addGap(8)
                    content.addView(versions, matchWidth())
                }
                "Mods" -> {
                    heading("Mods & modpacks", "Keep your favorite Minecraft content in one place.")
                    addGap()
                    panel("Modrinth", "Browse and install compatible mods and modpacks.", "CONTENT")
                    panel("CurseForge", "Discover community projects and mod collections.", "CONTENT")
                    panel("Local files", "Importing and installing mod files is not connected in this Android build yet.")
                }
                "Skins" -> {
                    heading("Skins & appearance", "Make your Minecraft character yours.")
                    addGap()
                    panel("Minecraft skin", "Connect a Microsoft account to load your player profile and skin.")
                    panel("Skin library", "Skin upload and selection need account integration.")
                }
                "Accounts" -> {
                    heading("Your accounts", "Manage the account used for Minecraft.")
                    addGap()
                    panel("Microsoft account", "Secure Microsoft sign-in is not configured in this Android port.", "NOT CONNECTED")
                    panel("Offline profile", "Offline profile support can be added separately from Microsoft authentication.")
                }
                "Settings" -> {
                    heading("Launcher settings", "Configure the essentials for your device.")
                    addGap()
                    panel("Memory & performance", "Memory limits and runtime tuning will be available after Java runtime integration.")
                    panel("Java runtime", "An Android-compatible Java runtime and native libraries are still required.")
                    panel("Storage", "Game files are stored in the app's private storage.")
                    panel("About", "FirePlus Launcher • Android edition")
                }
            }
        }

        fun addNav(name: String) {
            val tab = TextView(this).apply {
                text = name
                textSize = 12f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(if (name == "Home") accent else muted)
                gravity = Gravity.CENTER
                setPadding(15, 12, 15, 12)
                background = rounded(Color.TRANSPARENT, 20f)
                setOnClickListener {
                    for (i in 0 until nav.childCount) {
                        (nav.getChildAt(i) as? TextView)?.setTextColor(muted)
                    }
                    setTextColor(accent)
                    showPage(name)
                }
            }
            nav.addView(tab, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        listOf("Home", "Versions", "Mods", "Skins", "Accounts", "Settings").forEach(::addNav)

        setContentView(root)
        showPage("Home")
        loadManifest()
    }

    private fun makeTile(title: String, detail: String, number: String, action: () -> Unit): View {
        val density = resources.displayMetrics.density
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14 * density).toInt(), (13 * density).toInt(), (10 * density).toInt(), (13 * density).toInt())
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(19, 23, 34))
                cornerRadius = 16f * density
                setStroke((density).toInt(), Color.rgb(38, 47, 65))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        tile.addView(TextView(this).apply {
            text = number
            textSize = 10f
            setTextColor(Color.rgb(255, 119, 55))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        tile.addView(TextView(this).apply {
            text = title
            textSize = 14f
            setTextColor(Color.WHITE)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, (9 * density).toInt(), 0, 0)
        })
        tile.addView(TextView(this).apply {
            text = detail
            textSize = 10f
            setTextColor(Color.rgb(151, 163, 184))
            setPadding(0, (4 * density).toInt(), 0, 0)
        })
        tile.minimumHeight = (104 * density).toInt()
        return tile
    }

    private fun loadManifest() {
        refresh.isEnabled = false
        filter.isEnabled = false
        status.text = "Connecting to Mojang's official version manifest…"
        executor.execute {
            try {
                val json = getText("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json")
                val root = JSONObject(json)
                val latest = root.getJSONObject("latest")
                val items = root.getJSONArray("versions")
                val urls = linkedMapOf<String, String>()
                for (i in 0 until items.length()) {
                    val item = items.getJSONObject(i)
                    urls[item.getString("id")] = item.getString("url")
                }
                runOnUiThread {
                    manifest = root
                    versionUrls.clear()
                    versionUrls.putAll(urls)
                    status.text = "Official manifest loaded • Release: ${latest.optString("release")} • Snapshot: ${latest.optString("snapshot")}"
                    refresh.isEnabled = true
                    filter.isEnabled = true
                    renderVersions()
                }
            } catch (error: Exception) {
                runOnUiThread {
                    status.text = "Could not load versions: ${error.localizedMessage ?: "network error"}"
                    refresh.isEnabled = true
                    filter.isEnabled = true
                }
            }
        }
    }

    private fun renderVersions() {
        versions.removeAllViews()
        val root = manifest ?: return
        val items = root.getJSONArray("versions")
        var shown = 0
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            val type = item.optString("type")
            if (if (showSnapshots) type != "snapshot" else type != "release") continue
            val id = item.getString("id")
            val date = item.optString("releaseTime").take(10)
            val row = TextView(this).apply {
                text = "Minecraft $id  •  $date"
                textSize = 15f
                setTextColor(if (selectedVersion == id) Color.rgb(130, 205, 255) else Color.WHITE)
                setPadding(14, 13, 14, 13)
                setBackgroundColor(if (selectedVersion == id) Color.rgb(48, 61, 82) else Color.rgb(34, 38, 49))
                setOnClickListener { selectVersion(id, type, date) }
            }
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 0, 0, 7)
            versions.addView(row, params)
            shown++
            if (shown >= 50) break
        }
        if (shown == 0) {
            versions.addView(TextView(this).apply {
                text = "No versions found in this category."
                setTextColor(Color.LTGRAY)
            }, matchWidth())
        }
    }

    private fun selectVersion(id: String, type: String, date: String) {
        selectedVersion = id
        selectionInfo.text = "Selected: Minecraft $id\nType: $type • Release date: $date"
        downloadMetadata.isEnabled = true
        renderVersions()
    }

    private fun downloadSelectedMetadata() {
        val id = selectedVersion ?: return
        val url = versionUrls[id] ?: run {
            Toast.makeText(this, "Version metadata URL not found", Toast.LENGTH_SHORT).show()
            return
        }
        downloadMetadata.isEnabled = false
        status.text = "Downloading metadata for Minecraft $id…"
        executor.execute {
            try {
                val json = getText(url)
                val directory = File(filesDir, "version-metadata").apply { mkdirs() }
                val output = File(directory, "$id.json")
                output.writeText(json)
                val details = JSONObject(json)
                val downloads = details.optJSONObject("downloads")
                val client = downloads?.optJSONObject("client")
                runOnUiThread {
                    status.text = "Metadata saved: ${output.name} • Game version: ${details.optString("id")}"
                    selectionInfo.text = "Minecraft $id metadata is saved locally.\nClient download: ${if (client == null) "not listed" else "available"}"
                    installFiles.isEnabled = client != null
                    downloadMetadata.isEnabled = true
                    Toast.makeText(this, "Version metadata downloaded", Toast.LENGTH_SHORT).show()
                }
            } catch (error: Exception) {
                runOnUiThread {
                    status.text = "Metadata download failed: ${error.localizedMessage ?: "network error"}"
                    downloadMetadata.isEnabled = true
                }
            }
        }
    }


    private fun downloadGameFiles() {
        val id = selectedVersion ?: return
        val metadataFile = File(File(filesDir, "version-metadata"), "$id.json")
        if (!metadataFile.exists()) {
            status.text = "Download version metadata first."
            return
        }
        installFiles.isEnabled = false
        downloadMetadata.isEnabled = false
        status.text = "Preparing Minecraft $id downloads…"
        executor.execute {
            try {
                val details = JSONObject(metadataFile.readText())
                val versionRoot = File(File(filesDir, "versions"), id).apply { mkdirs() }
                val client = details.getJSONObject("downloads").getJSONObject("client")
                val clientFile = File(versionRoot, "$id.jar")
                downloadVerified(client.getString("url"), clientFile, client.optString("sha1"))
                runOnUiThread { status.text = "Client JAR downloaded. Preparing libraries…" }

                val librariesRoot = File(filesDir, "libraries")
                val libraries = details.optJSONArray("libraries")
                var downloaded = 0
                var skipped = 0
                if (libraries != null) {
                    for (i in 0 until libraries.length()) {
                        val library = libraries.getJSONObject(i)
                        val artifact = library.optJSONObject("downloads")?.optJSONObject("artifact")
                        if (artifact == null) {
                            skipped++
                            continue
                        }
                        val relative = artifact.optString("path")
                        if (relative.isBlank() || relative.startsWith("/") || relative.split("/").any { it == ".." }) {
                            skipped++
                            continue
                        }
                        val target = File(librariesRoot, relative)
                        if (target.exists() && artifact.optString("sha1").let { it.isBlank() || sha1(target) == it }) {
                            downloaded++
                            continue
                        }
                        downloadVerified(artifact.getString("url"), target, artifact.optString("sha1"))
                        downloaded++
                        if (downloaded % 10 == 0) {
                            val count = downloaded
                            runOnUiThread { status.text = "Minecraft $id: downloaded $count library files…" }
                        }
                    }
                }

                val assetIndex = details.optJSONObject("assetIndex")
                if (assetIndex != null) {
                    val indexId = assetIndex.getString("id")
                    val indexFile = File(File(filesDir, "assets/indexes"), "$indexId.json")
                    downloadVerified(assetIndex.getString("url"), indexFile, assetIndex.optString("sha1"))
                }

                runOnUiThread {
                    status.text = "Minecraft $id files downloaded: client + $downloaded libraries + asset index. Assets and runtime still needed."
                    selectionInfo.text = "Installed files for Minecraft $id\nClient: ${clientFile.length() / (1024 * 1024)} MB\nLibraries: $downloaded downloaded, $skipped unavailable."
                    installFiles.isEnabled = true
                    downloadAssets.isEnabled = assetIndex != null
                    downloadMetadata.isEnabled = true
                    Toast.makeText(this, "Minecraft files downloaded", Toast.LENGTH_LONG).show()
                }
            } catch (error: Exception) {
                runOnUiThread {
                    status.text = "Game file download failed: ${error.localizedMessage ?: "network error"}"
                    installFiles.isEnabled = true
                    downloadMetadata.isEnabled = true
                }
            }
        }
    }


    private fun downloadAssetObjects() {
        val id = selectedVersion ?: return
        val metadataFile = File(File(filesDir, "version-metadata"), id + ".json")
        if (!metadataFile.exists()) { status.text = "Download version metadata first."; return }
        val assetIndexInfo = JSONObject(metadataFile.readText()).optJSONObject("assetIndex")
        if (assetIndexInfo == null) { status.text = "This version does not provide an asset index."; return }
        val indexId = assetIndexInfo.optString("id")
        val indexFile = File(File(filesDir, "assets/indexes"), indexId + ".json")
        if (!indexFile.exists()) { status.text = "Download the client and asset index first."; return }
        downloadAssets.isEnabled = false
        installFiles.isEnabled = false
        status.text = "Preparing Minecraft asset downloads…"
        executor.execute {
            try {
                val objects = JSONObject(indexFile.readText()).getJSONObject("objects")
                val total = objects.length()
                val root = File(filesDir, "assets/objects")
                var completed = 0
                var bytes = 0L
                val iterator = objects.keys()
                while (iterator.hasNext()) {
                    val name = iterator.next()
                    val entry = objects.getJSONObject(name)
                    val hash = entry.getString("hash").lowercase()
                    if (!hash.matches(Regex("[0-9a-f]{40}"))) throw IllegalStateException("Invalid asset hash for " + name)
                    val prefix = hash.substring(0, 2)
                    val target = File(root, prefix + "/" + hash)
                    val size = entry.optLong("size", 0L)
                    if (target.exists() && target.length() == size && sha1(target) == hash) {
                        completed++; bytes += target.length(); continue
                    }
                    downloadVerified("https://resources.download.minecraft.net/" + prefix + "/" + hash, target, hash)
                    completed++; bytes += target.length()
                    if (completed % 25 == 0 || completed == total) {
                        val count = completed
                        val downloadedBytes = bytes
                        runOnUiThread { status.text = "Minecraft " + id + " assets: " + count + " / " + total + " • " + (downloadedBytes / (1024 * 1024)) + " MB" }
                    }
                }
                runOnUiThread {
                    status.text = "All " + completed + " Minecraft asset objects downloaded and SHA-1 verified."
                    selectionInfo.text = "Minecraft " + id + " assets ready\nObjects: " + completed + "\nDownloaded/verified: " + (bytes / (1024 * 1024)) + " MB"
                    downloadAssets.isEnabled = true
                    installFiles.isEnabled = true
                    Toast.makeText(this, "Minecraft assets downloaded", Toast.LENGTH_LONG).show()
                }
            } catch (error: Exception) {
                runOnUiThread {
                    status.text = "Asset download failed: " + (error.localizedMessage ?: "network error")
                    downloadAssets.isEnabled = true
                    installFiles.isEnabled = true
                }
            }
        }
    }

    private fun downloadVerified(address: String, destination: File, expectedSha1: String) {
        if (destination.exists() && expectedSha1.isNotBlank() && sha1(destination) == expectedSha1) return
        destination.parentFile?.mkdirs()
        val temporary = File(destination.parentFile, destination.name + ".part")
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 60000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "FireplusLauncher-Android/0.3.2")
        }
        try {
            if (connection.responseCode !in 200..299) throw IllegalStateException("HTTP ${connection.responseCode}")
            connection.inputStream.use { input ->
                temporary.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            if (expectedSha1.isNotBlank() && sha1(temporary) != expectedSha1) {
                throw IllegalStateException("SHA-1 verification failed for ${destination.name}")
            }
            if (destination.exists()) destination.delete()
            if (!temporary.renameTo(destination)) throw IllegalStateException("Could not save ${destination.name}")
        } finally {
            connection.disconnect()
            if (temporary.exists()) temporary.delete()
        }
    }

    private fun sha1(file: File): String {
        val digest = MessageDigest.getInstance("SHA-1")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun getText(address: String): String {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "FireplusLauncher-Android/0.3.2")
        }
        return try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("HTTP ${connection.responseCode}")
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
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
