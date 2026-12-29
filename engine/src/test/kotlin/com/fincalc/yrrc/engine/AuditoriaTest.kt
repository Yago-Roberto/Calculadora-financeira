// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Correções da auditoria contra as referências (emulador de Pfützenreuter, via clone-hp-12c,
 * e mscottsewell/HP12c). Cada teste cobre uma divergência corrigida.
 */
class AuditoriaTest {
    private fun e() = RpnEngine()

    @Test fun guardarNoFinanceiroDesligaElevacao() {
        // com elevação daria 1.005; na HP-12C o 5 substitui o 1000 e soma com o 7 de Y
        assertDisplay("12,00", e().keys("7 ENTER 1000 PV 5 +"))
    }

    @Test fun stoNoFinanceiroTambemDesliga() {
        assertDisplay("12,00", e().keys("7 ENTER 1000 STO PV 5 +"))
    }

    @Test fun amortizacaoArredondaPvEPmtPeloVisor() {
        val c = e().keys("1000.004 PV 1 i 10 n 0 FV PMT 1 AMORT")
        assertNear(1000.0 - (105.58 - 10.0), c.pv, 1e-9)
        assertNear(-105.58, c.pmt, 1e-12)
        assertNear(-10.0, c.x, 1e-12)
        assertNear(-95.58, c.y, 1e-9)
        assertNear(1.0, c.z)
        // T recebe o Y anterior, o PMT calculado antes do arredondamento (manual p.180)
        assertNear(-105.5825, c.t, 1e-3)
    }

    @Test fun jurosSimplesGuardaXAnteriorEmT() {
        val c = e().keys("60 n 12 i 10000_ PV 7 INT")
        assertNear(7.0, c.t)
    }

    @Test fun depreciacaoElevaDuasVezes() {
        val c = e().keys("10000 PV 2000 FV 4 n 9 ENTER 1 SL")
        assertEquals(listOf(2000.0, 6000.0, 1.0, 9.0), listOf(c.x, c.y, c.z, c.t))
    }

    @Test fun tituloComVencimentoNoFimDoMes() {
        // vencimento em 28/02/2027 (último dia do mês): os cupons caem em 31/08, não em 28/08
        val c = e().keys("5 i 6 PMT 15.092026 ENTER 28.022027 PRICE")
        assertNear(100.44271256842667, c.x, 1e-9)
        assertNear(0.24861878453038672, c.y, 1e-12)
    }

    @Test fun ytmGuardaEmI() {
        val d = e().keys("100 PV 8 PMT 1.012025 ENTER 1.012027 YTM")
        assertNear(8.0, d.x, 1e-8)
        assertNear(d.x, d.i)
    }
}
