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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.android.launcher3.composelib.R
import com.android.launcher3.composelib.components.PageIndicatorDotsMath.DOT_ALPHA_FRACTION
import com.android.launcher3.composelib.components.PageIndicatorDotsMath.calculateBounceAdjustment
import com.android.launcher3.composelib.components.PageIndicatorDotsMath.calculateBounceLeftAdjustment
import com.android.launcher3.composelib.components.PageIndicatorDotsMath.calculateBounceRightAdjustment
import com.android.launcher3.composelib.components.PageIndicatorDotsMath.calculateDotAlpha
import com.android.launcher3.composelib.components.PageIndicatorDotsMath.calculateDotWidth
import com.android.launcher3.composelib.components.PageIndicatorDotsMath.calculateProgress
import com.android.launcher3.composelib.components.PageIndicatorDotsMath.calculateScaleAdjustment
import kotlin.math.max

/**
 * A Jetpack Compose implementation of the Horizontal Page Indicator.
 *
 * This composable replicates the visual behavior of the legacy [PageIndicatorDots] View, including
 * its signature "bouncing" and "stretching" transitions between pages.
 *
 * @param numPages The total number of pages to display dots for.
 * @param pagerState The current state of the pager, containing previous, final and fractional
 *   positions.
 * @param modifier The modifier to be applied to the layout. This is where semantic operations for
 *   accessibility services can be exposed or customized.
 * @param dotStyle The visual style (radius, gap, color) of the dots.
 * @param getScalingFactor An optional lambda providing a scale factor (0.0 to 1.0) for each dot,
 *   useful for entry animations.
 * @param alpha The overall opacity of the indicator (0.0 to 1.0).
 * @param onActiveDotBoundsChanged An optional callback to track the bounds of the active dot.
 */
@Composable
fun HorizontalPagerDotsCompose(
    numPages: Int,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    dotStyle: DotStyle = DotStyle.default(),
    getScalingFactor: ((Int) -> Float)? = null,
    alpha: Float = 1f,
    onActiveDotBoundsChanged: ((Rect) -> Unit)? = null,
) {
    if (numPages < 2) return

    val density = LocalDensity.current
    val dotRadiusPx = with(density) { dotStyle.dotRadius.toPx() }
    val gapWidthPx = with(density) { dotStyle.gapWidth.toPx() }
    val diameterPx = dotRadiusPx * 2
    val circleGapPx = diameterPx + gapWidthPx

    // Calculate total width using same logic as legacy View.onMeasure (Int precision)
    val totalWidthPx = PageIndicatorDimensions.getExpectedWidth(numPages, dotRadiusPx, gapWidthPx)
    val totalHeightPx = PageIndicatorDimensions.getExpectedHeight(dotRadiusPx)

    val localizedDescription = stringResource(R.string.page_indicator_description)
    val localizedState =
        stringResource(R.string.default_scroll_format, pagerState.finalPosition + 1, numPages)

    Canvas(
        modifier =
            modifier
                .width(with(density) { totalWidthPx.toDp() })
                .height(with(density) { totalHeightPx.toDp() })
                .semantics {
                    contentDescription = localizedDescription
                    stateDescription = localizedState
                }
    ) {
        val height = size.height

        // Match legacy startX calculation exactly (using intended totalWidthPx)
        val startX = (totalWidthPx / 2f) - (circleGapPx * (numPages - 1) / 2f)
        val y = height / 2f

        val isRtl = layoutDirection == LayoutDirection.Rtl

        if (getScalingFactor != null) {
            drawScalingDots(
                numPages = numPages,
                pagerState = pagerState,
                dotStyle = dotStyle,
                getScalingFactor = getScalingFactor,
                alpha = alpha,
                startX = startX,
                y = y,
                dotRadiusPx = dotRadiusPx,
                diameterPx = diameterPx,
                circleGapPx = circleGapPx,
                isRtl = isRtl,
                onActiveDotBoundsChanged = onActiveDotBoundsChanged,
            )
        } else {
            drawPaginationDots(
                numPages = numPages,
                pagerState = pagerState,
                dotStyle = dotStyle,
                alpha = alpha,
                startX = startX,
                y = y,
                dotRadiusPx = dotRadiusPx,
                gapWidthPx = gapWidthPx,
                diameterPx = diameterPx,
                isRtl = isRtl,
                onActiveDotBoundsChanged = onActiveDotBoundsChanged,
            )
        }
    }
}

private fun DrawScope.drawScalingDots(
    numPages: Int,
    pagerState: PagerState,
    dotStyle: DotStyle,
    getScalingFactor: (Int) -> Float,
    alpha: Float,
    startX: Float,
    y: Float,
    dotRadiusPx: Float,
    diameterPx: Float,
    circleGapPx: Float,
    isRtl: Boolean,
    onActiveDotBoundsChanged: ((Rect) -> Unit)?,
) {
    var drawX = startX - dotRadiusPx
    if (isRtl) drawX = size.width - drawX

    for (i in 0 until numPages) {
        val factor = getScalingFactor.invoke(i)
        if (i == pagerState.finalPosition) {
            // Active pill
            val rectLeft: Float
            val rectRight: Float
            if (isRtl) {
                rectLeft = drawX - (dotRadiusPx * 3)
                rectRight = drawX + dotRadiusPx
            } else {
                rectLeft = drawX - dotRadiusPx
                rectRight = drawX + (dotRadiusPx * 3)
            }

            val rectWidth = rectRight - rectLeft
            val horizAdj = calculateScaleAdjustment(rectWidth, factor)
            val vertAdj = calculateScaleAdjustment(diameterPx, factor)

            val finalLeft = rectLeft - horizAdj
            val finalRight = rectRight + horizAdj
            val finalTop = (y - dotRadiusPx) - vertAdj
            val finalBottom = (y + dotRadiusPx) + vertAdj

            drawRoundRect(
                color = dotStyle.dotColor.copy(alpha = dotStyle.dotColor.alpha * alpha),
                topLeft = Offset(finalLeft, finalTop),
                size = Size(finalRight - finalLeft, finalBottom - finalTop),
                cornerRadius = CornerRadius(dotRadiusPx * factor, dotRadiusPx * factor),
            )

            onActiveDotBoundsChanged?.invoke(Rect(finalLeft, finalTop, finalRight, finalBottom))

            if (isRtl) {
                drawX -= (circleGapPx + (dotRadiusPx * 2))
            } else {
                drawX += (circleGapPx + (dotRadiusPx * 2))
            }
        } else {
            // Inactive circle
            val radius = dotRadiusPx * factor
            drawCircle(
                color =
                    dotStyle.dotColor.copy(
                        alpha = dotStyle.dotColor.alpha * alpha * DOT_ALPHA_FRACTION
                    ),
                radius = radius,
                center = Offset(drawX, y),
            )
            if (isRtl) {
                drawX -= circleGapPx
            } else {
                drawX += circleGapPx
            }
        }
    }
}

private fun DrawScope.drawPaginationDots(
    numPages: Int,
    pagerState: PagerState,
    dotStyle: DotStyle,
    alpha: Float,
    startX: Float,
    y: Float,
    dotRadiusPx: Float,
    gapWidthPx: Float,
    diameterPx: Float,
    isRtl: Boolean,
    onActiveDotBoundsChanged: ((Rect) -> Unit)?,
) {
    var currentPos = pagerState.currentPosition
    var prevPos = pagerState.previousPosition.toFloat()
    var targetPos = pagerState.finalPosition.toFloat()

    if (isRtl) {
        currentPos = numPages - currentPos - 1
        prevPos = numPages - prevPos - 1
        targetPos = numPages - targetPos - 1
    }

    val progress = calculateProgress(currentPos, prevPos, targetPos)
    val bounceAdjustment = calculateBounceAdjustment(progress, diameterPx)

    var drawX = startX - diameterPx
    for (i in 0 until numPages) {
        val dotAlpha =
            calculateDotAlpha(
                index = i,
                previousPosition = prevPos,
                finalPosition = targetPos,
                progress = progress,
                maxAlpha = dotStyle.dotColor.alpha,
                nonActiveAlpha = dotStyle.dotColor.alpha * DOT_ALPHA_FRACTION,
            ) * alpha

        val baseWidth =
            calculateDotWidth(
                index = i,
                previousPosition = prevPos,
                finalPosition = targetPos,
                progress = progress,
                diameter = diameterPx,
            )

        var rectLeft = drawX
        var rectRight = drawX + baseWidth

        // Normal pagination increment logic (stable anchor for next dot)
        val nextX = rectRight + gapWidthPx

        // Apply bounce logic
        if (bounceAdjustment > 0) {
            rectLeft +=
                calculateBounceLeftAdjustment(
                    index = i,
                    previousPosition = prevPos,
                    finalPosition = targetPos,
                    bounceAdjustment = bounceAdjustment,
                )
            rectRight +=
                calculateBounceRightAdjustment(
                    index = i,
                    previousPosition = prevPos,
                    finalPosition = targetPos,
                    bounceAdjustment = bounceAdjustment,
                )
        }

        drawRoundRect(
            color = dotStyle.dotColor.copy(alpha = dotAlpha),
            topLeft = Offset(rectLeft, y - dotRadiusPx),
            size = Size(max(0f, rectRight - rectLeft), diameterPx),
            cornerRadius = CornerRadius(dotRadiusPx, dotRadiusPx),
        )

        if (i == pagerState.finalPosition) {
            onActiveDotBoundsChanged?.invoke(
                Rect(rectLeft, y - dotRadiusPx, rectRight, y + dotRadiusPx)
            )
        }

        drawX = nextX
    }
}

/** Data class representing the state of the pager. */
data class PagerState(
    /** The index of the page we are transitioning FROM. */
    val previousPosition: Int = 0,
    /** The index of the page we are transitioning TO. */
    val finalPosition: Int = 0,
    /** The fractional scroll position. */
    val currentPosition: Float = 0f,
)

/** Data class representing the visual style of the dots. */
data class DotStyle(
    /** The radius of each dot. */
    val dotRadius: Dp,
    /** The width of the gap between dots. */
    val gapWidth: Dp,
    /** The color of the dots. */
    val dotColor: Color,
) {
    companion object {
        /** Returns the default [DotStyle] based on Launcher resources. */
        @Composable
        fun default(): DotStyle {
            val context = LocalContext.current
            val resources = context.resources
            val density = LocalDensity.current

            // Use exact pixel dimensions from resources to match legacy View precision
            val dotRadiusPx = resources.getDimension(R.dimen.page_indicator_dot_size) / 2f
            val gapWidthPx = resources.getDimension(R.dimen.page_indicator_gap_width)

            val isDark = isSystemInDarkTheme()
            val defaultColor = if (isDark) Color.White else Color.Black

            return DotStyle(
                dotRadius = with(density) { dotRadiusPx.toDp() },
                gapWidth = with(density) { gapWidthPx.toDp() },
                dotColor = defaultColor,
            )
        }
    }
}

internal object PageIndicatorDimensions {
    private const val HEIGHT_MULTIPLIER = 4

    fun getExpectedWidth(numPages: Int, dotRadius: Float, gapWidth: Float): Float {
        if (numPages < 2) return 4 * dotRadius
        return ((numPages - 1) * gapWidth) + ((1 + numPages) * dotRadius * 2)
    }

    fun getExpectedHeight(dotRadius: Float): Float {
        return HEIGHT_MULTIPLIER * dotRadius
    }
}
