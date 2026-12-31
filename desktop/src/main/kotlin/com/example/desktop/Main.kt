package com.example.desktop

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.example.desktop.components.ThemeRevealHost
import com.example.desktop.theme.DesktopRadixTheme
import com.example.domain.AppThemePreset
import com.example.domain.CustomThemeConfig
import java.awt.Dimension
import javax.imageio.ImageIO

private data class DesktopThemeSnapshot(
    val themeMode: DesktopThemeMode,
    val themePreset: AppThemePreset,
    val customThemeConfig: CustomThemeConfig
)

fun main() = application {
    val windowState = rememberWindowState(
        size = DpSize(1020.dp, 680.dp),
        position = WindowPosition(Alignment.Center)
    )
    val appIcon = remember {
        DesktopAppInfo::class.java.getResourceAsStream("/icon.png")?.use { stream ->
            BitmapPainter(ImageIO.read(stream).toComposeImageBitmap())
        }
    }
    var windowKeyHandler by remember { mutableStateOf<(KeyEvent) -> Boolean>({ false }) }

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "104 Eridani",
        icon = appIcon,
        onPreviewKeyEvent = { event -> windowKeyHandler(event) }
    ) {
        window.minimumSize = Dimension(480, 620)
        val scope = rememberCoroutineScope()
        val controller = remember(scope) { DesktopRadixController(scope = scope) }
        val calculatorController = remember { DesktopCalculatorController() }
        val uiState by controller.uiState.collectAsState()
        val themeSnapshot = DesktopThemeSnapshot(
            themeMode = uiState.themeMode,
            themePreset = uiState.themePreset,
            customThemeConfig = uiState.customThemeConfig
        )

        ThemeRevealHost(currentTheme = themeSnapshot) { theme ->
            DesktopRadixTheme(
                themeMode = theme.themeMode,
                themePreset = theme.themePreset,
                customThemeConfig = theme.customThemeConfig
            ) {
                DesktopRadixScreen(
                    controller = controller,
                    calculatorController = calculatorController,
                    displayThemeMode = theme.themeMode,
                    displayThemePreset = theme.themePreset,
                    displayCustomThemeConfig = theme.customThemeConfig,
                    onRegisterKeyHandler = { handler -> windowKeyHandler = handler }
                )
            }
        }
    }
}
