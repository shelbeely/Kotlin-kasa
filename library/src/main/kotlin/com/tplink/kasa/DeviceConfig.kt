package com.tplink.kasa

import com.tplink.kasa.exceptions.KasaException

enum class DeviceEncryptionType(val value: String) {
    Klap("KLAP"),
    Aes("AES"),
    Xor("XOR");

    companion object {
        fun fromValue(value: String): DeviceEncryptionType =
            entries.firstOrNull { it.value == value }
                ?: throw KasaException("Unknown encryption type: $value")
    }
}

enum class DeviceFamily(val value: String) {
    IotSmartPlugSwitch("IOT.SMARTPLUGSWITCH"),
    IotSmartBulb("IOT.SMARTBULB"),
    IotIpCamera("IOT.IPCAMERA"),
    SmartKasaPlug("SMART.KASAPLUG"),
    SmartKasaSwitch("SMART.KASASWITCH"),
    SmartTapoPlug("SMART.TAPOPLUG"),
    SmartTapoBulb("SMART.TAPOBULB"),
    SmartTapoSwitch("SMART.TAPOSWITCH"),
    SmartTapoHub("SMART.TAPOHUB"),
    SmartKasaHub("SMART.KASAHUB"),
    SmartIpCamera("SMART.IPCAMERA"),
    SmartTapoRobovac("SMART.TAPOROBOVAC"),
    SmartTapoChime("SMART.TAPOCHIME"),
    SmartTapoDoorbell("SMART.TAPODOORBELL");

    companion object {
        fun fromValue(value: String): DeviceFamily =
            entries.firstOrNull { it.value == value }
                ?: throw KasaException("Unknown device family: $value")
    }
}

data class DeviceConnectionParameters(
    val deviceFamily: DeviceFamily,
    val encryptionType: DeviceEncryptionType,
    val loginVersion: Int? = null,
    val https: Boolean = false,
    val httpPort: Int? = null,
) {
    companion object {
        fun fromValues(
            deviceFamily: String,
            encryptionType: String,
            loginVersion: Int? = null,
            https: Boolean = false,
            httpPort: Int? = null,
        ): DeviceConnectionParameters {
            return try {
                DeviceConnectionParameters(
                    DeviceFamily.fromValue(deviceFamily),
                    DeviceEncryptionType.fromValue(encryptionType),
                    loginVersion,
                    https,
                    httpPort,
                )
            } catch (ex: KasaException) {
                throw KasaException(
                    "Invalid connection parameters for $deviceFamily.$encryptionType.$loginVersion",
                    ex,
                )
            }
        }
    }
}

data class DeviceConfig(
    val host: String,
    val timeout: Int = DEFAULT_TIMEOUT,
    val portOverride: Int? = null,
    val credentials: Credentials? = null,
    val credentialsHash: String? = null,
    val batchSize: Int? = null,
    val connectionType: DeviceConnectionParameters = DeviceConnectionParameters(
        DeviceFamily.IotSmartPlugSwitch,
        DeviceEncryptionType.Xor,
    ),
) {
    val usesHttp: Boolean
        get() = connectionType.encryptionType != DeviceEncryptionType.Xor || connectionType.https

    companion object {
        const val DEFAULT_TIMEOUT = 5
    }
}
