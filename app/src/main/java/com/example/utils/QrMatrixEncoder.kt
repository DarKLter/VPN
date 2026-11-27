package com.example.utils

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pure-Kotlin ISO/IEC 18004 Byte-mode QR Code encoder (Error Correction Level L, Versions 1..10,
 * supporting up to 271 UTF-8 bytes for Hotshare proxies and VPN share URIs) rendered on Compose Canvas.
 */
object QrMatrixEncoder {

    // Capacity in data codewords for Versions 1..10 at EC Level L
    // Format: (version, totalDataCodewords, ecCodewordsPerBlock, group1Blocks, group1Data, group2Blocks, group2Data)
    private data class VersionSpec(
        val version: Int,
        val totalData: Int,
        val ecPerBlock: Int,
        val g1Blocks: Int,
        val g1Data: Int,
        val g2Blocks: Int = 0,
        val g2Data: Int = 0,
        val alignCenters: IntArray = intArrayOf()
    )

    private val specs = listOf(
        VersionSpec(1, 19, 7, 1, 19, alignCenters = intArrayOf()),
        VersionSpec(2, 34, 10, 1, 34, alignCenters = intArrayOf(6, 18)),
        VersionSpec(3, 55, 15, 1, 55, alignCenters = intArrayOf(6, 22)),
        VersionSpec(4, 80, 20, 1, 80, alignCenters = intArrayOf(6, 26)),
        VersionSpec(5, 108, 26, 1, 108, alignCenters = intArrayOf(6, 30)),
        VersionSpec(6, 136, 18, 2, 68, alignCenters = intArrayOf(6, 34)),
        VersionSpec(7, 156, 20, 2, 78, alignCenters = intArrayOf(6, 22, 38)),
        VersionSpec(8, 194, 24, 2, 97, alignCenters = intArrayOf(6, 24, 42)),
        VersionSpec(9, 232, 30, 2, 116, alignCenters = intArrayOf(6, 26, 46)),
        VersionSpec(10, 274, 18, 2, 68, 2, 69, alignCenters = intArrayOf(6, 28, 50))
    )

    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) gfExp[i] = gfExp[i - 255]
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val factor = gfExp[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], factor)
            }
            poly = next
        }
        return poly
    }

    private fun rsComputeRemainder(data: ByteArray, ecLen: Int): ByteArray {
        val gen = rsGeneratorPoly(ecLen)
        val result = IntArray(ecLen)
        for (b in data) {
            val factor = (b.toInt() and 0xFF) xor result[0]
            System.arraycopy(result, 1, result, 0, ecLen - 1)
            result[ecLen - 1] = 0
            for (j in 0 until ecLen) {
                result[j] = result[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return ByteArray(ecLen) { result[it].toByte() }
    }

    fun encode(text: String): Array<BooleanArray> {
        val rawBytes = text.toByteArray(Charsets.UTF_8)
        // Truncate safely if an unusually huge payload exceeds V10 byte capacity (271 bytes)
        val payload = if (rawBytes.size > 271) rawBytes.copyOf(271) else rawBytes

        val spec = specs.firstOrNull { s ->
            val countBits = if (s.version <= 9) 8 else 16
            val neededBits = 4 + countBits + payload.size * 8
            (neededBits + 7) / 8 <= s.totalData
        } ?: specs.last()

        // 1. Build data bit stream (Mode 0100 = Byte)
        val bits = ArrayList<Boolean>(spec.totalData * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add(((value ushr i) and 1) != 0)
            }
        }
        appendBits(0b0100, 4)
        appendBits(payload.size, if (spec.version <= 9) 8 else 16)
        for (b in payload) appendBits(b.toInt() and 0xFF, 8)

        val capacityBits = spec.totalData * 8
        val terminator = minOf(4, capacityBits - bits.size)
        repeat(terminator) { bits.add(false) }
        while (bits.size % 8 != 0) bits.add(false)

        val dataBytes = ByteArray(spec.totalData)
        val populatedBytes = bits.size / 8
        for (i in 0 until populatedBytes) {
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or if (bits[i * 8 + b]) 1 else 0
            }
            dataBytes[i] = v.toByte()
        }
        var padIdx = 0
        val padCycle = byteArrayOf(0xEC.toByte(), 0x11.toByte())
        for (i in populatedBytes until spec.totalData) {
            dataBytes[i] = padCycle[padIdx % 2]
            padIdx++
        }

        // 2. Split into RS blocks & interleave data + EC codewords
        val dataBlocks = ArrayList<ByteArray>()
        val ecBlocks = ArrayList<ByteArray>()
        var offset = 0
        repeat(spec.g1Blocks) {
            val blk = dataBytes.copyOfRange(offset, offset + spec.g1Data)
            offset += spec.g1Data
            dataBlocks.add(blk)
            ecBlocks.add(rsComputeRemainder(blk, spec.ecPerBlock))
        }
        repeat(spec.g2Blocks) {
            val blk = dataBytes.copyOfRange(offset, offset + spec.g2Data)
            offset += spec.g2Data
            dataBlocks.add(blk)
            ecBlocks.add(rsComputeRemainder(blk, spec.ecPerBlock))
        }

        val finalStream = ArrayList<Boolean>()
        val maxDataBlock = dataBlocks.maxOf { it.size }
        for (i in 0 until maxDataBlock) {
            for (blk in dataBlocks) {
                if (i < blk.size) {
                    val v = blk[i].toInt() and 0xFF
                    for (bit in 7 downTo 0) finalStream.add(((v ushr bit) and 1) != 0)
                }
            }
        }
        for (i in 0 until spec.ecPerBlock) {
            for (ec in ecBlocks) {
                val v = ec[i].toInt() and 0xFF
                for (bit in 7 downTo 0) finalStream.add(((v ushr bit) and 1) != 0)
            }
        }

        // 3. Draw function modules
        val size = spec.version * 4 + 17
        val modules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        fun setFn(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until size && y in 0 until size) {
                modules[y][x] = dark
                isFunction[y][x] = true
            }
        }

        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val x = cx + dx
                    val y = cy + dy
                    if (x in 0 until size && y in 0 until size) {
                        val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        setFn(x, y, dist != 2 && dist != 4)
                    }
                }
            }
        }

        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)

        // Timing patterns
        for (i in 8 until size - 8) {
            setFn(i, 6, i % 2 == 0)
            setFn(6, i, i % 2 == 0)
        }

        // Alignment patterns
        val centers = spec.alignCenters
        for (cy in centers) {
            for (cx in centers) {
                val overlapsFinder = (cx <= 8 && cy <= 8) ||
                    (cx >= size - 9 && cy <= 8) ||
                    (cx <= 8 && cy >= size - 9)
                if (!overlapsFinder) {
                    for (dy in -2..2) {
                        for (dx in -2..2) {
                            val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                            setFn(cx + dx, cy + dy, dist != 1)
                        }
                    }
                }
            }
        }

        // Reserve format info + dark module
        for (i in 0..8) {
            if (i != 6) {
                setFn(8, i, false)
                setFn(i, 8, false)
            }
        }
        for (i in 0 until 8) {
            setFn(size - 1 - i, 8, false)
            setFn(8, size - 1 - i, false)
        }
        setFn(8, size - 8, true) // Dark module

        // Version info blocks for Version >= 7
        if (spec.version >= 7) {
            var rem = spec.version
            repeat(12) { rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25) }
            val vBits = (spec.version shl 12) or rem
            for (i in 0 until 18) {
                val bit = ((vBits ushr i) and 1) != 0
                val a = size - 11 + i % 3
                val b = i / 3
                setFn(a, b, bit)
                setFn(b, a, bit)
            }
        }

        // 4. Place data bits in zig-zag columns (with Mask 0: (x + y) % 2 == 0)
        var bitIdx = 0
        var right = size - 1
        var upward = true
        while (right >= 1) {
            if (right == 6) right--
            for (step in 0 until size) {
                val y = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val x = right - dx
                    if (!isFunction[y][x]) {
                        val rawBit = if (bitIdx < finalStream.size) finalStream[bitIdx++] else false
                        val mask = ((x + y) % 2) == 0
                        modules[y][x] = rawBit xor mask
                    }
                }
            }
            upward = !upward
            right -= 2
        }

        // 5. Write Format Information (EC Level L = 01, Mask = 000 -> data = 0b01000)
        val formatData = (0b01 shl 3) or 0
        var rem = formatData
        repeat(10) { rem = (rem shl 1) xor ((rem ushr 9) * 0x537) }
        val fmtBits = ((formatData shl 10) or rem) xor 0x5412

        for (i in 0..5) setFn(8, i, ((fmtBits ushr i) and 1) != 0)
        setFn(8, 7, ((fmtBits ushr 6) and 1) != 0)
        setFn(8, 8, ((fmtBits ushr 7) and 1) != 0)
        setFn(7, 8, ((fmtBits ushr 8) and 1) != 0)
        for (i in 9..14) setFn(14 - i, 8, ((fmtBits ushr i) and 1) != 0)

        for (i in 0..7) setFn(size - 1 - i, 8, ((fmtBits ushr i) and 1) != 0)
        for (i in 8..14) setFn(8, size - 15 + i, ((fmtBits ushr i) and 1) != 0)
        setFn(8, size - 8, true)

        return modules
    }
}

@Composable
fun QrCodeCanvas(
    content: String,
    size: Dp = 180.dp,
    modifier: Modifier = Modifier
) {
    val matrix = remember(content) { QrMatrixEncoder.encode(content.ifBlank { "omnitunnel://empty" }) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val count = matrix.size
            if (count <= 0) return@Canvas
            val cellW = this.size.width / count
            val cellH = this.size.height / count
            for (y in 0 until count) {
                for (x in 0 until count) {
                    if (matrix[y][x]) {
                        drawRect(
                            color = Color(0xFF0A0F1A),
                            topLeft = Offset(x * cellW, y * cellH),
                            size = Size(cellW + 0.5f, cellH + 0.5f)
                        )
                    }
                }
            }
        }
    }
}
