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

package com.android.launcher3.widgetpicker.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.android.launcher3.widgetpicker.ui.theme.WidgetPickerColors

/**
 * An adapter that maps the resource tokens for widget picker colors to the [WidgetPickerColors]
 * accepted by the widget picker module.
 */
@Composable
fun widgetPickerColors(supportsBlurTokens: Boolean, isBlurEnabled: Boolean): WidgetPickerColors {
    val colorScheme = MaterialTheme.colorScheme
    val sheetBackgroundBottomLayer =
        when {
            supportsBlurTokens && isBlurEnabled -> {
                val layerFg = colorScheme.surfaceContainer.copy(alpha = 0.4f)
                val layerBg = colorScheme.surfaceBright.copy(alpha = 0.1f)
                layerFg.compositeOver(layerBg)
            }

            supportsBlurTokens && !isBlurEnabled -> colorScheme.secondaryContainer

            else -> Color.Transparent
        }

    return WidgetPickerColors(
        // Bottom Sheet
        sheetBackground = Color.Transparent,
        sheetBackgroundBottomLayer = sheetBackgroundBottomLayer,
        sheetBackgroundScrim = colorScheme.scrim.copy(alpha = 0.32f),
        dragHandle = colorScheme.outline,
        sheetTitle = colorScheme.onSurface,
        sheetDescription = colorScheme.onSurfaceVariant,

        // Expand collapse list
        expandCollapseIndicatorIcon = colorScheme.onSurfaceVariant,
        expandCollapseIndicatorBackground = colorScheme.surfaceContainerLow,
        expandableListItemsBackground = colorScheme.surfaceContainerHigh,
        expandableListHeaderTitle = colorScheme.onSurface,
        expandableListHeaderSubTitle = colorScheme.onSurfaceVariant,

        // List header
        selectedListHeaderBackground = colorScheme.secondaryContainer,
        unselectedListHeaderBackground = Color.Transparent,
        featuredHeaderLeadingIconBackground = colorScheme.surfaceContainerHigh,
        featuredHeaderLeadingIcon = colorScheme.primary,
        unSelectedListHeaderTitle = colorScheme.onSurface,
        unSelectedListHeaderSubTitle = colorScheme.onSurfaceVariant,
        selectedListHeaderTitle = colorScheme.onSecondaryContainer,
        selectedListHeaderSubTitle = colorScheme.onSecondaryContainer,

        // Error message
        noWidgetsErrorText = colorScheme.onSurface,

        // Widgets container
        widgetsContainerBackground = colorScheme.surfaceContainerHigh,

        // App icon
        placeholderAppIcon = colorScheme.onSurfaceVariant.copy(alpha = 0.2f),

        // Widget details
        widgetLabel = colorScheme.onSurface,
        widgetSpanText = colorScheme.onSurfaceVariant,
        widgetDescription = colorScheme.onSurfaceVariant,
        addButtonContent = colorScheme.onPrimary,
        addButtonBackground = colorScheme.primary,

        // Widget preview
        widgetPlaceholderBackground = colorScheme.secondaryContainer,
        widgetPlaceholderContent = colorScheme.onSecondaryContainer,

        // Floating Toolbar
        toolbarBackground = colorScheme.surfaceContainerHigh,
        toolbarTabSelectedBackground = colorScheme.secondaryContainer,
        toolbarTabUnSelectedBackground = Color.Transparent,
        toolbarSelectedTabContent = colorScheme.onSecondaryContainer,
        toolbarUnSelectedTabContent = colorScheme.onSurfaceVariant,

        // Search bar
        searchBarBackground = colorScheme.surfaceContainerHigh,
        searchBarPlaceholderText = colorScheme.onSurfaceVariant,
        searchBarText = colorScheme.onSurface,
        searchBarSearchIcon = colorScheme.onSurfaceVariant,
        searchBarClearButtonIcon = colorScheme.onSurfaceVariant,
        searchBarBackButtonIcon = colorScheme.onSurfaceVariant,
        searchBarCursor = colorScheme.primary,
        focusOutline = colorScheme.secondary,
    )
}
