# PBlocker

PBlocker is an Android app that helps you stay away from distracting and harmful content on your phone. It combines VPN-based DNS filtering with accessibility guards so blocked sites and short-form video feeds stay out of reach while you study or work.

## Features

- **VPN DNS filtering** — domain-level blocking through a local VPN service
- **Domain blocklist** — curated blocklists with automatic updates
- **SafeSearch enforcement** — forces safe search on supported search engines
- **Accessibility guard** — watches for blocked apps and screens
- **Shorts/Reels guard** — blocks short-form video feeds (YouTube Shorts, Facebook/Instagram Reels)
- **Tamper shield** — overlay protection against attempts to disable the blocker
- **Device admin** — uninstall protection so the app cannot be removed on impulse
- **Lock policy** — timed locks with a controlled unlock request flow

## Requirements

- Android 8.0 (API 26) or newer
- VPN permission and Accessibility service permission (the app guides you through setup)

## Build

Debug build:

```bash
gradle assembleDebug
```

Release build needs a signing keystore. Create `keystore.properties` in the project root:

```properties
storeFile=pblocker-release.jks
storePassword=<your-store-password>
keyAlias=pblocker
keyPassword=<your-key-password>
```

Then:

```bash
gradle assembleRelease
```

Every push to `main` also builds a debug APK on GitHub Actions; signed release builds run from the **Release APK** workflow.

## Developer

Rafiul Islam, Bangladesh.
