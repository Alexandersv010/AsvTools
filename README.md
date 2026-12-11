# 🧰 AsvTools

**Setenta herramientas de red, imágenes, privacidad, brújula, rutas, mapas, sensores, códigos, NFC, texto, Bluetooth, medición, audio, documentos y diagnóstico en una sola app Android, con un hub que se busca y se ordena a tu gusto. Todo en el dispositivo: sin cuentas, sin servidores propios y sin telemetría.**

![Versión](https://img.shields.io/badge/versi%C3%B3n-1.12.0-blue?style=flat-square)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Room](https://img.shields.io/badge/Room-v22-6DB33F?style=flat-square)
![APK](https://img.shields.io/badge/APK-5%2C7%20MB-lightgrey?style=flat-square)

[⬇️ Descargar la APK](https://github.com/Alexandersv010/AsvTools/releases/latest) · [📝 Registro de cambios](CHANGELOG.md) · [🏷️ Releases](https://github.com/Alexandersv010/AsvTools/releases) · [⚙️ Actions](https://github.com/Alexandersv010/AsvTools/actions/workflows/build-apk.yml)

---

## 📑 Índice

| | Sección | Contenido |
| --- | --- | --- |
| 1 | [Qué es AsvTools](#-qué-es-asvtools) | Resumen y mapa de la app |
| 2 | [Hub, diseño y ajustes](#-hub-diseño-y-ajustes) | Buscador, favoritas, recientes, orden y ajustes |
| 3 | [Descarga e instalación](#-descarga-e-instalación) | APK firmada, requisitos, firma |
| 4 | [Red](#-red) | Analizador de red |
| 5 | [Herramientas de Red](#-herramientas-de-red) | 21 herramientas en cinco grupos |
| 6 | [Bluetooth](#-bluetooth) | Escáner, detector, buscador, GATT, beacon |
| 7 | [Brújula y ruta](#-brújula-y-ruta) | Brújula, rastreador GPS, estadísticas, GPX/CSV |
| 8 | [NFC](#-nfc) | Lector, escritor, emulador Type 4 |
| 9 | [Códigos](#-códigos) | Lector QR/barras y generador |
| 10 | [Imágenes y privacidad](#-imágenes-y-privacidad) | Metadatos, compresión, hashes y 2FA |
| 11 | [Cálculo y medición](#-cálculo-y-medición) | Calculadora, sonómetro y lux |
| 12 | [Audio](#-audio) | Tonos, emergencia y morse |
| 13 | [Batería y sistema](#-batería-y-sistema) | Carga, pantalla, atajos e historial |
| 14 | [Documentos](#-documentos) | Escáner a PDF y biblioteca |
| 15 | [Diagnóstico del dispositivo](#-diagnóstico-del-dispositivo) | Sensores, batería, hardware, audio, benchmark y apps |
| 16 | [Mapas y GPS](#-mapas-y-gps) | Conversor, waypoints y mapa sin conexión |
| 17 | [Sensores](#-sensores) | Burbuja, altímetro, velocímetro y afinador |
| 18 | [Texto y datos](#-texto-y-datos) | Ocho utilidades locales |
| 19 | [Límites reales](#-límites-reales) | Qué se degrada y por qué |
| 20 | [Exportar a CSV y GPX](#-exportar-a-csv-y-gpx) | Historiales y columnas |
| 21 | [Permisos](#-permisos-y-por-qué) | Cada permiso y su motivo |
| 22 | [Seguridad de red](#-seguridad-de-red-sin-tráfico-en-claro) | Solo HTTPS |
| 23 | [Compilar](#-cómo-compilar) | Gradle, SDK, JDK |
| 24 | [Firma y release](#-firma-y-release) | Local y GitHub Actions |
| 25 | [Estructura](#-estructura-de-paquetes) | Paquetes y arquitectura |
| 26 | [Base de datos](#-esquema-de-room-versión-22) | Room v22 |
| 27 | [Versiones](#-versiones) | Historial de la app |

---

## 🧭 Qué es AsvTools

App Android nativa en **Kotlin + Jetpack Compose**, creada por y para **Alexandersv010**. Reúne en un solo hub las herramientas que se usan a diario al tocar redes, etiquetas y dispositivos.

| Área | Herramientas | Desde |
| --- | --- | --- |
| 📶 **Red** | Analizador de red; el resto de la red vive en Herramientas de Red | 1.0.0 |
| 🛠️ **Herramientas de Red** | 21 herramientas: WiFi, velocidad, alertas, datos, IP, whois, DNS, subred, traceroute, WoL, juegos, monitor, operador, cobertura y puertos propios | 1.1.0 |
| 📡 **NFC** | Lector, escritor, emulador Type 4 | 1.2.0 |
| ▦ **Códigos** | Lector QR/barras, generador QR | 1.3.0 |
| 🔤 **Texto y datos** | Base64, hashes, JWT, JSON, contraseñas, UUID, lorem, contador | 1.3.0 |
| 🔵 **Bluetooth** | Escáner BLE, detector de rastreadores, buscador, GATT, beacon | 1.4.0 |
| 🧭 **Brújula y ruta** | Brújula de sensores y rastreador de rutas con GPS | 1.5.0 |
| 🖼️ **Imágenes y privacidad** | Limpiar metadatos, redimensionar y comprimir, comparar por hash, códigos 2FA | 1.6.0 |
| 🧮 **Cálculo y medición** | Calculadora multiuso, sonómetro y medidor de luz | 1.7.0 |
| 🗺️ **Mapas y GPS** | Conversor de coordenadas, waypoints y mapa sin conexión | 1.8.0 |
| 📐 **Sensores** | Nivel de burbuja, altímetro y barómetro, velocímetro HUD y afinador | 1.9.0 |
| 🔊 **Audio** | Generador de tonos, ruido y barrido, silbato/sirena y morse | 1.11.0 |
| 🔋 **Batería y sistema** | Diagnóstico de carga, test de pantalla, atajos/widget e historial global | 1.11.0 |
| 📄 **Documentos** | Escáner de documentos a PDF y biblioteca local | 1.11.0 |
| 🧪 **Diagnóstico del dispositivo** | Sensores, batería real, hardware, altavoz/micrófono, benchmark y apps | 1.11.0 |

**70 herramientas en total**, repartidas así: 21 de red, 5 de Bluetooth, 2 de brújula y ruta,
3 de NFC, 2 de códigos, 4 de imágenes y privacidad, 3 de cálculo y medición, 3 de mapas,
4 de sensores, 8 de texto, 3 de audio, 4 de batería y sistema, 2 de documentos y 6 de
diagnóstico del dispositivo.

**Filosofía del proyecto**

- Todo se ejecuta **en el dispositivo**. No hay backend propio, ni cuentas, ni nube, ni telemetría.
- **Sin OCR y sin IA descargable**: el escáner crea PDF de imágenes y el recorte es geométrico y local.
- Sin dependencias de pago: nada de servicios obligatorios ni suscripciones.
- Historial local en **Room**; ajustes en **DataStore**.
- Interfaz y documentación en **español**; los identificadores del código, en inglés.
- Material 3 con color semilla azul-cian, modo claro y oscuro, y tokens propios de espacio, radio y movimiento.

---

## 🧭 Hub, diseño y ajustes

La 1.12.0 «Más claro y a tu orden» cambia la forma de entrar a las 70 herramientas y de configurarlas. El diseño sigue siendo minimalista, pero hay menos texto, más aire y todo se encuentra antes.

### Hub

| Pieza | Qué hace |
| --- | --- |
| **Cabecera compacta** | Nombre, buscar, ordenar y ajustes en una sola barra |
| **Buscador** | Filtra las 70 herramientas por nombre y descripción, sin acentos, agrupadas por sección; el icono de buscar pone el foco y atrás limpia |
| **Favoritas** | Fila de secciones marcadas; pulsación larga en una herramienta con vibración corta y aviso |
| **Recientes** | Las 5 últimas acciones de `tool_history`; si no hay, la fila no aparece |
| **Secciones plegables** | 14 tarjetas con icono, nombre, contador y sus herramientas; el estado se guarda en DataStore |
| **Modo Ordenar** | Asa de arrastre, flechas arriba/abajo de 48 dp y «Restablecer orden»; el orden se guarda al instante |

El orden de secciones vive en `hub_section_order`. Al leer se descartan ids desconocidos y duplicados, y una sección nueva se añade al final sin perder lo elegido. Las secciones plegadas viven en `hub_collapsed_sections`.

### Sistema visual

- Tokens en `core/theme/DesignTokens.kt`: espaciado de 4, 8, 12, 16 y 24 dp; radios de 12, 16 y 24; movimiento de 150 a 220 ms; un acento sobrio por sección para claro y oscuro.
- Componentes compartidos en `core/ui/components/`: campo de búsqueda, cabecera de sección, fila de herramienta, fila de dato, estado vacío, aviso y botón de icono de 48 dp.
- Superficies planas, filetes finos y separación por espacio; sin sombras fuertes ni degradados.
- Las transiciones de pantalla y de plegado duran 150–220 ms y respetan la escala de animación del sistema.

### Ajustes generales

Ajustes queda corto y en cinco grupos: **Aspecto** (tema, tamaño de letra normal/grande/muy grande y restablecer orden de secciones), **Uso** (historial global, favoritas y atajos, borrar recientes y borrar historial), **Almacenamiento** (caché con tamaño y borrar), **Privacidad** (todo local, sin cuentas ni nube, qué herramientas usan red y estado de permisos) y **Acerca de** (versión, firma, actualización manual y licencias).

Los ajustes de una sola herramienta no están en Ajustes: se quedan con su herramienta. Los servidores del test de velocidad, por ejemplo, se editan en la hoja «Ajustes del test de velocidad», con las mismas claves `speed_test_download_url`, `speed_test_upload_url`, `speed_test_latency_host` y `speed_test_latency_port`. El resto de preferencias (tonos, afinador, velocímetro, sonómetro, altímetro, calculadora, burbuja, ruta y emuladores) siguen en la pantalla de su herramienta, sin copias en Ajustes.

**649 pruebas JVM** cubren la lógica, incluidas las 10 del orden del hub y las 6 de los ajustes generales.

---

## ⬇️ Descarga e instalación

| Paso | Qué hacer |
| --- | --- |
| 1 | Abre el [último Release](https://github.com/Alexandersv010/AsvTools/releases/latest) |
| 2 | Descarga `AsvTools-1.12.0.apk` |
| 3 | Permite instalar apps de origen desconocido para tu navegador o gestor de archivos |
| 4 | Instala y abre. No hace falta root ni cuenta |

**Datos de la 1.12.0**

| Dato | Valor |
| --- | --- |
| APK firmada | `AsvTools-1.12.0.apk` |
| Tamaño | 5.735.044 B (5,74 MB) |
| SHA-256 | `cbaac2cf83267027b0be3ec6b67e6fe76d431e724ad2c170c9730560bb504f0a` |
| versionName / versionCode | 1.12.0 / 17 |
| minSdk / targetSdk | 26 (Android 8.0) / 35 (Android 15) |
| Firma | APK Signature Scheme v2, RSA 4096 |
| Certificado | `CN=AsvTools, OU=Mobile, O=Alexandersv010, L=Madrid, C=ES` |
| Huella SHA-256 del certificado | `e1ceef6ae9092b6fda2bc0f64a994680825dc13631358e0a3dc6c03a39bd02f1` |

La compilación también se puede bajar desde **Actions** sin instalar Android Studio: workflow **Compilar APK**, ejecución en verde, sección **Artifacts**.

| Artifact | Contenido |
| --- | --- |
| `asvtools-release-signed` | APK de release firmada, la que se instala |
| `asvtools-release-unsigned` | Release sin firmar; solo aparece si faltaban los secretos |
| `asvtools-debug-apk` | `app-debug.apk`, firmada con la clave de debug |

Si la ejecución sale de un tag `v*`, el Release lleva adjunta `AsvTools-{versión}.apk` y las notas del `CHANGELOG.md`.

**Comprobar la firma:**

```bash
apksigner verify --print-certs AsvTools-1.12.0.apk
```

---

## 📶 Red

El **Analizador de red** sigue en el hub. El lector WiFi y el test de velocidad se movieron a **Herramientas de Red**, con la misma ruta y el mismo historial, para no tener tarjetas duplicadas.

| Herramienta | Qué hace | Historial |
| --- | --- | --- |
| **Analizador de red** | Descubre los dispositivos de la red local y compara escaneos | Sí, con comparación |
| **Test de velocidad** | Descarga, subida, ping y jitter con servidor configurable | Sí, con comparación |
| **Lector WiFi** | Red conectada y redes cercanas, canal, banda y seguridad | No |

### Herramientas de Red

- **Alertas de red:** solo ve equipos que respondan al escaneo; la MAC puede ser aleatoria y el fabricante es aproximado. La notificación necesita permiso; sin él, el aviso queda en pantalla.
- **Consumo de datos:** `NetworkStatsManager` no separa el tráfico de una VPN por app y el sistema puede tardar en cuadrar los totales. Sin «Acceso de uso» no hay datos.
- **IP pública:** depende de ipify y ipapi.co; sin conexión o con bloqueo, la pantalla lo dice. La geolocalización es aproximada y la VPN del sistema puede ocultar la IP real.
- **Whois/RDAP:** algunos registros no publican contactos o limitan las consultas; la respuesta en bruto puede ser larga y se muestra tal cual.
- **Consultas DNS:** una red puede bloquear el puerto 53 y entonces ese resolutor no responde. La propagación es una foto del momento, no una garantía.
- **Calculadora de subred:** IPv4 e IPv6 sin clase; el tope de 256 subredes recorta la lista en redes muy grandes.
- **Traceroute y MTU:** los routers pueden ocultar saltos y Android 8–11 no siempre da la IP del salto. El MTU es una **estimación**: el camino real puede variar por túneles, VPN o CGNAT.
- **Wake-on-LAN:** solo en la misma red, con el equipo y la BIOS preparados; no cruza internet ni funciona con datos móviles.
- **Ping a juegos:** mide el endpoint público del servicio, no el servidor de la partida; el cortafuegos de un servicio puede no contestar y sale «sin respuesta».
- **Monitor de velocidad:** Doze y la optimización de batería retrasan las pruebas; solo avisa al cruzar un umbral o si falla, y gasta datos.
- **Calidad por operador:** el tipo de red necesita `READ_PHONE_STATE`; sin él se mide igual con el operador y el roaming. La descarga opcional consume datos.
- **Cobertura WiFi:** el RSSI cambia con la orientación y el cuerpo; los muros y el mobiliario no se miden. La recomendación de canal es informativa y el escaneo tiene el límite de Android.
- **Puertos del propio móvil:** solo mira 127.0.0.1 y las IPv4 locales; los resultados cambian si otra app abre o cierra un puerto. No escanea otras máquinas.

### Analizador de red

- Lee la red actual con `ConnectivityManager` y `LinkProperties` (IP, prefijo, gateway, DNS) y el SSID con `WifiManager`.
- Calcula los hosts: un /24 o menor escanea ese subnet; una red mayor se limita al bloque /24 del dispositivo; **nunca más de 512 hosts**.
- Ping sweep con `isReachable(1000 ms)`, semáforo de **32 pings simultáneos**.
- Enriquece con MAC desde `/proc/net/arp`, DNS inverso, fabricante desde tabla OUI local (250 prefijos) y tipo estimado.
- Guarda todo en Room en **una sola transacción**; `firstSeen` se conserva si la MAC ya existía.
- El historial permite **comparar dos escaneos**: nuevos, desaparecidos y cambiados.

### Test de velocidad

Sin librerías de terceros: solo `HttpURLConnection`, `Socket` y corrutinas.

| Fase | Cómo se mide |
| --- | --- |
| Latencia | 11 handshakes TCP; se descarta el primero; mediana = ping y MAD = jitter (no usa ICMP) |
| Descarga | Streaming de 25 MB desde Cloudflare; 1,5 s de calentamiento + ventana de 10 s, muestras cada 250 ms |
| Subida | POST de bloques de 4 MB; misma ventana, pico y media |
| Guardado | Room, con fecha, servidor y cifras; comparación con el test anterior |

- Servidores configurables en los ajustes del test de velocidad: URL de descarga, URL de subida, host y puerto de latencia. **Solo HTTPS**.
- Cancelar corta de verdad la conexión, también al pasar a segundo plano.
- Los resultados **no son comparables 1:1 con Ookla**.

**Consumo aproximado por test** (datos de tu tarifa): ~11,5 s de descarga (a 100 Mbps, ~144 MB) y ~11,5 s de subida más 4 MB de calentamiento (a 50 Mbps, ~76 MB). Un test 100/50 gasta unos **220 MB**.

### Lector WiFi

- **Red conectada**: IP, máscara, gateway y DNS desde `LinkProperties`; SSID, BSSID, enlace, frecuencia y señal desde `WifiManager`; servidor DHCP desde `DhcpInfo` cuando la ROM lo expone.
- **Canal, banda y ancho**: desde la frecuencia y desde `channelWidth` (20/40/80/160 MHz).
- **Seguridad y estándar**: desde las capacidades del `ScanResult` y `getWifiStandard` (Android 11+).
- **Señal**: dBm, porcentaje con `calculateSignalLevel` y etiqueta por umbrales (-50/-60/-70 dBm). La distancia es una estimación log-distance.
- **Redes cercanas**: receptor de `SCAN_RESULTS_AVAILABLE_ACTION`, timeout de 10 s, agrupación por SSID, filtros y **gráfico de congestión por canal**.
- Android limita a **4 escaneos cada 2 minutos** en primer plano; la pantalla muestra cuenta atrás antes de reintentar.

---

## 🛠️ Herramientas de Red

Módulo propio dentro del hub con **21 herramientas** en cinco grupos de orden fijo: **WiFi**, **Velocidad y estabilidad**, **Dispositivos y red local**, **Internet y DNS** y **Herramientas avanzadas**.

| Grupo | Herramienta | Qué hace | Historial |
| --- | --- | --- | --- |
| WiFi | **Lector WiFi** | Red conectada, redes cercanas, canal y seguridad | No |
| WiFi | **Cobertura WiFi** | Señal por habitaciones y canal menos saturado | Sí |
| Velocidad | **Test de velocidad** | Descarga, subida, ping y jitter | Sí |
| Velocidad | **Monitor de estabilidad** | Latencia, pérdida y jitter continuos | Sí + CSV |
| Velocidad | **Bufferbloat** | Latencia en reposo frente a carga, nota A-F | Sí + CSV |
| Velocidad | **Ping a juegos** | TCP a servidores de juegos, mediana y pérdida | No |
| Velocidad | **Monitor de velocidad** | Pruebas programadas con umbrales y aviso | Sí |
| Dispositivos | **Analizador de red** | Dispositivos de la red local y comparación | Sí + CSV |
| Dispositivos | **Alertas de red** | Equipos conocidos y avisos de apariciones | Sí |
| Dispositivos | **Consumo de datos** | Datos por app en móvil y WiFi | No |
| Dispositivos | **mDNS/SSDP** | Servicios y equipos anunciados | No |
| Dispositivos | **Wake-on-LAN** | Despierta equipos con el paquete mágico | Sí |
| Internet | **Comprobador de DNS** | DNS del sistema, del router y DoH | No |
| Internet | **IP pública** | País, ciudad, ASN, proveedor y VPN | No |
| Internet | **Whois / RDAP** | Registro de un dominio o una IP | No |
| Internet | **Consultas DNS** | Tipos DNS y propagación en cinco resolutores | No |
| Internet | **Calidad por operador** | Latencia, pérdida y descarga por operador y roaming | Sí |
| Avanzadas | **Escáner de puertos** | Puertos TCP de un host | Sí |
| Avanzadas | **Puertos del móvil** | Puertos abiertos del propio dispositivo | No |
| Avanzadas | **Calculadora de subred** | Red, máscara, rango y subredes IPv4/IPv6 | No |
| Avanzadas | **Traceroute y MTU** | Saltos hasta un destino y MTU estimado | No |

### Escáner de puertos

- Host IPv4 o nombre de host; comprueba los puertos TCP habituales con progreso y cancelación.
- Muestra puertos abiertos y tiempo de respuesta.
- Conexiones TCP normales: sin root, sin sockets raw y sin explotar servicios.
- El historial guarda host, puertos y resultado. **Solo en equipos propios o con autorización expresa.**

### mDNS/SSDP

- Activa `CHANGE_WIFI_MULTICAST_STATE` y escucha anuncios mDNS y SSDP de la WiFi.
- Lista servicios, nombre, host y dirección, con modelo cuando el anuncio lo incluye.
- Todo ocurre en la red local: no consulta Internet ni modifica los dispositivos.

### Monitor de estabilidad

- Servicio en primer plano (`FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_SPECIAL_USE`) con su notificación.
- Mide latencia por TCP y calcula pérdida y jitter sobre las muestras.
- Gráfica en vivo, historial con resumen y **exportación a CSV**.
- Se detiene desde la app o desde la notificación; no deja procesos ocultos.

### Bufferbloat

- Mide latencia sin carga y después bajo descargas y subidas en paralelo.
- Compara ambas y calcula una nota **A-F** comprensible.
- Muestra las tres fases, el resultado, el historial y **CSV** con comparación entre pruebas.
- Usa el servidor HTTPS configurado en los ajustes del test de velocidad.

### Comprobador de DNS

- Resuelve con el DNS del sistema, con resolutores públicos por UDP/53 y con DNS sobre HTTPS.
- Compara respuestas y avisa de un posible secuestro de DNS **sin afirmarlo con certeza**.
- Permite compartir el resultado como texto; no guarda consultas en Room.
- No cambia la configuración DNS del dispositivo ni necesita root.

### Lector WiFi y test de velocidad

- Se abren desde **Herramientas de Red** con la misma pantalla y el mismo historial que antes. El hub ya no repite sus tarjetas.
- El lector WiFi sigue mostrando la red conectada, las redes cercanas, el canal, la banda y la seguridad, con el límite de escaneos de Android.
- El test de velocidad mide latencia con handshakes TCP, descarga y subida contra el servidor configurado, guarda cada resultado en Room y permite CSV.

### Alertas de red

- Guarda los equipos vistos con su IP, MAC, nombre y fabricante, y cuenta cuántas veces aparecen.
- Marca los que aún no están reconocidos y, si el dueño lo activa, lanza una notificación local; la marca en pantalla funciona sin permiso.
- Room 17 con `network_known_devices` y `network_sightings`, con borrado en cascada.

### Consumo de datos

- Datos por app con `NetworkStatsManager`, separados en móvil y WiFi, en el periodo elegido.
- Necesita el permiso especial **Acceso de uso**; sin él, la pantalla explica cómo darlo.
- Ordena por consumo y muestra el total del periodo.

### IP pública

- Consulta la IP en **ipify** y el país, la ciudad y el ASN en **ipapi.co**, dos servicios públicos sin clave.
- Compara la IP local con la pública y avisa de NAT y de CGNAT.
- Lee el estado de VPN del sistema y si el servicio externo marca proxy o VPN.

### Whois / RDAP

- Consulta `rdap.org` para dominios e IP, sin clave.
- Muestra registrador, fechas, servidores, estado y contactos, con la respuesta en bruto copiable.
- Avisa de que la consulta sale a internet y solo envía el dominio o la IP escrita.

### Consultas DNS

- Pregunta por **A, AAAA, MX, TXT, NS, CNAME, SOA y PTR** a Cloudflare, Google, Quad9, OpenDNS y el DNS de la red.
- Muestra registros, TTL y tiempo de cada resolutor, y compara la propagación con la mayoría.
- UDP/53 directo, sin HTTP ni claves; avisa si una red bloquea el puerto 53.

### Calculadora de subred

- IPv4 e IPv6 con máscara, red, difusión, rango, hosts y lista de subredes.
- Acepta la máscara escrita como `255.255.255.0` o como prefijo.
- Todo local, con `BigInteger`; tope de 256 subredes en la lista.

### Traceroute y MTU

- Socket ICMP sin privilegios (`SOCK_DGRAM` + `IPPROTO_ICMP`) con TTL creciente; sin root ni binarios externos.
- Número de saltos, IP del router cuando el sistema la entrega, latencia y «sin respuesta» donde toque.
- En Android 8–11 solo se sabe si el destino responde; desde Android 12 se lee la cola de errores del socket.
- MTU estimado con el bit de no fragmentar y búsqueda binaria; la pantalla avisa de que es una estimación.
- Máximo de saltos configurable (30 por defecto), cancelación y parada al salir.

### Wake-on-LAN

- Equipos con nombre, MAC y difusión, guardados en Room 18 (`wol_devices`).
- Paquete mágico estándar (seis `0xFF` y 16 repeticiones de la MAC) por UDP al puerto 9 o al 7, con puerto propio.
- La difusión se calcula de la IP y la máscara de la WiFi actual; si no se puede, se escribe a mano.
- Solo funciona en la misma red y con el equipo preparado; no funciona con datos móviles.

### Ping a juegos

- Diez servicios populares (Fortnite, Valorant, League of Legends, CS2, Minecraft, Roblox, Call of Duty, Battle.net, PlayStation y Xbox) más servidores propios.
- TCP connect al puerto, sin ICMP ni root: mínimo, mediana, media, jitter y pérdida.
- Tabla ordenada con el mejor destacado, zona y «sin respuesta» sin inventar cifras.
- Los servidores son endpoints públicos de cada servicio, no los servidores de partida.

### Monitor de velocidad programado

- Pruebas cada 1, 2, 3, 6, 12 o 24 horas, o una vez a una hora concreta.
- Umbrales opcionales: descarga y subida mínimas, ping máximo.
- Guarda descarga, subida, ping, jitter y si falló en Room 19; historial con gráfica.
- Aviso solo al cruzar un umbral o si la prueba falla; la pantalla avisa del consumo de datos.
- WorkManager con red obligatoria; Doze puede retrasar la ejecución y forzar la parada la cancela.

### Calidad por operador

- Operador, roaming y tipo de red (2G/3G/4G/5G); el tipo de red necesita `READ_PHONE_STATE`, el operador no.
- Latencia, jitter y pérdida con TCP; descarga opcional con aviso de datos.
- Historial agrupado por operador y roaming, ordenado por calidad, con gráfica y borrado por operador.
- Room 20 con `carrier_quality_samples`.

### Cobertura WiFi por habitaciones

- Habitaciones con nombre; medir guarda SSID, BSSID, RSSI, canal y banda de cada red visible.
- Vista por red y habitación con tres colores (buena, regular y mala), mejor y peor habitación.
- Recomendación informativa del canal menos saturado en 2,4 y 5 GHz, sin contar la red propia.
- Al volver a medir se actualiza la habitación; borrar una habitación borra sus medidas.
- Room 20 con `wifi_rooms` y `wifi_room_scans`.

### Puertos del propio móvil

- Escanea 127.0.0.1 y las IPv4 locales de las interfaces activas.
- Puertos comunes más un rango configurable (1–1024 por defecto, tope de 2048).
- Muestra puerto, servicio probable e interfaz, con progreso y cancelación.
- Solo el propio móvil: no escanea otras máquinas y los resultados cambian si otra app abre o cierra un puerto.

---

## 🔵 Bluetooth

Cinco herramientas. Todas funcionan **solo con la app abierta y la pantalla encendida**: no hay servicio en segundo plano ni escaneo oculto.

| Herramienta | Qué hace | Persistencia |
| --- | --- | --- |
| **Escáner BLE** | Dispositivos cercanos con nombre, RSSI, fabricante y servicios | `bt_devices`, `bt_sightings` |
| **Detector de rastreadores** | Vigilancia por sesiones y puntuación 0-9 | `bt_ignored`, `bt_watch_sessions` |
| **Buscador por señal** | Radar con barra, tendencia y pitidos | No |
| **Inspector GATT** | Servicios, lecturas, notificaciones y escritura | No |
| **Emulador de beacon** | iBeacon y Eddystone | DataStore del formulario |

### Escáner BLE

- Escaneo de hasta **60 s** con nombre, dirección, RSSI, tendencia, fabricante, servicios y si es conectable.
- Filtros por nombre, dirección y señal mínima.
- Historial en Room con **favoritos**, borrado de no favoritos y limpieza de avistamientos de más de 30 días.
- Detalle del anuncio con datos de fabricante, servicios y anuncio en bruto durante la sesión.

### Detector de rastreadores

- **Sesiones de 30 s de escaneo y 30 s de descanso**, máximo 60 min o parada manual; se detiene al pasar a segundo plano.
- **Puntuación local 0-9** por dispositivo:

| Evidencia | Puntos |
| --- | --- |
| Sesiones vistas | 2-3 → 1 · 4-5 → 2 · 6+ → 3 |
| Tiempo presente | 5-14 min → 1 · 15-29 → 2 · 30+ → 3 |
| RSSI estable | +1 si la media no cae más de 20 dB respecto al máximo y no es peor de -90 dBm |
| Movimiento | +2 si la correlación RSSI/acelerómetro es ≥ 0,55 con 3+ ventanas; +1 si es ≥ 0,35 con 2 ventanas o hay 3+ cambios de tendencia en movimiento |

- **Estados**: *observando* → *sospechoso* (puntuación ≥ 3, o 3 sesiones y 10 min) → *probable rastreador* (3 sesiones, 15 min, RSSI estable, movimiento y puntuación ≥ 5).
- **Pistas de tipo**, solo orientativas: iBeacon, Eddystone, Find My, Tile, Chipolo, SmartTag de Samsung, sin nombre, no conectable y fabricantes típicos de etiquetas.
- **Aviso**: diálogo con consejos y botones **Es mío** (lo ignora) y **Dejar de vigilar**, más notificación local si hay permiso.
- **Privacidad**: no hace peticiones de red ni sube direcciones, nombres, RSSI o sesiones.

### Buscador por señal

- Escaneo de descubrimiento de 15 s, lista ordenada por RSSI y selección de dispositivo o MAC guardada.
- Círculo y barra que crecen con la señal, dBm, barras, máximo/mínimo de la sesión y tiempo buscando.
- **Tendencia** con histéresis: entra en «te acercas» o «te alejas» con 3 dB de diferencia y solo vuelve a «estable» a 1 dB.
- **Suavizado**: mediana móvil de 3 muestras y media exponencial `0,7 × anterior + 0,3 × mediana`.
- **Pitido**: tono de 90 ms con `ToneGenerator`, de una vez cada 2 s a 5 por segundo (200-2000 ms). Interruptores de sonido y vibración.
- La sesión se para al salir o pasar a segundo plano; avisa si el dispositivo deja de anunciarse más de 10 s.

### Inspector GATT

- Conexión con `connectGatt` (`TRANSPORT_LE`), MTU de **247** y descubrimiento de servicios; un solo `BluetoothGatt` abierto.
- Timeout de 15 s para conexión y otros 15 s para descubrimiento.
- **Error 133**: cierra, espera 700 ms y reintenta **una sola vez**.
- **Árbol GATT** con UUID completo, nombre estándar cuando se conoce, propiedades (lectura, escritura, notificación, indicación) y descriptores.
- **Lecturas** con hora, hex, ASCII e interpretación de `0x2A00`, `0x2A19`, `0x2A24`, `0x2A25`, `0x2A26`, `0x2A27` y `0x2A29`.
- **Notificaciones** activando el CCCD `0x2902` con `0x0100` (notificar) o `0x0200` (indicar); registro de 500 entradas, copiable.
- **Escritura** solo donde se admite, con confirmación previa y opción sin respuesta cuando el periférico la soporta.

### Emulador de beacon

| Formato | Contenido | Paquete |
| --- | --- | --- |
| **iBeacon** | Apple `0x004C`, tipo `0x02`, longitud `0x15`, UUID, major, minor y TX power | **30 bytes** |
| **Eddystone-UID** | Servicio `0xFEAA`, trama `0x00`, TX power, namespace (10 B) e instance (6 B) | **25 bytes** |
| **Eddystone-URL** | Servicio `0xFEAA`, trama `0x10`, TX power y URL codificada | **10 bytes + URL** |

- Anuncia con `BluetoothLeAdvertiser` en `ADVERTISE_MODE_LOW_LATENCY`, potencia alta y no conectable.
- Todos los paquetes se comprueban contra el máximo BLE de **31 bytes**.
- Traduce los errores `ADVERTISE_FAILED_*` (datos demasiado grandes, demasiados anunciantes, ya iniciado, error interno, no soportado).
- El acortado de URL reconoce `http://`, `https://`, `www.` y los sufijos `.com/`, `.org/`, `.edu/`, `.net/`, `.info/`, `.biz/`, `.gov/`. Solo ASCII.
- Controles: empezar/parar, bytes del anuncio, contador de tiempo, copiar valores y pantalla encendida.
- El formulario se recuerda en DataStore; **no** se guarda nada de la emisión.

---

## 🧭 Brújula y ruta

Dos herramientas que usan los sensores y el GPS del móvil. La brújula no pide permisos; el rastreador guarda las rutas solo en el dispositivo y las puede exportar a GPX 1.1 o CSV.

| Herramienta | Qué hace | Persistencia |
| --- | --- | --- |
| **Brújula** | Rumbo con rotación suave, precisión, inclinación y declinación | DataStore (norte verdadero y pantalla encendida) |
| **Rastreador de ruta** | Graba el recorrido con mapa, estadísticas, gráficas y exportación | `routes`, `route_points` |

### Brújula

- Rumbo con el sensor de rotación (`TYPE_ROTATION_VECTOR`) y respaldo de acelerómetro + magnetómetro con filtro de paso bajo de `0,15`; la aguja se anima sin saltos.
- Muestra rumbo en grados, punto cardinal, **precisión** del sensor (alta, media, baja o no fiable), inclinación del móvil y aviso de calibración en ocho.
- **Norte verdadero** opcional: usa la declinación magnética de `GeomagneticField` con la última ubicación conocida. Sin permiso de ubicación se queda en norte magnético y la pantalla lo explica.
- **Pantalla encendida** opcional mientras la pantalla está visible (`FLAG_KEEP_SCREEN_ON`). Sin permisos propios ni conexión.

### Rastreador de ruta

- Grabación con `LocationManager` (GPS + red, sin Google Play Services) y servicio en primer plano de tipo `location`, así que sigue con la pantalla apagada. La notificación muestra distancia y tiempo y permite terminar.
- Mapa con **osmdroid 6.1.20** y teselas Mapnik de OpenStreetMap, con atribución visible y caché privada limitada; no se descargan zonas completas.
- Botones **Iniciar**, **Pausar**, **Reanudar** y **Terminar**; la pausa no suma distancia ni tiempo en movimiento.
- **Recuperación**: el id de la ruta activa vive en DataStore y los puntos en Room, así que una grabación interrumpida se puede reanudar o cerrar desde la pantalla.
- Historial con las rutas terminadas y detalle con mapa, métricas, gráficas y borrado en cascada de los puntos.

### Filtro Kalman y estadísticas

- **Filtro de Kalman 1D** de posición y velocidad (un eje por latitud y longitud, en un plano local en metros), sin librerías nuevas. Suaviza la polilínea y las estadísticas; lo que se guarda en `route_points` es el punto filtrado.
- Descarta fixes con precisión peor de **30 m** y saltos que implicarían más de **45 m/s** (unos 162 km/h). La puerta de calidad sigue activa aunque el suavizado esté apagado.
- El filtro se activa o desactiva en los **ajustes de la pantalla de ruta** (DataStore, **activado por defecto**).
- Estadísticas: distancia, duración total y **en movimiento**, ritmo medio y **mejor ritmo** (el kilómetro más rápido), velocidad media, máxima y final, desnivel positivo y negativo, altitud mínima y máxima, precisión media y porcentaje de tiempo sin señal.
- Las velocidades se calculan **con el tiempo entre puntos**, nunca con el campo `speed` del GPS; un hueco de más de 10 s cuenta como pérdida de señal.
- Dos **gráficas con Canvas de Compose** en el detalle: perfil de altitud y velocidad a lo largo de la ruta.

### Exportar GPX y CSV

- **GPX 1.1** con `ele`, `time` y extensiones propias `asv:speed` y `asv:accuracy`; **CSV** con `timestamp`, `latitud`, `longitud`, `altitud`, `velocidad` y `precisión`.
- Desde el detalle se puede **compartir** con el FileProvider de la app o **guardar en Descargas** con MediaStore (`Download/AsvTools`; hasta Android 9 con permiso de almacenamiento).
- Nombres `AsvTools-ruta-YYYYMMDD-HHmm.gpx` y `.csv`, con la fecha y hora de inicio. Si la ruta no tiene puntos, los botones se desactivan y la pantalla lo avisa.

### Snap a vías (opcional, apagado por defecto)

- El ajuste **«Corregir el trazado en vías»** queda preparado con un cliente de Valhalla `trace_route` y endpoint y clave propios configurables en DataStore.
- **Apagado por defecto**: con el ajuste desactivado no se hace ninguna petición de red ni trabajo en segundo plano. Al activarlo, la app avisa de que enviaría los puntos a un servidor público de Valhalla y de que necesita conexión.
- La estructura queda lista para una pieza posterior; en el uso normal la grabación es **100 % local**.

> 🔒 **Privacidad:** la brújula no pide permisos y las rutas se guardan solo en el móvil. El snap a vías es el único punto que podría enviar coordenadas fuera, está **apagado por defecto** y solo se usaría tras una acción explícita con su aviso y su endpoint configurable.

---

## 📡 NFC

Tres herramientas que comparten parser y constructor de NDEF. Hardware NFC opcional: sin él las pantallas lo explican y el resto de la app sigue funcionando.

| Herramienta | Qué hace | Requisito |
| --- | --- | --- |
| **Lector** | Interpreta URI, texto, Smart Poster, WiFi WSC, vCard y MIME | NFC activado |
| **Escritor** | Escribe URL, WiFi, vCard, texto o «Abrir AsvTools» | Etiqueta escribible |
| **Emulador Type 4** | El móvil se comporta como etiqueta NFC Forum Type 4 | App abierta y móvil desbloqueado |

### Lector

- Interpreta URI, texto (UTF-8/UTF-16 con idioma), Smart Poster, WiFi WSC y formato propio, vCard y MIME genérico; lo que no entiende se muestra con su TNF, tipo y tamaño.
- Usa `enableReaderMode` con NFC-A/B/F/V y lo desactiva al salir.
- Guardado explícito, compartir, copiar y **CSV**.

### Escritor

- URL (añade `https://` si falta), WiFi WSC (WPA/WPA2/WPA3/abierta), vCard, texto plano y `asvtools://open`.
- Previsualización exacta: construye el `NdefMessage`, lo vuelve a parsear y muestra tipo, tamaño y resumen.
- Escribe con `Ndef` o `NdefFormatable`; bloqueada o demasiado pequeña se explica sin escribir.
- Bloqueo opcional como solo lectura (`makeReadOnly`), apagado por defecto y con segunda confirmación irreversible.
- Espera con `enableForegroundDispatch`; nunca convive con el reader mode.

### Emulador Type 4

- `HostApduService` con AID **`D2760000850101`** en el grupo `other` (nunca `payment`).
- Responde SELECT del AID (solo `9000`, sin FCI, por compatibilidad con iOS), SELECT del CC y del fichero NDEF, y READ BINARY. **No implementa escritura.**
- CC versión 2.0, MLe `003B`, MLc `0034`, acceso de escritura `00`: etiqueta de solo lectura.
- Máximo **1022 bytes** de NDEF. Solo ISO-DEP sobre NFC-A/B: **no** emula Type 2 ni MIFARE, **no** clona tarjetas y **no** sirve para pagos.

### Historial y límites

- Cada lectura guardada y cada escritura correcta van a `nfc_tags`; la columna `origin` distingue **leída** de **escrita** en el historial, el detalle y el CSV.

---

## ▦ Códigos

Lector de QR y códigos de barras, generador de QR e historial con pestañas. Todo en el dispositivo: sin servicios de Google, cuentas ni envío de imágenes.

| Herramienta | Qué hace |
| --- | --- |
| **Lector** | CameraX + ZXing; 13 formatos, linterna y lectura desde galería |
| **Generador** | 8 tipos de QR, 4 niveles de corrección y PNG de 512/1024/2048 px |
| **Historial** | Pestañas Escaneados y Generados, con CSV |

### Lector

- Vista previa con CameraX y decodificación con **ZXing 3.5.3**; ML Kit ya no forma parte de la app.
- **13 formatos**: QR, Data Matrix, Aztec, PDF417, Code 39, Code 93, Code 128, Codabar, ITF, EAN-13, EAN-8, UPC-A y UPC-E. Alterna entre «Todos» y «Solo QR».
- Linterna, recuadro guía y lectura desde **galería** (`PickVisualMedia`, sin permisos de almacenamiento).
- Al detectar: vista congelada, vibración corta y ficha con las acciones del tipo.
- Guardado explícito, compartir, copiar y CSV.

### Generador

- Ocho tipos: **texto, URL, WiFi, vCard, email, SMS, teléfono y ubicación**.
- WiFi con WPA/WPA2, WEP y red abierta; contacto con nombre, puesto, teléfono, email, empresa y web (mismo módulo vCard que el escritor NFC).
- Corrección **L, M, Q y H** (M por defecto), PNG de **512, 1024 o 2048 px**, margen de 4 módulos y vista previa en vivo.
- **Guardar** en `Pictures/AsvTools` con MediaStore; hasta Android 9 se pide `WRITE_EXTERNAL_STORAGE`.
- **Compartir** el PNG con FileProvider y **copiar** el contenido.

### Historial

- **Escaneados**: abrir, compartir, borrar y CSV.
- **Generados**: reabrir en el formulario (incluido el puesto y la web), compartir y borrar.
- Borrar una entrada **no** elimina el PNG ya guardado.

---

## 🖼️ Imágenes y privacidad

Cuatro herramientas para las fotos y para no enseñar más de la cuenta. Todo se procesa en el dispositivo: ni las imágenes ni los archivos salen del móvil, y no se piden permisos de almacenamiento porque se usan los selectores del sistema.

| Herramienta | Qué hace |
| --- | --- |
| **Limpiar metadatos** | Lee el EXIF, deja elegir qué quitar y guarda una copia sin GPS, fecha, cámara o software |
| **Redimensionar y comprimir** | Cambia el tamaño, elige JPEG o WebP y calcula el peso estimado antes de guardar |
| **Comparar archivos por hash** | MD5, SHA-1 y SHA-256 por bloques, con progreso y cancelar |
| **Códigos 2FA (TOTP)** | Alta por enlace `otpauth://` o QR, códigos RFC 6238 y secreto cifrado con el Keystore |

### Limpiar metadatos

- Elige una foto con el selector o **compártela a AsvTools** desde la galería o cualquier app (`ACTION_SEND`).
- Ficha con fecha, cámara, software, orientación, ISO, exposición, distancia focal y ubicación GPS; la ubicación se puede abrir en OpenStreetMap. Si no hay EXIF legible, lo dice.
- Casillas para quitar ubicación, fecha, modelo y dispositivo, software o **todo el EXIF**, con aviso cuando la copia perderá la ubicación.
- La copia se genera corrigiendo la **orientación** en los píxeles, así que se ve igual aunque el tag ya no exista; el original no se modifica.
- Resultado con el tamaño antes y después; se guarda en `Pictures/AsvTools` con MediaStore y se puede compartir con el FileProvider.

### Redimensionar y comprimir

- Tamaño por **porcentaje**, **ancho máximo** (nunca amplía) o **libre** con la proporción bloqueada por defecto.
- Salida **JPEG con calidad 40-100**, **WebP con pérdida** o **WebP sin pérdida**; la calidad no aplica en sin pérdida y la pantalla lo explica.
- **Peso estimado** calculado comprimiendo en memoria, sin escribir nada, más el peso final de la copia guardada.
- Quitar metadatos al recomprimir viene **activado**, con aviso si se desactiva porque se conservará la ubicación.

### Comparar archivos por hash

- Dos huecos independientes, cada uno con el selector de documentos o recibiendo un archivo compartido de cualquier tipo. Un archivo compartido abre esta pantalla salvo que sea una imagen, que va a **Limpiar metadatos**; las imágenes se pueden comparar aquí eligiéndolas con el selector.
- **MD5, SHA-1 y SHA-256** en un solo recorrido por bloques de 64 KiB, sin cargar el archivo entero en memoria, con progreso por archivo y botón de **cancelar**.
- Si los tamaños ya difieren, se avisa al instante sin hashear y se ofrece **calcular hashes igualmente**.
- Tarjeta de resultado «Son idénticos» / «Son distintos» con nombre, tamaño, fecha, los tres hashes y botón de copiar cada uno. Todo local.

### Códigos 2FA (TOTP)

- Alta pegando un enlace `otpauth://totp/…` o **escaneando el QR** con el mismo lector CameraX + ZXing de la sección Códigos, con linterna y sin duplicar el lector.
- Se leen emisor, cuenta, secreto Base32, **6 u 8 dígitos**, periodo de **30 o 60 s** y algoritmo **SHA-1, SHA-256 o SHA-512**; los enlaces HOTP, los secretos inválidos y los valores no admitidos se rechazan con un mensaje concreto.
- Códigos **RFC 6238** con `javax.crypto.Mac`, refresco cada 250 ms con cuenta atrás y copia al portapapeles.
- Búsqueda por emisor o cuenta, orden manual con flechas arriba/abajo y borrado con confirmación.
- El secreto se cifra con **AES-GCM** y una clave no exportable del **Android Keystore**; en Room solo quedan el texto cifrado y el IV. Nunca se muestra el secreto ni se escribe en los registros.
- Si el Keystore falla o se invalida, la cuenta no se guarda, se muestra el error y **no** se cae a guardar en claro. Exportar/importar queda como TODO comentado, sin nube.

---

## 🧮 Cálculo y medición

Tres herramientas para calcular y medir con el móvil. Todo funciona sin conexión: el sonómetro usa el micrófono solo mientras su pantalla está abierta y el medidor de luz no pide permisos.

| Herramienta | Qué hace |
| --- | --- |
| **Calculadora multiuso** | Propina, porcentajes, regla de tres, unidades y tallas en una pantalla con pestañas |
| **Sonómetro** | Nivel de ruido aproximado en dB con calibración, gráfica de 30 s y estadísticas |
| **Medidor de luz** | Iluminación en lux en vivo, gráfica de 30 s y tabla de referencia |

### Calculadora multiuso

- Cinco pestañas en una sola pantalla: **Propina y cuenta**, **Porcentajes**, **Regla de tres**, **Unidades** y **Tallas**. Resultados grandes, seleccionables y botón de copiar.
- **Propina:** atajos 5/10/15/20 %, número de personas y redondeo hacia arriba por persona. El total y la propina se ajustan para que las partes cuadren al céntimo.
- **Porcentajes:** X % de Y, qué % es X de Y, variación porcentual, descuento y aumento con IVA opcional (21/10/4 % o importe propio).
- **Regla de tres:** directa e inversa, con el resultado y la operación visibles.
- **Unidades:** longitud, masa, temperatura, datos en base 1024 y 1000, área, volumen, velocidad y tiempo. La temperatura usa su fórmula real y los datos indican qué base se aplica. Dos campos que se actualizan entre sí.
- **Tallas:** ropa y calzado de hombre, mujer y niño en EU/US/UK/cm con tablas reales. Si una combinación no existe se avisa en vez de inventar un número, y el calzado muestra su equivalencia en centímetros.
- DataStore recuerda la última categoría y las unidades de cada pestaña. Sin historial y sin Room.

### Sonómetro

- Captura con `AudioRecord`: PCM 16 bits, mono, 44,1 kHz y bloques de 50 ms. Calcula RMS por bloque, dBFS y un nivel aproximado en dB.
- **Desfase de calibración** ajustable entre −30 y +30 dB, guardado en DataStore, para acercar la lectura a otro sonómetro.
- Número grande con color por tramos, gráfica de los últimos **30 s** con Canvas, mínimo, media, máximo, pico retenido y botón de reiniciar estadísticas.
- `RECORD_AUDIO` se pide al entrar con una explicación. Sin permiso no se abre el micrófono y la pantalla ofrece abrir los ajustes del sistema.
- El micrófono se libera al pausar o salir de la pantalla: no hay captura en segundo plano ni grabaciones guardadas.
- Aviso visible de que es una medida **orientativa** y no un instrumento profesional.

### Medidor de luz

- Lux en vivo con `Sensor.TYPE_LIGHT`, sin permisos. Si el móvil no tiene el sensor, la pantalla lo explica en vez de mostrar un cero.
- Gráfica de los últimos **30 s** con escala logarítmica, mínimo, media y máximo, más botón de reiniciar.
- Tabla de referencia orientativa: noche, interior con poca luz, oficina, día nublado y sol directo.

---

## 🔊 Audio

Tres herramientas de sonido que funcionan sin conexión y se paran al salir de la pantalla. La antorcha es opcional: si el móvil no tiene LED, el resto sigue funcionando.

| Herramienta | Qué hace |
| --- | --- |
| **Tonos y ruido** | Tono de 20 Hz a 20 kHz, ruido blanco/rosa y barrido lineal o logarítmico |
| **Silbato y sirena** | Tono de emergencia con volumen alto y antorcha intermitente opcional |
| **Morse** | Texto a morse con tono, linterna o los dos, y reproducción de la secuencia |

### Tonos y ruido

- **Tono senoidal de 20 Hz a 20 kHz** con atajos, deslizador logarítmico y fase continua para que no haya clic al cambiar de frecuencia.
- **Ruido blanco** y **ruido rosa** real (filtro de Paul Kellet).
- **Barrido** de 1 a 60 s, lineal o logarítmico, ascendente o descendente, con bucle y parada.
- `AudioTrack` en streaming: PCM 16 bits, mono, 48 kHz y atributos de música. Pide foco de audio; si otra app lo toma, pausa y avisa.
- Volumen con deslizador y aviso de que un volumen alto durante mucho tiempo daña el oído y el altavoz. DataStore guarda frecuencia, volumen y barrido.

### Silbato, sirena y morse

- **Silbato y sirena** con tono continuo o modulado, volumen alto y **antorcha** intermitente opcional mediante `CameraManager.setTorchMode`.
- **Morse** convierte texto a puntos y rayas con temporización estándar, reproduce con tono, con linterna o con los dos, y muestra la secuencia en pantalla.
- La antorcha necesita `CAMERA` (ya declarado) y se apaga siempre al salir. Sin LED, la app lo dice y mantiene el sonido.

---

## 🔋 Batería y sistema

Cuatro herramientas para comprobar la carga, la pantalla y el acceso rápido, más un historial global de toda la app.

| Herramienta | Qué hace | Persistencia |
| --- | --- | --- |
| **Diagnóstico de carga** | Corriente, voltaje, potencia, temperatura y %/hora con comparación de cargadores | `tool_history` |
| **Test de pantalla** | Seis colores planos, píxeles muertos, uniformidad y multitáctil | No |
| **Atajos y widget** | Favoritas con estrella, hasta 4 atajos y widget de 2×2 | DataStore |
| **Historial global** | Últimas acciones de todas las herramientas con búsqueda y filtros | Varias tablas |

- **Diagnóstico de carga:** lee `BATTERY_PROPERTY_CURRENT_NOW` cada 2 s (µA → mA), voltaje y temperatura del intent de batería. El %/hora y el tiempo al 100 % salen de muestras reales y necesitan al menos un minuto. Algunos móviles dan corriente 0 o con signo invertido: se avisa y se corrige.
- **Test de pantalla:** seis colores a pantalla completa, aviso de píxeles muertos y uniformidad, y multitáctil con el máximo de dedos que permite el panel. Sube el brillo al 100 % y lo restaura al salir.
- **Atajos y widget:** favoritas en DataStore, hasta 4 atajos dinámicos y widget `RemoteViews` 2×2 que abre la herramienta elegida. Si el lanzador no admite atajos o widget, se avisa.
- **Historial global:** junta escaneos, dispositivos, códigos leídos y generados, NFC, rutas, presiones, tests de velocidad, documentos y acciones de sistema. Búsqueda sin acentos, filtros por tipo y fecha, salto a la herramienta y borrado con confirmación.

---

## 📄 Documentos

Escáner de papeles a PDF y biblioteca local, sin permisos de almacenamiento y sin nube.

| Herramienta | Qué hace |
| --- | --- |
| **Escanear documento** | Cámara o galería, esquinas ajustables, recorte en perspectiva, gris/contraste y varias páginas |
| **Documentos guardados** | Miniaturas, búsqueda, abrir, compartir, renombrar y borrar |

- **Detección de esquinas:** local y sencilla, sobre una copia de 240 px en grises busca la zona clara más grande. Si la confianza es baja, ofrece las esquinas por defecto y el usuario las arrastra.
- **Recorte:** `Matrix.setPolyToPoly` con las cuatro esquinas, proporción conservada y resolución de 1240, 1653 o 2480 px de ancho. Gris y contraste con matriz de color y vista previa antes/después.
- **PDF:** `PdfDocument` en A4 (595 × 842 puntos), una página por hoja, imagen centrada sin deformar. Las páginas se guardan como JPEG temporales y se decodifican de una en una al escribir, así no se llena la memoria.
- **Archivos:** todo vive en `files/documents` y se abre o comparte con FileProvider. Renombrar mueve el PDF; borrar elimina el PDF y su miniatura. **No hay OCR**: el PDF contiene imágenes, no texto buscable.
- **Límites:** máximo 10 páginas por documento; abrir necesita un lector de PDF instalado; el escáner no corrige el giro del papel, solo la perspectiva.

---

## 🧪 Diagnóstico del dispositivo

Seis herramientas para comprobar lo que el móvil publica de verdad. Si un dato no existe en esa versión de Android, la pantalla lo dice y no lo inventa.

| Herramienta | Qué hace |
| --- | --- |
| **Sensores en vivo** | Lista completa y gráficas de acelerómetro, giroscopio, magnetómetro y luz |
| **Batería real** | Salud, capacidad estimada, temperatura, voltaje, ciclos y gráficas |
| **Almacenamiento y hardware** | Disco, RAM, núcleos, frecuencias, modelo, Android, kernel y pantalla |
| **Altavoz y micrófono** | Barrido por canales y grabación con nivel en vivo |
| **Benchmark ligero** | CPU y RAM con nota orientativa y comparación |
| **Apps y permisos** | Apps instaladas, exportar APK y revisar permisos peligrosos |

- **Sensores:** registra solo con la pantalla visible y suelta los sensores al pausar. Series de 200 puntos con escala automática; la luz tiene un eje.
- **Batería:** la **capacidad de diseño no existe** en la API: se muestra una estimación con el contador de carga y se explica. Los **ciclos** solo se publican desde Android 14. El histórico de nivel y temperatura vive en memoria, no en Room.
- **Hardware:** frecuencias por núcleo desde `/sys` cuando el fabricante las deja leer; si no, «No disponible». El reparto de disco por categorías exige acceso de uso especial y se explica.
- **Altavoz y micrófono:** barrido de 200 a 4.000 Hz por izquierda, derecha y estéreo; grabación de hasta 8 s en la caché con `RECORD_AUDIO`, nivel en dBFS y reproducción.
- **Benchmark:** cálculo, ordenación, SHA-256 y RAM. Una sola pasada, sin calentamiento: la nota es orientativa y no comparable entre móviles.
- **Apps y permisos:** exporta el APK base con el selector del sistema (sin root ni permiso de almacenamiento) y avisa si la app no lo expone. Agrupa permisos peligrosos concedidos y salta a los ajustes de cada app. Declara `QUERY_ALL_PACKAGES` solo para listar todas las apps en Android 11+, con explicación en pantalla.

> 🔒 **Privacidad:** el sonómetro no guarda audio, el medidor de luz no pide permisos y el generador no usa la red. Los ajustes se quedan en DataStore y no hay datos nuevos en Room.

---

## 🗺️ Mapas y GPS

Tres herramientas para trabajar con coordenadas y con el mapa. El conversor y los waypoints funcionan sin red; el mapa guarda las teselas que ya visitaste y sigue mostrando marcadores, medidas y la flecha al waypoint cuando no hay conexión.

| Herramienta | Qué hace | Persistencia |
| --- | --- | --- |
| **Conversor de coordenadas** | Decimal, GMS, GDM, UTM y MGRS en las dos direcciones | No |
| **Waypoints** | Puntos con nombre y notas, distancia, rumbo, enlace y QR | `waypoints` (Room) |
| **Mapa sin conexión** | Mapa OpenStreetMap, brújula al waypoint y medidas | Caché de teselas |

### Conversor de coordenadas

- Conversión en las dos direcciones entre **decimal**, **GMS**, **GDM**, **UTM** y **MGRS**. Los resultados son grandes, seleccionables y se copian con un botón.
- Valida latitud, longitud, zona UTM y banda MGRS; si un valor no encaja, muestra un error concreto en vez de inventar un resultado.
- Todo se calcula en el dispositivo, sin red.
- **Guardar como waypoint** abre el formulario con las coordenadas del resultado actual.

### Waypoints

- Guarda nombre, notas opcionales y coordenadas. La tabla `waypoints` está en Room.
- Alta desde el conversor, desde la ubicación actual o escribiendo las coordenadas a mano.
- Lista con búsqueda por nombre o notas, orden por fecha o nombre, edición y borrado con confirmación.
- Detalle con decimal y GMS, distancia y rumbo desde la ubicación actual, copiar cada formato y compartir un enlace `geo:0,0?q=lat,lon(nombre)`.
- **QR** del enlace con ZXing; se puede ver en pantalla o compartir como imagen.
- Sin permiso de ubicación se pueden crear y editar waypoints; solo faltan distancia y rumbo.

### Mapa sin conexión

- Mapa con **osmdroid 6.1.20** y teselas Mapnik de OpenStreetMap, centrado en la ubicación actual o en la última conocida.
- Botones de **mi ubicación**, acercar y alejar, más barra de escala. La atribución a OpenStreetMap queda visible.
- **Caché privada de teselas** de hasta 100 MB: lo ya visitado se ve sin datos. Si no hay conexión, aparece un aviso.
- Selector de waypoint guardado, marca en el mapa y distancia y rumbo en vivo.
- **Ir a este waypoint** desde el detalle abre el mapa con ese punto ya elegido.

### Brújula y medidas

- **Flecha** desde tu ubicación al waypoint, orientada con `TYPE_ROTATION_VECTOR` y respaldo de acelerómetro y magnetómetro.
- Si el móvil no tiene brújula, el mapa queda con el **norte arriba**, se oculta la flecha y la pantalla lo explica.
- **Medir distancia**: toca el mapa para añadir puntos y lee la longitud total en metros o kilómetros.
- **Medir área**: añade al menos tres puntos, cierra el polígono y lee la superficie en m², hectáreas o km².
- **Deshacer** quita el último punto. **Borrar** limpia toda la medida.
- La matemática de distancias y áreas está en un archivo puro y tiene pruebas JVM.

> 🔒 **Privacidad:** el conversor y las medidas no usan la red. El mapa solo pide las teselas que ves a OpenStreetMap; la ubicación se queda en el móvil y no se envía a ningún servidor propio.

---

## 📐 Sensores

Cuatro herramientas para medir con los sensores del móvil. Funcionan sin conexión y no hay servicios ni notificaciones nuevas.

| Herramienta | Qué hace | Persistencia |
| --- | --- | --- |
| **Nivel de burbuja** | Inclinación con la gravedad, burbuja, cero guardado y aviso al centrar | DataStore |
| **Altímetro y barómetro** | Presión, altitud, tendencia, gráfica e historial de lecturas | Room + DataStore |
| **Velocímetro HUD** | Velocidad por GPS, máximos, distancia, espejo y pantalla encendida | DataStore |
| **Afinador** | Nota, cents, aguja, referencia A4, guitarra y bajo | DataStore |

### Nivel de burbuja

- Burbuja circular con `TYPE_GRAVITY` y respaldo de `TYPE_ACCELEROMETER`. Cruces, círculo central y zona de tolerancia.
- Lectura de los ejes **X** e **Y** y de la **inclinación total** en grados.
- **Sensibilidad y amortiguación** por niveles; el centro exige más precisión al subir el nivel.
- **Calibrar aquí** guarda la posición actual como cero en DataStore; **Restablecer cero** vuelve al móvil plano.
- Aviso **«¡Centrado!»** con texto y color, pitido corto y vibración al entrar en el centro, con interruptor. Sin acelerómetro, aviso claro y pantalla inerte.

### Altímetro y barómetro

- Presión con `TYPE_PRESSURE` en **hPa y mmHg**.
- **Altitud barométrica** con referencia al nivel del mar ajustable (1013,25 hPa por defecto) y botón para volver al valor estándar.
- **Tendencia** de los últimos 15 minutos con flecha y texto: sube, baja, estable o caída rápida (posible tormenta), con la tasa en hPa/h.
- **Gráfica** de la presión de los últimos 15 minutos con Canvas y escala automática.
- **GPS opcional**: altitud del GPS al lado y botón **Ajustar referencia con el GPS**. Sin permiso o sin señal, el barómetro sigue funcionando.
- **Historial**: guardar ahora con nota opcional y toma automática cada 30 s. Lista con borrado por lectura y borrado total con confirmación. Room 16.

### Velocímetro HUD

- Velocidad por GPS con `LocationManager`; si el proveedor no la da, se calcula con la distancia y el tiempo y se suaviza con media móvil.
- Cifra grande en **km/h o mph**, con selector guardado en DataStore.
- **Máximo, media y distancia** del viaje, con botón de reiniciar.
- **Pantalla encendida**, **orientación apaisada** y **modo espejo** para el parabrisas, guardados en DataStore.
- Estado de la señal (buscando, buena o débil) con precisión en metros. Se para al salir.

### Afinador

- Captura con `AudioRecord` mono a 44,1 kHz y permiso `RECORD_AUDIO` como el sonómetro. El micrófono se libera al parar o salir.
- **Detección de tono propia** (YIN simplificado) con umbral de volumen y de confianza; de 82 Hz a 2 kHz.
- Nota y octava, frecuencia y **desviación en cents**, con aguja de −50 a +50.
- **«Afinado»** dentro de ±5 cents con icono y texto, no solo color.
- Referencia **A4 de 415 a 466 Hz** (440 por defecto) en DataStore.
- Modos **cromático, guitarra y bajo**, con las cuerdas y la más cercana, barra de volumen e iniciar/parar.

> 🔒 **Privacidad:** los sensores se leen solo mientras su pantalla está abierta. El afinador no guarda audio y el altímetro no guarda ubicaciones, solo presión, altitud y nota. Todo queda en el móvil.

---

## 🔤 Texto y datos

Ocho utilidades locales, sin permisos y sin conexión. Cada pantalla tiene su botón de copiar y funciona en tema claro y oscuro.

| Herramienta | Qué hace |
| --- | --- |
| **Base64 y URL** | Base64 estándar o URL-safe, con o sin relleno; componentes o query de URL; intercambio de entrada y salida |
| **Hashes y HMAC** | MD5, SHA-1, SHA-256, SHA-512 en hex o Base64, más HMAC-SHA256 con clave opcional |
| **JWT** | Decodifica cabecera y payload, muestra `exp`, `iat` y `nbf` como fechas y avisa si está caducado |
| **JSON** | Formatea con 2 o 4 espacios, minifica y valida con línea, columna y posición |
| **Contraseñas** | Longitud 8-64, juegos de caracteres, exclusión de `0O1lI`, frases, entropía y fortaleza con `SecureRandom` |
| **UUID** | Genera uno o varios UUID v4 y los copia juntos |
| **Lorem ipsum** | Párrafos, frases o palabras, con inicio clásico opcional |
| **Contador de texto** | Caracteres con y sin espacios, palabras, líneas y tiempo de lectura a 200 ppm |

> ⚠️ **JWT:** la utilidad **no verifica la firma**. Solo decodifica el contenido; un token puede leerse aunque su firma no sea válida.

---

## 📏 Límites reales

Cada herramienta explica en pantalla qué se degrada, pero aquí está todo junto.

### Analizador de red

Solo IPv4 y hosts que respondan a ping; la tabla ARP puede estar vacía en Android 10+ o ROMs que la restringen; AP isolation deja solo al gateway; redes mayores que /24 se recortan; MAC aleatoria por red; hostnames y tipo son aproximados; la tabla OUI local no consulta Internet.

### Test de velocidad

Depende de la red, del servidor y de la carga del momento; **no es comparable con Ookla**; gasta datos de tu tarifa (ver consumo arriba).

### Lector WiFi

Con la ubicación apagada el SSID llega vacío y la red sale como «Red oculta»; `DhcpInfo` está obsoleto desde Android 12, así que el servidor DHCP puede faltar; el estándar solo existe desde Android 11; ancho y canal se infieren; la distancia no tiene en cuenta muros; en datos móviles o Ethernet no hay SSID, canal ni señal; los routers mesh pueden usar BSSID distinto por banda.

### Bluetooth

- El RSSI depende de la orientación, el cuerpo, la funda y los obstáculos: es una **pista de cercanía**, no una distancia.
- Muchas etiquetas usan **MAC privada rotativa**, así que cada anuncio puede parecer un dispositivo nuevo y el buscador puede dejar de coincidir.
- Sin acelerómetro no hay evidencia de movimiento y la puntuación máxima baja.
- `isMultipleAdvertisementSupported` puede devolver `false` incluso en móviles capaces de anunciar.
- El detector es una **heurística**: no prueba que alguien te siga. No sustituye a revisar bolsillos, bolso, coche y funda.

### NFC

El emulador es solo Type 4 sobre ISO-DEP: no clona tarjetas de hotel, portal, gimnasio ni transporte, y no sirve para pagos. Hay que mantener el móvil a pocos centímetros del lector. Escribir y emular no se pueden usar a la vez.

### Códigos

El PNG guardado no se borra al borrar la entrada del historial. ZXing necesita contraste y foco: códigos curvados, brillantes o muy pequeños pueden no leerse.

### Cálculo y medición

- El sonómetro es **orientativo**: depende del micrófono, del AGC del móvil y de la funda. La calibración solo acerca la lectura a otro medidor, no la convierte en una medida certificada.
- El medidor de luz depende de la orientación del sensor y de las sombras; la tabla de referencia es una ayuda, no un luxómetro calibrado.
- El generador de tonos no sustituye a un equipo de medida. Un volumen alto durante mucho tiempo daña el oído y el altavoz.

### Mapas y GPS

- La caché guarda solo las teselas que ya viste; no descarga zonas completas. Sin conexión y sin caché, el mapa queda vacío, pero los marcadores, las medidas y la flecha siguen funcionando.
- La brújula depende del magnetómetro: cerca de imanes, altavoces, coches o estructuras metálicas la flecha se desvía. Hay que calibrar en ocho si la precisión baja.
- Sin brújula no hay flecha orientada; el mapa queda con el norte arriba y la pantalla lo avisa.
- Las distancias usan la fórmula de Haversine y el área una proyección local. En zonas muy grandes o con relieves extremos el área es aproximada.

### Sensores

- El **nivel de burbuja** mide la gravedad, no la superficie: el móvil debe estar apoyado y quieto. La calibración solo toma el cero actual; no corrige una superficie torcida.
- La **altitud barométrica** depende del tiempo: la presión cambia y la cifra deriva. La referencia y el GPS sirven para corregirla, pero no sustituyen a un altímetro calibrado.
- La **tendencia** necesita varios minutos de muestras y es una pista del tiempo, no un pronóstico.
- El **velocímetro** usa el GPS: tarda unos segundos en aparecer y falla entre edificios o en túneles. No sustituye al cuentakilómetros del coche.
- El **afinador** es sensible al ruido y al micrófono del móvil; las notas muy graves del bajo pueden costar más. La detección es una ayuda para afinar de oído, no un instrumento de laboratorio.
- El MGRS y el UTM usan WGS84. Cerca de los polos y en zonas especiales pueden aparecer avisos o límites.

### Audio

- La antorcha no existe en todos los móviles y algunos fabricantes limitan su encendido intermitente; el sonido sigue funcionando.
- Un volumen alto durante mucho tiempo daña el oído y el altavoz. Las herramientas de emergencia no sustituyen a un aviso real a los servicios de emergencia.

### Documentos

- **Sin OCR**: el PDF guarda imágenes, no texto buscable. El nombre y la búsqueda son locales.
- La detección de esquinas es sencilla: busca la zona clara más grande y no corrige el giro. El usuario mueve las esquinas si falla.
- Máximo 10 páginas por documento y 2480 px de ancho; a más resolución, más peso. Abrir el PDF necesita un lector instalado.

### Diagnóstico del dispositivo

- La **capacidad de diseño** de la batería no está en la API: se estima con el contador de carga. Los **ciclos** solo existen desde Android 14 y la salud depende del fabricante.
- Las **frecuencias por núcleo** se leen de `/sys`; si el fabricante las oculta, se dice «No disponible».
- El **benchmark** es una sola pasada y no es científico: temperatura, ahorro de energía y apps en segundo plano cambian la nota.
- **Exportar APK** copia el APK base; las apps con splits pueden no funcionar solas y algunas no exponen su APK. El APK exportado es solo para uso propio.
- `QUERY_ALL_PACKAGES` solo sirve para listar todas las apps en Android 11+; sin él, la lista puede quedar incompleta.

### Brújula y ruta

- La brújula depende del magnetómetro: cerca de imanes, altavoces, coches o estructuras metálicas el rumbo se desvía. Hay que calibrar en ocho si la precisión baja.
- Sin permiso de ubicación no hay declinación magnética y solo se muestra el **norte magnético**.
- El GPS pierde precisión entre edificios, en túneles, con mal tiempo o bajo árboles; el filtro descarta los fixes peores de 30 m y los saltos imposibles, pero no inventa señal.
- El mapa necesita conexión para las teselas de OpenStreetMap; la caché es privada y limitada. La atribución a OpenStreetMap es obligatoria y está visible.
- La grabación consume batería y los resultados dependen del móvil. Las estadísticas usan el tiempo entre puntos: con pocos fixes o huecos largos, la velocidad y el ritmo son aproximados.
- El snap a vías está apagado y **no se ejecuta** desde ningún flujo normal: no hay peticiones ni trabajo en segundo plano. Solo se activaría tras una acción explícita y con conexión.

---

## 📤 Exportar a CSV y GPX

Hay botón de exportación en: historial de red, historial de velocidad, monitor de estabilidad, bufferbloat, historial NFC, pestaña **Escaneados** de Códigos y **detalle de ruta** (GPX y CSV).

- Escribe el archivo en la caché de la app (`exports/`) y abre el selector del sistema con `FileProvider` (autoridad `com.alexandersv010.asvtools.fileprovider`, permiso temporal de lectura).
- Solo se comparte el archivo exportado: nunca el resto de la caché.
- En las rutas, además, **Guardar en Descargas** escribe en `Download/AsvTools` con MediaStore (sin permiso en Android 10+).

| Historial | Columnas |
| --- | --- |
| Red | `escaneo_id`, `fecha`, `red`, `puerta_de_enlace`, `ip_local`, `subred`, `duracion_ms`, `dispositivos`, `ip`, `mac`, `nombre`, `fabricante`, `tipo`, `primera_vez`, `ultima_vez`, `tiempo_respuesta_ms` |
| Velocidad | `test_id`, `fecha`, `ping_ms`, `jitter_ms`, `descarga_mbps`, `descarga_pico_mbps`, `subida_mbps`, `subida_pico_mbps`, `servidor`, `error` |
| NFC | `etiqueta_id`, `fecha`, `origen`, `tipo`, `resumen`, `uid`, `tecnologias`, `capacidad_bytes`, `escribible`, `contenido` |
| Códigos escaneados | `codigo_id`, `fecha`, `formato`, `tipo`, `valor` |
| Ruta (CSV) | `timestamp`, `latitud`, `longitud`, `altitud`, `velocidad`, `precisión` |
| Ruta (GPX 1.1) | `trkpt` con `ele`, `time` y extensiones `asv:speed` y `asv:accuracy` |

Si la escritura falla, la pantalla muestra «No se pudo exportar el CSV. Inténtalo de nuevo.» y no hay crash.

---

## 🔐 Permisos y por qué

| Permiso | Para qué |
| --- | --- |
| `ACCESS_NETWORK_STATE` | Saber si hay red y de qué tipo (WiFi, datos, Ethernet) |
| `ACCESS_WIFI_STATE` | Leer el estado y los datos de la WiFi |
| `CHANGE_WIFI_STATE` | Lanzar escaneos de redes WiFi cercanas |
| `CHANGE_WIFI_MULTICAST_STATE` | Recibir mDNS/SSDP en la red local |
| `INTERNET` | Test de velocidad, DNS, escáner de puertos, whois, IP pública y consultas HTTPS |
| `READ_PHONE_STATE` | Tipo de red (2G/3G/4G/5G) en calidad por operador; es opcional |
| `ACCESS_FINE_LOCATION` | Escanear WiFi en Android 12 y anteriores, leer el SSID, conservar beacons BLE sin `neverForLocation` y grabar rutas con el GPS |
| `ACCESS_COARSE_LOCATION` | Apoyo a la ubicación aproximada |
| `NEARBY_WIFI_DEVICES` | Escanear WiFi en Android 13+ sin ubicación (`neverForLocation`) |
| `PACKAGE_USAGE_STATS` | Consumo de datos por app; es un permiso especial que se concede en «Acceso de uso» |
| `QUERY_ALL_PACKAGES` | Listar todas las apps instaladas en Android 11+ para exportar su APK y revisar permisos; solo en la pantalla de diagnóstico, en local |
| `BLUETOOTH` / `BLUETOOTH_ADMIN` | Escanear BLE en Android 6-11 (`maxSdkVersion="30"`) |
| `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT` | Buscar y leer dispositivos BLE en Android 12+, sin `neverForLocation` |
| `BLUETOOTH_ADVERTISE` | Emitir beacons en Android 12+ |
| `POST_NOTIFICATIONS` | Notificación del monitor de estabilidad y aviso del detector en Android 13+ |
| `FOREGROUND_SERVICE` | Mantener el monitor de estabilidad en primer plano |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Declarar el uso especial del servicio |
| `FOREGROUND_SERVICE_LOCATION` | Mantener la grabación de la ruta con la pantalla apagada |
| `NFC` | Leer, escribir y emular Type 4 (`uses-feature` opcional) |
| `CAMERA` | Leer QR y barras, escanear documentos y usar la antorcha de audio (`uses-feature` opcional) |
| `VIBRATE` | Vibración corta al detectar un código y al buscar por señal |
| `WRITE_EXTERNAL_STORAGE` | Guardar PNG en `Pictures/AsvTools` y GPX/CSV en `Download/AsvTools` solo hasta Android 9 (`maxSdkVersion="28"`) |
| `RECORD_AUDIO` | Sonómetro, afinador y test de micrófono; solo se pide al abrir esas herramientas |

- Los permisos se piden con un helper reutilizable (`core/permissions`) y siempre tras un diálogo que explica el motivo.
- El analizador de red funciona aunque se denieguen: el SSID aparece como «WiFi» y la MAC/hostname pueden faltar.
- El lector WiFi sí los necesita: sin permiso o con la ubicación apagada las redes salen sin nombre, con botón para revisar permisos o abrir la ubicación.
- La cámara es opcional: sin ella, el lector lo explica y permite abrir el historial.
- El micrófono y el sensor de luz son opcionales (`uses-feature` con `required="false"`): la app se instala sin ellos y las demás herramientas siguen funcionando.
- En Android 10+ el PNG se guarda con MediaStore **sin** permiso de almacenamiento.

---

## 🛡️ Seguridad de red: sin tráfico en claro

La 1.1.0 **retiró** `android:usesCleartextTraffic="true"` del manifiesto.

- Los servidores de velocidad incluidos usan **solo HTTPS**.
- DoH usa TLS; mDNS/SSDP son multidifusión local y el escáner de puertos no habla HTTP.
- Los servidores personalizados del test de velocidad deben ser **HTTPS**: no se admite `http`.
- No hay `networkSecurityConfig` porque no hay dominios HTTP concretos que permitir.

---

## 🖼️ Cómo se ve

Sin capturas inventadas: descripción de cada pantalla.

| Pantalla | Qué muestra |
| --- | --- |
| **Hub** | Cuadrícula de tarjetas con estado real: «Último escaneo: hace 2 h · 7 dispositivos», «Último test: 320,4 ↓ / 120,1 ↑ Mbps · hace 5 min», «Red actual: Casa · señal buena». Pie con pista y versión |
| **Analizador** | Resumen de la red, botón de escanear, progreso y lista con icono, IP, fabricante y tipo. Historial con comparar y exportar |
| **Test de velocidad** | Velocímetro grande, fases (Latencia → Descarga → Subida), botón Iniciar/Cancelar y tarjeta con ping, jitter, descarga, subida, servidor y fecha |
| **WiFi** | Ficha de la red conectada, lista de redes con barras, filtros, agrupación mesh, gráfico de congestión y detalle |
| **Herramientas de Red** | Índice de **21 herramientas en cinco grupos**. WiFi con ficha y barras; velocidad con velocímetro; alertas con equipos y avisos; consumo con barras por app; IP pública con ficha; whois y DNS con resultados; subred con máscara; traceroute con saltos y MTU; WoL con equipos; ping a juegos con tabla; monitor con umbrales; operador con gráfica; cobertura por habitaciones con colores; puertos propios con tabla |
| **NFC** | Índice de tres herramientas. Lector con ficha y registros; escritor con formulario, NDEF y confirmación; emulador con contenido y «esperando un lector…» |
| **Códigos** | Lector con cámara, recuadro y linterna; generador con ocho formularios, corrección y vista previa; historial con pestañas |
| **Imágenes y privacidad** | Índice de cuatro herramientas. Metadatos con ficha, casillas y tamaño antes/después; compresión con controles, peso estimado y vista previa; hashes con dos huecos, progreso y resultado; 2FA con tarjetas, código grande y cuenta atrás |
| **Cálculo y medición** | Índice de cuatro herramientas. Calculadora con pestañas y teclado numérico; sonómetro con número grande, gráfica de 30 s y calibración; luz con lux, gráfica y tabla; generador con pestañas de tono, ruido y barrido, deslizador y botón grande de iniciar/parar |
| **Mapas y GPS** | Índice de tres herramientas. Conversor con campos y resultados en cinco formatos; lista de waypoints con búsqueda y detalle con distancia, enlace y QR; mapa con selector de waypoint, flecha, distancia y rumbo, y controles de medida |
| **Sensores** | Índice de cuatro herramientas. Burbuja con círculo y lecturas; altímetro con altitud, presión, tendencia y gráfica; velocímetro con cifra grande, totales y ajustes; afinador con nota grande, aguja, volumen y cuerdas |
| **Texto y datos** | Ocho tarjetas; cada pantalla con entrada, opciones y resultado con copiar. JWT y JSON con tarjetas separadas |
| **Bluetooth** | Índice de cinco herramientas. Detector con ciclos, puntuaciones y pistas; inspector con MTU y árbol; emulador con bytes y estado de emisión |
| **Brújula y ruta** | Brújula con rosa, rumbo, precisión, inclinación y declinación. Rastreador con mapa, métricas en vivo, ajustes de filtro/snap, historial y detalle con dos gráficas y exportación |
| **Hub** | Cabecera compacta, buscador de las 70 herramientas, favoritas, 5 recientes, 14 secciones plegables y modo Ordenar con arrastre, flechas y restablecer |
| **Ajustes** | Aspecto (tema, letra y orden de secciones), Uso (historial, favoritas y recientes), Almacenamiento (caché), Privacidad y Acerca de |

---

## 🔨 Cómo compilar

| Requisito | Versión |
| --- | --- |
| JDK | 17 |
| Android Studio | Ladybug o posterior |
| SDK de Android | Platform 35, Build-Tools 35, Platform-Tools |
| Gradle | 8.11.1 (wrapper incluido) |

```bash
./gradlew assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest  # 486 pruebas JVM
./gradlew assembleRelease    # R8 + shrinkResources; sin keystore sale sin firmar
```

El release usa las reglas de `app/proguard-rules.pro` que protegen Room, Hilt y las rutas `@Serializable`. Sin keystore, el APK sale en `app/build/outputs/apk/release/app-release-unsigned.apk`.

---

## 🔏 Firma y release

El repositorio **nunca** contiene keystores ni contraseñas. La firma es opcional: sin datos, el release se genera sin firmar y todo compila.

### Firmar en local

```bash
keytool -genkeypair -v -keystore release.jks -alias asvtools \
  -keyalg RSA -keysize 4096 -validity 10000
```

Crea `keystore.properties` en la raíz (ya está en `.gitignore`):

```properties
storeFile=release.jks
storePassword=TU_CONTRASEÑA
keyAlias=asvtools
keyPassword=TU_CONTRASEÑA
```

```bash
./gradlew assembleRelease
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

### Firmar en GitHub Actions

El workflow `build-apk.yml` exige los secretos en los **tags `v*`**: decodifica el keystore, lo pasa a Gradle, verifica la APK, la renombra a `AsvTools-{versión}.apk` y la adjunta al Release.

| Secreto | Valor |
| --- | --- |
| `SIGNING_KEY_BASE64` | El keystore `release.jks` en base64 |
| `SIGNING_STORE_PASSWORD` | La contraseña del keystore |
| `SIGNING_KEY_ALIAS` | El alias de la clave (`asvtools`) |
| `SIGNING_KEY_PASSWORD` | La contraseña de la clave |

```bash
base64 -w0 release.jks > release.jks.b64
gh secret set SIGNING_KEY_BASE64 < release.jks.b64
gh secret set SIGNING_STORE_PASSWORD
gh secret set SIGNING_KEY_ALIAS
gh secret set SIGNING_KEY_PASSWORD
rm release.jks.b64   # contiene la clave privada: no se commitea nunca
```

Si faltan los secretos en un tag, el workflow **falla a propósito**: no publica un release sin firmar. En `main` sin secretos sube el release sin firmar como artifact y sigue en verde.

---

## ➕ Cómo añadir una herramienta nueva en 5 pasos

1. Crea su paquete en `feature/` con pantalla (y ViewModel si tiene estado).
2. Declara su ruta `@Serializable` en `core/navigation/AsvToolsDestinations.kt`.
3. Añade el destino al `NavHost` de `core/ui/AsvToolsApp.kt`.
4. Añade un `Tool` a `ToolRegistry` con id, textos, icono y ruta: aparece sola en el hub.
5. Añade textos a `res/values/strings.xml` y, si tiene estado, un `HubToolStatus`. Si tiene historial, exporta su CSV con `CsvShareManager`.

---

## 🗂️ Estructura de paquetes

<details>
<summary>Árbol de <code>app/src/main/java/com/alexandersv010/asvtools/</code></summary>

```
├── AsvToolsApplication.kt        Application con Hilt
├── MainActivity.kt               Actividad única; splash y tema global
├── core/                         Código compartido
│   ├── content/                  URL y vCard compartidos, y bandeja de archivos recibidos
│   ├── export/                   CSV, FileProvider y compartir
│   ├── navigation/               Rutas tipadas @Serializable
│   ├── permissions/              Permisos + helper
│   ├── theme/                    Colores, tipografía, tema y modo
│   ├── tools/                    Tool + ToolRegistry (registro del hub)
│   └── ui/                       Navegación, tiempo relativo y helpers
├── feature/
│   ├── hub/                      Hub: estado real, tarjeta y pie
│   ├── networkscan/              Analizador de red
│   ├── speedtest/                Test de velocidad
│   ├── wifi/                     Lector WiFi
│   ├── networktools/             WiFi, velocidad, alertas, datos, IP, whois, DNS, subred,
│   │                             traceroute, WoL, juegos, monitor, operador, cobertura y puertos
│   ├── bluetooth/                scanner, tracker, finder, gatt, beacon
│   ├── compass/                  Brújula y ruta
│   │   ├── Compass*              Sensores, rosa, declinación y ajustes
│   │   └── route/                Grabación, estadísticas y exportación
│   │       ├── route/ui/         Mapa osmdroid y puntos
│   │       ├── route/processing/ Kalman, estadísticas, GPX/CSV y Valhalla
│   ├── nfc/                      reader, writer, emulator
│   ├── codes/                    scanner, generator, history
│   ├── images/                   Limpiar metadatos y compresión; catálogo de la sección
│   ├── maps/                     Mapas y GPS: conversor, waypoints y mapa sin conexión
│   │   ├── coordinates/          Conversor decimal, GMS, GDM, UTM y MGRS
│   │   ├── waypoints/            Room, lista, detalle, geo: y QR
│   │   └── offline/              osmdroid, brújula al waypoint y medidas
│   ├── sensors/                  Sensores: burbuja, altímetro, velocímetro y afinador
│   │   ├── bubble/               Nivel de burbuja, cero en DataStore y aviso
│   │   ├── altimeter/            Barómetro, altitud, tendencia y Room 16
│   │   ├── speedometer/          Velocímetro HUD por GPS
│   │   └── tuner/                AudioRecord, YIN simplificado y cuerdas
│   ├── filehash/                 Comparador por hash en streaming
│   ├── totp/                     Base32, parser otpauth, RFC 6238 y cifrado Keystore
│   ├── calc/                     Cálculo y medición: calculadora, sensores y audio
│   │   ├── Calculator*           Calculadora multiuso, lógica pura y ajustes
│   │   ├── sound/                Sonómetro: AudioRecord, dB y estadísticas
│   │   ├── light/                Medidor de luz: TYPE_LIGHT, lux y estadísticas
│   │   └── tone/                 Tonos, ruido y barrido con AudioTrack
│   └── texttools/                codec, hash, jwt, json, password, uuid, lorem, counter
├── settings/                     Ajustes generales: tema, letra, caché, privacidad y versión
└── data/                         Persistencia local
    ├── di/                       Módulos de Hilt
    ├── local/                    Room, DAO y entidades
    └── repository/               Repositorios con Flow
```

</details>

Recursos: textos en `values/strings.xml`, temas en `values/` y `values-night/`, colores de icono y splash en `values/colors.xml`, tabla OUI en `res/raw/oui_prefixes.json`, icono adaptativo y `res/xml/file_paths.xml` para FileProvider.

**Arquitectura**

| Pieza | Cómo |
| --- | --- |
| Patrón | MVVM con `StateFlow<UiState>` y `collectAsStateWithLifecycle()` |
| Inyección | Hilt; repositorios y escaneo inyectables desde `data/di` |
| Persistencia | Room para historiales y rutas; DataStore para tema, servidores, NFC, beacon y ajustes de ruta |
| Concurrencia | Corrutinas con `Semaphore` para pings y resoluciones |
| Navegación | Rutas tipadas `@Serializable` con Navigation Compose |

**Dependencias principales**

| Librería | Versión | Uso |
| --- | --- | --- |
| Kotlin | 2.1.0 | Lenguaje y corrutinas |
| Compose BOM | 2025.01.00 | UI Material 3, Canvas de gráficas y rosa de la brújula |
| Hilt | 2.53 | Inyección de dependencias |
| Room | 2.6.1 | Historiales, rutas y puntos |
| Navigation Compose | 2.8.5 | Rutas tipadas `@Serializable` |
| DataStore Preferences | 1.1.1 | Tema, letra, orden del hub, servidores, ajustes de ruta, calculadora y tonos |
| **androidx.work** | **2.9.1** | Monitor de velocidad programado con WorkManager (sin cuentas ni servicios) |
| **osmdroid** | **6.1.20** | Mapas OpenStreetMap del rastreador y del mapa sin conexión (Apache 2.0, sin clave de API) |
| CameraX | 1.4.1 | Vista previa del lector de códigos |
| ZXing core | 3.5.3 | Decodificación de QR y barras |
| **androidx.exifinterface** | **1.3.7** | Lectura y limpieza de metadatos EXIF de las fotos |
| Accompanist Permissions | 0.37.0 | Helper de permisos |
| kotlinx.serialization | 1.7.3 | Rutas de navegación |
| JUnit | 4.13.2 | Pruebas JVM de GPX/CSV, estadísticas, Kalman, TOTP, hashes, calculadora, audio, coordenadas, waypoints, medidas y sensores |

---

## 🗄️ Esquema de Room (versión 22)

<details>
<summary>Tablas y migraciones</summary>

| Tabla | Contenido |
| --- | --- |
| `scans` | `id`, `timestamp`, `networkName`, `gatewayIp`, `localIp`, `subnetPrefix`, `deviceCount`, `durationMs` |
| `devices` | `id`, `scanId` (FK en cascada), `ip`, `mac`, `hostname`, `vendor`, `deviceType`, `isOnline`, `firstSeen`, `lastSeen`, `responseTimeMs` |
| `speed_test_results` | `id`, `timestamp`, `pingMs`, `jitterMs`, `downloadMbps`, `downloadPeakMbps`, `uploadMbps`, `uploadPeakMbps`, `serverUrl`, `error` |
| `stability_sessions` | Sesión del monitor de estabilidad |
| `stability_samples` | Muestras de latencia, pérdida y jitter |
| `bufferbloat_results` | Latencia base, bajo carga, nota A-F y fecha |
| `nfc_tags` | `id`, `timestamp`, `type`, `summary`, `content`, `technologies`, `capacityBytes`, `isWritable`, `uid`, `origin` |
| `qr_scans` | `id`, `timestamp`, `format`, `value`, `detectedType` |
| `qr_generated` | `id`, `timestamp`, `type`, `label`, `value`, `errorCorrection` |
| `bt_devices` | `address` (PK), `name`, `type`, `firstSeen`, `lastSeen`, `maxRssi`, `avgRssi`, `manufacturer`, `isFavorite` |
| `bt_sightings` | `id`, `address` (FK en cascada), `timestamp`, `rssi` |
| `bt_ignored` | `address` (PK), `label`, `createdAt` |
| `bt_watch_sessions` | `id`, `address`, `label`, `startedAt`, `endedAt`, `scanSessions`, `presentMs`, `meanRssi`, `maxRssi`, `lastSeen`, `sampleCount`, `movementHits`, `movementWindows` |
| `routes` | `id`, `name`, `startedAt`, `endedAt`, `durationMs`, `movingDurationMs`, `distanceMeters`, `elevationGainMeters`, `elevationLossMeters`, `maxSpeedMps`, `averageSpeedMps`, `currentSpeedMps`, `bestPaceMps`, `minAltitudeMeters`, `maxAltitudeMeters`, `averageAccuracyMeters`, `signalLostMs`, `signalLostPercent`, `pointCount` |
| `route_points` | `id`, `routeId` (FK en cascada), `pointIndex`, `latitude`, `longitude`, `altitude`, `accuracy`, `speedMps`, `bearing`, `timestamp`, con índices por `routeId` y `timestamp` |
| `totp_accounts` | `id`, `emisor`, `cuenta`, `secretoCifrado` (AES-GCM), `iv`, `digitos`, `periodo`, `algoritmo`, `orden`, `creado` |
| `waypoints` | `id`, `name`, `notes`, `latitude`, `longitude`, `createdAt`, `updatedAt` |
| `pressure_readings` | `id`, `pressureHpa`, `altitudeM`, `note`, `recordedAt` |
| `network_known_devices` | `deviceKey` (PK), `name`, `ip`, `mac`, `vendor`, `deviceType`, `firstSeen`, `lastSeen`, `seenCount`, `isKnown` |
| `network_sightings` | `id`, `deviceKey` (FK en cascada), `ip`, `seenAt` |
| `wol_devices` | `id`, `name`, `mac`, `broadcast`, `port`, `createdAt`, `updatedAt` |
| `speed_schedules` | `id`, `label`, `mode`, `intervalHours`, `hourOfDay`, `minuteOfHour`, `thresholdDownloadMbps`, `thresholdUploadMbps`, `thresholdPingMs`, `enabled`, `createdAt` |
| `speed_schedule_results` | `id`, `scheduleId` (FK en cascada), `scheduleName`, `timestamp`, `downloadMbps`, `uploadMbps`, `pingMs`, `jitterMs`, `failed`, `errorText`, `thresholdCrossed`, `thresholdText` |
| `carrier_quality_samples` | `id`, `operator`, `roaming`, `networkType`, `latencyMs`, `jitterMs`, `lossPercent`, `downMbps`, `createdAt` |
| `wifi_rooms` | `id`, `name`, `createdAt` |
| `wifi_room_scans` | `id`, `roomId` (FK en cascada), `ssid`, `bssid`, `rssi`, `channel`, `band`, `createdAt` |
| `tool_history` | `id`, `kind`, `title`, `subtitle`, `timestamp`, `toolId`, con índices por fecha y tipo |
| `scanned_documents` | `id`, `name`, `filePath`, `pageCount`, `sizeBytes`, `createdAt`, con índice por fecha |

**Migraciones**: 2→3, 3→4 y 4→5 añaden las tablas de Herramientas de Red; 5→6 crea `nfc_tags`; 6→7 añade `origin`; 7→8 crea `qr_scans`; 8→9 crea `qr_generated`; 9→10 crea `bt_devices` y `bt_sightings`; 10→11 crea `bt_ignored` y `bt_watch_sessions`; 11→12 crea `routes` y `route_points`; 12→13 añade a `routes` los agregados de estadísticas sin tocar los puntos; 13→14 crea `totp_accounts` con el secreto cifrado y su IV, nunca en claro; 14→15 crea `waypoints` con su índice; 15→16 crea `pressure_readings` para el historial del barómetro. Todas están escritas a mano y registradas en `DatabaseModule`. **No** se usa `fallbackToDestructiveMigration`: los datos se conservan. La **1.9.0** sube a **Room 16** y exporta `16.json`; la **1.10.0** encadena **16→17** (alertas de red), **17→18** (Wake-on-LAN), **18→19** (monitor de velocidad) y **19→20** (calidad por operador y cobertura WiFi); la **1.11.0** añade **20→21** (`tool_history` para el historial global) y **21→22** (`scanned_documents` para los PDF del escáner), y exporta `17.json` a `22.json`. Ninguna migración toca tablas anteriores ni borra datos.

</details>

---

## 🏷️ Versiones

| Versión | Código | Fecha | Contenido |
| --- | --- | --- | --- |
| [**1.12.0**](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.12.0) | 17 | 2026-12-11 | «Más claro y a tu orden»: hub con buscador de las 70 herramientas, favoritas, recientes, secciones plegables y reordenables; sistema visual con tokens y componentes; Ajustes cortos en cinco grupos, tamaño de letra y cada ajuste de herramienta en su herramienta; **Room 22** |
| [1.11.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.11.0) | 16 | 2026-12-11 | Audio (tonos, emergencia y morse), Batería y sistema (carga, pantalla, atajos/widget e historial global), Documentos (escáner a PDF y biblioteca) y Diagnóstico del dispositivo (sensores, batería, hardware, altavoz/micrófono, benchmark y apps); **Room 22** |
| [1.10.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.10.0) | 15 | 2026-12-10 | Red, todo en uno: WiFi y test de velocidad dentro de Herramientas de Red, alertas de red, consumo de datos, IP pública, whois, DNS con propagación, subred, traceroute con MTU, Wake-on-LAN, ping a juegos, monitor de velocidad programado, calidad por operador, cobertura por habitaciones y puertos del propio móvil; **Room 20** |
| [1.9.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.9.0) | 14 | 2026-12-10 | Sensores: nivel de burbuja con calibración y aviso al centrar, altímetro y barómetro con tendencia, gráfica e historial en Room 16, velocímetro HUD con km/h y mph, máximos, distancia y espejo, y afinador con detección de tono propia, cents, referencia A4, guitarra y bajo |
| [1.8.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.8.0) | 13 | 2026-12-09 | Mapas y GPS: conversor decimal/GMS/GDM/UTM/MGRS, waypoints con Room 15, mapa sin conexión con caché de teselas, flecha al waypoint con brújula y medidas de distancia y área |
| [1.7.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.7.0) | 12 | 2026-12-09 | Cálculo y medición: calculadora multiuso de 5 pestañas con tablas de tallas, sonómetro con calibración y gráfica de 30 s, medidor de luz con lux y descripción, generador de tonos 20 Hz–20 kHz, ruido blanco/rosa y barrido con foco de audio; **Room sigue en 14** |
| [1.6.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.6.0) | 11 | 2026-12-08 | Imágenes y privacidad: limpiar metadatos EXIF, redimensionar y comprimir (JPEG/WebP), comparar archivos por hash y códigos 2FA TOTP con secreto cifrado en el Keystore; **Room 14** |
| [1.5.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.5.0) | 10 | 2026-12-08 | Brújula y ruta: brújula de sensores, rastreador GPS con osmdroid, filtro Kalman, estadísticas con gráficas, exportación GPX/CSV y snap a vías opcional; **Room 13** |
| [1.4.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.4.0) | 9 | 2026-12-07 | Bluetooth: escáner BLE, detector de rastreadores, buscador por señal, inspector GATT y emulador de beacons; **Room 11** |
| [1.3.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.3.0) | 8 | 2026-12-07 | Códigos (lector ZXing de 13 formatos + generador) y Texto y datos (8 herramientas); Room 9 |
| [1.2.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.2.0) | 7 | 2026-12-06 | NFC: lector, escritor y emulador Type 4; historial con origen; Room 7 |
| [1.1.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.1.0) | 6 | 2026-12-05 | Herramientas de Red, fuera el tráfico en claro, workflow con APK firmada |
| [1.0.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.0.0) | 5 | 2026 | Analizador de red, test de velocidad y lector WiFi |

El detalle de cada cambio está en el [CHANGELOG](CHANGELOG.md).

---

## ⚖️ Aviso legal

AsvTools es una herramienta para **tu propia red**.

- Escanear puertos o redes ajenas sin permiso puede ser ilegal: no lo hagas.
- El análisis WiFi es pasivo: solo lee lo que el sistema expone, no se conecta a redes ajenas, no captura tráfico ni descifra nada.
- El escáner de puertos y el de mDNS/SSDP solo deben usarse en equipos propios o con autorización expresa.
- El detector de rastreadores es una ayuda heurística, no una prueba ni un sustituto de las autoridades.

Proyecto **privado** de [Alexandersv010](https://github.com/Alexandersv010). Para reportar un fallo, abre una incidencia en el repositorio con la versión, el móvil y los pasos para reproducirlo.

Hecho con cariño para Alexandersv010.
