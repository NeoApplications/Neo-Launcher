/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.launcher3.widgetpicker.ui.fullcatalog.screens.landing

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.android.launcher3.widgetpicker.shared.model.PickableWidget
import com.android.launcher3.widgetpicker.shared.model.WidgetAppId
import com.android.launcher3.widgetpicker.ui.CreateButtonProvider
import com.android.launcher3.widgetpicker.ui.WidgetInteractionInfo
import com.android.launcher3.widgetpicker.ui.WidgetInteractionSource
import com.android.launcher3.widgetpicker.ui.components.WidgetsGrid
import com.android.launcher3.widgetpicker.ui.components.WidgetsSearchBar
import com.android.launcher3.widgetpicker.ui.fullcatalog.screens.landing.LandingScreenDimensions.TopSearchRowItemSpacing
import com.android.launcher3.widgetpicker.ui.fullcatalog.screens.landing.LandingScreenDimensions.WEIGHT_FILL_REMAINING_SPACE

/**
 * View displayed when user opens the full catalog of widgets in widget picker.
 *
 * @param isCompact indicates whether to show the compact single pane layout or the two pane layout.
 * @param onEnterSearchMode callback for when user focuses on the search bar.
 * @param onWidgetInteraction callback for when user interacts with a widget.
 * @param showDragShadow indicates whether to show the drag shadow when user long presses on a
 *   widget to drag it.
 * @param createButtonProvider can be invoked to inject a button for widget creation.
 * @param viewModel the view model backing the state and data for the landing screen.
 * @param supportsDragAndDrop indicates whether drag and drop is supported.
 */
@Composable
fun LandingScreen(
    isCompact: Boolean,
    onEnterSearchMode: () -> Unit,
    onWidgetInteraction: (WidgetInteractionInfo) -> Unit,
    showDragShadow: Boolean,
    createButtonProvider: CreateButtonProvider,
    viewModel: LandingScreenViewModel,
    supportsDragAndDrop: Boolean = true,
) {
    val browseState = viewModel.browseWidgetsState

    val currentState  = SavedLandingState(viewModel.selectedPersonalAppId, viewModel.selectedWorkAppId)
    val restoredState = rememberSaveable(currentState) { currentState }

    LaunchedEffect(restoredState) {
        viewModel.restoreSelectedApps(restoredState.personalAppId, restoredState.workAppId)
    }

    if (browseState is BrowseWidgetsState.Data) {
        val topSearchRow: @Composable () -> Unit =
            remember(viewModel.customWidget) {
                {
                    TopSearchRow(
                        widget = viewModel.customWidget,
                        createButtonProvider = createButtonProvider,
                        resetSectionSelections = viewModel::resetSelections,
                        onEnterSearchMode = onEnterSearchMode,
                        onWidgetInteraction = onWidgetInteraction,
                    )
                }
            }

        LandingScreen(
            isCompact = isCompact,
            selectedSubSection = viewModel.selectedSubSection,
            searchBarContent = topSearchRow,
            featuredWidgetsState = viewModel.featuredWidgetsState,
            featuredWidgetPreviewsState = viewModel.featuredWidgetPreviewsState,
            widgetAppIconsState = viewModel.appIconsState,
            browseWidgetsState = browseState,
            personalWidgetPreviewsState = viewModel.personalWidgetsPreviewsState,
            workWidgetPreviewsState = viewModel.workWidgetsPreviewState,
            selectedPersonalWidgetAppId = viewModel.selectedPersonalAppId,
            onPersonalWidgetAppToggle = viewModel::onSelectedPersonalAppToggle,
            selectedWorkWidgetAppId = viewModel.selectedWorkAppId,
            onWorkWidgetAppToggle = viewModel::onSelectedWorkAppToggle,
            onWidgetInteraction = onWidgetInteraction,
            showDragShadow = showDragShadow,
            supportsDragAndDrop = supportsDragAndDrop,
            onSelectedSubSectionChange = viewModel::onSelectedSubSectionChange,
        )
    }
}

@Composable
private fun TopSearchRow(
    widget: PickableWidget?,
    createButtonProvider: CreateButtonProvider,
    resetSectionSelections: () -> Unit,
    onEnterSearchMode: () -> Unit,
    onWidgetInteraction: (WidgetInteractionInfo) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.weight(WEIGHT_FILL_REMAINING_SPACE)) {
            WidgetsSearchBar(
                text = "",
                isSearching = false,
                onSearch = {},
                onToggleSearchMode = { enter ->
                    if (enter) {
                        resetSectionSelections()
                        onEnterSearchMode()
                    }
                },
                modifier = Modifier.fillMaxWidth().animateContentSize(),
            )
        }
        widget?.let {
            Spacer(modifier = Modifier.width(TopSearchRowItemSpacing))
            createButtonProvider.CreateButton(
                modifier = Modifier,
                onClick = {
                    onWidgetInteraction(
                        WidgetInteractionInfo.WidgetAddInfo(
                            source = WidgetInteractionSource.CREATE_BUTTON,
                            widgetInfo = widget.widgetInfo,
                        )
                    )
                },
            )
        }
    }
}

@Composable
private fun LandingScreen(
    isCompact: Boolean,
    selectedSubSection: LandingScreenSubSection,
    searchBarContent: @Composable () -> Unit,
    featuredWidgetsState: FeaturedWidgetsState,
    featuredWidgetPreviewsState: PreviewsState,
    widgetAppIconsState: AppIconsState,
    browseWidgetsState: BrowseWidgetsState.Data,
    personalWidgetPreviewsState: PreviewsState,
    workWidgetPreviewsState: PreviewsState,
    selectedPersonalWidgetAppId: WidgetAppId?,
    onPersonalWidgetAppToggle: (WidgetAppId?) -> Unit,
    selectedWorkWidgetAppId: WidgetAppId?,
    onWorkWidgetAppToggle: (WidgetAppId?) -> Unit,
    onWidgetInteraction: (WidgetInteractionInfo) -> Unit,
    showDragShadow: Boolean,
    supportsDragAndDrop: Boolean = true,
    onSelectedSubSectionChange: (LandingScreenSubSection) -> Unit,
) {
    val featuredWidgetsContent: @Composable () -> Unit = {
        // Show featured widgets only once previews are available. Since we bind them only once the
        // animations for the landing screen are complete, we don't want to do extra work of
        // rendering placeholders and instead show previews as soon as they are available.
        if (featuredWidgetPreviewsState.previews.isNotEmpty()) {
            WidgetsGrid(
                modifier = Modifier.fillMaxSize().wrapContentSize(),
                widgetSizeGroups = featuredWidgetsState.sizeGroups,
                showAllWidgetDetails = false,
                previews = featuredWidgetPreviewsState.previews,
                appIcons = widgetAppIconsState.icons,
                onWidgetInteraction = onWidgetInteraction,
                showDragShadow = showDragShadow,
                supportsDragAndDrop = supportsDragAndDrop,
                widgetInteractionSource = WidgetInteractionSource.FEATURED,
            )
        }
    }

    when {
        isCompact ->
            LandingScreenSinglePane(
                selectedSubSection = selectedSubSection,
                searchBarContent = searchBarContent,
                featuredWidgetsContent = featuredWidgetsContent,
                widgetAppIconsState = widgetAppIconsState,
                browseWidgetsState = browseWidgetsState,
                personalWidgetPreviewsState = personalWidgetPreviewsState,
                workWidgetPreviewsState = workWidgetPreviewsState,
                selectedPersonalWidgetAppId = selectedPersonalWidgetAppId,
                onPersonalWidgetAppToggle = onPersonalWidgetAppToggle,
                selectedWorkWidgetAppId = selectedWorkWidgetAppId,
                onWorkWidgetAppToggle = onWorkWidgetAppToggle,
                onWidgetInteraction = onWidgetInteraction,
                showDragShadow = showDragShadow,
                supportsDragAndDrop = supportsDragAndDrop,
                onSelectedSubSectionChange = onSelectedSubSectionChange,
            )

        else ->
            LandingScreenTwoPane(
                selectedSubSection = selectedSubSection,
                searchBar = searchBarContent,
                featuredWidgets = featuredWidgetsContent,
                featuredWidgetsCount = featuredWidgetsState.widgetsCount,
                featuredShortcutsCount = featuredWidgetsState.shortcutsCount,
                widgetAppIconsState = widgetAppIconsState,
                browseWidgetsState = browseWidgetsState,
                personalWidgetPreviewsState = personalWidgetPreviewsState,
                workWidgetPreviewsState = workWidgetPreviewsState,
                selectedPersonalWidgetAppId = selectedPersonalWidgetAppId,
                onPersonalWidgetAppToggle = onPersonalWidgetAppToggle,
                selectedWorkWidgetAppId = selectedWorkWidgetAppId,
                onWorkWidgetAppToggle = onWorkWidgetAppToggle,
                onWidgetInteraction = onWidgetInteraction,
                showDragShadow = showDragShadow,
                supportsDragAndDrop = supportsDragAndDrop,
                onSelectedSubSectionChange = onSelectedSubSectionChange,
            )
    }
}

private object LandingScreenDimensions {
    val TopSearchRowItemSpacing = 8.dp

    const val WEIGHT_FILL_REMAINING_SPACE = 1f
}
