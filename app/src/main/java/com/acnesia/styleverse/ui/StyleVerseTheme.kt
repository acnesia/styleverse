package com.acnesia.styleverse.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val Cream = Color(0xFFF7F5F0)
private val Ink = Color(0xFF242623)
private val Olive = Color(0xFF5C6855)
private val Clay = Color(0xFFB36C59)
private val Sand = Color(0xFFECE7DE)

@Composable
fun StyleVerseTheme(appearance: String = "AUTO", content: @Composable () -> Unit) {
    val dark = when (appearance) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    val scheme = if (dark) {
        darkColorScheme(
            primary = Color(0xFFC6D1B8),
            secondary = Color(0xFFE2A28C),
            tertiary = Color(0xFFD8C39C),
            background = Color(0xFF171A17),
            surface = Color(0xFF222722),
            onSurface = Color(0xFFE9E9E3),
            onBackground = Color(0xFFE9E9E3)
        )
    } else {
        lightColorScheme(
            primary = Olive,
            secondary = Clay,
            tertiary = Color(0xFF9A794C),
            background = Cream,
            surface = Color.White,
            surfaceVariant = Sand,
            onSurface = Ink,
            onBackground = Ink
        )
    }
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val systemBarColor = if (dark) Color(0xFF171A17) else Cream
        window.statusBarColor = android.graphics.Color.rgb(
            (systemBarColor.red * 255).toInt(),
            (systemBarColor.green * 255).toInt(),
            (systemBarColor.blue * 255).toInt()
        )
        window.navigationBarColor = window.statusBarColor
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
