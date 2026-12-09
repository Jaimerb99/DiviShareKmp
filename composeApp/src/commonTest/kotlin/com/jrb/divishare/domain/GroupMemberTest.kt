package com.jrb.divishare.domain

import com.jrb.divishare.domain.model.GroupMember
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GroupMemberTest {

    private fun named(name: String, userId: String? = "u") = GroupMember(id = "m", groupId = GROUP_ID, userId = userId, name = name)

    @Test
    fun aPlainNameHasNoPreviousName() {
        val member = named("Ana")

        assertEquals("Ana", member.displayName)
        assertNull(member.previousName)
    }

    @Test
    fun whatIsInParenthesesIsThePreviousName() {
        val member = named("Ana (Guest)")

        assertEquals("Ana", member.displayName)
        assertEquals("Guest", member.previousName)
    }

    @Test
    fun emptyParenthesesAreNotAPreviousName() {
        val member = named("Ana ()")

        assertEquals("Ana", member.displayName)
        assertNull(member.previousName)
    }

    @Test
    fun aMemberWithoutAccountIsAGhostAndKeepsItsOwnColorKey() {
        val ghost = named("Guest", userId = null)

        assertTrue(ghost.isGhost)
        assertEquals("m", ghost.avatarKey)
        assertFalse(named("Ana").isGhost)
        assertEquals("u", named("Ana").avatarKey)
    }
}
