/* SPDX-License-Identifier: Apache-2.0 */
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package co.aospa.dolby.xiaomi.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import android.media.AudioDeviceInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material3.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import co.aospa.dolby.xiaomi.DolbyController
import co.aospa.dolby.xiaomi.DolbyEndpointPolicy
import co.aospa.dolby.xiaomi.R
import co.aospa.dolby.xiaomi.profiles.ActiveProfileState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Exposes requested settings and observed control state without claiming acoustic measurement. */
private fun statusLabel(state: ActiveProfileState): Int {
    val runtime = state.runtime
    return when {
        !state.loaded || state.error != null -> R.string.dolby_status_unavailable
        !state.enabled -> R.string.dolby_status_off
        runtime.phase == "COMMUNICATION" -> R.string.dolby_status_communication
        runtime.phase == "MEDIA_RESTORE" -> R.string.dolby_status_restoring
        !runtime.hasControl -> R.string.dolby_status_control
        runtime.nativeEnabled == true && runtime.frameworkEnabled == true ->
            R.string.dolby_status_media
        else -> R.string.dolby_status_bypassed
    }
}

/** The live state: what is active, where the sound goes, and the main switch. */
@Composable
internal fun HeroCard(state: ActiveProfileState, toggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(R.string.dolby_enable)
    Surface(
        color =
            if (state.enabled) colors.secondaryContainer else colors.surfaceBright,
        contentColor =
            if (state.enabled) colors.onSecondaryContainer else colors.onSurface,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.toggleable(state.enabled, role = Role.Switch) { toggle() }
                .semantics { contentDescription = label }
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(Modifier.weight(1f)) {
                    Icon(
                        painterResource(R.drawable.dolby_atmos_logo),
                        null,
                        Modifier.height(24.dp),
                    )
                }
                DolbySwitch(state.enabled)
            }
            Text(
                profileLabel(state.key, state.name),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(top = 12.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(stringResource(statusLabel(state)), style = MaterialTheme.typography.titleMedium)
            routeLabel(state.runtime.routedDeviceType)?.let {
                Text(
                    stringResource(R.string.dolby_output_route, stringResource(it)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
internal fun SpeakerTuningRow(controller: DolbyController, state: ActiveProfileState) {
    val runtime = state.runtime
    val scope = rememberCoroutineScope()
    var choosing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val enabled = state.loaded && runtime.hasControl
    val tuning = DolbyEndpointPolicy.SpeakerTuning.fromKey(runtime.speakerTuning)
    DolbyRow(
        headlineContent = { DolbyHeadline(stringResource(R.string.dolby_speaker_tuning_title)) },
        supportingContent = {
            Text(
                stringResource(
                    if (failed) R.string.dolby_setting_failed else speakerTuningLabel(tuning)
                ),
                color =
                    if (failed) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        leadingContent = { SelectionIcon(speakerTuningIcon(tuning), true, enabled) },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
        modifier = Modifier.clickable(enabled = enabled) { choosing = true },
    )
    if (choosing) {
        val choices = DolbyEndpointPolicy.SpeakerTuning.entries
        SelectionSheet(
            title = stringResource(R.string.dolby_speaker_tuning_title),
            labels = choices.map { stringResource(speakerTuningLabel(it)) },
            selected = choices.indexOf(tuning),
            icon = { index -> speakerTuningIcon(choices[index]) },
            onSelect = { index ->
                scope.launch {
                    try {
                        controller.setSpeakerTuning(choices[index])
                        failed = false
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (_: RuntimeException) {
                        failed = true
                    }
                }
            },
            onDismiss = { choosing = false },
            note = stringResource(R.string.dolby_speaker_tuning_help),
        )
    }
}

@Composable
internal fun DolbyStatusDialog(controller: DolbyController, dismiss: () -> Unit) {
    val state by controller.activeState.collectAsState()
    BackdropBlur()
    DolbyDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(R.string.dolby_status_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(statusLabel(state)),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                routeLabel(state.runtime.routedDeviceType)?.let {
                    Text(
                        stringResource(R.string.dolby_output_route, stringResource(it)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                shapes = ButtonDefaults.shapes(),
                onClick = dismiss,
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(
                shapes = ButtonDefaults.shapes(),
                onClick = { controller.requestRefresh() },
            ) {
                Text(stringResource(R.string.dolby_status_refresh))
            }
        },
    )
}

private fun speakerTuningLabel(tuning: DolbyEndpointPolicy.SpeakerTuning): Int =
    when (tuning) {
        DolbyEndpointPolicy.SpeakerTuning.AUTOMATIC -> R.string.dolby_speaker_tuning_auto
        DolbyEndpointPolicy.SpeakerTuning.PORTRAIT -> R.string.dolby_speaker_tuning_portrait
        DolbyEndpointPolicy.SpeakerTuning.LANDSCAPE -> R.string.dolby_speaker_tuning_landscape
    }

/** Null while nothing plays, when the system has not chosen an output yet. */
private fun routeLabel(type: Int?): Int? =
    when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE -> R.string.dolby_route_speaker
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> R.string.dolby_route_wired
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> R.string.dolby_route_bluetooth
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_ACCESSORY,
        AudioDeviceInfo.TYPE_USB_HEADSET -> R.string.dolby_route_usb
        else -> null
    }

private fun speakerTuningIcon(choice: DolbyEndpointPolicy.SpeakerTuning) =
    when (choice) {
        DolbyEndpointPolicy.SpeakerTuning.AUTOMATIC -> Icons.Default.Speaker
        DolbyEndpointPolicy.SpeakerTuning.PORTRAIT -> SpeakerIcons.portrait
        DolbyEndpointPolicy.SpeakerTuning.LANDSCAPE -> SpeakerIcons.landscape
    }
