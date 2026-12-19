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

package com.neoapps.neolauncher.groups.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.launcher3.R
import com.android.launcher3.util.ComponentKey
import com.neoapps.neolauncher.compose.components.BaseDialog
import com.neoapps.neolauncher.compose.components.DialogNegativeButton
import com.neoapps.neolauncher.compose.components.DialogPositiveButton
import com.neoapps.neolauncher.compose.components.ListItemWithRadioButton
import com.neoapps.neolauncher.compose.components.preferences.BasePreference
import com.neoapps.neolauncher.compose.pages.AppSelectionPage
import com.neoapps.neolauncher.compose.pages.ColorSelectionDialog
import com.neoapps.neolauncher.flowerpot.Flowerpot
import com.neoapps.neolauncher.groups.AppGroupsManager
import com.neoapps.neolauncher.groups.category.DrawerGroup
import com.neoapps.neolauncher.groups.category.ExclusionScope
import com.neoapps.neolauncher.groups.category.GroupId
import com.neoapps.neolauncher.groups.category.GroupKind
import com.neoapps.neolauncher.groups.category.Presentation
import com.neoapps.neolauncher.preferences.NeoPrefs
import com.neoapps.neolauncher.theme.AccentColorOption
import com.neoapps.neolauncher.theme.GroupItemShape

@Composable
fun EditGroupBottomSheet(
    groupId: GroupId? = null,
    presentation: Presentation = Presentation.PAGE,
    kind: GroupKind = GroupKind.MANUAL,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val res = LocalResources.current
    val prefs = NeoPrefs.getInstance()
    val store = prefs.drawerAppGroupsManager
    val keyboardController = LocalSoftwareKeyboardController.current
    val openDialog = remember { mutableStateOf(false) }
    val confirmDelete = remember { mutableStateOf(false) }
    val group = remember(groupId) {
        groupId?.let { store.get(it) } ?: when (presentation) {
            Presentation.CARD -> store.newCard()
            Presentation.PAGE -> store.newPage(
                kind = kind,
                potName = if (kind == GroupKind.FLOWERPOT) Flowerpot.Source.DEFAULT_POT else null,
            )
        }
    }
    val isNew = groupId == null

    var title by remember { mutableStateOf(group.title.orEmpty()) }
    var isHidden by remember { mutableStateOf(group.hideMembers) }
    var potName by remember { mutableStateOf(group.potName.orEmpty()) }
    var color by remember {
        mutableStateOf(
            AccentColorOption.CustomColor(
                group.color ?: prefs.profileNeoTheme.getValue().getColor()
            ).toString()
        )
    }
    val selectedApps = remember { mutableStateListOf(*group.members.toTypedArray()) }
    val pages = remember(groupId) { store.pages() }
    var containerId by remember { mutableStateOf(group.containerId) }
    val tabPicker = remember { mutableStateOf(false) }

    var cornerRadius = 16.dp
    if (prefs.profileWindowCornerRadius.getValue() > -1) {
        cornerRadius = prefs.profileWindowCornerRadius.getValue().dp
    }

    val colorPicker = remember { mutableStateOf(false) }
    val summary = res.getQuantityString(
        R.plurals.tab_apps_count,
        selectedApps.size,
        selectedApps.size
    )

    LazyColumn(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 16.dp)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.systemBars),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier
                    .fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                ),
                keyboardOptions = KeyboardOptions.Default.copy(
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = {
                    keyboardController?.hide()
                }),
                shape = MaterialTheme.shapes.large,
                label = {
                    Text(
                        text = stringResource(id = R.string.name),
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                isError = title.isEmpty()
            )
        }
        item {
            when (group.kind) {
                GroupKind.FLOWERPOT -> {
                    BasePreference(
                        titleId = R.string.pref_appcategorization_flowerpot_title,
                        summary = Flowerpot.Source.displayName(context, potName),
                        startWidget = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_category),
                                contentDescription = null,
                            )
                        },
                        endWidget = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_arrow_right_page),
                                contentDescription = null,
                            )
                        },
                        index = 0,
                        groupSize = 2
                    ) { openDialog.value = true }

                    if (openDialog.value) {
                        BaseDialog(openDialogCustom = openDialog) {
                            Card(
                                shape = MaterialTheme.shapes.extraLarge,
                                modifier = Modifier.padding(8.dp),
                                elevation = CardDefaults.elevatedCardElevation(8.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                FlowerpotCategoryPage(selectedCategory = potName) {
                                    potName = it
                                    openDialog.value = false
                                }
                            }
                        }
                    }
                }

                GroupKind.MAIN      -> {
                    BasePreference(
                        titleId = R.string.title__drawer_hide_apps,
                        summary = summary,
                        startWidget = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_apps),
                                contentDescription = null,
                            )
                        },
                        endWidget = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_arrow_right_page),
                                contentDescription = null,
                            )
                        },
                        index = 0,
                        groupSize = 2
                    ) { openDialog.value = true }

                    if (openDialog.value) {
                        BaseDialog(openDialogCustom = openDialog) {
                            Card(
                                shape = MaterialTheme.shapes.extraLarge,
                                modifier = Modifier.padding(8.dp),
                                elevation = CardDefaults.elevatedCardElevation(8.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                GroupAppSelection(
                                    selectedApps = prefs.drawerHiddenAppSet.getValue(),
                                ) {
                                    prefs.drawerHiddenAppSet.setValue(it)
                                    openDialog.value = false
                                }
                            }
                        }
                    }
                }

                GroupKind.MANUAL    -> {
                    BasePreference(
                        titleId = R.string.tab_manage_apps,
                        summary = summary,
                        startWidget = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_apps),
                                contentDescription = null,
                            )
                        },
                        endWidget = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_arrow_right_page),
                                contentDescription = null,
                            )
                        },
                        index = 0,
                        groupSize = 3
                    ) { openDialog.value = true }
                    if (group.isCard) {
                        Spacer(modifier = Modifier.height(4.dp))
                        BasePreference(
                            titleId = R.string.tab_show_on,
                            summary = pages.firstOrNull { it.id == containerId }?.title
                                ?: stringResource(id = R.string.apps_label),
                            startWidget = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_folder_outline),
                                    contentDescription = null,
                                )
                            },
                            endWidget = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_arrow_right_page),
                                    contentDescription = null,
                                )
                            },
                            index = 1,
                            groupSize = 3
                        ) { tabPicker.value = true }

                        if (tabPicker.value) {
                            BaseDialog(openDialogCustom = tabPicker) {
                                Card(
                                    shape = MaterialTheme.shapes.extraLarge,
                                    modifier = Modifier.padding(8.dp),
                                    elevation = CardDefaults.elevatedCardElevation(8.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    PageSelection(
                                        pages = pages,
                                        store = store,
                                        selectedId = containerId,
                                    ) {
                                        containerId = it
                                        tabPicker.value = false
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    BasePreference(
                        titleId = if (group.isCard) R.string.tab_hide_from_tab else R.string.tab_hide_from_main,
                        startWidget = {
                            Icon(
                                painter = painterResource(id = R.drawable.tab_hide_from_main),
                                contentDescription = null,
                            )
                        },
                        endWidget = {
                            Switch(
                                modifier = Modifier
                                    .height(24.dp),
                                checked = isHidden,
                                onCheckedChange = {
                                    isHidden = it
                                }
                            )
                        },
                        onClick = { isHidden = !isHidden },
                        index = if (group.isCard) 2 else 1,
                        groupSize = 3
                    )

                    if (openDialog.value) {
                        BaseDialog(openDialogCustom = openDialog) {
                            Card(
                                shape = MaterialTheme.shapes.extraLarge,
                                modifier = Modifier.padding(8.dp),
                                elevation = CardDefaults.elevatedCardElevation(8.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                GroupAppSelection(
                                    selectedApps = selectedApps.map { it.toString() }.toSet(),
                                ) {
                                    val components =
                                        it.mapNotNull { key -> ComponentKey.fromString(key) }
                                    selectedApps.clear()
                                    selectedApps.addAll(components)
                                }
                            }
                        }
                    }
                }

                GroupKind.PROFILE   -> Unit
            }
            if (group.isPage && group.kind != GroupKind.MAIN && group.kind != GroupKind.PROFILE) {
                Spacer(modifier = Modifier.height(4.dp))
                BasePreference(
                    titleId = R.string.tab_color,
                    startWidget = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_color_donut),
                            contentDescription = "",
                            modifier = Modifier.size(24.dp),
                            tint = Color(AccentColorOption.fromString(color).accentColor)
                        )
                    },
                    index = 2,
                    groupSize = 3
                ) {
                    colorPicker.value = true
                }
                if (colorPicker.value) {
                    BaseDialog(openDialogCustom = colorPicker) {
                        Card(
                            shape = MaterialTheme.shapes.extraLarge,
                            modifier = Modifier.padding(8.dp),
                            elevation = CardDefaults.elevatedCardElevation(8.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            ColorSelectionDialog(
                                defaultColor = color,
                                onCancel = {
                                    colorPicker.value = false
                                },
                                onSave = {
                                    color = it
                                    colorPicker.value = false
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isNew && group.kind == GroupKind.MANUAL) {
                    DialogNegativeButton(
                        cornerRadius = cornerRadius,
                        textId = R.string.delete,
                        onClick = { confirmDelete.value = true }
                    )
                }
                Spacer(Modifier.weight(1f))
                DialogNegativeButton(
                    cornerRadius = cornerRadius,
                    onClick = onClose
                )
                DialogPositiveButton(
                    cornerRadius = cornerRadius,
                    textId = R.string.tab_bottom_sheet_save,
                    onClick = {
                        val updated = group.copy(
                            title = title,
                            color = AccentColorOption.fromString(color).accentColor,
                            potName = if (group.kind == GroupKind.FLOWERPOT) potName else group.potName,
                            members = if (group.kind == GroupKind.MANUAL) selectedApps.toSet()
                            else group.members,
                            hideMembers = if (group.kind == GroupKind.MANUAL) isHidden
                            else group.hideMembers,
                            exclusionScope = if (group.kind == GroupKind.MANUAL && group.isPage) {
                                if (isHidden) ExclusionScope.GLOBAL else ExclusionScope.PAGE
                            } else {
                                group.exclusionScope
                            },
                            containerId = if (group.isCard) containerId else group.containerId,
                        )
                        if (isNew) store.add(updated) else store.update(updated)
                        onClose()
                    }
                )
            }
            if (confirmDelete.value) {
                BaseDialog(openDialogCustom = confirmDelete) {
                    DeleteGroupConfirmDialog(
                        name = title,
                        isCard = group.isCard,
                        cornerRadius = cornerRadius,
                        onDismiss = { confirmDelete.value = false },
                        onConfirm = {
                            confirmDelete.value = false
                            store.remove(group.id)
                            onClose()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DeleteGroupConfirmDialog(
    name: String,
    isCard: Boolean,
    cornerRadius: Dp,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val fallbackName = stringResource(
        id = if (isCard) R.string.app_categorization_folders else R.string.apps_label
    )
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.padding(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(
                    id = R.string.tab_delete_confirm_title,
                    name.ifBlank { fallbackName }
                ),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = stringResource(
                    id = if (isCard) R.string.tab_delete_confirm_card
                    else R.string.tab_delete_confirm_page
                ),
                style = MaterialTheme.typography.titleMedium
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DialogNegativeButton(
                    cornerRadius = cornerRadius,
                    onClick = onDismiss
                )
                DialogPositiveButton(
                    cornerRadius = cornerRadius,
                    textId = R.string.delete,
                    onClick = onConfirm
                )
            }
        }
    }
}

@Composable
private fun PageSelection(
    pages: List<DrawerGroup>,
    store: AppGroupsManager,
    selectedId: GroupId?,
    onSelect: (GroupId) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .padding(vertical = 8.dp)
            .heightIn(max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        itemsIndexed(pages, key = { _, page -> page.id }) { index, page ->
            ListItemWithRadioButton(
                title = page.title ?: stringResource(id = R.string.apps_label),
                summary = store.summary(page),
                selected = page.id == selectedId,
                shape = GroupItemShape(index, pages.lastIndex),
                onClick = { onSelect(page.id) },
            )
        }
    }
}

@Composable
fun GroupAppSelection(
    selectedApps: Set<String>,
    onSave: (Set<String>) -> Unit,
) {
    var selected: Set<String> by remember {
        mutableStateOf(selectedApps)
    }
    val pageTitle = stringResource(id = R.string.selected_apps, selected.size)
    AppSelectionPage(
        pageTitle = pageTitle,
        selectedApps = selected,
        pluralTitleId = R.string.selected_apps,
        onSave = {
            selected = it
            onSave(it)
        }
    )
}
