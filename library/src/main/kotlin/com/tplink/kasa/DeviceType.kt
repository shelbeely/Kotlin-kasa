package com.tplink.kasa

enum class DeviceType(val value: String) {
    Plug("plug"),
    Bulb("bulb"),
    Strip("strip"),
    Camera("camera"),
    WallSwitch("wallswitch"),
    StripSocket("stripsocket"),
    Dimmer("dimmer"),
    LightStrip("lightstrip"),
    Sensor("sensor"),
    Hub("hub"),
    Fan("fan"),
    Thermostat("thermostat"),
    Vacuum("vacuum"),
    Chime("chime"),
    Doorbell("doorbell"),
    Unknown("unknown");

    companion object {
        fun fromValue(name: String): DeviceType =
            entries.firstOrNull { it.value == name } ?: Unknown
    }
}
