package com.tplink.kasa.discover

import com.tplink.kasa.Credentials
import com.tplink.kasa.DeviceConfig
import com.tplink.kasa.device.Device
import com.tplink.kasa.iot.IotPlug
import com.tplink.kasa.transports.XorEncryption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException

object Discover {

    const val DISCOVERY_PORT = 9999
    const val DISCOVERY_PORT_2 = 20002

    private val DISCOVERY_QUERY = mapOf(
        "system" to mapOf("get_sysinfo" to emptyMap<String, Any?>())
    )

    // Legacy IOT UDP discovery sends XOR-encrypted payload WITHOUT the 4-byte length prefix
    private val legacyQueryBytes: ByteArray by lazy {
        val full = XorEncryption.encrypt(mapToJsonString(DISCOVERY_QUERY))
        full.copyOfRange(4, full.size)
    }

    suspend fun discoverSingle(
        host: String,
        credentials: Credentials? = null,
    ): Device = withContext(Dispatchers.IO) {
        val config = DeviceConfig(host = host, credentials = credentials)
        val device = IotPlug(config)
        device.update()
        device
    }

    suspend fun discover(
        target: String = "255.255.255.255",
        timeout: Int = 5,
        credentials: Credentials? = null,
        onDiscovered: (suspend (Device) -> Unit)? = null,
    ): Map<String, Device> = withContext(Dispatchers.IO) {
        val found = mutableMapOf<String, Device>()
        val queryPayload = legacyQueryBytes
        val buf = ByteArray(4096)

        DatagramSocket().use { socket ->
            socket.broadcast = true
            socket.soTimeout = 1000

            val broadcast = InetAddress.getByName(target)
            val packet = DatagramPacket(queryPayload, queryPayload.size, broadcast, DISCOVERY_PORT)
            socket.send(packet)

            val deadline = System.currentTimeMillis() + timeout * 1000L

            while (System.currentTimeMillis() < deadline) {
                val response = DatagramPacket(buf, buf.size)
                try {
                    socket.receive(response)
                } catch (_: SocketTimeoutException) {
                    continue
                }

                val ip = response.address.hostAddress ?: continue
                if (ip in found) continue

                val data = buf.copyOf(response.length)
                val json = try { XorEncryption.decrypt(data) } catch (_: Exception) { continue }

                val config = DeviceConfig(host = ip, credentials = credentials)
                val device = IotPlug(config)
                try {
                    device._lastUpdate = parseJson(json)
                } catch (_: Exception) {
                    continue
                }

                found[ip] = device
                onDiscovered?.invoke(device)
            }
        }

        found
    }

    private fun mapToJsonString(map: Map<String, Any?>): String {
        val sb = StringBuilder("{")
        map.entries.forEachIndexed { i, (k, v) ->
            if (i > 0) sb.append(",")
            sb.append("\"$k\":").append(valueToJson(v))
        }
        return sb.append("}").toString()
    }

    private fun valueToJson(value: Any?): String = when (value) {
        null -> "null"
        is Boolean -> value.toString()
        is Number -> value.toString()
        is String -> "\"$value\""
        is Map<*, *> -> mapToJsonString(@Suppress("UNCHECKED_CAST") (value as Map<String, Any?>))
        is List<*> -> "[${value.joinToString(",") { valueToJson(it) }}]"
        else -> "\"$value\""
    }

    private fun parseJson(json: String): Map<String, Any?> =
        jsonObjectToMap(Json.parseToJsonElement(json).jsonObject)

    private fun jsonObjectToMap(obj: JsonObject): Map<String, Any?> =
        obj.entries.associate { (k, v) -> k to jsonElementToAny(v) }

    private fun jsonElementToAny(element: JsonElement): Any? = when (element) {
        is JsonObject -> jsonObjectToMap(element)
        is JsonArray -> element.map { jsonElementToAny(it) }
        is JsonPrimitive -> when {
            element.isString -> element.content
            element.content == "true" -> true
            element.content == "false" -> false
            else -> element.content.toIntOrNull()
                ?: element.content.toLongOrNull()
                ?: element.content.toDoubleOrNull()
                ?: element.content
        }
        is JsonNull -> null
        else -> null
    }
}
