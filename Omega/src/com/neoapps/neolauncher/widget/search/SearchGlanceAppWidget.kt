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

package com.neoapps.neolauncher.widget.search

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.android.launcher3.Launcher
import com.android.launcher3.R
import com.neoapps.neolauncher.NeoLauncher
import com.neoapps.neolauncher.util.prefs

private val LABEL_MIN_WIDTH = 120.dp

class SearchGlanceAppWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            SearchWidgetContent()
        }
    }
}

@Composable
private fun SearchWidgetContent() {
    val context = LocalContext.current
    val size = LocalSize.current

    var radius by remember { mutableFloatStateOf(0f) }
    val radiusPrefs = context.prefs.profileWindowCornerRadius.getState()
    radius = radiusPrefs.value.coerceAtLeast(8f)

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(GlanceTheme.colors.surfaceVariant)
            .padding(16.dp)
            .cornerRadius(radius.dp)
            .clickable(actionStartActivity(launcherSearchIntent(context))),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = if (size.width >= LABEL_MIN_WIDTH) Alignment.Start
        else Alignment.CenterHorizontally,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_search),
            contentDescription = null,
            modifier = GlanceModifier.size(24.dp)
        )
        if (size.width >= LABEL_MIN_WIDTH) {
            Spacer(modifier = GlanceModifier.width(12.dp))
            Text(
                text = context.getString(R.string.widgets_full_sheet_search_bar_hint),
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

internal fun launcherSearchIntent(context: Context): Intent =
    Intent(Launcher.INTENT_ACTION_ALL_APPS_TOGGLE).apply {
        component = ComponentName(context.packageName, NeoLauncher::class.java.name)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }
