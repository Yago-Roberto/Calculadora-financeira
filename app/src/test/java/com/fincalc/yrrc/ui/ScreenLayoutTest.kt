// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.ui

import androidx.compose.ui.unit.dp
import com.fincalc.yrrc.ui.ScreenLayout.COLUMNS
import com.fincalc.yrrc.ui.ScreenLayout.FLIP
import com.fincalc.yrrc.ui.ScreenLayout.LANDSCAPE
import com.fincalc.yrrc.ui.ScreenLayout.PHONE
import com.fincalc.yrrc.ui.ScreenLayout.STACKED
import com.fincalc.yrrc.ui.ScreenLayout.TABLETOP
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenLayoutTest {
    private fun of(w: Int, h: Int, fold: Fold? = null) = screenLayout(w.dp, h.dp, fold)
    private fun horizontal(at: Int, halfOpen: Boolean = true) = Fold(false, halfOpen, at.dp, at.dp)
    private fun vertical(at: Int, halfOpen: Boolean = true) = Fold(true, halfOpen, at.dp, at.dp)

    @Test fun celularContinuaIgual() {
        for ((w, h) in listOf(320 to 568, 360 to 800, 411 to 914, 480 to 1040)) {
            assertEquals(PHONE, of(w, h), "$w×$h")
            assertEquals(LANDSCAPE, of(h, w), "$h×$w")
        }
    }

    @Test fun tablet() {
        assertEquals(COLUMNS, of(1280, 800)); assertEquals(STACKED, of(800, 1280))
        assertEquals(COLUMNS, of(1480, 924)); assertEquals(STACKED, of(924, 1480))
        assertEquals(COLUMNS, of(1024, 768)); assertEquals(STACKED, of(768, 1024))
        // tablet pequeno: não cabem duas colunas em pé, nem as oito fileiras deitado
        assertEquals(PHONE, of(600, 960)); assertEquals(LANDSCAPE, of(960, 600))
    }

    @Test fun dobravelAberto() {
        for ((w, h) in listOf(750 to 832, 832 to 750, 673 to 841, 841 to 673)) {
            assertEquals(COLUMNS, of(w, h), "$w×$h")
            assertEquals(COLUMNS, of(w, h, vertical(w / 2)), "$w×$h como livro")
            assertEquals(COLUMNS, of(w, h, horizontal(h / 2, halfOpen = false)), "$w×$h plano")
            assertEquals(TABLETOP, of(w, h, horizontal(h / 2)), "$w×$h na mesa")
        }
    }

    @Test fun flip() {
        assertEquals(PHONE, of(411, 960, horizontal(480, halfOpen = false)))
        assertEquals(FLIP, of(411, 960, horizontal(480)))
        assertEquals(LANDSCAPE, of(960, 411, vertical(480)))
    }

    @Test fun janelaDividida() {
        // metade de cima do dobrável, que não alcança a dobra, e janela estreita ao lado de outro app
        assertEquals(LANDSCAPE, of(832, 370)); assertEquals(PHONE, of(400, 800))
        // dobra perto demais da borda da janela para caber algo em cima
        assertEquals(COLUMNS, of(832, 750, horizontal(120)))
    }
}
