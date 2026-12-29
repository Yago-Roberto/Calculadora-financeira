// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

import kotlin.test.Test
import kotlin.test.assertEquals

/** Exemplos conhecidos da HP-12C e conferências independentes (valores calculados à parte). */
class HpExamplesTest {
    private fun e() = RpnEngine()

    @Test fun financiamentoImobiliario() {
        val c = e().keys("30 12x 13.25 12/ 75000 PV 0 FV PMT")
        assertDisplay("-844,33", c)
        assertNear(360.0, c.n)
    }

    @Test fun taxaMensalDoFinanciamento() {
        val c = e().keys("360 n 75000 PV 844.33_ PMT 0 FV i")
        assertNear(1.1041664636, c.x, 1e-8)
    }

    @Test fun amortizacaoCompletaZeraSaldo() {
        val c = e().keys("100000 PV 1 i 12 n 0 FV PMT 12 AMORT")
        assert(kotlin.math.abs(c.pv) < 0.06) { "saldo ${c.pv}" }
        assertNear(24.0, c.n)
    }

    @Test fun diasEntreDatas() {
        val c = e().keys("3.062004 ENTER 14.102005 DDYS")
        assertDisplay("498,00", c)
        assertDisplay("491,00", c.keys("x<>y"))
    }

    @Test fun dataFuturaComDiaDaSemana() {
        val c = e().keys("14.052004 ENTER 120 DATE")
        assertDisplay("11,09,2004   6", c)
        assertNear(11.092004, c.x)
    }

    @Test fun dataNoFormatoMesDia() {
        val c = e().keys("MDY 5.142004 ENTER 120 DATE")
        assertDisplay("09,11,2004   6", c)
    }

    @Test fun regressaoLinear() {
        val c = e().keys("2 ENTER 1 S+ 4 ENTER 2 S+ 5 ENTER 3 S+ 4 ENTER 4 S+ 5 ENTER 5 S+")
        assertNear(5.0, c.x)
        c.keys("6 yr")
        assertNear(5.8, c.x)
        assertNear(0.7745966692, c.y, 1e-9)
        c.keys("5 xr")
        assertNear(4.6666666667, c.x, 1e-9)
    }

    @Test fun mediaPonderada() {
        // preço ENTER quantidade Σ+
        val c = e().keys("1.16 ENTER 15 S+ 1.24 ENTER 7 S+ xw")
        assertNear((1.16 * 15 + 1.24 * 7) / 22, c.x)
    }

    @Test fun fatorialNaoInteiro() = assertNear(0.886226925453, e().keys("0.5 n!").x, 1e-10)

    @Test fun npvComFluxosAgrupados() {
        val c = e().keys("10000_ CFo 3000 CFj 2 Nj 5000 CFj 10 i NPV")
        assertNear(-1036.8144252, c.x, 1e-6)
        assertNear(c.x, c.pv)
    }

    @Test fun somaDosDigitosEDecrescente() {
        val c = e().keys("10000 PV 1000 FV 5 n 1 SOYD")
        assertDisplay("3.000,00", c)
        assertDisplay("6.000,00", c.keys("x<>y"))
        val d = e().keys("10000 PV 1000 FV 5 n 200 i 2 DB")
        assertDisplay("2.400,00", d)
        assertDisplay("2.600,00", d.keys("x<>y"))
    }

    @Test fun jurosSimples365() {
        assertDisplay("10.000,00", e().keys("60 n 12 i 10000_ PV INT x<>y"))
        assertNear(197.2602739726, e().keys("60 n 12 i 10000_ PV INT RDN RDN").x, 1e-8)
    }

    @Test fun precoDeTitulo() {
        val c = e().keys("4.75 i 6.75 PMT 28.042004 ENTER 4.062018 PRICE")
        assertNear(120.3795648400, c.x, 1e-8)
        assertNear(2.6926229508, c.y, 1e-8)
        val d = e().keys("120.37956484 PV 6.75 PMT 28.042004 ENTER 4.062018 YTM")
        assertNear(4.75, d.x, 1e-6)
    }

    @Test fun pilhaRolaParaBaixo() {
        val c = e().keys("1 ENTER 2 ENTER 3 ENTER 4 RDN")
        assertEquals(listOf(3.0, 2.0, 1.0, 4.0), listOf(c.x, c.y, c.z, c.t))
    }

    @Test fun enterDesligaElevacao() {
        val c = e().keys("5 ENTER 6 +")
        assertDisplay("11,00", c)
        assertDisplay("25,00", e().keys("5 ENTER *"))
    }

    @Test fun expoente() {
        assertNear(1500.0, e().keys("1.5 EEX 3 ENTER").x)
        assertNear(0.002, e().keys("2 EEX 3 CHS ENTER").x)
        assertDisplay("1,5 03", e().keys("1.5 EEX 3"))
    }

    @Test fun apagarDigito() {
        val c = e().keys("123 BS")
        assertDisplay("12", c)
        assertDisplay("17,00", c.keys("ENTER 5 +"))
        assertDisplay("0,00", e().keys("7 BS"))
    }

    @Test fun formatoBrasileiro() {
        assertDisplay("1.234,5678", e().keys("f 4 1234.5678 ENTER"))
        assertDisplay("1.234.567.890", e().keys("1234567890.12 ENTER"))
        assertDisplay("1,000000 10", e().keys("1 EEX 10 ENTER"))
        assertDisplay("1,000000-06", e().keys("0.000001 ENTER"))
        assertDisplay("1,235 05", e().keys("f dot 3 123456 ENTER"))
        assertDisplay("-0,50", e().keys("0.5_ ENTER"))
    }

    @Test fun arredondarPeloVisor() {
        val c = e().keys("1 ENTER 3 / RND")
        assertNear(0.33, c.x, 1e-15)
    }

    @Test fun erroEDepoisLimpa() {
        val c = e().keys("1 ENTER 0 /")
        assertDisplay("Error 0", c)
        c.keys("5")
        assertDisplay("0,00", c)
        assertDisplay("Error 5", e().keys("0 n 0 PV 0 PMT 0 FV i"))
        assertDisplay("Error 2", e().keys("mean"))
    }

    @Test fun guardarEEstadoRestaurado() {
        val c = e().keys("100000 PV 1 i 12 n 0 FV PMT 42 STO dot 3 BEG")
        val s = c.snapshot()
        val d = RpnEngine(s)
        assertNear(c.pmt, d.pmt)
        assertNear(42.0, d.regs[13])
        assert(d.begin)
        assertDisplay(c.display().text, d)
    }

    @Test fun memoriaDeArmazenamentoComOperacao() {
        val c = e().keys("10 STO 2 3 STO * 2 RCL 2")
        assertDisplay("30,00", c)
    }

    @Test fun recuperarFluxoDeCaixa() {
        val c = e().keys("1000_ CFo 400 CFj 3 Nj RCL g FV")
        assertDisplay("3,00", c)
        assertDisplay("400,00", e().keys("1000_ CFo 400 CFj RCL g PMT"))
    }
}
