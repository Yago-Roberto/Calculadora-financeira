// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Comportamentos conferidos no manual do usuário da HP-12C em português
 * (hp 12c user's guide, edição de 2005). Cada teste cita a página.
 */
class ManualTest {
    private fun e() = RpnEngine()

    // ------------------------------------------------------------ funções

    @Test fun nArredondaComFracaoAPartirDe0005() {
        // p.41: n só sobe para o inteiro seguinte se a fração for 0,005 ou mais
        assertNear(10.0, Finance.roundN(10.0049))
        assertNear(11.0, Finance.roundN(10.005))
        assertNear(11.0, Finance.roundN(10.2))
    }

    @Test fun calculoFinanceiroNaoElevaPilha() {
        // p.180: ao calcular n, i, PV, PMT ou FV, T, Z e Y ficam como estavam e X recebe o resultado
        val c = e().keys("1 ENTER 2 ENTER 3 ENTER 10 n 1 i 100 PV 0 FV PMT")
        assertDisplay("-10,56", c)
        assertEquals(listOf(3.0, 2.0, 1.0), listOf(c.y, c.z, c.t))
    }

    @Test fun precoDoTituloExemploDoManual() {
        // p.69–70: 8,25% de rendimento, cupom 6,75%, 28/04/2004 a 04/06/2018 (M.DY)
        val c = e().keys("8.25 i 6.75 PMT MDY 4.282004 ENTER 6.042018 PRICE")
        assertDisplay("87,62", c)
        assertNear(c.x, c.pv)  // o preço também fica em PV (p.69)
        assertDisplay("90,31", c.keys("+"))
    }

    @Test fun rendimentoDoTituloExemploDoManual() {
        // p.70–71: preço 88 3/8 com o mesmo título dá 8,15%, guardado em i
        val c = e().keys("3 ENTER 8 / 88 + PV 6.75 PMT MDY 4.282004 ENTER 6.042018 YTM")
        assertDisplay("8,15", c)
        assertNear(c.x, c.i)
    }

    @Test fun ytmPilhaComoNaTabela() {
        // p.180: YTM deixa T = Z, Z = Y, Y = X anteriores
        val c = e().keys("100 PV 8 PMT 9 ENTER 1.012025 ENTER 1.012027 YTM")
        assertNear(9.0, c.t)
        assertNear(1.012025, c.z)
        assertNear(1.012027, c.y)
    }

    @Test fun aritmeticaSoNosRegistradoresDe0A4() {
        // p.187: STO + em R5–R9 ou R.0–R.9 dá Error 4
        assertDisplay("Error 4", e().keys("1 STO + 5"))
        assertDisplay("3,00", e().keys("2 STO 4 1 STO + 4 RCL 4"))
    }

    // ------------------------------------------------------------ programação

    /** Programa da papelaria (p.90–91): \ 25 b - 5 +. */
    private fun papelaria() = e().keys("PR CLPRGM ENTER 25 % - 5 + PR")

    @Test fun codigosDasLinhas() {
        // p.93–95: número da linha e código de tecla; linha 08 guarda GTO 00
        val c = papelaria()
        assertEquals("01- 36", c.lineText(1))
        assertEquals("02- 2", c.lineText(2))
        assertEquals("04- 25", c.lineText(4))
        assertEquals("07- 40", c.lineText(7))
        assertEquals("08- 43,33 00", c.lineText(8))
        assertEquals("00-", c.lineText(0))
    }

    @Test fun executaEVoltaParaLinha00() {
        // p.92: 625 → 473,75 e 159 → 124,25; ao terminar volta para 00 (p.95)
        val c = papelaria()
        assertEquals(0, c.pc)  // f P/R volta para a linha 00 (p.95)
        assertDisplay("473,75", c.keys("625 RS"))
        assertEquals(0, c.pc)
        assertDisplay("124,25", c.keys("159 RS"))
    }

    @Test fun memoriaInicial() {
        // p.96–97: 8 linhas e 20 registradores enquanto o programa cabe em 8 linhas
        val c = papelaria()
        assertDisplay("P-08 r-20", c.keys("MEM"))
    }

    @Test fun sstEBstNoModoDeProgramacao() {
        // p.94–95: SST avança, g BST volta; da última linha SST vai para 00
        val c = papelaria().keys("PR")
        assertTrue(c.prgmMode)
        assertDisplay("00-", c)
        assertDisplay("01- 36", c.keys("SST"))
        assertDisplay("02- 2", c.keys("SST"))
        assertDisplay("01- 36", c.keys("BST"))
        assertDisplay("00-", c.keys("BST"))
        assertDisplay("08- 43,33 00", c.keys("BST"))
        assertDisplay("00-", c.keys("SST"))
    }

    @Test fun passoAPassoNoModoDeExecucao() {
        // p.99–100: SST executa a linha seguinte e mostra o resultado
        val c = papelaria().keys("625")
        assertDisplay("625,00", c.keys("SST"))
        assertDisplay("2", c.keys("SST"))
        assertDisplay("25", c.keys("SST"))
        assertDisplay("156,25", c.keys("SST"))
        assertDisplay("468,75", c.keys("SST"))
        assertDisplay("5", c.keys("SST"))
        assertDisplay("473,75", c.keys("SST"))
    }

    /** Programa da fatura com pausas (p.102). */
    private fun fatura(stop: String) =
        e().keys("PR CLPRGM * $stop STO + 1 RCL 0 % $stop STO + 2 + STO + 3 PR 6.75 STO 0 CLS")

    @Test fun faturaComPausas() {
        // p.101–103: 9 linhas; o total de cada coluna fica em R1, R2 e R3
        val c = fatura("PSE")
        assertEquals("02- 43 31", c.lineText(2))
        assertEquals("03- 44 40 1", c.lineText(3))
        assertDisplay("950,61", c.keys("6.75 STO 0 13 ENTER 68.5 RS"))
        assertDisplay("1.400,77", c.keys("18 ENTER 72.9 RS"))
        assertDisplay("2.177,70", c.keys("24 ENTER 85 RS"))
        assertDisplay("1.841,44", c.keys("5 ENTER 345 RS"))
        assertDisplay("5.967,70", c.keys("RCL 1"))
        assertDisplay("402,82", c.keys("RCL 2"))
        assertDisplay("6.370,52", c.keys("RCL 3"))
    }

    @Test fun pseDevolvePausa() {
        // p.100: PSE para cerca de 1 segundo e continua na linha seguinte
        val c = fatura("PSE").keys("13 ENTER 68.5")
        assertEquals(Step.CONTINUE, c.step())
        assertEquals(Step.PAUSE, c.step())
        assertDisplay("890,50", c)
        assertEquals(3, c.pc)
    }

    @Test fun rsParaEContinua() {
        // p.104: R/S no programa para; outro R/S continua na linha seguinte
        val c = fatura("RS").keys("6.75 STO 0 13 ENTER 68.5")
        assertDisplay("890,50", c.keys("RS"))
        assertDisplay("60,11", c.keys("RS"))
        assertDisplay("950,61", c.keys("RS"))
    }

    @Test fun nonaLinhaConverteRegistrador() {
        // p.96–97: a 9ª linha converte R.9 em mais 7 linhas, e o valor guardado ali se perde
        val c = e().keys("5 STO dot 9")
        c.keys("PR CLPRGM 1 2 3 4 5 6 7 8")
        assertDisplay("P-08 r-20", c.keys("PR MEM"))
        c.keys("PR")
        c.keys("GTO dot 0 8 9 PR")
        assertNear(0.0, c.regs[19])
        assertDisplay("P-15 r-19", c.keys("MEM"))
        assertEquals("10- 43,33 00", c.lineText(10))
        // R.9 virou linhas de programa: Error 6 (p.188)
        assertDisplay("Error 6", c.keys("RCL dot 9"))
    }

    @Test fun limiteDe99Linhas() {
        // p.97: até 99 linhas, deixando R0–R6; a 100ª dá Error 4 (p.187)
        val c = e().keys("PR CLPRGM")
        repeat(99) { c.keys("1") }
        assertEquals(99, c.pc)
        c.keys("1")
        assertDisplay("Error 4", c)
        c.keys("CLx PR")
        assertDisplay("P-99 r-07", c.keys("MEM"))
    }

    @Test fun cicloComGtoEPausas() {
        // p.107–110: amortização mês a mês em ciclo com GTO 02
        val c = e().keys("PR CLPRGM STO 0 RCL 0 AMORT PSE x<>y PSE GTO 0 2 PR")
        assertEquals("07- 43,33 02", c.lineText(7))
        c.keys("CLFIN 30 12x 12.75 12/ 50000 PV END PMT")
        assertDisplay("-543,35", c)
        c.keys("0 n 1")
        repeat(3) { c.step() }
        assertDisplay("-531,25", c)
        repeat(2) { c.step() }
        assertDisplay("-12,10", c)
        repeat(4) { c.step() }  // PSE, GTO 02, RCL 0, AMORT
        assertDisplay("-531,12", c)
        repeat(2) { c.step() }
        assertDisplay("-12,23", c)
    }

    /** Programa do imposto com desvio condicional (p.112–113). */
    private fun imposto() = e().keys(
        "PR CLPRGM RCL 0 x<>y x<=y GTO 0 7 RCL 2 GTO 0 8 RCL 1 % PR 20000 STO 0 20 STO 1 25 STO 2"
    )

    @Test fun desvioCondicional() {
        // p.110–115: x≤y executa a linha seguinte se verdadeiro, senão pula uma
        val c = imposto()
        assertDisplay("3.000,00", c.keys("15000 RS"))
        assertDisplay("4.000,00", c.keys("20000 RS"))
        assertDisplay("6.250,00", c.keys("25000 RS"))
    }

    @Test fun gravarSubstituiALinhaSeguinte() {
        // p.116: GTO .04 e a nova instrução substitui a linha 05, sem empurrar a 06
        val c = imposto().keys("PR GTO dot 0 4 RCL 6")
        assertEquals("05- 45 6", c.lineText(5))
        assertEquals("06- 43,33 08", c.lineText(6))
        c.keys("PR 25 STO 6")
        assertDisplay("6.250,00", c.keys("25000 RS"))
    }

    @Test fun acrescentarNoFim() {
        // p.117: GTO .08 e "-" na linha 09 dá a renda líquida
        val c = imposto().keys("PR GTO dot 0 8 - PR")
        assertEquals("09- 30", c.lineText(9))
        assertDisplay("12.000,00", c.keys("15000 RS"))
    }

    @Test fun cicloComXIgualAZero() {
        // p.110–111: x=0 seguido de GTO; soma de 1 a 10
        val c = e().keys(
            "PR CLPRGM RCL 0 x=0 GTO 0 8 STO + 1 1 STO - 0 GTO 0 1 RCL 1 PR 10 STO 0 0 STO 1 RS"
        )
        assertDisplay("55,00", c)
    }

    @Test fun gtoNoModoDeExecucao() {
        // p.98 e p.125–126: g GTO nn posiciona; linha que não existe dá Error 4 (p.187)
        val c = papelaria().keys("GTO 0 6")
        assertEquals(6, c.pc)
        assertDisplay("Error 4", c.keys("GTO 5 0"))
    }

    @Test fun erroParaNaLinhaQueFalhou() {
        // p.105: erro para o programa; f P/R mostra a linha onde parou
        val c = e().keys("PR CLPRGM 0 / PR 5 RS")
        assertDisplay("Error 0", c)
        assertEquals(2, c.pc)
    }

    @Test fun programaSobreviveAoSnapshot() {
        val c = RpnEngine(papelaria().snapshot())
        assertEquals("08- 43,33 00", c.lineText(8))
        assertDisplay("473,75", c.keys("625 RS"))
    }
}
