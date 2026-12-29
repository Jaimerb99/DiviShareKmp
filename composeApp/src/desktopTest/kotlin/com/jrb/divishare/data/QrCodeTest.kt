package com.jrb.divishare.data

import com.jrb.divishare.utils.QrCode
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class QrCodeTest {
    @Test
    fun itGrowsWithTheTextUpToItsLimit() {
        assertEquals(21, assertNotNull(QrCode.of("DiviShare")).size)
        assertEquals(41, assertNotNull(QrCode.of("a".repeat(106))).size)
        assertNull(QrCode.of("a".repeat(107)))
        // To read them with a real reader: QR_FOLDER=/some/folder
        System.getenv("QR_FOLDER")?.let { folder ->
            (1..106).forEach { n ->
                val code = QrCode.of(text(n))!!
                File(folder, "$n.txt").writeText((0 until code.size).joinToString("\n") { y -> (0 until code.size).joinToString("") { x -> if (code[x, y]) "1" else "0" } })
            }
        }
    }

    private fun text(n: Int) = "https://divishare.duckdns.org/i/ABCD2345?ñ=€&".repeat(3).encodeToByteArray().let { bytes -> String(CharArray(n) { (33 + (bytes[it % bytes.size].toInt() and 0x3F) + it) .toChar() }.map { c -> if (c.code in 33..126) c else 'x' }.toCharArray()) }
}
