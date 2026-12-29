// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/** Fundo da One UI: cinza bem claro no modo claro e preto AMOLED no escuro. */
val FundoClaro = Color(0xFFF6F7F9)
val FundoEscuro = Color(0xFF080808)

/**
 * Tema com as cores dinâmicas do sistema (Material You / paleta da One UI).
 * Como o app exige Android 15, as cores dinâmicas estão sempre disponíveis.
 */
@Composable
fun CalcTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val base = if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    val scheme = if (dark) {
        base.copy(
            background = FundoEscuro,
            surface = FundoEscuro,
            surfaceContainerLowest = Color(0xFF0E0E0E),
            surfaceContainerLow = Color(0xFF151515),
            surfaceContainer = Color(0xFF1A1A1A),
            surfaceContainerHigh = Color(0xFF242424),
            surfaceContainerHighest = Color(0xFF2E2E2E),
        )
    } else {
        base.copy(background = FundoClaro, surface = FundoClaro, surfaceContainerLowest = Color.White)
    }
    // refeito quando a configuração muda, porque trocar a fonte do aparelho recria os estilos
    val config = LocalConfiguration.current
    val letras = remember(ctx, config) { tipografia(familiaDoSistema(ctx)) }
    MaterialTheme(colorScheme = scheme, typography = letras, content = content)
}
