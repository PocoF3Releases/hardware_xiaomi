# Threat model: hardware/xiaomi

## System

AIDL and HIDL services in the vendor partition, and apps with the system user ID in `system_ext`. The device tree chooses the modules.

## Assets

- Fingerprint enrollment and authentication results
- Sensor data
- The system user ID of the Dolby app and the helper apps
- Stability of the vendor services, because the framework depends on them

## Attackers and what they control

- An installed app: intents to exported components, calls to the IFAA interface
- The framework or a system app: all parameters of the vendor interfaces
- A closed library that misbehaves: events, sizes and callbacks

## Trust boundaries

1. Apps to the system apps (Android components)
2. Framework to vendor services (Binder, AIDL and HIDL)
3. Open service code to closed libraries

## Entry points and risky parts

| Part | Path |
| --- | --- |
| Fingerprint | `aidl/fingerprint/`, `fingerprint/` |
| Sensors | `aidl/sensors/`, `hidl/sensors/`, `sensors/` |
| Vibration | `vibrator/aw8697/` |
| Touch | `aidl/touch/`, `hidl/` |
| Dolby app and rules | `dolby/`, `dolby/sepolicy/` |
| Payment interface | `packages/IFAAService/` |
| Policy | `sepolicy/` |

## Assumptions that the code cannot show

- Which modules are installed is decided by `kona.mk` and `BoardConfigCommon.mk` in the common device tree.
- The final policy exists only after the ROM build.
