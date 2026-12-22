/* SPDX-License-Identifier: Apache-2.0 */

package co.aospa.dolby.xiaomi.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One card of a group. Only the outer corners of the group are fully rounded. */
internal fun dolbyGroupShape(connectedAbove: Boolean, connectedBelow: Boolean): Shape {
    val top = if (connectedAbove) 4.dp else 24.dp
    val bottom = if (connectedBelow) 4.dp else 24.dp
    return groupShape(top, bottom)
}

internal fun groupShape(top: Dp, bottom: Dp): Shape = RoundedCornerShape(top, top, bottom, bottom)

@Composable
internal fun DolbyRow(
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingContent?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            headlineContent()
            if (supportingContent != null)
                CompositionLocalProvider(LocalContentColor provides secondary) {
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium, supportingContent)
                }
        }
        if (trailingContent != null)
            CompositionLocalProvider(LocalContentColor provides secondary, trailingContent)
    }
}

@Composable
internal fun DolbySwitch(checked: Boolean, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = null,
        enabled = enabled,
        thumbContent = {
            ChangingIcon(checked) {
                val icon = if (it) Icons.Default.Check else Icons.Default.Close
                Icon(icon, null, Modifier.size(16.dp))
            }
        },
    )
}

/** Shrinks the old icon away while the new one grows in its place. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun <T> ChangingIcon(state: T, icon: @Composable (T) -> Unit) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        state,
        transitionSpec = {
            (scaleIn(motion.fastSpatialSpec(), 0.4f) +
                fadeIn(motion.fastEffectsSpec())) togetherWith
                (scaleOut(motion.fastSpatialSpec(), 0.4f) + fadeOut(motion.fastEffectsSpec()))
        },
        label = "icon",
    ) {
        icon(it)
    }
}
