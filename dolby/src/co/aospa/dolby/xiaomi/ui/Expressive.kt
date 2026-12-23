/* SPDX-License-Identifier: Apache-2.0 */
package co.aospa.dolby.xiaomi.ui

import android.graphics.RenderEffect
import android.graphics.Shader
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.aospa.dolby.xiaomi.R
import com.android.settingslib.spa.framework.theme.SettingsTheme
import java.util.WeakHashMap
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DolbyTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    SettingsTheme {
        val dark = isSystemInDarkTheme()
        fun token(name: String, fallback: Color): Color {
            val id =
                context.resources.getIdentifier(
                    "system_${name}_${if (dark) "dark" else "light"}",
                    "color",
                    "android",
                )
            return if (id != 0) Color(context.getColor(id)) else fallback
        }
        val base = MaterialTheme.colorScheme
        val colors =
            base.copy(
                background = token("surface_container", base.surfaceContainer),
                surface = token("surface_container", base.surfaceContainer),
                surfaceBright = token("surface_bright", base.surfaceBright),
                surfaceContainerLow = token("surface_container_low", base.surfaceContainerLow),
                surfaceContainerHigh =
                    token("surface_container_high", base.surfaceContainerHigh),
                onSurface = token("on_surface", base.onSurface),
                onSurfaceVariant = token("on_surface_variant", base.onSurfaceVariant),
            )
        fun family(name: String) =
            FontFamily(
                android.graphics.Typeface.create("variable-$name", android.graphics.Typeface.NORMAL)
            )
        val defaults = MaterialTheme.typography
        val type =
            defaults.copy(
                    titleLarge = defaults.titleLarge.copy(fontFamily = family("title-large")),
                    titleMedium =
                        defaults.titleMedium.copy(
                            fontFamily = family("title-medium"),
                            fontSize = 16.sp,
                            lineHeight = 24.sp,
                        ),
                    bodyLarge =
                        defaults.bodyLarge.copy(
                            fontFamily = family("body-large"),
                            fontSize = 16.sp,
                            lineHeight = 24.sp,
                        ),
                    bodyMedium =
                        defaults.bodyMedium.copy(
                            fontFamily = family("body-medium"),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        ),
                    labelLarge = defaults.labelLarge.copy(fontSize = 14.sp, lineHeight = 20.sp),
                    headlineSmall =
                        defaults.headlineSmall.copy(fontFamily = family("headline-small")),
                )
        MaterialExpressiveTheme(
            colorScheme = colors,
            typography = type,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}

/** Joined buttons for one choice. The pressed one grows and its neighbours make room. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExpressiveChoice(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val haptic = LocalHapticFeedback.current
    ButtonGroup(
        overflowIndicator = {},
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        labels.forEachIndexed { index, label ->
            customItem(
                buttonGroupContent = {
                    val source = remember { MutableInteractionSource() }
                    ToggleButton(
                        checked = selected == index,
                        onCheckedChange = {
                            if (selected != index) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            }
                        },
                        modifier =
                            Modifier.weight(1f)
                                .animateWidth(source)
                                .heightIn(min = 48.dp)
                                .semantics { role = Role.RadioButton },
                        shapes =
                            when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                labels.lastIndex ->
                                    ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                        colors =
                            ToggleButtonDefaults.toggleButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                checkedContainerColor =
                                    MaterialTheme.colorScheme.secondaryContainer,
                                checkedContentColor =
                                    MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        interactionSource = source,
                    ) {
                        Text(label)
                    }
                },
                menuContent = {},
            )
        }
    }
}

@Composable
internal fun rememberTuningHaptics(min: Int = -100, max: Int = 100): (Int, Int) -> Unit {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var previous by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    return remember(haptic, view, scope, min, max) {
        { band, gain ->
            val next = band to gain
            if (next != previous) {
                if (gain == 0 || gain == min || gain == max) {
                    scope.launch {
                        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        delay(48)
                        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    }
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                previous = next
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExpressiveValueSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val haptic = rememberTuningHaptics(range.start.toInt(), range.endInclusive.toInt())
    val minimum = range.start.roundToInt()
    val maximum = range.endInclusive.roundToInt()
    // Dense integer ranges still round to native values without drawing a dot for every value.
    val steps = if (maximum - minimum <= 20) (maximum - minimum - 1).coerceAtLeast(0) else 0

    Slider(
        value = value.coerceIn(range),
        onValueChange = {
            val rounded = it.roundToInt().coerceIn(minimum, maximum)
            haptic(0, rounded)
            onValueChange(rounded.toFloat())
        },
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        valueRange = range,
        steps = steps,
        onValueChangeFinished = onFinished,
        interactionSource = source,
        track = { state ->
            if (centered) SliderDefaults.CenteredTrack(state, enabled = enabled)
            else SliderDefaults.Track(state, enabled = enabled)
        },
    )
}

private val blurOwners = WeakHashMap<View, Int>()

/** Blur the live host window; the overlay renders in its own unblurred window. */
@Composable
internal fun BackdropBlur(active: Boolean = true) {
    val host = LocalView.current
    DisposableEffect(host, active) {
        // Resolve the current window, including a dialog hosting a nested dropdown.
        val content = host.rootView.findViewById<View>(android.R.id.content) ?: host
        if (active) {
            blurOwners[content] = (blurOwners[content] ?: 0) + 1
            content.setRenderEffect(RenderEffect.createBlurEffect(16f, 16f, Shader.TileMode.CLAMP))
        }
        onDispose {
            if (active) {
                val remaining = (blurOwners[content] ?: 1) - 1
                if (remaining <= 0) {
                    blurOwners.remove(content)
                    content.setRenderEffect(null)
                } else {
                    blurOwners[content] = remaining
                }
            }
        }
    }
}

/** Display the supplied artwork intact; keep branding independent of system fonts. */
@Composable
internal fun DolbySection(title: String) {
    Text(
        title,
        modifier =
            Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
internal fun DolbyHeadline(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge)
}

/** Consistent Settings-sized headings and bounded widths for all edit/reset dialogs. */
@Composable
internal fun DolbyDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit = {},
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.extraLarge,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        title =
            title?.let { content ->
                { ProvideTextStyle(MaterialTheme.typography.titleLarge) { content() } }
            },
        text =
            text?.let { content ->
                { ProvideTextStyle(MaterialTheme.typography.bodyMedium) { content() } }
            },
        shape = shape,
        containerColor = containerColor,
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 24.dp),
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    )
}

/** Display-only switch for rows that own the toggle semantics; matches XiaomiParts thumbs. */
