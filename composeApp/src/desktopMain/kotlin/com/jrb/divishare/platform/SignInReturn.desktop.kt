package com.jrb.divishare.platform

import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val WAIT_MS = 10 * 60_000
private const val READ_MS = 5_000

actual fun createSignInReturn(): SignInReturn? = LocalReturn()

actual fun takeSignInReturn(): Pair<String, String>? = null

/** A door of this computer that only this computer can knock on, open while the browser is away. */
private class LocalReturn : SignInReturn {
    private val door = lazy { ServerSocket(0, 5, InetAddress.getByName("127.0.0.1")).apply { soTimeout = WAIT_MS } }

    override val address: String get() = "http://127.0.0.1:${door.value.localPort}/"

    override suspend fun wait(): String? = withContext(Dispatchers.IO) {
        try {
            // The browser also asks for the icon of the page: only the answer counts
            generateSequence { door.value.accept() }.firstNotNullOfOrNull { it.use(::answer) }
        } catch (e: IOException) {
            // Closed, or nobody came
            null
        }
    }

    private fun answer(call: Socket): String? = try {
        call.soTimeout = READ_MS
        val asked = call.getInputStream().bufferedReader().readLine().orEmpty().split(' ').getOrElse(1) { "" }
        val brought = asked.substringAfter("/?", "").takeIf { it.startsWith("code=") || it.startsWith("error=") }
        val text = if (Locale.getDefault().language == "es") "Ya puedes cerrar esta página y volver a DiviShare." else "You can close this page and go back to DiviShare."
        val page = "<!DOCTYPE html><meta charset=utf-8><meta name=viewport content='width=device-width'><title>DiviShare</title><body style='font:20px system-ui;margin:15vh 24px;text-align:center;color:#14211b;background:#f4f7f4'><p>$text</p>".encodeToByteArray()
        call.getOutputStream().apply {
            write("HTTP/1.1 ${if (brought == null) "404 Not Found" else "200 OK"}\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${page.size}\r\nReferrer-Policy: no-referrer\r\nConnection: close\r\n\r\n".encodeToByteArray())
            write(page); flush()
        }
        brought
    } catch (e: IOException) {
        // One that is cut half way is not the end: the browser tries again
        null
    }

    override fun close() { if (door.isInitialized()) door.value.close() }
}
