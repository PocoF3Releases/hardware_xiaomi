/* SPDX-License-Identifier: Apache-2.0 */
package co.aospa.dolby.xiaomi.ui

import android.media.AudioAttributes
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import co.aospa.dolby.xiaomi.*
import co.aospa.dolby.xiaomi.DolbyConstants
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_BASS
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_DIALOGUE
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_DIALOGUE_AMOUNT
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_DIALOGUE_DUCKING
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_GEQ
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_HP_DISTANCE
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_HP_VIRTUALIZER
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_IEQ
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_IEQ_AMOUNT
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_REVERB
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_REVERB_AMOUNT
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_SPK_VIRTUALIZER
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_VIRTUAL_BASS
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_VOLUME
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.PREF_VOLUME_AMOUNT
import co.aospa.dolby.xiaomi.R
import co.aospa.dolby.xiaomi.geq.ui.EqualizerPanel
import co.aospa.dolby.xiaomi.preference.DolbyOutputRoute
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** One setting of a group. An invisible one folds away. */
private class DolbyOption(
    val key: String,
    val visible: Boolean = true,
    val content: @Composable () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MainScreen(controller: DolbyController, modifier: Modifier) {
    val state by controller.activeState.collectAsState()
    val context = LocalContext.current
    var failure by remember { mutableStateOf(false) }
    var profiles by remember { mutableStateOf(false) }
    var ieq by remember { mutableStateOf(false) }
    var route by remember { mutableStateOf(DolbyOutputRoute.Visibility(false, false)) }
    DisposableEffect(context) {
        val audio = context.getSystemService(AudioManager::class.java)
        val media = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
        val listener =
            AudioManager.OnDevicesForAttributesChangedListener { _, devices ->
                route = DolbyOutputRoute.visibility(devices.orEmpty().map { it.type })
            }
        var registered = false
        try {
            route =
                DolbyOutputRoute.visibility(audio.getDevicesForAttributes(media).map { it.type })
            audio.addOnDevicesForAttributesChangedListener(media, context.mainExecutor, listener)
            registered = true
        } catch (_: RuntimeException) {
            route = DolbyOutputRoute.Visibility(false, false)
        }
        onDispose {
            if (registered)
                try {
                    audio.removeOnDevicesForAttributesChangedListener(listener)
                } catch (_: RuntimeException) {}
        }
    }
    val scope = rememberCoroutineScope()
    fun apply(key: String, value: Any) {
        scope.launch {
            try {
                controller.updateSetting(key, value)
                failure = false
            } catch (_: RuntimeException) {
                failure = true
            }
        }
    }
    fun toggle(key: String) {
        scope.launch {
            try {
                controller.toggleSetting(key)
                failure = false
            } catch (_: RuntimeException) {
                failure = true
            }
        }
    }
    fun checked(key: String) = state.settings[key] as? Boolean ?: false
    val enabled = state.enabled && state.loaded
    val motion = MaterialTheme.motionScheme
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        HeroCard(state) {
            scope.launch {
                try {
                    controller.toggleEnabled()
                    failure = false
                } catch (_: RuntimeException) {
                    failure = true
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val tuning = state.runtime.speakerTuningSupported
            EqualizerPanel(Modifier.fillMaxWidth(), connectedBelow = tuning) {
                DolbyRow(
                    headlineContent = {
                        DolbyHeadline(stringResource(R.string.dolby_profile_title))
                    },
                    supportingContent = { Text(profileLabel(state.key, state.name)) },
                    leadingContent = { SelectionIcon(profileIcon(state.base), true) },
                    trailingContent = {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                    },
                    modifier = Modifier.clickable { profiles = true },
                )
            }
            if (tuning)
                EqualizerPanel(Modifier.fillMaxWidth(), connectedAbove = true) {
                    SpeakerTuningRow(controller, state)
                }
        }
        val tone = mutableListOf<DolbyOption>()
        val voice = mutableListOf<DolbyOption>()
        val surround = mutableListOf<DolbyOption>()
        fun toggle(rows: MutableList<DolbyOption>, key: String, title: Int, summary: Int) {
            rows += DolbyOption(key) {
                DolbyRow(
                    headlineContent = { DolbyHeadline(stringResource(title)) },
                    supportingContent = { Text(stringResource(summary)) },
                    modifier =
                        Modifier.toggleable(checked(key), enabled = enabled, role = Role.Switch) {
                            toggle(key)
                        },
                    trailingContent = {
                        DolbySwitch(checked(key), enabled)
                    },
                )
            }
        }
        fun amount(
            rows: MutableList<DolbyOption>,
            key: String,
            title: Int,
            range: IntRange,
            visible: Boolean,
        ) {
            rows += DolbyOption(key, visible) {
                val saved = (state.settings[key] as? Int ?: range.first).coerceIn(range)
                var value by remember(state.key, saved) { mutableFloatStateOf(saved.toFloat()) }
                Column(
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(title),
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            "${value.roundToInt()} / ${range.last}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ExpressiveValueSlider(
                        value = value,
                        onValueChange = { value = it },
                        onFinished = { apply(key, value.roundToInt()) },
                        range = range.first.toFloat()..range.last.toFloat(),
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        tone += DolbyOption(PREF_IEQ) {
            DolbyRow(
                headlineContent = { DolbyHeadline(stringResource(R.string.dolby_ieq)) },
                leadingContent = {
                    SelectionIcon(ieqIcon(state.settings[PREF_IEQ] as? Int ?: 0), true, enabled)
                },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                supportingContent = {
                    val index = (state.settings[PREF_IEQ] as? Int ?: 0).coerceIn(0, 3)
                    Text(context.resources.getStringArray(R.array.dolby_ieq_entries)[index])
                },
                modifier = Modifier.clickable(enabled = enabled) { ieq = true },
            )
        }
        amount(
            tone,
            PREF_IEQ_AMOUNT,
            R.string.dolby_ieq_amount,
            DolbyConstants.IEQ_AMOUNT_RANGE,
            visible = (state.settings[PREF_IEQ] as? Int ?: 0) != 0,
        )
        toggle(tone, PREF_GEQ, R.string.dolby_geq_enable, R.string.dolby_geq_enable_summary)
        toggle(tone, PREF_BASS, R.string.dolby_bass_enhancer, R.string.dolby_bass_summary_compact)
        // Virtual bass is tuned for the small built-in speakers only.
        if (route.speaker)
            toggle(
                tone,
                PREF_VIRTUAL_BASS,
                R.string.dolby_virtual_bass,
                R.string.dolby_virtual_bass_summary,
            )
        toggle(voice, PREF_DIALOGUE, R.string.dolby_dialogue_enhancer, R.string.dolby_dialogue_summary)
        amount(
            voice,
            PREF_DIALOGUE_AMOUNT,
            R.string.dolby_dialogue_strength_title,
            DolbyConstants.DIALOGUE_AMOUNT_RANGE,
            visible = checked(PREF_DIALOGUE),
        )
        amount(
            voice,
            PREF_DIALOGUE_DUCKING,
            R.string.dolby_dialogue_ducking,
            DolbyConstants.DIALOGUE_DUCKING_RANGE,
            visible = checked(PREF_DIALOGUE),
        )
        toggle(voice, PREF_REVERB, R.string.dolby_reverb_suppression, R.string.dolby_reverb_summary)
        amount(
            voice,
            PREF_REVERB_AMOUNT,
            R.string.dolby_reverb_amount,
            DolbyConstants.REVERB_AMOUNT_RANGE,
            visible = checked(PREF_REVERB),
        )
        if (context.resources.getBoolean(R.bool.dolby_volume_leveler_supported)) {
            toggle(
                voice,
                PREF_VOLUME,
                R.string.dolby_volume_leveler,
                R.string.dolby_volume_summary_compact,
            )
            amount(
                voice,
                PREF_VOLUME_AMOUNT,
                R.string.dolby_volume_amount,
                DolbyConstants.VOLUME_AMOUNT_RANGE,
                visible = checked(PREF_VOLUME),
            )
        }
        if (route.speaker)
            toggle(
                surround,
                PREF_SPK_VIRTUALIZER,
                R.string.dolby_spk_virtualizer,
                R.string.dolby_speaker_summary,
            )
        if (route.headphones) {
            toggle(
                surround,
                PREF_HP_VIRTUALIZER,
                R.string.dolby_hp_virtualizer,
                R.string.dolby_headphone_summary,
            )
            amount(
                surround,
                PREF_HP_DISTANCE,
                R.string.dolby_hp_distance,
                DolbyConstants.HP_DISTANCE_RANGE,
                visible = checked(PREF_HP_VIRTUALIZER),
            )
        }
        listOf(
                R.string.dolby_category_tone to tone,
                R.string.dolby_category_voice to voice,
                R.string.dolby_category_surround to surround,
            )
            .filter { it.second.isNotEmpty() }
            .forEach { (title, rows) ->
                Column {
                    DolbySection(stringResource(title))
                    Spacer(Modifier.height(12.dp))
                    val last = rows.indexOfLast { it.visible }
                    rows.forEachIndexed { index, row ->
                        key(row.key) {
                            AnimatedVisibility(
                                row.visible,
                                enter =
                                    expandVertically(motion.defaultSpatialSpec(), Alignment.Top) +
                                        fadeIn(motion.defaultEffectsSpec()),
                                exit =
                                    shrinkVertically(motion.defaultSpatialSpec(), Alignment.Top) +
                                        fadeOut(motion.fastEffectsSpec()),
                            ) {
                                EqualizerPanel(
                                    // The gap folds away together with the card.
                                    Modifier.fillMaxWidth()
                                        .padding(top = if (index > 0) 2.dp else 0.dp),
                                    connectedAbove = index > 0,
                                    connectedBelow = index < last,
                                    content = row.content,
                                )
                            }
                        }
                    }
                }
            }
        if (failure || state.error != null)
            Text(
                stringResource(R.string.dolby_setting_failed),
                color = MaterialTheme.colorScheme.error,
            )
        Text(
            stringResource(R.string.dolby_tuning_help),
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (profiles || ieq) {
        val choosingProfiles = profiles
        val entries = state.profiles
        SelectionSheet(
            title =
                stringResource(
                    if (choosingProfiles) R.string.dolby_profile_title else R.string.dolby_ieq
                ),
            labels =
                if (choosingProfiles) entries.map { profileLabel(it.key, it.name) }
                else context.resources.getStringArray(R.array.dolby_ieq_entries).toList(),
            selected =
                if (choosingProfiles) entries.indexOfFirst { it.key == state.key }
                else state.settings[PREF_IEQ] as? Int ?: 0,
            icon = { index ->
                if (choosingProfiles) profileIcon(entries[index].base) else ieqIcon(index)
            },
            onSelect = { index ->
                if (choosingProfiles) {
                    scope.launch {
                        try {
                            controller.selectProfile(entries[index].key)
                            failure = false
                        } catch (_: RuntimeException) {
                            failure = true
                        }
                    }
                } else apply(PREF_IEQ, index)
            },
            onDismiss = {
                profiles = false
                ieq = false
            },
        )
    }
}
