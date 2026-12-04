/*
 * This file is part of Neo Launcher
 * Copyright (c) 2022   Neo Launcher Team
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

package com.neoapps.neolauncher.folder


import android.app.Activity
import android.content.ComponentName
import android.os.Process
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.android.launcher3.Launcher
import com.android.launcher3.R
import com.android.launcher3.folder.Folder
import com.android.launcher3.model.data.FolderInfo
import com.android.launcher3.model.data.ItemInfo
import com.android.launcher3.util.ComponentKey
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.neoapps.neolauncher.compose.components.ComposeSwitchView
import com.neoapps.neolauncher.compose.navigation.Routes
import com.neoapps.neolauncher.preferences.PreferenceActivity

@Composable
fun CustomizeFolderSheet(
    launcher: Launcher,
    folderInfo: FolderInfo,
    folder: Folder,
    onClose: () -> Unit,
) {
    val context = LocalContext.current

    val infoProvider: CustomInfoProvider<ItemInfo> =
        CustomInfoProvider.forItem(context, folderInfo)

    var title by remember { mutableStateOf("") }
    val defaultTitle by remember { mutableStateOf("") }

    DisposableEffect(key1 = null) {
        title = folderInfo.title?.toString() ?: defaultTitle
        onDispose {
            val previousTitle = infoProvider.getCustomTitle(folderInfo)
            val newTitle = if (title != defaultTitle) title else null
            if (newTitle != previousTitle) {
                folderInfo.setTitle(newTitle, launcher.modelWriter)
                folder.folderIcon.onTitleChanged(newTitle)
            }
        }
    }

    CustomizeFolderView(
        launcher = launcher,
        folderInfo = folderInfo,
        title = title,
        onTitleChange = { title = it },
        defaultTitle = "",
        onClose = onClose,
    )
}

@Composable
fun CustomizeFolderView(
    launcher: Launcher,
    folderInfo: FolderInfo,
    title: String,
    onTitleChange: (String) -> Unit,
    defaultTitle: String,
    onClose: () -> Unit = {},
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    val coverMode = remember { mutableStateOf(folderInfo.isCoverMode) }

    val folderComponentKey = remember(folderInfo.id) {
        ComponentKey(
            ComponentName(context.packageName, "folder_${folderInfo.id}"),
            Process.myUserHandle()
        )
    }

    val folderIcon = remember { mutableStateOf(folderInfo.getIcon(launcher)) }
    val editIconLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            folderIcon.value = folderInfo.getIcon(launcher)
            onClose()
        }
    }

    val openEditIcon = {
        editIconLauncher.launch(
            PreferenceActivity.navigateIntent(context, "${Routes.EDIT_ICON}/$folderComponentKey")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalDivider(
            modifier = Modifier.width(48.dp),
            thickness = 2.dp,
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(all = 16.dp)
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = openEditIcon)
        ) {
            Image(
                painter = rememberDrawablePainter(folderIcon.value),
                contentDescription = title,
                modifier = Modifier
                    .requiredSize(64.dp)
            )
        }

        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            modifier = Modifier
                .fillMaxWidth(),
            trailingIcon = {
                if (title != defaultTitle) {
                    IconButton(
                        onClick = { onTitleChange(defaultTitle) }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.undo),
                            contentDescription = stringResource(id = R.string.accessibility_close)
                        )
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12F),
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            ),
            keyboardOptions = KeyboardOptions.Default.copy(
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = {
                keyboardController?.hide()
            }),
            shape = MaterialTheme.shapes.large,
            label = { Text(text = stringResource(id = R.string.folder_name)) },
            isError = title.isEmpty()
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ComposeSwitchView(
                title = stringResource(R.string.folder_cover_mode),
                summary = stringResource(R.string.folder_cover_mode_desc),
                isChecked = folderInfo.isCoverMode,
                index = 0,
                lastIndex = 0,
                onChange = { newValue ->
                    folderInfo.setCoverMode(newValue, launcher.modelWriter)
                    coverMode.value = newValue
                }
            )
        }
    }
}