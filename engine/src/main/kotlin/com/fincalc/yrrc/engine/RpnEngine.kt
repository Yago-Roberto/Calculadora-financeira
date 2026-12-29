// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/** Prefixo à espera da próxima tecla. */
enum class Prefix { NONE, F, G, STO, RCL, STO_ADD, STO_SUB, STO_MUL, STO_DIV, STO_DOT, RCL_DOT, RCL_G, F_DOT, GTO, GTO2 }

/** Resultado de executar uma linha do programa. */
enum class Step { CONTINUE, PAUSE, HALT }

/** Palavras que aparecem no histórico; o app passa as do idioma do aparelho. */
data class Words(
    val interest: String = "juros", val principal: String = "amort.", val days: String = "dias",
    val coupon: String = "cupom", val yieldRate: String = "rend.", val price: String = "preço",
    val year: String = "ano", val factorial: String = "fat",
)

/** O que o visor mostra num momento, pronto para desenhar. */
data class DisplayState(
    val text: String,
    val f: Boolean,
    val g: Boolean,
    val sto: Boolean,
    val rcl: Boolean,
    val begin: Boolean,
    val dmy: Boolean,
    val compound: Boolean,
    val error: Boolean,
    val entering: Boolean,
    val prgm: Boolean = false,
)

/**
 * Motor RPN da HP-12C, sem nenhuma dependência do Android.
 * Pilha X, Y, Z, T; 20 registradores (R0–R9 e R.0–R.9); registradores financeiros;
 * fluxo de caixa em R0..Rn com contagem Nj; estatística em R1..R6, como a calculadora real.
 */
class RpnEngine(snapshot: EngineSnapshot = EngineSnapshot()) {

    // pilha
    var x = 0.0; private set
    var y = 0.0; private set
    var z = 0.0; private set
    var t = 0.0; private set
    var lastX = 0.0; private set

    val regs = DoubleArray(20)
    val nj = IntArray(20) { 1 }

    var n = 0.0; private set
    var i = 0.0; private set
    var pv = 0.0; private set
    var pmt = 0.0; private set
    var fv = 0.0; private set

    var decimals = 2; private set
    var sci = false; private set
    var begin = false; private set
    var dmy = true; private set
    var compound = false; private set

    var prefix = Prefix.NONE; private set
    var error: Int? = null; private set

    private var stackLift = true
    private var entering = false
    private var mantissa = ""
    private var exponent: String? = null
    private var expNeg = false
    private var finLast = false
    private var override: String? = null

    // programação: cada linha guarda as teclas de uma instrução completa
    val program = mutableListOf<List<Key>>()
    /** Linha atual do programa (0 = topo). */
    var pc = 0; private set
    var prgmMode = false; private set
    private val recording = mutableListOf<Key>()
    private var runRequested = false
    private var gtoFirst = 0

    /** Recebe cada linha nova do histórico. */
    var onHistory: ((String, String) -> Unit)? = null
    var words = Words()

    init { restore(snapshot) }

    fun restore(s: EngineSnapshot) {
        x = s.stack.getOrElse(0) { 0.0 }; y = s.stack.getOrElse(1) { 0.0 }
        z = s.stack.getOrElse(2) { 0.0 }; t = s.stack.getOrElse(3) { 0.0 }
        lastX = s.lastX
        for (k in 0 until 20) { regs[k] = s.regs.getOrElse(k) { 0.0 }; nj[k] = s.nj.getOrElse(k) { 1 } }
        n = s.n; i = s.i; pv = s.pv; pmt = s.pmt; fv = s.fv
        decimals = s.decimals; sci = s.sci; begin = s.begin; dmy = s.dmy; compound = s.compound
        stackLift = s.stackLift
        program.clear()
        s.program.forEach { line -> runCatching { line.map { Key.valueOf(it) } }.getOrNull()?.let { program.add(it) } }
        if (program.size < 8 || (program.size - 8) % 7 != 0 || program.size > 99) {
            while (program.size < 8 || (program.size - 8) % 7 != 0) program.add(GTO00)
            while (program.size > 99) program.removeAt(program.size - 1)
        }
        pc = s.pc.coerceIn(0, program.size)
        prgmMode = false; recording.clear(); runRequested = false
        entering = false; prefix = Prefix.NONE; error = null; override = null; finLast = false
    }

    /** Fotografia do estado. Não interrompe um número em digitação. */
    fun snapshot(): EngineSnapshot {
        val cx = if (entering) runCatching { check(parseEntry()) }.getOrDefault(x) else x
        return EngineSnapshot(listOf(cx, y, z, t), lastX, regs.toList(), nj.toList(), n, i, pv, pmt, fv,
            decimals, sci, begin, dmy, compound, stackLift,
            program.map { line -> line.map { it.name } }, pc)
    }

    // ---------------------------------------------------------------- visor

    fun fmt(v: Double): String = NumberFormat.format(v, decimals, sci)

    fun display(): DisplayState {
        val text = when {
            error != null -> "Error ${error}"
            prgmMode -> lineText(pc)
            override != null -> override!!
            entering -> NumberFormat.entry(mantissa, exponent, expNeg)
            else -> fmt(x)
        }
        return DisplayState(
            text = text,
            f = if (prgmMode) recording.lastOrNull() == Key.F else prefix == Prefix.F || prefix == Prefix.F_DOT,
            g = if (prgmMode) recording.lastOrNull() == Key.G else prefix == Prefix.G || prefix == Prefix.RCL_G || prefix == Prefix.GTO || prefix == Prefix.GTO2,
            sto = prefix in setOf(Prefix.STO, Prefix.STO_ADD, Prefix.STO_SUB, Prefix.STO_MUL, Prefix.STO_DIV, Prefix.STO_DOT),
            rcl = prefix == Prefix.RCL || prefix == Prefix.RCL_DOT || prefix == Prefix.RCL_G,
            begin = begin, dmy = dmy, compound = compound,
            error = error != null, entering = entering, prgm = prgmMode,
        )
    }

    /** Valor de X já com a entrada em andamento. */
    val xValue: Double get() = if (entering) parseEntry() else x

    // ---------------------------------------------------------------- pilha

    private fun lift() { t = z; z = y; y = x }
    private fun drop() { y = z; z = t }

    private fun push(v: Double) {
        if (stackLift) lift()
        x = v
        stackLift = true
    }

    private fun parseEntry(): Double {
        var m = mantissa
        if (m.isEmpty() || m == "-") m = "0"
        if (m.endsWith(".")) m += "0"
        var v = m.toDouble()
        val e = exponent
        if (e != null && e.isNotEmpty()) v *= 10.0.pow((if (expNeg) -1 else 1) * e.toInt())
        return v
    }

    private fun commitEntry() {
        if (!entering) return
        x = check(parseEntry())
        entering = false
        exponent = null
        expNeg = false
    }

    /**
     * Todo resultado passa por aqui: dentro da faixa da HP-12C e com os 10 algarismos que ela guarda. Sem isso,
     * o resto da conta em binário aparece (0,29 × 100 daria 28,999999999999996, e INTG mostraria 28).
     */
    private fun check(v: Double, digits: Int = 10): Double {
        if (v.isNaN()) throw CalcError(0)
        if (v > NumberFormat.MAX) return NumberFormat.MAX
        if (v < -NumberFormat.MAX) return -NumberFormat.MAX
        if (abs(v) < 1e-99) return 0.0
        return NumberFormat.significant(v, digits)
    }

    // ---------------------------------------------------------------- teclas

    fun press(key: Key) {
        override = null
        if (error != null) { error = null; return }
        try {
            if (prgmMode) programKey(key) else dispatch(key)
        } catch (e: CalcError) {
            recording.clear()
            entering = false
            prefix = Prefix.NONE
            error = e.code
        }
    }

    private fun dispatch(key: Key) {
        when (prefix) {
            Prefix.F -> { prefix = Prefix.NONE; fKey(key); return }
            Prefix.G -> { prefix = Prefix.NONE; gKey(key); return }
            Prefix.STO, Prefix.STO_ADD, Prefix.STO_SUB, Prefix.STO_MUL, Prefix.STO_DIV, Prefix.STO_DOT -> { stoKey(key); return }
            Prefix.RCL, Prefix.RCL_DOT, Prefix.RCL_G -> { rclKey(key); return }
            Prefix.GTO -> {
                val d = key.digit
                if (d == null) { prefix = Prefix.NONE; return }
                gtoFirst = d; prefix = Prefix.GTO2; return
            }
            Prefix.GTO2 -> {
                prefix = Prefix.NONE
                val d = key.digit ?: return
                val line = gtoFirst * 10 + d
                if (line > program.size) throw CalcError(4)
                pc = line
                return
            }
            Prefix.F_DOT -> {
                prefix = Prefix.NONE
                key.digit?.let { decimals = it; sci = true; commitEntry(); stackLift = true }
                return
            }
            Prefix.NONE -> {}
        }
        when (key) {
            Key.F -> { prefix = Prefix.F; return }
            Key.G -> { prefix = Prefix.G; return }
            Key.STO -> { commitEntry(); prefix = Prefix.STO; return }
            Key.RCL -> { commitEntry(); prefix = Prefix.RCL; return }
            else -> {}
        }
        val fin = key in FIN_KEYS
        if (!fin) finLast = false
        key.digit?.let { digit(it); return }
        when (key) {
            Key.DOT -> dot()
            Key.EEX -> eex()
            Key.CHS -> chs()
            Key.BACKSPACE -> backspace()
            Key.ENTER -> { commitEntry(); lift(); stackLift = false }
            Key.CLX -> { entering = false; exponent = null; x = 0.0; stackLift = false }
            Key.ADD -> binary("+") { a, b -> a + b }
            Key.SUB -> binary("−") { a, b -> a - b }
            Key.MUL -> binary("×") { a, b -> a * b }
            Key.DIV -> binary("÷") { a, b -> if (b == 0.0) throw CalcError(0) else a / b }
            Key.YX -> binary("^") { a, b -> power(a, b) }
            Key.INV -> unary("1/") { v -> if (v == 0.0) throw CalcError(0) else 1 / v }
            Key.PCT -> percent("%") { a, b -> a * b / 100 }
            Key.DELTA_PCT -> percent("Δ%") { a, b -> if (a == 0.0) throw CalcError(0) else (b - a) / a * 100 }
            Key.PCT_T -> percent("%T") { a, b -> if (a == 0.0) throw CalcError(0) else b / a * 100 }
            Key.RDN -> { commitEntry(); val ox = x; x = y; y = z; z = t; t = ox; stackLift = true }
            Key.SWAP -> { commitEntry(); val ox = x; x = y; y = ox; stackLift = true }
            Key.SIGMA_PLUS -> sigma(+1)
            // SST não encerra a digitação: as linhas 2 e 5 seguidas formam 25 (p.99)
            Key.SST -> singleStep()
            Key.RS -> { commitEntry(); runRequested = true }
            Key.N, Key.I, Key.PV, Key.PMT, Key.FV -> finKey(key)
            else -> {}
        }
    }

    // ---------------------------------------------------------------- entrada

    private fun startEntry() {
        if (stackLift) lift()
        entering = true
        mantissa = ""
        exponent = null
        expNeg = false
        stackLift = true
    }

    private fun digitCount() = mantissa.count { it.isDigit() }

    private fun digit(d: Int) {
        if (!entering) startEntry()
        val e = exponent
        if (e != null) {
            exponent = (e + d).takeLast(2)
            return
        }
        if (digitCount() >= 10) return
        mantissa = if (mantissa == "0") "$d" else if (mantissa == "-0") "-$d" else mantissa + d
    }

    private fun dot() {
        if (!entering) startEntry()
        if (exponent != null || mantissa.contains('.')) return
        mantissa = if (mantissa.isEmpty() || mantissa == "-") mantissa + "0." else "$mantissa."
    }

    private fun eex() {
        if (!entering) { startEntry(); mantissa = "1" }
        if (exponent == null) {
            if (mantissa.isEmpty() || mantissa == "-") mantissa += "1"
            exponent = ""
        }
    }

    private fun chs() {
        if (entering) {
            if (exponent != null) expNeg = !expNeg
            else mantissa = if (mantissa.startsWith("-")) mantissa.drop(1) else "-$mantissa"
            return
        }
        x = -x
    }

    private fun backspace() {
        if (!entering) { x = 0.0; stackLift = false; return }
        val e = exponent
        when {
            e != null && e.isNotEmpty() -> exponent = e.dropLast(1)
            e != null -> { exponent = null; expNeg = false }
            else -> mantissa = mantissa.dropLast(1)
        }
        if (exponent == null && (mantissa.isEmpty() || mantissa == "-")) {
            entering = false; x = 0.0; stackLift = false
        }
    }

    // ---------------------------------------------------------------- aritmética

    private fun power(a: Double, b: Double): Double {
        if (a == 0.0 && b <= 0) throw CalcError(0)
        if (a < 0 && b != floor(b)) throw CalcError(0)
        return a.pow(b)
    }

    private fun binary(sym: String, f: (Double, Double) -> Double) {
        commitEntry()
        val a = y; val b = x
        val r = check(f(a, b))
        lastX = x
        x = r
        drop()
        stackLift = true
        history("${fmt(a)} $sym ${fmt(b)}", r)
    }

    private fun unary(label: String, f: (Double) -> Double) {
        commitEntry()
        val a = x
        val r = check(f(a))
        lastX = a
        x = r
        stackLift = true
        history(if (label.endsWith("/")) "$label${fmt(a)}" else "$label(${fmt(a)})", r)
    }

    private fun percent(label: String, f: (Double, Double) -> Double) {
        commitEntry()
        val a = y; val b = x
        val r = check(f(a, b))
        lastX = b
        x = r
        stackLift = true
        history("$label  ${fmt(a)}; ${fmt(b)}", r)
    }

    private fun history(expr: String, result: Double) {
        onHistory?.invoke(expr, fmt(result))
    }

    private fun historyText(expr: String, result: String) {
        onHistory?.invoke(expr, result)
    }

    // ---------------------------------------------------------------- registradores

    private fun regIndex(key: Key, dot: Boolean): Int? = key.digit?.let { if (dot) it + 10 else it }

    private fun stoKey(key: Key) {
        val p = prefix
        when (key) {
            Key.DOT -> {
                if (p == Prefix.STO) { prefix = Prefix.STO_DOT; return }
                if (p != Prefix.STO_DOT) { prefix = Prefix.NONE; throw CalcError(4) }  // aritmética em R.0–R.9 (p.187)
            }
            Key.ADD -> if (p == Prefix.STO) { prefix = Prefix.STO_ADD; return }
            Key.SUB -> if (p == Prefix.STO) { prefix = Prefix.STO_SUB; return }
            Key.MUL -> if (p == Prefix.STO) { prefix = Prefix.STO_MUL; return }
            Key.DIV -> if (p == Prefix.STO) { prefix = Prefix.STO_DIV; return }
            Key.EEX -> if (p == Prefix.STO) { prefix = Prefix.NONE; compound = !compound; return }
            Key.N, Key.I, Key.PV, Key.PMT, Key.FV -> if (p == Prefix.STO) {
                prefix = Prefix.NONE; setFin(key, x); stackLift = false; return
            }
            else -> {}
        }
        val dotMode = p == Prefix.STO_DOT
        val idx = regIndex(key, dotMode)
        prefix = Prefix.NONE
        if (idx == null) return
        // aritmética só em R0–R4 (p.187); registrador convertido em linhas dá Error 6 (p.188)
        if (p != Prefix.STO && p != Prefix.STO_DOT && idx > 4) throw CalcError(4)
        if (idx >= availableRegs) throw CalcError(6)
        finLast = false
        regs[idx] = check(when (p) {
            Prefix.STO_ADD -> regs[idx] + x
            Prefix.STO_SUB -> regs[idx] - x
            Prefix.STO_MUL -> regs[idx] * x
            Prefix.STO_DIV -> if (x == 0.0) throw CalcError(0) else regs[idx] / x
            else -> x
        })
        stackLift = true
    }

    private fun rclKey(key: Key) {
        val p = prefix
        if (p == Prefix.RCL && key == Key.DOT) { prefix = Prefix.RCL_DOT; return }
        if (p == Prefix.RCL && key == Key.G) { prefix = Prefix.RCL_G; return }
        prefix = Prefix.NONE
        finLast = false
        if (p == Prefix.RCL_G) {
            when (key) {
                Key.PV -> push(check(regs[0]))
                Key.PMT -> { val k = n.toInt().coerceIn(0, 19); push(check(regs[k])); if (n >= 1) n -= 1 }
                Key.FV -> push(nj[n.toInt().coerceIn(0, 19)].toDouble())
                else -> {}
            }
            return
        }
        when (key) {
            Key.N -> push(n); Key.I -> push(i); Key.PV -> push(pv); Key.PMT -> push(pmt); Key.FV -> push(fv)
            else -> regIndex(key, p == Prefix.RCL_DOT)?.let {
                if (it >= availableRegs) throw CalcError(6)
                push(check(regs[it]))
            }
        }
    }

    // ---------------------------------------------------------------- financeiro

    private fun setFin(key: Key, v: Double) {
        when (key) {
            Key.N -> n = v; Key.I -> i = v; Key.PV -> pv = v; Key.PMT -> pmt = v; Key.FV -> fv = v
            else -> {}
        }
    }

    private fun finKey(key: Key) {
        commitEntry()
        if (!finLast) {
            // como na HP-12C: guardar em n, i, PV, PMT ou FV desliga a elevação da pilha
            setFin(key, x)
            stackLift = false
            finLast = true
            return
        }
        val r = check(when (key) {
            Key.N -> Finance.roundN(Finance.solveNExact(i, pv, pmt, fv, begin))
            Key.I -> Finance.solveI(n, pv, pmt, fv, begin, compound)
            Key.PV -> Finance.solvePV(n, i, pmt, fv, begin, compound)
            Key.PMT -> Finance.solvePMT(n, i, pv, fv, begin, compound)
            Key.FV -> Finance.solveFV(n, i, pv, pmt, begin, compound)
            else -> 0.0
        })
        setFin(key, r)
        // o resultado substitui X, sem elevar a pilha (manual p.180)
        x = r
        stackLift = true
        finLast = true
        history("${key.main} (n=${fmt(n)}; i=${fmt(i)}; PV=${fmt(pv)}; PMT=${fmt(pmt)}; FV=${fmt(fv)})", r)
    }

    private fun fKey(key: Key) {
        finLast = false
        key.digit?.let { decimals = it; sci = false; commitEntry(); stackLift = true; return }
        when (key) {
            Key.DOT -> prefix = Prefix.F_DOT
            Key.F -> prefix = Prefix.F
            Key.G -> prefix = Prefix.G
            Key.RS -> { commitEntry(); prgmMode = true; recording.clear() }
            Key.RDN -> { commitEntry(); pc = 0 }
            Key.N -> amort()
            Key.I -> simpleInterest()
            Key.PV -> {
                commitEntry()
                val r = check(Finance.npv(i, cashFlows(), cashCounts()))
                pv = r; x = r; stackLift = true  // substitui X, sem elevar a pilha (p.180)
                history("NPV (i=${fmt(i)})", r)
            }
            Key.FV -> {
                commitEntry()
                val r = check(Finance.irr(cashFlows(), cashCounts()))
                i = r; x = r; stackLift = true  // substitui X, sem elevar a pilha (p.180)
                history("IRR", r)
            }
            Key.PMT -> { commitEntry(); lastX = x; x = check(NumberFormat.roundToDisplay(x, decimals, sci)); stackLift = true }
            Key.YX -> bondPrice()
            Key.INV -> bondYield()
            Key.PCT_T -> depreciation(Finance.DepMethod.SL)
            Key.DELTA_PCT -> depreciation(Finance.DepMethod.SOYD)
            Key.PCT -> depreciation(Finance.DepMethod.DB)
            Key.CLX -> clearRegisters()
            Key.SWAP -> { commitEntry(); n = 0.0; i = 0.0; pv = 0.0; pmt = 0.0; fv = 0.0 }
            Key.SST -> {
                entering = false
                for (k in 1..6) regs[k] = 0.0
                x = 0.0; y = 0.0; z = 0.0; t = 0.0
                stackLift = true
            }
            Key.ENTER -> {
                commitEntry()
                // PREFIX: mostra os 10 dígitos da mantissa de X
                val a = abs(x)
                override = if (a == 0.0) "0000000000" else {
                    val e = floor(kotlin.math.log10(a)).toInt()
                    java.math.BigDecimal(a.toString()).movePointLeft(e).movePointRight(9)
                        .setScale(0, java.math.RoundingMode.HALF_UP).toPlainString().take(10).padEnd(10, '0')
                }
            }
            else -> {}
        }
    }

    private fun gKey(key: Key) {
        // 12×, 12÷, BEG e END não interrompem a sequência de teclas financeiras (manual p.108–109)
        if (key != Key.N && key != Key.I && key != Key.D7 && key != Key.D8) finLast = false
        when (key) {
            Key.N -> { commitEntry(); lastX = x; x = check(x * 12); n = x; stackLift = true }
            Key.I -> { commitEntry(); lastX = x; x = check(x / 12); i = x; stackLift = true }
            Key.PV -> { commitEntry(); regs[0] = x; n = 0.0; nj[0] = 1; stackLift = true }
            Key.PMT -> {
                commitEntry()
                if (n < 0 || n >= 19) throw CalcError(6)
                val k = floor(n).toInt() + 1
                if (k >= availableRegs) throw CalcError(6)
                n = k.toDouble(); regs[k] = x; nj[k] = 1; stackLift = true
            }
            Key.FV -> {
                commitEntry()
                if (x != floor(x) || x < 0 || x > 99) throw CalcError(6)
                nj[floor(n).toInt().coerceIn(0, 19)] = x.toInt(); stackLift = true
            }
            Key.CHS -> dateAdd()
            Key.D7 -> begin = true
            Key.D8 -> begin = false
            Key.D9 -> override = "P-%02d r-%02d".format(Locale.ROOT, allocatedLines, availableRegs)
            Key.RDN -> prefix = Prefix.GTO
            // g BST no modo de execução: volta uma linha e mostra, sem executar (p.100)
            Key.SST -> { commitEntry(); if (pc > 0) pc--; override = lineText(pc) }
            Key.RS, Key.SWAP, Key.CLX -> commitEntry()
            Key.YX -> unary("√") { v -> if (v < 0) throw CalcError(0) else sqrt(v) }
            Key.INV -> unary("e^") { v -> exp(v) }
            Key.PCT_T -> unary("LN") { v -> if (v <= 0) throw CalcError(0) else ln(v) }
            Key.DELTA_PCT -> unary("FRAC") { v -> v - truncate(v) }
            Key.PCT -> unary("INTG") { v -> truncate(v) }
            Key.EEX -> deltaDays()
            Key.D4 -> { commitEntry(); dmy = true }
            Key.D5 -> { commitEntry(); dmy = false }
            Key.D6 -> weightedMean()
            Key.MUL -> unary("sq") { v -> v * v }
            Key.D3 -> unary(words.factorial) { v -> Finance.factorial(v) }
            Key.D2 -> estimate(yFromX = true)
            Key.D1 -> estimate(yFromX = false)
            Key.D0 -> mean()
            Key.DOT -> stdDev()
            Key.SIGMA_PLUS -> sigma(-1)
            Key.ENTER -> { commitEntry(); push(lastX) }
            Key.F -> prefix = Prefix.F
            Key.G -> prefix = Prefix.G
            else -> {}
        }
    }

    private fun truncate(v: Double) = if (v < 0) -floor(-v) else floor(v)

    private fun cashFlows(): List<Double> = (0..floor(n).toInt().coerceIn(0, 19)).map { regs[it] }
    private fun cashCounts(): List<Int> = (0..floor(n).toInt().coerceIn(0, 19)).map { nj[it] }

    private fun amort() {
        commitEntry()
        val p = x
        if (p <= 0 || p != floor(p) || p > Finance.MAX_PERIODS || i <= -100) throw CalcError(5)
        val rate = i / 100
        // como na HP-12C: PV e PMT são arredondados pelo número de casas do visor antes de amortizar
        pv = roundDisp(pv)
        pmt = roundDisp(pmt)
        var totalInt = 0.0
        var totalPrin = 0.0
        var bal = pv
        repeat(p.toInt()) { k ->
            val interest = if (begin && k == 0 && n <= 0.0) 0.0 else roundDisp(check(-bal * rate))
            val principal = pmt - interest
            totalInt += interest
            totalPrin += principal
            bal = check(bal + principal)
        }
        pv = check(bal)
        n += p
        lastX = p
        // X = juros, Y = amortização, Z = número de pagamentos, T = Y anterior (p.180)
        t = y
        z = p
        y = check(totalPrin)
        x = check(totalInt)
        stackLift = true
        historyText("AMORT ${fmt(p)}", "${fmt(totalInt)} ${words.interest}; ${fmt(totalPrin)} ${words.principal}")
    }

    private fun roundDisp(v: Double): Double {
        val r = NumberFormat.round(abs(v), decimals)
        return if (v < 0) -r else r
    }

    private fun simpleInterest() {
        commitEntry()
        val int360 = -pv * (i / 100) * n / 360
        val int365 = -pv * (i / 100) * n / 365
        t = x
        z = check(int365)
        y = check(-pv)
        x = check(int360)
        stackLift = true
        history("INT (n=${fmt(n)}; i=${fmt(i)}; PV=${fmt(pv)})", int360)
    }

    private fun bondPrice() {
        commitEntry()
        val settle = HpDate.parse(y, dmy)
        val mat = HpDate.parse(x, dmy)
        val b = Finance.bondPrice(settle, mat, pmt, i)
        lastX = x
        t = y
        z = x
        x = check(b.price)
        y = check(b.accrued)
        pv = x  // o preço também fica em PV (p.69)
        stackLift = true
        history("PRICE (${words.coupon} ${fmt(pmt)}%; ${words.yieldRate} ${fmt(i)}%)", b.price)
    }

    private fun bondYield() {
        commitEntry()
        val settle = HpDate.parse(y, dmy)
        val mat = HpDate.parse(x, dmy)
        val r = Finance.bondYield(settle, mat, pmt, pv)
        lastX = x
        // T = Z, Z = Y, Y = X anteriores e X = YTM, guardado em i (p.70, p.180)
        t = z
        z = y
        y = x
        x = check(r)
        i = x
        stackLift = true
        history("YTM (${words.coupon} ${fmt(pmt)}%; ${words.price} ${fmt(pv)})", r)
    }

    private fun depreciation(m: Finance.DepMethod) {
        commitEntry()
        val d = Finance.depreciation(m, n, i, pv, fv, x)
        lastX = x
        t = y
        z = x
        x = check(d.amount)
        y = check(d.remaining)
        stackLift = true
        history("${m.name} ${words.year} ${fmt(lastX)}", d.amount)
    }

    private fun clearRegisters() {
        entering = false
        x = 0.0; y = 0.0; z = 0.0; t = 0.0; lastX = 0.0
        regs.fill(0.0); nj.fill(1)
        n = 0.0; i = 0.0; pv = 0.0; pmt = 0.0; fv = 0.0
        stackLift = true
    }

    // ---------------------------------------------------------------- datas

    private fun dateAdd() {
        commitEntry()
        val d = HpDate.parse(y, dmy)
        val days = truncate(x)
        val r = HpDate.fromJulian(d.julian + days.toLong())
        if (r < HpDate.MIN || r > HpDate.MAX) throw CalcError(8)
        lastX = x
        x = r.toNumber(dmy)
        drop()
        stackLift = true
        val dd = "%02d".format(Locale.ROOT, r.day); val mm = "%02d".format(Locale.ROOT, r.month)
        override = (if (dmy) "$dd,$mm,${r.year}" else "$mm,$dd,${r.year}") + "   ${r.weekday}"
        historyText("DATE ${fmtDate(d)} ${if (days >= 0) "+" else "−"} ${abs(days).toLong()} ${words.days}", override!!)
    }

    private fun fmtDate(d: HpDate): String =
        if (dmy) "%02d/%02d/%04d".format(Locale.ROOT, d.day, d.month, d.year) else "%02d/%02d/%04d".format(Locale.ROOT, d.month, d.day, d.year)

    private fun deltaDays() {
        commitEntry()
        val d1 = HpDate.parse(y, dmy)
        val d2 = HpDate.parse(x, dmy)
        lastX = x
        x = (d2.julian - d1.julian).toDouble()
        y = HpDate.days360(d1, d2).toDouble()
        stackLift = true
        historyText("ΔDYS ${fmtDate(d1)} → ${fmtDate(d2)}", "${x.toLong()} ${words.days} (30/360: ${y.toLong()})")
    }

    // ---------------------------------------------------------------- estatística (R1..R6)

    private fun sigma(sign: Int) {
        commitEntry()
        val s = sign.toDouble()
        // as somas guardam 15 algarismos, para a média e o desvio não perderem precisão; RCL traz 10
        regs[1] = check(regs[1] + s, 15)
        regs[2] = check(regs[2] + s * x, 15)
        regs[3] = check(regs[3] + s * x * x, 15)
        regs[4] = check(regs[4] + s * y, 15)
        regs[5] = check(regs[5] + s * y * y, 15)
        regs[6] = check(regs[6] + s * x * y, 15)
        lastX = x
        x = regs[1]
        stackLift = false
    }

    private fun mean() {
        commitEntry()
        val cnt = regs[1]
        if (cnt == 0.0) throw CalcError(2)
        push(check(regs[4] / cnt))
        push(check(regs[2] / cnt))
    }

    /** nΣx² − (Σx)²; o que sobra só de arredondamento conta como zero (valores todos iguais). */
    private fun spread(cnt: Double, sumSq: Double, sum: Double): Double {
        val a = cnt * sumSq
        val d = a - sum * sum
        return if (abs(d) <= abs(a) * 2e-14) 0.0 else d
    }

    private fun stdDev() {
        commitEntry()
        val cnt = regs[1]
        if (cnt <= 1) throw CalcError(2)
        val vx = spread(cnt, regs[3], regs[2]) / (cnt * (cnt - 1))
        val vy = spread(cnt, regs[5], regs[4]) / (cnt * (cnt - 1))
        if (vx < 0 || vy < 0) throw CalcError(2)
        push(check(sqrt(vy)))
        push(check(sqrt(vx)))
    }

    private fun weightedMean() {
        commitEntry()
        if (regs[2] == 0.0) throw CalcError(2)
        push(check(regs[6] / regs[2]))
    }

    private fun estimate(yFromX: Boolean) {
        commitEntry()
        val cnt = regs[1]
        val sx = regs[2]; val sx2 = regs[3]; val sy = regs[4]; val sy2 = regs[5]; val sxy = regs[6]
        val dx = spread(cnt, sx2, sx)
        val dy = spread(cnt, sy2, sy)
        if (cnt < 2 || dx == 0.0) throw CalcError(2)
        val b = (cnt * sxy - sx * sy) / dx
        val a = (sy - b * sx) / cnt
        val den = dx * dy
        if (den <= 0) throw CalcError(2)
        val r = (cnt * sxy - sx * sy) / sqrt(den)
        val input = x
        val est = if (yFromX) a + b * input else {
            if (b == 0.0) throw CalcError(2)
            (input - a) / b
        }
        lastX = input
        x = check(est)
        lift()
        x = check(est)
        y = check(r)
        stackLift = true
    }

    // ---------------------------------------------------------------- programação
    // Modelo da HP-12C (manual, Seções 8 a 11, p.88–126): a memória de programa é uma
    // lista de linhas de tamanho fixo (8 no início), todas com GTO 00 até serem gravadas.
    // Gravar uma tecla na linha seguinte substitui o que havia ali (p.116). Passar da última
    // linha converte o último registrador livre em mais 7 linhas, e o valor dele se perde (p.96–97).

    /** Linhas na memória de programa, incluindo as que guardam GTO 00 (p.97, g MEM). */
    val allocatedLines: Int get() = program.size

    /** Registradores ainda livres: cada 7 linhas além das 8 iniciais tomam um, a partir de R.9 (p.96–97). */
    val availableRegs: Int get() = 20 - (program.size - 8) / 7

    /** Pedido de execução feito por R/S; quem roda o programa consome e limpa. */
    fun consumeRunRequest(): Boolean = runRequested.also { runRequested = false }

    private fun resetProgram() {
        program.clear()
        repeat(8) { program.add(GTO00) }
        pc = 0
    }

    /** Texto da linha como no visor da HP-12C: número da linha e códigos das teclas (p.93–94). */
    fun lineText(line: Int): String {
        if (line <= 0 || line > program.size) return "00-"
        val ins = program[line - 1]
        val codes = if (ins.size == 4 && ins[0] == Key.G && ins[1] == Key.RDN) {
            "43,33 ${ins[2].digit}${ins[3].digit}"
        } else {
            ins.joinToString(" ") { it.code }
        }
        return "%02d- %s".format(Locale.ROOT, line, codes)
    }

    private fun programKey(key: Key) {
        val r = recording
        if (r.isEmpty()) {
            when (key) {
                // SST avança uma linha; da última volta para 00 (p.94)
                Key.SST -> { pc = if (pc >= program.size) 0 else pc + 1; return }
                // ⌫ não existe na HP-12C: aqui apaga a linha atual e sobe as seguintes
                Key.BACKSPACE -> {
                    if (pc > 0) { program.removeAt(pc - 1); program.add(GTO00); pc-- }
                    return
                }
                else -> {}
            }
        }
        if (r.size == 1 && r[0] == Key.F) {
            when (key) {
                // f P/R volta ao modo de execução na linha 00 (p.95)
                Key.RS -> { r.clear(); prgmMode = false; pc = 0; return }
                // f CLEAR PRGM: 8 linhas com GTO 00 e 20 registradores (p.96)
                Key.RDN -> { r.clear(); resetProgram(); return }
                else -> {}
            }
        }
        // g BST volta uma linha; de 00 vai para a última (p.94–95)
        if (r.size == 1 && r[0] == Key.G && key == Key.SST) {
            r.clear(); pc = if (pc == 0) program.size else pc - 1; return
        }
        // g GTO . nn posiciona sem gravar (p.98)
        if (r.size == 2 && r[0] == Key.G && r[1] == Key.RDN && key == Key.DOT) { r.add(key); return }
        if (r.size >= 3 && r[0] == Key.G && r[1] == Key.RDN && r[2] == Key.DOT) {
            if (key.digit == null) { r.clear(); return }
            r.add(key)
            if (r.size == 5) {
                val line = r[3].digit!! * 10 + r[4].digit!!
                r.clear()
                if (line > program.size) throw CalcError(4)
                pc = line
            }
            return
        }
        r.add(key)
        if (r.size == 2 && r[0] in PREFIX_FG && r[1] in PREFIX_FG) { r.removeAt(0) }
        when (status(r)) {
            1 -> { val ins = r.toList(); r.clear(); store(ins) }
            -1 -> r.clear()
            else -> {}
        }
    }

    /** 1 = instrução completa, 0 = falta tecla, -1 = sequência inválida. */
    private fun status(r: List<Key>): Int {
        val k0 = r[0]
        fun d(i: Int) = r.getOrNull(i)?.digit != null
        return when (k0) {
            Key.BACKSPACE -> -1
            Key.F -> when (r.size) {
                1 -> 0
                2 -> if (r[1] == Key.DOT) 0 else 1
                else -> if (r[1] == Key.DOT && d(2)) 1 else -1
            }
            Key.G -> when {
                r.size == 1 -> 0
                r[1] == Key.RDN -> when (r.size) { 2 -> 0; 3 -> if (d(2)) 0 else -1; else -> if (d(3)) 1 else -1 }
                else -> 1
            }
            Key.STO -> when {
                r.size == 1 -> 0
                r[1] in STO_OPS -> when (r.size) {
                    2 -> 0
                    3 -> if (r[2] == Key.DOT) 0 else if (d(2)) 1 else -1
                    else -> if (r[2] == Key.DOT && d(3)) 1 else -1
                }
                r[1] == Key.DOT -> if (r.size == 2) 0 else if (d(2)) 1 else -1
                d(1) || r[1] in FIN_KEYS || r[1] == Key.EEX -> 1
                else -> -1
            }
            Key.RCL -> when {
                r.size == 1 -> 0
                r[1] == Key.DOT -> if (r.size == 2) 0 else if (d(2)) 1 else -1
                r[1] == Key.G -> if (r.size == 2) 0 else if (r[2] == Key.PV || r[2] == Key.PMT || r[2] == Key.FV) 1 else -1
                d(1) || r[1] in FIN_KEYS -> 1
                else -> -1
            }
            else -> 1
        }
    }

    /** Grava a instrução na linha seguinte à atual, substituindo o que havia ali (p.92, p.116). */
    private fun store(ins: List<Key>) {
        val target = pc + 1
        if (target > 99) throw CalcError(4)  // até 99 linhas (p.97, p.187)
        if (target > program.size) {
            // converte o último registrador livre em 7 linhas; o valor dele se perde (p.97)
            val reg = availableRegs - 1
            regs[reg] = 0.0
            nj[reg] = 1
            repeat(7) { program.add(GTO00) }
        }
        program[target - 1] = ins
        pc = target
    }

    /**
     * Executa uma linha. No modo de execução, pc é a próxima linha a rodar; em 00 começa
     * pela 01 (p.92, p.95). Ao passar da última linha volta para 00 e para (p.96).
     */
    fun step(): Step {
        if (pc <= 0) pc = 1
        if (pc > program.size) { pc = 0; return Step.HALT }
        val line = pc
        val ins = program[line - 1]
        pc = line + 1
        val result = try {
            execute(ins)
        } catch (e: CalcError) {
            // um erro para o programa na linha que falhou (p.105)
            entering = false
            prefix = Prefix.NONE
            error = e.code
            pc = line
            return Step.HALT
        }
        if (result != Step.HALT && pc > program.size) { pc = 0; return Step.HALT }
        return result
    }

    private fun execute(ins: List<Key>): Step {
        override = null
        when {
            // R/S para; um novo R/S continua na linha seguinte (p.104)
            ins.size == 1 && ins[0] == Key.RS -> { commitEntry(); return Step.HALT }
            // PSE: pausa de cerca de 1 segundo e continua (p.100)
            ins.size == 2 && ins[0] == Key.G && ins[1] == Key.RS -> { commitEntry(); return Step.PAUSE }
            // GTO nn; GTO 00 volta para 00 e para (p.95, p.106)
            ins.size == 4 && ins[0] == Key.G && ins[1] == Key.RDN -> {
                commitEntry()
                val line = ins[2].digit!! * 10 + ins[3].digit!!
                if (line > program.size) throw CalcError(4)
                if (line == 0) { pc = 0; return Step.HALT }
                pc = line
                return Step.CONTINUE
            }
            // testes: se verdadeiro roda a linha seguinte, se falso pula uma (p.110–111)
            ins.size == 2 && ins[0] == Key.G && ins[1] == Key.SWAP -> {
                commitEntry(); if (!(x <= y)) pc++; return Step.CONTINUE
            }
            ins.size == 2 && ins[0] == Key.G && ins[1] == Key.CLX -> {
                commitEntry(); if (x != 0.0) pc++; return Step.CONTINUE
            }
        }
        prefix = Prefix.NONE
        for (k in ins) dispatch(k)
        prefix = Prefix.NONE
        return Step.CONTINUE
    }

    /** SST no modo de execução: roda a linha seguinte e mostra o resultado (p.99). */
    private fun singleStep() {
        step()
    }

    /** Roda até parar (R/S, fim do programa ou erro). Usado nos testes; o app roda passo a passo. */
    fun runProgram(maxSteps: Int = 1_000_000): Int {
        var n = 0
        while (n < maxSteps) {
            n++
            if (step() == Step.HALT) break
        }
        return n
    }

    companion object {
        private val FIN_KEYS = setOf(Key.N, Key.I, Key.PV, Key.PMT, Key.FV)
        private val PREFIX_FG = setOf(Key.F, Key.G)
        private val STO_OPS = setOf(Key.ADD, Key.SUB, Key.MUL, Key.DIV)
        private val GTO00 = listOf(Key.G, Key.RDN, Key.D0, Key.D0)
    }
}
