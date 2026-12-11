/*
 * This file is part of Omega Launcher
 * Copyright (c) 2022   Omega Launcher Team
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.neoapps.neolauncher.allapps

import android.content.Context
import com.android.launcher3.R
import com.android.launcher3.model.data.ItemInfo
import com.neoapps.neolauncher.groups.category.DrawerContent
import com.neoapps.neolauncher.groups.category.DrawerGroup
import com.neoapps.neolauncher.groups.category.DrawerPage
import com.neoapps.neolauncher.util.prefs
import java.util.function.Predicate

class AllAppsTabs(private val context: Context) : Iterable<AllAppsTabs.Tab> {

    val tabs = ArrayList<Tab>()
    val count get() = tabs.size

    var content = DrawerContent()
        private set

    var hasWorkApps = false
        set(value) {
            if (value != field) {
                field = value
                reloadTabs()
            }
        }

    init {
        reloadTabs()
    }

    fun reloadTabs() {
        tabs.clear()
        content = context.prefs.resolveDrawerContent(hasWorkApps)
        content.pages.mapTo(tabs) { page ->
            Tab(
                name = page.title ?: context.getString(R.string.apps_label),
                matcher = page.matcher,
                isWork = page.isWork,
                group = page.group,
                page = page,
            )
        }
    }

    override fun iterator(): Iterator<Tab> {
        return tabs.iterator()
    }

    operator fun get(index: Int) = tabs[index]

    open class Tab(
        val name: String,
        val matcher: Predicate<ItemInfo>?,
        val isWork: Boolean = false,
        val group: DrawerGroup? = null,
        val page: DrawerPage? = null,
    )
}
