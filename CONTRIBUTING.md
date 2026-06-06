# Contributing

Contributions are welcome! Here's how to get started.

## Prerequisites

- Android Studio or IntelliJ IDEA with the Kotlin plugin
- Android SDK (API 21+) — set `sdk.dir` in `local.properties`
- JDK 11+

## Building

```bash
git clone https://github.com/shelbeely/kotlin-kasa
cd kotlin-kasa

# Compile the library
./gradlew :library:compileDebugKotlin

# Run unit tests (no device required)
./gradlew :library:test

# Run lint
./gradlew :library:lint
```

## What Needs Work

The core foundation (XOR transport, IOT protocol, IotPlug, discovery) is complete. The main gaps are:

- **SMART/Tapo protocol** — AES and KLAP transports (reference: original Python `kasa/transports/aestransport.py` and `kasa/transports/klaptransport.py`)
- **SmartDevice** — the SMART device class and its 45+ modules
- **SmartCam** — camera and doorbell support
- **IOT modules** — energy monitoring (Emeter), scheduling, countdown, LED, HomeKit, etc.
- **Additional IOT device types** — IotBulb, IotStrip, IotDimmer, IotLightStrip

## Adding a New Device Type

1. Create a class in `library/src/main/kotlin/com/tplink/kasa/iot/` extending `IotDevice`
2. Override `deviceType` and any device-specific query methods
3. Add unit tests in `library/src/test/kotlin/com/tplink/kasa/`

## Adding a New Transport

1. Create a class in `transports/` extending `BaseTransport`
2. Implement `send(request: String)`, `close()`, `reset()`
3. Wire it into `DeviceConfig` / the relevant protocol class

## Code Style

- Standard Kotlin conventions (`ktlint`)
- No comments unless the WHY is non-obvious
- `suspend fun` for all I/O; dispatch blocking calls with `withContext(Dispatchers.IO)`
- Prefer `data class` for value objects, `sealed class` for exhaustive hierarchies

## Submitting a PR

1. Fork the repo and branch from `master`
2. Make your changes with tests
3. Ensure `./gradlew :library:test` passes
4. Open a pull request with a clear description of what was changed and why
