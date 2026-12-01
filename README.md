# VpnPro

Kotlin + Jetpack Compose Android app for discovering OpenVPN profiles from [UrRaihanX/OneVpnServer](https://github.com/UrRaihanX/OneVpnServer/tree/data).

## Server source analysis
- The `data` branch publishes `servers_meta.json` and individual `configs/*.ovpn` files.
- At inspection time, metadata listed 131 servers across 12 countries: 104 TCP and 27 UDP.
- The app fetches metadata from jsDelivr, removes duplicate IDs, validates required fields, and downloads a selected profile on demand.

## Included
- Material 3 Compose UI with Home, Server and About tabs.
- Server search, favorites (in-memory for this build), repository refresh and ping metadata.
- OpenVPN TCP/UDP profile download and basic .ovpn validation.
- Android FileProvider handoff to an installed OpenVPN-compatible client.
- GitHub Actions debug APK build artifact.

## Important limitation
This is currently a **server discovery + OpenVPN profile handoff app**, not a standalone VPN client. It does not embed OpenVPN 3/2 native core, does not implement its own Android `VpnService` tunnel, and does not show fabricated connected status, traffic speed or session duration. When the user opens a profile, the selected installed OpenVPN client owns the VPN permission flow and tunnel. A bundled engine requires a separate native integration and upstream license review; that work is not represented as completed here.

The repository's supplied ping values are metadata, not guaranteed live tests. TCP socket probing exists in the data layer; UDP reachability is not inferred from a fake ping.

## Build locally
Install JDK 17 and Android SDK Platform 35, then run:

```bash
gradle --no-daemon assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

## Build on GitHub
Open **Actions → Android APK**. The workflow builds the debug APK and uploads an artifact named `VpnPro-debug`. Download it from the completed workflow run.

## Security
Profiles are fetched over HTTPS and kept in the app cache for handoff. The app does not bundle server credentials or claim that public community VPN servers are trusted. Review server provenance and profile contents before use.
