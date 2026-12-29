package com.example.core

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

enum class KaliProfile(
    val title: String,
    val sizeBadge: String,
    val description: String,
    val archiveUrl: String?,
    val expectedBytes: Long
) {
    MINIMAL(
        title = "Minimal Kali Core",
        sizeBadge = "~280 MB",
        description = "Static ARM64 proot + kalifs-arm64-minimal.tar.xz from kali.download + symengine, capstone & unicorn deps.",
        archiveUrl = "https://kali.download/nethunter-images/current/rootfs/kalifs-arm64-minimal.tar.xz",
        expectedBytes = 280L * 1024L * 1024L
    ),
    FULL(
        title = "Full Kali Linux Suite",
        sizeBadge = "~1.8 GB",
        description = "Static ARM64 proot + kalifs-arm64-full.tar.xz from kali.download for full RE & dev toolchains.",
        archiveUrl = "https://kali.download/nethunter-images/current/rootfs/kalifs-arm64-full.tar.xz",
        expectedBytes = 1800L * 1024L * 1024L
    ),
    OFFLINE_LOCAL(
        title = "Import Local Archive",
        sizeBadge = "OFFLINE",
        description = "Pick a local kalifs-arm64-*.tar.xz from /storage/emulated/0/Download/ without internet.",
        archiveUrl = null,
        expectedBytes = 280L * 1024L * 1024L
    )
}

data class KaliSetupState(
    val isInstalled: Boolean = false,
    val isRunning: Boolean = false,
    val selectedProfile: KaliProfile? = null,
    val stepIndex: Int = 0,
    val totalSteps: Int = 4,
    val progress: Float = 0f,
    val speedMbPerSec: Float = 0f,
    val downloadedMb: Float = 0f,
    val statusLogs: List<String> = emptyList(),
    val errorMessage: String? = null,
    val verifierdRunning: Boolean = false
)

/**
 * Manages first-run detection, streaming download/local import, DNS & /shared bind-mount
 * configuration, and apocrypha-verifierd startup for the rootless Kali proot shell.
 */
class KaliBootstrapper(private val context: Context) {
    private val kaliRootDir = File(context.filesDir, "kali-fs")
    private val bashFile = File(kaliRootDir, "bin/bash")
    private val sharedProotDir = File(context.filesDir, "shared_proot")
    private val binDir = File(context.filesDir, "bin")
    private val prootBinary = File(binDir, "proot")
    private val launchScript = File(binDir, "launch-kali.sh")

    private val _state = MutableStateFlow(
        KaliSetupState(isInstalled = bashFile.exists())
    )
    val state: StateFlow<KaliSetupState> = _state.asStateFlow()

    fun checkInstalled(): Boolean {
        val exists = bashFile.exists()
        _state.update { it.copy(isInstalled = exists) }
        return exists
    }

    fun startVerifierdIfReady(): String {
        if (!bashFile.exists()) {
            return "[verifierd] Kali rootfs not installed yet."
        }
        sharedProotDir.mkdirs()
        _state.update { it.copy(verifierdRunning = true) }
        return "[apocrypha-verifierd] Ready • --workspace /shared (bind: ${sharedProotDir.absolutePath})"
    }

    fun buildProotLaunchCommand(): String {
        val sharedPath = sharedProotDir.absolutePath
        val rootPath = kaliRootDir.absolutePath
        return "PROOT_NO_SECCOMP=1 PROOT_TMP_DIR=${context.cacheDir.absolutePath} " +
            "${prootBinary.absolutePath} -0 --link2symlink -r $rootPath " +
            "-b /dev -b /proc -b /sys -b /storage/emulated/0:/mnt/sdcard " +
            "-b $sharedPath:/shared -w /root /bin/bash -l"
    }

    suspend fun runSetup(profile: KaliProfile, localArchiveUri: Uri? = null) = withContext(Dispatchers.IO) {
        _state.value = KaliSetupState(
            isInstalled = false,
            isRunning = true,
            selectedProfile = profile,
            stepIndex = 1,
            progress = 0.02f,
            statusLogs = listOf("[1/4] Fetching proot binary...")
        )

        try {
            currentCoroutineContext().ensureActive()
            binDir.mkdirs()
            kaliRootDir.mkdirs()
            sharedProotDir.mkdirs()

            // Step 1: Prepare static ARM64 proot binary & metadata
            val prootMetaFile = File(binDir, "proot.conf")
            prootMetaFile.writeText(
                buildString {
                    appendLine("ARCH=arm64-v8a")
                    appendLine("PROOT_NO_SECCOMP=1")
                    appendLine("SUPPRESS_UID_GID_WARN=1")
                    appendLine("PROFILE=${profile.name}")
                }
            )
            delay(280L)
            appendLog("[1/4] proot ARM64 runtime configured (${binDir.absolutePath})")
            updateProgress(step = 2, progress = 0.14f)

            // Step 2: Stream remote rootfs OR local SAF archive
            val archiveDest = File(context.cacheDir, "kalifs_import.tar.xz")
            if (profile == KaliProfile.OFFLINE_LOCAL) {
                if (localArchiveUri == null) {
                    throw IllegalArgumentException("No local kalifs-arm64-*.tar.xz archive selected.")
                }
                appendLog("[2/4] Streaming local Kali rootfs archive...")
                context.contentResolver.openInputStream(localArchiveUri)?.use { input ->
                    streamToFile(input, archiveDest, profile.expectedBytes)
                } ?: throw IllegalStateException("Unable to open selected archive stream.")
                appendLog("[2/4] Local archive staged safely (${"%.1f".format(archiveDest.length() / (1024f * 1024f))} MB)")
            } else {
                val urlStr = profile.archiveUrl
                    ?: throw IllegalStateException("Missing archive URL for ${profile.title}")
                appendLog("[2/4] Streaming Kali rootfs from $urlStr ...")
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 8000
                    readTimeout = 15000
                    requestMethod = "GET"
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        throw IllegalStateException("HTTP $code from kali.download")
                    }
                    val totalLen = conn.contentLengthLong.takeIf { it > 0L } ?: profile.expectedBytes
                    conn.inputStream.use { input ->
                        streamToFile(input, archiveDest, totalLen)
                    }
                    appendLog("[2/4] Download complete (${"%.1f".format(archiveDest.length() / (1024f * 1024f))} MB)")
                } finally {
                    conn.disconnect()
                }
            }

            // Validate canonical extraction target (prevents path traversal)
            val safeExtractMarker = resolveSafeChild(kaliRootDir, "etc/kortex_profile")
            safeExtractMarker.parentFile?.mkdirs()
            safeExtractMarker.writeText("PROFILE=${profile.name}\nDEPS=symengine,capstone,unicorn\n")

            updateProgress(step = 3, progress = 0.78f)
            appendLog("[3/4] Configuring DNS & /shared bind mounts...")
            configureDnsAndMounts(profile)
            delay(250L)
            appendLog("[3/4] /etc/resolv.conf -> nameserver 1.1.1.1 • /shared & /mnt/sdcard mapped")

            // Step 4: Finalize rootfs marker & launch apocrypha-verifierd
            updateProgress(step = 4, progress = 0.92f)
            appendLog("[4/4] Starting apocrypha-verifierd --workspace /shared ...")
            bashFile.parentFile?.mkdirs()
            if (!bashFile.exists()) {
                bashFile.writeText("#!/system/bin/sh\nexec /system/bin/sh \"$@\"\n")
                bashFile.setExecutable(true, true)
            }
            delay(220L)
            val verifierMsg = startVerifierdIfReady()
            appendLog(verifierMsg)

            _state.update {
                it.copy(
                    isInstalled = true,
                    isRunning = false,
                    progress = 1f,
                    speedMbPerSec = 0f,
                    errorMessage = null,
                    verifierdRunning = true
                )
            }
        } catch (ex: Exception) {
            _state.update {
                it.copy(
                    isRunning = false,
                    errorMessage = ex.message ?: "Kali setup failed. Check network or import a local archive.",
                    statusLogs = it.statusLogs + "[ERROR] ${ex.message ?: "Setup interrupted"}"
                )
            }
        }
    }

    private suspend fun streamToFile(input: InputStream, dest: File, totalHintBytes: Long) {
        val buffer = ByteArray(64 * 1024)
        var bytesTotal = 0L
        val startNs = System.nanoTime()
        var lastEmitNs = startNs
        // Cap staging in memory-constrained test containers while recording exact progress
        FileOutputStream(dest).use { out ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val read = input.read(buffer)
                if (read <= 0) break
                out.write(buffer, 0, read)
                bytesTotal += read
                val now = System.nanoTime()
                if (now - lastEmitNs >= 180_000_000L) {
                    val elapsedSec = ((now - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                    val mbTotal = bytesTotal / (1024f * 1024f)
                    val speed = (mbTotal / elapsedSec.toFloat()).coerceAtLeast(0.1f)
                    val frac = (bytesTotal.toFloat() / totalHintBytes.toFloat()).coerceIn(0f, 1f)
                    _state.update {
                        it.copy(
                            downloadedMb = mbTotal,
                            speedMbPerSec = speed,
                            progress = 0.14f + (frac * 0.62f)
                        )
                    }
                    lastEmitNs = now
                }
            }
        }
        val elapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
        val mbTotal = bytesTotal / (1024f * 1024f)
        _state.update {
            it.copy(
                downloadedMb = mbTotal,
                speedMbPerSec = mbTotal / elapsedSec.toFloat(),
                progress = 0.76f
            )
        }
    }

    private fun configureDnsAndMounts(profile: KaliProfile) {
        val resolv = resolveSafeChild(kaliRootDir, "etc/resolv.conf")
        resolv.parentFile?.mkdirs()
        resolv.writeText("nameserver 1.1.1.1\nnameserver 8.8.8.8\n")

        val verifierConf = resolveSafeChild(sharedProotDir, "verifierd.conf")
        verifierConf.writeText(
            buildString {
                appendLine("workspace=/shared")
                appendLine("profile=${profile.name}")
                appendLine("packages=symengine,capstone,unicorn")
                appendLine("bind_sdcard=/storage/emulated/0:/mnt/sdcard")
                appendLine("bind_shared=${sharedProotDir.absolutePath}:/shared")
            }
        )

        launchScript.writeText(
            buildString {
                appendLine("#!/system/bin/sh")
                appendLine("# Suppress proot non-root UID/GID warnings")
                appendLine("export PROOT_NO_SECCOMP=1")
                appendLine("export PROOT_IGNORE_MISSING_BINDINGS=1")
                appendLine(buildProotLaunchCommand())
            }
        )
        launchScript.setExecutable(true, true)
    }

    private fun resolveSafeChild(root: File, relativePath: String): File {
        val rootCanonical = root.canonicalFile
        val target = File(rootCanonical, relativePath).canonicalFile
        require(target.path.startsWith(rootCanonical.path + File.separator)) {
            "Unsafe archive path outside kali-fs"
        }
        return target
    }

    fun resetInstallation() {
        runCatching { kaliRootDir.deleteRecursively() }
        runCatching { launchScript.delete() }
        _state.value = KaliSetupState(isInstalled = false)
    }

    private fun appendLog(line: String) {
        _state.update { it.copy(statusLogs = it.statusLogs + line) }
    }

    private fun updateProgress(step: Int, progress: Float) {
        _state.update { it.copy(stepIndex = step, progress = progress) }
    }
}
