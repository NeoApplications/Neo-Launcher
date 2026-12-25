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

package com.android.launcher3.composelib.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.positionChange

/**
 * A custom gesture detector that branches its drag behavior based on the pointer type.
 * - For [PointerType.Mouse]: Behaves like `detectDragGestures`, initiating a drag immediately upon
 *   movement. This provides a standard, snappy desktop drag-and-drop experience.
 * - For [PointerType.Touch] (and others): Behaves like `detectDragGesturesAfterLongPress`,
 *   requiring the user to hold the pointer in place for the long-press timeout before dragging.
 *
 * @param shouldConsumeEvents Whether to consume the pointer events. If false, events bubble up to
 *   the parent view, allowing for a hand-off to a View-based drag system.
 */
suspend fun PointerInputScope.detectDragGesturesByPointerType(
    onDragStart: (Offset, Boolean) -> Unit,
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit = { _, _ -> },
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    shouldConsumeEvents: Boolean = true,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var isDragging = false
        var wasCancelled = false

        if (down.type == PointerType.Mouse) {
            // Mouse: Start dragging immediately as soon as the pointer moves.
            var drag: PointerInputChange? = down
            do {
                // Wait for the next pointer event in the stream
                val event = awaitPointerEvent()
                drag = event.changes.firstOrNull { it.id == down.id }

                if (drag != null && !drag.isConsumed) {
                    if (drag.pressed) {
                        // Check if we have moved enough to transition from a "click" to a "drag"
                        if (!isDragging) {
                            if (
                                (drag.position - down.position).getDistance() >
                                    viewConfiguration.touchSlop
                            ) {
                                isDragging = true
                                if (shouldConsumeEvents) {
                                    drag.consume()
                                }
                                onDragStart(drag.position, true)
                            }
                        }

                        // If we are currently dragging, calculate the movement and fire the
                        // callback
                        if (isDragging) {
                            val change = drag.positionChange()
                            if (change.getDistance() > 0f) {
                                onDrag(drag, change)
                                if (shouldConsumeEvents) {
                                    drag.consume()
                                }
                            }
                        }
                    }
                } else {
                    wasCancelled = true
                }
            } while (drag != null && drag.pressed && !wasCancelled)
            if (isDragging) {
                if (wasCancelled) onDragCancel() else onDragEnd()
            }
        } else {
            // Touch/Stylus: Wait for a long press before allowing a drag.
            val longPress = awaitLongPressOrCancellation(down.id) != null

            // If long press was successfully detected, start consuming movement as drag events.
            if (longPress) {
                onDragStart(down.position, false)
                isDragging = true
                var drag: PointerInputChange? = down
                do {
                    val event = awaitPointerEvent()
                    drag = event.changes.firstOrNull { it.id == down.id }
                    if (drag != null && !drag.isConsumed) {
                        if (drag.pressed) {
                            val change = drag.positionChange()
                            if (change.getDistance() > 0f) {
                                onDrag(drag, change)
                                if (shouldConsumeEvents) {
                                    drag.consume()
                                }
                            }
                        }
                    } else {
                        wasCancelled = true
                    }
                } while (drag != null && drag.pressed && !wasCancelled)

                if (isDragging) {
                    if (wasCancelled) onDragCancel() else onDragEnd()
                }
            }
        }
    }
}
