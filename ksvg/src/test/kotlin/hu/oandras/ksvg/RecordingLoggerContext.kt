/*
 *    Copyright 2026 András Oravecz <info@oandras.hu>
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        https://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */
package hu.oandras.ksvg

import hu.oandras.ksvg.logger.LoggerContext

/**
 * [LoggerContext] test fake that records every logged message (all levels
 * loggable). Wrap it with [hu.oandras.ksvg.logger.wrapAsUnsupportedFeatureScope] to assert
 * per-parse warning dedup.
 */
class RecordingLoggerContext : LoggerContext {
    val messages = mutableListOf<String>()

    override fun log(level: Int, tag: String, message: String) {
        messages.add(message)
    }

    override fun isLoggable(tag: String, level: Int): Boolean = true
}
