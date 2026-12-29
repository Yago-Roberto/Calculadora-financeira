// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

import kotlinx.serialization.Serializable

/** Estado que sobrevive ao fechar o app: pilha, registradores, TVM e modos. */
@Serializable
data class EngineSnapshot(
    val stack: List<Double> = listOf(0.0, 0.0, 0.0, 0.0),
    val lastX: Double = 0.0,
    val regs: List<Double> = List(20) { 0.0 },
    val nj: List<Int> = List(20) { 1 },
    val n: Double = 0.0,
    val i: Double = 0.0,
    val pv: Double = 0.0,
    val pmt: Double = 0.0,
    val fv: Double = 0.0,
    val decimals: Int = 2,
    val sci: Boolean = false,
    val begin: Boolean = false,
    val dmy: Boolean = true,
    val compound: Boolean = false,
    val stackLift: Boolean = true,
    val program: List<List<String>> = emptyList(),
    val pc: Int = 0,
)

/** Uma linha do histórico: a conta e o resultado, já formatados. */
@Serializable
data class HistoryEntry(val expression: String, val result: String)
