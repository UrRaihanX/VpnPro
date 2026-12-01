# VpnPro native VPN engine: licensing and integration notes

## Product constraint

VpnPro is intended to remain a proprietary Android application. The existing server catalogue contains OpenVPN profiles, so the in-app engine must speak the OpenVPN 2.x-compatible protocol and parse the supplied `.ovpn` profiles. A WireGuard-only engine is not a drop-in replacement for these servers.

## Selected evaluation target

Evaluate **OpenVPN 3 Core using its Mozilla Public License 2.0 (MPL 2.0) option**. Upstream publishes OpenVPN 3 under AGPLv3 or MPL 2.0. Do not consume the AGPLv3 option for this proprietary product. Do not use GPLv2 ics-openvpn artifacts.

Upstream references:
- OpenVPN 3 Core: https://github.com/OpenVPN/openvpn3
- Upstream license declaration: https://github.com/OpenVPN/openvpn3/blob/master/LICENSE.md
- MPL 2.0: https://www.mozilla.org/en-US/MPL/2.0/
- MPL 2.0 FAQ: https://www.mozilla.org/en-US/MPL/2.0/FAQ/

MPL 2.0 is file-level copyleft. The Kotlin app and independently authored files can remain proprietary as part of a larger work. However, any MPL-covered source files and modifications to those files must be made available under MPL 2.0 to recipients when the app is distributed, with required notices and a practical source access method. Preserve all upstream notices. Do not put proprietary VpnPro code into OpenVPN 3 source files. Keep the native adapter in separate files where possible.

This is an engineering direction, not legal advice or a completed legal audit. OpenVPN 3 dependencies and generated/bundled artifacts each need a separate license/provenance review. The OpenVPN 3 upstream repository also has an Android Java/JNI-related directory, but it is not by itself a complete VpnService integration for this app.

## Proposed architecture

1. Kotlin/Compose remains the UI and app layer.
2. A Kotlin foreground `VpnService` owns Android VPN consent, lifecycle, notification, and the TUN file descriptor.
3. A separate JNI/C++ adapter wraps the OpenVPN 3 Client API. It must accept a profile, expose state/log callbacks, and transfer tunnel file-descriptor and route/DNS configuration information to the Kotlin service.
4. The Kotlin service builds the Android TUN interface with the negotiated addresses, routes, and DNS, then coordinates the descriptor with the native engine according to the OpenVPN 3 Android integration contract.
5. A repository/use-case layer maps server metadata to profile downloads and connection requests. UI state must be driven by actual engine callbacks, never a simulated connected flag.
6. Add tests for profile parsing, state transitions, service lifecycle, reconnect, IPv4/IPv6 routing, DNS, traffic accounting, and failure cleanup. Run device tests for Wi-Fi/mobile handoff and process death.

## Release blockers

- Pin an upstream OpenVPN 3 commit/tag and use only the MPL 2.0 licensing path.
- Audit every bundled dependency and native binary for license compatibility and provenance.
- Implement and review the JNI/TUN bridge; the engine source alone does not make an Android VPN client.
- Verify the actual server profiles against OpenVPN 3 compatibility, including authentication, TLS/ciphers, compression directives, and certificate embedding.
- Add third-party notices and a recipient-accessible source bundle for MPL-covered files and modifications.
- Build all supported Android ABIs and test on physical Android devices before calling the app release-ready.

## Important distinction

The current app branch remains a server browser/profile handoff app. No working in-app tunnel is claimed by this document. Do not display "Connected" unless the native engine and Android TUN service confirm a real established tunnel.
