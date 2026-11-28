# IZONE VPN

Independent Android VPN client foundation.

## Included in this build
- Arabic, English, and French interface.
- Secure local storage for imported VPN profiles and proxy settings.
- VPN Gate public relay directory loaded from the official CSV API over HTTPS.
- Search by country, hostname, or IP; display source-reported sessions, ping, and speed.
- Import a selected VPN Gate OpenVPN profile into encrypted local storage.

## Important connection status
The VPN Gate directory and profile import are implemented, but this repository still does not include an OpenVPN or WireGuard tunnel engine / Android VpnService integration. Selecting or importing a relay does not establish a VPN connection. The app must not show a connected state until a compatible engine is integrated and the tunnel is verified on-device.

VPN Gate relays are operated by volunteers. They may become unavailable, their reported metrics can change, and the source states that logs may be retained for two weeks. Do not use public relays for sensitive accounts or confidential traffic.

## Privacy and credentials
- Never commit WireGuard private keys, OpenVPN credentials, or provider secrets to this public repository.
- Imported profiles are stored locally using the app's encrypted vault.
- VPN Gate server metadata is fetched from https://www.vpngate.net/api/iphone/.

## Build
GitHub Actions builds a debug APK on pushes to `main` and manual workflow dispatch.
