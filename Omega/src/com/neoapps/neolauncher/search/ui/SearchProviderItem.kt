/*
 * This file is part of Neo Launcher
 * Copyright (c) 2026   Neo Launcher Team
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
package com.neoapps.neolauncher.search.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.android.launcher3.R
import com.neoapps.neolauncher.data.models.SearchProvider.Companion.defaultProviders

@Composable
fun SearchProviderItem(
    title: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    shape: Shape = MaterialTheme.shapes.large,
    startIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    ListItem(
        modifier = modifier
            .fillMaxWidth(),
        onClick = onClick,
        onLongClick = onLongClick,
        shapes = ListItemDefaults.shapes(shape),
        colors = ListItemDefaults.colors(
            containerColor = containerColor,
        ),
        leadingContent = startIcon,
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
        },
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                trailingIcon?.invoke()
                if (onMoveUp != null) IconButton(
                    modifier = Modifier.size(36.dp),
                    enabled = canMoveUp,
                    onClick = onMoveUp,
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = stringResource(id = R.string.move_up),
                        modifier = Modifier.size(24.dp),
                    )
                }
                if (onMoveDown != null) IconButton(
                    modifier = Modifier.size(36.dp),
                    enabled = canMoveDown,
                    onClick = onMoveDown,
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(id = R.string.move_down),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    )
}

@Preview
@Composable
fun SearchProviderItemPreview() {
    val provider = defaultProviders.random()
    SearchProviderItem(
        startIcon = {
            AsyncImage(
                model = provider.iconId,
                contentDescription = provider.name,
                modifier = Modifier.size(30.dp)
            )
        },
        title = "Google",
        canMoveUp = true,
        canMoveDown = false,
        onMoveUp = {},
        onMoveDown = {},
    )
}
