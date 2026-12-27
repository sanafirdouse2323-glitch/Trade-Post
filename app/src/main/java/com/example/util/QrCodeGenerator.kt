package com.example.util

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CharcoalInk

/**
 * Lightweight pure-Kotlin Byte-mode QR Code encoder (Versions 1..6, Error Correction Level L, Mask 0)
 * requiring zero external dependencies.
 */
object QrCodeEncoder {
    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val totalCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val dataCodewords: Int,
        val numBlocks: Int,
        val alignCenters: IntArray
    )

    // QR Code Level L specs for Versions 1..6 (Version 6-L uses 2 interleaved EC blocks)
    private val specs = listOf(
        VersionSpec(1, 21, 26, 7, 19, 1, intArrayOf()),
        VersionSpec(2, 25, 44, 10, 34, 1, intArrayOf(6, 18)),
        VersionSpec(3, 29, 70, 15, 55, 1, intArrayOf(6, 22)),
        VersionSpec(4, 33, 100, 20, 80, 1, intArrayOf(6, 26)),
        VersionSpec(5, 37, 134, 26, 108, 1, intArrayOf(6, 30)),
        VersionSpec(6, 41, 172, 18, 136, 2, intArrayOf(6, 34))
    )

    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11d
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private fun generatorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val factor = intArrayOf(1, gfExp[i])
            val next = IntArray(poly.size + 1)
            for (p in poly.indices) {
                for (q in factor.indices) {
                    next[p + q] = next[p + q] xor gfMul(poly[p], factor[q])
                }
            }
            poly = next
        }
        return poly
    }

    private fun computeEcBytes(data: IntArray, ecCount: Int): IntArray {
        val gen = generatorPoly(ecCount)
        val buffer = IntArray(data.size + ecCount)
        System.arraycopy(data, 0, buffer, 0, data.size)
        for (i in data.indices) {
            val coef = buffer[i]
            if (coef != 0) {
                for (j in gen.indices) {
                    buffer[i + j] = buffer[i + j] xor gfMul(gen[j], coef)
                }
            }
        }
        return buffer.copyOfRange(data.size, buffer.size)
    }

    private fun truncateUtf8Safely(text: String, maxBytes: Int): ByteArray {
        val raw = text.toByteArray(Charsets.UTF_8)
        if (raw.size <= maxBytes) return raw
        var end = maxBytes
        // Back up past any UTF-8 continuation bytes (10xxxxxx) at the cut boundary
        while (end > 0 && (raw[end].toInt() and 0xC0) == 0x80) {
            end--
        }
        return raw.copyOf(end)
    }

    fun encode(text: String): Array<BooleanArray> {
        // Byte-mode overhead = 4 bits mode + 8 bits length + 4 bits terminator = 16 bits (2 bytes)
        val maxPayload = specs.last().dataCodewords - 2
        val payload = truncateUtf8Safely(text, maxPayload)
        val spec = specs.firstOrNull { payload.size + 2 <= it.dataCodewords } ?: specs.last()

        val bitStream = ArrayList<Int>(spec.dataCodewords * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bitStream.add((value ushr i) and 1)
            }
        }

        // Byte mode indicator (0100) + length (8 bits)
        appendBits(0b0100, 4)
        appendBits(payload.size, 8)
        for (b in payload) {
            appendBits(b.toInt() and 0xFF, 8)
        }
        // Terminator up to 4 zero bits
        val totalDataBits = spec.dataCodewords * 8
        val termBits = minOf(4, totalDataBits - bitStream.size)
        appendBits(0, termBits)
        while (bitStream.size % 8 != 0) bitStream.add(0)

        val dataCodewords = IntArray(spec.dataCodewords)
        var byteIdx = 0
        var bitPos = 0
        while (bitPos < bitStream.size && byteIdx < dataCodewords.size) {
            var v = 0
            for (k in 0 until 8) {
                v = (v shl 1) or bitStream[bitPos + k]
            }
            dataCodewords[byteIdx++] = v
            bitPos += 8
        }
        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (byteIdx < dataCodewords.size) {
            dataCodewords[byteIdx++] = padBytes[padIdx % 2]
            padIdx++
        }

        val dataPerBlock = spec.dataCodewords / spec.numBlocks
        val dataBlocks = Array(spec.numBlocks) { b ->
            dataCodewords.copyOfRange(b * dataPerBlock, (b + 1) * dataPerBlock)
        }
        val ecBlocks = Array(spec.numBlocks) { b ->
            computeEcBytes(dataBlocks[b], spec.ecCodewordsPerBlock)
        }
        val fullCodewords = IntArray(spec.totalCodewords)
        var outIdx = 0
        for (i in 0 until dataPerBlock) {
            for (b in 0 until spec.numBlocks) {
                fullCodewords[outIdx++] = dataBlocks[b][i]
            }
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (b in 0 until spec.numBlocks) {
                fullCodewords[outIdx++] = ecBlocks[b][i]
            }
        }
        val allBits = ArrayList<Int>(fullCodewords.size * 8 + 7)
        for (cw in fullCodewords) {
            for (i in 7 downTo 0) allBits.add((cw ushr i) and 1)
        }

        val n = spec.size
        val modules = Array(n) { BooleanArray(n) }
        val reserved = Array(n) { BooleanArray(n) }

        fun setModule(r: Int, c: Int, dark: Boolean, lock: Boolean = true) {
            if (r in 0 until n && c in 0 until n) {
                modules[r][c] = dark
                if (lock) reserved[r][c] = true
            }
        }

        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    if (r !in 0 until n || c !in 0 until n) continue
                    val dark = dr in 0..6 && dc in 0..6 && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 || (dr in 2..4 && dc in 2..4)
                        )
                    setModule(r, c, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, n - 7)
        drawFinder(n - 7, 0)

        // Timing patterns
        for (i in 8 until n - 8) {
            val dark = i % 2 == 0
            setModule(6, i, dark)
            setModule(i, 6, dark)
        }

        // Alignment patterns
        for (cy in spec.alignCenters) {
            for (cx in spec.alignCenters) {
                if (reserved[cy][cx]) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dark = dr == -2 || dr == 2 || dc == -2 || dc == 2 || (dr == 0 && dc == 0)
                        setModule(cy + dr, cx + dc, dark)
                    }
                }
            }
        }

        // Dark module
        setModule(n - 8, 8, true)

        // Reserve format info areas
        for (i in 0..8) {
            if (!reserved[8][i]) setModule(8, i, false)
            if (!reserved[i][8]) setModule(i, 8, false)
        }
        for (i in n - 8 until n) {
            if (!reserved[8][i]) setModule(8, i, false)
            if (!reserved[i][8]) setModule(i, 8, false)
        }

        // Data placement (zigzag right-to-left) with Mask 0: (r + c) % 2 == 0
        var bitCursor = 0
        var col = n - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            val rows = if (upward) (n - 1 downTo 0) else (0 until n)
            for (r in rows) {
                for (dc in 0..1) {
                    val c = col - dc
                    if (!reserved[r][c]) {
                        val rawBit = if (bitCursor < allBits.size) allBits[bitCursor++] else 0
                        val masked = if ((r + c) % 2 == 0) (rawBit xor 1) else rawBit
                        modules[r][c] = masked == 1
                    }
                }
            }
            col -= 2
            upward = !upward
        }

        // Format info for EC Level L (01) + Mask 0 (000) -> 111011111000100 (MSB first)
        val formatBits = 0b111011111000100
        val coords1 = arrayOf(
            8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5, 8 to 7, 8 to 8,
            7 to 8, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8
        )
        val coords2 = arrayOf(
            n - 1 to 8, n - 2 to 8, n - 3 to 8, n - 4 to 8, n - 5 to 8, n - 6 to 8, n - 7 to 8,
            8 to n - 8, 8 to n - 7, 8 to n - 6, 8 to n - 5, 8 to n - 4, 8 to n - 3, 8 to n - 2, 8 to n - 1
        )
        for (i in 0 until 15) {
            val dark = ((formatBits ushr (14 - i)) and 1) == 1
            modules[coords1[i].first][coords1[i].second] = dark
            modules[coords2[i].first][coords2[i].second] = dark
        }

        return modules
    }
}

@Composable
fun QrCodeImage(
    content: String,
    modifier: Modifier = Modifier,
    darkColor: Color = CharcoalInk,
    lightColor: Color = Color.White,
    description: String = "Scannable listing QR code"
) {
    val matrix = remember(content) { QrCodeEncoder.encode(content) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(lightColor)
            .padding(10.dp)
            .semantics { contentDescription = description }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val count = matrix.size
            if (count == 0) return@Canvas
            val cellSize = minOf(size.width, size.height) / count
            val offsetX = (size.width - cellSize * count) / 2f
            val offsetY = (size.height - cellSize * count) / 2f
            for (r in 0 until count) {
                for (c in 0 until count) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = darkColor,
                            topLeft = Offset(offsetX + c * cellSize, offsetY + r * cellSize),
                            size = Size(cellSize + 0.4f, cellSize + 0.4f)
                        )
                    }
                }
            }
        }
    }
}
