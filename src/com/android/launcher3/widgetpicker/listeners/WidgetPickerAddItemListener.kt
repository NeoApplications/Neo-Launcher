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

package com.android.launcher3.widgetpicker.listeners

import android.util.Log
import android.view.View
import com.android.launcher3.BaseActivity
import com.android.launcher3.Flags
import com.android.launcher3.Launcher
import com.android.launcher3.LauncherConstants.ActivityCodes
import com.android.launcher3.PendingAddItemInfo
import com.android.launcher3.logging.StatsLogManager.LauncherEvent
import com.android.launcher3.pm.ShortcutConfigActivityInfo.ShortcutConfigActivityInfoVO
import com.android.launcher3.util.ContextTracker.SchedulerCallback
import com.android.launcher3.widget.LauncherAppWidgetProviderInfo
import com.android.launcher3.widget.PendingAddShortcutInfo
import com.android.launcher3.widget.PendingAddWidgetInfo
import com.android.launcher3.widget.WidgetManagerHelper
import com.android.launcher3.widgetpicker.shared.model.WidgetInfo

/**
 * A callback listener (for tap-to-add flow) that handles adding a widget from a separate widget
 * picker activity. Invoked once widget picker is closed and home screen is showing / ready.
 *
 * Also logs to stats logger once widget is added.
 *
 * @param container the Favorites container that the widget was interacted from e.g.
 *   CONTAINER_WIDGETS_PREDICTION; enables the stats logs to capture the source container.
 * @param widgetInfo metadata of the widget being added
 */
class WidgetPickerAddItemListener(private val container: Int, private val widgetInfo: WidgetInfo) :
    SchedulerCallback<Launcher> {
    override fun init(launcher: Launcher?, isHomeStarted: Boolean): Boolean {
        checkNotNull(launcher)

        val pendingAddItemInfo: PendingAddItemInfo =
            when (widgetInfo) {
                is WidgetInfo.AppWidgetInfo -> {
                    val launcherProviderInfo =
                        LauncherAppWidgetProviderInfo.fromProviderInfo(
                            launcher,
                            widgetInfo.appWidgetProviderInfo,
                        )
                    PendingAddWidgetInfo(launcherProviderInfo, container)
                }

                is WidgetInfo.StaticShortcutInfo ->
                    PendingAddShortcutInfo(
                        ShortcutConfigActivityInfoVO(widgetInfo.launcherActivityInfo)
                    )

                else -> {
                    // items such as pinned shortcuts don't go through normal drag and drop; they
                    // go through pin flow where config activity might be skipped; and use separate
                    // listener
                    Log.w(TAG, "Unsupported widget info encountered in add flow: $widgetInfo")
                    return false
                }
            }

        // TODO if (Flags.widgetConfigThenAdd() &&
        if (true &&
            pendingAddItemInfo is PendingAddWidgetInfo &&
            pendingAddItemInfo.handler.needsConfigure()
        ) {
            val pendingAddWidgetInfo = pendingAddItemInfo
            lateinit var resumedCallback: Runnable
            lateinit var destroyedCallback: Runnable

            resumedCallback = Runnable {
                tryStartWidgetConfigOrBindFlow(launcher, pendingAddWidgetInfo)
                launcher.removeEventCallback(BaseActivity.EVENT_RESUMED, resumedCallback)
                launcher.removeEventCallback(BaseActivity.EVENT_DESTROYED, destroyedCallback)
            }
            destroyedCallback = Runnable {
                launcher.removeEventCallback(BaseActivity.EVENT_RESUMED, resumedCallback)
                launcher.removeEventCallback(BaseActivity.EVENT_DESTROYED, destroyedCallback)
            }

            if (launcher.hasBeenResumed()) {
                resumedCallback.run()
            } else {
                launcher.addEventCallback(BaseActivity.EVENT_RESUMED, resumedCallback)
                launcher.addEventCallback(BaseActivity.EVENT_DESTROYED, destroyedCallback)
            }
        } else {
            val view = View(launcher)
            view.tag = pendingAddItemInfo

            launcher.accessibilityDelegate?.addToWorkspace(
                /*item=*/ pendingAddItemInfo,
                /*accessibility=*/ false,
            ) {
                launcher.statsLogManager
                    .logger()
                    .withItemInfo(pendingAddItemInfo)
                    .log(LauncherEvent.LAUNCHER_WIDGET_ADD_BUTTON_TAP)
            }
        }

        return false // don't receive any more callbacks as we got launcher and handled it
    }

    private fun tryStartWidgetConfigOrBindFlow(
        launcher: Launcher,
        pendingAddItemInfo: PendingAddWidgetInfo,
    ) {
        val handler = pendingAddItemInfo.handler
        val widgetHolder = launcher.appWidgetHolder ?: return
        val appWidgetId = widgetHolder.allocateAppWidgetId()
        val options =
            pendingAddItemInfo.bindOptions
                ?: pendingAddItemInfo.getDefaultSizeOptions(launcher)
        val bound =
            WidgetManagerHelper(launcher).bindAppWidgetIdIfAllowed(
                appWidgetId,
                pendingAddItemInfo.info,
                options,
            )
        if (!bound) {
            handler.startBindFlow(
                launcher,
                appWidgetId,
                pendingAddItemInfo,
                ActivityCodes.REQUEST_BIND_APPWIDGET,
            )
            return
        }

        val started =
            handler.startConfigActivity(
                launcher,
                appWidgetId,
                pendingAddItemInfo,
                ActivityCodes.REQUEST_CREATE_APPWIDGET,
            )
        if (started) {
            launcher.statsLogManager
                .logger()
                .withItemInfo(pendingAddItemInfo)
                .log(LauncherEvent.LAUNCHER_WIDGET_ADD_BUTTON_TAP)
        }
    }

    companion object {
        private const val TAG = "WidgetPickerAddItemListener"
    }
}
