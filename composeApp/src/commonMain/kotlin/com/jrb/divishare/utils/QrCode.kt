package com.jrb.divishare.utils

import kotlin.math.abs

/**
 * A QR code, with nothing but Kotlin: up to 106 characters, more than enough for an invitation link. It follows ISO 18004
 * with bytes, level M (it can still be read with 15 % of it dirty) and the versions 1 to 6. True is a dark square.
 */
class QrCode private constructor(val size: Int, private val dark: Array<BooleanArray>) {
    operator fun get(x: Int, y: Int): Boolean = dark[y][x]

    companion object {
        private const val MAX_VERSION = 6
        // Of each version, from 1: codewords of correction per block, and how many blocks
        private val correctionPerBlock = intArrayOf(10, 16, 26, 18, 24, 16)
        private val blocks = intArrayOf(1, 1, 1, 2, 2, 4)
        private val totalCodewords = intArrayOf(26, 44, 70, 100, 134, 172)

        /** Null when the text does not fit. */
        fun of(text: String): QrCode? {
            val bytes = text.encodeToByteArray()
            val version = (1..MAX_VERSION).firstOrNull { bytes.size + 2 <= dataCodewords(it) } ?: return null
            return Drawing(version, withCorrection(dataOf(bytes, dataCodewords(version)), version)).finish()
        }

        private fun dataCodewords(version: Int) = totalCodewords[version - 1] - correctionPerBlock[version - 1] * blocks[version - 1]

        // 0100 (bytes), how many, the bytes, and filling up to the end
        private fun dataOf(bytes: ByteArray, capacity: Int): IntArray {
            val bits = mutableListOf<Boolean>()
            fun add(value: Int, length: Int) { for (i in length - 1 downTo 0) bits += (value shr i) and 1 == 1 }
            add(0b0100, 4)
            add(bytes.size, 8)
            bytes.forEach { add(it.toInt() and 0xFF, 8) }
            repeat(minOf(4, capacity * 8 - bits.size)) { bits += false }
            while (bits.size % 8 != 0) bits += false
            val words = bits.chunked(8).map { byte -> byte.fold(0) { value, bit -> value * 2 + if (bit) 1 else 0 } }
            return IntArray(capacity) { i -> words.getOrNull(i) ?: if ((i - words.size) % 2 == 0) 0xEC else 0x11 }
        }

        private fun withCorrection(data: IntArray, version: Int): IntArray {
            val count = blocks[version - 1]
            val length = correctionPerBlock[version - 1]
            val generator = generatorOf(length)
            // In these versions all the blocks are the same size
            val parts = data.toList().chunked(data.size / count)
            val corrections = parts.map { remainder(it, generator) }
            val mixed = parts.first().indices.flatMap { i -> parts.map { it[i] } } + (0 until length).flatMap { i -> corrections.map { it[i] } }
            return mixed.toIntArray()
        }

        private fun generatorOf(degree: Int): IntArray {
            var result = IntArray(degree).also { it[degree - 1] = 1 }
            var root = 1
            repeat(degree) {
                result = IntArray(degree) { i -> multiply(result[i], root) xor (result.getOrNull(i + 1) ?: 0) }
                root = multiply(root, 2)
            }
            return result
        }

        private fun remainder(data: List<Int>, generator: IntArray): IntArray {
            var result = IntArray(generator.size)
            data.forEach { word ->
                val factor = word xor result[0]
                result = IntArray(generator.size) { i -> (result.getOrNull(i + 1) ?: 0) xor multiply(generator[i], factor) }
            }
            return result
        }

        // In the field GF(2^8) with x^8 + x^4 + x^3 + x^2 + 1
        private fun multiply(a: Int, b: Int): Int {
            var result = 0
            for (i in 7 downTo 0) {
                result = (result shl 1) xor ((result ushr 7) * 0x11D)
                result = result xor (((b ushr i) and 1) * a)
            }
            return result
        }
    }

    private class Drawing(private val version: Int, private val codewords: IntArray) {
        private val size = version * 4 + 17
        private val dark = Array(size) { BooleanArray(size) }
        private val fixed = Array(size) { BooleanArray(size) }

        private fun set(x: Int, y: Int, isDark: Boolean) {
            dark[y][x] = isDark
            fixed[y][x] = true
        }

        fun finish(): QrCode {
            for (i in 0 until size) {
                set(6, i, i % 2 == 0)
                set(i, 6, i % 2 == 0)
            }
            finder(3, 3)
            finder(size - 4, 3)
            finder(3, size - 4)
            if (version > 1) alignment(size - 7, size - 7)
            format(0)
            placeCodewords()

            // The pattern that leaves the picture most even is the easiest to read
            val best = (0..7).minBy { mask -> applied(mask) { penalty() } }
            mask(best)
            format(best)
            return QrCode(size, dark)
        }

        private fun <T> applied(mask: Int, measure: () -> T): T {
            mask(mask)
            format(mask)
            return measure().also { mask(mask) }
        }

        private fun finder(cx: Int, cy: Int) {
            for (dy in -4..4) for (dx in -4..4) {
                val distance = maxOf(abs(dx), abs(dy))
                if (cx + dx in 0 until size && cy + dy in 0 until size) set(cx + dx, cy + dy, distance != 2 && distance != 4)
            }
        }

        private fun alignment(cx: Int, cy: Int) {
            for (dy in -2..2) for (dx in -2..2) set(cx + dx, cy + dy, maxOf(abs(dx), abs(dy)) != 1)
        }

        private fun format(mask: Int) {
            // Level M is 00
            var rest = mask
            repeat(10) { rest = (rest shl 1) xor ((rest ushr 9) * 0x537) }
            val bits = ((mask shl 10) or rest) xor 0x5412
            fun bit(i: Int) = (bits ushr i) and 1 == 1
            for (i in 0..5) set(8, i, bit(i))
            set(8, 7, bit(6))
            set(8, 8, bit(7))
            set(7, 8, bit(8))
            for (i in 9..14) set(14 - i, 8, bit(i))
            for (i in 0..7) set(size - 1 - i, 8, bit(i))
            for (i in 8..14) set(8, size - 15 + i, bit(i))
            set(8, size - 8, true)
        }

        // In columns of two, from the right, going up and down by turns
        private fun placeCodewords() {
            var next = 0
            var right = size - 1
            while (right >= 1) {
                if (right == 6) right = 5
                val goesUp = ((right + 1) and 2) == 0
                for (step in 0 until size) for (j in 0..1) {
                    val x = right - j
                    val y = if (goesUp) size - 1 - step else step
                    if (!fixed[y][x] && next < codewords.size * 8) {
                        dark[y][x] = (codewords[next ushr 3] ushr (7 - (next and 7))) and 1 == 1
                        next++
                    }
                }
                right -= 2
            }
        }

        private fun mask(mask: Int) {
            for (y in 0 until size) for (x in 0 until size) {
                val flip = when (mask) {
                    0 -> (x + y) % 2 == 0
                    1 -> y % 2 == 0
                    2 -> x % 3 == 0
                    3 -> (x + y) % 3 == 0
                    4 -> (x / 3 + y / 2) % 2 == 0
                    5 -> x * y % 2 + x * y % 3 == 0
                    6 -> (x * y % 2 + x * y % 3) % 2 == 0
                    else -> ((x + y) % 2 + x * y % 3) % 2 == 0
                }
                if (flip && !fixed[y][x]) dark[y][x] = !dark[y][x]
            }
        }

        private fun penalty(): Int {
            var result = 0
            val lines = (0 until size).map { y -> BooleanArray(size) { dark[y][it] } } + (0 until size).map { x -> BooleanArray(size) { dark[it][x] } }
            lines.forEach { line ->
                var run = 1
                for (i in 1..size) {
                    if (i < size && line[i] == line[i - 1]) run++ else {
                        if (run >= 5) result += run - 2
                        run = 1
                    }
                }
                for (i in 0..size - FinderLike.size) {
                    if (FinderLike.indices.all { line[i + it] == FinderLike[it] } || FinderLike.indices.all { line[i + it] == FinderLike[FinderLike.size - 1 - it] }) result += 40
                }
            }
            for (y in 0 until size - 1) for (x in 0 until size - 1) {
                if (dark[y][x] == dark[y][x + 1] && dark[y][x] == dark[y + 1][x] && dark[y][x] == dark[y + 1][x + 1]) result += 3
            }
            val darkPercent = dark.sumOf { row -> row.count { it } } * 100 / (size * size)
            return result + abs(darkPercent - 50) / 5 * 10
        }

        private companion object {
            val FinderLike = "10111010000".map { it == '1' }.toBooleanArray()
        }
    }
}
