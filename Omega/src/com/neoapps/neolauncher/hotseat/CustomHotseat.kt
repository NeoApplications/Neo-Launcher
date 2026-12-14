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

package com.neoapps.neolauncher.hotseat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import androidx.lifecycle.lifecycleScope
import com.android.launcher3.Hotseat
import com.android.launcher3.R
import com.android.launcher3.celllayout.CellLayoutLayoutParams
import com.android.launcher3.icons.GraphicsUtils.setColorAlphaBound
import com.android.launcher3.icons.ShadowGenerator
import com.neoapps.neolauncher.NeoLauncher
import com.neoapps.neolauncher.allapps.search.DockSearchBar
import com.neoapps.neolauncher.graphics.NinePatchDrawHelper
import com.neoapps.neolauncher.preferences.NeoPrefs
import com.neoapps.neolauncher.theme.AccentColorOption
import com.neoapps.neolauncher.util.combine
import com.neoapps.neolauncher.util.dpToPx
import com.neoapps.neolauncher.util.runOnMainThread
import kotlinx.coroutines.flow.launchIn
import kotlin.math.roundToInt

open class CustomHotseat @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : Hotseat(context, attrs, defStyleAttr) {

    val launcher = NeoLauncher.getLauncher(context)
    val prefs by lazy { NeoPrefs.getInstance() }

    private var backgroundEnable = false
    private var hotseatEnabled = prefs.dockEnabled.getValue()
    private var numDockRows = launcher.deviceProfile.inv.numHotseatRows.coerceAtLeast(1)
    private var searchDockEnabled = prefs.dockSearchBarEnabled.getValue()
    private var currentTotalRows = 1
    private var dockSearchBar: DockSearchBar? = null
    private var radius = context.resources.getDimension(R.dimen.enforced_rounded_corner_max_radius)
    private var defaultRadius = radius

    val scope = launcher.lifecycleScope.coroutineContext

    private var backgroundColor = 0

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowBlur = resources.getDimension(R.dimen.all_apps_scrim_blur)
    private val shadowHelper = NinePatchDrawHelper()
    private var shadowBitmap = generateShadowBitmap()

    private val blurDrawableCallback by lazy {
        object : Drawable.Callback {
            override fun unscheduleDrawable(who: Drawable, what: Runnable) {}
            override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) {}
            override fun invalidateDrawable(who: Drawable) {
                runOnMainThread { invalidate() }
            }
        }
    }
    private var viewAlpha = 1f
        set(value) {
            field = value
            setBgColor()
        }

    private var bgColor = 0
    private var bgAlpha = 0f
        private set(value) {
            field = value
            setBgColor()
        }
    private var noAlphaBgColor = prefs.dockBackgroundColor
        set(value) {
            field = value
            setBgColor()
        }

    init {
        if (hotseatEnabled) {
            super.setVisibility(VISIBLE)
        } else {
            super.setVisibility(GONE)
        }
        setWillNotDraw(!backgroundEnable || launcher.deviceProfile.isVerticalBarLayout)
        combine(
            prefs.dockCustomBackground.flow(),
            prefs.dockBackgroundColor.flow(),
            prefs.dockEnabled.flow(),
            prefs.dockNumRows.flow(),
            prefs.profileWindowCornerRadius.flow(),
            prefs.dockSearchBarEnabled.flow(),
        ) { customBackground, color, show, dockRows, dockRadius, dockSearch ->
            backgroundEnable = customBackground
            backgroundColor = AccentColorOption.fromString(color).accentColor
            hotseatEnabled = show
            numDockRows = dockRows
            searchDockEnabled = dockSearch
            radius = dpToPx(if (dockRadius > -1) dockRadius else defaultRadius)
            if (hotseatEnabled) {
                super.setVisibility(VISIBLE)
            } else {
                super.setVisibility(GONE)
            }
            reload()
            reconfigureSearchDockRow()
            applyDockHeight()
            requestLayout()
        }.launchIn(launcher.lifecycleScope)
    }

    private fun reload() {
        shadowBitmap = generateShadowBitmap()
        val shouldDraw = backgroundEnable && !launcher.deviceProfile.isVerticalBarLayout
        setWillNotDraw(!shouldDraw)
        paint.color = backgroundColor

        invalidate()
    }

    override fun setVisibility(visibility: Int) {
        if (hotseatEnabled) {
            super.setVisibility(visibility)
        }
    }

    override fun setInsets(insets: Rect) {
        super.setInsets(insets)
        applyDockHeight()
    }

    override fun resetLayout(hasVerticalHotseat: Boolean) {
        super.resetLayout(hasVerticalHotseat)
        dockSearchBar = null
        if (!hasVerticalHotseat) {
            val dp = launcher.deviceProfile
            val totalRows = numDockRows + (if (searchDockEnabled) 1 else 0)
            setGridSize(dp.numShownHotseatIcons, totalRows)
            currentTotalRows = totalRows
            updateSearchDockView()
            applyDockHeight()
        } else {
            applyDockHeight()
        }
    }

    private fun reconfigureSearchDockRow() {
        if (launcher.deviceProfile.isVerticalBarLayout) return
        val dp = launcher.deviceProfile
        val totalRows = numDockRows + (if (searchDockEnabled) 1 else 0)
        if (totalRows != currentTotalRows) {
            setGridSize(dp.numShownHotseatIcons, totalRows)
            currentTotalRows = totalRows
        }
        updateSearchDockView()
        applyDockHeight()
        requestLayout()
    }

    private fun updateSearchDockView() {
        val shortcuts = shortcutsAndWidgets
        dockSearchBar?.let { shortcuts.removeView(it) }
        dockSearchBar = null
        if (!searchDockEnabled) return
        val dp = launcher.deviceProfile
        val bar = DockSearchBar(context) {
            launcher.toggleAllApps(true)
        }
        bar.layoutParams = CellLayoutLayoutParams(
            0, numDockRows, dp.numShownHotseatIcons, 1
        ).apply { canReorder = false }
        shortcuts.addView(bar)
        dockSearchBar = bar
    }

    override fun getCellXFromOrder(rank: Int): Int {
        return if (useMultiRowGrid()) rank % countX else super.getCellXFromOrder(rank)
    }

    override fun getCellYFromOrder(rank: Int): Int {
        return if (useMultiRowGrid()) rank / countX else super.getCellYFromOrder(rank)
    }

    private fun useMultiRowGrid(): Boolean =
        !launcher.deviceProfile.isVerticalBarLayout && numDockRows > 1

    private fun applyDockHeight() {
        if (launcher.deviceProfile.isVerticalBarLayout) return
        val targetRows = numDockRows + (if (searchDockEnabled) 1 else 0)
        val dp = launcher.deviceProfile
        val lp = layoutParams as? FrameLayout.LayoutParams ?: return
        lp.height = dp.hotseatBarSizePx + if (targetRows == 1) 0
        else (dp.hotseatCellHeightPx - 1) * targetRows
        setLayoutParams(lp)
    }

    override fun draw(canvas: Canvas) {
        if (backgroundEnable) {
            drawBackground(canvas)
        }
        super.draw(canvas)
    }

    private fun drawBackground(canvas: Canvas) {
        val adjustmentX = left.toFloat() + translationX
        val adjustmentY = top.toFloat() + translationY
        val left = 0f + adjustmentX
        val top = -radius + adjustmentY
        val right = width.toFloat() + adjustmentX
        val bottom = height * 2f + adjustmentY
        canvas.withTranslation(-adjustmentX, -adjustmentY) {
            drawRoundRect(left, top, right, bottom, radius, radius, paint)
            shadowHelper.paint.alpha = (viewAlpha * 255).toInt()
            shadowHelper.drawVerticallyStretched(
                shadowBitmap, this,
                left - shadowBlur,
                top - shadowBlur,
                right + shadowBlur,
                bottom
            )
        }
    }

    private fun setBgColor() {
        bgColor =
            setColorAlphaBound(
                noAlphaBgColor.getColor(),
                (bgAlpha * viewAlpha * 255).roundToInt()
            )
        paint.color = bgColor
        invalidate()
    }

    override fun setAlpha(alpha: Float) {
        shortcutsAndWidgets.alpha = alpha
    }

    override fun getAlpha(): Float {
        if (shortcutsAndWidgets == null) return 1f
        return shortcutsAndWidgets.alpha
    }

    private fun generateShadowBitmap(): Bitmap {
        val tmp = radius + shadowBlur
        val builder = ShadowGenerator.Builder(0)
        builder.radius = radius
        builder.shadowBlur = shadowBlur
        val round = 2 * tmp.roundToInt() + 20
        val bitmap = createBitmap(round, round / 2)
        val f = 2f * tmp + 20f - shadowBlur
        builder.bounds.set(shadowBlur, shadowBlur, f, f)
        builder.drawShadow(Canvas(bitmap))
        return bitmap
    }

}