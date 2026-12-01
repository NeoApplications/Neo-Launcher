/*
 *  This file is part of Omega Launcher
 *  Copyright (c) 2021   Omega Launcher Team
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

import androidx.compose.ui.graphics.Color
import com.android.launcher3.R

val presetColors = mapOf(
    0xFF336644 to R.string.color_green,
    0xFF2266BB to R.string.color_blue,
    0xFFBBAADD to R.string.color_purple,
    0xFF4499AA to R.string.color_teal,
    0xFFEE9955 to R.string.color_orange,
    0xFFCCAABB to R.string.color_pink,
    0xFFCC3344 to R.string.color_red,
)

// Light Theme
val LightBackground = Color(0xFFFFFFFF)
val LightOnBackground = Color(0xFF000000)
val LightSurface = Color(0xFFE9ECEF)
val LightOnSurface = Color(0xFF191C1A)
val LightPrimary = Color(0xFF009688)
val LightOnPrimary = Color(0xFF434343)
val LightSurfaceVariant = Color(0xFFE9ECEF)
val LightOnSurfaceVariant = Color(0xFF555555) // use for secondary text
val LightOutline = Color(0xff9d9d9d)

// Dark Theme
val DarkBackground = Color(0xFF212121)
val DarkOnBackground = Color(0xFFFFFFFF)
val DarkSurface = Color(0xff262626)
val DarkOnSurface = Color(0xFFE9ECEF)
val DarkPrimary = Color(0xFF009688)
val DarkOnPrimary = Color(0xffE9E9E9)
val DarkSurfaceVariant = Color(0xFF323639)
val DarkOnSurfaceVariant = Color(0xFFD9D9D9) // use for secondary text
val DarkOutline = Color(0xFFE9E9E9)

// Black Theme
val BlackBackground = Color(0xFF090909)
val BlackOnBackground = Color(0xFFFFFFFF)
val BlackSurface = Color(0xFF212121)
val BlackOnSurface = Color(0xFFE9ECEF)
val BlackPrimary = Color(0xFF009688)
val BlackOnPrimary = Color(0xFFE9E9E9)
val BlackSurfaceVariant = Color(0xFF212121)
val BlackOnSurfaceVariant = Color(0xFFD9D9D9) // use for secondary text
val BlackOutline = Color(0xFFE9E9E9)
