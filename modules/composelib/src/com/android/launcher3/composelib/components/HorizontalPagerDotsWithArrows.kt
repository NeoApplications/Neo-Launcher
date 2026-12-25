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

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A Jetpack Compose implementation of a page indicator that includes left and right arrows for
 * navigation.
 *
 * @param numPages Total number of pages.
 * @param pagerState The current state of the pager.
 * @param onPrevClick Callback when the previous arrow is clicked.
 * @param onNextClick Callback when the next arrow is clicked.
 * @param modifier Modifier for the container.
 * @param dotsModifier Modifier specifically for the dots section.
 * @param dotStyle Style for the dots.
 * @param alpha Alpha for the entire component.
 * @param arrowColor Color of the arrow icons.
 * @param arrowBgColor Background color of the arrows when pressed/hovered.
 * @param showArrows Whether the arrows should be shown.
 * @param animateArrows Whether to animate the arrows showing/hiding and keep layout stable.
 */
@Composable
fun HorizontalPagerDotsWithArrows(
    numPages: Int,
    pagerState: PagerState,
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    dotsModifier: Modifier = Modifier,
    dotStyle: DotStyle = DotStyle.default(),
    alpha: Float = 1f,
    getScalingFactor: ((Int) -> Float)? = null,
    onActiveDotBoundsChanged: ((Rect) -> Unit)? = null,
    arrowColor: Color = Color.Unspecified,
    arrowBgColor: Color = Color.Transparent,
    showArrows: Boolean = true,
    animateArrows: Boolean = false,
    prevContentDescription: String? = null,
    nextContentDescription: String? = null,
) {
    val touchboxSize = IndicatorDimens.touchboxSize
    val compensation = IndicatorDimens.compensation
    // Effective width replicates legacy negative margins (e.g. 48dp - 8dp - 8dp = 32dp)
    val effectiveWidth = touchboxSize + compensation + compensation

    Row(
        modifier = modifier.semantics { isTraversalGroup = true },
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PagerArrow(
            visible = showArrows,
            animate = animateArrows,
            direction = Direction.START,
            enabled = pagerState.finalPosition > 0,
            onClick = onPrevClick,
            color = arrowColor,
            backgroundColor = arrowBgColor,
            alpha = alpha,
            traversalIndex = 1f,
            width = effectiveWidth,
            contentDescriptionOverride = prevContentDescription,
        )

        HorizontalPagerDotsCompose(
            numPages = numPages,
            pagerState = pagerState,
            dotStyle = dotStyle,
            getScalingFactor = getScalingFactor,
            alpha = alpha,
            onActiveDotBoundsChanged = onActiveDotBoundsChanged,
            modifier = dotsModifier.clearAndSetSemantics {},
        )

        PagerArrow(
            visible = showArrows,
            animate = animateArrows,
            direction = Direction.END,
            enabled = pagerState.finalPosition < numPages - 1,
            onClick = onNextClick,
            color = arrowColor,
            backgroundColor = arrowBgColor,
            alpha = alpha,
            traversalIndex = 3f,
            width = effectiveWidth,
            contentDescriptionOverride = nextContentDescription,
        )
    }
}

@Composable
private fun PagerArrow(
    visible: Boolean,
    animate: Boolean,
    direction: Direction,
    enabled: Boolean,
    onClick: () -> Unit,
    color: Color,
    backgroundColor: Color,
    alpha: Float,
    traversalIndex: Float,
    width: Dp,
    contentDescriptionOverride: String? = null,
) {
    if (visible || animate) {
        Box(
            modifier = Modifier.width(width).semantics { this.traversalIndex = traversalIndex },
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = if (animate) visible else true,
                enter = if (animate) fadeIn() else EnterTransition.None,
                exit = if (animate) fadeOut() else ExitTransition.None,
            ) {
                PaginationArrowCompose(
                    direction = direction,
                    enabled = enabled,
                    onClick = onClick,
                    color = color,
                    backgroundColor = backgroundColor,
                    modifier = Modifier.alpha(alpha).wrapContentSize(unbounded = true),
                    contentDescriptionOverride = contentDescriptionOverride,
                )
            }
        }
    }
}

private object IndicatorDimens {
    val touchboxSize: Dp = 48.dp
    val compensation: Dp = (-8).dp
}
