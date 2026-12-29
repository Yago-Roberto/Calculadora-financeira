// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

import java.util.Random
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Correções da versão 1.0.1: entradas que fechavam ou travavam o app e resto de conta em binário. */
class Correcoes101Test {
    private fun e() = RpnEngine()

    // ------------------------------------------------------------ entradas que fechavam o app

    @Test fun dataForaDaFaixaDaError8() {
        for (op in listOf("DDYS", "PRICE", "YTM")) {
            assertDisplay("Error 8", e().keys("5 i 6 PMT 100 PV 15.012026 ENTER 9999999999 $op"))
            assertDisplay("Error 8", e().keys("5 i 6 PMT 100 PV 9999999999 ENTER 15.012026 $op"))
        }
        assertDisplay("Error 8", e().keys("9999999999 ENTER 10 DATE"))
        assertDisplay("Error 8", e().keys("15.012026 ENTER 1 EEX 30 DATE"))
        assertDisplay("Error 8", e().keys("100.012026 ENTER 10 DATE"))
    }

    @Test fun cfjComNForaDaFaixaDaError6() {
        assertDisplay("Error 6", e().keys("5 CHS n 100 CFj"))
        assertDisplay("Error 6", e().keys("9999999999 n 100 CFj"))
        assertDisplay("Error 6", e().keys("19 n 100 CFj"))
        assertNear(19.0, e().keys("18 n 100 CFj").n)
    }

    // ------------------------------------------------------------ números que travavam o app

    @Test fun periodosDemaisDaError5() {
        assertDisplay("Error 5", e().keys("1000 PV 1 i 10 CHS PMT 0 n 9999999999 AMORT"))
        assertDisplay("Error 5", e().keys("1000 PV 0 FV 5 n 9999999999 SOYD"))
        assertDisplay("Error 5", e().keys("1000 PV 0 FV 5 n 200 i 9999999999 DB"))
        // o limite fica muito acima do uso real
        assertNear(100000.0, e().keys("1000 PV 1 i 10 CHS PMT 0 n 100000 AMORT").n)
        assertNear(0.0, e().keys("1000 PV 0 FV 5 n 6 SOYD").x)
    }

    // ------------------------------------------------------------ 10 algarismos, como a HP-12C

    @Test fun parteInteiraSemRestoBinario() {
        assertNear(29.0, e().keys("0.29 ENTER 100 * INTG").x, 0.0)
        assertNear(435.0, e().keys("4.35 ENTER 100 * INTG").x, 0.0)
        assertNear(0.1, e().keys("1.1 FRAC").x, 0.0)
    }

    @Test fun somaDecimalFechaEmZero() {
        assertNear(0.0, e().keys("0.1 ENTER 0.2 + 0.3 -").x, 0.0)
        // o teste x=0 de um programa depende disso: com zero, roda o GTO 00 e não chega ao 5
        assertNear(0.0, e().keys("PR CLPRGM 0.3 - x=0 GTO 0 0 5 PR 0.1 ENTER 0.2 + RS").x, 0.0)
        assertNear(0.0, e().keys("0.1 STO + 0 0.2 STO + 0 0.3 STO - 0 RCL 0").x, 0.0)
        assertNear(0.0, e().keys("0 ENTER 0.1 S+ 0 ENTER 0.2 S+ 0 ENTER 0.1 S- 0 ENTER 0.2 S- RCL 2").x, 0.0)
    }

    @Test fun guardaDezAlgarismos() {
        assertNear(0.3333333333, e().keys("3 1/x").x, 0.0)
        assertNear(0.9999999999, e().keys("1 ENTER 3 / 3 *").x, 0.0)
        assertDisplay("1,00", e().keys("1 ENTER 3 / 3 *"))
        assertNear(1.414213562, e().keys("2 sqrt").x, 0.0)
    }

    @Test fun desvioPadraoNaoPerdePrecisao() {
        assertNear(0.1, e().keys("0 ENTER 2500.1 S+ 0 ENTER 2500.2 S+ 0 ENTER 2500.3 S+ s").x, 1e-7)
        // valores todos iguais: o desvio é zero, e não Error 2
        assertNear(0.0, e().keys("1234.567 ENTER 1234.567 S+ 1234.567 ENTER 1234.567 S+ 1234.567 ENTER 1234.567 S+ s").x, 0.0)
    }

    // ------------------------------------------------------------ teclas ao acaso

    /** Nenhuma sequência de teclas pode fechar o app, nem deixar um valor que não dá para salvar. */
    @Test fun teclasAoAcaso() {
        val r = Random(101)
        val c = e()
        repeat(200_000) {
            val k = Key.entries[r.nextInt(Key.entries.size)]
            c.press(k)
            if (c.consumeRunRequest()) c.runProgram(200)
            c.display()
            if (it % 500 == 0) RpnEngine(c.snapshot()).display()
            if (it % 5000 == 0) c.keys("CLREG")
            val v = listOf(c.x, c.y, c.z, c.t, c.lastX, c.n, c.i, c.pv, c.pmt, c.fv) + c.regs.toList()
            assertTrue(v.all { x -> !x.isNaN() && abs(x) <= NumberFormat.MAX }, "tecla $k deixou $v")
        }
        assertEquals(20, c.regs.size)
    }
}
