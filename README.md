# VpnPro

VpnPro is being rebuilt as a real Android OpenVPN client using the working engine architecture from the sibling [OneVpn project](https://github.com/UrRaihanX/OneVpn), adapted to the VpnPro app and the [OneVpnServer data branch](https://github.com/UrRaihanX/OneVpnServer/tree/data).

## Active implementation

The in-progress implementation is on the `feature/openvpn-flutter-engine` branch, under `flutter/`.

- OpenVPN 2.x tunnel engine via `openvpn_flutter`.
- Android VPN permission and engine lifecycle.
- In-app Connect / Disconnect state, connection errors and logs.
- Engine-reported traffic speed and session counters.
- GitHub server discovery from `UrRaihanX/OneVpnServer`, branch `data`.
- Metadata sync, config SHA caching, config sanitization and validation.
- Server selection, favorites, recent servers, DNS settings and reconnect controls.
- Fastest-server probing and connection diagnostics.

## Build

The `vpnpro-flutter.yml` GitHub Actions workflow runs dependency resolution, Dart analysis, unit tests and a release APK build. It uploads an artifact named `VpnPro-OpenVPN-APK`.

To build locally:

```bash
cd flutter
flutter pub get
flutter analyze
flutter test
flutter build apk --release
```

## Important

A successful CI build proves that the app compiles and tests pass. It does not prove that every public community VPN endpoint is online or that a tunnel will succeed on every carrier/device. Real-device connection tests are still required.

The original Kotlin/Compose prototype remains in the repository root for reference. The active engine-backed Android app is the Flutter project under `flutter/`.
