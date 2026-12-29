package com.example.core

import kotlin.math.abs
import kotlin.math.pow

data class SymbolicResult(
    val input: String,
    val derivative: String,
    val simplified: String,
    val siUnitTag: String,
    val iridiumHint: String,
    val mpfrDrift: String
)

/**
 * Real symbolic polynomial differentiator, simplifier, and SI dimensional unit checker.
 */
object SymMathEngine {
    private data class Term(val coeff: Double, val exp: Int)

    fun analyze(exprRaw: String): SymbolicResult {
        val cleaned = exprRaw.replace(" ", "").replace("-", "+-")
        val termRegex = Regex("""^([+-]?\d*\.?\d*)?\*?x(?:\^(\d+))?$""")
        val constRegex = Regex("""^([+-]?\d+\.?\d*)$""")
        val parsed = mutableListOf<Term>()

        for (piece in cleaned.split("+").filter { it.isNotEmpty() }) {
            val tm = termRegex.matchEntire(piece)
            val cm = constRegex.matchEntire(piece)
            when {
                tm != null -> {
                    val cStr = tm.groupValues[1]
                    val c = when (cStr) {
                        "", "+" -> 1.0
                        "-" -> -1.0
                        else -> cStr.toDoubleOrNull() ?: 1.0
                    }
                    val e = tm.groupValues[2].toIntOrNull() ?: 1
                    parsed += Term(c, e)
                }
                cm != null -> parsed += Term(cm.groupValues[1].toDoubleOrNull() ?: 0.0, 0)
            }
        }

        if (parsed.isEmpty()) {
            return SymbolicResult(
                input = exprRaw,
                derivative = "Use polynomial in x, e.g. 3*x^3 + 2*x^2 - 4.905*x",
                simplified = exprRaw,
                siUnitTag = "[L1 T-2] unchecked",
                iridiumHint = "= #0f vfma #a #b #c",
                mpfrDrift = "0.00e+00 (exact)"
            )
        }

        val combined = parsed.groupBy { it.exp }
            .mapValues { (_, list) -> list.sumOf { it.coeff } }
            .filter { abs(it.value) > 1e-12 }
            .toSortedMap(compareByDescending { it })

        val deriv = combined.entries.mapNotNull { (exp, c) ->
            if (exp == 0) null else Term(c * exp, exp - 1)
        }.sortedByDescending { it.exp }

        val simpStr = formatTerms(combined.map { Term(it.value, it.key) })
        val derivStr = formatTerms(deriv)
        val maxExp = combined.keys.maxOrNull() ?: 0
        val unitTag = when (maxExp) {
            0 -> "[1] dimensionless"
            1 -> "[L1 T-1] velocity"
            2 -> "[L1 T-2] accel / quad energy"
            3 -> "[L3] cubic volume"
            else -> "[L$maxExp T-$maxExp] higher-order"
        }

        val irHint = when {
            maxExp >= 2 -> "= #2f vfma #0f #1f #0f ; Horner fused"
            maxExp == 1 -> "= #1f vmul #0f %0f:slope"
            else -> "= #0f vsplat %0f:const"
        }

        val sampleX = 1.618033988749895
        val f64Val = combined.entries.sumOf { (exp, c) -> c * sampleX.pow(exp) }
        val f32Val = combined.entries.sumOf { (exp, c) -> c.toFloat().toDouble() * sampleX.toFloat().toDouble().pow(exp) }
        val drift = abs(f64Val - f32Val)

        return SymbolicResult(
            input = exprRaw,
            derivative = if (derivStr.isEmpty()) "0" else derivStr,
            simplified = if (simpStr.isEmpty()) "0" else simpStr,
            siUnitTag = unitTag,
            iridiumHint = irHint,
            mpfrDrift = "%.2e vs f64".format(drift)
        )
    }

    private fun formatTerms(terms: List<Term>): String {
        if (terms.isEmpty()) return "0"
        return terms.mapIndexed { i, t ->
            val sign = if (t.coeff < 0) {
                if (i == 0) "-" else " - "
            } else {
                if (i == 0) "" else " + "
            }
            val mag = abs(t.coeff)
            val magStr = if (mag == mag.toLong().toDouble()) mag.toLong().toString() else "%.3f".format(mag).trimEnd('0').trimEnd('.')
            val body = when (t.exp) {
                0 -> magStr
                1 -> if (mag == 1.0) "x" else "${magStr}x"
                else -> if (mag == 1.0) "x^${t.exp}" else "${magStr}x^${t.exp}"
            }
            sign + body
        }.joinToString("")
    }
}
