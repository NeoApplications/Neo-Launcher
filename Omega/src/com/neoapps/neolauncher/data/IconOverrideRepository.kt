package com.neoapps.neolauncher.data

import android.content.Context
import com.android.launcher3.LauncherAppState
import com.android.launcher3.dagger.ApplicationContext
import com.android.launcher3.dagger.LauncherAppSingleton
import com.android.launcher3.util.ComponentKey
import com.android.launcher3.util.MainThreadInitializedObject
import com.neoapps.neolauncher.data.models.IconOverride
import com.neoapps.neolauncher.data.models.IconPickerItem
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import java.util.concurrent.ConcurrentLinkedQueue
import javax.inject.Inject

@LauncherAppSingleton
class IconOverrideRepository  @Inject constructor(@ApplicationContext private val context: Context,) {

    private val scope = MainScope() + CoroutineName("IconOverrideRepository")
    private val dao = NeoLauncherDb.INSTANCE.get(context).iconOverrideDao()
    private var _overridesMap = mapOf<ComponentKey, IconPickerItem>()
    val overridesMap get() = _overridesMap
    private val updatePackageQueue = ConcurrentLinkedQueue<ComponentKey>()

    init {
        scope.launch {
            dao.observeAll()
                .flowOn(Dispatchers.Main)
                .collect { overrides ->
                    _overridesMap = overrides.associateBy(
                        keySelector = { it.target },
                        valueTransform = { it.iconPickerItem }
                    )
                    while (updatePackageQueue.isNotEmpty()) {
                        val target = updatePackageQueue.poll() ?: continue
                        updatePackageIcons(target)
                    }
                }
        }
    }

    suspend fun setOverride(target: ComponentKey, item: IconPickerItem) {
        dao.insert(IconOverride(target, item))
        _overridesMap = _overridesMap.toMutableMap().apply { put(target, item) }
        updatePackageQueue.offer(target)
    }

    suspend fun deleteOverride(target: ComponentKey) {
        dao.delete(target)
        _overridesMap = _overridesMap.toMutableMap().apply { remove(target) }
        updatePackageQueue.offer(target)
    }

    fun observeTarget(target: ComponentKey) = dao.observeTarget(target)
    fun observeCount() = dao.observeCount()

    suspend fun deleteAll() {
        val targets = dao.getAll()
        dao.deleteAll()
        updatePackageIcons(targets)
    }

    private fun updatePackageIcons(target: ComponentKey) {
        val model = LauncherAppState.getInstance(context).model
        model.forceReload("updatePackageIcons: $target")
    }

    private fun updatePackageIcons(target: List<IconOverride>) {
        if (target.isNotEmpty()) {
            val model = LauncherAppState.getInstance(context).model
            model.forceReload("updatePackageIcons: $target")
        }
    }

    companion object {
        @JvmField
        val INSTANCE = MainThreadInitializedObject(::IconOverrideRepository)
    }
}
