package com.jrb.divishare.utils

const val PERSON_NAME_MAX_LENGTH = 128
const val GROUP_NAME_MAX_LENGTH = 128

// Same rule as the server: in "Name (Previous)" what is in parentheses is always the previous name
fun isValidPersonName(name: String): Boolean =
    name.isNotBlank() && name.length <= PERSON_NAME_MAX_LENGTH && '(' !in name && ')' !in name
