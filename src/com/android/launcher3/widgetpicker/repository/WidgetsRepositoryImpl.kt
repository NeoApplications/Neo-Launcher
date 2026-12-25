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

package com.android.launcher3.widgetpicker.repository

import android.content.Context
import android.os.Process
import com.android.launcher3.DeviceProfile
import com.android.launcher3.InvariantDeviceProfile
import com.android.launcher3.concurrent.annotations.BackgroundContext
import com.android.launcher3.dagger.ApplicationContext
import com.android.launcher3.model.WidgetItem
import com.android.launcher3.model.WidgetsModel
import com.android.launcher3.model.data.PackageItemInfo
import com.android.launcher3.pm.ShortcutConfigActivityInfo
import com.android.launcher3.pm.ShortcutConfigActivityInfo.ShortcutConfigActivityInfoVO
import com.android.launcher3.util.ComponentKey
import com.android.launcher3.util.Executors.MODEL_EXECUTOR
import com.android.launcher3.util.PackageUserKey
import com.android.launcher3.widget.DatabaseWidgetPreviewLoader
import com.android.launcher3.widget.picker.util.WidgetPreviewContainerSize
import com.android.launcher3.widget.util.WidgetSizes
import com.android.launcher3.widgetpicker.data.repository.WidgetsRepository
import com.android.launcher3.widgetpicker.data.repository.WidgetsRepository.InitializationOptions
import com.android.launcher3.widgetpicker.data.repository.WidgetsRepository.InitializationOptions.Companion.getWidgetAppId
import com.android.launcher3.widgetpicker.datasource.FeaturedWidgetsDataSource
import com.android.launcher3.widgetpicker.datasource.WidgetCreatorAppPackageProvider
import com.android.launcher3.widgetpicker.datasource.WidgetsSearchAlgorithm
import com.android.launcher3.widgetpicker.shared.model.PickableWidget
import com.android.launcher3.widgetpicker.shared.model.WidgetApp
import com.android.launcher3.widgetpicker.shared.model.WidgetAppId
import com.android.launcher3.widgetpicker.shared.model.WidgetId
import com.android.launcher3.widgetpicker.shared.model.WidgetInfo
import com.android.launcher3.widgetpicker.shared.model.WidgetPreview
import com.android.launcher3.widgetpicker.shared.model.WidgetSizeInfo
import javax.inject.Inject
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * An implementation of the [WidgetsRepository] that provides widgets for widget picker using the
 * [WidgetsModel], [FeaturedWidgetsDataSource] & enables search using the provided
 * [WidgetsSearchAlgorithm].
 */
class WidgetsRepositoryImpl
@Inject
constructor(
    @param:ApplicationContext private val appContext: Context,
    idp: InvariantDeviceProfile,
    private val widgetsModel: WidgetsModel,
    private val featuredWidgetsDataSource: FeaturedWidgetsDataSource,
    private val searchAlgorithm: WidgetsSearchAlgorithm,
    private val widgetCreatorAppPackageProvider: WidgetCreatorAppPackageProvider,
    private val databaseWidgetPreviewLoader: DatabaseWidgetPreviewLoader,
    @param:BackgroundContext private val backgroundContext: CoroutineContext,
) : WidgetsRepository {
    private val deviceProfile = idp.getDeviceProfile(appContext)
    private val backgroundScope =
        CoroutineScope(SupervisorJob() + backgroundContext + CoroutineName("WidgetsRepository"))

    private val _widgetItemsByPackage = MutableStateFlow<List<WidgetApp>>(emptyList())

    override fun initialize(options: InitializationOptions) {
        // TODO(b/419495339): Remove the model executor requirement from widgets model and replace
        // with scope.launch
        MODEL_EXECUTOR.execute {
            if (options is InitializationOptions.PinWidget) {
                widgetsModel.updateForPinRequest(options.pinItemRequest)
                _widgetItemsByPackage.update {
                    widgetsModel.widgetsByPackageItem.toPickableWidgets(deviceProfile)
                }
            } else {
                val packageUserKeyOrAll =
                    options.getWidgetAppId()?.let {
                        checkNotNull(it.packageName) { "invalid package name passed" }
                        PackageUserKey(it.packageName, it.userHandle)
                    }
                widgetsModel.update(/* packageUser= */ packageUserKeyOrAll)
                _widgetItemsByPackage.update {
                    widgetsModel.widgetsByPackageItemForPicker.toPickableWidgets(deviceProfile)
                }
            }
        }

        if (options is InitializationOptions.AllWidgets) {
            backgroundScope.launch { featuredWidgetsDataSource.initialize() }
        }
    }

    override fun observeWidgets(): Flow<List<WidgetApp>> = _widgetItemsByPackage.asStateFlow()

    override fun observeWidgetApp(widgetAppId: WidgetAppId): Flow<WidgetApp?> =
        _widgetItemsByPackage
            .map { apps -> apps.firstOrNull { it.id == widgetAppId } }
            .distinctUntilChanged()

    override fun getCustomWidget(): PickableWidget? {
        val widgetsMap = widgetsModel.widgetsByComponentKey
        if (widgetsMap.isEmpty()) return null

        val customWidgetAppPackage =
            widgetCreatorAppPackageProvider.componentChanges.value?.packageName
        if (!customWidgetAppPackage.isNullOrBlank()) {
            val widget =
                widgetsMap.entries
                    .firstOrNull {
                        it.value.widgetInfo != null &&
                            it.value.widgetInfo.configure != null &&
                            it.key.componentName.packageName == customWidgetAppPackage &&
                            it.key.user == Process.myUserHandle()
                    }
                    ?.value

            if (widget != null) {
                val widgetAppId =
                    WidgetAppId(
                        packageName = widget.componentName.packageName,
                        userHandle = widget.user,
                        category = null,
                    )

                return widget.toPickableWidget(deviceProfile, widgetAppId)
            }
        }
        return null
    }

    override suspend fun getWidgetPreview(id: WidgetId): WidgetPreview {
        val componentKey = ComponentKey(id.componentName, id.userHandle)
        val widgetItem =
            widgetsModel.widgetsByComponentKey[componentKey]
                ?: return WidgetPreview.PlaceholderWidgetPreview

        val previewSizePx = WidgetSizes.getWidgetItemSizePx(appContext, deviceProfile, widgetItem)
        val preview =
            withContext(backgroundContext) {
                val result =
                    databaseWidgetPreviewLoader.generatePreviewInfoBg(
                        widgetItem,
                        previewSizePx.width,
                        previewSizePx.height,
                    )
                when {
                    result.remoteViews != null ->
                        WidgetPreview.RemoteViewsWidgetPreview(result.remoteViews)

                    result.providerInfo != null ->
                        WidgetPreview.ProviderInfoWidgetPreview(result.providerInfo)

                    result.previewBitmap != null ->
                        WidgetPreview.BitmapWidgetPreview(result.previewBitmap)

                    else -> WidgetPreview.PlaceholderWidgetPreview
                }
            }

        return preview
    }

    override suspend fun searchWidgets(query: String): List<WidgetApp> =
        searchAlgorithm.searchWidgets(query, _widgetItemsByPackage.value)

    override fun cleanUp() {
        _widgetItemsByPackage.update { emptyList() }
        backgroundScope.apply {
            if (isActive) {
                cancel()
            }
        }
    }

    override fun getFeaturedWidgets(): Flow<List<PickableWidget>> {
        return _widgetItemsByPackage
            .map { widgets -> featuredWidgetsDataSource.getFeaturedWidgets(widgets) }
            .flowOn(backgroundContext)
    }

    companion object {
        private fun Map<PackageItemInfo, List<WidgetItem>>.toPickableWidgets(
            deviceProfile: DeviceProfile
        ) = map { (packageItemInfo, widgetItems) ->
            val widgetAppId =
                WidgetAppId(
                    packageName = packageItemInfo.packageName,
                    userHandle = packageItemInfo.user,
                    category = packageItemInfo.widgetCategory,
                )

            WidgetApp(
                id = widgetAppId,
                title = packageItemInfo.title,
                widgets =
                    widgetItems.map { widgetItem ->
                        widgetItem.toPickableWidget(deviceProfile, widgetAppId)
                    },
            )
        }

        private fun WidgetItem.toPickableWidget(
            deviceProfile: DeviceProfile,
            widgetAppId: WidgetAppId,
        ): PickableWidget {
            val previewSize = WidgetSizes.getWidgetSizePx(deviceProfile, spanX, spanY)
            val containerSpan = WidgetPreviewContainerSize.forItem(this, deviceProfile)
            val containerSize =
                WidgetSizes.getWidgetSizePx(deviceProfile, containerSpan.spanX, containerSpan.spanY)

            return PickableWidget(
                id = WidgetId(componentName = componentName, userHandle = user),
                appId = widgetAppId,
                label = label,
                description = description,
                widgetInfo =
                    if (widgetInfo != null) {
                        WidgetInfo.AppWidgetInfo(appWidgetProviderInfo = widgetInfo.clone())
                    } else if (activityInfo is ShortcutConfigActivityInfoVO) {
                        WidgetInfo.StaticShortcutInfo(launcherActivityInfo = activityInfo.mInfo)
                    } else {
                        check(activityInfo is ShortcutConfigActivityInfo)
                        WidgetInfo.PinnedShortcutInfo(
                            componentName = activityInfo.component,
                            user = activityInfo.user,
                        )
                    },
                sizeInfo =
                    WidgetSizeInfo(
                        spanX = spanX,
                        spanY = spanY,
                        widthPx = previewSize.width,
                        heightPx = previewSize.height,
                        containerSpanX = containerSpan.spanX,
                        containerSpanY = containerSpan.spanY,
                        containerWidthPx = containerSize.width,
                        containerHeightPx = containerSize.height,
                    ),
            )
        }
    }
}
