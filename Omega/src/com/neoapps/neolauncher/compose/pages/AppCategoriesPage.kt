/*
 * This file is part of Neo Launcher
 * Copyright (c) 2022   Neo Launcher Team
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

package com.neoapps.neolauncher.compose.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.android.launcher3.R
import com.neoapps.neolauncher.compose.components.BaseDialog
import com.neoapps.neolauncher.compose.components.SegmentedTabButton
import com.neoapps.neolauncher.compose.components.ViewWithActionBar
import com.neoapps.neolauncher.compose.components.preferences.PreferenceBuilder
import com.neoapps.neolauncher.compose.components.preferences.StringSelectionPrefDialogUI
import com.neoapps.neolauncher.compose.icons.Phosphor
import com.neoapps.neolauncher.compose.icons.phosphor.Folder
import com.neoapps.neolauncher.compose.icons.phosphor.TagSimple
import com.neoapps.neolauncher.compose.icons.phosphor.X
import com.neoapps.neolauncher.groups.AppGroupsManager
import com.neoapps.neolauncher.groups.category.CategoryMode
import com.neoapps.neolauncher.groups.category.DrawerGroup
import com.neoapps.neolauncher.groups.category.GroupId
import com.neoapps.neolauncher.groups.category.GroupKind
import com.neoapps.neolauncher.groups.category.Presentation
import com.neoapps.neolauncher.groups.ui.EditGroupBottomSheet
import com.neoapps.neolauncher.groups.ui.GroupItem
import com.neoapps.neolauncher.groups.ui.SelectTabBottomSheet
import com.neoapps.neolauncher.preferences.NeoPrefs
import com.neoapps.neolauncher.preferences.StringSelectionPref
import com.neoapps.neolauncher.theme.GroupItemShape
import com.neoapps.neolauncher.util.Config
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppCategoriesPage() {
    val coroutineScope = rememberCoroutineScope()
    val prefs = NeoPrefs.getInstance()
    val manager = remember { prefs.drawerAppGroupsManager }

    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    )

    val openDialog = remember { mutableStateOf(false) }
    var dialogPref by remember { mutableStateOf<Any?>(null) }

    var rows by remember { mutableStateOf(loadAppGroups(manager)) }

    fun refresh() {
        rows = loadAppGroups(manager)
    }

    var mode by remember { mutableStateOf(manager.snapshot.categoryMode) }
    var newPresentation by remember { mutableStateOf(Presentation.PAGE) }
    var newKind by remember { mutableStateOf(GroupKind.MANUAL) }
    var editGroupId by remember { mutableStateOf<GroupId?>(null) }

    var sheetChanger by rememberSaveable { mutableIntStateOf(Config.BS_NONE) }

    fun hideSheet() {
        coroutineScope.launch {
            scaffoldState.bottomSheetState.hide()
            sheetChanger = Config.BS_NONE
        }
    }

    if (scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded) {
        DisposableEffect(Unit) {
            onDispose { sheetChanger = Config.BS_NONE }
        }
    }

    val lazyListState = rememberLazyListState()

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = 0.dp,
        sheetContent = {
            when (sheetChanger) {
                Config.BS_SELECT_TAB_TYPE -> SelectTabBottomSheet { presentation, kind ->
                    newPresentation = presentation
                    newKind = kind
                    sheetChanger = Config.BS_CREATE_GROUP
                }

                Config.BS_CREATE_GROUP    -> EditGroupBottomSheet(
                    groupId = null,
                    presentation = newPresentation,
                    kind = newKind,
                ) {
                    refresh()
                    hideSheet()
                }

                Config.BS_EDIT_GROUP      -> editGroupId?.let { groupId ->
                    EditGroupBottomSheet(groupId) {
                        refresh()
                        hideSheet()
                    }
                }
            }
        }
    ) {
        ViewWithActionBar(
            modifier = Modifier.padding(it),
            title = stringResource(id = R.string.title__drawer_categorization),
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        sheetChanger = Config.BS_SELECT_TAB_TYPE
                        coroutineScope.launch {
                            if (scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded) {
                                scaffoldState.bottomSheetState.hide()
                            } else {
                                scaffoldState.bottomSheetState.expand()
                            }
                        }
                    },
                    modifier = Modifier.padding(16.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(id = R.string.title_create),
                    )
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = paddingValues.calculateTopPadding(),
                        bottom = paddingValues.calculateBottomPadding(),
                        start = 8.dp,
                        end = 8.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.app_categorization_mode),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = MaterialTheme.shapes.extraLarge,
                        )
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                ) {
                    CategoryMode.entries.forEach { entry ->
                        SegmentedTabButton(
                            text = entry.label(),
                            icon = entry.icon(),
                            selected = {
                                mode == entry
                            },
                            onClick = {
                                mode = entry
                                manager.setMode(entry)
                            },
                        )
                    }
                }

                PreferenceBuilder(
                    prefs.drawerSeparateWorkApps,
                    { pref: Any ->
                        dialogPref = pref
                        openDialog.value = true
                    },
                    0, 1
                )

                Text(
                    text = stringResource(id = R.string.pref_app_groups_edit_tip),
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    state = lazyListState,
                ) {
                    itemsIndexed(rows, key = { _, row -> row.group.id }) { index, row ->
                        val item = row.group

                        GroupItem(
                            title = item.title ?: stringResource(id = R.string.apps_label),
                            summary = manager.summary(item),
                            modifier = Modifier
                                .padding(start = if (item.isCard) 24.dp else 0.dp)
                                .clip(GroupItemShape(index, rows.lastIndex)),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            badge = item.badgeRes?.let { stringResource(id = it) },
                            enabled = item.enabled,
                            canMoveUp = row.canMoveUp,
                            canMoveDown = row.canMoveDown,
                            onEnabledChange = {
                                manager.update(item.copy(enabled = !item.enabled))
                                refresh()
                            },
                            onMoveUp = {
                                manager.move(item.id, -1)
                                refresh()
                            },
                            onMoveDown = {
                                manager.move(item.id, 1)
                                refresh()
                            },
                            onClick = {
                                coroutineScope.launch {
                                    editGroupId = item.id
                                    sheetChanger = Config.BS_EDIT_GROUP
                                    scaffoldState.bottomSheetState.expand()
                                }
                            },
                        )
                    }
                }
            }

            if (openDialog.value) {
                BaseDialog(openDialogCustom = openDialog) {
                    when (dialogPref) {
                        is StringSelectionPref -> StringSelectionPrefDialogUI(
                            pref = dialogPref as StringSelectionPref,
                            openDialogCustom = openDialog
                        )

                        else                   -> {}
                    }
                }
            }
        }
    }
}

private fun loadAppGroups(manager: AppGroupsManager): List<GroupRow> = manager.tree().let { tree ->
    tree.flatMapIndexed { pageIndex, (page, cards) ->
        buildList {
            add(
                GroupRow(
                    group = page,
                    canMoveUp = pageIndex > 0,
                    canMoveDown = pageIndex < tree.lastIndex,
                )
            )
            cards.forEachIndexed { cardIndex, card ->
                add(
                    GroupRow(
                        group = card,
                        canMoveUp = cardIndex > 0,
                        canMoveDown = cardIndex < cards.lastIndex,
                    )
                )
            }
        }
    }
}

@Composable
private fun CategoryMode.label(): String = when (this) {
    CategoryMode.NONE             -> stringResource(id = R.string.none)
    CategoryMode.TABS             -> stringResource(id = R.string.app_categorization_tabs)
    CategoryMode.TABS_AND_FOLDERS -> stringResource(id = R.string.app_categorization_tabs_folders)
}

@Composable
private fun CategoryMode.icon(): ImageVector = when (this) {
    CategoryMode.NONE             -> Phosphor.X
    CategoryMode.TABS             -> Phosphor.TagSimple
    CategoryMode.TABS_AND_FOLDERS -> Phosphor.Folder
}

private data class GroupRow(
    val group: DrawerGroup,
    val canMoveUp: Boolean,
    val canMoveDown: Boolean,
)

private val DrawerGroup.badgeRes: Int?
    get() = when {
        isCard  -> R.string.app_categorization_folders
        isSmart -> R.string.tab_type_smart
        else    -> null
    }
