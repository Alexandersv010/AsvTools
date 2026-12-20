package com.alexandersv010.asvtools.feature.networktools.cameras

import com.alexandersv010.asvtools.feature.networktools.discovery.DnsRecord
import com.alexandersv010.asvtools.feature.networktools.discovery.DnsRecordData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraParsersTest {

    @Test
    fun `lee la respuesta de WS-Discovery con scopes y xaddrs`() {
        val xml = """
            <s:Envelope xmlns:s="http://www.w3.org/2003/05/soap-envelope">
              <s:Body>
                <d:ProbeMatches xmlns:d="http://schemas.xmlsoap.org/ws/2005/04/discovery">
                  <d:ProbeMatch>
                    <a:EndpointReference xmlns:a="http://schemas.xmlsoap.org/ws/2004/08/addressing">
                      <a:Address>urn:uuid:1234-abcd</a:Address>
                    </a:EndpointReference>
                    <d:Types>dn:NetworkVideoTransmitter tds:Device</d:Types>
                    <d:Scopes>onvif://www.onvif.org/type/video_encoder onvif://www.onvif.org/name/Camara%20Patio onvif://www.onvif.org/manufacturer/Hikvision onvif://www.onvif.org/hardware/DS-2CD</d:Scopes>
                    <d:XAddrs>http://192.168.1.64/onvif/device_service</d:XAddrs>
                    <d:MetadataVersion>10</d:MetadataVersion>
                  </d:ProbeMatch>
                </d:ProbeMatches>
              </s:Body>
            </s:Envelope>
        """.trimIndent()

        val device = CameraParsers.parseWsDiscoveryResponse(xml)

        assertNotNull(device)
        assertEquals("urn:uuid:1234-abcd", device?.uuid)
        assertEquals(listOf("http://192.168.1.64/onvif/device_service"), device?.xaddrs)
        assertTrue(device?.types.orEmpty().contains("dn:NetworkVideoTransmitter"))
        assertEquals("Camara Patio", device?.name)
        assertEquals("Hikvision", device?.manufacturer)
        assertEquals("DS-2CD", device?.hardware)
    }

    @Test
    fun `una respuesta ws-discovery sin datos utiles se ignora`() {
        assertNull(CameraParsers.parseWsDiscoveryResponse("<nada/>"))
    }

    @Test
    fun `lee los datos de dispositivo ONVIF`() {
        val xml = """
            <tds:GetDeviceInformationResponse xmlns:tds="http://www.onvif.org/ver10/device/wsdl">
              <tds:Manufacturer>Dahua</tds:Manufacturer>
              <tds:Model>IPC-HDW</tds:Model>
              <tds:FirmwareVersion>2.8.1</tds:FirmwareVersion>
              <tds:SerialNumber>ABC123</tds:SerialNumber>
              <tds:HardwareId>1.0</tds:HardwareId>
            </tds:GetDeviceInformationResponse>
        """.trimIndent()

        val info = CameraParsers.parseOnvifDeviceInfo(xml)

        assertEquals("Dahua", info?.manufacturer)
        assertEquals("IPC-HDW", info?.model)
        assertEquals("2.8.1", info?.firmware)
        assertEquals("ABC123", info?.serialNumber)
        assertNull(CameraParsers.parseOnvifDeviceInfo("<vacio/>"))
    }

    @Test
    fun `lee un OPTIONS de RTSP con 401 y realm`() {
        val response = "RTSP/1.0 401 Unauthorized\r\n" +
            "CSeq: 1\r\n" +
            "Server: Hikvision RTSP Server\r\n" +
            "Public: OPTIONS, DESCRIBE, SETUP, PLAY\r\n" +
            "WWW-Authenticate: Digest realm=\"IP Camera\", nonce=\"abc\"\r\n" +
            "\r\n"

        val parsed = CameraParsers.parseRtspResponse(response)

        assertEquals(401, parsed?.statusCode)
        assertEquals("Hikvision RTSP Server", parsed?.server)
        assertEquals("OPTIONS, DESCRIBE, SETUP, PLAY", parsed?.publicMethods)
        assertEquals("IP Camera", parsed?.realm)
        assertEquals("Hikvision", CameraParsers.vendorFromServer(parsed?.server))
    }

    @Test
    fun `un texto que no es RTSP no se interpreta`() {
        assertNull(CameraParsers.parseRtspResponse("HTTP/1.1 200 OK\r\n\r\n"))
        assertNull(CameraParsers.parseRtspResponse(""))
    }

    @Test
    fun `propone URLs RTSP por fabricante y siempre incluye la raiz`() {
        val hikvision = CameraParsers.rtspUrlCandidates("192.168.1.64", 554, "Hikvision", "DS-2CD")
        assertTrue(hikvision.contains("rtsp://192.168.1.64:554/Streaming/Channels/101"))
        assertTrue(hikvision.contains("rtsp://192.168.1.64:554/"))

        val unknown = CameraParsers.rtspUrlCandidates("192.168.1.90", 8554, null, null)
        assertEquals(listOf("rtsp://192.168.1.90:8554/"), unknown)

        val axis = CameraParsers.rtspUrlCandidates("10.0.0.5", 554, "Axis", null)
        assertTrue(axis.contains("rtsp://10.0.0.5:554/axis-media/media.amp"))
    }

    @Test
    fun `lee cabeceras HTTP 200 y rechaza otros estados`() {
        val headers = CameraParsers.parseOkHeaders(
            "HTTP/1.1 200 OK\r\nServer: Test\r\nContent-Length: 10\r\n\r\nhola",
        )
        assertEquals("Test", headers?.get("server"))
        assertNull(CameraParsers.parseOkHeaders("HTTP/1.1 404 Not Found\r\n\r\n"))
    }

    @Test
    fun `junta PTR SRV TXT y A de rtsp y onvif`() {
        val records = listOf(
            DnsRecord(
                name = "_rtsp._tcp.local",
                type = 12,
                data = DnsRecordData.Ptr("Camara Salon._rtsp._tcp.local"),
            ),
            DnsRecord(
                name = "Camara Salon._rtsp._tcp.local",
                type = 33,
                data = DnsRecordData.Srv(0, 0, 554, "cam.local"),
            ),
            DnsRecord(
                name = "Camara Salon._rtsp._tcp.local",
                type = 16,
                data = DnsRecordData.Txt(mapOf("model" to "IPC")),
            ),
            DnsRecord(
                name = "cam.local",
                type = 1,
                data = DnsRecordData.A("192.168.1.50"),
            ),
            DnsRecord(
                name = "_onvif._tcp.local",
                type = 12,
                data = DnsRecordData.Ptr("NVR._onvif._tcp.local"),
            ),
            DnsRecord(
                name = "NVR._onvif._tcp.local",
                type = 33,
                data = DnsRecordData.Srv(0, 0, 8080, "nvr.local"),
            ),
            DnsRecord(
                name = "nvr.local",
                type = 1,
                data = DnsRecordData.A("192.168.1.60"),
            ),
        )

        val services = CameraParsers.extractMdnsServices(records)

        assertEquals(2, services.size)
        val rtsp = services.first { it.serviceType == "_rtsp._tcp.local" }
        assertEquals("Camara Salon", rtsp.instanceName)
        assertEquals(554, rtsp.port)
        assertEquals("192.168.1.50", rtsp.ipv4)
        assertEquals("IPC", rtsp.txt["model"])
        val onvif = services.first { it.serviceType == "_onvif._tcp.local" }
        assertEquals("NVR", onvif.instanceName)
        assertEquals(8080, onvif.port)
        assertEquals("192.168.1.60", onvif.ipv4)
    }

    @Test
    fun `valida IPv4`() {
        assertTrue(CameraParsers.isIpv4("192.168.1.20"))
        assertFalse(CameraParsers.isIpv4("camara.local"))
        assertFalse(CameraParsers.isIpv4("999.1.1.1"))
    }
}
