/*
 * This file is part of Neo Launcher
 * Copyright (c) 2026 Neo Launcher Team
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

package com.neoapps.neolauncher.allapps.search

import android.content.Context
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.android.launcher3.R
import com.neoapps.neolauncher.compose.components.ListItemWithIcon
import com.neoapps.neolauncher.theme.GroupItemShape
import com.neoapps.neolauncher.theme.OmegaAppTheme

class SearchSuggestionView(context: Context) : AbstractComposeView(context) {

    private var suggestion by mutableStateOf("")
    private var index by mutableIntStateOf(0)
    private var lastIndex by mutableIntStateOf(0)
    private var iconRes by mutableIntStateOf(R.drawable.ic_search)
    private var onClickAction by mutableStateOf({})

    init {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool
        )
    }

    fun bind(
        suggestion: String,
        index: Int,
        lastIndex: Int,
        @DrawableRes iconRes: Int,
        onClick: Runnable,
    ) {
        this.suggestion = suggestion
        this.iconRes = iconRes
        this.index = index
        this.lastIndex = lastIndex
        this.onClickAction = { onClick.run() }
    }

    @Composable
    override fun Content() {
        OmegaAppTheme {
            ListItemWithIcon(
                title = suggestion,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 2.dp),
                shape = GroupItemShape(index, lastIndex),
                startIcon = {
                    Image(
                        painter = rememberAsyncImagePainter(iconRes),
                        contentDescription = stringResource(R.string.label_search),
                        modifier = Modifier.size(24.dp),
                    )
                },
                onClick = onClickAction,
            )
        }
    }
}
