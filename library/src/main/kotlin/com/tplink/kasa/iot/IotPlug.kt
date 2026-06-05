package com.tplink.kasa.iot

import com.tplink.kasa.DeviceConfig
import com.tplink.kasa.DeviceType
import com.tplink.kasa.protocols.BaseProtocol
import com.tplink.kasa.protocols.IotProtocol
import com.tplink.kasa.transports.XorTransport

class IotPlug(
    config: DeviceConfig,
    protocol: BaseProtocol = IotProtocol(XorTransport(config)),
) : IotDevice(config, protocol) {

    constructor(host: String) : this(DeviceConfig(host = host))

    override val deviceType: DeviceType = DeviceType.Plug
}
