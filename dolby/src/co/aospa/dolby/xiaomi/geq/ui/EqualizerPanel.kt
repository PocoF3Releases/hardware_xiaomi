/* SPDX-License-Identifier: Apache-2.0 */
package co.aospa.dolby.xiaomi.geq.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import co.aospa.dolby.xiaomi.ui.groupShape

/** Use the same dynamic surface and group corners as the native Settings preference adapter. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EqualizerPanel(
    modifier: Modifier = Modifier,
    connectedAbove: Boolean = false,
    connectedBelow: Boolean = false,
    content: @Composable () -> Unit,
) {
    // A corner turns round when the card below folds away.
    val motion = MaterialTheme.motionScheme
    val top by
        animateDpAsState(
            if (connectedAbove) 4.dp else 24.dp,
            motion.fastSpatialSpec(),
            label = "top",
        )
    val bottom by
        animateDpAsState(
            if (connectedBelow) 4.dp else 24.dp,
            motion.fastSpatialSpec(),
            label = "bottom",
        )
    Surface(
        modifier =
            modifier
                .animateContentSize(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                ),
        color = MaterialTheme.colorScheme.surfaceBright,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = groupShape(top.coerceAtLeast(0.dp), bottom.coerceAtLeast(0.dp)),
        content = content,
    )
}
