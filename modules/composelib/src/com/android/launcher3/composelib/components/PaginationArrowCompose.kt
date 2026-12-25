/*
 * Copyright (C) 2026 The Android Open Source Project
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

package com.android.launcher3.composelib.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.launcher3.composelib.R

/**
 * A Jetpack Compose version of the pagination arrow used in folders and workspace.
 *
 * @param direction The direction the arrow should point (START or END).
 * @param enabled Whether the arrow is enabled and clickable.
 * @param onClick Callback when the arrow is clicked.
 * @param modifier Modifier for the arrow.
 * @param color The color of the arrow icon.
 * @param backgroundColor The background color of the arrow when pressed or hovered.
 */
@Composable
fun PaginationArrowCompose(
    direction: Direction,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    backgroundColor: Color = Color.Transparent,
    disabledArrowOpacity: Float = 0.38f,
    backgroundPressedOpacity: Float = 38f / 255f,
    backgroundHoveredOpacity: Float = 28f / 255f,
    contentDescriptionOverride: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    // Both left and right arrows reuse this class and the same ic_chevron_left icon;
    // for the right arrow (Direction.END), we simply rotate it 180 degrees.
    val rotation = if (direction == Direction.END) 180f else 0f
    val contentDescription =
        contentDescriptionOverride
            ?: (if (!enabled) {
                null
            } else if (direction == Direction.START) {
                stringResource(R.string.paginate_left)
            } else {
                stringResource(R.string.paginate_right)
            })

    val arrowAlpha = if (enabled) 1f else disabledArrowOpacity
    val bgAlpha =
        when {
            isPressed -> backgroundPressedOpacity
            isHovered -> backgroundHoveredOpacity
            else -> 0f
        }

    val touchboxSize = ArrowDimens.touchboxSize
    val compensation = dimensionResource(id = R.dimen.folder_arrow_margin_compensation)
    // The background pill should be inset by the compensation (legacy InsetDrawable parity)
    val backgroundSize = touchboxSize + compensation + compensation

    Box(
        modifier =
            modifier
                .size(touchboxSize)
                .alpha(arrowAlpha)
                .hoverable(interactionSource)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null, // We handle our own background feedback
                    enabled = enabled,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        // Background feedback (32dp pill on non-desktop, 24dp on desktop in 48dp touchbox)
        Box(
            modifier =
                Modifier.size(backgroundSize)
                    .background(backgroundColor.copy(alpha = bgAlpha), CircleShape)
        )

        Image(
            painter = painterResource(R.drawable.ic_chevron_left_rounded_700),
            contentDescription = contentDescription,
            colorFilter = if (color != Color.Unspecified) ColorFilter.tint(color) else null,
            modifier = Modifier.size(ArrowDimens.iconLength).rotate(rotation),
        )
    }
}

private object ArrowDimens {
    val touchboxSize: Dp = 48.dp
    val iconLength: Dp = 24.dp
}
