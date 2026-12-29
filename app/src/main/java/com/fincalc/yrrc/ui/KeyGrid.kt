// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fincalc.yrrc.engine.Key
import kotlin.math.roundToInt

/**
 * Uma tecla na grade, com posição e quantas colunas e linhas ocupa.
 * [fText] troca o rótulo f mostrado quando a tecla está sob uma faixa (CLEAR PRGM vira PRGM).
 */
data class Cell(val key: Key, val col: Int, val row: Int, val colSpan: Int = 1, val rowSpan: Int = 1, val fText: String? = null)

/** Faixa de agrupamento acima de uma fileira, das colunas [from] a [to], como BOND, DEPRECIATION e CLEAR. */
data class Band(val row: Int, val from: Int, val to: Int, val label: String)

/**
 * Grade de teclas que divide o espaço disponível em partes iguais, com teclas que ocupam várias células.
 * Fileiras com faixa recebem [bandSpace] a mais em cima, onde a faixa é desenhada.
 */
@Composable
fun KeyGrid(
    cols: Int,
    rows: Int,
    cells: List<Cell>,
    gap: Dp,
    modifier: Modifier = Modifier,
    bands: List<Band> = emptyList(),
    bandSpace: Dp = 12.dp,
    bandColor: Color = Color.Gray,
    content: @Composable (Cell) -> Unit,
) {
    val bandRows = bands.map { it.row }.toSortedSet()
    Layout(
        content = {
            cells.forEach { c -> Box { content(c) } }
            bands.forEach { b -> BandLabel(b.label, bandColor) }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val g = gap.roundToPx()
        val bs = bandSpace.roundToPx()
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val cw = (w - g * (cols - 1)).toFloat() / cols
        val ch = (h - g * (rows - 1) - bs * bandRows.size).toFloat() / rows
        fun top(r: Int) = r * (ch + g) + bs * bandRows.count { it <= r }
        val cellPlaceables = cells.mapIndexed { idx, c ->
            val pw = (cw * c.colSpan + g * (c.colSpan - 1)).roundToInt().coerceAtLeast(0)
            val ph = (top(c.row + c.rowSpan - 1) + ch - top(c.row)).roundToInt().coerceAtLeast(0)
            measurables[idx].measure(Constraints.fixed(pw, ph))
        }
        val inset = 8.dp.roundToPx()
        val bandPlaceables = bands.mapIndexed { idx, b ->
            val x0 = b.from * (cw + g) + inset
            val x1 = b.to * (cw + g) + cw - inset
            measurables[cells.size + idx].measure(Constraints.fixed((x1 - x0).roundToInt().coerceAtLeast(0), bs + g))
        }
        layout(w, h) {
            cellPlaceables.forEachIndexed { idx, p ->
                val c = cells[idx]
                p.place((c.col * (cw + g)).roundToInt(), top(c.row).roundToInt())
            }
            bandPlaceables.forEachIndexed { idx, p ->
                val b = bands[idx]
                p.place((b.from * (cw + g) + inset).roundToInt(), (top(b.row) - bs - g).roundToInt())
            }
        }
    }
}

/** Faixa: traço com pontas viradas para baixo e o nome no meio. */
@Composable
private fun BandLabel(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BracketSide(color, left = true, modifier = Modifier.weight(1f))
        Text(
            label, color = color, fontSize = 10.5.sp, lineHeight = 11.sp, letterSpacing = 0.6.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(horizontal = 6.dp),
        )
        BracketSide(color, left = false, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun BracketSide(color: Color, left: Boolean, modifier: Modifier) {
    Canvas(modifier.fillMaxHeight()) {
        val stroke = 1.2.dp.toPx()
        val y = size.height / 2
        val tick = 5.dp.toPx()
        drawLine(color, Offset(0f, y), Offset(size.width, y), stroke)
        val x = if (left) stroke / 2 else size.width - stroke / 2
        drawLine(color, Offset(x, y), Offset(x, y + tick), stroke)
    }
}

/** Rótulos f curtos das teclas sob a faixa CLEAR. */
private val CLEAR_SHORT = mapOf(Key.RDN to "PRGM", Key.SWAP to "FIN", Key.CLX to "REG")

/** Retrato: 5 colunas × 8 linhas, com R/S, SST, ⌫ e ENTER largo embaixo. */
val PortraitCells: List<Cell> = buildList {
    val rows = listOf(
        listOf(Key.N, Key.I, Key.PV, Key.PMT, Key.FV),
        listOf(Key.YX, Key.INV, Key.PCT_T, Key.DELTA_PCT, Key.PCT),
        listOf(Key.CHS, Key.EEX, Key.RDN, Key.SWAP, Key.CLX),
        listOf(Key.F, Key.D7, Key.D8, Key.D9, Key.DIV),
        listOf(Key.G, Key.D4, Key.D5, Key.D6, Key.MUL),
        listOf(Key.STO, Key.D1, Key.D2, Key.D3, Key.SUB),
        listOf(Key.RCL, Key.D0, Key.DOT, Key.SIGMA_PLUS, Key.ADD),
    )
    rows.forEachIndexed { r, keys -> keys.forEachIndexed { c, k -> add(Cell(k, c, r, fText = CLEAR_SHORT[k])) } }
    add(Cell(Key.RS, 0, 7))
    add(Cell(Key.SST, 1, 7, fText = "CLR Σ"))
    add(Cell(Key.BACKSPACE, 2, 7))
    add(Cell(Key.ENTER, 3, 7, colSpan = 2))
}

/** Paisagem: 10 colunas × 4 linhas, como a HP-12C, com ENTER alto. */
val LandscapeCells: List<Cell> = buildList {
    val r0 = listOf(Key.N, Key.I, Key.PV, Key.PMT, Key.FV, Key.CHS, Key.D7, Key.D8, Key.D9, Key.DIV)
    val r1 = listOf(Key.YX, Key.INV, Key.PCT_T, Key.DELTA_PCT, Key.PCT, Key.EEX, Key.D4, Key.D5, Key.D6, Key.MUL)
    r0.forEachIndexed { c, k -> add(Cell(k, c, 0)) }
    r1.forEachIndexed { c, k -> add(Cell(k, c, 1)) }
    listOf(Key.RS, Key.SST, Key.RDN, Key.SWAP, Key.CLX).forEachIndexed { c, k ->
        add(Cell(k, c, 2, fText = if (k == Key.SST) "Σ" else CLEAR_SHORT[k]))
    }
    add(Cell(Key.BACKSPACE, 0, 3))  // onde fica o ON na HP-12C
    add(Cell(Key.ENTER, 5, 2, rowSpan = 2))
    listOf(Key.D1, Key.D2, Key.D3, Key.SUB).forEachIndexed { c, k -> add(Cell(k, 6 + c, 2)) }
    listOf(Key.F, Key.G, Key.STO, Key.RCL).forEachIndexed { c, k -> add(Cell(k, 1 + c, 3)) }
    listOf(Key.D0, Key.DOT, Key.SIGMA_PLUS, Key.ADD).forEachIndexed { c, k -> add(Cell(k, 6 + c, 3)) }
}

/** Faixas do retrato: BOND e DEPRECIATION na 2ª fileira, CLEAR na 3ª. */
val PortraitBands = listOf(
    Band(1, 0, 1, "BOND"), Band(1, 2, 4, "DEPRECIATION"), Band(2, 2, 4, "CLEAR"),
)

/** Faixas da paisagem: como na calculadora física, CLEAR cobre SST, R↓, x≷y e CLx. */
val LandscapeBands = listOf(
    Band(1, 0, 1, "BOND"), Band(1, 2, 4, "DEPRECIATION"), Band(2, 1, 4, "CLEAR"),
)
