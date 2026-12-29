// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Cores das teclas, todas tiradas da paleta dinâmica do sistema (cores do papel de parede da One UI).
 * No lugar do laranja e do azul da HP-12C: f usa o tom terciário e g o primário; o ENTER segue o
 * primário, como na HP, onde g e ENTER são azuis. Números num tom mais claro, funções um pouco mais escuro.
 * Os dígitos são escritos em preto (tema claro) ou branco (tema escuro), como o visor.
 */
data class KeyColors(
    val digit: Color,
    val onDigit: Color,
    val function: Color,
    val onFunction: Color,
    val financial: Color,
    val f: Color,
    val onF: Color,
    val g: Color,
    val onG: Color,
    val enter: Color,
    val onEnter: Color,
    val fLabel: Color,
    val gLabel: Color,
    val clear: Color,
)

fun dynamicKeyColors(cs: ColorScheme, dark: Boolean): KeyColors = if (dark) {
    KeyColors(
        digit = lerp(Color(0xFF2C2C2C), cs.primary, 0.10f),
        onDigit = Color.White,
        function = lerp(Color(0xFF1B1B1B), cs.secondary, 0.16f),
        onFunction = cs.onSurface,
        financial = lerp(Color(0xFF1B1B1B), cs.secondary, 0.24f),
        f = cs.tertiary,
        onF = cs.onTertiary,
        g = cs.primary,
        onG = cs.onPrimary,
        enter = cs.primary,
        onEnter = cs.onPrimary,
        fLabel = cs.tertiary,
        gLabel = cs.primary,
        clear = cs.tertiary,
    )
} else {
    KeyColors(
        digit = lerp(Color.White, cs.primaryContainer, 0.38f),
        onDigit = Color.Black,
        function = lerp(cs.surfaceContainerHigh, cs.secondaryContainer, 0.80f),
        onFunction = cs.onSecondaryContainer,
        financial = cs.secondaryContainer,
        f = cs.tertiary,
        onF = cs.onTertiary,
        g = cs.primary,
        onG = cs.onPrimary,
        enter = cs.primary,
        onEnter = cs.onPrimary,
        fLabel = cs.tertiary,
        gLabel = cs.primary,
        clear = cs.tertiary,
    )
}
