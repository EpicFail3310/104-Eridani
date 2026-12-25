package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BaseCalculatorViewModel
import com.example.ui.RadixScreen
import com.example.ui.RadixViewModel
import com.example.ui.components.ThemeRevealHost
import com.example.ui.theme.RadixTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: RadixViewModel = viewModel(
                factory = RadixViewModel.factory(applicationContext)
            )
            val calcVm: BaseCalculatorViewModel = viewModel()
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            ThemeRevealHost {
                RadixTheme(
                    themeMode = uiState.themeMode,
                    themePreset = uiState.themePreset,
                    customThemeConfig = uiState.customThemeConfig,
                    dynamicColor = uiState.useDynamicColor
                ) {
                    RadixScreen(
                        viewModel = vm,
                        calculatorViewModel = calcVm
                    )
                }
            }
        }
    }
}
