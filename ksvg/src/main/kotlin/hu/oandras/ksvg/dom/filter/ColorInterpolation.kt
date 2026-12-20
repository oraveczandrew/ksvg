/*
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

package hu.oandras.ksvg.dom.filter

import androidx.annotation.IntDef

/**
 * SVG `color-interpolation` / `color-interpolation-filters`.
 *
 * [UNSPECIFIED] (-1) means "not specified"; the effective default for filters
 * is [LINEAR_RGB] per the SVG spec.
 */
@Retention(AnnotationRetention.SOURCE)
@IntDef(
    value = [
        ColorInterpolation.AUTO,
        ColorInterpolation.SRGB,
        ColorInterpolation.LINEAR_RGB,
        ColorInterpolation.UNSPECIFIED,
    ]
)
internal annotation class ColorInterpolation {
    companion object {
        internal const val UNSPECIFIED: Int = -1

        internal const val AUTO: Int = 0
        internal const val SRGB: Int = 1
        internal const val LINEAR_RGB: Int = 2

        /** Parses a `color-interpolation[-filters]` value; returns [UNSPECIFIED] when invalid. */
        internal fun parse(value: String): Int {
            return when {
                value.equals("auto", ignoreCase = true) -> AUTO
                value.equals("sRGB", ignoreCase = true) -> SRGB
                value.equals("linearRGB", ignoreCase = true) -> LINEAR_RGB
                else -> UNSPECIFIED
            }
        }
    }
}
