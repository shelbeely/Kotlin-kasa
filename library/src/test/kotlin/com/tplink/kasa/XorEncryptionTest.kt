package com.tplink.kasa

import com.tplink.kasa.transports.XorEncryption
import org.junit.Assert.assertEquals
import org.junit.Test

class XorEncryptionTest {

    @Test
    fun `encrypt produces 4-byte big-endian length prefix`() {
        val msg = "hello"
        val encrypted = XorEncryption.encrypt(msg)
        val length = ((encrypted[0].toInt() and 0xFF) shl 24) or
                     ((encrypted[1].toInt() and 0xFF) shl 16) or
                     ((encrypted[2].toInt() and 0xFF) shl 8) or
                     (encrypted[3].toInt() and 0xFF)
        assertEquals(msg.toByteArray(Charsets.UTF_8).size, length)
    }

    @Test
    fun `round-trip encrypt then decrypt returns original string`() {
        val messages = listOf(
            """{"system":{"get_sysinfo":{}}}""",
            """{"system":{"set_relay_state":{"state":1}}}""",
            "Hello, World!",
            "",
            "a",
        )
        for (msg in messages) {
            val encrypted = XorEncryption.encrypt(msg)
            val payload = encrypted.copyOfRange(4, encrypted.size)
            val decrypted = XorEncryption.decrypt(payload)
            assertEquals("round-trip failed for: $msg", msg, decrypted)
        }
    }

    @Test
    fun `known-value test for XOR encryption`() {
        // "0" (0x30) xor'd with IV=171 (0xAB) = 0x9B
        val msg = "0"
        val encrypted = XorEncryption.encrypt(msg)
        // header is 4 bytes (length=1), then the single xor'd byte
        assertEquals(5, encrypted.size)
        assertEquals(0x9B.toByte(), encrypted[4])
    }

    @Test
    fun `decrypt is inverse of encrypt payload`() {
        val original = """{"emeter":{"get_realtime":{}}}"""
        val full = XorEncryption.encrypt(original)
        val payload = full.copyOfRange(4, full.size)
        assertEquals(original, XorEncryption.decrypt(payload))
    }
}
