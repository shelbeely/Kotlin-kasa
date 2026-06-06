package com.tplink.kasa.device

abstract class Module(val device: Device) {
    abstract val name: String
}
