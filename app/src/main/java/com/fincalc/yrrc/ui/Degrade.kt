// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lista que some aos poucos no topo e na base, em vez de ser cortada. Cada degradê só aparece quando há conteúdo
 * escondido daquele lado. [reversa] é a lista com `reverseLayout`, em que avançar é subir. [fundo] é a cor atrás da lista.
 */
@Composable
fun ComDegrade(
    estado: LazyListState,
    alturaDaBase: Dp,
    reversa: Boolean = false,
    fundo: Color = MaterialTheme.colorScheme.background,
    lista: @Composable () -> Unit,
) {
    val f = fundo
    val vazio = f.copy(alpha = 0f)
    val topo by animateFloatAsState(if (if (reversa) estado.canScrollForward else estado.canScrollBackward) 1f else 0f, label = "topo")
    val base by animateFloatAsState(if (if (reversa) estado.canScrollBackward else estado.canScrollForward) 1f else 0f, label = "base")
    Box(Modifier.fillMaxSize()) {
        lista()
        Box(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().height(40.dp).graphicsLayer { alpha = topo }
                .background(Brush.verticalGradient(0f to f, 1f to vazio)),
        )
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(alturaDaBase).graphicsLayer { alpha = base }
                .background(Brush.verticalGradient(0f to vazio, 0.55f to f.copy(alpha = 0.82f), 1f to f)),
        )
    }
}
