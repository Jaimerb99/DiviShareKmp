package com.jrb.divishare.utils

/** [name] with only what every system admits in the name of a file. An emoji leaves nothing behind. */
fun fileNameOf(name: String): String = name
    .map { if (it.isLetterOrDigit() || it in " -_") it else '-' }
    .joinToString("")
    .replace(Regex("-{2,}"), "-")
    .trim(' ', '-')
    .ifEmpty { "DiviShare" }
