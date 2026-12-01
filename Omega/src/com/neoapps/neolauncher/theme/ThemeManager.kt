/*
 *  This file is part of Omega Launcher
 *  Copyright (c) 2021   Saul Henriquez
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
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import com.neoapps.neolauncher.neoApp
import com.neoapps.neolauncher.util.SingletonHolder
import com.neoapps.neolauncher.util.ensureOnMainThread
import com.neoapps.neolauncher.util.prefs
import com.neoapps.neolauncher.util.useApplicationContext
import com.neoapps.neolauncher.util.usingNightMode
import com.neoapps.neolauncher.wallpaper.WallpaperColorsCompat
import com.neoapps.neolauncher.wallpaper.WallpaperManagerCompat
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.plus

class ThemeManager(val context: Context) : WallpaperManagerCompat.OnColorsChangedListenerCompat {

    private val app = context.neoApp
    private val cScope = MainScope() + CoroutineName("ThemeManager")
    private val wallpaperManager = WallpaperManagerCompat.INSTANCE.get(context)
    private val listeners = HashSet<ThemeOverride>()
    private val prefs = context.prefs
    private var theme = prefs.profileNeoTheme.getValue()
    private var usingNightMode = context.resources.configuration.usingNightMode
        set(value) {
            if (field != value) {
                field = value
                updateTheme()
            }
        }

    val displayName: String
        get() = theme.themeSummary(context)

    init {
        updateTheme()
        wallpaperManager.addOnChangeListener(this)
    }

    fun addOverride(themeOverride: ThemeOverride) {
        synchronized(listeners) {
            removeDeadListeners()
            listeners.add(themeOverride)
        }
        themeOverride.applyTheme(context)
    }

    private fun removeDeadListeners() {
        val it = listeners.iterator()
        while (it.hasNext()) {
            if (!it.next().isAlive) {
                it.remove()
            }
        }
    }

    override fun onColorsChanged(colors: WallpaperColorsCompat?, which: Int) {
        updateTheme()
    }

    private fun updateTheme(accentUpdated: Boolean = false) {
        val newTheme = prefs.profileNeoTheme.getValue()
        if (newTheme == theme && !accentUpdated) return
        theme = newTheme
        // TODO no listeners are added for now, either we keep this logic and use it in all classes or just use reloadActivities
        reloadActivities(forceUpdate = accentUpdated)
        synchronized(listeners) {
            removeDeadListeners()
            listeners.forEach { it.onThemeChanged(theme) }
        }
    }

    private fun reloadActivities(forceUpdate: Boolean) {
        HashSet(app.activityHandler.activities).forEach {
            if (it is ThemeableActivity) {
                it.onThemeChanged(forceUpdate)
            } else {
                it.recreate()
            }
        }
    }

    fun updateNightMode(newConfig: Configuration) {
        usingNightMode = newConfig.usingNightMode
    }

    // TODO make all activities (including the desktop one) apply the chosen theme
    interface ThemeableActivity {
        var currentTheme: Int
        var currentAccent: Int
        fun onThemeChanged(forceUpdate: Boolean = false)
    }

    val isDarkTheme
        get() = when (theme.nightMode) {
            AppCompatDelegate.MODE_NIGHT_NO  -> false
            AppCompatDelegate.MODE_NIGHT_YES -> true
            else                             -> context.isNightMode()
        }

    companion object :
        SingletonHolder<ThemeManager, Context>(ensureOnMainThread(useApplicationContext(::ThemeManager)))
}

val Context.isBlackTheme: Boolean
    get() = prefs.profileNeoTheme.getValue().blackOnDark && isDarkTheme

val Context.isDarkTheme: Boolean
    get() =
        when (prefs.profileNeoTheme.getValue().nightMode) {
            AppCompatDelegate.MODE_NIGHT_NO  -> false
            AppCompatDelegate.MODE_NIGHT_YES -> true
            else                             -> isNightMode()
        }

fun Context.isNightMode() =
    resources?.configuration?.uiMode?.and(Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES