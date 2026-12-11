package com.neoapps.neolauncher.allapps

import android.view.View
import android.view.ViewGroup
import com.android.launcher3.BaseActivity
import com.android.launcher3.allapps.ActivityAllAppsContainerView
import com.android.launcher3.allapps.ActivityAllAppsContainerView.AdapterHolder.MAIN
import com.android.launcher3.allapps.ActivityAllAppsContainerView.AdapterHolder.WORK
import com.android.launcher3.allapps.AllAppsPagedView
import com.android.launcher3.allapps.AllAppsStore
import com.android.launcher3.allapps.AlphabeticalAppsList
import com.neoapps.neolauncher.groups.category.DrawerFolderInfo
import com.neoapps.neolauncher.groups.category.DrawerPage
import com.neoapps.neolauncher.preferences.LAYOUT_TABS
import com.neoapps.neolauncher.preferences.NeoPrefs
import com.neoapps.neolauncher.util.forEachChildIndexed

typealias AdapterHolders = List<ActivityAllAppsContainerView<*>.AdapterHolder>

private const val TAG = "NeoDrawer"

class AllAppsTabsController<T : BaseActivity>(
    val tabs: AllAppsTabs,
    private val container: ActivityAllAppsContainerView<*>,
) {
    val tabsCount get() = tabs.count
    val prefs = NeoPrefs.getInstance()
    val shouldShowTabs
        get() = tabs.content.showTabStrip && prefs.drawerLayout.getValue() == LAYOUT_TABS

    private var holders = mutableListOf<ActivityAllAppsContainerView<*>.AdapterHolder>()

    private var horizontalPadding = 0
    private var bottomPadding = 0

    fun createHolders(): AdapterHolders {
        holders.clear()
        tabs.forEach { tab ->
            val type = if (tab.isWork) WORK else MAIN
            val holder = container.createHolder(type)
            holder.applyPage(tab.page)
            holder.mPadding.bottom = bottomPadding
            holder.mPadding.left = horizontalPadding
            holder.mPadding.right = horizontalPadding
            holders.add(holder)
        }
        return holders
    }

    fun reloadTabs() {
        tabs.reloadTabs()
    }

    fun registerIconContainers(allAppsStore: AllAppsStore) {
        holders.forEach { allAppsStore.registerIconContainer(it.mRecyclerView) }
    }

    fun unregisterIconContainers(allAppsStore: AllAppsStore) {
        holders.forEach { allAppsStore.unregisterIconContainer(it.mRecyclerView) }
    }

    fun setup(pagedView: AllAppsPagedView) {
        tabs.forEachIndexed { index, tab ->
            holders[index].setIsWork(tab.isWork)
            holders[index].setup(pagedView.getChildAt(index), tab.matcher)
        }
    }

    fun setup(view: View) {
        holders.forEach { it.mRecyclerView = null }
        holders[0].setup(view, null)
    }

    fun bindButtons(buttonsContainer: ViewGroup, pagedView: AllAppsPagedView) {
        buttonsContainer.forEachChildIndexed { view, i ->
            view.setOnClickListener { pagedView.snapToPage(i) }
        }
    }

    fun setPadding(horizontal: Int, bottom: Int) {
        horizontalPadding = horizontal
        bottomPadding = bottom

        holders.forEach {
            it.mPadding.bottom = bottomPadding
            it.mPadding.left = horizontalPadding
            it.mPadding.right = horizontalPadding
            it.applyPadding()
        }
    }

    private fun ActivityAllAppsContainerView<*>.AdapterHolder.applyPage(page: DrawerPage?) {
        val folders = getFolderInfos(mAppsList, page)
        mAppsList.setFolderInfos(folders)
        mAppsList.setExcludedComponents(page?.excluded.orEmpty())
    }

    private fun getFolderInfos(
        apps: AlphabeticalAppsList,
        page: DrawerPage?,
    ): List<DrawerFolderInfo> = page?.cards.orEmpty()
        .filter { it.members.isNotEmpty() }
        .map { DrawerFolderInfo(it, apps, container.context) }
}
