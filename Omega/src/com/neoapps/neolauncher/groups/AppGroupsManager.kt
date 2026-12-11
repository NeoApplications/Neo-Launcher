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

package com.neoapps.neolauncher.groups

import android.content.Context
import android.os.Process
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.android.launcher3.R
import com.android.launcher3.pm.UserCache
import com.android.launcher3.util.ComponentKey
import com.android.launcher3.util.Executors.MAIN_EXECUTOR
import com.neoapps.neolauncher.flowerpot.Flowerpot
import com.neoapps.neolauncher.groups.category.CategoryMode
import com.neoapps.neolauncher.groups.category.DrawerGroup
import com.neoapps.neolauncher.groups.category.DrawerGroupsSnapshot
import com.neoapps.neolauncher.groups.category.GroupId
import com.neoapps.neolauncher.groups.category.GroupKind
import com.neoapps.neolauncher.groups.category.Presentation
import com.neoapps.neolauncher.preferences.PrefKey
import com.neoapps.neolauncher.preferences.StringPref
import com.neoapps.neolauncher.util.prefs
import java.util.UUID

class AppGroupsManager(private val context: Context, dataStore: DataStore<Preferences>) {
    private var seeding = false

    private val raw = StringPref(
        titleId = -1,
        key = PrefKey.DRAWER_GROUPS,
        dataStore = dataStore,
        defaultValue = "",
        onChange = {
            if (!seeding) MAIN_EXECUTOR.execute {
                context.prefs.reloadTabs()
            }
        },
    )

    val snapshot: DrawerGroupsSnapshot
        get() = load()

    fun pages(): List<DrawerGroup> =
        snapshot.groups.filter { it.isPage }.sortedBy { it.order }

    fun cards(): List<DrawerGroup> =
        snapshot.groups.filter { !it.isPage }.sortedBy { it.order }

    fun cardsOf(pageId: GroupId): List<DrawerGroup> = cards().filter { it.containerId == pageId }

    fun flat(): List<DrawerGroup> = tree().flatMap { (page, cards) -> listOf(page) + cards }

    fun tree(): List<Pair<DrawerGroup, List<DrawerGroup>>> {
        val snapshot = snapshot
        val cards = snapshot.groups
            .filter { !it.isPage }
            .sortedBy { it.order }
            .groupBy { it.containerId }
        return snapshot.groups
            .filter { it.isPage }
            .sortedBy { it.order }
            .map { page -> page to cards[page.id].orEmpty() }
    }

    fun get(id: GroupId): DrawerGroup? = snapshot.groups.firstOrNull { it.id == id }

    fun sizeOf(group: DrawerGroup): Int = when (group.kind) {
        GroupKind.FLOWERPOT -> group.potName
            ?.let { Flowerpot.Source.matches(context, it).size } ?: 0

        else                -> group.members.size
    }

    fun summary(group: DrawerGroup): String {
        val size = sizeOf(group)
        return context.resources.getQuantityString(R.plurals.tab_apps_count, size, size)
    }

    fun add(group: DrawerGroup) {
        val groups = snapshot.groups.toMutableList()
        val order =
            groups.count { it.isPage == group.isPage && it.containerId == group.containerId }
        groups.add(group.copy(order = order))
        save(groups)
        // A new card is worthless if the mode hides every card.
        if (group.isCard) setMode(CategoryMode.TABS_AND_FOLDERS)
    }

    fun update(group: DrawerGroup) {
        val previous = get(group.id)
        val reparented = previous != null && !group.isPage &&
                previous.containerId != group.containerId
        val target = if (reparented) {
            group.copy(order = cardsOf(group.containerId.orEmpty()).size)
        } else {
            group
        }
        save(snapshot.groups.map { if (it.id == target.id) target else it })
    }

    fun remove(id: GroupId) {
        save(snapshot.groups.filter { it.id != id && it.containerId != id })
    }

    fun move(groupId: GroupId, offset: Int) {
        val group = snapshot.groups.firstOrNull { it.id == groupId } ?: return
        val siblings = siblingsOf(group) ?: return
        val from = siblings.indexOfFirst { it.id == groupId }
        val to = from + offset
        if (from < 0 || to !in siblings.indices) return
        val reordered = siblings.toMutableList().apply { add(to, removeAt(from)) }
        val orders = reordered.withIndex().associate { it.value.id to it.index }
        val groups = snapshot.groups
        save(groups.map { sibling ->
            orders[sibling.id]?.let { sibling.copy(order = it) } ?: sibling
        })
    }

    private fun siblingsOf(group: DrawerGroup): List<DrawerGroup>? = when {
        group.isPage -> pages()
        group.containerId != null -> cardsOf(group.containerId)
        else -> cards().filter { it.containerId == null }
    }

    fun setMode(mode: CategoryMode) {
        val current = snapshot
        if (current.categoryMode == mode) return
        raw.setValue(DrawerGroup.Codec.encode(current.copy(categoryMode = mode), context))
    }

    /** Assigns [key] to exactly the given groups, keeping at most one card owner per page. */
    fun setMembership(key: ComponentKey, groupIds: Set<GroupId>) {
        save(
            snapshot.groups.map { group ->
                val wanted = group.id in groupIds
                if (wanted == group.members.contains(key)) {
                    group
                } else {
                    group.copy(members = if (wanted) group.members + key else group.members - key)
                }
            }
        )
    }

    fun newPage(
        kind: GroupKind = GroupKind.MANUAL,
        presentation: Presentation = Presentation.PAGE,
        title: String? = null,
        potName: String? = null,
    ) = DrawerGroup(
        id = UUID.randomUUID().toString(),
        kind = kind,
        presentation = presentation,
        title = title,
        potName = potName,
    )

    fun newCard(title: String? = null): DrawerGroup = DrawerGroup(
        id = UUID.randomUUID().toString(),
        kind = GroupKind.MANUAL,
        presentation = Presentation.CARD,
        title = title,
        containerId = pages().firstOrNull()?.id,
    )

    private fun load(): DrawerGroupsSnapshot {
        val stored = DrawerGroup.Codec.decode(raw.getValue(), context)
        if (stored.groups.isNotEmpty()) return stored

        val seeded = DrawerGroupsSnapshot(defaultGroups(), CategoryMode.TABS_AND_FOLDERS)
        seeding = true
        try {
            raw.setValue(DrawerGroup.Codec.encode(seeded, context))
        } finally {
            seeding = false
        }
        return seeded
    }

    private fun save(groups: List<DrawerGroup>) {
        val snapshot = DrawerGroupsSnapshot(
            normalizeOrder(enforceCardOwnership(groups)),
            snapshot.categoryMode
        )
        raw.setValue(DrawerGroup.Codec.encode(snapshot, context))
    }

    private fun normalizeOrder(groups: List<DrawerGroup>): List<DrawerGroup> {
        val pageOrder = groups.filter { it.isPage }
            .sortedBy { it.order }
            .withIndex()
            .associate { it.value.id to it.index }
        val cardOrder = groups.filter { !it.isPage }
            .sortedBy { it.order }
            .groupBy { it.containerId }
            .values
            .flatMap { siblings -> siblings.withIndex().map { it.value.id to it.index } }
            .toMap()
        return groups.map { group ->
            val order = pageOrder[group.id] ?: cardOrder[group.id] ?: group.order
            if (order == group.order) group else group.copy(order = order)
        }
    }

    private fun enforceCardOwnership(groups: List<DrawerGroup>): List<DrawerGroup> {
        val claimed = HashMap<GroupId, MutableSet<ComponentKey>>()
        val clean = groups.filter { !it.isPage }.sortedBy { it.order }.associate { card ->
            val page = claimed.getOrPut(card.containerId.orEmpty()) { HashSet() }
            card.id to card.copy(members = card.members.filterTo(HashSet()) { page.add(it) })
        }
        return groups.map { clean[it.id] ?: it }
    }

    private fun defaultGroups(): List<DrawerGroup> {
        val groups = ArrayList<DrawerGroup>()
        groups.add(
            DrawerGroup(
                id = MAIN_PAGE_ID,
                kind = GroupKind.MAIN,
                presentation = Presentation.PAGE,
                order = 0,
            )
        )
        groups.add(
            DrawerGroup(
                id = "profile:personal",
                kind = GroupKind.PROFILE,
                presentation = Presentation.PAGE,
                title = context.getString(R.string.all_apps_personal_tab),
                user = Process.myUserHandle(),
                order = 1,
            )
        )
        UserCache.INSTANCE.get(context).userProfiles
            .filter { it != Process.myUserHandle() }
            .forEachIndexed { index, user ->
                groups.add(
                    DrawerGroup(
                        id = "profile:${
                            UserCache.INSTANCE.get(context).getSerialNumberForUser(user)
                        }",
                        kind = GroupKind.PROFILE,
                        presentation = Presentation.PAGE,
                        title = context.getString(R.string.all_apps_work_tab),
                        user = user,
                        order = 2 + index,
                    )
                )
            }
        return groups
    }

    companion object {
        const val MAIN_PAGE_ID = "main"
    }
}