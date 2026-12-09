package com.jrb.divishare.utils

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ValidationTest {

    @Test
    fun aStrongPasswordMeetsEveryRule() {
        assertTrue(isStrongPassword("Abcdef1!"))
    }

    @Test
    fun eachMissingRuleMakesThePasswordWeak() {
        assertFalse(isStrongPassword("abcdef1!"))
        assertFalse(isStrongPassword("ABCDEF1!"))
        assertFalse(isStrongPassword("Abcdefg!"))
        assertFalse(isStrongPassword("Abcdefg1"))
        assertFalse(isStrongPassword("Ab1!"))
    }

    @Test
    fun thePasswordCannotPassTheByteLimitOfTheHash() {
        assertTrue(isStrongPassword("Aa1!" + "x".repeat(68)))
        assertFalse(isStrongPassword("Aa1!" + "x".repeat(69)))
    }

    @Test
    fun aNameCannotHaveParenthesesOrBeBlank() {
        assertTrue(isValidPersonName("Ana"))
        assertFalse(isValidPersonName("Ana (Old)"))
        assertFalse(isValidPersonName(""))
        assertFalse(isValidPersonName("   "))
        assertTrue(isValidPersonName("a".repeat(PERSON_NAME_MAX_LENGTH)))
        assertFalse(isValidPersonName("a".repeat(PERSON_NAME_MAX_LENGTH + 1)))
    }

    @Test
    fun anEmailNeedsLocalPartAtAndDomain() {
        assertTrue(isValidEmail("user@example.com"))
        assertTrue(isValidEmail("user.name@example.com"))
        assertFalse(isValidEmail("user@example"))
        assertFalse(isValidEmail("@example.com"))
        assertFalse(isValidEmail("user example@x.com"))
    }
}
