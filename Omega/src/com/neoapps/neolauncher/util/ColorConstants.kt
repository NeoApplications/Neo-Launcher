package com.neoapps.neolauncher.util

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import com.materialkolor.Contrast
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.ktx.toHex
import com.neoapps.neolauncher.theme.AccentColorOption

val staticColors = listOf(
    AccentColorOption.CustomColor(0xFFF32020),
    AccentColorOption.CustomColor(0xFFF20D69),
    AccentColorOption.CustomColor(0xFFEF5350),
    AccentColorOption.CustomColor(0xFF2C41C9),
    AccentColorOption.CustomColor(0xFF00BAD6),
    AccentColorOption.CustomColor(0xFF00796B),
    AccentColorOption.CustomColor(0xFF47B84F),
    AccentColorOption.CustomColor(0xFFFFBB00),
    AccentColorOption.CustomColor(0xFF512DA8),
    AccentColorOption.CustomColor(0xFF7C5445),
    AccentColorOption.CustomColor(0xFF67818E)
)

val dynamicColors = listOf(
    AccentColorOption.SystemAccent,
    AccentColorOption.WallpaperPrimary,
    AccentColorOption.WallpaperSecondary,
    AccentColorOption.WallpaperTertiary
)
    .filter(AccentColorOption::isSupported)

private const val THEME_COLOR_LOG_TAG = "NeoThemeColorLog"

@Composable
fun logAllColorSchemes() {
    LaunchedEffect(Unit) {
        val seedColors = listOf(
            "Green" to 0xFF336644L,
            "Blue" to 0xFF2266BBL,
            "Purple" to 0xFFBBAADDL,
            "Teal" to 0xFF4499AAL,
            "Orange" to 0xFFEE9955L,
            "Pink" to 0xFFCCAABBL,
            "Red" to 0xFFCC3344L,
        )
        val styles = listOf(
            "TonalSpot" to PaletteStyle.TonalSpot,
            "Neutral" to PaletteStyle.Neutral,
            "Expressive" to PaletteStyle.Expressive,
        )
        val contrast = Contrast.Default.value

        for ((seedName, seedArgb) in seedColors) {
            for ((styleName, style) in styles) {
                for (isDark in listOf(false, true)) {
                    val scheme = dynamicColorScheme(
                        seedColor = Color(seedArgb),
                        isDark = isDark,
                        specVersion = ColorSpec.SpecVersion.SPEC_2025,
                        contrastLevel = contrast,
                        //isAmoled = neoTheme.blackOnDark,
                        style = style,
                    )
                    val mode = if (isDark) "dark" else "light"
                    Log.d(THEME_COLOR_LOG_TAG, "#### $mode $seedName in $styleName")
                    logSchemeArgb("primary", scheme.primary)
                    logSchemeArgb("onPrimary", scheme.onPrimary)
                    logSchemeArgb("primaryContainer", scheme.primaryContainer)
                    logSchemeArgb("onPrimaryContainer", scheme.onPrimaryContainer)
                    logSchemeArgb("secondaryContainer", scheme.secondaryContainer)
                    logSchemeArgb("onSecondaryContainer", scheme.onSecondaryContainer)
                    logSchemeArgb("tertiaryContainer", scheme.tertiaryContainer)
                    logSchemeArgb("onTertiaryContainer", scheme.onTertiaryContainer)
                    logSchemeArgb("surface", scheme.surface)
                    logSchemeArgb("onSurface", scheme.onSurface)
                    logSchemeArgb("surfaceBright", scheme.surfaceBright)
                    logSchemeArgb("onSurfaceVariant", scheme.onSurfaceVariant)
                    logSchemeArgb("surfaceContainerLowest", scheme.surfaceContainerLowest)
                    logSchemeArgb("surfaceContainerLow", scheme.surfaceContainerLow)
                    logSchemeArgb("surfaceContainer", scheme.surfaceContainer)
                    logSchemeArgb("surfaceContainerHigh", scheme.surfaceContainerHigh)
                    logSchemeArgb("surfaceContainerHighest", scheme.surfaceContainerHighest)
                    logSchemeArgb("surfaceDim", scheme.surfaceDim)
                    logSchemeArgb("background", scheme.background)
                    logSchemeArgb("onBackground", scheme.onBackground)
                    logSchemeArgb("outline", scheme.outline)
                    logSchemeArgb("outlineVariant", scheme.outlineVariant)
                    logSchemeArgb("error", scheme.error)
                    logSchemeArgb("onError", scheme.onError)
                    logSchemeArgb("errorContainer", scheme.errorContainer)
                    logSchemeArgb("onErrorContainer", scheme.onErrorContainer)
                    Log.d(THEME_COLOR_LOG_TAG, "")
                }
            }
        }
    }
}

private fun logSchemeArgb(name: String, argb: Color) {
    Log.d(THEME_COLOR_LOG_TAG, "  $name: ${argb.toHex()}")
}