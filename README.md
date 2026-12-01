# VpnPro

Kotlin + Jetpack Compose Android app for discovering OpenVPN profiles from [UrRaihanX/OneVpnServer](https://github.com/UrRaihanX/OneVpnServer/tree/data).

## Current functionality
- Material 3 Compose UI with Home, Servers and About tabs.
- Fetches the latest `servers_meta.json` from the repository's `data` branch using GitHub's raw content endpoint (network cache bypass).
- Validates server IDs, addresses, ports, protocols and profile paths; removes duplicate IDs.
- Refreshes on app launch and every 15 minutes while the app is running in the foreground.
- Preserves the selected server when the list refreshes.
- Persists favorite server IDs across app restarts.
- Downloads and validates a selected inline-certificate `.ovpn` profile.
- Exposes the profile to an installed OpenVPN-compatible client using Android's FileProvider.

## Important limitation: no embedded VPN engine yet
This build is **not yet a standalone VPN client**. It does not embed OpenVPN 3 or OpenVPN for Android, does not implement its own OpenVPN tunnel, and therefore cannot honestly provide in-app Connect/Disconnect, live tunnel speed, or session duration. The profile action still hands the selected configuration to an installed OpenVPN client.

A true one-tap in-app connection requires integrating an OpenVPN engine and its Android `VpnService` lifecycle, user-consent flow, native networking, connection events, and traffic statistics. Merely creating a `VpnService` class is not enough to establish an OpenVPN tunnel.

## Automatic server discovery
When a new valid server is added to the `data` branch and included in `servers_meta.json`, it appears on the next app refresh (on launch, manual refresh, or the 15-minute foreground refresh). Background refresh while the app is fully closed is not currently implemented.

## Build
Install JDK 17 and Android SDK Platform 35, then run:

```bash
gradle --no-daemon assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions builds the debug APK on pushes to `main` and uploads an artifact named `VpnPro-debug`.

## Security and trust
The server list is a directory, not an uptime guarantee. Public community VPN servers may be unavailable or untrusted. Profile contents and server operators should be reviewed before use. The app does not claim a server is online based only on repository ping metadata.
