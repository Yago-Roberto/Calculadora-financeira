// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/** Erro no padrão da HP-12C (Error 0 a 9). */
class CalcError(val code: Int) : Exception("Error $code")

/** Rotinas financeiras puras. Taxas sempre em porcentagem, como na HP. */
object Finance {

    /** Limite de períodos das contas feitas um a um (AMORT, SOYD e DB), para um número errado não travar o app. */
    const val MAX_PERIODS = 100_000.0

    /**
     * Equação do valor do dinheiro no tempo da HP-12C. Com n fracionário, o período
     * incompleto usa juros simples, ou compostos se o indicador C estiver ligado.
     */
    fun tvm(n: Double, iPct: Double, pv: Double, pmt: Double, fv: Double, begin: Boolean, compound: Boolean): Double {
        val i = iPct / 100.0
        if (i == 0.0) return pv + pmt * n + fv
        val np = floor(n)
        val nf = n - np
        val k = if (nf == 0.0 || compound) (1 + i).pow(nf) else 1 + i * nf
        val v = (1 + i).pow(-np)
        val a = (1 - v) / i
        val b = if (begin) 1.0 else 0.0
        return pv * k + (1 + i * b) * pmt * a + fv * v
    }

    private fun parts(n: Double, iPct: Double, begin: Boolean, compound: Boolean): DoubleArray {
        val i = iPct / 100.0
        val np = floor(n)
        val nf = n - np
        val k = if (nf == 0.0 || compound) (1 + i).pow(nf) else 1 + i * nf
        val v = (1 + i).pow(-np)
        val a = (1 - v) / i
        val s = 1 + i * (if (begin) 1.0 else 0.0)
        return doubleArrayOf(k, v, a, s)
    }

    fun solvePV(n: Double, iPct: Double, pmt: Double, fv: Double, begin: Boolean, compound: Boolean): Double {
        if (iPct <= -100) throw CalcError(5)
        if (iPct == 0.0) return -(pmt * n + fv)
        val (k, v, a, s) = parts(n, iPct, begin, compound)
        return -(s * pmt * a + fv * v) / k
    }

    fun solvePMT(n: Double, iPct: Double, pv: Double, fv: Double, begin: Boolean, compound: Boolean): Double {
        if (iPct <= -100 || n == 0.0) throw CalcError(5)
        if (iPct == 0.0) return -(pv + fv) / n
        val (k, v, a, s) = parts(n, iPct, begin, compound)
        if (s * a == 0.0) throw CalcError(5)
        return -(pv * k + fv * v) / (s * a)
    }

    fun solveFV(n: Double, iPct: Double, pv: Double, pmt: Double, begin: Boolean, compound: Boolean): Double {
        if (iPct <= -100) throw CalcError(5)
        if (iPct == 0.0) return -(pv + pmt * n)
        val (k, v, a, s) = parts(n, iPct, begin, compound)
        return -(pv * k + s * pmt * a) / v
    }

    /** n exato (contínuo). A HP arredonda esse valor para cima: ver [roundN]. */
    fun solveNExact(iPct: Double, pv: Double, pmt: Double, fv: Double, begin: Boolean): Double {
        if (iPct <= -100) throw CalcError(5)
        if (iPct == 0.0) {
            if (pmt == 0.0) throw CalcError(5)
            val n = -(pv + fv) / pmt
            if (n <= 0 || n.isNaN()) throw CalcError(5)
            return n
        }
        val i = iPct / 100.0
        val c = (1 + i * (if (begin) 1.0 else 0.0)) * pmt / i
        val den = fv - c
        if (den == 0.0) throw CalcError(5)
        val arg = -(pv + c) / den
        if (arg <= 0 || arg.isNaN()) throw CalcError(5)
        val n = -ln(arg) / ln(1 + i)
        if (n <= 0 || n.isNaN() || n.isInfinite()) throw CalcError(5)
        return n
    }

    /** A HP-12C sobe n para o inteiro seguinte quando sobra fração (fração menor que 0,005 é descartada, manual p.41). */
    fun roundN(n: Double): Double {
        val f = n - floor(n)
        return if (f >= 0.005) floor(n) + 1 else floor(n)
    }

    fun solveI(n: Double, pv: Double, pmt: Double, fv: Double, begin: Boolean, compound: Boolean): Double {
        if (n <= 0) throw CalcError(5)
        val f = { r: Double -> tvm(n, r, pv, pmt, fv, begin, compound) }
        return findRoot(f) ?: throw CalcError(5)
    }

    /** Procura uma raiz entre -99,9999% e 10^4% por varredura e bisseção. */
    fun findRoot(f: (Double) -> Double): Double? {
        val grid = buildList {
            var r = -99.9999
            add(r)
            val steps = doubleArrayOf(-99.0, -90.0, -75.0, -50.0, -25.0, -10.0, -5.0, -2.0, -1.0, -0.5, -0.1, -1e-4,
                1e-4, 0.1, 0.25, 0.5, 1.0, 1.5, 2.0, 3.0, 5.0, 7.5, 10.0, 15.0, 20.0, 30.0, 50.0, 75.0, 100.0,
                200.0, 500.0, 1000.0, 10000.0)
            steps.forEach { add(it) }
        }
        // prioriza a raiz mais perto de zero (positiva primeiro), como as calculadoras costumam achar
        val intervals = mutableListOf<Pair<Double, Double>>()
        for (j in 0 until grid.size - 1) {
            val a = grid[j]; val b = grid[j + 1]
            val fa = f(a); val fb = f(b)
            if (fa.isNaN() || fb.isNaN()) continue
            if (fa == 0.0) return a
            if (fa * fb < 0) intervals += a to b
        }
        if (f(grid.last()) == 0.0) return grid.last()
        val best = intervals.minByOrNull { (a, b) -> if (b > 0) abs(a) else abs(b) + 1e6 } ?: return null
        return bisect(f, best.first, best.second)
    }

    private fun bisect(f: (Double) -> Double, a0: Double, b0: Double): Double {
        var a = a0; var b = b0
        var fa = f(a)
        repeat(200) {
            val m = (a + b) / 2
            val fm = f(m)
            if (fm == 0.0 || (b - a) / 2 < 1e-13 * maxOf(1.0, abs(m))) return m
            if (fa * fm < 0) { b = m } else { a = m; fa = fm }
        }
        return (a + b) / 2
    }

    /** NPV dos fluxos CF0..CFn, cada CFj repetido nj vezes. */
    fun npv(iPct: Double, flows: List<Double>, counts: List<Int>): Double {
        val i = iPct / 100.0
        var sum = flows[0]
        var t = 0
        for (j in 1 until flows.size) {
            repeat(counts[j]) {
                t++
                sum += flows[j] / (1 + i).pow(t)
            }
        }
        return sum
    }

    fun irr(flows: List<Double>, counts: List<Int>): Double {
        val hasPos = flows.withIndex().any { (j, v) -> v > 0 && (j == 0 || counts[j] > 0) }
        val hasNeg = flows.withIndex().any { (j, v) -> v < 0 && (j == 0 || counts[j] > 0) }
        if (!hasPos || !hasNeg) throw CalcError(3)
        return findRoot { r -> npv(r, flows, counts) } ?: throw CalcError(3)
    }

    data class Bond(val price: Double, val accrued: Double)

    /** Preço de título com cupom semestral, base real/real (como a HP-12C), resgate a 100. */
    fun bondPrice(settle: HpDate, maturity: HpDate, couponPct: Double, yieldPct: Double): Bond {
        if (settle >= maturity) throw CalcError(8)
        val y = yieldPct / 100.0
        val r = couponPct
        // datas de cupom: a partir do vencimento, voltando de 6 em 6 meses; se o vencimento cai no
        // último dia do mês, os cupons também caem no último dia (regra de fim de mês)
        val eom = maturity.day == HpDate.daysInMonth(maturity.year, maturity.month)
        fun coupon(back: Int): HpDate {
            val d = maturity.plusMonths(-6 * back)
            return if (eom) HpDate(d.year, d.month, HpDate.daysInMonth(d.year, d.month)) else d
        }
        var k = 0
        var next = maturity
        var prev = coupon(1)
        while (prev > settle) {
            k++
            next = prev
            prev = coupon(k + 1)
        }
        val nCoupons = k + 1
        val e = (next.julian - prev.julian).toDouble()
        val a = (settle.julian - prev.julian).toDouble()
        val dsc = (next.julian - settle.julian).toDouble()
        val accrued = a / e * r / 2
        val price = if (nCoupons == 1) {
            (100 + r / 2) / (1 + dsc / e * y / 2) - accrued
        } else {
            var p = 100 / (1 + y / 2).pow(nCoupons - 1 + dsc / e)
            for (j in 1..nCoupons) p += (r / 2) / (1 + y / 2).pow(j - 1 + dsc / e)
            p - accrued
        }
        return Bond(price, accrued)
    }

    fun bondYield(settle: HpDate, maturity: HpDate, couponPct: Double, cleanPrice: Double): Double {
        if (cleanPrice <= 0) throw CalcError(5)
        val f = { yld: Double -> bondPrice(settle, maturity, couponPct, yld).price - cleanPrice }
        // o preço cai com o rendimento: bisseção em faixa larga
        var lo = -99.0
        var hi = 1000.0
        var flo = f(lo)
        val fhi = f(hi)
        if (flo * fhi > 0) throw CalcError(5)
        repeat(300) {
            val m = (lo + hi) / 2
            val fm = f(m)
            if (fm == 0.0 || hi - lo < 1e-12) return m
            if (flo * fm < 0) hi = m else { lo = m; flo = fm }
        }
        return (lo + hi) / 2
    }

    data class Depreciation(val amount: Double, val remaining: Double)

    enum class DepMethod { SL, SOYD, DB }

    fun depreciation(method: DepMethod, life: Double, factorPct: Double, cost: Double, salvage: Double, yearD: Double): Depreciation {
        if (life <= 0 || yearD <= 0 || yearD != floor(yearD)) throw CalcError(5)
        if (method != DepMethod.SL && yearD > MAX_PERIODS) throw CalcError(5)
        val year = yearD.toInt()
        val base = cost - salvage
        return when (method) {
            DepMethod.SL -> {
                val d = base / life
                val amount = if (year > life) 0.0 else d
                Depreciation(amount, base - d * minOf(year.toDouble(), life))
            }
            DepMethod.SOYD -> {
                val syd = life * (life + 1) / 2
                var acc = 0.0
                var amount = 0.0
                for (j in 1..year) {
                    amount = if (j > life) 0.0 else base * (life - j + 1) / syd
                    acc += amount
                }
                Depreciation(amount, base - acc)
            }
            DepMethod.DB -> {
                val rate = factorPct / 100.0 / life
                var book = cost
                var amount = 0.0
                for (j in 1..year) {
                    amount = book * rate
                    if (book - amount < salvage) amount = maxOf(0.0, book - salvage)
                    book -= amount
                }
                Depreciation(amount, book - salvage)
            }
        }
    }

    /** Fatorial com gama (aceita não inteiros, como a HP). */
    fun factorial(x: Double): Double {
        if (x < 0 && x == floor(x)) throw CalcError(0)
        if (x > 69.957) return NumberFormat.MAX
        if (x == floor(x)) {
            var r = 1.0
            for (k in 2..x.toInt()) r *= k
            return r
        }
        return gamma(x + 1)
    }

    private fun gamma(z: Double): Double {
        if (z < 0.5) return Math.PI / (kotlin.math.sin(Math.PI * z) * gamma(1 - z))
        val g = 7.0
        val c = doubleArrayOf(0.99999999999980993, 676.5203681218851, -1259.1392167224028, 771.32342877765313,
            -176.61502916214059, 12.507343278686905, -0.13857109526572012, 9.9843695780195716e-6, 1.5056327351493116e-7)
        val zz = z - 1
        var x = c[0]
        for (k in 1 until 9) x += c[k] / (zz + k)
        val t = zz + g + 0.5
        return sqrt(2 * Math.PI) * t.pow(zz + 0.5) * kotlin.math.exp(-t) * x
    }
}

