// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.share

import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking

class IosIacnmArchiveTest {

    private val archive = IosIacnmArchive()

    @Test
    fun packThenUnpackRoundTrips() = runBlocking {
        val manifest = """{"type":"iacnm.chat","title":"Conversación ñ"}"""
        val png = ByteArray(70_000) { (it * 31).toByte() }
        val wav = ByteArray(3) { 7 }
        val bytes = archive.pack(manifest, linkedMapOf("attachments/a.png" to png, "attachments/b.wav" to wav))

        val unpacked = assertNotNull(archive.unpack(bytes))
        assertEquals(manifest, unpacked.manifestJson)
        assertContentEquals(png, unpacked.attachments["attachments/a.png"])
        assertContentEquals(wav, unpacked.attachments["attachments/b.wav"])
    }

    /** DEFLATE entries, as written by Android's ZipOutputStream (fixture made with Python's zipfile). */
    @Test
    fun unpacksDeflatedArchive() = runBlocking {
        val unpacked = assertNotNull(archive.unpack(Base64.decode(DEFLATED_FIXTURE)))
        assertEquals("""{"type":"iacnm.chat","hola":"señor ñandú"}""".repeat(5), unpacked.manifestJson)
        val expected = ByteArray(256 * 20) { (it % 256).toByte() }
        assertContentEquals(expected, unpacked.attachments["attachments/att_001.png"])
    }

    @Test
    fun rejectsNonZip() = runBlocking {
        assertNull(archive.unpack("{\"legacy\":true}".encodeToByteArray()))
    }

    private companion object {
        const val DEFLATED_FIXTURE = "UEsDBBQAAAAIAEwPUV3FzadVMgAAAOEAAAANAAAAbWFuaWZlc3QuanNvbqtWKqksSFWyUspMTM7L1UvOSCxR0lHKyM9JBIoVpx7emF+kcHhjYl7K4V1KtdVDUDEAUEsDBBQAAAAIAEwPUV3LIgJnPgEAAAAUAAAXAAAAYXR0YWNobWVudHMvYXR0XzAwMS5wbmdjYGRiZmFlY+fg5OLm4eXjFxAUEhYRFROXkJSSlpGVk1dQVFJWUVVT19DU0tbR1dM3MDQyNjE1M7ewtLK2sbWzd3B0cnZxdXP38PTy9vH18w8IDAoOCQ0Lj4iMio6JjYtPSExKTklNS8/IzMrOyc3LLygsKi4pLSuvqKyqrqmtq29obGpuaW1r7+js6u7p7eufMHHS5ClTp02fMXPW7Dlz581fsHDR4iVLly1fsXLV6jVr163fsHHT5i1bt23fsXPX7j179+0/cPDQ4SNHjx0/cfLU6TNnz52/cPHS5StXr12/cfPW7Tt3791/8PDR4ydPnz1/8fLV6zdv373/8PHT5y9fv33/8fPX7z9///1nGPX/qP9H/T/q/1H/j/p/1P+j/h/1/6j/R/0/6v9R/4/6f9T/o/4f9f+o/4ex/wFQSwECFAMUAAAACABMD1Fdxc2nVTIAAADhAAAADQAAAAAAAAAAAAAAgAEAAAAAbWFuaWZlc3QuanNvblBLAQIUAxQAAAAIAEwPUV3LIgJnPgEAAAAUAAAXAAAAAAAAAAAAAACAAV0AAABhdHRhY2htZW50cy9hdHRfMDAxLnBuZ1BLBQYAAAAAAgACAIAAAADQAQAAAAA="
    }
}
