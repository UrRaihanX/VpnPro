# VpnPro

**Android app stack:** Kotlin, Jetpack Compose, Material 3.

VpnPro discovers OpenVPN server profiles from [UrRaihanX/OneVpnServer](https://github.com/UrRaihanX/OneVpnServer/tree/data). The OneVpn repository is used as a product and feature reference; this implementation is Kotlin-native and does not embed the Flutter app.

## Implemented in this Kotlin app

- Material 3 dark interface with Home, Servers and About tabs.
- Live server metadata fetch from the `data` branch of OneVpnServer.
- Validation of server IDs, ports, TCP/UDP protocols and profile paths; duplicate IDs are removed.
- Refresh on app resume, manual refresh and every 15 minutes while the app is running.
- Search by country, city or IP.
- Favorite servers saved locally.
- Select a server and download its `.ovpn` profile.
- Validate profile structure and securely share it with an installed OpenVPN-compatible client through Android FileProvider.
- No fabricated connected state, server uptime or traffic statistics.

## Connection engine and licensing decision

VpnPro is intended to remain a proprietary/closed-source Android app. The GPLv2 `ics-openvpn` engine and the AGPLv3 option of OpenVPN 3 are not selected. The current evaluation target is OpenVPN 3 Core under its **MPL 2.0** licensing option, isolated behind a native C++/JNI adapter and Kotlin `VpnService` integration. MPL 2.0 permits a larger proprietary work, but MPL-covered source files and any modifications to those files must remain available under MPL 2.0 when distributed. Keep the upstream notices and provide recipients a way to obtain the corresponding MPL source. See [engine licensing and integration notes](docs/ENGINE-LICENSING.md).

This is an engine selection and implementation plan, not a claim that the engine is already integrated or that legal review is complete. Every native dependency must be audited separately before release.

## Important connection status

This branch is currently a **Kotlin + Compose server browser and OpenVPN profile handoff app**, not yet a standalone VPN client. The OpenVPN 3 native tunnel engine is not integrated. The Connect/Disconnect, Android VPN consent, foreground VPN service, engine state/log stream, live traffic counters and reconnect flow remain to be implemented and tested.

A real VPN connection requires the engine to perform TLS/authentication, negotiate tunnel addresses/routes/DNS, exchange encrypted packets with the gateway and connect that tunnel to Android's `VpnService` TUN interface. Adding a `VpnService` declaration alone would not do this. Until the native engine is integrated and tested on a physical Android device, this app must not claim that it connected.

## Server updates

New servers appear after a valid `.ovpn` file and matching entry are added to `servers_meta.json` on the OneVpnServer `data` branch. The app fetches the metadata again on resume, manual refresh or its 15-minute foreground refresh. It does not perform scheduled background refresh after the app is closed.

## Build

Requires JDK 17, Android SDK Platform 35 and Gradle 8.9.

```bash
gradle --no-daemon assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions runs the Kotlin Android build and uploads an artifact named `VpnPro-Kotlin-debug`.

## Trust and privacy

The repository is a directory of community server profiles, not an uptime or trust guarantee. Public VPN operators can observe traffic that is not otherwise end-to-end encrypted. Review the server operator and profile before connecting.
