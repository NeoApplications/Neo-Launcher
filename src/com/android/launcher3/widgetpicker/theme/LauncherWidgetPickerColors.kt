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
import androidx.compose.ui.res.colorResource
import com.android.launcher3.R
import com.android.launcher3.widgetpicker.ui.theme.WidgetPickerColors

/**
 * An adapter that maps the resource tokens for widget picker colors to the [WidgetPickerColors]
 * accepted by the widget picker module.
 */
@Composable
fun widgetPickerColors(supportsBlurTokens: Boolean, isBlurEnabled: Boolean): WidgetPickerColors {
    val sheetBackgroundBottomLayer =
        when {
            supportsBlurTokens && isBlurEnabled -> {
                val layerFg = colorResource(R.color.widget_picker_blur_fg)
                val layerBg = colorResource(R.color.widget_picker_blur_bg)
                layerFg.compositeOver(layerBg)
            }

            supportsBlurTokens && !isBlurEnabled ->
                colorResource(R.color.widget_picker_blur_fallback)

            else -> Color.Transparent
        }

    return WidgetPickerColors(
        // Bottom Sheet
        sheetBackground = colorResource(R.color.widget_picker_primary_surface_color),
        sheetBackgroundBottomLayer = sheetBackgroundBottomLayer,
        sheetBackgroundScrim = colorResource(R.color.widget_picker_sheet_background_bottom_layer),
        dragHandle = colorResource(R.color.widget_picker_collapse_handle_color),
        sheetTitle = colorResource(R.color.widget_picker_title_color),
        sheetDescription = colorResource(R.color.widget_picker_description_color),

        // Expand collapse list
        expandCollapseIndicatorIcon = colorResource(R.color.widget_picker_expand_icon_button_color),
        expandCollapseIndicatorBackground =
            colorResource(R.color.widget_picker_expand_icon_button_background),
        expandableListItemsBackground =
            colorResource(R.color.widget_picker_expandable_list_items_background),
        expandableListHeaderTitle = colorResource(R.color.widget_picker_header_app_title_color),
        expandableListHeaderSubTitle =
            colorResource(R.color.widget_picker_header_app_subtitle_color),

        // List header
        selectedListHeaderBackground =
            colorResource(R.color.widget_picker_clickable_list_header_background),
        unselectedListHeaderBackground = Color.Transparent,
        featuredHeaderLeadingIconBackground =
            colorResource(R.color.widget_picker_featured_header_icon_background),
        featuredHeaderLeadingIcon = colorResource(R.color.widget_picker_featured_header_icon_color),
        unSelectedListHeaderTitle = colorResource(R.color.widget_picker_header_app_title_color),
        unSelectedListHeaderSubTitle =
            colorResource(R.color.widget_picker_header_app_subtitle_color),
        selectedListHeaderTitle =
            colorResource(R.color.widget_picker_selected_header_app_title_color),
        selectedListHeaderSubTitle =
            colorResource(R.color.widget_picker_selected_header_app_subtitle_color),

        // Error message
        noWidgetsErrorText = colorResource(R.color.widget_picker_no_widget_error_color),

        // Widgets container
        widgetsContainerBackground =
            colorResource(R.color.widget_picker_widgets_container_background),

        // App icon
        placeholderAppIcon = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),

        // Widget details
        widgetLabel = colorResource(R.color.widget_cell_title_color),
        widgetSpanText = colorResource(R.color.widget_cell_subtitle_color),
        widgetDescription = colorResource(R.color.widget_cell_subtitle_color),
        addButtonContent = colorResource(R.color.widget_picker_add_button_text_color),
        addButtonBackground = colorResource(R.color.widget_picker_add_button_background_color),

        // Widget preview
        widgetPlaceholderBackground =
            colorResource(R.color.widget_picker_preview_placeholder_background),
        widgetPlaceholderContent = colorResource(R.color.widget_picker_preview_placeholder_content),

        // Floating Toolbar
        toolbarBackground = colorResource(R.color.widget_picker_toolbar_background),
        toolbarTabSelectedBackground =
            colorResource(R.color.widget_picker_toolbar_selected_tab_background),
        toolbarTabUnSelectedBackground =
            colorResource(R.color.widget_picker_toolbar_unselected_tab_background),
        toolbarSelectedTabContent =
            colorResource(R.color.widget_picker_toolbar_selected_tab_content_color),
        toolbarUnSelectedTabContent =
            colorResource(R.color.widget_picker_toolbar_unselected_tab_content_color),
        // Search bar
        searchBarBackground = colorResource(R.color.widget_picker_search_bar_background_color),
        searchBarPlaceholderText = colorResource(R.color.widget_picker_search_text_color),
        searchBarText = colorResource(R.color.widget_picker_search_text_color),
        searchBarSearchIcon = colorResource(R.color.widget_picker_search_text_color),
        searchBarClearButtonIcon = colorResource(R.color.widget_picker_search_text_color),
        searchBarBackButtonIcon = colorResource(R.color.widget_picker_search_text_color),
        searchBarCursor = colorResource(R.color.widget_picker_search_cursor_color),
        focusOutline = colorResource(R.color.widget_picker_focus_outline_color),
    )
}
