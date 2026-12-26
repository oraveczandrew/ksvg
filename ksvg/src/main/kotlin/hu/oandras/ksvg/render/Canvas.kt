/*
 *    Copyright (C) 2017 The Android Open Source Project
 *    Copyright 2026 András Oravecz <info@oandras.hu>
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package hu.oandras.ksvg.render

import android.graphics.Canvas
import android.graphics.Paint
import hu.oandras.ksvg.dom.core.Box

internal fun Canvas.saveLayer(box: Box, paint: Paint?): Int {
    return saveLayer(
        /* left = */ box.minX,
        /* top = */ box.minY,
        /* right = */ box.maxX(),
        /* bottom = */ box.maxY(),
        /* paint = */ paint
    )
}

/** Wrap the specified [block] in calls to [Canvas.save] and [Canvas.restoreToCount]. */
internal inline fun Canvas.withSave(block: Canvas.() -> Unit) {
    val checkpoint = save()
    try {
        block()
    } finally {
        restoreToCount(checkpoint)
    }
}

/**
 * Wrap the specified [block] in calls to [Canvas.save]/[Canvas.clipRect] and
 * [Canvas.restoreToCount].
 */
internal inline fun Canvas.withClip(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    block: Canvas.() -> Unit,
) {
    val checkpoint = save()
    clipRect(left, top, right, bottom)
    try {
        block()
    } finally {
        restoreToCount(checkpoint)
    }
}