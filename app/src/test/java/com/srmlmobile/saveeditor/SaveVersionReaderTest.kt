package com.srmlmobile.saveeditor

import org.junit.Assert.assertEquals
import org.junit.Test

class SaveVersionReaderTest {
    @Test
    fun readsVersionFromSummaryField() {
        val payload = ByteArray(128)
        val signature = byteArrayOf(0x06, 0x53, 0x52, 0x47, 0x41, 0x4d, 0x45)
        val marker = "SRGSUMM".toByteArray(Charsets.US_ASCII)
        signature.copyInto(payload, 0)
        marker.copyInto(payload, 16)

        // SRGSUMM block header, field 0x30, UTF-8 byte length, then version.
        val field = 16 + marker.size
        payload[field] = 0x04
        payload[field + 4] = 0x00
        payload[field + 5] = 0x30
        payload[field + 6] = 0x08
        "1.1.1103".toByteArray(Charsets.UTF_8).copyInto(payload, field + 7)

        assertEquals("1.1.1103", SaveVersionReader.readVersionFromGamePayload(payload))
    }
}
