// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

/** Data no formato da HP-12C: DD.MMAAAA (D.MY) ou MM.DDAAAA (M.DY). */
data class HpDate(val year: Int, val month: Int, val day: Int) : Comparable<HpDate> {

    /** Número de dias desde uma origem fixa (dia juliano), calendário gregoriano. */
    val julian: Long
        get() {
            val a = (14 - month) / 12
            val y = year + 4800 - a
            val m = month + 12 * a - 3
            return day + (153L * m + 2) / 5 + 365L * y + y / 4 - y / 100 + y / 400 - 32045
        }

    /** Dia da semana como a HP mostra: 1 = segunda ... 7 = domingo. */
    val weekday: Int get() = ((julian % 7).toInt()) + 1

    override fun compareTo(other: HpDate): Int = julian.compareTo(other.julian)

    fun toNumber(dmy: Boolean): Double {
        val s = if (dmy) "%d.%02d%04d".format(Locale.ROOT, day, month, year) else "%d.%02d%04d".format(Locale.ROOT, month, day, year)
        return s.toDouble()
    }

    fun plusMonths(months: Int): HpDate {
        var total = year * 12 + (month - 1) + months
        val y = Math.floorDiv(total, 12)
        val m = Math.floorMod(total, 12) + 1
        return HpDate(y, m, minOf(day, daysInMonth(y, m)))
    }

    companion object {
        val MIN = HpDate(1582, 10, 15)
        val MAX = HpDate(4046, 11, 25)

        fun isLeap(y: Int) = (y % 4 == 0 && y % 100 != 0) || y % 400 == 0

        fun daysInMonth(y: Int, m: Int) = when (m) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            else -> if (isLeap(y)) 29 else 28
        }

        fun fromJulian(jd: Long): HpDate {
            val a = jd + 32044
            val b = (4 * a + 3) / 146097
            val c = a - 146097 * b / 4
            val d = (4 * c + 3) / 1461
            val e = c - 1461 * d / 4
            val m = (5 * e + 2) / 153
            val day = (e - (153 * m + 2) / 5 + 1).toInt()
            val month = (m + 3 - 12 * (m / 10)).toInt()
            val year = (100 * b + d - 4800 + m / 10).toInt()
            return HpDate(year, month, day)
        }

        /** Lê o número do visor como data. Lança [CalcError] 8 se não for uma data válida. */
        fun parse(value: Double, dmy: Boolean): HpDate {
            // dia ou mês tem no máximo dois algarismos; além disso não é data
            if (value < 0 || value >= 100) throw CalcError(8)
            val bd = BigDecimal(abs(value).toString()).setScale(6, RoundingMode.HALF_UP)
            val s = bd.toPlainString()
            val (ip, fp) = s.split('.').let { it[0] to it[1] }
            val a = ip.toInt()
            val b = fp.substring(0, 2).toInt()
            val year = fp.substring(2, 6).toInt()
            val (day, month) = if (dmy) a to b else b to a
            if (month !in 1..12 || day < 1 || day > daysInMonth(year, month)) throw CalcError(8)
            val d = HpDate(year, month, day)
            if (d < MIN || d > MAX) throw CalcError(8)
            return d
        }

        /** Dias pela base 30/360, como a HP-12C. */
        fun days360(d1: HpDate, d2: HpDate): Int {
            var a = d1.day
            var b = d2.day
            if (a == 31) a = 30
            if (b == 31 && a >= 30) b = 30
            return (d2.year - d1.year) * 360 + (d2.month - d1.month) * 30 + (b - a)
        }
    }
}
