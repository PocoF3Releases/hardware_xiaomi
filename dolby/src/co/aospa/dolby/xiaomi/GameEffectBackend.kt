/* SPDX-License-Identifier: Apache-2.0 */
package co.aospa.dolby.xiaomi

/** Protocol selection is a product contract, not inferred from a generic support flag. */
internal enum class GameEffectBackend(
    val key: String,
    val supportsTuning: Boolean,
    /** Whether the app must turn the effect off while voice chat or a call is active. */
    val bypassesCommunication: Boolean
) {
    NONE("none", false, false),
    FPSOP("fpsop", true, true),
    // Stock Game Turbo keeps the switch on from game start to exit. The HAL has game devices for
    // voice chat and ignores the switch during calls.
    QCOM_QDSP("qcom-qdsp", false, false);

    companion object {
        fun fromKey(key: String): GameEffectBackend =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

/** Reconstructed from the shipped Qualcomm platform_set_parameters, not an FPSOP translation. */
internal object QcomGameEffect {
    const val EFFECT_PROPERTY = "vendor.audio.game.sound.effect"
    const val ENABLE_PROPERTY = "vendor.audio.game.effect.enable"

    /**
     * The HAL re-routes playback that is already running when it receives a package name, except
     * for four Tencent games. For those it only records a volume mode that no HAL code reads, so
     * their running streams would stay on the ordinary device. Always send a neutral name: every
     * game is then re-routed, and the HAL's 32-byte name buffer does not limit game packages.
     */
    private const val ROUTE_UPDATE_PACKAGE = "co.aospa.dolby.xiaomi"

    fun enable(): String =
        "audio_game_sound_effect_switch=on;audio_game_package_name=$ROUTE_UPDATE_PACKAGE"

    fun disable(): String =
        "audio_game_sound_effect_switch=off;audio_game_package_name=$ROUTE_UPDATE_PACKAGE"

    fun acknowledged(enabled: Boolean, read: (String) -> String): Boolean =
        read(EFFECT_PROPERTY) == enabled.toString() &&
            read(ENABLE_PROPERTY) == if (enabled) "on" else "off"
}
