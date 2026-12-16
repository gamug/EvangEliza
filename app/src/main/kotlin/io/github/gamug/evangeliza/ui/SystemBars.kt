package io.github.gamug.evangeliza.ui

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import io.github.gamug.evangeliza.ui.theme.AppTheme

/** Draws edge to edge with transparent system bars whose icons suit the theme. */
fun ComponentActivity.applySystemBars(theme: AppTheme) {
    val style = if (theme.isDark) {
        SystemBarStyle.dark(Color.TRANSPARENT)
    } else {
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    }
    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
}
