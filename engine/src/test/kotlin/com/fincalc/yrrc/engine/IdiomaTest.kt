// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Separador decimal e palavras do histórico em outro idioma. */
class IdiomaTest {
    private val padrao = Locale.getDefault()

    @AfterTest fun desfaz() { NumberFormat.decimal = ','; Locale.setDefault(padrao) }

    private fun RpnEngine.teclas(vararg k: Key) = k.forEach { press(it) }

    @Test fun pontoDecimal() {
        NumberFormat.decimal = '.'
        assertEquals("1,234,567.89", NumberFormat.format(1234567.89, 2, false))
        assertEquals("-0.50", NumberFormat.format(-0.5, 2, false))
        assertEquals("1.234560 12", NumberFormat.format(1.23456e12, 2, false))
        assertEquals("-1,234.5", NumberFormat.entry("-1234.5", null, false))
    }

    @Test fun trocarNoMeioNaoMudaOValor() {
        val e = RpnEngine()
        e.teclas(Key.D1, Key.D2, Key.D3, Key.D4, Key.DOT, Key.D5)
        assertEquals("1.234,5", e.display().text)
        NumberFormat.decimal = '.'
        assertEquals("1,234.5", e.display().text)
        e.press(Key.ENTER)
        assertEquals("1,234.50", e.display().text)
        assertEquals(1234.5, e.x)
    }

    @Test fun historicoEmIngles() {
        val linhas = mutableListOf<String>()
        val e = RpnEngine().apply { words = Words(factorial = "fact"); onHistory = { a, b -> linhas += "$a = $b" } }
        NumberFormat.decimal = '.'
        e.teclas(Key.D5, Key.G, Key.D3)
        assertEquals(listOf("fact(5.00) = 120.00"), linhas)
    }

    /** Em árabe o format do Java usa outros algarismos, que quebrariam a conta de datas. */
    @Test fun datasNaoDependemDoIdiomaDoAparelho() {
        fun data() = RpnEngine().run {
            teclas(Key.D1, Key.D4, Key.DOT, Key.D0, Key.D5, Key.D2, Key.D0, Key.D0, Key.D4, Key.ENTER, Key.D1, Key.D2, Key.D0, Key.G, Key.CHS)
            display().text to x
        }
        val esperado = data()
        Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"))
        assertEquals(esperado, data())
    }
}
