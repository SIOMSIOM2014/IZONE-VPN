# IZONE VPN

Independent Android VPN client foundation.

## Version 1.3

- Arabic, English, and French interface.
- WireGuard userspace tunnel engine using the official Android tunnel library.
- Android VPN service declaration for the WireGuard backend.
- Encrypted local storage for imported VPN profiles and proxy settings.
- VPN Gate public relay directory loaded from its HTTPS CSV API.
- Search by country, hostname, or IP; display source-reported sessions, ping, and speed.
- Import VPN Gate OpenVPN profiles for storage/export; **OpenVPN connection is not implemented in this build**.
- Proxy settings can be stored locally; **proxy traffic routing is not implemented in this build**.

## Connection behavior and limitations

WireGuard profiles in standard `.conf` format can be imported and passed to the WireGuard userspace backend after the user grants Android's VPN permission. The app reports that the tunnel was started only after the backend accepts the configuration and establishes the Android VPN interface. This does not by itself prove a successful peer handshake or working internet access; server reachability and traffic must still be verified on a real device.

VPN Gate entries are OpenVPN profiles. The current app can retrieve and store them, but it does not yet include an OpenVPN engine, so they cannot be started from this app. Selecting a country in the home screen is currently a UI preference and does not automatically select or provision a server.

VPN Gate relays are volunteer-operated and may become unavailable or change. Source-reported ping and speed are not measurements from this device. Review the provider's privacy terms before using a public relay; avoid sending sensitive or confidential traffic through unknown public relays.

## Privacy and credentials

- Never commit WireGuard private keys, OpenVPN credentials, or provider secrets to this public repository.
- Imported profiles and saved proxy settings are stored locally using the app's Android Keystore-backed encrypted vault.
- VPN Gate server metadata is fetched over HTTPS from `https://www.vpngate.net/api/iphone/`.

## Build

GitHub Actions builds a debug APK on pushes to `main` and manual workflow dispatch. A successful CI build verifies compilation and packaging, not real-world VPN server connectivity.
