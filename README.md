# hardware/xiaomi for the POCO F3

The open code between Android and the parts Xiaomi puts into its phones: fingerprint, sensors, touch, vibration. This is the LineageOS collection plus our work for the POCO F3, Redmi K40 and Mi 11X (alioth): a complete Dolby Atmos app and a vibration service that plays the phone's own effects.

[Build guide](https://github.com/PocoF3Releases) · [Telegram](https://t.me/PocoF3_Updates) · [Sound notes](https://github.com/PocoF3Releases/Agents.md/blob/main/memory/dolby-audio.md) · [Vibration notes](https://github.com/PocoF3Releases/Agents.md/blob/main/memory/haptics.md)

## Dolby Atmos app

It controls the Dolby effect that Xiaomi ships for the sound chip. It does not contain Dolby's processing itself. Find it in the sound settings, in the app list, or as a quick settings tile.

- **Profiles:** Dynamic, Movie/Video, Music, Voice and Custom. Each keeps its own settings. You can also save your own named profiles, and reset one or all.
- **Equalizer:** 20 bands, as a curve you drag or as sliders. Nine presets, and you can save your own.
- **Tone:** intelligent equalizer (Detailed, Balanced, Warm) with adjustable amount, bass enhancer, and virtual bass for the built-in speakers.
- **Voice and loudness:** dialogue enhancer with background ducking, reverb suppression, volume leveler. Each has an amount slider.
- **Surround:** separate switches for speakers and headphones, with a virtual speaker distance for headphones. You see only those for the output in use.
- **Speaker tuning:** automatic, portrait or landscape.
- **Games:** choose games, and Xiaomi's game sound for headsets turns on when one starts and off when it ends.
- **Honest status:** the top card shows whether Dolby is working, paused for a call, or held by another app. A setting is shown as changed only after the effect confirms it.

Dolby pauses during calls and voice chats, returns afterwards, and recovers when Android's audio service restarts. The app is translated into more than 70 languages.

## Vibration

`vibrator/aw8697` is a new service for the AW8697 vibration chip of the POCO F3.

- **Xiaomi's own effects:** clicks, ticks and heavy presses play the waveforms stored for this motor, with a strength chosen for each effect.
- **Taps at full strength:** normal taps from the launcher and system are raised to full strength, as in HyperOS. Smaller ticks, such as those of sliders, keep their proportion.
- **Rising and falling effects:** spin, quick rise, slow rise and quick fall are calculated for the measured frequency of your motor. Newer Android needs them for its richer touch feedback.
- **Clean stops:** a new vibration ends the old one, and apps are always told when an effect is over.

Limits: the RichTap interface for apps is not supported, nor are frequency control and Android's newer envelope effects.

## Other changes

- **Fingerprint:** deleting all fingerprints removes every entry from the list, not only the first. Canceling no longer answers twice, and the service handles restarts and lockouts more safely.
- **Sensors:** wrong data from old sensor drivers is rejected, and a debug report no longer crashes the service when it runs out of files.
- **Speaker volume:** `DSPVolumeSynchronizer` tells the sound chip the media volume so it can limit bass when loud. It now also follows a change of output and an audio restart.

## Use it

```sh
git clone -b aosp-17 https://github.com/PocoF3Releases/hardware_xiaomi hardware/xiaomi
```

Our device trees select everything. Full steps: [organization page](https://github.com/PocoF3Releases). For another tree:

```makefile
include hardware/xiaomi/dolby/dolby.mk
PRODUCT_PACKAGES += XiaomiDolby DSPVolumeSynchronizer
PRODUCT_PACKAGES += android.hardware.vibrator-service.xiaomi_aw8697
```

- Dolby needs Xiaomi's Dolby libraries and sound settings for your phone. Speaker tuning and game sound stay hidden or off unless the phone declares them (`DolbyCapabilities.kt`).
- The vibration service needs the AW8697 driver of [our kernel](https://github.com/Synkaeon-Devices/kernel_xiaomi_sm8250-alioth). The path of the chip is fixed to the POCO F3. Other phones are not tested.

## Build options

| Soong variable | What it does | Default |
| --- | --- | --- |
| `XIAOMI_BIOMETRICS_FINGERPRINT.RUN_32BIT` | Run the fingerprint service in 32-bit mode only | `false` |
| `XIAOMI_BIOMETRICS_FINGERPRINT.IMPL_VER` | Version of the fingerprint implementation | `V1` |
| `XIAOMI_TOUCH.HIGH_TOUCH_POLLING_PATH` | Control file for the high touch polling rate | none |
| `XIAOMI_TOUCH.KEY_DISABLER_CONTROL_PATH` | Control file for disabling the keys | none |
| `XIAOMI_TOUCH.KEY_SWAPPER_CONTROL_PATH` | Control file for swapping the keys | none |

## Credits

- Based on [LineageOS/android_hardware_xiaomi](https://github.com/LineageOS/android_hardware_xiaomi).
- The Dolby app is based on the one from [Paranoid Android (AOSPA)](https://github.com/AOSPA), with work by Adithya R, Pranav Vashi, Fabian Leutenegger and others named in the commits. Marat Budkevich helped with the translations.
- `DSPVolumeSynchronizer` was written by Alcatraz323. The fix for canceling a fingerprint is by pbzin.
- Most files state the Apache License 2.0; check the header of each file. The licenses of the icons are in [`dolby/licenses`](dolby/licenses). To report a security problem, see [SECURITY.md](SECURITY.md).
