# IZONE VPN

Android VPN client project. The integration branch retains WireGuard and adds the upstream SoftEther Android native engine.

## Protocol support in this integration branch

- **WireGuard:** official Android userspace tunnel library, with .conf profile import.
- **SoftEther VPN:** upstream SoftEther native core (C/C++), Android JNI bridge, and foreground VPN service; imports SoftEther account CFG files and starts them through the SoftEther engine.
- **OpenVPN:** VPN Gate .ovpn profiles can be retrieved/imported and stored, but an OpenVPN runtime is not included.
- **Proxy:** settings can be stored locally; proxy traffic routing is not implemented.

The SoftEther source is pinned as a Git submodule at third_party/SoftEtherVPN to a specific upstream commit. Its Android source and native CMake build are used by the IZONE app; the upstream standalone launcher UI is not included. The IZONE interface remains the app's launcher.

## Android requirements

- Minimum Android version: Android 10 (API 29), required by the integrated SoftEther Android engine.
- Android SDK 36, JDK 17, Android NDK 30, CMake 3.22.1, and vcpkg are used by CI.
- The CI workflow generates the SoftEther hamcore.se2 runtime asset, builds the native engine for arm64-v8a, and packages the APK alongside the existing WireGuard library.

## Profile setup

Import a valid WireGuard .conf or SoftEther account CFG file from the VPN profiles page. Grant Android's VPN permission when prompted. A SoftEther CFG must contain the account configuration exported by a SoftEther client/server administrator. The app does not create VPN servers, supply paid credentials, or automatically discover working SoftEther servers.

## Connection status and limitations

A running Android VPN service or created tunnel interface is not proof of a successful server handshake or usable internet. The app should show SoftEther's negotiated session state when available; verify traffic and DNS on a real device with a valid server profile. Public VPN Gate relays are volunteer-operated, may be unavailable, and remain OpenVPN-only until an OpenVPN engine is integrated.

Selecting a country in the home screen is a location preference, not a server provisioning mechanism. Source-reported ping and speed values are not measurements from this device. Avoid sending confidential traffic through unknown public relays.

## Privacy and credentials

- Never commit WireGuard private keys, SoftEther passwords, or provider credentials to this public repository.
- Imported profiles are stored in the app's encrypted local vault.
- Review each VPN provider's privacy and logging policy before connecting.

## Licensing

The upstream SoftEtherVPN project is included under its Apache License 2.0. Its source and license notices remain in the pinned submodule. The WireGuard Android tunnel dependency retains its own upstream license.

## Build

GitHub Actions builds a debug APK on pushes to main and integrate-softether. A successful build verifies compilation and packaging, not real-world VPN server connectivity.
