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

package com.neoapps.neolauncher.groups.category

import android.os.Process
import com.android.launcher3.model.data.ItemInfo
import com.android.launcher3.util.ComponentKey
import com.android.launcher3.util.ItemInfoMatcher
import java.util.function.Predicate

data class DrawerPage(
    // null = main page
    val group: DrawerGroup?,
    val cards: List<DrawerGroup>,
    val excluded: Set<ComponentKey>,
    val matcher: Predicate<ItemInfo>?,
) {
    val title get() = group?.title

    val isWork get() = group?.isWork ?: false
}

data class DrawerContent(
    val pages: List<DrawerPage> = emptyList(),
    val assignments: Map<ComponentKey, Set<GroupId>> = emptyMap(),
    val issues: List<GroupIssue> = emptyList(),
    val showTabStrip: Boolean = false,
) {
    companion object {
        object Resolver {
            fun resolve(
                snapshot: DrawerGroupsSnapshot,
                hasWorkApps: Boolean,
                potMatches: (potName: String) -> Set<ComponentKey> = { emptySet() },
            ): DrawerContent {
                val issues = ArrayList<GroupIssue>()
                val withCards = snapshot.categoryMode == CategoryMode.TABS_AND_FOLDERS
                val groups = snapshot.groups.filter { withCards || it.isPage }.map { group ->
                    if (group.kind == GroupKind.FLOWERPOT) {
                        group.copy(members = group.potName?.let(potMatches).orEmpty())
                    } else {
                        group
                    }
                }

                val enabledPages = groups
                    .filter { it.isPage && it.enabled && it.isVisible(hasWorkApps) }
                    .sortedBy { it.order }
                val visiblePages = enabledPages.ifEmpty {
                    groups.filter { it.isPage && it.isVisible(hasWorkApps) }.sortedBy { it.order }
                        .take(1)
                }
                val pages = if (snapshot.categoryMode == CategoryMode.NONE) visiblePages.take(1)
                else visiblePages
                val pageIds = pages.mapTo(HashSet()) { it.id }
                // A page hidden only because of the work-apps split keeps its cards on the first page.
                val hiddenPages = groups.asSequence()
                    .filter { it.isPage && it.enabled && !pageIds.contains(it.id) }
                    .mapTo(HashSet()) { it.id }
                val fallbackId = pages.firstOrNull()?.id

                val cardsByPage = HashMap<GroupId, MutableList<DrawerGroup>>()
                groups.asSequence()
                    .filter { !it.isPage && it.enabled }
                    .forEach { card ->
                        val container = card.containerId
                        val host = when {
                            container != null && pageIds.contains(container)     -> container
                            container != null && hiddenPages.contains(container) -> fallbackId
                            else                                                 -> null
                        }
                        if (host == null) {
                            issues.add(GroupIssue.OrphanContainer(card.id))
                        } else {
                            cardsByPage.getOrPut(host) { mutableListOf() }.add(card)
                        }
                    }

                val resolved = pages.map { page ->
                    DrawerPage(
                        group = page,
                        cards = resolveCards(cardsByPage[page.id].orEmpty(), issues),
                        excluded = excludedFor(page, groups),
                        matcher = matcherFor(page),
                    )
                }

                val assignments = HashMap<ComponentKey, MutableSet<GroupId>>()
                resolved.forEach { page ->
                    page.group?.members?.forEach {
                        assignments.getOrPut(it) { mutableSetOf() }.add(page.group.id)
                    }
                    page.cards.forEach { card ->
                        card.members.forEach {
                            assignments.getOrPut(it) { mutableSetOf() }.add(card.id)
                        }
                    }
                }

                return DrawerContent(
                    pages = resolved,
                    assignments = assignments,
                    issues = issues,
                    showTabStrip = resolved.size > 1 && snapshot.categoryMode != CategoryMode.NONE,
                )
            }

            private fun resolveCards(
                cards: List<DrawerGroup>,
                issues: MutableList<GroupIssue>,
            ): List<DrawerGroup> {
                val claimed = HashSet<ComponentKey>()
                return cards.sortedBy { it.order }.map { card ->
                    val kept = card.members.filterTo(HashSet()) { claimed.add(it) }
                    card.members.forEach {
                        if (!kept.contains(it)) issues.add(GroupIssue.DuplicateMember(card.id, it))
                    }
                    card.copy(members = kept)
                }
            }

            private fun excludedFor(
                page: DrawerGroup,
                groups: List<DrawerGroup>
            ): Set<ComponentKey> {
                val excluded = HashSet<ComponentKey>()
                groups.asSequence()
                    .filter { it.enabled && !it.isPage && it.hideMembers && it.containerId == page.id }
                    .forEach { excluded.addAll(it.members) }
                if (page.kind == GroupKind.MANUAL || page.kind == GroupKind.FLOWERPOT) return excluded
                groups.asSequence()
                    .filter {
                        it.enabled && it.hideMembers &&
                                it.exclusionScope == ExclusionScope.GLOBAL && it.id != page.id
                    }
                    .forEach { excluded.addAll(it.members) }
                return excluded
            }

            private fun matcherFor(page: DrawerGroup): Predicate<ItemInfo>? = when {
                page.kind == GroupKind.MAIN || page.matchesAll -> null
                page.kind == GroupKind.PROFILE                 ->
                    ItemInfoMatcher.ofUser(page.user ?: Process.myUserHandle())

                else                                           -> Predicate<ItemInfo> { info ->
                    page.members.contains(ComponentKey(info.targetComponent, info.user))
                }
            }

            private fun DrawerGroup.isVisible(hasWorkApps: Boolean): Boolean = when (kind) {
                GroupKind.MAIN    -> !hasWorkApps
                GroupKind.PROFILE -> hasWorkApps == !matchesAll
                else              -> true
            }
        }
    }
}

sealed interface GroupIssue {
    val groupId: GroupId

    data class DuplicateMember(override val groupId: GroupId, val member: ComponentKey) : GroupIssue
    data class OrphanContainer(override val groupId: GroupId) : GroupIssue
}
