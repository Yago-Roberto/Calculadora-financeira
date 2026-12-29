// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

import kotlin.test.Test

/** Os 16 casos da seção 5 da especificação (hp12c.html), com n inteiro como na HP real. */
class SpecCasesTest {
    private fun e() = RpnEngine()

    @Test fun rpnSomaVezesSoma() = assertDisplay("45,00", e().keys("2 ENTER 3 + 4 ENTER 5 + *"))

    @Test fun rpnTrocaEDivide() = assertDisplay("5,00", e().keys("2 ENTER 10 x<>y /"))

    @Test fun lastX() = assertDisplay("3,00", e().keys("7 ENTER 3 - LSTx"))

    @Test fun pmtEnd() = assertDisplay("-8.884,88", e().keys("100000 PV 1 i 12 n 0 FV PMT"))

    @Test fun pmtBegin() = assertDisplay("-8.796,91", e().keys("BEG 100000 PV 1 i 12 n 0 FV PMT"))

    @Test fun taxaI() = assertDisplay("10,00", e().keys("1000 PV 1210_ FV 2 n 0 PMT i"))

    @Test fun prazoNArredondaParaCima() {
        // a especificação registrava 7,27; a HP-12C real mostra 8
        assertDisplay("8,00", e().keys("1000 PV 2000_ FV 10 i 0 PMT n"))
    }

    @Test fun npvEIrr() {
        val c = e().keys("1000_ CFo 400 CFj 3 Nj 10 i NPV")
        assertDisplay("-5,26", c)
        assertDisplay("9,70", c.keys("IRR"))
    }

    @Test fun amortizacao() {
        val c = e().keys("100000 PV 1 i 12 n 0 FV PMT 1 AMORT")
        assertDisplay("-1.000,00", c)
        assertDisplay("-7.884,88", c.keys("x<>y"))
    }

    @Test fun jurosSimples360() = assertDisplay("200,00", e().keys("60 n 12 i 10000_ PV INT"))

    @Test fun porcentagens() {
        assertDisplay("50,00", e().keys("200 ENTER 25 %"))
        assertDisplay("25,00", e().keys("100 ENTER 125 D%"))
        assertDisplay("25,00", e().keys("200 ENTER 50 %T"))
    }

    @Test fun datas() {
        val c = e().keys("1.012024 ENTER 30 DATE")
        assertNear(31.012024, c.x)
        assertDisplay("30,00", e().keys("1.012024 ENTER 31.012024 DDYS"))
    }

    @Test fun estatistica() {
        val c = e().keys("10 S+ 20 S+ 30 S+ mean")
        assertDisplay("20,00", c)
        assertDisplay("10,00", c.keys("s"))
    }

    @Test fun titulos() {
        val c = e().keys("8 i 8 PMT 1.012025 ENTER 1.012027 PRICE")
        assertDisplay("100,00", c)
        val d = e().keys("100 PV 8 PMT 1.012025 ENTER 1.012027 YTM")
        assertDisplay("8,00", d)
    }

    @Test fun depreciacaoLinear() = assertDisplay("2.000,00", e().keys("10000 PV 2000 FV 4 n 1 SL"))

    @Test fun matematicaEStoRcl() {
        assertDisplay("8,00", e().keys("4 STO 1 4 STO + 1 RCL 1"))
        assertDisplay("3,00", e().keys("9 sqrt"))
        assertDisplay("120,00", e().keys("5 n!"))
    }
}
