// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10

/** Formatação numérica com 10 dígitos, como a HP-12C: 1.234,56 ou 1,234.56, conforme [decimal]. */
object NumberFormat {
    const val MAX = 9.999999999e99
    private const val DIGITS = 10

    /** Vírgula ou ponto; o outro separa os milhares. Só muda o que se vê: os cálculos e o que fica salvo não dependem dele. */
    @Volatile var decimal = ','
        set(v) { field = if (v == '.') '.' else ',' }

    fun format(value: Double, decimals: Int, sci: Boolean): String {
        if (value.isNaN()) return "Error 0"
        val v = when {
            value > MAX -> MAX
            value < -MAX -> -MAX
            else -> value
        }
        if (v == 0.0) return fixed(0.0, if (sci) 0 else decimals)
        if (sci) return scientific(v, decimals)
        val a = abs(v)
        if (a >= 1e10) return scientific(v, 6)
        val intDigits = if (a < 1.0) 1 else floor(log10(a)).toInt() + 1
        val dec = decimals.coerceAtMost(DIGITS - intDigits).coerceAtLeast(0)
        val rounded = round(a, dec)
        if (rounded == 0.0) return scientific(v, 6)
        if (rounded >= 1e10) return scientific(v, 6)
        return fixed(if (v < 0) -rounded else rounded, dec)
    }

    /** Arredonda para [digits] algarismos significativos: a HP-12C guarda 10 em cada número. */
    fun significant(v: Double, digits: Int = DIGITS): Double =
        if (v == 0.0 || v.isNaN() || v.isInfinite()) v
        else BigDecimal(v.toString()).round(MathContext(digits, RoundingMode.HALF_UP)).toDouble()

    fun round(a: Double, dec: Int): Double =
        BigDecimal(a.toString()).setScale(dec, RoundingMode.HALF_UP).toDouble()

    /** Arredonda como a tecla RND: pelo número de casas do visor. */
    fun roundToDisplay(value: Double, decimals: Int, sci: Boolean): Double {
        if (value == 0.0 || value.isNaN() || value.isInfinite()) return value
        val a = abs(value)
        val r = if (sci || a >= 1e10) {
            val e = floor(log10(a)).toInt()
            val m = round(a / Math.pow(10.0, e.toDouble()), if (sci) decimals.coerceAtMost(6) else 6)
            m * Math.pow(10.0, e.toDouble())
        } else {
            val intDigits = if (a < 1.0) 1 else floor(log10(a)).toInt() + 1
            round(a, decimals.coerceAtMost(DIGITS - intDigits).coerceAtLeast(0))
        }
        return if (value < 0) -r else r
    }

    fun fixed(v: Double, dec: Int): String {
        val bd = BigDecimal(v.toString()).setScale(dec, RoundingMode.HALF_UP)
        val neg = bd.signum() < 0
        val plain = bd.abs().toPlainString()
        val parts = plain.split('.')
        val intPart = group(parts[0])
        val frac = if (parts.size > 1) parts[1] else ""
        return (if (neg) "-" else "") + intPart + if (dec > 0) "$decimal$frac" else ""
    }

    fun scientific(v: Double, decimals: Int): String {
        val d = decimals.coerceIn(0, 6)
        val a = abs(v)
        var e = floor(log10(a)).toInt()
        var m = BigDecimal(a.toString()).movePointLeft(e).setScale(d, RoundingMode.HALF_UP)
        if (m >= BigDecimal.TEN) {
            e += 1
            m = BigDecimal(a.toString()).movePointLeft(e).setScale(d, RoundingMode.HALF_UP)
        }
        val ms = m.toPlainString().replace('.', decimal)
        val es = abs(e).toString().padStart(2, '0')
        return (if (v < 0) "-" else "") + ms + (if (e < 0) "-" else " ") + es
    }

    fun group(digits: String): String {
        val sb = StringBuilder()
        val n = digits.length
        for ((idx, c) in digits.withIndex()) {
            if (idx > 0 && (n - idx) % 3 == 0) sb.append(if (decimal == ',') '.' else ',')
            sb.append(c)
        }
        return sb.toString()
    }

    /** Número digitado ainda em edição: "-1234.5" vira "-1.234,5". */
    fun entry(mantissa: String, exponent: String?, expNegative: Boolean): String {
        val neg = mantissa.startsWith("-")
        val body = mantissa.removePrefix("-")
        val dot = body.indexOf('.')
        val intPart = if (dot >= 0) body.substring(0, dot) else body
        val frac = if (dot >= 0) "$decimal${body.substring(dot + 1)}" else ""
        val m = (if (neg) "-" else "") + group(intPart.ifEmpty { "0" }) + frac
        if (exponent == null) return m
        return m + (if (expNegative) "-" else " ") + exponent.padStart(2, '0')
    }
}
