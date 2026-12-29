// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
package com.fincalc.yrrc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.fincalc.yrrc.ui.CalculatorScreen
import com.fincalc.yrrc.ui.CalculatorViewModel
import com.fincalc.yrrc.ui.theme.CalcTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModels<CalculatorViewModel>().value.useLocale(resources)
        setContent {
            CalcTheme {
                CalculatorScreen()
            }
        }
    }
}
