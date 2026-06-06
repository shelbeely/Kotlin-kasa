package com.tplink.kasa.device

import com.tplink.kasa.Credentials
import com.tplink.kasa.DeviceConfig
import com.tplink.kasa.DeviceType
import com.tplink.kasa.exceptions.KasaException
import com.tplink.kasa.protocols.BaseProtocol

data class WifiNetwork(
    val ssid: String,
    val keyType: Int? = null,
    val cipherType: Int? = null,
    val channel: Int? = null,
    val bssid: String? = null,
    val rssi: Int? = null,
    val signalLevel: Int? = null,
    val auth: Int? = null,
    val encryption: Int? = null,
)

data class DeviceInfo(
    val shortName: String,
    val longName: String,
    val brand: String,
    val deviceFamily: String,
    val deviceType: DeviceType,
    val hardwareVersion: String,
    val firmwareVersion: String,
    val firmwareBuild: String?,
    val requiresAuth: Boolean,
    val region: String?,
)

abstract class Device(
    val config: DeviceConfig,
    val protocol: BaseProtocol,
) {
    protected val _features: MutableMap<String, Feature> = mutableMapOf()
    protected val _modules: MutableMap<String, Module> = mutableMapOf()

    protected var _parent: Device? = null
    protected val _children: MutableMap<String, Device> = mutableMapOf()

    val features: Map<String, Feature> get() = _features
    val modules: Map<String, Module> get() = _modules
    val parent: Device? get() = _parent
    val children: List<Device> get() = _children.values.toList()

    val host: String get() = protocol.host
    val credentials: Credentials? get() = protocol.transport.credentials
    val credentialsHash: String? get() = protocol.transport.credentialsHash

    abstract val deviceType: DeviceType
    abstract val isOn: Boolean
    val isOff: Boolean get() = !isOn

    abstract val model: String
    abstract val alias: String?
    abstract val deviceId: String
    abstract val mac: String
    abstract val rssi: Int?
    abstract val sysInfo: Map<String, Any?>
    abstract val deviceInfo: DeviceInfo

    abstract suspend fun update(updateChildren: Boolean = true)

    suspend fun disconnect() {
        protocol.close()
    }

    abstract suspend fun turnOn(): Map<String, Any?>
    abstract suspend fun turnOff(): Map<String, Any?>
    abstract suspend fun setState(on: Boolean): Map<String, Any?>

    abstract suspend fun setAlias(alias: String): Map<String, Any?>
    abstract suspend fun wifiScan(): List<WifiNetwork>
    abstract suspend fun wifiJoin(ssid: String, password: String, keyType: String = "wpa2_psk"): Map<String, Any?>
    abstract suspend fun reboot(delay: Int = 1)
    abstract suspend fun factoryReset()

    fun getChildDevice(nameOrId: String): Device? {
        if (nameOrId in _children) return _children[nameOrId]
        val lower = nameOrId.lowercase()
        return children.firstOrNull { it.alias?.lowercase() == lower }
    }

    fun getPlugByName(name: String): Device =
        children.firstOrNull { it.alias == name }
            ?: throw KasaException("Device has no child with $name")

    fun getPlugByIndex(index: Int): Device {
        if (index < 0 || index >= children.size) {
            throw KasaException("Invalid index $index, device has ${children.size} plugs")
        }
        return children[index]
    }

    protected fun addFeature(feature: Feature) {
        if (feature.id in _features) throw KasaException("Duplicate feature id ${feature.id}")
        _features[feature.id] = feature
    }

    suspend fun rawQuery(request: Map<String, Any?>): Map<String, Any?> =
        protocol.query(request)

    override fun toString(): String {
        return "<$deviceType at $host - $alias ($model)>"
    }

    companion object {
        suspend fun connect(
            host: String? = null,
            config: DeviceConfig? = null,
        ): Device {
            require(host != null || config != null) { "host or config must be provided" }
            val cfg = config ?: DeviceConfig(host = host!!)
            return com.tplink.kasa.iot.IotPlug(cfg)
        }
    }
}
