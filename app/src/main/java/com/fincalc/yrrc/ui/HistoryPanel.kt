// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.fincalc.yrrc.R

/**
 * Painel de Histórico e de Pilha & Memória por cima da calculadora, com uma barra flutuante em pílula
 * no estilo One UI.
 */
@Composable
fun HistoryPanel(state: UiState, tab: Int, onTab: (Int) -> Unit, onClose: () -> Unit, onClear: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    var askClear by remember { mutableStateOf(false) }
    if (askClear) {
        ConfirmDialog(
            title = stringResource(R.string.limpar_historico_pergunta),
            text = pluralStringResource(R.plurals.limpar_historico_aviso, state.history.size, state.history.size),
            confirm = stringResource(R.string.limpar),
            onConfirm = { askClear = false; onClear() },
            onDismiss = { askClear = false },
        )
    }
    Box(
        modifier
            .fillMaxSize()
            .background(cs.background)
            .clickable(enabled = false) {},
    ) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(if (tab == 0) R.string.historico else R.string.pilha_e_memoria_titulo),
                    fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface,
                    modifier = Modifier.weight(1f).padding(vertical = 18.dp),
                )
                if (tab == 0 && state.history.isNotEmpty()) {
                    val limparHistorico = stringResource(R.string.limpar_historico)
                    Text(
                        stringResource(R.string.limpar),
                        fontSize = 15.sp, fontWeight = FontWeight.Medium, color = cs.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { askClear = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .semantics { contentDescription = limparHistorico },
                    )
                }
                val fechar = stringResource(R.string.fechar)
                Box(
                    Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClose).semantics { contentDescription = fechar },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(27.dp))
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                if (tab == 0) HistoryList(state) else MemoryList(state)
                FloatingBar(
                    tab = tab,
                    onTab = onTab,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
                )
            }
        }
    }
}

/** Barra flutuante em pílula, como a do Relógio da One UI: item ativo com fundo cinza arredondado. Cada item leva o ícone e o nome. */
@Composable
private fun FloatingBar(tab: Int, onTab: (Int) -> Unit, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val dark = cs.background.luminance() < 0.5f
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (dark) Color(0xFF2A2A2A) else Color.White,
        shadowElevation = 6.dp,
        tonalElevation = 0.dp,
    ) {
        Row(Modifier.padding(7.dp).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            BarItem(R.drawable.ic_history, stringResource(R.string.historico), selected = tab == 0) { onTab(0) }
            BarItem(R.drawable.ic_stack, stringResource(R.string.pilha_e_memoria), selected = tab == 1) { onTab(1) }
        }
    }
}

/** Linha na proporção da letra: a altura fixa do Material sobra no rótulo e tira o ícone do centro. */
private val RotuloDaBarra = TextStyle(
    lineHeight = 1.3.em,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

@Composable
private fun BarItem(icon: Int, label: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(cs.onSurface.copy(alpha = if (selected) 0.08f else 0f), label = "fundoDoItem")
    val cor = if (selected) cs.onSurface else cs.onSurfaceVariant
    Column(
        Modifier
            .width(116.dp)
            .height(55.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(bg)
            .selectable(selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = cor, modifier = Modifier.size(27.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            label, fontSize = 11.5.sp, color = cor, maxLines = 1, style = LocalTextStyle.current.merge(RotuloDaBarra),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun HistoryList(state: UiState) {
    val cs = MaterialTheme.colorScheme
    if (state.history.isEmpty()) {
        Text(
            stringResource(R.string.historico_vazio), color = cs.onSurfaceVariant, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
        )
        return
    }
    val estado = rememberLazyListState()
    ComDegrade(estado, alturaDaBase = 120.dp, reversa = true) {
        LazyColumn(
            Modifier.fillMaxSize(), estado,
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            reverseLayout = true,
        ) {
            items(state.history) { h ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                    Text(h.expression, fontSize = 16.sp, color = cs.onSurface, textAlign = TextAlign.End)
                    Text("= ${h.result}", fontSize = 24.sp, color = cs.primary, textAlign = TextAlign.End)
                }
            }
        }
    }
}

@Composable
private fun MemoryList(state: UiState) {
    val estado = rememberLazyListState()
    ComDegrade(estado, alturaDaBase = 120.dp) {
        LazyColumn(
            Modifier.fillMaxSize(), estado,
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Block(stringResource(R.string.pilha), state.stack) }
            item { Block(stringResource(R.string.financeiro), state.financial + InfoRow(stringResource(R.string.fluxos_de_caixa), state.cashFlowCount)) }
            item { Block(stringResource(R.string.registradores), state.registers, twoColumns = true) }
        }
    }
}

@Composable
private fun Block(title: String, rows: List<InfoRow>, twoColumns: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val dark = cs.background.luminance() < 0.5f
    Column {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.primary, modifier = Modifier.padding(start = 12.dp, bottom = 6.dp))
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = if (dark) Color(0xFF1C1C1C) else Color.White,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(vertical = 6.dp)) {
                if (twoColumns) {
                    val half = (rows.size + 1) / 2
                    for (idx in 0 until half) {
                        Row(Modifier.fillMaxWidth()) {
                            ValueLine(rows[idx], Modifier.weight(1f))
                            rows.getOrNull(idx + half)?.let { ValueLine(it, Modifier.weight(1f)) } ?: Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    rows.forEachIndexed { idx, r ->
                        ValueLine(r, Modifier.fillMaxWidth())
                        if (idx < rows.size - 1) HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = cs.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ValueLine(r: InfoRow, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(r.label, fontSize = 14.sp, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(r.value, fontSize = 15.sp, color = cs.onSurface)
    }
}

/** Diálogo de confirmação no estilo One UI: cartão arredondado e dois botões de texto lado a lado. */
@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(26.dp), color = cs.surfaceContainerHigh, tonalElevation = 0.dp) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp)) {
                Text(title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                Spacer(Modifier.height(10.dp))
                Text(text, fontSize = 15.sp, lineHeight = 21.sp, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DialogButton(stringResource(R.string.cancelar), cs.primary, Modifier.weight(1f), onDismiss)
                    DialogButton(confirm, cs.error, Modifier.weight(1f), onConfirm)
                }
            }
        }
    }
}

@Composable
private fun DialogButton(label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(48.dp).clip(RoundedCornerShape(50)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = color)
    }
}
