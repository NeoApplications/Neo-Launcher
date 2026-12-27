package com.neoapps.neolauncher.compose.components

import android.content.Context
import android.util.AttributeSet
import android.util.FloatProperty
import android.view.Gravity
import android.view.ViewGroup
import android.view.animation.Interpolator
import android.widget.LinearLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.android.launcher3.Launcher
import com.android.launcher3.R
import com.android.launcher3.anim.PendingAnimation
import com.android.launcher3.util.SystemUiController
import com.android.launcher3.util.Themes
import com.android.launcher3.views.AbstractSlideInView
import com.android.launcher3.views.BaseDragLayer
import com.neoapps.neolauncher.preferences.NeoPrefs
import com.neoapps.neolauncher.theme.OmegaAppTheme
import com.neoapps.neolauncher.util.prefs
import com.neoapps.neolauncher.views.BaseBottomSheet

class ComposeBottomSheet(context: Context, attrs: AttributeSet? = null) :
    AbstractSlideInView<Launcher>(context, attrs, 0) {

    private val container = ComposeView(context)
    private val mLauncher = Launcher.getLauncher(context)
    private var imeShift = 0f
    private var _hintCloseProgress = mutableFloatStateOf(0f)
    private val hintCloseProgress get() = _hintCloseProgress.floatValue
    private var hintCloseDistance = 0f

    init {
        layoutParams =
            BaseDragLayer.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
                .apply { ignoreInsets = true }
        gravity = Gravity.BOTTOM
        setWillNotDraw(false)

        mContent = LinearLayout(context).apply {
            addView(container)
        }
    }

    fun setContent(
        content: @Composable ComposeBottomSheet.() -> Unit,
        title: String?,
        contentPaddings: PaddingValues
    ) {
        container.setContent {
            val context = LocalContext.current
            val res = LocalResources.current
            val supportsBlurTokens = res.getBoolean(R.bool.config_widgetPickerSupportsBlurTokens)
            val isBlurEnabled = context.prefs.profileBlurBackgrounds.getValue()

            OmegaAppTheme {
                ContentWrapper(
                    contentPaddings = contentPaddings,
                    title = title,
                    supportsBlurTokens = supportsBlurTokens,
                    isBlurEnabled = isBlurEnabled
                ) {
                    content(this)
                }
            }
        }
    }

    fun show() {
        val parent = parent
        if (parent is ViewGroup) parent.removeView(this)
        removeAllViews()
        addView(mContent)
        attachToContainer()
        mIsOpen = false
        animateOpen()
    }

    private fun animateOpen() {
        if (mIsOpen || mOpenCloseAnimation.animationPlayer.isRunning) {
            return
        }
        mIsOpen = true
        setupNavBarColor()
        setUpDefaultOpenAnimation().start()
    }

    private fun setupNavBarColor() {
        val isSheetDark = Themes.getAttrBoolean(mLauncher, R.attr.isMainColorDark)
        mLauncher.systemUiController!!.updateUiState(
            SystemUiController.UI_STATE_WIDGET_BOTTOM_SHEET,
            if (isSheetDark) SystemUiController.FLAG_DARK_NAV else SystemUiController.FLAG_LIGHT_NAV
        )
    }

    override fun handleClose(animate: Boolean) {
        handleClose(animate, BaseBottomSheet.DEFAULT_CLOSE_DURATION.toLong())
    }

    override fun isOfType(type: Int): Boolean {
        return type and TYPE_SETTINGS_SHEET != 0
    }

    override fun getScrimColor(context: Context): Int {
        return ContextCompat.getColor(context, R.color.widgets_picker_scrim)
    }

    private fun setImeShift(shift: Float) {
        imeShift = shift
        updateContentShift()
    }

    override fun addHintCloseAnim(
        distanceToMove: Float,
        interpolator: Interpolator,
        target: PendingAnimation,
    ) {
        super.addHintCloseAnim(distanceToMove, interpolator, target)
        hintCloseDistance = distanceToMove
        target.setFloat(this, HINT_CLOSE_PROGRESS, 1f, interpolator)
    }

    private fun updateContentShift() {
        if (!NeoPrefs.getInstance().showDebugInfo.getValue()) {
            mContent.translationY = mTranslationShift * mContent.height + imeShift
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        setTranslationShift(mTranslationShift)
    }

    override fun setTranslationShift(translationShift: Float) {
        super.setTranslationShift(translationShift)
        updateContentShift()
    }

    @Composable
    private fun ContentWrapper(
        contentPaddings: PaddingValues = PaddingValues(all = 0.dp),
        title: String? = null,
        supportsBlurTokens: Boolean,
        isBlurEnabled: Boolean,
        content: @Composable ComposeBottomSheet.() -> Unit,
    ) {
        val imePaddings = WindowInsets.ime
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            .asPaddingValues()
        val sheetBackground =
            when {
                supportsBlurTokens && isBlurEnabled
                     -> {
                    val layerFg = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f)
                    val layerBg = MaterialTheme.colorScheme.surfaceBright.copy(alpha = 0.1f)
                    layerFg.compositeOver(layerBg)
                }

                supportsBlurTokens && !isBlurEnabled
                     -> MaterialTheme.colorScheme.secondaryContainer

                else -> Color.Transparent
            }

        val translation = imePaddings - contentPaddings
        setImeShift(with(LocalDensity.current) { -translation.calculateBottomPadding().toPx() })

        Surface(
            modifier = Modifier
                .fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = sheetBackground,
        ) {
            Column(
                modifier =
                    Modifier
                        .padding(contentPaddings)
                        .graphicsLayer(
                            alpha = 1f - (hintCloseProgress * 0.5f),
                            translationY = hintCloseProgress * -hintCloseDistance
                        )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .fillMaxWidth(),
                ) {
                    HorizontalDivider(
                        modifier = Modifier
                            .padding(vertical = 16.dp)
                            .width(32.dp)
                            .clip(MaterialTheme.shapes.medium),
                        thickness = 4.dp,
                        color = MaterialTheme.colorScheme.outline,
                    )
                    title?.let { title ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                modifier = Modifier.align(Alignment.Center),
                                maxLines = 1,
                                text = title,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.headlineSmallEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                content(this@ComposeBottomSheet)
            }
        }
    }

    companion object {

        private val HINT_CLOSE_PROGRESS =
            object : FloatProperty<ComposeBottomSheet>("hintCloseProgress") {
                override fun setValue(view: ComposeBottomSheet, value: Float) {
                    view._hintCloseProgress.floatValue = value
                }

                override fun get(view: ComposeBottomSheet) = view._hintCloseProgress.value
            }

        fun show(
            context: Context,
            title: String? = null,
            paddings: PaddingValues = PaddingValues(
                top = 0.dp,
                bottom = 50.dp,
                start = 0.dp,
                end = 0.dp
            ),
            content: @Composable (ComposeBottomSheet.() -> Unit),
        ) {
            val bottomSheet = ComposeBottomSheet(context)
            bottomSheet.show()
            bottomSheet.setContent(content, title, paddings)
        }
    }
}