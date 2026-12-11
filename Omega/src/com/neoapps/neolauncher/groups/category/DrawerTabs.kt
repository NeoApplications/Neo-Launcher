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

import android.content.Context
import android.os.Process
import android.os.UserHandle
import com.android.launcher3.pm.UserCache
import com.android.launcher3.util.ComponentKey
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

typealias GroupId = String

enum class Presentation { PAGE, CARD }

enum class GroupKind { MAIN, PROFILE, FLOWERPOT, MANUAL }

enum class ExclusionScope { PAGE, GLOBAL }

enum class CategoryMode { NONE, TABS, TABS_AND_FOLDERS }

data class DrawerGroup(
    val id: GroupId,
    val kind: GroupKind,
    val presentation: Presentation,
    val title: String? = null,
    val color: Int? = null,
    val user: UserHandle? = null,
    val matchesAll: Boolean = false,
    val potName: String? = null,
    val members: Set<ComponentKey> = emptySet(),
    val hideMembers: Boolean = true,
    val exclusionScope: ExclusionScope = ExclusionScope.PAGE,
    val containerId: GroupId? = null,
    val order: Int = 0,
    val enabled: Boolean = true,
) {
    val isPage get() = presentation == Presentation.PAGE
    val isCard get() = presentation == Presentation.CARD
    val isSmart get() = kind == GroupKind.FLOWERPOT
    val isWork get() = user != null && user != Process.myUserHandle()

    object Codec {

        const val VERSION = 3

        private const val KEY_VERSION = "version"
        private const val KEY_MODE = "categoryMode"
        private const val KEY_GROUPS = "groups"

        private const val KEY_ID = "id"
        private const val KEY_KIND = "kind"
        private const val KEY_PRESENTATION = "presentation"
        private const val KEY_TITLE = "title"
        private const val KEY_COLOR = "color"
        private const val KEY_USER = "user"
        private const val KEY_MATCHES_ALL = "matchesAll"
        private const val KEY_POT = "potName"
        private const val KEY_MEMBERS = "items"
        private const val KEY_HIDE_MEMBERS = "hideMembers"
        private const val KEY_EXCLUSION_SCOPE = "exclusionScope"
        private const val KEY_CONTAINER = "containerId"
        private const val KEY_ORDER = "order"
        private const val KEY_ENABLED = "enabled"

        fun encode(snapshot: DrawerGroupsSnapshot, context: Context): String {
            val root = JSONObject()
            root.put(KEY_VERSION, VERSION)
            root.put(KEY_MODE, snapshot.categoryMode.name)
            val groups = JSONArray()
            snapshot.groups.forEach { groups.put(it.toJson(context)) }
            root.put(KEY_GROUPS, groups)
            return root.toString()
        }

        fun decode(raw: String, context: Context): DrawerGroupsSnapshot {
            if (raw.isBlank()) return DrawerGroupsSnapshot(
                emptyList(),
                CategoryMode.TABS_AND_FOLDERS
            )
            return try {
                val root = JSONObject(raw)
                val mode =
                    root.optString(KEY_MODE).toEnum<CategoryMode>() ?: CategoryMode.TABS_AND_FOLDERS
                val array = root.optJSONArray(KEY_GROUPS) ?: JSONArray()
                val groups = (0 until array.length()).mapNotNull {
                    array.optJSONObject(it)?.toGroup(context)
                }
                DrawerGroupsSnapshot(groups, mode)
            } catch (_: JSONException) {
                DrawerGroupsSnapshot(emptyList(), CategoryMode.TABS_AND_FOLDERS)
            }
        }

        private fun DrawerGroup.toJson(context: Context): JSONObject {
            val userCache = UserCache.INSTANCE.get(context)
            return JSONObject().apply {
                put(KEY_ID, id)
                put(KEY_KIND, kind.name)
                put(KEY_PRESENTATION, presentation.name)
                put(KEY_TITLE, title ?: JSONObject.NULL)
                put(KEY_COLOR, color ?: JSONObject.NULL)
                put(KEY_USER, user?.let { userCache.getSerialNumberForUser(it) } ?: JSONObject.NULL)
                put(KEY_MATCHES_ALL, matchesAll)
                put(KEY_POT, potName ?: JSONObject.NULL)
                put(KEY_MEMBERS, JSONArray(members.map(ComponentKey::toString)))
                put(KEY_HIDE_MEMBERS, hideMembers)
                put(KEY_EXCLUSION_SCOPE, exclusionScope.name)
                put(KEY_CONTAINER, containerId ?: JSONObject.NULL)
                put(KEY_ORDER, order)
                put(KEY_ENABLED, enabled)
            }
        }

        private fun JSONObject.toGroup(context: Context): DrawerGroup? {
            val id = optString(KEY_ID).takeIf { it.isNotEmpty() } ?: return null
            val user = if (isNull(KEY_USER)) {
                null
            } else {
                UserCache.INSTANCE.get(context).getUserForSerialNumber(getLong(KEY_USER))
            }
            return DrawerGroup(
                id = id,
                kind = optString(KEY_KIND).toEnum<GroupKind>() ?: GroupKind.MANUAL,
                presentation = optString(KEY_PRESENTATION).toEnum<Presentation>()
                    ?: Presentation.PAGE,
                title = optStringOrNull(KEY_TITLE),
                color = if (isNull(KEY_COLOR)) null else getInt(KEY_COLOR),
                user = user,
                matchesAll = optBoolean(KEY_MATCHES_ALL, false),
                potName = optStringOrNull(KEY_POT),
                members = optJSONArray(KEY_MEMBERS).toComponentKeys(),
                hideMembers = optBoolean(KEY_HIDE_MEMBERS, true),
                exclusionScope = optString(KEY_EXCLUSION_SCOPE).toEnum<ExclusionScope>()
                    ?: ExclusionScope.PAGE,
                containerId = optStringOrNull(KEY_CONTAINER),
                order = optInt(KEY_ORDER, 0),
                enabled = optBoolean(KEY_ENABLED, true),
            )
        }

        private fun JSONObject.optStringOrNull(key: String): String? =
            if (has(key) && !isNull(key)) getString(key) else null

        private fun JSONArray?.toComponentKeys(): Set<ComponentKey> {
            if (this == null) return emptySet()
            val keys = HashSet<ComponentKey>()
            for (i in 0 until length()) {
                ComponentKey.fromString(optString(i))?.let(keys::add)
            }
            return keys
        }

        private inline fun <reified T : Enum<T>> String.toEnum(): T? =
            enumValues<T>().firstOrNull { it.name == this }
    }
}

data class DrawerGroupsSnapshot(
    val groups: List<DrawerGroup>,
    val categoryMode: CategoryMode,
    val hasWorkApps: Boolean = false,
)