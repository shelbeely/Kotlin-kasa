package com.tplink.kasa.exceptions

open class KasaException(
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause)

class KasaTimeoutException(
    message: String? = null,
    cause: Throwable? = null,
) : KasaException(message, cause)

open class DeviceError(
    message: String? = null,
    val errorCode: SmartErrorCode? = null,
    cause: Throwable? = null,
) : KasaException(message, cause) {
    override fun toString(): String {
        val code = errorCode?.let { " (error_code=${it.name})" } ?: ""
        return "${super.toString()}$code"
    }
}

class AuthenticationError(
    message: String? = null,
    errorCode: SmartErrorCode? = null,
    cause: Throwable? = null,
) : DeviceError(message, errorCode, cause)

class UnsupportedDeviceError(
    message: String? = null,
    val discoveryResult: Map<String, Any?>? = null,
    val host: String? = null,
    cause: Throwable? = null,
) : KasaException(message, cause)

internal class RetryableError(
    message: String? = null,
    cause: Throwable? = null,
) : DeviceError(message, cause = cause)

internal class ConnectionError(
    message: String? = null,
    cause: Throwable? = null,
) : KasaException(message, cause)
