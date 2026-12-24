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

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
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
            setPadding(0, 8, 0, 22)
        }, matchWidth())

        status = TextView(this).apply {
            text = "Loading the official Minecraft version manifest…"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 8, 0, 12)
        }
        page.addView(status, matchWidth())

        filter = Button(this).apply {
            text = "Show snapshots"
            setOnClickListener {
                showSnapshots = !showSnapshots
                text = if (showSnapshots) "Show releases" else "Show snapshots"
                renderVersions()
            }
        }
        page.addView(filter, matchWidth())

        refresh = Button(this).apply {
            text = "Refresh version list"
            setOnClickListener { loadManifest() }
        }
        page.addView(refresh, matchWidth())

        selectionInfo = TextView(this).apply {
            text = "Select a Minecraft version below."
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(0, 18, 0, 8)
        }
        page.addView(selectionInfo, matchWidth())

        downloadMetadata = Button(this).apply {
            text = "Download selected version metadata"
            isEnabled = false
            setOnClickListener { downloadSelectedMetadata() }
        }
        page.addView(downloadMetadata, matchWidth())

        installFiles = Button(this).apply {
            text = "Download Minecraft client, libraries and asset index"
            isEnabled = false
            setOnClickListener { downloadGameFiles() }
        }
        page.addView(installFiles, matchWidth())

        downloadAssets = Button(this).apply {
            text = "Download Minecraft asset files"
            isEnabled = false
            setOnClickListener { downloadAssetObjects() }
        }
        page.addView(downloadAssets, matchWidth())

        versions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 12, 0, 0)
        }
        page.addView(versions, matchWidth())

        page.addView(TextView(this).apply {
            text = "This build can browse versions, save metadata and download the official client, libraries and asset index. Runtime setup, Microsoft sign-in, mod loaders and launching are still in development."
            textSize = 12f
            setTextColor(Color.rgb(185, 190, 200))
            setPadding(0, 24, 0, 0)
        }, matchWidth())

        setContentView(ScrollView(this).apply { addView(page) })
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
