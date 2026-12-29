// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

import kotlin.test.assertEquals

/** Digita uma sequência como na calculadora: "12 n 1 i 100000 PV 0 FV PMT". */
fun RpnEngine.keys(seq: String): RpnEngine {
    for (tok in seq.trim().split(Regex("\\s+"))) {
        if (tok.isEmpty()) continue
        val named = NAMES[tok]
        if (named != null) { named.forEach { press(it); autoRun() }; continue }
        // número: dígitos, vírgula ou ponto decimal, '_' = CHS no fim
        var s = tok
        val neg = s.endsWith("_")
        if (neg) s = s.dropLast(1)
        for (c in s) {
            when (c) {
                in '0'..'9' -> press(Key.entries.first { it.digit == c - '0' })
                ',', '.' -> press(Key.DOT)
                else -> error("símbolo desconhecido: $c em $tok")
            }
        }
        if (neg) press(Key.CHS)
    }
    return this
}

/** R/S no modo de execução pede para rodar; nos testes o programa roda inteiro na hora. */
private fun RpnEngine.autoRun() { if (consumeRunRequest()) runProgram() }

private val NAMES: Map<String, List<Key>> = mapOf(
    "n" to listOf(Key.N), "i" to listOf(Key.I), "PV" to listOf(Key.PV), "PMT" to listOf(Key.PMT), "FV" to listOf(Key.FV),
    "CHS" to listOf(Key.CHS), "ENTER" to listOf(Key.ENTER), "+" to listOf(Key.ADD), "-" to listOf(Key.SUB),
    "*" to listOf(Key.MUL), "/" to listOf(Key.DIV), "yx" to listOf(Key.YX), "1/x" to listOf(Key.INV),
    "%" to listOf(Key.PCT), "%T" to listOf(Key.PCT_T), "D%" to listOf(Key.DELTA_PCT), "EEX" to listOf(Key.EEX),
    "RDN" to listOf(Key.RDN), "x<>y" to listOf(Key.SWAP), "CLx" to listOf(Key.CLX), "S+" to listOf(Key.SIGMA_PLUS),
    "f" to listOf(Key.F), "g" to listOf(Key.G), "STO" to listOf(Key.STO), "RCL" to listOf(Key.RCL), "BS" to listOf(Key.BACKSPACE),
    "SST" to listOf(Key.SST), "dot" to listOf(Key.DOT),
    "BEG" to listOf(Key.G, Key.D7), "END" to listOf(Key.G, Key.D8),
    "CFo" to listOf(Key.G, Key.PV), "CFj" to listOf(Key.G, Key.PMT), "Nj" to listOf(Key.G, Key.FV),
    "NPV" to listOf(Key.F, Key.PV), "IRR" to listOf(Key.F, Key.FV), "AMORT" to listOf(Key.F, Key.N),
    "INT" to listOf(Key.F, Key.I), "RND" to listOf(Key.F, Key.PMT), "PRICE" to listOf(Key.F, Key.YX),
    "YTM" to listOf(Key.F, Key.INV), "SL" to listOf(Key.F, Key.PCT_T), "SOYD" to listOf(Key.F, Key.DELTA_PCT),
    "DB" to listOf(Key.F, Key.PCT), "12x" to listOf(Key.G, Key.N), "12/" to listOf(Key.G, Key.I),
    "DATE" to listOf(Key.G, Key.CHS), "DDYS" to listOf(Key.G, Key.EEX), "DMY" to listOf(Key.G, Key.D4),
    "MDY" to listOf(Key.G, Key.D5), "sqrt" to listOf(Key.G, Key.YX), "ex" to listOf(Key.G, Key.INV),
    "LN" to listOf(Key.G, Key.PCT_T), "FRAC" to listOf(Key.G, Key.DELTA_PCT), "INTG" to listOf(Key.G, Key.PCT),
    "x2" to listOf(Key.G, Key.MUL), "n!" to listOf(Key.G, Key.D3), "mean" to listOf(Key.G, Key.D0),
    "s" to listOf(Key.G, Key.DOT), "yr" to listOf(Key.G, Key.D2), "xr" to listOf(Key.G, Key.D1),
    "xw" to listOf(Key.G, Key.D6), "S-" to listOf(Key.G, Key.SIGMA_PLUS), "LSTx" to listOf(Key.G, Key.ENTER),
    "RS" to listOf(Key.RS), "PR" to listOf(Key.F, Key.RS), "PSE" to listOf(Key.G, Key.RS),
    "GTO" to listOf(Key.G, Key.RDN), "x<=y" to listOf(Key.G, Key.SWAP), "x=0" to listOf(Key.G, Key.CLX),
    "BST" to listOf(Key.G, Key.SST), "CLPRGM" to listOf(Key.F, Key.RDN), "MEM" to listOf(Key.G, Key.D9),
    "CLREG" to listOf(Key.F, Key.CLX), "CLFIN" to listOf(Key.F, Key.SWAP), "CLS" to listOf(Key.F, Key.SST),
)

fun assertDisplay(expected: String, e: RpnEngine) = assertEquals(expected, e.display().text)

fun assertNear(expected: Double, actual: Double, tol: Double = 1e-6) {
    if (kotlin.math.abs(expected - actual) > tol) throw AssertionError("esperado $expected, obtido $actual")
}
