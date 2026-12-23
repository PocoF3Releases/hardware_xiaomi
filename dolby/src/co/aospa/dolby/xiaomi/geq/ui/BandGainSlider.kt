/* SPDX-License-Identifier: Apache-2.0 */
package co.aospa.dolby.xiaomi.geq.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import co.aospa.dolby.xiaomi.R
import co.aospa.dolby.xiaomi.geq.data.BandGain
import co.aospa.dolby.xiaomi.geq.data.EqualizerGraphScale
import co.aospa.dolby.xiaomi.ui.ExpressiveValueSlider
import kotlin.math.roundToInt

@Composable
fun BandGainSlider(
    bandGain: BandGain,
    enabled: Boolean = true,
    resetRevision: Int = 0,
    profileKey: String = "",
    onValueChangeFinished: (Int) -> Unit
) {
    var position by remember(bandGain.band, bandGain.gain, resetRevision, profileKey) {
        mutableFloatStateOf(bandGain.gain.toFloat())
    }
    val frequencies = LocalContext.current.resources.getIntArray(R.array.dolby_geq_frequencies)
    val bandLabel = stringResource(
        R.string.dolby_geq_band_frequency,
        bandGain.band,
        frequencies[bandGain.band - 1]
    )

    fun applyGain(gain: Int) {
        position = gain.coerceIn(-100, 100).toFloat()
        onValueChangeFinished(position.toInt())
    }

    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(bandLabel, modifier = Modifier.weight(1f).padding(end = 8.dp))
            Text(stringResource(R.string.dolby_geq_gain_db, EqualizerGraphScale.decibels(position)))
        }
        ExpressiveValueSlider(
            value = position,
            enabled = enabled,
            range = -100f..100f,
            centered = true,
            onValueChange = { position = it },
            onFinished = { applyGain(position.roundToInt()) },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = bandLabel }
        )
    }
}
