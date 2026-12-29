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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fincalc.yrrc.R
import com.fincalc.yrrc.engine.Key
import com.fincalc.yrrc.engine.NumberFormat
import com.fincalc.yrrc.ui.theme.KeyColors
import com.fincalc.yrrc.ui.theme.dynamicKeyColors

/** Calculadora e, por cima dela no celular, o painel de histórico e memória. Nas telas grandes os dois ficam lado a lado. */
@Composable
fun CalculatorScreen(vm: CalculatorViewModel = viewModel(), fold: Fold? = currentFold()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var panelOpen by rememberSaveable { mutableStateOf(false) }
    // o que o painel mostra: o Sobre ou o histórico, com a aba dele
    var about by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // voltar preditivo: o painel encolhe e mostra a calculadora atrás enquanto o gesto acontece
    var backProgress by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val layout = screenLayout(maxWidth, maxHeight, fold)
        val parts = remember(vm) {
            Parts(
                onKey = vm::press,
                onClear = vm::clearHistory,
                onHistory = { tab = 0; about = false; panelOpen = true },
                onAbout = { about = true; panelOpen = true },
                onTab = { tab = it },
            )
        }
        when (layout) {
            ScreenLayout.PHONE -> Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 14.dp)) {
                PhoneCalculator(state, parts, history = true)
            }
            ScreenLayout.LANDSCAPE -> LandscapeCalculator(state, parts)
            ScreenLayout.COLUMNS -> ColumnsLayout(state, parts, tab, maxWidth, fold)
            ScreenLayout.STACKED -> StackedLayout(state, parts, maxWidth)
            ScreenLayout.TABLETOP, ScreenLayout.FLIP -> HalfOpenLayout(state, parts, tab, fold!!, flip = layout == ScreenLayout.FLIP)
        }
        // o histórico já está à vista: ao abrir o aparelho, o painel que cobria a tela fechada não tem mais o que fazer
        val alwaysVisible = layout == ScreenLayout.COLUMNS || layout == ScreenLayout.STACKED || layout == ScreenLayout.TABLETOP
        LaunchedEffect(alwaysVisible) { if (alwaysVisible && !about) panelOpen = false }

        // registrado antes do painel, para o voltar das licenças (dentro do painel) ter prioridade
        PredictiveBackHandler(enabled = panelOpen) { events ->
            try {
                events.collect { backProgress = it.progress }
                panelOpen = false
            } catch (e: CancellationException) {
                // gesto cancelado: o painel volta ao normal
                backProgress = 0f
            }
        }
        // ao abrir de novo, o painel começa no tamanho normal
        LaunchedEffect(panelOpen) { if (panelOpen) backProgress = 0f }

        AnimatedVisibility(
            visible = panelOpen,
            enter = slideInVertically { it / 4 } + fadeIn(),
            exit = slideOutVertically { it / 4 } + fadeOut(),
        ) {
            val gesto = Modifier.graphicsLayer {
                val s = 1f - 0.1f * backProgress
                scaleX = s; scaleY = s
                shape = RoundedCornerShape((32 * backProgress).dp)
                clip = backProgress > 0f
            }
            if (about) AboutScreen(onClose = { panelOpen = false }, modifier = gesto)
            else HistoryPanel(
                modifier = gesto,
                state = state,
                tab = tab,
                onTab = parts.onTab,
                onClose = { panelOpen = false },
                onClear = parts.onClear,
            )
        }
    }
}

/** O que as arrumações da tela podem pedir. */
private class Parts(
    val onKey: (Key) -> Unit,
    val onClear: () -> Unit,
    val onHistory: () -> Unit,
    val onAbout: () -> Unit,
    val onTab: (Int) -> Unit,
)

/** Teclado do celular (5×8) ou o da HP-12C ([wide], 10×4). */
@Composable
private fun Keys(state: UiState, onKey: (Key) -> Unit, wide: Boolean, modifier: Modifier, gap: Dp = if (wide) 6.dp else 8.dp) {
    val cs = MaterialTheme.colorScheme
    val colors = dynamicKeyColors(cs, cs.background.luminance() < 0.5f)
    KeyGrid(
        if (wide) 10 else 5, if (wide) 4 else 8, if (wide) LandscapeCells else PortraitCells, gap, modifier,
        bands = if (wide) LandscapeBands else PortraitBands, bandSpace = if (wide) 11.dp else 12.dp, bandColor = colors.fLabel,
    ) { c ->
        HpKey(c.key, state.keyMode, colors, onKey, c.fText)
    }
}

/** A calculadora do celular em pé. [history] mostra o botão do histórico, que sai quando ele já está ao lado. */
@Composable
private fun ColumnScope.PhoneCalculator(state: UiState, parts: Parts, history: Boolean) {
    TopIcons(if (history) parts.onHistory else null, parts.onAbout, Modifier.fillMaxWidth(), spread = true)
    Lcd(state, compact = false, modifier = Modifier.fillMaxWidth().weight(0.27f))
    Spacer(Modifier.height(14.dp))
    Keys(state, parts.onKey, wide = false, modifier = Modifier.fillMaxWidth().weight(0.73f))
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun LandscapeCalculator(state: UiState, parts: Parts) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 12.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth().weight(0.27f), verticalAlignment = Alignment.Top) {
            TopIcons(parts.onHistory, parts.onAbout)
            Lcd(state, compact = true, modifier = Modifier.weight(1f).fillMaxHeight())
        }
        Spacer(Modifier.height(6.dp))
        Keys(state, parts.onKey, wide = true, modifier = Modifier.fillMaxWidth().weight(0.73f))
    }
}

/**
 * Tablet deitado e dobrável aberto. Quando a dobra desce pelo meio, cada lado dela fica com uma parte. Com largura de
 * sobra, histórico e memória têm uma coluna cada; se não, dividem o painel.
 */
@Composable
private fun ColumnsLayout(state: UiState, parts: Parts, tab: Int, width: Dp, fold: Fold?) {
    val split = fold?.takeIf { it.vertical && it.start >= width * 0.35f && it.end <= width * 0.6f }
    val three = split == null && width >= 1000.dp
    Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))) {
        val left = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))
            .padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 10.dp).fillMaxSize()
        Box(if (split != null) Modifier.width(split.start) else Modifier.weight(1f)) {
            if (three) Row(left, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                HistoryCard(state, parts.onClear, Modifier.weight(1f).fillMaxHeight())
                Box(Modifier.weight(0.9f)) { MemoryList(state, PaddingValues()) }
            } else SidePanel(state, tab, parts.onTab, parts.onClear, left)
        }
        if (split != null) Spacer(Modifier.width(split.end - split.start))
        val calc = if (three) (width * 0.375f).coerceIn(400.dp, 560.dp) else (width * 0.5f).coerceIn(340.dp, 480.dp)
        Column(
            (if (split != null) Modifier.weight(1f) else Modifier.width(calc)).fillMaxHeight()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End)).padding(start = 14.dp, end = 14.dp),
        ) { PhoneCalculator(state, parts, history = false) }
    }
}

/** Tablet em pé: as teclas guardam a proporção das do celular e o resto da altura fica para o histórico e a memória. */
@Composable
private fun StackedLayout(state: UiState, parts: Parts, width: Dp) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp)) {
        TopIcons(null, parts.onAbout, Modifier.fillMaxWidth(), spread = true)
        Row(Modifier.fillMaxWidth().weight(0.66f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            HistoryCard(state, parts.onClear, Modifier.weight(1f).fillMaxHeight())
            Box(Modifier.weight(1f)) { MemoryList(state, PaddingValues(), dense = true) }
        }
        Spacer(Modifier.height(20.dp))
        Lcd(state, compact = false, modifier = Modifier.fillMaxWidth().weight(0.34f), maxText = 104.sp)
        Spacer(Modifier.height(14.dp))
        Keys(state, parts.onKey, wide = true, modifier = Modifier.fillMaxWidth().height(width * 0.46f), gap = 8.dp)
        Spacer(Modifier.height(16.dp))
    }
}

/** Meio aberto, apoiado na mesa: o que se lê fica na metade de cima, as teclas na de baixo e nada em cima da dobra. */
@Composable
private fun HalfOpenLayout(state: UiState, parts: Parts, tab: Int, fold: Fold, flip: Boolean) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal = if (flip) 14.dp else 18.dp)) {
        val top = Modifier.fillMaxWidth().height(fold.start).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)).padding(bottom = 14.dp)
        if (flip) BoxWithConstraints(top) {
            val room = maxHeight >= 400.dp
            Column {
                TopIcons(parts.onHistory, parts.onAbout, Modifier.fillMaxWidth(), spread = true)
                Lcd(state, compact = false, modifier = Modifier.fillMaxWidth().weight(1f))
                if (room) { Spacer(Modifier.height(8.dp)); Block(stringResource(R.string.pilha), state.stack, dense = true) }
            }
        } else Row(top, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            SidePanel(state, tab, parts.onTab, parts.onClear, Modifier.weight(1f).fillMaxHeight().padding(top = 10.dp), dense = true)
            Column(Modifier.weight(1f)) {
                TopIcons(null, parts.onAbout, Modifier.fillMaxWidth(), spread = true)
                Lcd(state, compact = false, modifier = Modifier.fillMaxWidth().weight(1f))
            }
        }
        Spacer(Modifier.height(fold.end - fold.start))
        Keys(
            state, parts.onKey, wide = !flip, gap = if (flip) 6.dp else 8.dp,
            modifier = Modifier.fillMaxWidth().weight(1f).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .padding(top = 14.dp, bottom = 12.dp),
        )
    }
}

/** Histórico à esquerda e Sobre à direita (no retrato); na paisagem ficam lado a lado, antes do visor. Sem [onHistory], só o Sobre. */
@Composable
private fun TopIcons(onHistory: (() -> Unit)?, onAbout: () -> Unit, modifier: Modifier = Modifier, spread: Boolean = false) {
    Row(
        modifier.height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (onHistory != null) SmallIconButton(R.drawable.ic_history, stringResource(R.string.historico), onHistory)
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
private fun Lcd(state: UiState, compact: Boolean, modifier: Modifier, maxText: TextUnit = 76.sp) {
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
                autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = maxText, stepSize = 1.sp),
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
private fun SmallLabel(text: String, size: TextUnit, width: Dp, color: Color, bold: Boolean) {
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
