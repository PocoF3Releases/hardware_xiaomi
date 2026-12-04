# Security policy

## Report a vulnerability

Contact an Alioth maintainer through an established private channel. If you
need a private channel, ask a maintainer to arrange one before sharing details.
Keep vulnerability details out of public issues and pull requests.

Include the device and ROM build, source commits, selected HAL module, interface
version and instance, and relevant sanitized logs or policy evidence. Keep
personal data and credentials out of reports.

## SELinux and HAL review

- [`sepolicy/SEPolicy.mk`](sepolicy/SEPolicy.mk) defines the shared
  [vendor](sepolicy/common/vendor), [system_ext private](sepolicy/common/private),
  and [system_ext public](sepolicy/common/public) policy inputs.
  [`dolby/dolby.mk`](dolby/dolby.mk) adds [Dolby vendor policy](dolby/sepolicy/vendor)
  when the product includes it.
- [`aidl/`](aidl) contains service implementations. The vendor interfaces under
  [`interfaces/xiaomi/`](interfaces/xiaomi) include VINTF-stable AIDL definitions
  and frozen `aidl_api` snapshots for display feature, fingerprint extension and
  touch feature. Check the selected module's dependencies and frozen version
  against its VINTF manifest declaration.
- [`hidl/`](hidl) and [`interfaces/`](interfaces) contain HIDL implementations
  and versioned interface definitions. Check the package version and instance
  against the selected service, applicable device manifest and compatibility
  matrix. [The Xiaomi framework matrix](vintf/xiaomi_framework_compatibility_matrix.xml)
  is one of the common BoardConfig inputs.

Follow [`kona.mk`](https://github.com/PocoF3Releases/device_xiaomi_sm8250-common/blob/aosp-17/kona.mk) and
[`BoardConfigCommon.mk`](https://github.com/PocoF3Releases/device_xiaomi_sm8250-common/blob/aosp-17/BoardConfigCommon.mk) for the Alioth product
selection. This product selects the Xiaomi AIDL fingerprint service and the HIDL
sensors implementation. For the exact shipped build, follow module `Android.bp`
files to the selected init `.rc` and VINTF declarations. Compare the built
manifest and init files with the service name, file and process labels, and
the applicable `service_contexts` or `hwservice_contexts` in the merged policy.

The [Alioth kernel security policy](https://github.com/PocoF3Releases/kernel_xiaomi_sm8250/blob/aosp-17/SECURITY.md) maps the remaining
repositories and explains how to verify the compiled SELinux policy.
