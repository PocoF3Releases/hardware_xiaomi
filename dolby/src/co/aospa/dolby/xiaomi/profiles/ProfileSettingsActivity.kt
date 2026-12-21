/* SPDX-License-Identifier: Apache-2.0 */
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package co.aospa.dolby.xiaomi.profiles

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import co.aospa.dolby.xiaomi.DolbyController
import co.aospa.dolby.xiaomi.GameEffectController
import co.aospa.dolby.xiaomi.R
import co.aospa.dolby.xiaomi.geq.ui.EqualizerPanel
import co.aospa.dolby.xiaomi.ui.*
import co.aospa.dolby.xiaomi.ui.DolbyRow
import kotlinx.coroutines.launch

/** Compatibility entry point; all pages share the main activity and active state. */
class ProfileSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        navigate(this, DolbyPage.SETTINGS)
    }
}

@Composable
internal fun ProfileManager(
    controller: DolbyController,
    modifier: Modifier,
    onActivate: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val gameEffectController =
        remember(context) { GameEffectController.getInstance(context).also { it.start() } }
    val active by controller.activeState.collectAsState()
    val profiles by controller.profiles.state.collectAsState()
    val customProfiles = profiles.filter { it.custom }
    var creating by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val failure = stringResource(R.string.dolby_setting_failed)

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { DolbySection(stringResource(R.string.dolby_category_games)) }
        item { GameEffectSettings(gameEffectController) }
        item { DolbySection(stringResource(R.string.dolby_profiles_title)) }

        if (customProfiles.isEmpty()) {
            item {
                EqualizerPanel(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DolbyHeadline(stringResource(R.string.dolby_profile_empty))
                        Text(
                            stringResource(R.string.dolby_profiles_help_compact),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(
                            onClick = { creating = true },
                            shapes = ButtonDefaults.shapes(RoundedCornerShape(20.dp)),
                        ) {
                            Icon(Icons.Default.Add, null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.dolby_profile_create))
                        }
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        } else {
            item {
                EqualizerPanel(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            stringResource(R.string.dolby_profiles_help_compact),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(
                            onClick = { creating = true },
                            shapes = ButtonDefaults.shapes(RoundedCornerShape(20.dp)),
                        ) {
                            Icon(Icons.Default.Add, null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.dolby_profile_create))
                        }
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            items(customProfiles, key = { it.key }) { profile ->
                EqualizerPanel(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(profile.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(
                                R.string.dolby_profile_based_on,
                                profileLabel(profile.base.toString(), ""),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    scope.launch {
                                        try {
                                            controller.selectProfile(profile.key)
                                            onActivate()
                                        } catch (_: RuntimeException) {
                                            error = failure
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shapes = ButtonDefaults.shapes(RoundedCornerShape(20.dp)),
                            ) {
                                Text(
                                    stringResource(
                                        if (active.key == profile.key) {
                                            R.string.dolby_profile_active
                                        } else {
                                            R.string.dolby_profile_activate
                                        }
                                    )
                                )
                            }
                            IconButton(
                                shapes = IconButtonDefaults.shapes(),
                                onClick = { renaming = profile.key },
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    stringResource(R.string.dolby_profile_rename),
                                )
                            }
                            IconButton(
                                shapes = IconButtonDefaults.shapes(),
                                onClick = { deleting = profile.key },
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    stringResource(R.string.dolby_profile_delete),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    BackdropBlur(creating || renaming != null || deleting != null)

    if (creating || renaming != null) {
        val existing = profiles.firstOrNull { it.key == renaming }
        ProfileEditor(
            existing = existing,
            bases = profiles.filter { !it.custom },
            initialBase = active.base,
            onDismiss = {
                creating = false
                renaming = null
            },
            onSave = { name, base ->
                try {
                    if (existing == null) {
                        controller.createNamedProfile(name, base)
                    } else {
                        controller.renameNamedProfile(existing.key, name)
                    }
                    creating = false
                    renaming = null
                    null
                } catch (e: IllegalArgumentException) {
                    e.message ?: failure
                } catch (_: RuntimeException) {
                    failure
                }
            },
        )
    }

    profiles
        .firstOrNull { it.key == deleting }
        ?.let { profile ->
            DolbyDialog(
                shape = MaterialTheme.shapes.extraLarge,
                onDismissRequest = { deleting = null },
                title = { Text(stringResource(R.string.dolby_profile_delete)) },
                text = {
                    Text(stringResource(R.string.dolby_profile_delete_message, profile.name))
                },
                confirmButton = {
                    TextButton(
                        shapes = ButtonDefaults.shapes(),
                        onClick = {
                            scope.launch {
                                try {
                                    controller.deleteNamedProfile(profile.key)
                                    deleting = null
                                } catch (_: RuntimeException) {
                                    error = failure
                                    deleting = null
                                }
                            }
                        }
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                },
                dismissButton = {
                    TextButton(shapes = ButtonDefaults.shapes(), onClick = { deleting = null }) {
                        Text(stringResource(android.R.string.cancel))
                    }
                },
            )
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileEditor(
    existing: DolbyProfile?,
    bases: List<DolbyProfile>,
    initialBase: Int,
    onDismiss: () -> Unit,
    onSave: suspend (String, Int) -> String?,
) {
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var name by
        rememberSaveable(existing?.key, stateSaver = TextFieldValue.Saver) {
            val old = existing?.name.orEmpty()
            mutableStateOf(TextFieldValue(old, TextRange(old.length)))
        }
    var base by rememberSaveable(existing?.key) { mutableIntStateOf(existing?.base ?: initialBase) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    DolbyDialog(
        shape = MaterialTheme.shapes.extraLarge,
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (existing == null) {
                        R.string.dolby_profile_create
                    } else {
                        R.string.dolby_profile_rename
                    }
                )
            )
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text(stringResource(R.string.dolby_profile_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    isError = error != null,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (existing == null) {
                    BackdropBlur(expanded)
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = it },
                    ) {
                        OutlinedTextField(
                            value = profileLabel(base.toString(), ""),
                            onValueChange = {},
                            readOnly = true,
                            shape = RoundedCornerShape(20.dp),
                            label = { Text(stringResource(R.string.dolby_profile_base)) },
                            leadingIcon = {
                                Box(Modifier.padding(start = 8.dp)) {
                                    SelectionIcon(profileIcon(base), true)
                                }
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier =
                                Modifier.fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                            bases.forEach { entry ->
                                DropdownMenuItem(
                                    text = { Text(profileLabel(entry.key, entry.name)) },
                                    leadingIcon = {
                                Box(Modifier.padding(start = 12.dp, end = 8.dp)) {
                                    SelectionIcon(profileIcon(entry.base), base == entry.base)
                                }
                            },
                                    onClick = {
                                        base = entry.base
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                shapes = ButtonDefaults.shapes(),
                onClick = {
                    scope.launch {
                        saving = true
                        try {
                            error = onSave(name.text, base)
                        } finally {
                            saving = false
                        }
                    }
                },
                enabled = name.text.isNotBlank() && !saving,
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(
                shapes = ButtonDefaults.shapes(),
                onClick = onDismiss,
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}
