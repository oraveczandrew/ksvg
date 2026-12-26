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

package hu.oandras.ksvg.filtering

import org.junit.Test
import java.util.*

/**
 * Differential coverage for the handwritten spot-diffuse-linear vector loops
 * (SSSE3 4-wide, AVX2 8-wide): forced backend vs forced scalar vs the Kotlin
 * oracle over seeded randomized configs (geometries incl. non-%4 widths,
 * k incl. negative, colored lights, spot cone/target variants). Fixed seed
 * => deterministic. Complements the corpus parity tests where the corpus has
 * a single linear spot case.
 */
class SpotDiffuseLinearFuzzTest {

    @Test
    fun vectorLinearMatchesKotlinOnFuzz() {
        assertNativeBackendAvailable()
        // Fuzz every vector backend this host offers (SSSE3/AVX2 on x86,
        // NEON64/NEON32 on ARM); scalar is the oracle itself, nothing to
        // compare it against.
        val backends = getBackendsFor(LightingNative.nativeBackend())
            .filter { it == SIMD_SSSE3 || it == SIMD_AVX2 || it == SIMD_NEON64 || it == SIMD_NEON32 }
        assert(backends.isNotEmpty()) { "no vector backend advertised on this host" }

        for (b in backends) {
            runFuzzFor(b, backendName(b))
        }
    }

    private fun runFuzzFor(backend: Int, name: String) {
        val rnd = Random(123456789L)
        val widths = intArrayOf(16, 13, 27, 30, 32, 9)
        val ks = floatArrayOf(0f, 0.5f, 1f, 2f, -1f)
        val lights = arrayOf(
            intArrayOf(255, 255, 255),
            intArrayOf(255, 0, 0),
            intArrayOf(10, 200, 30),
            intArrayOf(0, 0, 0),
        )
        var caseNo = 0
        for (w in widths) {
            val h = 12
            for (k in ks) {
                for (lrgb in lights) {
                    val params = doubleArrayOf(
                        2.0 + rnd.nextDouble() * 14.0,
                        2.0 + rnd.nextDouble() * 8.0,
                        20.0 + rnd.nextDouble() * 120.0,
                        2.0 + rnd.nextDouble() * 10.0,
                        2.0 + rnd.nextDouble() * 6.0,
                        0.0,
                        15.0 + rnd.nextDouble() * 60.0,
                    )
                    val size = w * h
                    val pix = IntArray(size) { rnd.nextInt() }
                    for (linear in booleanArrayOf(false, true)) {
                        val ref = IntArray(size)
                        val out = IntArray(size)
                        val outScalar = IntArray(size)
                        KotlinKernels.lighting(
                            pix = pix,
                            out = ref,
                            width = w,
                            height = h,
                            clipLeft = 0,
                            clipTop = 0,
                            clipRight = w,
                            clipBottom = h,
                            surfaceScaleNormalized = 1f,
                            invCanvasScaleX = 1.0,
                            invCanvasScaleY = 1.0,
                            userLeft = 0.0,
                            userTop = 0.0,
                            originX = 0.0,
                            originY = 0.0,
                            unitSizeX = 1.0,
                            unitSizeY = 1.0,
                            canvasScaleX = 1f,
                            canvasScaleY = 1f,
                            lightType = 2,
                            specular = false,
                            k = k,
                            exponent = 1f,
                            lightR = lrgb[0],
                            lightG = lrgb[1],
                            lightB = lrgb[2],
                            params = params,
                            premultipliedOutput = false,
                            useLinear = linear,
                        )
                        LightingNative.applyForced(
                            pix = pix,
                            out = out,
                            width = w,
                            height = h,
                            clipLeft = 0,
                            clipTop = 0,
                            clipRight = w,
                            clipBottom = h,
                            surfaceScaleNormalized = 1f,
                            invCanvasScaleX = 1.0,
                            invCanvasScaleY = 1.0,
                            userLeft = 0.0,
                            userTop = 0.0,
                            originX = 0.0,
                            originY = 0.0,
                            unitSizeX = 1.0,
                            unitSizeY = 1.0,
                            canvasScaleX = 1f,
                            canvasScaleY = 1f,
                            lightType = 2,
                            specular = false,
                            k = k,
                            exponent = 1f,
                            lightR = lrgb[0],
                            lightG = lrgb[1],
                            lightB = lrgb[2],
                            params = params,
                            premultipliedOutput = false,
                            useLinear = linear,
                            simdBackend = backend,
                        )
                        LightingNative.applyForced(
                            pix = pix,
                            out = outScalar,
                            width = w,
                            height = h,
                            clipLeft = 0,
                            clipTop = 0,
                            clipRight = w,
                            clipBottom = h,
                            surfaceScaleNormalized = 1f,
                            invCanvasScaleX = 1.0,
                            invCanvasScaleY = 1.0,
                            userLeft = 0.0,
                            userTop = 0.0,
                            originX = 0.0,
                            originY = 0.0,
                            unitSizeX = 1.0,
                            unitSizeY = 1.0,
                            canvasScaleX = 1f,
                            canvasScaleY = 1f,
                            lightType = 2,
                            specular = false,
                            k = k,
                            exponent = 1f,
                            lightR = lrgb[0],
                            lightG = lrgb[1],
                            lightB = lrgb[2],
                            params = params,
                            premultipliedOutput = false,
                            useLinear = linear,
                            simdBackend = SIMD_SCALAR,
                        )
                        assertColorArrayEquals("scalar-vs-kotlin case $caseNo (w=$w k=$k rgb=${lrgb.toList()} linear=$linear)", ref, outScalar)
                        // Raw FE 9.10: D = kd*N.L*L + final clamp01, so k<0 lights
                        // back-faces on every backend (rsvg oracle: 378/384 px lit).
                        // No skip: all backends implement the raw formula now.
                        assertColorArrayEquals("$name-vs-scalar case $caseNo (w=$w k=$k rgb=${lrgb.toList()} linear=$linear)", outScalar, out)
                        assertColorArrayEquals("$name fuzz case $caseNo (w=$w k=$k rgb=${lrgb.toList()} linear=$linear)", ref, out)
                        caseNo++
                    }
                }
            }
        }
    }
}
