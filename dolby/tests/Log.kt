/* SPDX-License-Identifier: Apache-2.0 */
package android.util

object Log {
    const val DEBUG = 3

    fun isLoggable(tag: String, level: Int) = false

    fun d(tag: String, message: String) = 0
}
