// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.share

import com.neomambi.iachat.domain.share.IacnmArchive
import com.neomambi.iachat.domain.share.UnpackedArchive
import com.neomambi.iachat.domain.share.looksLikeZip
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.zlib.MAX_WBITS
import platform.zlib.Z_FINISH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.ZLIB_VERSION
import platform.zlib.crc32
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit2_
import platform.zlib.z_stream

/**
 * Minimal ZIP reader/writer for `.iacnm` exports (Foundation has no public
 * ZIP API). Entries are written STORED with sizes and CRC in the local
 * header, which every unzipper — including Android's ZipInputStream — reads.
 * The reader walks the central directory, so it also handles the DEFLATED
 * entries with data descriptors that Android's ZipOutputStream produces.
 */
class IosIacnmArchive : IacnmArchive {

    override suspend fun pack(
        manifestJson: String,
        attachments: Map<String, ByteArray>,
    ): ByteArray = withContext(Dispatchers.IO) {
        val entries = buildList {
            add(MANIFEST_PATH to manifestJson.encodeToByteArray())
            attachments.forEach { (path, bytes) -> add(path to bytes) }
        }
        val out = ByteBuilder()
        val central = ByteBuilder()
        for ((name, data) in entries) {
            val nameBytes = name.encodeToByteArray()
            val crc = crc32(data)
            val offset = out.size
            out.int(0x04034b50); out.short(20); out.short(UTF8_FLAG); out.short(0)
            out.short(0); out.short(0x21) // DOS time/date: 1980-01-01
            out.int(crc.toInt()); out.int(data.size); out.int(data.size)
            out.short(nameBytes.size); out.short(0)
            out.bytes(nameBytes); out.bytes(data)

            central.int(0x02014b50); central.short(20); central.short(20); central.short(UTF8_FLAG); central.short(0)
            central.short(0); central.short(0x21)
            central.int(crc.toInt()); central.int(data.size); central.int(data.size)
            central.short(nameBytes.size); central.short(0); central.short(0); central.short(0); central.short(0)
            central.int(0); central.int(offset)
            central.bytes(nameBytes)
        }
        val centralOffset = out.size
        val centralBytes = central.toByteArray()
        out.bytes(centralBytes)
        out.int(0x06054b50); out.short(0); out.short(0)
        out.short(entries.size); out.short(entries.size)
        out.int(centralBytes.size); out.int(centralOffset); out.short(0)
        out.toByteArray()
    }

    override suspend fun unpack(bytes: ByteArray): UnpackedArchive? = withContext(Dispatchers.IO) {
        if (!looksLikeZip(bytes)) return@withContext null
        runCatching {
            val eocd = (bytes.size - 22 downTo maxOf(0, bytes.size - 22 - 0xFFFF))
                .firstOrNull { bytes.u32(it) == 0x06054b50L } ?: error("ZIP sin directorio central")
            val count = bytes.u16(eocd + 10)
            var p = bytes.u32(eocd + 16).toInt()
            var manifestJson: String? = null
            val attachments = mutableMapOf<String, ByteArray>()
            repeat(count) {
                require(bytes.u32(p) == 0x02014b50L) { "Entrada ZIP inválida" }
                val method = bytes.u16(p + 10)
                val compressedSize = bytes.u32(p + 20).toInt()
                val size = bytes.u32(p + 24).toInt()
                val nameLen = bytes.u16(p + 28)
                val extraLen = bytes.u16(p + 30)
                val commentLen = bytes.u16(p + 32)
                val localOffset = bytes.u32(p + 42).toInt()
                val name = bytes.copyOfRange(p + 46, p + 46 + nameLen).decodeToString()
                p += 46 + nameLen + extraLen + commentLen
                if (name.endsWith("/")) return@repeat

                val dataStart = localOffset + 30 + bytes.u16(localOffset + 26) + bytes.u16(localOffset + 28)
                val raw = bytes.copyOfRange(dataStart, dataStart + compressedSize)
                val data = when (method) {
                    0 -> raw
                    8 -> inflateRaw(raw, size)
                    else -> error("Método de compresión ZIP no soportado: $method")
                }
                if (name == MANIFEST_PATH) manifestJson = data.decodeToString() else attachments[name] = data
            }
            manifestJson?.let { UnpackedArchive(manifestJson = it, attachments = attachments) }
        }.onFailure { println("[IosIacnmArchive] unpack failed: ${it.message}") }.getOrNull()
    }

    private fun crc32(data: ByteArray): UInt {
        if (data.isEmpty()) return 0u
        return data.usePinned { crc32(0u, it.addressOf(0).reinterpret(), data.size.convert()).toUInt() }
    }

    private fun inflateRaw(input: ByteArray, expectedSize: Int): ByteArray {
        if (expectedSize == 0) return ByteArray(0)
        val output = ByteArray(expectedSize)
        memScoped {
            val stream = alloc<z_stream>()
            check(inflateInit2_(stream.ptr, -MAX_WBITS, ZLIB_VERSION, sizeOf<z_stream>().toInt()) == Z_OK) {
                "inflateInit falló"
            }
            try {
                input.usePinned { inPin ->
                    output.usePinned { outPin ->
                        stream.next_in = inPin.addressOf(0).reinterpret()
                        stream.avail_in = input.size.convert()
                        stream.next_out = outPin.addressOf(0).reinterpret()
                        stream.avail_out = output.size.convert()
                        val status = inflate(stream.ptr, Z_FINISH)
                        check(status == Z_STREAM_END) { "Error al descomprimir ($status)" }
                    }
                }
            } finally {
                inflateEnd(stream.ptr)
            }
        }
        return output
    }

    private fun ByteArray.u16(i: Int): Int = (this[i].toInt() and 0xFF) or ((this[i + 1].toInt() and 0xFF) shl 8)
    private fun ByteArray.u32(i: Int): Long = u16(i).toLong() or (u16(i + 2).toLong() shl 16)

    private class ByteBuilder {
        private var buf = ByteArray(64 * 1024)
        var size = 0
            private set

        private fun ensure(extra: Int) {
            if (size + extra > buf.size) buf = buf.copyOf(maxOf(buf.size * 2, size + extra))
        }

        fun short(v: Int) { ensure(2); buf[size++] = v.toByte(); buf[size++] = (v shr 8).toByte() }
        fun int(v: Int) { short(v and 0xFFFF); short((v ushr 16) and 0xFFFF) }
        fun bytes(b: ByteArray) { ensure(b.size); b.copyInto(buf, size); size += b.size }
        fun toByteArray(): ByteArray = buf.copyOf(size)
    }

    private companion object {
        const val MANIFEST_PATH = "manifest.json"
        const val UTF8_FLAG = 0x0800
    }
}
