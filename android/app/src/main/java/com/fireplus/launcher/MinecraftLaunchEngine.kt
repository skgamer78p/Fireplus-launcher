package com.fireplus.launcher

import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Converts Mojang version metadata into a launch argument list.
 * Process execution is intentionally separate: Android requires an Android/ARM
 * JVM and native graphics bridge, not a desktop Java binary.
 */
internal object MinecraftLaunchEngine {
    data class Plan(
        val versionId: String,
        val javaMajor: Int,
        val javaExecutable: String,
        val workingDirectory: File,
        val classpath: List<String>,
        val arguments: List<String>,
        val missingLibraries: List<String>,
        val nativesDirectory: File
    )

    fun buildPlan(
        versionId: String,
        metadata: JSONObject,
        gameRoot: File,
        javaExecutable: String,
        playerName: String = "Player",
        accessToken: String = "0",
        uuid: String = offlineUuid(playerName),
        maxMemoryMb: Int = 1536,
        minMemoryMb: Int = 512
    ): Plan {
        require(playerName.isNotBlank()) { "Player name cannot be empty." }
        require(javaExecutable.isNotBlank()) { "Java runtime is not configured." }

        val clientJar = File(File(File(gameRoot, "versions"), versionId), "$versionId.jar")
        require(clientJar.isFile) { "Minecraft client JAR is missing. Download game files first." }

        val librariesDir = File(gameRoot, "libraries")
        val nativesDir = File(File(gameRoot, "natives"), versionId).apply { mkdirs() }
        val classpath = mutableListOf(clientJar.absolutePath)
        val missing = mutableListOf<String>()
        val features = mapOf(
            "has_custom_resolution" to false,
            "is_demo_user" to false,
            "has_quick_plays_support" to false,
            "is_quick_play_singleplayer" to false,
            "is_quick_play_multiplayer" to false,
            "is_quick_play_realms" to false
        )

        val libraries = metadata.optJSONArray("libraries") ?: JSONArray()
        for (i in 0 until libraries.length()) {
            val library = libraries.optJSONObject(i) ?: continue
            if (!rulesAllow(library.optJSONArray("rules"), features)) continue
            val artifact = library.optJSONObject("downloads")?.optJSONObject("artifact) ?: continue
            val relative = artifact.optString("path")
            if (!isSafeRelativePath(relative)) continue
            val file = File(librariesDir, relative)
            if (file.isFile) classpath += file.absolutePath else missing += relative
        }

        val javaMajor = metadata.optJSONObject("javaVersion")?.optInt("majorVersion", 8) ?: 8
        val assets = metadata.optJSONObject("assetIndex")
        val assetIndex = assets?.optString("id").orEmpty()
        val assetsRoot = File(gameRoot, "assets").absolutePath
        val gameDir = File(gameRoot, "game").apply { mkdirs() }.absolutePath
        val separator = File.pathSeparator
        val cleanUuid = uuid.replace("-", "")
        val vars = mapOf(
            "auth_player_name" to playerName,
            "version_name" to versionId,
            "game_directory" to gameDir,
            "assets_root" to assetsRoot,
            "game_assets" to File(File(assetsRoot, "virtual"), assetIndex).absolutePath,
            "assets_index_name" to assetIndex,
            "auth_uuid" to cleanUuid,
            "auth_access_token" to accessToken,
            "auth_session" to "token:$accessToken:$cleanUuid",
            "auth_xuid" to "",
            "clientid" to "",
            "user_type" to "legacy",
            "user_properties" to "{}",
            "version_type" to metadata.optString("type", "release"),
            "natives_directory" to nativesDir.absolutePath,
            "launcher_name" to "Fireplus",
            "launcher_version" to "0.3.2-android-dev",
            "classpath" to classpath.joinToString(separator),
            "classpath_separator" to separator,
            "library_directory" to librariesDir.absolutePath,
            "resolution_width" to "1280",
            "resolution_height" to "720"
        )

        val args = mutableListOf<String>()
        val maxMb = maxMemoryMb.coerceAtLeast(512)
        args += "-Xmx\${maxMb}M"
        args += "-Xms\${minMemoryMb.coerceIn(256, maxMb)}M"

        val modernArguments = metadata.optJSONObject("arguments")
        if (modernArguments != null) {
            collectArguments(modernArguments.optJSONArray("jvm"), features).forEach {
                val resolved = substitute(it, vars)
                if (!resolved.startsWith("-Xmx") && !resolved.startsWith("-Xms")) args += resolved
            }
            if (args.none { it == "-cp" || it == "-classpath" || it.startsWith("-Djava.class.path=") }) {
                args += listOf("-cp", classpath.joinToString(separator))
            }
        } else {
            args += listOf("-Djava.library.path=\${nativesDir.absolutePath}", "-cp", classpath.joinToString(separator))
            args += listOf("-Dminecraft.launcher.brand=Fireplus", "-Dminecraft.launcher.version=0.3.2-android-dev")
        }

        val mainClass = metadata.optString("mainClass")
        require(mainClass.isNotBlank()) { "Minecraft metadata does not contain mainClass." }
        args += mainClass

        if (modernArguments != null) {
            collectArguments(modernArguments.optJSONArray("game"), features).forEach {
                args += substitute(it, vars)
            }
        } else {
            metadata.optString("minecraftArguments").trim().split(Regex("\\s+"))
                .filter { it.isNotBlank() }.forEach { args += substitute(it, vars) }
        }

        return Plan(
            versionId = versionId,
            javaMajor = javaMajor,
            javaExecutable = javaExecutable,
            workingDirectory = File(gameRoot, "game").apply { mkdirs() },
            classpath = classpath,
            arguments = args,
            missingLibraries = missing,
            nativesDirectory = nativesDir
        )
    }

    private fun collectArguments(entries: JSONArray?, features: Map<String, Boolean>): List<String> {
        if (entries == null) return emptyList()
        val output = mutableListOf<String>()
        for (i in 0 until entries.length()) {
            when (val entry = entries.opt(i)) {
                is String -> output += entry
                is JSONObject -> {
                    if (!rulesAllow(entry.optJSONArray("rules"), features)) continue
                    when (val value = entry.opt("value")) {
                        is String -> output += value
                        is JSONArray -> for (j in 0 until value.length()) {
                            value.optString(j).takeIf { it.isNotBlank() }?.let(output::add)
                        }
                    }
                }
            }
        }
        return output
    }

    /** Mojang rules are ordered; the last matching rule decides. */
    private fun rulesAllow(rules: JSONArray?, features: Map<String, Boolean>): Boolean {
        if (rules == null || rules.length() == 0) return true
        var allowed = false
        for (i in 0 until rules.length()) {
            val rule = rules.optJSONObject(i) ?: continue
            if (!ruleMatches(rule, features)) continue
            allowed = rule.optString("action", "allow") == "allow"
        }
        return allowed
    }

    private fun ruleMatches(rule: JSONObject, features: Map<String, Boolean>): Boolean {
        val required = rule.optJSONObject("features")
        if (required != null) {
            val keys = required.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if ((required.opt(key) == true) != (features[key] == true)) return false
            }
        }
        val os = rule.optJSONObject("os") ?: return true
        val osName = os.optString("name")
        if (osName.isNotBlank() && osName != "linux") return false
        val arch = os.optString("arch")
        val currentArch = System.getProperty("os.arch", Build.SUPPORTED_ABIS.firstOrNull().orEmpty())
        if (arch.isNotBlank() && !currentArch.contains(arch, true)) return false
        if (os.optString("version").isNotBlank()) return false
        return true
    }

    private fun substitute(input: String, values: Map<String, String>): String {
        val pattern = Regex("\\$\\{([^}]+)}")
        return pattern.replace(input) { match -> values[match.groupValues[1]] ?: match.value }
    }

    private fun isSafeRelativePath(path: String): Boolean =
        path.isNotBlank() && !path.startsWith("/") && path.split('/').none { it == ".." || it.isBlank() }

    private fun offlineUuid(name: String): String =
        UUID.nameUUIDFromBytes("OfflinePlayer:$name".toByteArray(Charsets.UTF_8)).toString()
}
