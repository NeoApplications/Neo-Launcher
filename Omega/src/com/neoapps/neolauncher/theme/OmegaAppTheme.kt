/*
 *  This file is part of Neo Launcher
 *  Copyright (c) 2024   Neo Launcher Team
 *
 *  This program is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as
 *  published by the Free Software Foundation, either version 3 of the
 *  License, or (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.neoapps.neolauncher.theme

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import com.neoapps.neolauncher.util.minSDK
import com.neoapps.neolauncher.util.prefs
import com.neoapps.neolauncher.wallpaper.WallpaperColorsCompat
import com.neoapps.neolauncher.wallpaper.WallpaperManagerCompat

@Composable
fun OmegaAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val neoTheme by context.prefs.profileNeoTheme.getState()

    val staticColorScheme = rememberDynamicColorScheme(
        seedColor = Color(neoTheme.seedColor),
        isDark = darkTheme,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
        contrastLevel = neoTheme.contrast,
        isAmoled = neoTheme.blackOnDark,
        style = PaletteStyle.entries[neoTheme.paletteStyle],
    )

    MaterialTheme(
        colorScheme = when {
            neoTheme.dynamicColor && darkTheme && neoTheme.blackOnDark && minSDK(Build.VERSION_CODES.S)
                 -> dynamicBlackColorScheme(context)

            neoTheme.dynamicColor && darkTheme && minSDK(Build.VERSION_CODES.S)
                 -> dynamicDarkColorScheme(context)

            neoTheme.dynamicColor && minSDK(Build.VERSION_CODES.S)
                 -> dynamicLightColorScheme(context)

            else -> staticColorScheme
        },
        content = content,
    )
}

@RequiresApi(Build.VERSION_CODES.S)
fun dynamicBlackColorScheme(context: Context) = dynamicDarkColorScheme(context).copy(
    background = Color.Black,
    surfaceContainerLowest = Color.Black,
)

@Composable
fun wallpaperSupportsDarkTheme(): Boolean {
    val wallpaperManager = WallpaperManagerCompat.INSTANCE.get(LocalContext.current)
    var supportsDarkTheme by remember { mutableStateOf(wallpaperManager.supportsDarkTheme) }

    DisposableEffect(wallpaperManager) {
        val listener = object : WallpaperManagerCompat.OnColorsChangedListenerCompat {
            override fun onColorsChanged(colors: WallpaperColorsCompat?, which: Int) {
                supportsDarkTheme = wallpaperManager.supportsDarkTheme
            }
        }
        wallpaperManager.addOnChangeListener(listener)
        onDispose { wallpaperManager.removeOnChangeListener(listener) }
    }
    return supportsDarkTheme
}
