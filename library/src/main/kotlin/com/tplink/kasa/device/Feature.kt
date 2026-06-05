package com.tplink.kasa.device

import com.tplink.kasa.exceptions.KasaException

enum class FeatureType {
    Sensor,
    BinarySensor,
    Switch,
    Action,
    Number,
    Choice,
    Range,
}

class Feature(
    val id: String,
    val name: String,
    val type: FeatureType = FeatureType.Sensor,
    val icon: String? = null,
    private val getter: (() -> Any?)? = null,
    private val setter: (suspend (Any?) -> Unit)? = null,
) {
    val value: Any? get() = getter?.invoke()

    suspend fun setValue(newValue: Any?) {
        setter?.invoke(newValue) ?: throw KasaException("Feature $id is read-only")
    }
}
