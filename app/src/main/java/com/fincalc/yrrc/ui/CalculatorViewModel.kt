// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.ui

import android.app.Application
import android.content.res.Resources
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fincalc.yrrc.R
import com.fincalc.yrrc.data.Storage
import com.fincalc.yrrc.engine.DisplayState
import com.fincalc.yrrc.engine.RpnEngine
import com.fincalc.yrrc.engine.HistoryEntry
import com.fincalc.yrrc.engine.Key
import com.fincalc.yrrc.engine.NumberFormat
import com.fincalc.yrrc.engine.Step
import com.fincalc.yrrc.engine.Words
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.yield
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.launch
import java.text.DecimalFormatSymbols

/** Linha de nome e valor para o painel Pilha & Memória. */
data class InfoRow(val label: String, val value: String)

/** Modo do teclado: destaca os rótulos de f ou de g quando o prefixo está ativo. */
enum class KeyMode { NONE, F, G }

data class UiState(
    val display: DisplayState,
    val keyMode: KeyMode,
    val decimalsLabel: String,
    val stack: List<InfoRow>,
    val financial: List<InfoRow>,
    val registers: List<InfoRow>,
    val cashFlowCount: String,
    val history: List<HistoryEntry>,
    val loaded: Boolean,
    /** Programa rodando: o visor mostra "running", como na HP-12C (manual p.70). */
    val running: Boolean = false,
)

class CalculatorViewModel(app: Application) : AndroidViewModel(app) {
    private val engine = RpnEngine()
    private val storage = Storage(app)
    private val history = ArrayList<HistoryEntry>()
    private var loaded = false
    private var runJob: Job? = null
    private var paused = false

    private val _state = MutableStateFlow(buildState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val saves = Channel<Unit>(Channel.CONFLATED)

    init {
        engine.onHistory = { expr, result ->
            history.add(0, HistoryEntry(expr, result))
            if (history.size > MAX_HISTORY) history.subList(MAX_HISTORY, history.size).clear()
        }
        viewModelScope.launch {
            val (snap, hist) = storage.load()
            engine.restore(snap)
            history.clear(); history.addAll(hist.take(MAX_HISTORY))
            loaded = true
            publish()
        }
        viewModelScope.launch {
            saves.consumeAsFlow().collect { storage.save(engine.snapshot(), history.toList()) }
        }
    }

    /** Números e palavras do histórico no idioma do aparelho. As linhas já gravadas ficam como estavam. */
    fun useLocale(res: Resources) {
        NumberFormat.decimal = DecimalFormatSymbols.getInstance(res.configuration.locales[0]).decimalSeparator
        engine.words = Words(
            interest = res.getString(R.string.hist_juros), principal = res.getString(R.string.hist_amortizacao),
            days = res.getString(R.string.hist_dias), coupon = res.getString(R.string.hist_cupom),
            yieldRate = res.getString(R.string.hist_rendimento), price = res.getString(R.string.hist_preco),
            year = res.getString(R.string.hist_ano), factorial = res.getString(R.string.hist_fatorial),
        )
        publish()
    }

    fun press(key: Key) {
        if (!loaded) return
        // qualquer tecla para o programa em execução ou em pausa (manual p.100, p.105)
        if (runJob?.isActive == true) {
            runJob?.cancel()
            runJob = null
            paused = false
            publish()
            saves.trySend(Unit)
            return
        }
        engine.press(key)
        if (engine.consumeRunRequest()) startRun()
        publish()
        saves.trySend(Unit)
    }

    /** Roda o programa linha a linha sem travar a tela; PSE espera cerca de 1 segundo (p.100). */
    private fun startRun() {
        runJob = viewModelScope.launch {
            var count = 0
            while (isActive) {
                when (engine.step()) {
                    Step.HALT -> break
                    Step.PAUSE -> {
                        paused = true; publish()
                        delay(1000)
                        paused = false; publish()
                    }
                    Step.CONTINUE -> if (++count % 50 == 0) yield()
                }
            }
            runJob = null
            paused = false
            publish()
            saves.trySend(Unit)
        }
    }

    fun clearHistory() {
        history.clear()
        publish()
        saves.trySend(Unit)
    }

    private fun publish() { _state.value = buildState() }

    private fun buildState(): UiState {
        val f = { v: Double -> engine.fmt(v) }
        val d = engine.display()
        val running = runJob?.isActive == true && !paused
        val mode = when {
            d.f -> KeyMode.F
            d.g -> KeyMode.G
            else -> KeyMode.NONE
        }
        // registradores convertidos em linhas de programa não existem mais (manual p.96–97)
        val free = engine.availableRegs
        val regs = (0 until 20).map { k ->
            InfoRow(if (k < 10) "R$k" else "R.${k - 10}", if (k < free) f(engine.regs[k]) else "—")
        }
        return UiState(
            display = if (running) d.copy(text = "running") else d,
            keyMode = mode,
            decimalsLabel = if (engine.sci) "SCI ${engine.decimals}" else "FIX ${engine.decimals}",
            stack = listOf(
                InfoRow("T", f(engine.t)), InfoRow("Z", f(engine.z)), InfoRow("Y", f(engine.y)),
                InfoRow("X", f(engine.xValue)), InfoRow("LSTx", f(engine.lastX)),
            ),
            financial = listOf(
                InfoRow("n", f(engine.n)), InfoRow("i", f(engine.i)), InfoRow("PV", f(engine.pv)),
                InfoRow("PMT", f(engine.pmt)), InfoRow("FV", f(engine.fv)),
            ),
            registers = regs,
            cashFlowCount = engine.n.toLong().toString(),
            history = history.toList(),
            loaded = loaded,
            running = running,
        )
    }

    companion object { const val MAX_HISTORY = 300 }
}
