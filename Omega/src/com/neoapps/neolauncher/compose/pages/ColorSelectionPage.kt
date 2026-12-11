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

package com.neoapps.neolauncher.compose.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import com.android.launcher3.R
import com.neoapps.neolauncher.compose.components.ColorItem
import com.neoapps.neolauncher.compose.components.DialogNegativeButton
import com.neoapps.neolauncher.compose.components.DialogPositiveButton
import com.neoapps.neolauncher.compose.components.HorizontalPagerPage
import com.neoapps.neolauncher.compose.components.ListItemWithRadioButton
import com.neoapps.neolauncher.compose.components.TabItem
import com.neoapps.neolauncher.compose.components.ViewWithActionBar
import com.neoapps.neolauncher.compose.navigation.LocalPaneNavigator
import com.neoapps.neolauncher.compose.navigation.NeoNavigationSuiteScaffold
import com.neoapps.neolauncher.preferences.PrefKey
import com.neoapps.neolauncher.theme.AccentColorOption
import com.neoapps.neolauncher.theme.GroupItemShape
import com.neoapps.neolauncher.util.blockBorder
import com.neoapps.neolauncher.util.dynamicColors
import com.neoapps.neolauncher.util.prefs
import com.neoapps.neolauncher.util.staticColors
import com.raedapps.alwan.rememberAlwanState
import com.raedapps.alwan.ui.Alwan
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun ColorSelectionPage(prefKey: Preferences.Key<String>) {
    val scope = rememberCoroutineScope()
    val prefs = LocalContext.current.prefs
    val pref = when (prefKey) {
        PrefKey.DESKTOP_FOLDER_BG_COLOR     -> prefs.desktopFolderBackgroundColor
        PrefKey.DESKTOP_FOLDER_STROKE_COLOR -> prefs.desktopFolderStrokeColor
        PrefKey.DOCK_BG_COLOR               -> prefs.dockBackgroundColor
        PrefKey.DRAWER_BG_COLOR             -> prefs.drawerBackgroundColor
        else                                -> prefs.notificationBackground // PrefKey.NOTIFICATION_DOTS_COLOR
    }
    val paneNavigator = LocalPaneNavigator.current
    val currentAccentColor = remember { mutableStateOf(pref.getValue()) }
    val dynamicColors = dynamicColors
    val presetColors = staticColors
    val coroutineScope = rememberCoroutineScope()

    val tabs = persistentListOf(
        TabItem(title = R.string.color_presets, icon = R.drawable.ic_setting) {
            PresetsPage(
                presetColors = presetColors,
                onSelectColor = { currentAccentColor.value = it },
                isColorSelected = { it == currentAccentColor.value }
            )
        },
        TabItem(title = R.string.custom, icon = R.drawable.ic_color_donut) {
            CustomPage(
                initialColor = Color(AccentColorOption.fromString(currentAccentColor.value).accentColor),
                onSelectColor = {
                    currentAccentColor.value = it
                }
            )
        },
        TabItem(title = R.string.color_dynamic, icon = R.drawable.ic_paint_bucket) {
            DynamicPage(
                dynamicColors = dynamicColors,
                onSelectColor = { currentAccentColor.value = it },
                isColorSelected = { it == currentAccentColor.value }
            )
        }
    )
    val defaultTabIndex = when {
        presetColors.any { it.toString() == currentAccentColor.value }  -> 0
        dynamicColors.any { it.toString() == currentAccentColor.value } -> 2
        else                                                            -> 1
    }
    val pagerState = rememberPagerState(initialPage = defaultTabIndex, pageCount = { tabs.size })

    ViewWithActionBar(
        title = stringResource(pref.titleId),
        bottomBar = {
            ButtonGroup(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(BottomAppBarDefaults.windowInsets)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(menuState)
                },
            ) {
                val onCancel: () -> Unit = {
                    coroutineScope.launch {
                        paneNavigator.navigateBack(BackNavigationBehavior.PopLatest)
                    }
                }
                val onApply: () -> Unit = {
                    pref.setValue(currentAccentColor.value)
                    coroutineScope.launch {
                        paneNavigator.navigateBack(BackNavigationBehavior.PopLatest)
                    }
                }
                customItem(
                    buttonGroupContent = {
                        DialogNegativeButton(
                            modifier = Modifier
                                .weight(1f),
                            onClick = onCancel
                        )
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            text = { Text(text = stringResource(android.R.string.cancel)) },
                            onClick = {
                                menuState.dismiss()
                                onCancel()
                            },
                        )
                    }
                )
                customItem(
                    buttonGroupContent = {
                        DialogPositiveButton(
                            modifier = Modifier
                                .weight(1f),
                            textId = R.string.button_apply,
                            onClick = onApply
                        )
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.button_apply)) },
                            onClick = {
                                menuState.dismiss()
                                onApply()
                            },
                        )
                    }
                )
            }
        }
    ) { paddingValues ->
        NeoNavigationSuiteScaffold(
            pages = tabs,
            selectedPage = pagerState.currentPage,
            onItemClick = { index ->
                scope.launch {
                    pagerState.animateScrollToPage(index)
                }
            },
            modifier = Modifier.padding(paddingValues),
        ) {
            HorizontalPagerPage(
                pagerState = pagerState,
                tabs = tabs,
                modifier = Modifier
                    .blockBorder()
                    .fillMaxSize(),
                enableScroll = false,
            )
        }
    }
}

@Composable
fun PresetsPage(
    presetColors: List<AccentColorOption>,
    onSelectColor: (String) -> Unit,
    isColorSelected: (String) -> Boolean,
) {
    LazyVerticalGrid(
        modifier = Modifier.fillMaxSize(),
        columns = GridCells.FixedSize(72.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        contentPadding = PaddingValues(12.dp)
    ) {
        itemsIndexed(presetColors) { _, colorOption ->
            ColorItem(
                color = colorOption.accentColor,
                selected = isColorSelected(colorOption.toString()),
                modifier = Modifier.widthIn(0.dp, 64.dp),
                onClick = { onSelectColor(colorOption.toString()) }
            )
        }
    }
}

@Composable
fun CustomPage(
    initialColor: Color,
    onSelectColor: (String) -> Unit,
) {
    val current = rememberAlwanState(initialColor = initialColor)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .height(48.dp)
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(current.color),
            contentAlignment = Alignment.Center
        ) {
            Text(text = Integer.toHexString(current.color.hashCode()), color = Color.White)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.TopCenter
        ) {
            Alwan(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp),
                onColorChanged = {
                    onSelectColor("custom|#${Integer.toHexString(current.color.hashCode())}")
                },
                state = current,
                showAlphaSlider = true,
            )
        }
    }
}

@Composable
fun DynamicPage(
    dynamicColors: List<AccentColorOption>,
    onSelectColor: (String) -> Unit,
    isColorSelected: (String) -> Boolean,
) {
    val lastIndex = dynamicColors.lastIndex
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        itemsIndexed(dynamicColors) { index, option ->
            ListItemWithRadioButton(
                title = stringResource(id = option.displayName),
                startIcon = {
                    ColorItem(
                        color = option.accentColor,
                        selected = false,
                        modifier = Modifier.size(36.dp),
                        onClick = { onSelectColor(option.toString()) }
                    )
                },
                shape = GroupItemShape(index, lastIndex),
                selected = isColorSelected(option.toString()),
                onClick = {
                    onSelectColor(option.toString())
                },
            )
        }
    }
}
