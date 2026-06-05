package com.tplink.kasa.protocols

import com.tplink.kasa.exceptions.AuthenticationError
import com.tplink.kasa.exceptions.KasaException
import com.tplink.kasa.exceptions.KasaTimeoutException
import com.tplink.kasa.exceptions.RetryableError
import com.tplink.kasa.transports.BaseTransport
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class IotProtocol(transport: BaseTransport) : BaseProtocol(transport) {

    private val queryLock = Mutex()

    override suspend fun query(request: Map<String, Any?>, retryCount: Int): Map<String, Any?> {
        val json = mapToJson(request)
        return queryLock.withLock { executeWithRetry(json, retryCount) }
    }

    private suspend fun executeWithRetry(request: String, retryCount: Int): Map<String, Any?> {
        for (retry in 0..retryCount) {
            try {
                return transport.send(request)
            } catch (ex: AuthenticationError) {
                transport.reset()
                throw ex
            } catch (ex: RetryableError) {
                transport.reset()
                if (retry >= retryCount) throw ex
                continue
            } catch (ex: KasaTimeoutException) {
                transport.reset()
                if (retry >= retryCount) throw ex
                delay(BACKOFF_MS_AFTER_TIMEOUT)
                continue
            } catch (ex: KasaException) {
                transport.reset()
                throw ex
            }
        }
        throw KasaException("Query reached unreachable state")
    }

    override suspend fun close() {
        transport.close()
    }

    private fun mapToJson(map: Map<String, Any?>): String {
        return Json.encodeToString(anyToJsonElement(map))
    }

    private fun anyToJsonElement(value: Any?): JsonElement = when (value) {
        null -> JsonNull
        is Boolean -> JsonPrimitive(value)
        is Number -> JsonPrimitive(value)
        is String -> JsonPrimitive(value)
        is Map<*, *> -> JsonObject(
            @Suppress("UNCHECKED_CAST")
            (value as Map<String, Any?>).entries.associate { (k, v) -> k to anyToJsonElement(v) }
        )
        is List<*> -> JsonArray(value.map { anyToJsonElement(it) })
        else -> JsonPrimitive(value.toString())
    }

    companion object {
        const val BACKOFF_MS_AFTER_TIMEOUT = 1000L
    }
}
