/*
 * Copyright (C) 2026 The Android Open Source Project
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

package com.android.launcher3.dragndrop

import android.view.View
import com.android.launcher3.AbstractFloatingView
import com.android.launcher3.R
import com.android.launcher3.UndoDeleteController
import com.android.launcher3.apppairs.AppPairIcon
import com.android.launcher3.dagger.ActivityContextSingleton
import com.android.launcher3.folder.FolderIcon
import com.android.launcher3.homescreenfiles.HomeScreenFilesProvider
import com.android.launcher3.logging.StatsLogManager.LauncherEvent
import com.android.launcher3.model.data.CollectionInfo
import com.android.launcher3.model.data.ItemInfo
import com.android.launcher3.model.data.LauncherAppWidgetInfo
import com.android.launcher3.model.data.WorkspaceItemInfo
import com.android.launcher3.views.ActivityContext
import com.android.launcher3.views.Snackbar
import javax.inject.Inject

/**
 * Handler class for delete target actions that require modifying or interacting with
 * [activityContext]
 */
@ActivityContextSingleton
class ItemDeleteHandler
@Inject
constructor(
    private val activityContext: ActivityContext,
    private val undoDeleteController: UndoDeleteController,
    private val homeScreenFilesProvider: HomeScreenFilesProvider,
) {

    var restoreStateProvider = RestoreStateProvider { Runnable {} }

    /**
     * Removes an item from a collection if the item is in a collection. In the case of collection
     * being folder, we simply remove the item from the folder. In the case of collection being an
     * app pair, we remove the app pair entirely as one of the apps in the pair was removed.
     *
     * @param itemInfo the [ItemInfo] for the view we're looking to remove from a collection
     * @param deleteFromDb whether or not to delete this item from the db.
     * @return true if we removed an item from a collection, false otherwise.
     */
    private fun removeItemFromCollectionIfNecessary(
        itemInfo: ItemInfo,
        deleteFromDb: Boolean,
    ): Boolean {
        val collectionIcon: View? = activityContext.content.getViewByItemId(itemInfo.container)
        if (collectionIcon is FolderIcon) {
            // Remove the shortcut from the folder before removing it from launcher
            val folder = collectionIcon.folder
            folder.removeFolderContent(true, itemInfo)
            return true
        } else if (collectionIcon is AppPairIcon) {
            removeItem(
                collectionIcon.info,
                deleteFromDb,
                "removing app pair because one of its member apps was removed",
            )
            return true
        }
        return false
    }

    /**
     * Unbinds the view for the specified item, and removes the item and all its children.
     *
     * @param itemInfo the [ItemInfo] for this view.
     * @param deleteFromDb whether or not to delete this item from the db.
     * @param reason the reason for removal.
     */
    @JvmOverloads
    fun removeItem(itemInfo: ItemInfo?, deleteFromDb: Boolean, reason: String? = null): Boolean {
        return when (itemInfo) {
            is WorkspaceItemInfo -> {
                if (!removeItemFromCollectionIfNecessary(itemInfo, deleteFromDb)) {
                    activityContext.content.bindItemRemoved(itemInfo)
                }
                if (deleteFromDb) {
                    activityContext.modelWriter.deleteItemFromDatabase(itemInfo, reason)
                }
                true
            }
            is CollectionInfo -> {
                if (!removeItemFromCollectionIfNecessary(itemInfo, deleteFromDb)) {
                    activityContext.content.bindItemRemoved(itemInfo)
                }
                if (deleteFromDb) {
                    activityContext.modelWriter.deleteCollectionAndContentsFromDatabase(itemInfo)
                }
                true
            }
            is LauncherAppWidgetInfo -> {
                activityContext.content.bindItemRemoved(itemInfo)
                if (deleteFromDb) {
                    activityContext.modelWriter.deleteWidgetInfo(
                        itemInfo,
                        activityContext.appWidgetHolder,
                        reason,
                    )
                }
                true
            }
            else -> false
        }
    }

    /** Initiates a delete operation. The operation must be completed using [completeDelete] */
    fun prepareToUndoDelete(item: ItemInfo) {
        // TODO if (item.isFileSystemItem() && HomeScreenFilesUtils.isTrashingEnabled()) {
        if (false) {
            // Home screen file items rely on their own unidirectional data flow
            // (`HomeScreenFilesProvider` -> `HomeScreenFilesUpdateTask`), so there is no need
            // to manually call `mLauncher.modelWriter` from here.
            return
        }
        undoDeleteController.prepareToUndoDelete()
    }

    /** Completes a delete operation for [item] */
    fun completeDelete(item: ItemInfo, reason: String) {
        // TODO if (item.isFileSystemItem() && HomeScreenFilesUtils.isTrashingEnabled()) {
        if (false) {
            onDeleteCompleteForHomeScreenFile(item)
            return
        }

        val stateToRestore = restoreStateProvider.onPrepareToDelete(item)

        removeItem(item, deleteFromDb = true, reason)
        activityContext.content.stripEmptyScreens()

        AbstractFloatingView.closeOpenViews(
            activityContext,
            false,
            AbstractFloatingView.TYPE_WIDGET_RESIZE_FRAME or AbstractFloatingView.TYPE_FOLDER,
        )
        val onDismissed = Runnable {
            // TODO if (item.isFileSystemItem()) {
            if (false) {
                // The old "Delete permanently" action is delayed until `onDismissed`, otherwise
                // it's impossible to restore the file item on "Undo".
//                homeScreenFilesProvider.deletePermanently(
//                    requireNotNull(requireNotNull(item.intent).data)
//                )
            }
            undoDeleteController.commit()
        }
        val onUndoClicked = Runnable {
            stateToRestore.run()
            undoDeleteController.abort()
            activityContext.statsLogManager.logger().log(LauncherEvent.LAUNCHER_UNDO)
        }

        Snackbar.show(
            activityContext,
            R.string.item_removed,
            R.string.undo,
            onDismissed,
            onUndoClicked,
        )
    }

    private fun onDeleteCompleteForHomeScreenFile(item: ItemInfo) {
        val title = item.title.toString()
        val restoreFromTrashResultHandler: (Boolean) -> Unit = { success ->
            if (!success) {
                Snackbar.show(
                    activityContext,
                    R.string.home_screen_files_restore_from_trash_error_message,
                )
                /*onDismissed=*/ {}
            }
        }
        val moveToTrashResultHandler: (String?) -> Unit = { trashPath ->
            if (trashPath != null) {
                // Attempt to restore items to their original location if possible.
//                TODO val extras =
//                    HomeScreenFilesUpdate.Extras.builder().findSpaceStartingFrom(item).build()
//                Snackbar.show(
//                    activityContext,
//                    activityContext
//                        .asContext()
//                        .resources
//                        .getString(R.string.home_screen_files_moved_to_trash_message),
//                    R.string.undo,
//                    /*onDismissed=*/ {},
//                    /*onActionClicked=*/ {
//                        homeScreenFilesProvider
//                            .restoreFromTrash(trashPath, extras)
//                            .thenAcceptAsync(
//                                restoreFromTrashResultHandler,
//                                activityContext.uiExecutor,
//                            )
//                    },
//                )
            } else {
                Snackbar.show(
                    activityContext,
                    R.string.home_screen_files_move_to_trash_error_message,
                )
                /*onDismissed=*/ {}
            }
        }

//        TODO homeScreenFilesProvider
//            .moveToTrash(title)
//            .thenAcceptAsync(moveToTrashResultHandler, activityContext.uiExecutor)
    }

    /**
     * Interface to allow target [ActivityContext]'s UI to save and restore some state if an action
     * is aborted
     */
    fun interface RestoreStateProvider {

        /**
         * Called when preparing to delete [item]. The result is executed if the action is aborted,
         * giving the opportunity to the provider to restore its state. In case of a commit, this
         * result is discarded.
         */
        fun onPrepareToDelete(item: ItemInfo): Runnable
    }
}
