package com.jrb.divishare.utils

const val PERSON_NAME_MAX_LENGTH = 128
const val GROUP_NAME_MAX_LENGTH = 128

// Hebrew, Arabic and their forms
private fun Char.isRightToLeft() = this in '\u0590'..'\u08FF' || this in '\uFB1D'..'\uFDFF' || this in '\uFE70'..'\uFEFC'

/** A name to go inside a sentence: one written from right to left would otherwise change places with what is around it. */
fun String.isolated(): String = if (any { it.isRightToLeft() }) "\u2068$this\u2069" else this

/** The first [length] characters, without leaving half an emoji at the end. */
fun String.cutTo(length: Int): String = take(length).let { if (it.length < this.length && it.last().isHighSurrogate()) it.dropLast(1) else it }

// Same rule as the server: in "Name (Previous)" what is in parentheses is always the previous name
fun isValidPersonName(name: String): Boolean =
    name.isNotBlank() && name.length <= PERSON_NAME_MAX_LENGTH && '(' !in name && ')' !in name
