package com.jrb.divishare.domain.model

enum class Gender { MALE, FEMALE, OTHER, PREFER_NOT_TO_SAY }

data class Profile(
    val id: String,
    val name: String,
    val email: String? = null,
    val phone: String? = null,
    val avatarUrl: String? = null,
    // ISO yyyy-MM-dd
    val birthDate: String? = null,
    val gender: Gender? = null,
    val isActive: Boolean = true
)

// Replaces the editable profile data: a null field clears the stored value. The email is not editable.
data class ProfileChanges(
    val name: String,
    val phone: String?,
    val birthDate: String?,
    val gender: Gender?
)
