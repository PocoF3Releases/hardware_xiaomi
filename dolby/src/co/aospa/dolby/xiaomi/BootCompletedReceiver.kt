/*
 * Copyright (C) 2023-24 Paranoid Android
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserHandle
import android.util.Log
import kotlinx.coroutines.*

private const val TAG = "XiaomiDolby-Boot"

/**
 * The output-mix DAP effect is shared by the whole device. Only the main user may start it
 * unattended: another user's process has its own preferences and, with the same effect
 * priority, would take control away from the main user.
 */
private fun isMainUser() = UserHandle.myUserId() == UserHandle.USER_SYSTEM

/** Persistent app processes can be recreated without another boot broadcast. */
class DolbyApplication : Application() {
    internal val controller by lazy { DolbyController(this) }

    override fun onCreate() {
        super.onCreate()
        if (!isMainUser()) return
        GameEffectController.getInstance(this).start()
        DolbyController.getInstance(this)
    }
}

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!isMainUser()) return
        // The receiver is exported for the boot broadcasts, which only the
        // system can send. Ignore explicit intents with any other action.
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            Log.w(TAG, "Ignoring unexpected intent: $action")
            return
        }
        Log.d(TAG, "Received intent: $action")
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                GameEffectController.getInstance(context).start()
                val controller = DolbyController.getInstance(context)
                controller.awaitReady()
                if (action == Intent.ACTION_BOOT_COMPLETED) controller.onBootCompleted()
            } catch (error: RuntimeException) {
                Log.e(TAG, "Dolby initialization failed", error)
            } finally { pending.finish() }
        }
    }
}
