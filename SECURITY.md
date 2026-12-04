# Security policy

Services and apps for Xiaomi hardware: fingerprint, sensors, touch, vibration, Dolby, and small helper apps. This is a LineageOS fork; the POCO F3 builds only a part of it.

The [threat model](docs/security/threat-model.md) describes assets, entry points and trust boundaries. This file says how to judge a finding.

## Report a vulnerability

Use [private vulnerability reporting](https://github.com/PocoF3Releases/hardware_xiaomi/security/advisories/new). Do not open a public issue or pull request for it.

Send the commit ID, the affected file and function, who can reach it, what happens, and how to reproduce it. A crash log or a small test program helps. Leave out serial numbers, accounts and personal data. This is a volunteer project without a bounty and without fixed response times.

Supported: the newest commit of the default branch and the newest public ROM built from it.

## Security invariants

Report any code that breaks one of these rules.

- Vendor services check every index, length and enum that comes through AIDL or HIDL before they use it.
- Callbacks are checked before use, and a service survives the death of its client.
- Results of old closed sensor and fingerprint libraries are untrusted. Types, sizes and counts are checked.
- The Dolby app runs as `android.uid.system`. Its exported boot receiver reacts only to real boot broadcasts, and its exported settings page takes nothing from an intent but the name of the page to show.
- `DSPVolumeSynchronizer` accepts its start only with `RECEIVE_BOOT_COMPLETED`.
- SELinux rules give a service only its own nodes, and clients only the interfaces they need.

## Reportable findings

- Memory errors and races in native services.
- A way for an app to control the Dolby app, vibration, touch or fingerprint services beyond the public Android interface.
- SELinux rules that are too wide, and VINTF entries that expose a service by mistake.
- Findings in modules that the POCO F3 does not build. Say so in the report.

A finding needs a concrete path: the attacker, the entry point, the missing check and the effect. Name the assumption if something could not be verified.

## Severity context

| Severity | Who can reach it |
| --- | --- |
| High | An app without a special permission reaches memory corruption or system rights |
| Medium | Needs the system user or a compromised service, or leaks fingerprint or sensor data between apps |
| Low | Module not built for the POCO F3, or only the attacker's own app is affected |

## Out of scope and accepted risks

- `IFAAService` is open to payment apps without a permission. That is the purpose of the interface; the trusted application in the secure environment checks the commands. Memory and lifetime errors in it are still in scope.
- `ble-remote` is not built into the POCO F3 or its recovery.
- Xiaomi's and Dolby's closed libraries.
- Anything that needs root or a permissive SELinux state first.
