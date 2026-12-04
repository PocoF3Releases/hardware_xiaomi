/* SPDX-License-Identifier: Apache-2.0 */
package co.aospa.dolby.xiaomi

import co.aospa.dolby.xiaomi.DolbyConstants.DsParam
import co.aospa.dolby.xiaomi.DolbyEndpointPolicy.Route
import co.aospa.dolby.xiaomi.DolbyEndpointPolicy.Tuning
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class DolbyProtocolTest {
    @Test
    fun geqPayloadMatchesTheLegacyProfileHeaderAndTwentySignedWords() {
        val values = IntArray(20) { it - 10 }
        val message = DolbyWireCodec.profile(3, DsParam.GEQ_BAND_GAINS, values)
        val wire = ByteBuffer.wrap(message).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(96, message.size)
        assertEquals(0x01000000, wire.int)
        assertEquals(21, wire.int)
        assertEquals(3, wire.int)
        assertEquals(110, wire.int)
        values.forEach { assertEquals(it, wire.int) }
        assertEquals(0x016e0305, DolbyWireCodec.profileQuery(3, DsParam.GEQ_BAND_GAINS))
    }

    @Test
    fun everyActiveDapParameterHasAUniqueIdAndExpectedArity() {
        val parameters = DsParam.entries
        assertEquals((101..116).toList(), parameters.map { it.id })
        parameters.forEach { assertEquals(if (it.id == 110) 20 else 1, it.length) }
    }

    @Test
    fun tuningIsLittleEndianPortAndUnterminatedAscii() {
        assertArrayEquals(
            byteArrayOf(3, 0, 0, 0) + "default_headphone".toByteArray(),
            DolbyWireCodec.tuning(3, "default_headphone"),
        )
        assertTrue(
            runCatching { DolbyWireCodec.tuning(6, "default_headphone") }.exceptionOrNull()
                is IllegalArgumentException
        )
        assertTrue(
            runCatching { DolbyWireCodec.tuning(3, "headphone\u0000suffix") }.exceptionOrNull()
                is IllegalArgumentException
        )
    }

    @Test
    fun replyDecoderRejectsTruncatedUnalignedAndOversizedReplies() {
        val bytes = DolbyWireCodec.ints(-17, Int.MIN_VALUE)
        assertArrayEquals(intArrayOf(-17, Int.MIN_VALUE), DolbyWireCodec.decode(bytes, 8, 2))
        listOf(4, 7, 12).forEach { size ->
            assertTrue(
                runCatching { DolbyWireCodec.decode(bytes, size, 2) }.exceptionOrNull()
                    is IllegalStateException
            )
        }
    }

    @Test
    fun routesKeepNativeOwnershipAndOnlyVolumeTuningsFallBack() {
        assertNull(DolbyEndpointPolicy.select(Route.NATIVE, false, true, 11, 15))
        assertNull(DolbyEndpointPolicy.select(Route.SPEAKER, true, false, 0, 15))
        assertEquals(
            Tuning(0, "speaker_volume_low"),
            DolbyEndpointPolicy.select(Route.SPEAKER, false, true, 10, 15),
        )
        assertEquals(
            Tuning(0, "speaker_volume_high"),
            DolbyEndpointPolicy.select(Route.SPEAKER, false, true, 11, 15),
        )
        assertEquals(
            Tuning(0, "speaker_landscape"),
            DolbyEndpointPolicy.select(
                Route.SPEAKER,
                false,
                true,
                11,
                15,
                DolbyEndpointPolicy.SpeakerTuning.LANDSCAPE,
            ),
        )
        assertEquals(
            Tuning(3, "default_headphone"),
            DolbyEndpointPolicy.select(Route.WIRED, false, true, 11, 15),
        )
        assertEquals(
            Tuning(4, "bluetooth_spatializer"),
            DolbyEndpointPolicy.select(Route.BLUETOOTH_A2DP, true, false, 11, 15),
        )
        assertEquals(
            Tuning(5, "default_usb"),
            DolbyEndpointPolicy.select(Route.USB, false, false, 11, 15),
        )
        assertEquals(
            Tuning(0, "default_internal_speaker"),
            DolbyEndpointPolicy.fallback(Tuning(0, "speaker_volume_high")),
        )
        assertNull(DolbyEndpointPolicy.fallback(Tuning(3, "headphone_spatializer")))
    }

    @Test
    fun qcomRequiresValidPayloadAndBothHalAcknowledgements() {
        val valid = "com." + "a".repeat(27)
        assertEquals(
            "audio_game_sound_effect_switch=on;audio_game_sound_mode_switch=on;" +
                "audio_game_package_name=$valid",
            QcomGameEffect.enable(valid),
        )
        assertEquals(
            "audio_game_sound_effect_switch=off;audio_game_sound_mode_switch=off",
            QcomGameEffect.disable(),
        )
        assertEquals(
            "audio_game_sound_effect_switch=off;audio_game_sound_mode_switch=off;" +
                "audio_game_package_name=$valid",
            QcomGameEffect.disable(valid),
        )
        listOf(valid + "a", "com.foo;hifi_mode=true", "").forEach { invalid ->
            assertTrue(
                runCatching { QcomGameEffect.enable(invalid) }.exceptionOrNull()
                    is IllegalArgumentException
            )
            assertTrue(
                runCatching { QcomGameEffect.disable(invalid) }.exceptionOrNull()
                    is IllegalArgumentException
            )
        }
        val props =
            mutableMapOf(
                QcomGameEffect.EFFECT_PROPERTY to "true",
                QcomGameEffect.ENABLE_PROPERTY to "on",
            )
        val read: (String) -> String = { props[it].orEmpty() }
        assertTrue(QcomGameEffect.acknowledged(true, read))
        props[QcomGameEffect.ENABLE_PROPERTY] = "off"
        assertFalse(QcomGameEffect.acknowledged(true, read))
        assertFalse(QcomGameEffect.acknowledged(false, read))
        props[QcomGameEffect.EFFECT_PROPERTY] = "false"
        assertTrue(QcomGameEffect.acknowledged(false, read))
    }

    @Test
    fun retriesAreBoundedUntilARealEventResetsThem() {
        val policy = DolbyRetryPolicy()
        assertEquals(listOf(250L, 500L, 1000L, 2000L, 4000L), List(5) { policy.nextDelay() })
        assertNull(policy.nextDelay())
        assertNull(policy.nextDelay())
        policy.reset()
        assertEquals(250L, policy.nextDelay())
    }
}
