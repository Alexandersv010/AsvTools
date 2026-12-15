package com.alexandersv010.asvtools.feature.printers

import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Cliente HTTP acotado: solo http local, Content-Length, chunked y errores. */
class PrinterHttpClientTest {

    private fun withServer(
        response: ByteArray,
        block: (port: Int) -> Unit,
    ) {
        val server = ServerSocket(0)
        server.soTimeout = 3000
        val ready = CountDownLatch(1)
        val worker = thread(start = true) {
            ready.countDown()
            try {
                server.accept().use { socket ->
                    socket.soTimeout = 3000
                    val input = socket.getInputStream()
                    val head = StringBuilder()
                    while (!head.endsWith("\r\n\r\n")) {
                        val value = input.read()
                        if (value == -1) break
                        head.append(value.toChar())
                    }
                    val length = Regex("(?i)content-length:\\s*(\\d+)")
                        .find(head.toString())
                        ?.groupValues
                        ?.getOrNull(1)
                        ?.toIntOrNull()
                    if (length != null && length > 0) {
                        var left = length
                        while (left > 0) {
                            val skipped = input.skip(left.toLong())
                            if (skipped <= 0) break
                            left -= skipped.toInt()
                        }
                    }
                    socket.getOutputStream().apply {
                        write(response)
                        flush()
                    }
                }
            } catch (_: Exception) {
                // El servidor de prueba puede cerrarse antes de que llegue la petición.
            }
        }
        ready.await(1, TimeUnit.SECONDS)
        try {
            block(server.localPort)
        } finally {
            runCatching { server.close() }
            worker.join(1500)
        }
    }

    @Test
    fun `get local devuelve estado cabeceras y cuerpo`() {
        val body = """{"state":"Operational"}"""
        val bytes = body.toByteArray(Charsets.UTF_8)
        val response = (
            "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/json\r\n" +
                "Content-Length: ${bytes.size}\r\n" +
                "Connection: close\r\n\r\n" + body
            ).toByteArray(Charsets.UTF_8)

        withServer(response) { port ->
            val result = PrinterHttpClient().execute("http://127.0.0.1:$port/api/job")

            assertEquals(200, result.status)
            assertEquals("application/json", result.contentType)
            assertEquals(body, result.body.toString(Charsets.UTF_8))
        }
    }

    @Test
    fun `una respuesta chunked se une entera`() {
        val response = (
            "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/json\r\n" +
                "Transfer-Encoding: chunked\r\n\r\n" +
                "4\r\n{\"a\"\r\n" +
                "6\r\n:true}\r\n" +
                "0\r\n\r\n"
            ).toByteArray(Charsets.UTF_8)

        withServer(response) { port ->
            val result = PrinterHttpClient().execute("http://127.0.0.1:$port/api/job")

            assertEquals(200, result.status)
            assertEquals("""{"a":true}""", result.body.toString(Charsets.UTF_8))
        }
    }

    @Test
    fun `el estado de error se conserva para que el cliente lo traduzca`() {
        val response = "HTTP/1.1 401 Unauthorized\r\nContent-Length: 0\r\n\r\n"
            .toByteArray(Charsets.UTF_8)

        withServer(response) { port ->
            val result = PrinterHttpClient().execute("http://127.0.0.1:$port/api/job")

            assertEquals(401, result.status)
        }
    }

    @Test
    fun `http a un host publico se bloquea sin abrir el socket`() {
        for (url in listOf("http://example.com/api/job", "http://8.8.8.8/", "http://172.32.0.1/")) {
            try {
                PrinterHttpClient().execute(url)
                fail("No debería permitir $url")
            } catch (e: PrinterHttpException) {
                assertEquals(PrinterFailure.INSECURE_HTTP, e.failure)
            }
        }
    }

    @Test
    fun `un puerto cerrado da un error de conexion claro`() {
        val port = ServerSocket(0).use { it.localPort }
        try {
            PrinterHttpClient().execute(
                url = "http://127.0.0.1:$port/",
                connectTimeoutMs = 500,
                readTimeoutMs = 500,
            )
            fail("El puerto está cerrado")
        } catch (e: PrinterHttpException) {
            assertTrue(
                e.failure == PrinterFailure.UNREACHABLE || e.failure == PrinterFailure.TIMEOUT,
            )
        }
    }

    @Test
    fun `el cuerpo mas grande que el tope se rechaza`() {
        val response = (
            "HTTP/1.1 200 OK\r\n" +
                "Content-Length: 100\r\n\r\n" +
                "x".repeat(100)
            ).toByteArray(Charsets.UTF_8)

        withServer(response) { port ->
            try {
                PrinterHttpClient().execute(
                    url = "http://127.0.0.1:$port/",
                    maxBodyBytes = 16,
                )
                fail("El cuerpo supera el tope")
            } catch (e: PrinterHttpException) {
                assertEquals(PrinterFailure.INVALID_RESPONSE, e.failure)
            }
        }
    }

    @Test
    fun `una respuesta que no es http se rechaza`() {
        val response = "esto no es http\r\n\r\n".toByteArray(Charsets.UTF_8)

        withServer(response) { port ->
            try {
                PrinterHttpClient().execute("http://127.0.0.1:$port/")
                fail("La respuesta no es HTTP")
            } catch (e: PrinterHttpException) {
                assertEquals(PrinterFailure.INVALID_RESPONSE, e.failure)
            }
        }
    }

    @Test
    fun `el lector chunked tambien lee en bloque`() {
        val payload = "hola mundo"
        val input = "6\r\nhola m\r\n4\r\nundo\r\n0\r\n\r\n".byteInputStream()
        val chunked = PrinterHttpClient.ChunkedInputStream(input)
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(4)
        while (true) {
            val read = chunked.read(buffer, 0, buffer.size)
            if (read == -1) break
            out.write(buffer, 0, read)
        }
        assertEquals(payload, out.toString("UTF-8"))
    }
}
