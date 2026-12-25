/*
 * This file is part of Neo Launcher
 * Copyright (c) 2023   Neo Launcher Team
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

package com.neoapps.neolauncher.groups.category

import android.content.Context
import com.android.launcher3.AbstractFloatingView
import com.android.launcher3.Launcher
import com.android.launcher3.R
import com.android.launcher3.allapps.AllAppsStore
import com.android.launcher3.allapps.AlphabeticalAppsList
import com.android.launcher3.model.IModelWriter
import com.android.launcher3.model.data.FolderInfo
import com.neoapps.neolauncher.compose.components.ComposeBottomSheet
import com.neoapps.neolauncher.groups.ShortcutInfoComparator
import com.neoapps.neolauncher.groups.ui.EditGroupBottomSheet
import com.neoapps.neolauncher.util.prefs

class DrawerFolderInfo(
    private val group: DrawerGroup,
    apps: AlphabeticalAppsList,
    private val context: Context,
) : FolderInfo() {
    lateinit var appsStore: AllAppsStore

    private val comparator = ShortcutInfoComparator(context)
    private var binding = false

    init {
        id = group.id.hashCode()
        binding = true
        setTitle(group.title ?: context.getString(R.string.default_folder_name), null)
        binding = false
        contents = ArrayList()
        val store = apps.allAppsStore
        group.members.mapNotNullTo(contents) { key ->
            (store?.getApp(key) ?: apps.apps.find { it.toComponentKey() == key })
                ?.makeWorkspaceItem(context)
        }.sortWith(comparator)
    }

    override fun setTitle(title: CharSequence?, modelWriter: IModelWriter?) {
        super.setTitle(title, modelWriter)
        val newTitle = title?.toString() ?: return
        if (binding || newTitle == group.title) return
        context.prefs.drawerAppGroupsManager.update(group.copy(title = newTitle))
    }

    fun onCloseComplete() = Unit

    fun showEdit(launcher: Launcher) {
        ComposeBottomSheet.show(launcher) {
            EditGroupBottomSheet(group.id) {
                AbstractFloatingView.closeAllOpenViews(launcher)
            }
        }
    }
}
