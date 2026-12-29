package com.jrb.divishare.utils

import com.jrb.divishare.platform.AppLink
import com.jrb.divishare.platform.linkOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppLinksTest {
    private val group = "0f8fad5b-d9cb-469f-a165-70867728950e"

    @Test
    fun everyWayOfInvitingIsUnderstood() {
        listOf("divishare://join/ABCD2345", "?join=abcd2345", "https://divishare.duckdns.org/i/ABCD2345", "Únete: https://divishare.duckdns.org/i/ABCD2345 ¡vamos!")
            .forEach { assertEquals(AppLink.Join("ABCD2345"), linkOf(it), it) }
        assertEquals(AppLink.OpenGroup(group), linkOf("?group=$group"))
        assertEquals(AppLink.OpenGroup(group), linkOf("divishare://group/$group"))
    }

    @Test
    fun theRestIsLeftAlone() {
        listOf("", "ABCD2345", "divishare://google?code=ABCD2345", "divishare://join/ABCD23456", "?group=1", "divishare://join/ABC<2345").forEach { assertNull(linkOf(it), it) }
    }
}
