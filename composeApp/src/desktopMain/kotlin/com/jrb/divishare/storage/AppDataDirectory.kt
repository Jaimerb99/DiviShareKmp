package com.jrb.divishare.storage

import java.io.File

private const val APP_DIRECTORY = "DiviShare"
private const val LINUX_APP_DIRECTORY = "divishare"

/** Where the app keeps its data on this computer: the folder the system reserves for it, which is not cleaned up. */
object AppDataDirectory {

    val directory: File by lazy {
        val home = System.getProperty("user.home")
        val os = System.getProperty("os.name").orEmpty().lowercase()
        val base = when {
            os.startsWith("windows") -> System.getenv("APPDATA")?.let(::File) ?: File(home, "AppData/Roaming")
            os.startsWith("mac") -> File(home, "Library/Application Support")
            else -> System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }?.let(::File) ?: File(home, ".local/share")
        }
        File(base, if (os.startsWith("windows") || os.startsWith("mac")) APP_DIRECTORY else LINUX_APP_DIRECTORY)
            .also { it.mkdirs() }
    }

    /** The file inside the app folder; one left at [previous] by an earlier version is moved there the first time. */
    fun file(name: String, previous: File? = null): File {
        val target = File(directory, name)
        if (!target.exists() && previous != null && previous.exists()) previous.copyTo(target)
        return target
    }
}
