package com.tplink.kasa.transports

import com.tplink.kasa.DeviceConfig
import com.tplink.kasa.exceptions.KasaException
import com.tplink.kasa.exceptions.KasaTimeoutException
import com.tplink.kasa.exceptions.RetryableError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.io.InputStream
import java.io.OutputStream
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.NoRouteToHostException
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder

object XorEncryption {
    const val INITIALIZATION_VECTOR = 171

    fun encrypt(request: String): ByteArray {
        val plainBytes = request.toByteArray(Charsets.UTF_8)
        val header = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(plainBytes.size).array()
        val encrypted = ByteArray(plainBytes.size)
        var key = INITIALIZATION_VECTOR
        for (i in plainBytes.indices) {
            key = key xor (plainBytes[i].toInt() and 0xFF)
            encrypted[i] = key.toByte()
        }
        return header + encrypted
    }

    fun decrypt(ciphertext: ByteArray): String {
        val plain = ByteArray(ciphertext.size)
        var key = INITIALIZATION_VECTOR
        for (i in ciphertext.indices) {
            val b = ciphertext[i].toInt() and 0xFF
            plain[i] = (key xor b).toByte()
            key = b
        }
        return plain.toString(Charsets.UTF_8)
    }
}

private fun InputStream.readExactly(count: Int): ByteArray {
    val buf = ByteArray(count)
    var offset = 0
    while (offset < count) {
        val read = read(buf, offset, count - offset)
        if (read == -1) error("Stream ended before $count bytes could be read")
        offset += read
    }
    return buf
}

class XorTransport(config: DeviceConfig) : BaseTransport(config) {

    override val defaultPort: Int = DEFAULT_PORT
    override val credentialsHash: String? = null

    private val mutex = Mutex()
    private var socket: Socket? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null

    private suspend fun connect() {
        if (socket?.isConnected == true) return
        closeWithoutWait()
        withContext(Dispatchers.IO) {
            val s = Socket()
            s.tcpNoDelay = true
            s.connect(InetSocketAddress(host, port), timeout * 1000)
            socket = s
            inputStream = s.getInputStream()
            outputStream = s.getOutputStream()
        }
    }

    private suspend fun executeSend(request: String): Map<String, Any?> {
        val out = outputStream ?: error("Not connected")
        val inp = inputStream ?: error("Not connected")

        withContext(Dispatchers.IO) {
            out.write(XorEncryption.encrypt(request))
            out.flush()
        }

        val header = withContext(Dispatchers.IO) { inp.readExactly(BLOCK_SIZE) }
        val length = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN).int

        val body = withContext(Dispatchers.IO) { inp.readExactly(length) }
        return parseJson(XorEncryption.decrypt(body))
    }

    override suspend fun send(request: String): Map<String, Any?> {
        mutex.withLock {
            try {
                val result = withTimeoutOrNull(timeout * 1000L) {
                    connect()
                    executeSend(request)
                }
                return result ?: run {
                    reset()
                    throw KasaTimeoutException(
                        "Timeout after $timeout seconds sending request to $host:$port"
                    )
                }
            } catch (ex: KasaTimeoutException) {
                throw ex
            } catch (ex: ConnectException) {
                reset()
                throw KasaException("Unable to connect to the device: $host:$port: $ex", ex)
            } catch (ex: NoRouteToHostException) {
                reset()
                throw KasaException("Unable to connect to the device: $host:$port: $ex", ex)
            } catch (ex: KasaException) {
                throw ex
            } catch (ex: Exception) {
                reset()
                throw RetryableError("Unable to query the device $host:$port: $ex", ex)
            }
        }
    }

    override suspend fun close() {
        withContext(Dispatchers.IO) { closeWithoutWait() }
    }

    override suspend fun reset() {
        close()
    }

    private fun closeWithoutWait() {
        try { socket?.close() } catch (_: Exception) {}
        socket = null
        inputStream = null
        outputStream = null
    }

    private fun parseJson(json: String): Map<String, Any?> {
        val element = Json.parseToJsonElement(json)
        return jsonElementToMap(element.jsonObject)
    }

    private fun jsonElementToMap(obj: JsonObject): Map<String, Any?> =
        obj.entries.associate { (k, v) -> k to jsonElementToAny(v) }

    private fun jsonElementToAny(element: JsonElement): Any? = when (element) {
        is JsonObject -> jsonElementToMap(element)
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

    companion object {
        const val DEFAULT_PORT = 9999
        const val BLOCK_SIZE = 4
    }
}
