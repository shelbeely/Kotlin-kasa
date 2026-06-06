package com.tplink.kasa.iot

import com.tplink.kasa.DeviceConfig
import com.tplink.kasa.DeviceType
import com.tplink.kasa.device.Device
import com.tplink.kasa.device.DeviceInfo
import com.tplink.kasa.device.WifiNetwork
import com.tplink.kasa.protocols.BaseProtocol
import com.tplink.kasa.protocols.IotProtocol
import com.tplink.kasa.transports.XorTransport

abstract class IotDevice(
    config: DeviceConfig,
    protocol: BaseProtocol = IotProtocol(XorTransport(config)),
) : Device(config, protocol) {

    internal var _lastUpdate: Map<String, Any?> = emptyMap()

    @Suppress("UNCHECKED_CAST")
    protected val _sysInfo: Map<String, Any?>
        get() = (_lastUpdate["system"] as? Map<String, Any?>)
            ?.let { it["get_sysinfo"] as? Map<String, Any?> }
            ?: emptyMap()

    override val sysInfo: Map<String, Any?> get() = _sysInfo

    override val model: String
        get() = _sysInfo["model"] as? String ?: "unknown"

    override val alias: String?
        get() = _sysInfo["alias"] as? String

    override val mac: String
        get() = _sysInfo["mac"] as? String
            ?: _sysInfo["mic_mac"] as? String
            ?: ""

    override val rssi: Int?
        get() = (_sysInfo["rssi"] as? Number)?.toInt()

    override val deviceId: String
        get() = _sysInfo["deviceId"] as? String ?: ""

    override val isOn: Boolean
        get() = (_sysInfo["relay_state"] as? Number)?.toInt() == 1

    override val deviceInfo: DeviceInfo
        get() = DeviceInfo(
            shortName = model,
            longName = _sysInfo["dev_name"] as? String ?: model,
            brand = "TP-Link",
            deviceFamily = "IOT.SMARTPLUGSWITCH",
            deviceType = deviceType,
            hardwareVersion = _sysInfo["hw_ver"] as? String ?: "",
            firmwareVersion = _sysInfo["sw_ver"] as? String ?: "",
            firmwareBuild = null,
            requiresAuth = false,
            region = null,
        )

    override suspend fun update(updateChildren: Boolean) {
        _lastUpdate = protocol.query(
            mapOf("system" to mapOf("get_sysinfo" to emptyMap<String, Any?>()))
        )
    }

    override suspend fun turnOn(): Map<String, Any?> =
        protocol.query(
            mapOf("system" to mapOf("set_relay_state" to mapOf("state" to 1)))
        )

    override suspend fun turnOff(): Map<String, Any?> =
        protocol.query(
            mapOf("system" to mapOf("set_relay_state" to mapOf("state" to 0)))
        )

    override suspend fun setState(on: Boolean): Map<String, Any?> =
        if (on) turnOn() else turnOff()

    override suspend fun setAlias(alias: String): Map<String, Any?> =
        protocol.query(
            mapOf("system" to mapOf("set_dev_alias" to mapOf("alias" to alias)))
        )

    override suspend fun reboot(delay: Int) {
        protocol.query(
            mapOf("system" to mapOf("reboot" to mapOf("delay" to delay)))
        )
    }

    override suspend fun factoryReset() {
        protocol.query(
            mapOf("system" to mapOf("reset" to mapOf("delay" to 1)))
        )
    }

    override suspend fun wifiScan(): List<WifiNetwork> {
        val resp = protocol.query(
            mapOf("netif" to mapOf("get_scaninfo" to mapOf("refresh" to 1)))
        )
        @Suppress("UNCHECKED_CAST")
        val apList = (resp["netif"] as? Map<String, Any?>)
            ?.let { (it["get_scaninfo"] as? Map<String, Any?>)?.get("ap_list") as? List<Map<String, Any?>> }
            ?: emptyList()
        return apList.map { ap ->
            WifiNetwork(
                ssid = ap["ssid"] as? String ?: "",
                keyType = (ap["key_type"] as? Number)?.toInt(),
                rssi = (ap["rssi"] as? Number)?.toInt(),
            )
        }
    }

    override suspend fun wifiJoin(ssid: String, password: String, keyType: String): Map<String, Any?> =
        protocol.query(
            mapOf(
                "netif" to mapOf(
                    "set_stainfo" to mapOf(
                        "ssid" to ssid,
                        "password" to password,
                        "key_type" to keyType,
                    )
                )
            )
        )
}
