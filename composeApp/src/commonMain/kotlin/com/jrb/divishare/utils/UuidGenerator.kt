package com.jrb.divishare.utils
import kotlin.uuid.Uuid

fun generateUuid(): String = Uuid.random().toString()
