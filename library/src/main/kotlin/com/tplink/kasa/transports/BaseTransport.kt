package com.tplink.kasa.transports

import com.tplink.kasa.Credentials
import com.tplink.kasa.DeviceConfig

abstract class BaseTransport(val config: DeviceConfig) {

    val host: String = config.host
    val port: Int = config.portOverride ?: defaultPort
    val credentials: Credentials? = config.credentials
    val timeout: Int = config.timeout

    abstract val defaultPort: Int
    abstract val credentialsHash: String?

    abstract suspend fun send(request: String): Map<String, Any?>
    abstract suspend fun close()
    abstract suspend fun reset()
}
