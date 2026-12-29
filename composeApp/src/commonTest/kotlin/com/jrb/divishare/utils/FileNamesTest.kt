package com.jrb.divishare.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class FileNamesTest {
    @Test
    fun `emojis leave nothing at the ends`() = assertEquals("Viaje a Oporto", fileNameOf("Viaje a Oporto \u2708\uFE0F"))

    @Test
    fun `what a system does not admit becomes a dash`() = assertEquals("Piso 3-B - luz", fileNameOf("Piso 3/B - luz?"))

    @Test
    fun `a name with nothing left gets the one of the app`() = assertEquals("DiviShare", fileNameOf("\uD83C\uDF89\uD83C\uDF89"))
}
