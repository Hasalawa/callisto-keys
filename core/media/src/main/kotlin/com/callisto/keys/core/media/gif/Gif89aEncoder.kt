package com.callisto.keys.core.media.gif

import java.io.OutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Kotlin, dependency-free GIF89a multi-frame looping encoder.
 * Encodes opaque/semi-opaque ARGB frames into standard 256-color GIF89a with NETSCAPE2.0 looping.
 */
object Gif89aEncoder {

    private const val CLEAR_CODE = 256
    private const val EOI_CODE = 257
    private const val MAX_TABLE_SIZE = 4096
    private const val HASH_SIZE = 8192
    private const val HASH_MASK = HASH_SIZE - 1

    private val globalPaletteRgb: ByteArray by lazy { buildGlobalColorTable() }

    /**
     * Writes an animated looping GIF89a stream from [frames] of packed ARGB ints ([width] x [height]).
     */
    fun encode(
        width: Int,
        height: Int,
        frames: List<IntArray>,
        delayMs: Int,
        output: OutputStream,
    ) {
        require(width in 1..4096 && height in 1..4096) { "Invalid GIF dimensions: ${width}x$height" }
        require(frames.isNotEmpty()) { "GIF requires at least one frame" }
        val expectedPixels = width * height
        frames.forEach { frame ->
            require(frame.size == expectedPixels) {
                "Frame pixel count ${frame.size} does not match ${width}x$height"
            }
        }

        // GIF89a header
        output.write("GIF89a".toByteArray(Charsets.US_ASCII))

        // Logical Screen Descriptor (256-color Global Color Table, 8-bit resolution)
        writeShortLe(output, width)
        writeShortLe(output, height)
        output.write(0xF7)
        output.write(0x00)
        output.write(0x00)

        // Global Color Table (256 * 3 = 768 bytes)
        output.write(globalPaletteRgb)

        // NETSCAPE2.0 infinite-loop Application Extension
        output.write(0x21)
        output.write(0xFF)
        output.write(0x0B)
        output.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        output.write(0x03)
        output.write(0x01)
        output.write(0x00)
        output.write(0x00)
        output.write(0x00)

        val delayCs = (delayMs / 10).coerceIn(2, 500)
        val indexedPixels = ByteArray(expectedPixels)
        val hashKeys = IntArray(HASH_SIZE)
        val hashValues = IntArray(HASH_SIZE)
        val lzwStream = SubBlockBitWriter(output)

        for (frame in frames) {
            quantizeFrame(frame, indexedPixels)

            // Graphic Control Extension (disposal method 1: keep previous, draw over)
            output.write(0x21)
            output.write(0xF9)
            output.write(0x04)
            output.write(0x04)
            writeShortLe(output, delayCs)
            output.write(0x00)
            output.write(0x00)

            // Image Descriptor
            output.write(0x2C)
            writeShortLe(output, 0)
            writeShortLe(output, 0)
            writeShortLe(output, width)
            writeShortLe(output, height)
            output.write(0x00)

            // LZW compressed pixel data (minimum code size 8)
            output.write(8)
            encodeLzw(
                pixels = indexedPixels,
                hashKeys = hashKeys,
                hashValues = hashValues,
                writer = lzwStream,
            )
            output.write(0x00) // Block terminator
        }

        // GIF Trailer
        output.write(0x3B)
        output.flush()
    }

    private fun buildGlobalColorTable(): ByteArray {
        val table = ByteArray(256 * 3)
        var offset = 0
        // 0..215: 6x6x6 uniform RGB cube
        for (r in 0..5) {
            for (g in 0..5) {
                for (b in 0..5) {
                    table[offset++] = (r * 51).toByte()
                    table[offset++] = (g * 51).toByte()
                    table[offset++] = (b * 51).toByte()
                }
            }
        }
        // 216..255: 40-step grayscale ramp for smooth neutral gradients & shadows
        for (i in 0 until 40) {
            val v = ((i * 255) / 39).toByte()
            table[offset++] = v
            table[offset++] = v
            table[offset++] = v
        }
        return table
    }

    private fun quantizeFrame(argbPixels: IntArray, outIndices: ByteArray) {
        for (i in argbPixels.indices) {
            val argb = argbPixels[i]
            val a = (argb ushr 24) and 0xFF
            var r = (argb ushr 16) and 0xFF
            var g = (argb ushr 8) and 0xFF
            var b = argb and 0xFF
            if (a < 255) {
                // Pre-blend transparent edges against dark surface (#171B24) to keep antialiased glyphs crisp
                val invA = 255 - a
                r = (r * a + 0x17 * invA) / 255
                g = (g * a + 0x1B * invA) / 255
                b = (b * a + 0x24 * invA) / 255
            }
            val maxC = max(r, max(g, b))
            val minC = min(r, min(g, b))
            outIndices[i] = if (maxC - minC <= 10) {
                val grayStep = (((r + g + b) * 39 + 382) / 765).coerceIn(0, 39)
                (216 + grayStep).toByte()
            } else {
                val ri = (r * 5 + 127) / 255
                val gi = (g * 5 + 127) / 255
                val bi = (b * 5 + 127) / 255
                (ri * 36 + gi * 6 + bi).toByte()
            }
        }
    }

    private fun encodeLzw(
        pixels: ByteArray,
        hashKeys: IntArray,
        hashValues: IntArray,
        writer: SubBlockBitWriter,
    ) {
        hashKeys.fill(-1)
        var codeSize = 9
        var nextCode = EOI_CODE + 1
        writer.reset()
        writer.writeBits(CLEAR_CODE, codeSize)

        var prefix = pixels[0].toInt() and 0xFF
        for (i in 1 until pixels.size) {
            val suffix = pixels[i].toInt() and 0xFF
            val key = (prefix shl 8) or suffix
            var slot = ((key * 2654435761L).toInt() ushr 4) and HASH_MASK
            var foundCode = -1
            while (true) {
                val existing = hashKeys[slot]
                if (existing == -1) {
                    break
                }
                if (existing == key) {
                    foundCode = hashValues[slot]
                    break
                }
                slot = (slot + 1) and HASH_MASK
            }

            if (foundCode >= 0) {
                prefix = foundCode
            } else {
                writer.writeBits(prefix, codeSize)
                if (nextCode < MAX_TABLE_SIZE) {
                    val code = nextCode++
                    hashKeys[slot] = key
                    hashValues[slot] = code
                    if (code == (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                } else {
                    writer.writeBits(CLEAR_CODE, codeSize)
                    hashKeys.fill(-1)
                    nextCode = EOI_CODE + 1
                    codeSize = 9
                }
                prefix = suffix
            }
        }

        writer.writeBits(prefix, codeSize)
        writer.writeBits(EOI_CODE, codeSize)
        writer.flushPartialByte()
    }

    private fun writeShortLe(output: OutputStream, value: Int) {
        output.write(value and 0xFF)
        output.write((value ushr 8) and 0xFF)
    }

    private class SubBlockBitWriter(
        private val output: OutputStream,
    ) {
        private val blockBuffer = ByteArray(255)
        private var blockLength = 0
        private var bitAccumulator = 0
        private var bitCount = 0

        fun reset() {
            blockLength = 0
            bitAccumulator = 0
            bitCount = 0
        }

        fun writeBits(code: Int, widthBits: Int) {
            bitAccumulator = bitAccumulator or (code shl bitCount)
            bitCount += widthBits
            while (bitCount >= 8) {
                emitByte(bitAccumulator and 0xFF)
                bitAccumulator = bitAccumulator ushr 8
                bitCount -= 8
            }
        }

        fun flushPartialByte() {
            if (bitCount > 0) {
                emitByte(bitAccumulator and 0xFF)
                bitAccumulator = 0
                bitCount = 0
            }
            if (blockLength > 0) {
                output.write(blockLength)
                output.write(blockBuffer, 0, blockLength)
                blockLength = 0
            }
        }

        private fun emitByte(byteVal: Int) {
            blockBuffer[blockLength++] = byteVal.toByte()
            if (blockLength == 255) {
                output.write(255)
                output.write(blockBuffer, 0, 255)
                blockLength = 0
            }
        }
    }
}
