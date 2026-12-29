package com.example.core

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.util.zip.CRC32

data class BlackBoxSlot(
    val slotIndex: Int,
    val label: String,
    val timestampMs: Long,
    val payloadBytes: Int,
    val checksumHex: String,
    val sourceSnapshot: String,
    val healthy: Boolean
)

/**
 * 4-slot persistent Black-Box Flight Recorder mirroring native-core/src/blackbox_vault.cpp.
 */
class BlackBoxStore(context: Context) {
    private val slotDir = File(context.filesDir, "blackbox_ring").apply { mkdirs() }

    private fun slotFile(index: Int): File = File(slotDir, "slot_$index.json")

    fun loadAllSlots(): List<BlackBoxSlot> {
        return (0 until 4).map { idx ->
            val file = slotFile(idx)
            if (!file.exists()) {
                BlackBoxSlot(idx, "EMPTY SLOT", 0L, 0, "00000000", "", true)
            } else {
                runCatching {
                    val obj = JSONObject(file.readText())
                    val src = obj.getString("source")
                    val savedCrc = obj.getString("crc32")
                    val actualCrc = crc32Hex(src)
                    BlackBoxSlot(
                        slotIndex = idx,
                        label = obj.optString("label", "SNAPSHOT #$idx"),
                        timestampMs = obj.optLong("timestampMs", 0L),
                        payloadBytes = src.toByteArray().size,
                        checksumHex = actualCrc,
                        sourceSnapshot = src,
                        healthy = savedCrc == actualCrc
                    )
                }.getOrElse {
                    BlackBoxSlot(idx, "CORRUPT SLOT", 0L, 0, "BADCRC00", "", false)
                }
            }
        }
    }

    fun writeSlot(index: Int, label: String, source: String): BlackBoxSlot {
        val safeIdx = index.coerceIn(0, 3)
        val crc = crc32Hex(source)
        val now = System.currentTimeMillis()
        val obj = JSONObject()
            .put("label", label)
            .put("timestampMs", now)
            .put("crc32", crc)
            .put("source", source)
        slotFile(safeIdx).writeText(obj.toString())
        return BlackBoxSlot(safeIdx, label, now, source.toByteArray().size, crc, source, true)
    }

    private fun crc32Hex(text: String): String {
        val crc = CRC32()
        crc.update(text.toByteArray(Charsets.UTF_8))
        return "%08X".format(crc.value)
    }
}
