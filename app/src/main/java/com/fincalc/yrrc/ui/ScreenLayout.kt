// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.map

/**
 * Dobra da tela, medida na janela. [vertical]: desce pelo meio, como a lombada de um livro.
 * [halfOpen]: o aparelho está meio aberto e a dobra separa a tela em duas partes.
 */
data class Fold(val vertical: Boolean, val halfOpen: Boolean, val start: Dp, val end: Dp)

/** Arrumação da tela principal. */
enum class ScreenLayout {
    /** Celular em pé: visor em cima e teclado 5×8. */
    PHONE,
    /** Celular deitado ou janela baixa: visor em cima e teclado 10×4, como na HP-12C. */
    LANDSCAPE,
    /** Tablet deitado e dobrável aberto: histórico e memória à esquerda, calculadora do celular à direita. */
    COLUMNS,
    /** Tablet em pé: histórico e memória em cima, visor no meio e teclado 10×4 embaixo. */
    STACKED,
    /** Dobrável grande meio aberto na mesa: histórico e visor em cima da dobra, teclado 10×4 embaixo. */
    TABLETOP,
    /** Dobrável tipo flip meio aberto: visor e pilha em cima da dobra, teclado 5×8 embaixo. */
    FLIP,
}

fun screenLayout(width: Dp, height: Dp, fold: Fold?): ScreenLayout {
    if (fold != null && fold.halfOpen && !fold.vertical && fold.start >= 240.dp) {
        val below = height - fold.end
        if (width >= 600.dp && below >= 240.dp) return ScreenLayout.TABLETOP
        // as oito fileiras do teclado do celular precisam de mais altura
        if (width < 600.dp && below >= 380.dp) return ScreenLayout.FLIP
    }
    val tall = height >= width * 1.3f
    return when {
        tall && width >= 700.dp -> ScreenLayout.STACKED
        !tall && width >= 600.dp && height >= 640.dp -> ScreenLayout.COLUMNS
        width > height -> ScreenLayout.LANDSCAPE
        else -> ScreenLayout.PHONE
    }
}

/** A dobra da janela, ou nulo nos aparelhos sem dobra. */
@Composable
fun currentFold(): Fold? {
    val activity = LocalActivity.current ?: return null
    val feature by remember(activity) {
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity)
            .map { info -> info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull() }
    }.collectAsState(null)
    val f = feature ?: return null
    val vertical = f.orientation == FoldingFeature.Orientation.VERTICAL
    return with(LocalDensity.current) {
        if (vertical) Fold(true, f.isSeparating, f.bounds.left.toDp(), f.bounds.right.toDp())
        else Fold(false, f.isSeparating, f.bounds.top.toDp(), f.bounds.bottom.toDp())
    }
}
