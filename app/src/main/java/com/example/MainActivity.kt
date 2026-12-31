package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.AppThemePreset
import com.example.domain.CustomThemeConfig
import com.example.ui.BaseCalculatorViewModel
import com.example.ui.RadixScreen
import com.example.ui.RadixViewModel
import com.example.ui.components.ThemeRevealHost
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.RadixTheme

private data class AppThemeSnapshot(
    val themeMode: AppThemeMode,
    val themePreset: AppThemePreset,
    val customThemeConfig: CustomThemeConfig,
    val useDynamicColor: Boolean
)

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
            val themeSnapshot = AppThemeSnapshot(
                themeMode = uiState.themeMode,
                themePreset = uiState.themePreset,
                customThemeConfig = uiState.customThemeConfig,
                useDynamicColor = uiState.useDynamicColor
            )
            ThemeRevealHost(currentTheme = themeSnapshot) { theme ->
                RadixTheme(
                    themeMode = theme.themeMode,
                    themePreset = theme.themePreset,
                    customThemeConfig = theme.customThemeConfig,
                    dynamicColor = theme.useDynamicColor
                ) {
                    RadixScreen(
                        viewModel = vm,
                        calculatorViewModel = calcVm,
                        displayThemeMode = theme.themeMode,
                        displayThemePreset = theme.themePreset,
                        displayCustomThemeConfig = theme.customThemeConfig,
                        displayUseDynamicColor = theme.useDynamicColor
                    )
                }
            }
        }
    }
}
