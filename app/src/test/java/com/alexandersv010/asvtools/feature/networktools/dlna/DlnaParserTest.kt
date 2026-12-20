package com.alexandersv010.asvtools.feature.networktools.dlna

import com.alexandersv010.asvtools.core.net.LocalHttpClient
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DlnaParserTest {

    @Test
    fun `lee una respuesta SSDP con LOCATION`() {
        val text = "HTTP/1.1 200 OK\r\n" +
            "CACHE-CONTROL: max-age=1800\r\n" +
            "ST: urn:schemas-upnp-org:device:MediaRenderer:1\r\n" +
            "USN: uuid:abc::urn:schemas-upnp-org:device:MediaRenderer:1\r\n" +
            "LOCATION: http://192.168.1.20:8080/desc.xml\r\n" +
            "SERVER: Linux UPnP/1.0 Test/1.0\r\n" +
            "\r\n"

        val parsed = DlnaParser.parseSsdpResponse(text, "192.168.1.20")

        assertNotNull(parsed)
        assertEquals("urn:schemas-upnp-org:device:MediaRenderer:1", parsed?.st)
        assertEquals("uuid:abc::urn:schemas-upnp-org:device:MediaRenderer:1", parsed?.usn)
        assertEquals("http://192.168.1.20:8080/desc.xml", parsed?.location)
        assertEquals("Linux UPnP/1.0 Test/1.0", parsed?.server)
        assertEquals("192.168.1.20", parsed?.fromIp)
    }

    @Test
    fun `ignora respuestas SSDP sin estado 200 o sin LOCATION`() {
        assertNull(DlnaParser.parseSsdpResponse("HTTP/1.1 404 Not Found\r\nLOCATION: http://192.168.1.2/x\r\n\r\n"))
        assertNull(DlnaParser.parseSsdpResponse("HTTP/1.1 200 OK\r\nST: upnp:rootdevice\r\n\r\n"))
    }

    @Test
    fun `lee la descripcion UPnP y resuelve el controlURL relativo`() {
        val xml = """
            <?xml version="1.0"?>
            <root xmlns="urn:schemas-upnp-org:device-1-0">
              <device>
                <deviceType>urn:schemas-upnp-org:device:MediaRenderer:1</deviceType>
                <friendlyName>Salom TV</friendlyName>
                <manufacturer>Samsung</manufacturer>
                <modelName>Smart TV</modelName>
                <UDN>uuid:renderer-1</UDN>
                <serviceList>
                  <service>
                    <serviceType>urn:schemas-upnp-org:service:AVTransport:1</serviceType>
                    <serviceId>urn:upnp-org:serviceId:AVTransport</serviceId>
                    <controlURL>/upnp/control/AVTransport1</controlURL>
                  </service>
                  <service>
                    <serviceType>urn:schemas-upnp-org:service:RenderingControl:1</serviceType>
                    <controlURL>control/rc.xml</controlURL>
                  </service>
                </serviceList>
              </device>
            </root>
        """.trimIndent()

        val description = DlnaParser.parseDeviceDescription(xml, "http://192.168.1.20:8080/desc.xml")

        assertEquals("Salom TV", description?.friendlyName)
        assertEquals("Samsung", description?.manufacturer)
        assertEquals("Smart TV", description?.modelName)
        assertEquals("uuid:renderer-1", description?.udn)
        assertEquals(2, description?.services?.size)
        assertEquals(
            "http://192.168.1.20:8080/upnp/control/AVTransport1",
            description?.services?.firstOrNull()?.controlUrl,
        )
        assertEquals(
            "http://192.168.1.20:8080/control/rc.xml",
            description?.services?.getOrNull(1)?.controlUrl,
        )
    }

    @Test
    fun `una descripcion vacia no inventa datos`() {
        assertNull(DlnaParser.parseDeviceDescription("<root/>", "http://192.168.1.2/desc.xml"))
    }

    @Test
    fun `resuelve URLs relativas y absolutas`() {
        assertEquals(
            "http://192.168.1.20:8080/a/b.xml",
            DlnaParser.resolveUrl("http://192.168.1.20:8080/desc.xml", "a/b.xml"),
        )
        assertEquals(
            "http://192.168.1.20:8080/x",
            DlnaParser.resolveUrl("http://192.168.1.20:8080/desc.xml", "/x"),
        )
        assertEquals(
            "http://192.168.1.30:9000/c",
            DlnaParser.resolveUrl("http://192.168.1.20:8080/desc.xml", "http://192.168.1.30:9000/c"),
        )
    }

    @Test
    fun `clasifica TV altavoz reproductor y servidor`() {
        assertEquals(
            DlnaCategory.TV,
            DlnaParser.classify(
                "urn:schemas-upnp-org:device:MediaRenderer:1",
                "Samsung Smart TV",
                "UE55",
            ),
        )
        assertEquals(
            DlnaCategory.SPEAKER,
            DlnaParser.classify(
                "urn:schemas-upnp-org:device:MediaRenderer:1",
                "Sonos One",
                "S13",
            ),
        )
        assertEquals(
            DlnaCategory.RENDERER,
            DlnaParser.classify(
                "urn:schemas-upnp-org:device:MediaRenderer:1",
                "Sala",
                "X1",
            ),
        )
        assertEquals(
            DlnaCategory.SERVER,
            DlnaParser.classify("urn:schemas-upnp-org:device:MediaServer:1", "NAS", "DS220"),
        )
        assertEquals(DlnaCategory.OTHER, DlnaParser.classify("urn:schemas-upnp-org:device:Printer:1", "Impresora", "X"))
    }

    @Test
    fun `construye SOAP de AVTransport con la URL escapada`() {
        val set = DlnaParser.setAvTransportUriEnvelope("http://192.168.1.5/peli.mp4?a=1&b=2")
        assertTrue(set.contains("SetAVTransportURI"))
        assertTrue(set.contains("<InstanceID>0</InstanceID>"))
        assertTrue(set.contains("http://192.168.1.5/peli.mp4?a=1&amp;b=2"))

        val play = DlnaParser.playEnvelope()
        assertTrue(play.contains("<u:Play"))
        assertTrue(play.contains("<Speed>1</Speed>"))

        val stop = DlnaParser.stopEnvelope()
        assertTrue(stop.contains("<u:Stop"))
        assertTrue(stop.contains("AVTransport:1"))
    }

    @Test
    fun `lee un error SOAP de UPnP`() {
        val xml = "<s:Fault><detail><UPnPError><errorCode>714</errorCode>" +
            "<errorDescription>Illegal MIME-Type</errorDescription></UPnPError></detail></s:Fault>"
        assertEquals("Illegal MIME-Type (714)", DlnaParser.parseSoapError(xml))
        assertNull(DlnaParser.parseSoapError("<ok/>"))
    }

    @Test
    fun `el dispositivo avisa si tiene AVTransport`() {
        val service = DlnaService(
            serviceType = "urn:schemas-upnp-org:service:AVTransport:1",
            controlUrl = "http://192.168.1.20:8080/av",
        )
        val device = DlnaDevice(
            key = "uuid:1",
            ip = "192.168.1.20",
            friendlyName = "TV Salon",
            manufacturer = "LG",
            modelName = "WebOS TV",
            deviceType = "urn:schemas-upnp-org:device:MediaRenderer:1",
            locationUrl = "http://192.168.1.20:8080/desc.xml",
            port = 8080,
            udn = "uuid:1",
            services = listOf(service),
        )
        assertTrue(device.hasAvTransport)
        assertEquals(service.controlUrl, device.avTransportUrl)
        assertEquals(DlnaCategory.TV, device.category)
    }

    @Test
    fun `solo acepta hosts IPv4 privados o locales`() {
        assertTrue(LocalHttpClient.isLocalHost("192.168.1.20"))
        assertTrue(LocalHttpClient.isLocalHost("10.0.0.5"))
        assertTrue(LocalHttpClient.isLocalHost("172.16.5.4"))
        assertTrue(LocalHttpClient.isLocalHost("172.31.255.1"))
        assertTrue(LocalHttpClient.isLocalHost("169.254.1.1"))
        assertFalse(LocalHttpClient.isLocalHost("172.32.0.1"))
        assertFalse(LocalHttpClient.isLocalHost("8.8.8.8"))
        assertFalse(LocalHttpClient.isLocalHost("example.com"))
    }

    @Test
    fun `lee respuestas HTTP locales con contenido normal y troceado`() {
        val plain = "HTTP/1.1 200 OK\r\nContent-Type: text/xml; charset=utf-8\r\nContent-Length: 6\r\n\r\n<root>"
            .toByteArray(StandardCharsets.UTF_8)
        val parsedPlain = LocalHttpClient.parseResponse(plain)
        assertEquals(200, parsedPlain?.status)
        assertEquals("text/xml; charset=utf-8", parsedPlain?.headers?.get("content-type"))
        assertEquals("<root>", parsedPlain?.body)

        val chunked = "HTTP/1.1 200 OK\r\nTransfer-Encoding: chunked\r\n\r\n7\r\n<root/>\r\n0\r\n\r\n"
            .toByteArray(StandardCharsets.UTF_8)
        val parsedChunked = LocalHttpClient.parseResponse(chunked)
        assertEquals("<root/>", parsedChunked?.body)
    }
}
