package com.tplink.kasa.protocols

import com.tplink.kasa.DeviceConfig
import com.tplink.kasa.transports.BaseTransport

abstract class BaseProtocol(val transport: BaseTransport) {

    val host: String get() = transport.host
    val config: DeviceConfig get() = transport.config

    abstract suspend fun query(request: Map<String, Any?>, retryCount: Int = 3): Map<String, Any?>
    abstract suspend fun close()
}
