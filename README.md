# IZONE VPN

Independent Android VPN client foundation.

## Current status
- Android app shell and country selector are in place.
- No VPN server is bundled or hard-coded.
- The app does not claim to be connected until an authorized server profile and compatible tunnel engine are configured.
- Never commit WireGuard private keys, OpenVPN credentials, or provider secrets to this public repository.

## Build
GitHub Actions builds a debug APK on pushes to `main` and manual workflow dispatch.

## Next integration step
Add authorized WireGuard (`.conf`) or OpenVPN (`.ovpn`) profiles through a secure import flow. Production server credentials must be stored outside source control.
