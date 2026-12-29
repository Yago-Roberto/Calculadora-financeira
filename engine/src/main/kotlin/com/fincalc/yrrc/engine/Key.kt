// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc.engine

/**
 * Teclas da calculadora. Cada tecla tem a função principal e, quando existem,
 * as funções em f (rótulo de cima, dourado na HP) e em g (rótulo de baixo, azul).
 */
enum class Key(val main: String, val fLabel: String = "", val gLabel: String = "") {
    N("n", "AMORT", "12×"),
    I("i", "INT", "12÷"),
    PV("PV", "NPV", "CFo"),
    PMT("PMT", "RND", "CFj"),
    FV("FV", "IRR", "Nj"),
    CHS("CHS", "", "DATE"),
    D7("7", "", "BEG"),
    D8("8", "", "END"),
    D9("9", "", "MEM"),
    DIV("÷"),
    YX("yˣ", "PRICE", "√x"),
    INV("1/x", "YTM", "eˣ"),
    PCT_T("%T", "SL", "LN"),
    DELTA_PCT("Δ%", "SOYD", "FRAC"),
    PCT("%", "DB", "INTG"),
    EEX("EEX", "", "ΔDYS"),
    D4("4", "", "D.MY"),
    D5("5", "", "M.DY"),
    D6("6", "", "x̄w"),
    MUL("×", "", "x²"),
    RS("R/S", "P/R", "PSE"),
    SST("SST", "CLEAR Σ", "BST"),
    RDN("R↓", "CLEAR PRGM", "GTO"),
    SWAP("x≷y", "CLEAR FIN", "x≤y"),
    CLX("CLx", "CLEAR REG", "x=0"),
    ENTER("ENTER", "PREFIX", "LSTx"),
    D1("1", "", "x̂,r"),
    D2("2", "", "ŷ,r"),
    D3("3", "", "n!"),
    SUB("−"),
    F("f"),
    G("g"),
    STO("STO"),
    RCL("RCL"),
    D0("0", "", "x̄"),
    DOT(",", "", "s"),
    SIGMA_PLUS("Σ+", "", "Σ−"),
    ADD("+"),
    BACKSPACE("⌫");

    /** Código da tecla como a HP-12C mostra no modo de programação: linha e coluna no teclado. */
    val code: String
        get() = digit?.toString() ?: when (this) {
            N -> "11"; I -> "12"; PV -> "13"; PMT -> "14"; FV -> "15"; CHS -> "16"; DIV -> "10"
            YX -> "21"; INV -> "22"; PCT_T -> "23"; DELTA_PCT -> "24"; PCT -> "25"; EEX -> "26"; MUL -> "20"
            RS -> "31"; SST -> "32"; RDN -> "33"; SWAP -> "34"; CLX -> "35"; ENTER -> "36"; SUB -> "30"
            F -> "42"; G -> "43"; STO -> "44"; RCL -> "45"; DOT -> "48"; SIGMA_PLUS -> "49"; ADD -> "40"
            else -> "--"
        }

    val digit: Int?
        get() = when (this) {
            D0 -> 0; D1 -> 1; D2 -> 2; D3 -> 3; D4 -> 4
            D5 -> 5; D6 -> 6; D7 -> 7; D8 -> 8; D9 -> 9
            else -> null
        }
}
