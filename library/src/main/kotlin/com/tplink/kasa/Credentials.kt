package com.tplink.kasa

import android.util.Base64

data class Credentials(
    val username: String = "",
    val password: String = "",
)

fun getDefaultCredentials(encoded: Pair<String, String>): Credentials {
    val username = String(Base64.decode(encoded.first, Base64.DEFAULT))
    val password = String(Base64.decode(encoded.second, Base64.DEFAULT))
    return Credentials(username, password)
}

val DEFAULT_CREDENTIALS: Map<String, Pair<String, String>> = mapOf(
    "KASA" to ("a2FzYUB0cC1saW5rLm5ldA==" to "a2FzYVNldHVw"),
    "KASACAMERA" to ("YWRtaW4=" to "MjEyMzJmMjk3YTU3YTVhNzQzODk0YTBlNGE4MDFmYzM="),
    "TAPO" to ("dGVzdEB0cC1saW5rLm5ldA==" to "dGVzdA=="),
    "TAPOCAMERA" to ("YWRtaW4=" to "YWRtaW4="),
    "TAPOCAMERA_LV3" to ("YWRtaW4=" to "VFBMMDc1NTI2NDYwNjAz"),
)
