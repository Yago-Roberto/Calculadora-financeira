// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fincalc.yrrc.R
import com.fincalc.yrrc.engine.Key
import com.fincalc.yrrc.engine.NumberFormat
import com.fincalc.yrrc.ui.theme.KeyColors
import com.fincalc.yrrc.ui.theme.dynamicKeyColors

@Composable
fun CalculatorScreen(vm: CalculatorViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var historyOpen by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val onKey: (Key) -> Unit = vm::press
    val cs = MaterialTheme.colorScheme
    val keyColors = dynamicKeyColors(cs, cs.background.luminance() < 0.5f)
    // voltar preditivo: o painel encolhe e mostra a calculadora atrás enquanto o gesto acontece
    var backProgress by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val landscape = maxWidth > maxHeight
        Box(Modifier.fillMaxSize()) {
            if (landscape) {
                Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Row(Modifier.fillMaxWidth().weight(0.27f), verticalAlignment = Alignment.Top) {
                        TopIcons(onHistory = { tab = 0; historyOpen = true }, onAbout = { tab = 2; historyOpen = true })
                        Lcd(state, compact = true, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                    Spacer(Modifier.height(6.dp))
                    KeyGrid(
                        10, 4, LandscapeCells, 6.dp, Modifier.fillMaxWidth().weight(0.73f),
                        bands = LandscapeBands, bandSpace = 11.dp, bandColor = keyColors.fLabel,
                    ) { c ->
                        HpKey(c.key, state.keyMode, keyColors, onKey, c.fText)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 14.dp)) {
                    TopIcons(
                        onHistory = { tab = 0; historyOpen = true },
                        onAbout = { tab = 2; historyOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                        spread = true,
                    )
                    Lcd(state, compact = false, modifier = Modifier.fillMaxWidth().weight(0.27f))
                    Spacer(Modifier.height(14.dp))
                    KeyGrid(
                        5, 8, PortraitCells, 8.dp, Modifier.fillMaxWidth().weight(0.73f),
                        bands = PortraitBands, bandSpace = 12.dp, bandColor = keyColors.fLabel,
                    ) { c ->
                        HpKey(c.key, state.keyMode, keyColors, onKey, c.fText)
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        // registrado antes do painel, para o voltar das licenças (dentro do painel) ter prioridade
        PredictiveBackHandler(enabled = historyOpen) { events ->
            try {
                events.collect { backProgress = it.progress }
                historyOpen = false
            } catch (e: CancellationException) {
                // gesto cancelado: o painel volta ao normal
                backProgress = 0f
            }
        }
        // ao abrir de novo, o painel começa no tamanho normal
        LaunchedEffect(historyOpen) { if (historyOpen) backProgress = 0f }

        AnimatedVisibility(
            visible = historyOpen,
            enter = slideInVertically { it / 4 } + fadeIn(),
            exit = slideOutVertically { it / 4 } + fadeOut(),
        ) {
            val gesto = Modifier.graphicsLayer {
                val s = 1f - 0.1f * backProgress
                scaleX = s; scaleY = s
                shape = RoundedCornerShape((32 * backProgress).dp)
                clip = backProgress > 0f
            }
            if (tab == 2) AboutScreen(onClose = { historyOpen = false }, modifier = gesto)
            else HistoryPanel(
                modifier = gesto,
                state = state,
                tab = tab,
                onTab = { tab = it },
                onClose = { historyOpen = false },
                onClear = vm::clearHistory,
            )
        }
    }
}

/** Histórico à esquerda e Sobre à direita (no retrato); na paisagem ficam lado a lado, antes do visor. */
@Composable
private fun TopIcons(onHistory: () -> Unit, onAbout: () -> Unit, modifier: Modifier = Modifier, spread: Boolean = false) {
    Row(
        modifier.height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SmallIconButton(R.drawable.ic_history, stringResource(R.string.historico), onHistory)
        if (spread) Spacer(Modifier.weight(1f))
        SmallIconButton(R.drawable.ic_info, stringResource(R.string.sobre_e_licencas), onAbout)
    }
}

@Composable
private fun SmallIconButton(icon: Int, label: String, onClick: () -> Unit, size: Dp = 44.dp, iconSize: Dp = 27.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(iconSize))
    }
}

/** Visor direto no fundo, sem caixa, como a calculadora da Samsung. */
@Composable
private fun Lcd(state: UiState, compact: Boolean, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val d = state.display
    val small = if (compact) 11.sp else 12.sp
    val visor = stringResource(R.string.visor, d.text)
    Column(modifier.padding(horizontal = 10.dp, vertical = if (compact) 2.dp else 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(state.decimalsLabel, fontSize = small, color = cs.onSurfaceVariant.copy(alpha = 0.6f))
            Spacer(Modifier.weight(1f))
            Text(if (d.dmy) "D.MY" else "M.DY", fontSize = small, color = cs.onSurfaceVariant.copy(alpha = 0.6f))
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.CenterEnd) {
            BasicText(
                text = d.text,
                maxLines = 1,
                style = TextStyle(
                    fontFamily = LocalTextStyle.current.fontFamily,
                    // números do visor em preto ou branco, conforme o tema
                    color = if (d.error) cs.error else if (cs.background.luminance() < 0.5f) Color.White else Color.Black,
                    fontWeight = FontWeight.Light,
                    textAlign = TextAlign.End,
                    fontFeatureSettings = "tnum",
                ),
                autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 76.sp, stepSize = 1.sp),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = visor },
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Annunciator("f", d.f, cs.tertiary)
            Annunciator("g", d.g, cs.primary)
            Annunciator("STO", d.sto, cs.secondary)
            Annunciator("RCL", d.rcl, cs.secondary)
            Spacer(Modifier.weight(1f))
            Annunciator("PRGM", d.prgm, cs.tertiary)
            Annunciator("BEGIN", d.begin, cs.secondary)
            Annunciator("C", d.compound, cs.secondary)
        }
    }
}

@Composable
private fun Annunciator(label: String, on: Boolean, color: Color) {
    Text(
        text = label,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (on) color else Color.Transparent,
        modifier = Modifier
            .background(if (on) color.copy(alpha = 0.14f) else Color.Transparent, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 1.dp),
    )
}

private enum class KeyKind { DIGIT, FUNCTION, FINANCIAL, OPERATOR, F, G, ENTER, CLEAR }

private fun kindOf(k: Key): KeyKind = when {
    k.digit != null || k == Key.DOT -> KeyKind.DIGIT
    k == Key.F -> KeyKind.F
    k == Key.G -> KeyKind.G
    k == Key.ENTER -> KeyKind.ENTER
    k == Key.BACKSPACE -> KeyKind.CLEAR
    k in setOf(Key.N, Key.I, Key.PV, Key.PMT, Key.FV) -> KeyKind.FINANCIAL
    k in setOf(Key.ADD, Key.SUB, Key.MUL, Key.DIV) -> KeyKind.OPERATOR
    else -> KeyKind.FUNCTION
}

/** Tecla com três rótulos: f em cima (laranja), a função principal no meio e g embaixo (azul). */
@Composable
fun HpKey(key: Key, mode: KeyMode, kc: KeyColors, onPress: (Key) -> Unit, fText: String? = null) {
    val fShown = fText ?: key.fLabel
    val nome = if (key == Key.DOT) NumberFormat.decimal.toString() else key.main
    val cs = MaterialTheme.colorScheme
    val dark = cs.background.luminance() < 0.5f
    val kind = kindOf(key)
    val (bg, fg) = when (kind) {
        KeyKind.DIGIT -> kc.digit to kc.onDigit
        KeyKind.OPERATOR -> kc.function to kc.onFunction
        KeyKind.FUNCTION -> kc.function to kc.onFunction
        KeyKind.FINANCIAL -> kc.financial to kc.onFunction
        KeyKind.CLEAR -> kc.digit to kc.clear
        KeyKind.F -> kc.f to kc.onF
        KeyKind.G -> kc.g to kc.onG
        KeyKind.ENTER -> kc.enter to kc.onEnter
    }
    val onSolid = kind == KeyKind.ENTER
    val fColor = if (onSolid) kc.onEnter.copy(alpha = 0.85f) else kc.fLabel
    val gColor = if (onSolid) kc.onEnter.copy(alpha = 0.85f) else kc.gLabel
    val glowColor = if (dark) cs.primary else lerp(cs.primary, Color.White, 0.25f)

    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val view = LocalView.current
    val shape = RoundedCornerShape(50)
    val hasModeLabel = (mode == KeyMode.F && key.fLabel.isNotEmpty()) || (mode == KeyMode.G && key.gLabel.isNotEmpty())
    val isModeKey = (mode == KeyMode.F && key == Key.F) || (mode == KeyMode.G && key == Key.G)
    val mainAlpha = if (mode != KeyMode.NONE && !isModeKey) (if (hasModeLabel) 0.4f else 0.45f) else 1f
    val solid = kind == KeyKind.ENTER || kind == KeyKind.F || kind == KeyKind.G
    val mainColor by animateColorAsState(
        targetValue = if (pressed && !solid) glowColor else fg.copy(alpha = mainAlpha),
        animationSpec = tween(if (pressed) 90 else 380),
        label = "corDoRotulo",
    )
    val bgColor = if (isModeKey) lerp(bg, Color.White, 0.25f) else bg
    val name = buildString {
        append(nome)
        if (key.fLabel.isNotEmpty()) append(", f ").append(key.fLabel)
        if (key.gLabel.isNotEmpty()) append(", g ").append(key.gLabel)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .semantics(mergeDescendants = true) { contentDescription = name; role = Role.Button }
            .indication(source, GlowIndication(if (solid) Color.White else glowColor, shape))
            .clip(shape)
            .background(bgColor)
            .clickable(interactionSource = source, indication = null) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onPress(key)
            }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val base = minOf(maxHeight.value, maxWidth.value * 0.9f)
        val big = kind == KeyKind.DIGIT || kind == KeyKind.OPERATOR || kind == KeyKind.F || kind == KeyKind.G
        // o ⌫ é só um ícone, sem rótulos f e g, então pode ser maior
        val mainFactor = when { big -> 0.40f; kind == KeyKind.CLEAR -> 0.38f; else -> 0.29f }
        val mainSize = with(density) { (base * mainFactor).dp.toSp() }
        val smallSize = with(density) { (base * 0.17f).coerceAtMost(13f).dp.toSp() }
        val showSmall = maxHeight.value >= 38f
        // rótulos de cima e de baixo ficam onde o círculo é mais estreito: encolhem para caber com folga
        val labelWidth = maxWidth * if (kind == KeyKind.ENTER) 0.8f else 0.7f
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (showSmall && fShown.isNotEmpty()) {
                SmallLabel(
                    fShown, smallSize, labelWidth,
                    color = fColor.copy(alpha = if (mode == KeyMode.G) 0.3f else fColor.alpha),
                    bold = mode == KeyMode.F,
                )
            }
            Text(
                nome, fontSize = mainSize, maxLines = 1, lineHeight = mainSize,
                color = mainColor,
                fontWeight = if (kind == KeyKind.DIGIT) FontWeight.Normal else FontWeight.Medium,
            )
            if (showSmall && key.gLabel.isNotEmpty()) {
                SmallLabel(
                    key.gLabel, smallSize, labelWidth,
                    color = gColor.copy(alpha = if (mode == KeyMode.F) 0.3f else gColor.alpha),
                    bold = mode == KeyMode.G,
                )
            }
        }
    }
}

/** Rótulo f ou g numa linha, que diminui até caber na largura dada. */
@Composable
private fun SmallLabel(text: String, size: androidx.compose.ui.unit.TextUnit, width: Dp, color: Color, bold: Boolean) {
    BasicText(
        text = text,
        maxLines = 1,
        style = TextStyle(
            fontFamily = LocalTextStyle.current.fontFamily,
            color = color,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            lineHeight = size,
        ),
        autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = size, stepSize = 0.5.sp),
        modifier = Modifier.width(width),
    )
}
