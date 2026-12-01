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

package com.neoapps.neolauncher.preferences

import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.android.launcher3.InvariantDeviceProfile
import com.neoapps.neolauncher.compose.navigation.NavRoute
import com.neoapps.neolauncher.theme.AccentColorOption
import com.neoapps.neolauncher.theme.NeoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.json.JSONObject
import kotlin.reflect.KProperty

open class BooleanPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<Boolean>,
    defaultValue: Boolean = false,
    val confirmAction: ((Context, Boolean, Runnable) -> Unit)? = null,
    onChange: (Boolean) -> Unit = {}
) : PrefDelegate<Boolean>(titleId, summaryId, dataStore, key, defaultValue, onChange)

open class IntPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<Int>,
    val defaultValue: Int = -1,
    val minValue: Int = 0,
    val maxValue: Int = 25,
    val steps: Int = 1,
    val specialOutputs: ((Int) -> String) = Int::toString,
    onChange: (Int) -> Unit = {}
) : PrefDelegate<Int>(titleId, summaryId, dataStore, key, defaultValue, onChange)

class IdpIntPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<Int>,
    val selectDefaultValue: InvariantDeviceProfile.GridOption.() -> Int,
    val specialOutputs: ((Int) -> String) = Int::toString,
    val defaultValue: Int = 0,
    val minValue: Float,
    val maxValue: Float,
    val steps: Int,
    onChange: (Int) -> Unit = {},
) : PrefDelegate<Int>(titleId, summaryId, dataStore, key, defaultValue, onChange) {
    fun defaultValue(defaultGrid: InvariantDeviceProfile.GridOption): Int {
        return selectDefaultValue(defaultGrid)
    }

    fun get(defaultGrid: InvariantDeviceProfile.GridOption): Int {
        val value = getValue()
        return if (value == -1 || value == 0) {
            selectDefaultValue(defaultGrid)
        } else {
            value
        }
    }

    fun set(newValue: Int, defaultGrid: InvariantDeviceProfile.GridOption) {
        if (newValue == selectDefaultValue(defaultGrid)) {
            setValue(-1)
        } else {
            setValue(newValue)
        }
    }

}

open class IntentLauncherPref(
    dataStore: DataStore<Preferences>,
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    key: Preferences.Key<Boolean>,
    @StringRes val positiveAnswerId: Int = -1,
    val defaultValue: Boolean = false,
    val intent: () -> Intent,
    val getter: () -> Boolean,
    onChange: (Boolean) -> Unit = {}
) : PrefDelegate<Boolean>(titleId, summaryId, dataStore, key, defaultValue, onChange)

open class FloatPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<Float>,
    val defaultValue: Float = 0f,
    val minValue: Float,
    val maxValue: Float,
    val steps: Int,
    val specialOutputs: ((Float) -> String) = Float::toString,
    onChange: (Float) -> Unit = {}
) : PrefDelegate<Float>(titleId, summaryId, dataStore, key, defaultValue, onChange)

open class IntSelectionPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<Int>,
    val defaultValue: Int = 0,
    val entries: Map<Int, Int>,
    onChange: (Int) -> Unit = {}
) : PrefDelegate<Int>(titleId, summaryId, dataStore, key, defaultValue, onChange)

open class LongSelectionPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<Long>,
    val defaultValue: Long = 0,
    val entries: () -> Map<Long, String>,
    onChange: (Long) -> Unit = {}
) : PrefDelegate<Long>(titleId, summaryId, dataStore, key, defaultValue, onChange)

open class LongMultiSelectionPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<Set<String>>,
    val defaultValue: Set<Long> = emptySet(),
    val entries: () -> Map<Long, String>,
    onChange: (Set<Long>) -> Unit = { }
) : PrefDelegate<Set<String>>(
    titleId,
    summaryId,
    dataStore,
    key,
    defaultValue.mapTo(mutableSetOf()) { it.toString() },
    { set -> onChange(set.mapTo(mutableSetOf()) { it.toLong() }) }
) {
    private val valueList = arrayListOf<String>()

    init {
        runBlocking(Dispatchers.IO) {
            valueList.addAll(getValue())
        }
    }

    fun getAll(): List<Long> = valueList.map { it.toLong() }

    fun setAll(value: List<Long>) {
        valueList.clear()
        valueList.addAll(value.map { it.toString() })
        return runBlocking(Dispatchers.IO) {
            saveChanges()
        }
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun saveChanges() {
        dataStore.edit { it[key as Preferences.Key<Set<String>>] = valueList.toSet() }
    }
}

open class ColorIntPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    val defaultValue: String = "system_accent",
    key: Preferences.Key<String>,
    val navRoute: NavRoute,
    onChange: (String) -> Unit = {}
) : PrefDelegate<String>(titleId, summaryId, dataStore, key, defaultValue, onChange) {

    fun getColor(): Int {
        return AccentColorOption.fromString(getValue()).accentColor
    }

    @Composable
    fun getColorFromState(): Int {
        return AccentColorOption.fromString(getState().value).accentColor
    }
}

class ThemePref(
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<String>,
    defaultValue: NeoTheme,
    @StringRes titleId: Int = -1,
    @StringRes summaryId: Int = -1,
    onChange: (NeoTheme) -> Unit = {},
) : PrefDelegate<NeoTheme>(
    titleId = titleId,
    defaultValue = defaultValue,
    summaryId = summaryId,
    onChange = onChange,
    dataStore = dataStore,
    key = key,
) {
    @Suppress("UNCHECKED_CAST")
    override fun decode(preferences: Preferences): NeoTheme? =
        (preferences[key as Preferences.Key<String>])
            ?.let { Json.decodeFromString<NeoTheme>(it) }

    @Suppress("UNCHECKED_CAST")
    override fun MutablePreferences.encode(value: NeoTheme) {
        set(key as Preferences.Key<String>, Json.encodeToString(value))
    }
}

open class NavigationPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<String>,
    val navRoute: NavRoute,
    val defaultValue: String = "",
    val endIcon: @Composable (String) -> Unit = {},
    onChange: (String) -> Unit = {},
) : PrefDelegate<String>(titleId, summaryId, dataStore, key, defaultValue, onChange)

class GesturePref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<String>,
    defaultValue: String = "",
) : NavigationPref(
    titleId = titleId,
    summaryId = summaryId,
    dataStore = dataStore,
    key = key,
    navRoute = NavRoute.Gestures.Gesture(key.name),
    defaultValue = defaultValue,
) {
    operator fun getValue(thisRef: Any?, property: KProperty<*>): String {
        return getValue()
    }

    operator fun setValue(thisRef: Any?, property: KProperty<*>, newValue: String) {
        setValue(newValue)
    }
}

open class StringTextPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<String>,
    val defaultValue: String = "",
    val autoValue: String = "",
    val predicate: (String) -> Boolean = { true },
    onChange: (String) -> Unit = {}
) : PrefDelegate<String>(titleId, summaryId, dataStore, key, defaultValue, onChange)

open class StringSelectionPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<String>,
    val defaultValue: String = "",
    val entries: Map<String, String>,
    onChange: (String) -> Unit = { }
) : PrefDelegate<String>(titleId, summaryId, dataStore, key, defaultValue, onChange)

open class StringSetPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<Set<String>>,
    val navRoute: NavRoute,
    val defaultValue: Set<String> = emptySet(),
    onChange: (Set<String>) -> Unit = {}
) : PrefDelegate<Set<String>>(titleId, summaryId, dataStore, key, defaultValue, onChange)

open class StringMultiSelectionPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<Set<String>>,
    val defaultValue: Set<String> = emptySet(),
    val entries: Map<String, Int>,
    onChange: (Set<String>) -> Unit = { }
) : PrefDelegate<Set<String>>(titleId, summaryId, dataStore, key, defaultValue, onChange) {

    private val valueList = arrayListOf<String>()

    init {
        runBlocking(Dispatchers.IO) {
            valueList.addAll(getValue())
        }
    }

    override fun getValue(): Set<String> {
        return runBlocking(Dispatchers.IO) {
            flow.firstOrNull() ?: defaultValue
        }
    }

    fun getAll(): List<String> = valueList

    fun setAll(value: List<String>) {
        valueList.clear()
        valueList.addAll(value)
        return runBlocking(Dispatchers.IO) {
            saveChanges()
        }
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun saveChanges() {
        dataStore.edit { it[key as Preferences.Key<Set<String>>] = valueList.toSet() }
    }
}

open class DialogPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<String>,
    val defaultValue: String = "",
    onChange: (String) -> Unit = {}
) : PrefDelegate<String>(titleId, summaryId, dataStore, key, defaultValue, onChange)

open class StringPref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key: Preferences.Key<String>,
    val defaultValue: String = "",
    val onClick: (() -> Unit)? = null,
    onChange: (String) -> Unit = {},
) : PrefDelegate<String>(titleId, summaryId, dataStore, key, defaultValue, onChange)

class TwoStatePref(
    @StringRes titleId: Int,
    @StringRes summaryId: Int = -1,
    dataStore: DataStore<Preferences>,
    key1: Preferences.Key<Boolean>,
    val key2: Preferences.Key<String>? = null,
    var navRoute: NavRoute? = null,
    val defaultValue1: Boolean = false,
    val defaultValue2: String = "",
    val confirmAction: ((Context, Boolean, Runnable) -> Unit)? = null,
    val entries: Map<String, String> = emptyMap(),
    onChange: (Boolean) -> Unit = {}
) : PrefDelegate<Boolean>(titleId, summaryId, dataStore, key1, defaultValue1, onChange) {
    fun getStringValue(): String {
        return runBlocking(Dispatchers.IO) {
            getStringFlow().firstOrNull() ?: defaultValue2
        }
    }

    suspend fun setStringValue(value: String) {
        if (key2 == null) return
        dataStore.edit { it[key2] = value }
    }

    fun getStringFlow(): Flow<String> {
        if (key2 != null) {
            return dataStore.data.map { it[key2] ?: defaultValue2 }
        } else return emptyFlow()
    }

    @Composable
    fun getStringState(): State<String> {
        return getStringFlow().collectAsState(initial = defaultValue2)
    }
}

abstract class MutableMapPref<K, V>(
    context: Context,
    private val prefKey: String,
    onChange: () -> Unit = {}
) {
    private val valueMap = HashMap<K, V>()
    private val legacyPreferences = LegacyPreferences(context)

    private val onChangeMap: MutableMap<String, () -> Unit> = HashMap()

    init {
        val obj = JSONObject(legacyPreferences.sharedPref().getString(prefKey, "{}"))
        obj.keys().forEach {
            valueMap[unflattenKey(it)] = unflattenValue(obj.getString(it))
        }
        if (onChange !== {}) {
            onChangeMap[prefKey] = onChange
        }
    }

    fun toMap() = HashMap<K, V>(valueMap)

    open fun flattenKey(key: K) = key.toString()

    abstract fun unflattenKey(key: String): K

    open fun flattenValue(value: V) = value.toString()

    abstract fun unflattenValue(value: String): V

    operator fun set(key: K, value: V?) {
        if (value != null) {
            valueMap[key] = value
        } else {
            valueMap.remove(key)
        }
        saveChanges()
    }

    private fun saveChanges() {
        val obj = JSONObject()
        valueMap.entries.forEach { obj.put(flattenKey(it.key), flattenValue(it.value)) }
        legacyPreferences.savePreference(prefKey, obj.toString())
    }

    operator fun get(key: K): V? {
        return valueMap[key]
    }

    fun clear() {
        valueMap.clear()
        saveChanges()
    }
}

class ResettableLazy<out T : Any>(private val create: () -> T) {
    private var initialized = false
    private var currentValue: T? = null

    operator fun getValue(thisRef: Any?, property: KProperty<*>): T {
        if (!initialized) {
            currentValue = create()
            initialized = true
        }
        return currentValue!!
    }
}

abstract class PrefDelegate<T : Any>(
    @StringRes val titleId: Int,
    @StringRes var summaryId: Int = -1,
    protected val dataStore: DataStore<Preferences>,
    val key: Preferences.Key<*>,
    private val defaultValue: T,
    val onChange: (T) -> Unit,
) {
    @Suppress("UNCHECKED_CAST")
    protected open fun decode(preferences: Preferences): T? =
        preferences[key as Preferences.Key<T>]

    @Suppress("UNCHECKED_CAST")
    protected open fun MutablePreferences.encode(value: T) {
        set(key as Preferences.Key<T>, value)
    }

    protected val flow: Flow<T> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences())
            else throw exception
        }
        .map { preferences ->
            decode(preferences) ?: defaultValue
        }
        .distinctUntilChanged()

    @Composable
    fun getState(): State<T> = flow.collectAsState(initial = defaultValue)

    fun flow(): Flow<T> = flow

    open fun getValue(): T {
        return runBlocking(Dispatchers.IO) {
            flow.firstOrNull() ?: defaultValue
        }
    }

    fun setValue(value: T) {
        return runBlocking(Dispatchers.IO) {
            set(value)
        }
    }

    private suspend fun currentValue(): T {
        return flow.first()
    }

    protected open suspend fun set(newValue: T) {
        if (newValue == currentValue()) return
        dataStore.edit { prefs -> prefs.encode(newValue) }
        onChange(newValue)
    }
}