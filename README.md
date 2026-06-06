# kotlin-kasa

A Kotlin Android library for controlling TP-Link Kasa and Tapo smart home devices on your local network.

## Overview

kotlin-kasa is a port of [python-kasa](https://github.com/python-kasa/python-kasa) to Kotlin, packaged as an Android library module. It communicates with TP-Link devices over your local Wi-Fi network using the same protocols as the official apps — no cloud required.

**Current scope (core foundation):**
- Legacy IOT devices (Kasa HS/KP/KL series) via XOR transport on TCP port 9999
- Coroutine-based async API (`suspend fun`)
- UDP device discovery on the local network
- Device control: power on/off, alias, Wi-Fi scan, reboot, factory reset

**Not yet ported:** SMART/Tapo protocol (AES/KLAP), SmartCam, full module library. Contributions welcome — see [CONTRIBUTING.md](CONTRIBUTING.md).

## Requirements

- Android API 21+ (Android 5.0 Lollipop)
- Kotlin 1.9+
- `INTERNET` permission in your app manifest; `CHANGE_WIFI_MULTICAST_STATE` for UDP discovery

## Installation

Add the library module to your project. From the repo root:

```kotlin
// settings.gradle.kts
include(":library")
```

```kotlin
// app/build.gradle.kts
dependencies {
    implementation(project(":library"))
}
```

Or publish locally and depend on the Maven artifact:

```bash
./gradlew :library:publishToMavenLocal
```

## Quick Start

### Connect to a known device

```kotlin
import com.tplink.kasa.iot.IotPlug
import kotlinx.coroutines.runBlocking

fun main() = runBlocking {
    val plug = IotPlug("192.168.1.42")
    plug.update()

    println("Alias : ${plug.alias}")
    println("Model : ${plug.model}")
    println("On    : ${plug.isOn}")

    plug.turnOn()
    plug.update()
    println("On    : ${plug.isOn}")  // true

    plug.disconnect()
}
```

### Discover devices on the network

```kotlin
import com.tplink.kasa.discover.Discover

val devices = Discover.discover(timeout = 5)
for ((ip, device) in devices) {
    println("$ip  ${device.alias}  (${device.model})")
}
```

### Connect using `Device.connect`

```kotlin
import com.tplink.kasa.device.Device
import com.tplink.kasa.DeviceConfig

val device = Device.connect(config = DeviceConfig(host = "192.168.1.42"))
device.update()
println(device.alias)
device.disconnect()
```

## API Reference

### `IotPlug`

The main entry point for legacy Kasa devices.

```kotlin
val plug = IotPlug("192.168.1.42")
plug.update()                       // fetch current state
plug.isOn                           // Boolean
plug.turnOn()                       // suspend, returns raw response map
plug.turnOff()
plug.setState(on = true)
plug.setAlias("Kitchen Plug")
plug.reboot()
plug.factoryReset()
plug.wifiScan()                     // List<WifiNetwork>
plug.wifiJoin("MySSID", "pass")
plug.disconnect()                   // closes TCP connection
```

### `DeviceConfig`

Controls connection parameters:

```kotlin
DeviceConfig(
    host = "192.168.1.42",
    timeout = 5,                    // seconds (default 5)
    portOverride = null,            // override default port 9999
    credentials = Credentials("user@example.com", "password"),
)
```

### `Discover`

```kotlin
// Broadcast discovery — returns Map<String (IP), Device>
val devices = Discover.discover(
    target = "255.255.255.255",
    timeout = 5,
    credentials = null,
    onDiscovered = { device -> println("Found: ${device.alias}") },
)

// Direct single-device lookup (no UDP, just TCP update)
val device = Discover.discoverSingle("192.168.1.42")
```

### Exceptions

| Class | Meaning |
|---|---|
| `KasaException` | Base for all library errors |
| `KasaTimeoutException` | Request timed out |
| `DeviceError` | Device returned a protocol error code |
| `AuthenticationError` | Bad credentials |
| `UnsupportedDeviceError` | Device type not yet supported |

## Building

```bash
# Set Android SDK path first
echo "sdk.dir=/path/to/your/android-sdk" >> local.properties

# Compile
./gradlew :library:compileDebugKotlin

# Run unit tests (JVM, no device required)
./gradlew :library:test

# Build AAR
./gradlew :library:assembleRelease
```

## Supported Devices

See [SUPPORTED.md](SUPPORTED.md) for the full tested device list. The core foundation targets legacy IOT devices (Kasa HS/KP/KL/EP series). SMART/Tapo devices are modelled in `DeviceFamily` and `DeviceEncryptionType` but the SMART protocol transport is not yet implemented.

## Architecture

```
library/src/main/kotlin/com/tplink/kasa/
├── Credentials.kt           — authentication credentials + default credential map
├── DeviceType.kt            — device type enum (Plug, Bulb, Strip, Camera, …)
├── DeviceConfig.kt          — connection parameters, DeviceFamily, DeviceEncryptionType
├── exceptions/
│   ├── KasaException.kt     — exception hierarchy
│   └── SmartErrorCode.kt    — ~60 SMART protocol error codes
├── transports/
│   ├── BaseTransport.kt     — abstract transport interface
│   └── XorTransport.kt      — TCP transport with XOR encryption (port 9999)
├── protocols/
│   ├── BaseProtocol.kt      — abstract protocol interface
│   └── IotProtocol.kt       — IOT query protocol with retry/backoff
├── device/
│   ├── Device.kt            — abstract device base class + DeviceInfo, WifiNetwork
│   ├── Feature.kt           — individual device feature
│   └── Module.kt            — device module scaffold
├── iot/
│   ├── IotDevice.kt         — legacy IOT device base (sysinfo, relay, wifi)
│   └── IotPlug.kt           — smart plug implementation
└── discover/
    └── Discover.kt          — UDP broadcast discovery (port 9999)
```

## License

GPL-3.0 — see [LICENSE](LICENSE).
