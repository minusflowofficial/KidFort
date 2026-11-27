package kidfort.rarestudio.com.util

/**
 * Pure-Kotlin QR code encoder, written in this project. No external
 * QR library exists in the version catalog, and no new dependency
 * was downloaded. Byte mode, error correction level M, versions 1
 * to 4, mask chosen by the standard penalty score. The result is a
 * real, scannable QR code: the pairing payload is "KIDFORT:<code>",
 * and scanning it gives the 6 digit code to enter on the child phone.
 *
 * The payload is always 15 bytes ("KIDFORT:" plus 6 digits), so it
 * always fits version 2. Versions 3 and 4 exist for longer payloads.
 * Nothing here is verified by a device run yet: the first scan test
 * must be done on a real phone camera.
 */
object QrCode {

    // Format information strings, EC level M, masks 0 to 7.
    // First character is the most significant bit.
    private val FORMAT_INFO_M = arrayOf(
        "101010000010010",
        "101000100100101",
        "101111001111100",
        "101101101001011",
        "100010111111001",
        "100000011001110",
        "100111110010111",
        "100101010100000"
    )

    // Per version (1 to 4), EC level M.
    private val DATA_CODEWORDS = intArrayOf(16, 28, 44, 64)
    private val EC_PER_BLOCK = intArrayOf(10, 16, 26, 18)
    private val BLOCK_COUNT = intArrayOf(1, 1, 1, 2)
    private val ALIGNMENT_CENTERS = arrayOf(
        intArrayOf(),
        intArrayOf(6, 18),
        intArrayOf(6, 22),
        intArrayOf(6, 26)
    )

    // GF(256) tables, primitive polynomial 0x11D, generator 2.
    private val EXP = IntArray(512)
    private val LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            EXP[i] = x
            LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) EXP[i] = EXP[i - 255]
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return EXP[LOG[a] + LOG[b]]
    }

    /** Reed-Solomon generator polynomial of the given degree. */
    private fun generatorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            for (j in poly.indices) {
                next[j] = next[j] xor gfMul(poly[j], EXP[i])
                next[j + 1] = next[j + 1] xor poly[j]
            }
            poly = next
        }
        return poly
    }

    /** Reed-Solomon error correction codewords for one data block. */
    private fun reedSolomon(data: IntArray, ecLength: Int): IntArray {
        val generator = generatorPoly(ecLength)
        val result = IntArray(ecLength)
        for (b in data) {
            val factor = b xor result[0]
            for (i in 0 until ecLength - 1) {
                result[i] = result[i + 1] xor gfMul(generator[i + 1], factor)
            }
            result[ecLength - 1] = gfMul(generator[ecLength], factor)
        }
        return result
    }

    private class BitBuffer {
        private val bytes = mutableListOf<Int>()
        private var bitLength = 0
        fun appendBits(value: Int, length: Int) {
            for (i in length - 1 downTo 0) {
                val bit = (value ushr i) and 1
                val index = bitLength / 8
                if (index == bytes.size) bytes.add(0)
                bytes[index] = bytes[index] or (bit shl (7 - bitLength % 8))
                bitLength++
            }
        }
        fun toBytes(): IntArray = bytes.toIntArray()
        val sizeBits: Int get() = bitLength
    }

    /**
     * Encodes [text] and returns the module grid: true is a dark
     * module, false is light. Null when the text is too long for
     * version 4 at EC level M. The grid has no quiet zone; callers
     * must draw at least 4 light modules around it.
     */
    fun encode(text: String): Array<BooleanArray>? {
        val data = text.toByteArray(Charsets.UTF_8)
        val version = (1..4).firstOrNull { v ->
            val neededBits = 4 + 8 + data.size * 8 + 4
            (neededBits + 7) / 8 <= DATA_CODEWORDS[v - 1]
        } ?: return null
        val size = 17 + 4 * version
        val dataCodewords = DATA_CODEWORDS[version - 1]
        val ecPerBlock = EC_PER_BLOCK[version - 1]
        val blocks = BLOCK_COUNT[version - 1]

        // Data codewords: mode 0100, 8 bit count, bytes, terminator, pad.
        val buffer = BitBuffer()
        buffer.appendBits(0b0100, 4)
        buffer.appendBits(data.size, 8)
        for (b in data) buffer.appendBits(b.toInt() and 0xFF, 8)
        val capacityBits = dataCodewords * 8
        val terminator = minOf(4, capacityBits - buffer.sizeBits)
        buffer.appendBits(0, terminator)
        while (buffer.sizeBits % 8 != 0) buffer.appendBits(0, 1)
        val raw = buffer.toBytes().toMutableList()
        var padByte = 0xEC
        while (raw.size < dataCodewords) {
            raw.add(padByte)
            padByte = if (padByte == 0xEC) 0x11 else 0xEC
        }
        val dataBytes = raw.toIntArray()

        // Split into blocks, compute EC per block, interleave.
        val shortBlockLen = dataCodewords / blocks
        val longBlocks = dataCodewords % blocks
        val dataBlocks = mutableListOf<IntArray>()
        val ecBlocks = mutableListOf<IntArray>()
        var offset = 0
        for (i in 0 until blocks) {
            val len = shortBlockLen + if (i < longBlocks) 1 else 0
            val block = dataBytes.copyOfRange(offset, offset + len)
            offset += len
            dataBlocks.add(block)
            ecBlocks.add(reedSolomon(block, ecPerBlock))
        }
        val allCodewords = mutableListOf<Int>()
        val maxDataLen = dataBlocks.maxOf { it.size }
        for (i in 0 until maxDataLen) {
            for (block in dataBlocks) if (i < block.size) allCodewords.add(block[i])
        }
        for (i in 0 until ecPerBlock) {
            for (block in ecBlocks) allCodewords.add(block[i])
        }

        // Matrix with function modules marked.
        val modules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }
        fun setFunction(row: Int, col: Int, dark: Boolean) {
            if (row in 0 until size && col in 0 until size) {
                modules[row][col] = dark
                isFunction[row][col] = true
            }
        }
        fun drawFinder(cx: Int, cy: Int) {
            for (dr in -4..4) {
                for (dc in -4..4) {
                    val r = cy + dr
                    val c = cx + dc
                    val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                    // 7x7 finder: dark outer ring (dist 3) and dark 3x3
                    // centre (dist 0,1), light ring (dist 2) and light
                    // separator (dist 4).
                    setFunction(r, c, dist == 3 || dist <= 1)
                }
            }
        }
        // Finder patterns: top-left, top-right, bottom-left.
        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)
        // Timing patterns, only between the finder separators.
        for (i in 8 until size - 8) {
            setFunction(6, i, i % 2 == 0)
            setFunction(i, 6, i % 2 == 0)
        }
        // Alignment patterns.
        val centers = ALIGNMENT_CENTERS[version - 1]
        for (cy in centers) {
            for (cx in centers) {
                if ((cx == 6 && cy == 6) || (cx == 6 && cy == size - 7) || (cx == size - 7 && cy == 6)) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                        setFunction(cy + dr, cx + dc, dist != 1)
                    }
                }
            }
        }
        // Dark module.
        setFunction(4 * version + 9, 8, true)
        // Reserve format information areas.
        for (i in 0..5) setFunction(8, i, false)
        setFunction(8, 7, false)
        setFunction(8, 8, false)
        setFunction(7, 8, false)
        for (i in 9..14) setFunction(14 - i, 8, false)
        for (i in 0..7) setFunction(size - 1 - i, 8, false)
        for (i in 8..14) setFunction(8, size - 15 + i, false)

        // Data placement, zigzag from the bottom right, skipping column 6.
        var bitIndex = 0
        var col = size - 1
        while (col >= 1) {
            if (col == 6) col--
            for (row in 0 until size) {
                val r = if ((col + 1) and 2 == 0) size - 1 - row else row
                for (c in 0..1) {
                    val cc = col - c
                    if (!isFunction[r][cc]) {
                        val bit = if (bitIndex < allCodewords.size * 8) {
                            (allCodewords[bitIndex / 8] ushr (7 - bitIndex % 8)) and 1
                        } else 0
                        modules[r][cc] = bit == 1
                        bitIndex++
                    }
                }
            }
            col -= 2
        }

        // Try every mask, keep the lowest penalty score.
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestModules: Array<BooleanArray> = modules
        for (mask in 0..7) {
            val trial = modules.map { it.copyOf() }.toTypedArray()
            for (r in 0 until size) {
                for (c in 0 until size) {
                    if (!isFunction[r][c] && maskBit(mask, r, c)) trial[r][c] = !trial[r][c]
                }
            }
            drawFormat(trial, size, mask, isFunction)
            val penalty = penaltyScore(trial)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestModules = trial
            }
        }
        return bestModules
    }

    private fun maskBit(mask: Int, row: Int, col: Int): Boolean = when (mask) {
        0 -> (row + col) % 2 == 0
        1 -> row % 2 == 0
        2 -> col % 3 == 0
        3 -> (row + col) % 3 == 0
        4 -> (row / 2 + col / 3) % 2 == 0
        5 -> (row * col) % 2 + (row * col) % 3 == 0
        6 -> ((row * col) % 2 + (row * col) % 3) % 2 == 0
        else -> ((row + col) % 2 + (row * col) % 3) % 2 == 0
    }

    private fun drawFormat(modules: Array<BooleanArray>, size: Int, mask: Int, isFunction: Array<BooleanArray>) {
        val bits = FORMAT_INFO_M[mask].toInt(2)
        fun set(row: Int, col: Int, bitIndex: Int) {
            modules[row][col] = (bits ushr bitIndex) and 1 == 1
            isFunction[row][col] = true
        }
        for (i in 0..5) set(8, i, i)
        set(8, 7, 6)
        set(8, 8, 7)
        set(7, 8, 8)
        for (i in 9..14) set(14 - i, 8, i)
        for (i in 0..7) set(size - 1 - i, 8, i)
        for (i in 8..14) set(8, size - 15 + i, i)
    }

    private fun penaltyScore(modules: Array<BooleanArray>): Int {
        val size = modules.size
        var score = 0
        // Rule 1: runs of 5 or more modules of the same colour.
        for (row in 0 until size) {
            var run = 1
            var prev = modules[row][0]
            for (col in 1 until size) {
                if (modules[row][col] == prev) run++ else {
                    if (run >= 5) score += 3 + (run - 5)
                    prev = modules[row][col]
                    run = 1
                }
            }
            if (run >= 5) score += 3 + (run - 5)
        }
        for (col in 0 until size) {
            var run = 1
            var prev = modules[0][col]
            for (row in 1 until size) {
                if (modules[row][col] == prev) run++ else {
                    if (run >= 5) score += 3 + (run - 5)
                    prev = modules[row][col]
                    run = 1
                }
            }
            if (run >= 5) score += 3 + (run - 5)
        }
        // Rule 2: 2x2 blocks of the same colour.
        for (row in 0 until size - 1) {
            for (col in 0 until size - 1) {
                val v = modules[row][col]
                if (v == modules[row][col + 1] && v == modules[row + 1][col] && v == modules[row + 1][col + 1]) score += 3
            }
        }
        // Rule 3: finder-like patterns 10111010000 or 00001011101.
        fun hasPattern(line: BooleanArray, at: Int): Boolean {
            val dark = booleanArrayOf(true, false, true, true, true, false, true, false, false, false, false)
            val light = booleanArrayOf(false, false, false, false, true, false, true, true, true, false, true)
            val matchesDark = (0..10).all { line[at + it] == dark[it] }
            val matchesLight = (0..10).all { line[at + it] == light[it] }
            return matchesDark || matchesLight
        }
        for (row in 0 until size) {
            for (col in 0..size - 11) if (hasPattern(modules[row], col)) score += 40
        }
        for (col in 0 until size) {
            val line = BooleanArray(size) { modules[it][col] }
            for (row in 0..size - 11) if (hasPattern(line, row)) score += 40
        }
        // Rule 4: proportion of dark modules.
        var dark = 0
        for (row in modules) for (v in row) if (v) dark++
        val percent = dark * 100 / (size * size)
        val low = percent - 50
        val deviation = if (low < 0) -low else low
        score += (deviation / 5) * 10
        return score
    }
}
