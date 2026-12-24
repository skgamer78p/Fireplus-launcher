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
        window.statusBarColor = Color.rgb(13, 16, 23)
        window.navigationBarColor = Color.rgb(13, 16, 23)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(13, 16, 23))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 14)
            setBackgroundColor(Color.rgb(20, 24, 34))
        }
        header.addView(TextView(this).apply {
            text = "FIREPLUS"
            textSize = 12f
            letterSpacing = 0.22f
            setTextColor(Color.rgb(115, 190, 255))
        })
        header.addView(TextView(this).apply {
            text = "Launcher"
            textSize = 27f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, 3, 0, 2)
        })
        header.addView(TextView(this).apply {
            text = "Minecraft Java Edition • Android"
            textSize = 12f
            setTextColor(Color.rgb(155, 165, 183))
        })
        root.addView(header, matchWidth())

        val navScroll = android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setBackgroundColor(Color.rgb(20, 24, 34))
        }
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(12, 4, 12, 12)
        }
        navScroll.addView(nav)
        root.addView(navScroll, matchWidth())

        val contentScroll = ScrollView(this).apply { clipToPadding = false }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 28)
        }
        contentScroll.addView(content)
        root.addView(contentScroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        fun label(text: String, size: Float = 14f, color: Int = Color.WHITE, bold: Boolean = false): TextView =
            TextView(this).apply {
                this.text = text
                textSize = size
                setTextColor(color)
                if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD
            }

        fun card(title: String, subtitle: String, action: (() -> Unit)? = null) {
            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16, 15, 16, 15)
                setBackgroundColor(Color.rgb(27, 33, 46))
            }
            panel.addView(label(title, 16f, Color.WHITE, true))
            panel.addView(label(subtitle, 12f, Color.rgb(166, 177, 196)).apply { setPadding(0, 6, 0, 0) })
            if (action != null) {
                val open = Button(this).apply { text = "Open"; setOnClickListener { action() } }
                panel.addView(open)
            }
            val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            params.setMargins(0, 0, 0, 10)
            content.addView(panel, params)
        }

        fun section(title: String, subtitle: String) {
            content.removeAllViews()
            content.addView(label(title, 24f, Color.WHITE, true))
            content.addView(label(subtitle, 13f, Color.rgb(155, 165, 183)).apply { setPadding(0, 5, 0, 18) })
        }

        fun showPage(page: String) {
            when (page) {
                "Home" -> {
                    section("Welcome back", "Your Minecraft library, downloads and launcher status.")
                    card("Quick launch", "Choose a game version below. Launching will become available after runtime and sign-in are integrated.")
                    card("Game installation", "Official Mojang files are downloaded and verified inside the app.")
                    content.addView(label("VERSION MANAGER", 11f, Color.rgb(115, 190, 255), true).apply { setPadding(0, 10, 0, 10) })
                    content.addView(status, matchWidth())
                    content.addView(filter, matchWidth())
                    content.addView(refresh, matchWidth())
                    content.addView(selectionInfo, matchWidth())
                    content.addView(downloadMetadata, matchWidth())
                    content.addView(installFiles, matchWidth())
                    content.addView(downloadAssets, matchWidth())
                    content.addView(versions, matchWidth())
                }
                "Profiles" -> {
                    section("Profiles", "Manage separate Minecraft installations and configurations.")
                    card("Default profile", "Vanilla • Isolated game directory • Profile management UI")
                    card("Create profile", "Profile creation and editing controls are coming with the native profile backend.")
                    card("Saves & worlds", "World folders will be listed here once game-directory integration is added.")
                }
                "Discover" -> {
                    section("Discover", "Explore Minecraft content and community projects.")
                    card("Modrinth", "Browse mods, resource packs and modpacks.")
                    card("CurseForge", "Discover community content and curated packs.")
                    card("Featured content", "Online catalog integration is not connected yet.")
                }
                "Packs" -> {
                    section("Modpacks", "Install and manage curated Minecraft modpacks.")
                    card("Installed packs", "No modpacks installed yet.")
                    card("Supported platforms", "Modrinth • CurseForge • FTB • Technic")
                }
                "Skins" -> {
                    section("Skins", "Manage your Minecraft character appearance.")
                    card("Current skin", "Sign in with Microsoft to load your Minecraft profile and skin.")
                    card("Skin library", "Skin upload and selection will be connected to account services.")
                }
                "Accounts" -> {
                    section("Accounts", "Connect and manage Minecraft accounts.")
                    card("Microsoft account", "Secure Microsoft OAuth sign-in is not configured yet.")
                    card("Account status", "No authenticated Minecraft account is connected.")
                }
                "News" -> {
                    section("News", "Minecraft updates and launcher announcements.")
                    card("Minecraft updates", "News feed connection will appear here.")
                    card("Launcher status", "Android UI and official game-file downloads are under active development.")
                }
                "Settings" -> {
                    section("Settings", "Configure your launcher experience.")
                    card("Appearance", "Fireplus dark theme • Accent blue")
                    card("Java runtime", "Android-compatible Java runtime provisioning is still required.")
                    card("Storage", "Game data is stored in the app's private files directory.")
                    card("About Fireplus", "Fireplus Launcher • Android port")
                }
            }
        }

        val pages = listOf("Home", "Profiles", "Discover", "Packs", "Skins", "Accounts", "News", "Settings")
        pages.forEach { page ->
            val tab = Button(this).apply {
                text = page
                isAllCaps = false
                textSize = 12f
                setTextColor(Color.WHITE)
                setOnClickListener { showPage(page) }
            }
            nav.addView(tab, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, 46))
        }

        status = label("Loading official Minecraft version manifest…", 13f, Color.rgb(180, 190, 207))
        status.setPadding(0, 8, 0, 12)
        filter = Button(this).apply {
            text = "Show snapshots"
            isAllCaps = false
            setOnClickListener {
                showSnapshots = !showSnapshots
                text = if (showSnapshots) "Show releases" else "Show snapshots"
                renderVersions()
            }
        }
        refresh = Button(this).apply {
            text = "Refresh version list"
            isAllCaps = false
            setOnClickListener { loadManifest() }
        }
        selectionInfo = label("Select a Minecraft version below.", 13f, Color.WHITE)
        selectionInfo.setPadding(0, 12, 0, 8)
        downloadMetadata = Button(this).apply {
            text = "Download version metadata"
            isAllCaps = false
            isEnabled = false
            setOnClickListener { downloadSelectedMetadata() }
        }
        installFiles = Button(this).apply {
            text = "Download client, libraries & asset index"
            isAllCaps = false
            isEnabled = false
            setOnClickListener { downloadGameFiles() }
        }
        downloadAssets = Button(this).apply {
            text = "Download Minecraft asset files"
            isAllCaps = false
            isEnabled = false
            setOnClickListener { downloadAssetObjects() }
        }
        versions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 12, 0, 0) }
        setContentView(root)
        showPage("Home")
        loadManifest()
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
