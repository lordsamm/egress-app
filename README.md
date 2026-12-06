# egress

**The all-in-one system proxy and GPS spoofer for Android.**

egress is built for people who treat their mobile IP and location as an identity, not just a toggle. 

---

## The Problem

If you use residential proxies on your phone, you already know the pain:
1. **Fragmentation:** You need a system proxy app (like Super Proxy) to route traffic, and a completely separate mock location app to spoof your GPS. They don't talk to each other.
2. **The Mismatch:** You route your IP through Germany, but your GPS still says New York. Apps flag this instantly.
3. **Data Bleed:** Residential data costs money. If you route *everything* through the proxy, your OS, background Play Store updates, and Google services will burn through 100MB in an afternoon before you even open a browser. 

## What egress solves

egress is a single app that merges your proxy, your location, and your app allowlist into one cohesive **Identity**.

*   **Proxy + GPS in one tap:** No more juggling two different apps. Arm your location and route your traffic from the same screen.
*   **Identity Profiles:** Pair your SOCKS5/HTTP proxy (e.g., a US residential IP) with a matching GPS location (e.g., New York). Timezone hints included. Consistency is stealth.
*   **Deny-by-Default App Routing:** This is our killer feature for residential data. When you connect to a proxy, **no apps are routed by default.** You explicitly tick only the apps you need (e.g., Tinder, a specific browser, or an automation tool). Your OS background traffic stays on your normal connection, saving your precious residential gigabytes.
*   **Search Anywhere:** Pick any city, landmark, or address on Earth. The app drops a pin and feeds continuous, 1Hz realistic drift coordinates to Android's mock location provider.
*   **Encrypted at Rest:** Your proxy credentials (host, port, user, pass) are stored using Android's Keystore. They never sit in plaintext.

## What you need

**You must bring your own proxy.** 
egress is a *client*. It does not supply the IPs. You need a SOCKS5 or HTTP proxy (with username/password auth) from providers like Bright Data, IPRoyal, Proxy-Cheap, or your own VPS.

## Installation

1. Go to the **Releases** tab on this repository and download the latest `app-debug.apk`.
2. Install the APK (you will need to allow "Install from unknown sources").
3. **Enable Mock Locations:** 
   - Settings > About Phone > Tap "Build Number" 7 times.
   - Settings > System > Developer Options > Select mock location app > choose **egress**.
4. Open the app and create your first Identity.

## How it's built
egress is built entirely on-device and via GitHub Actions.
*   **UI:** Kotlin, Jetpack Compose.
*   **Tunnel:** A custom Go wrapper around `tun2socks` compiled directly into the APK as a shared library, bridging the Android VpnService TUN file descriptor to your SOCKS5 upstream.
*   **Location:** A foreground service running a 1Hz GPS provider with realistic drift to avoid static-coordinate detection.
