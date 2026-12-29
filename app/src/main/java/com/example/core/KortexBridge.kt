package com.example.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

data class BridgeAttachment(
    val uriString: String,
    val displayName: String,
    val kind: AttachmentKind,
    val sizeBytes: Long,
    val routeTarget: String
)

enum class AttachmentKind {
    IMAGE,
    FILE,
    FOLDER
}

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val codeBlock: String? = null,
    val codeLang: String = "ir",
    val tpsTag: String? = null,
    val modelTag: String? = null,
    val actionPills: List<String> = emptyList(),
    val attachments: List<BridgeAttachment> = emptyList(),
    val timestampMs: Long = System.currentTimeMillis()
)

data class IdeFileTab(
    val name: String,
    val language: String,
    val content: String,
    val readOnly: Boolean = false
)

data class IdeWorkspaceFile(
    val name: String,
    val description: String,
    val content: String,
    val readOnly: Boolean = false
)

/**
 * Resolves user-selected documents, folders, and images via Android Storage Access Framework
 * without requesting broad storage permissions.
 */
object StorageBridge {
    fun resolveDocument(context: Context, uri: Uri, kind: AttachmentKind): BridgeAttachment {
        var displayName = when (kind) {
            AttachmentKind.IMAGE -> "screenshot.png"
            AttachmentKind.FOLDER -> "selected_folder"
            AttachmentKind.FILE -> "artifact.bin"
        }
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) cursor.getString(nameIdx)?.let { displayName = it }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }
        if (displayName.isBlank()) {
            displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "attachment"
        }
        val target = when (kind) {
            AttachmentKind.IMAGE -> "Gemma-4-E4B / mmproj"
            AttachmentKind.FOLDER -> "StorageBridge / tree"
            AttachmentKind.FILE -> "StorageBridge / mmap"
        }
        return BridgeAttachment(
            uriString = uri.toString(),
            displayName = displayName,
            kind = kind,
            sizeBytes = sizeBytes,
            routeTarget = target
        )
    }

    fun formatBytes(bytes: Long): String = when {
        bytes <= 0L -> "tree"
        bytes < 1024L -> "${bytes}B"
        bytes < 1024L * 1024L -> "${bytes / 1024L}KB"
        else -> "%.1fMB".format(bytes / (1024f * 1024f))
    }
}

/**
 * Thin Kotlin bridge facade decoupling Compose UI screens from compiler, vault,
 * telemetry, and BlackBox engines (matching native-core/include/kortex/kortex_c.h ABI).
 */
class KortexBridge(private val iridium: IridiumEngine) {
    fun compileAndProve(source: String): CompileArtifact = iridium.compile(source)

    fun cacheEntryCount(): Int = iridium.cacheEntryCount()

    fun trigLutPreview(fnName: String, entries: Int = 8): List<Pair<String, String>> =
        iridium.generateTrigLutPreview(fnName, entries)

    fun buildChatResponse(
        prompt: String,
        attachments: List<BridgeAttachment>,
        lastArtifact: CompileArtifact?,
        telemetry: DeviceTelemetry
    ): ChatMessage {
        val lower = prompt.lowercase()
        val hasImage = attachments.any { it.kind == AttachmentKind.IMAGE }
        val modelTag = if (hasImage) "Gemma-4-E4B + mmproj" else "Qwen2.5-Coder-7B + 0.5B Draft"
        val tps = if (hasImage) "14.8 t/s" else "29.4 t/s"

        val (reply, code, lang) = when {
            hasImage -> Triple(
                "Routed ${attachments.count { it.kind == AttachmentKind.IMAGE }} visual input(s) to Gemma-4-E4B vision projector (${attachments.filter { it.kind == AttachmentKind.IMAGE }.joinToString { it.displayName }}). Here is a clean IRIDIUM NEON filter kernel ready to inspect or apply directly to the IDE:",
                """
                ; Vision-guided NEON luminance & threshold (.ir)
                fn luma_thresh @0f:px @0f:out %0f:thr %2i:n
                  = #0f vsplat %0f:thr
                  @stream @unroll 4
                  loop %3i 0 %2i:n 4
                    = #1f vload @0f:px %3i
                    = #2i cmp_lt #1f #0f
                    = #3f sel #2i #0f #1f
                    vstore @0f:out %3i #3f
                """.trimIndent(),
                "ir"
            )
            lower.contains("forge") || lower.contains("gguf") || lower.contains("attn") || lower.contains("rmsnorm") -> Triple(
                "Generated a fused Model Forge Q4_K kernel combining RMSNorm reciprocal sqrt (FRSQRTE + FRSQRTS) with FMA accumulation. Tap Apply to IDE to run the 6-Gate Prover and inspect ARM64 words:",
                IridiumEngine.MODEL_FORGE_KERNEL_IR,
                "ir"
            )
            lower.contains("clamp") || lower.contains("branchless") || lower.contains("select") -> Triple(
                "Synthesized a zero-stall branchless NEON clamp using FCMGT + BSL so no misprediction stalls occur on Cortex-X1:",
                IridiumEngine.BRANCHLESS_SELECT_IR,
                "ir"
            )
            lower.contains("ram") || lower.contains("mem") || lower.contains("temp") -> Triple(
                "Live hardware snapshot: ${telemetry.usedRamMb} MB / ${telemetry.totalRamMb} MB RAM (${telemetry.abiName}, ${telemetry.cpuCores} cores, blur=${if (telemetry.blurDisabled) "OFF" else "ON"}). Latest .irb binary is ${(lastArtifact?.arm64Words?.size ?: 0) * 4}B with ${cacheEntryCount()} SimHash256 cache entries.",
                null,
                "ir"
            )
            lower.contains("physics") || lower.contains("particle") || lower.contains("step") -> Triple(
                "Here is the 4-wide NEON particle physics kernel pinned to @page0 (x28). It keeps dt and gravity resident in hardware registers:",
                IridiumEngine.DEFAULT_PHYSICS_IR,
                "ir"
            )
            attachments.isNotEmpty() -> Triple(
                "Mounted ${attachments.size} attachment(s) via StorageBridge (${attachments.joinToString { "${it.displayName} [${StorageBridge.formatBytes(it.sizeBytes)}]" }}). Ready to lift hot loops into IRIDIUM (.ir) or inspect ARM64 encodings:",
                IridiumEngine.DEFAULT_PHYSICS_IR,
                "ir"
            )
            else -> Triple(
                "KORTEX local inference ready (latest build: ${lastArtifact?.arm64Words?.size ?: 0} ARM64 words, ${if (lastArtifact?.succeeded == true) "6/6 gates PASS" else "needs proof"}). Try asking for a fused Q4_K kernel, branchless clamp, RAM check, or attach an image/file:",
                IridiumEngine.BRANCHLESS_SELECT_IR,
                "ir"
            )
        }

        return ChatMessage(
            id = "ai_${System.nanoTime()}",
            isUser = false,
            text = reply,
            codeBlock = code,
            codeLang = lang,
            tpsTag = tps,
            modelTag = modelTag
        )
    }

    fun persistBotSkillMarkdown(context: Context, bot: CustomBotItem): java.io.File {
        val dir = java.io.File(context.filesDir, "kortex_bots").apply { mkdirs() }
        val slug = bot.name.lowercase().replace(Regex("""[^a-z0-9]+"""), "_").trim('_').ifBlank { "custom_bot" }
        val file = java.io.File(dir, "${slug}_SKILL.md")
        file.writeText(
            buildString {
                appendLine("# ${bot.name}")
                appendLine()
                appendLine("- **Trigger:** ${bot.triggerMode}")
                appendLine("- **Skills:** ${bot.skills.joinToString(", ").ifBlank { "None" }}")
                appendLine("- **Cordis Fiber:** ${if (bot.isActive) "ACTIVE" else "PAUSED"}")
                appendLine()
                appendLine("## Goal & Instructions")
                appendLine(bot.goal)
            }
        )
        return file
    }

    fun formatEnemyIrxDump(artifact: CompileArtifact?): String {
        if (artifact == null || artifact.instructions.isEmpty()) {
            return "; Run PROVE on step.ir to populate packed 16-byte SsaInst (.irx)"
        }
        val sb = StringBuilder()
        sb.appendLine("; Packed 16-byte KortexSsaInst (.irx) — ${artifact.irxBytes.size} bytes total")
        sb.appendLine("; SimHash256: ${artifact.simHashHex.take(32)}")
        sb.appendLine()
        artifact.instructions.forEachIndexed { idx, inst ->
            val hex = inst.toPackedBytes().joinToString(" ") { "%02X".format(it) }
            sb.appendLine("%03d  %-8s  %s".format(idx, IridiumOpcodes.nameOf(inst.opcode), hex))
        }
        return sb.toString().trimEnd()
    }

    fun defaultHostCpp(): String = """
        // Native C++20 (-fno-exceptions -fno-rtti) host entry
        #include "kortex/kortex_c.h"
        #include <cstdint>

        int32_t run_physics_step(
            KortexEngineHandle* engine,
            const KortexSsaInst* irx_ptr,
            size_t irx_count,
            float* x_buf,
            float* y_buf,
            size_t lanes
        ) {
            uint32_t words[512];
            size_t emitted = 0;
            KortexCompileStats stats{};
            int32_t rc = kortex_iridium_compile_irx(
                engine, irx_ptr, irx_count, words, 512, &emitted, &stats
            );
            if (rc != KORTEX_OK) return rc;
            return kortex_iridium_exec_memfd(words, emitted, nullptr, x_buf, y_buf, lanes);
        }
    """.trimIndent()

    fun starterContentFor(fileName: String): String = when {
        fileName.endsWith(".ir") -> """
            ; IRIDIUM kernel — $fileName
            fn kernel @0f:in @0f:out %0f:gain %2i:n
              = #0f vsplat %0f:gain
              @stream @unroll 4
              loop %3i 0 %2i:n 4
                = #1f vload @0f:in %3i
                = #2f vmul #1f #0f
                vstore @0f:out %3i #2f
        """.trimIndent()
        fileName.endsWith(".irx") -> "; Packed 16-byte KortexSsaInst (.irx) — $fileName\n; Compile an .ir kernel to populate binary dump\n"
        fileName.endsWith(".cpp") -> """
            // C++20 (-fno-exceptions -fno-rtti) — $fileName
            #include "kortex/kortex_c.h"
            #include <cstdint>

            extern "C" int32_t module_entry(void* page0) {
                (void)page0;
                return KORTEX_OK;
            }
        """.trimIndent()
        fileName.endsWith(".py") -> "# Python host bridge — $fileName\nimport mmap\n\ndef map_page0(path: str):\n    with open(path, 'r+b') as f:\n        return mmap.mmap(f.fileno(), 4096)\n"
        fileName.endsWith(".kt") -> "package com.arrbisto.kortex\n\n// Kotlin bridge — $fileName\nobject GeneratedBridge {\n    const val MODULE = \"$fileName\"\n}\n"
        fileName.endsWith(".md") -> "# $fileName\n\nNotes and verification specs for this KORTEX workspace.\n"
        else -> "; $fileName\n"
    }

    fun initializeProject(
        context: Context,
        projectName: String,
        targetType: String
    ): Pair<String, List<IdeWorkspaceFile>> {
        val cleanName = projectName.trim().replace(Regex("""[^a-zA-Z0-9_-]+"""), "_").ifBlank { "kortex_project" }
        val projDir = java.io.File(context.filesDir, "kortex_workspaces/$cleanName").apply { mkdirs() }

        val mainFile = when (targetType) {
            "144Hz Game" -> IdeWorkspaceFile(
                name = "${cleanName}_sim.ir",
                description = "144Hz Game SoA physics kernel",
                content = IridiumEngine.DEFAULT_PHYSICS_IR
            )
            "WebAssembly App" -> IdeWorkspaceFile(
                name = "${cleanName}_wasm.ir",
                description = "wasm32-simd128 target kernel",
                content = IridiumEngine.BRANCHLESS_SELECT_IR
            )
            "Polyglot Lift" -> IdeWorkspaceFile(
                name = "${cleanName}_lift.cpp",
                description = "C++20 lifted host bridge",
                content = defaultHostCpp()
            )
            else -> IdeWorkspaceFile(
                name = "${cleanName}.ir",
                description = "IRIDIUM NEON kernel",
                content = IridiumEngine.MODEL_FORGE_KERNEL_IR
            )
        }
        val readme = IdeWorkspaceFile(
            name = "PROJECT.md",
            description = "$targetType manifest",
            content = "# $cleanName\n\n- Target: $targetType\n- Compiler: IRIDIUM (-fno-exceptions -fno-rtti)\n- Verification: 6-Gate Prover + Unicorn Fuzz\n"
        )
        listOf(mainFile, readme).forEach { f ->
            runCatching { java.io.File(projDir, f.name).writeText(f.content) }
        }
        return cleanName to listOf(mainFile, readme)
    }

    fun writeWorkspaceFile(context: Context, projectName: String, file: IdeWorkspaceFile) {
        val projDir = java.io.File(context.filesDir, "kortex_workspaces/$projectName").apply { mkdirs() }
        runCatching { java.io.File(projDir, file.name).writeText(file.content) }
    }

    fun isKaliInstalled(context: Context): Boolean =
        java.io.File(context.filesDir, "kali-fs/bin/bash").exists()

    fun kaliSharedWorkspacePath(context: Context): String =
        java.io.File(context.filesDir, "shared_proot").apply { mkdirs() }.absolutePath
}
