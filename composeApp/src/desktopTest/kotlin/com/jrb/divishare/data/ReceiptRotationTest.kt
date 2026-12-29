package com.jrb.divishare.data

import com.jrb.divishare.platform.compressImage
import com.jrb.divishare.platform.rotateImage
import java.io.ByteArrayInputStream
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

class ReceiptRotationTest {
    // 60x40, red on the left and blue on the right, and with the mark of a camera that was held on its side: seen well, it is
    // 40x60 with the red on top
    private val photo = Base64.getDecoder().decode("/9j/4AAQSkZJRgABAQAAAQABAAD/4QAiRXhpZgAATU0AKgAAAAgAAQESAAMAAAABAAYAAAAAAAD/2wBDAAIBAQEBAQIBAQECAgICAgQDAgICAgUEBAMEBgUGBgYFBgYGBwkIBgcJBwYGCAsICQoKCgoKBggLDAsKDAkKCgr/2wBDAQICAgICAgUDAwUKBwYHCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgoKCgr/wAARCAAoADwDASIAAhEBAxEB/8QAHwAAAQUBAQEBAQEAAAAAAAAAAAECAwQFBgcICQoL/8QAtRAAAgEDAwIEAwUFBAQAAAF9AQIDAAQRBRIhMUEGE1FhByJxFDKBkaEII0KxwRVS0fAkM2JyggkKFhcYGRolJicoKSo0NTY3ODk6Q0RFRkdISUpTVFVWV1hZWmNkZWZnaGlqc3R1dnd4eXqDhIWGh4iJipKTlJWWl5iZmqKjpKWmp6ipqrKztLW2t7i5usLDxMXGx8jJytLT1NXW19jZ2uHi4+Tl5ufo6erx8vP09fb3+Pn6/8QAHwEAAwEBAQEBAQEBAQAAAAAAAAECAwQFBgcICQoL/8QAtREAAgECBAQDBAcFBAQAAQJ3AAECAxEEBSExBhJBUQdhcRMiMoEIFEKRobHBCSMzUvAVYnLRChYkNOEl8RcYGRomJygpKjU2Nzg5OkNERUZHSElKU1RVVldYWVpjZGVmZ2hpanN0dXZ3eHl6goOEhYaHiImKkpOUlZaXmJmaoqOkpaanqKmqsrO0tba3uLm6wsPExcbHyMnK0tPU1dbX2Nna4uPk5ebn6Onq8vP09fb3+Pn6/9oADAMBAAIRAxEAPwD4vooor+Uz/fwK5D48/wDJKNV/7Yf+j466+uQ+PP8AySjVf+2H/o+Ov1XwJ/5Pfwv/ANjHBf8AqTSPzXxn/wCTPcR/9gGM/wDUeofOVFFFf9KZ/wA/IUUUUAfXlFFFf8q5/wBKAVyHx5/5JRqv/bD/ANHx119ch8ef+SUar/2w/wDR8dfqvgT/AMnv4X/7GOC/9SaR+a+M/wDyZ7iP/sAxn/qPUPnKiiiv+lM/5+QooooA+vKKKK/5Vz/pQCuQ+PP/ACSjVf8Ath/6Pjoor9V8Cf8Ak9/C/wD2McF/6k0j818Z/wDkz3Ef/YBjP/UeofOVFFFf9KZ/z8hRRRQB/9k=")

    private fun ByteArray?.look(): String {
        val image = ImageIO.read(ByteArrayInputStream(this!!))
        fun isRed(x: Int, y: Int) = java.awt.Color(image.getRGB(x, y)).let { it.red > it.blue }
        val (w, h) = image.width to image.height
        val red = listOf("top" to isRed(w / 2, 3), "bottom" to isRed(w / 2, h - 4), "left" to isRed(3, h / 2), "right" to isRed(w - 4, h / 2)).filter { it.second }.map { it.first }
        return "${w}x$h ${if ("top" in red && "bottom" !in red) "top" else if ("bottom" in red && "top" !in red) "bottom" else if ("left" in red && "right" !in red) "left" else "right"}"
    }

    @Test
    fun aPictureTakenOnItsSideIsStoodUp() = assertEquals("40x60 top", compressImage(photo, 1000, 90).look())

    @Test
    fun eachTurnIsAQuarterClockwise() {
        val straight = compressImage(photo, 1000, 90)!!
        assertEquals(listOf("60x40 right", "40x60 bottom", "60x40 left"), (1..3).map { rotateImage(straight, it, 90).look() })
    }
}
