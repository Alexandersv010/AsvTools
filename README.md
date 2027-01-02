# 🧰 AsvTools

162 herramientas de red, impresoras 3D, STL, salud, NFC, Bluetooth, imágenes, documentos, seguridad, utilidades y clientes en una sola app Android. Funciona sin cuentas, sin anuncios y sin telemetría: los datos y los ajustes se quedan en el dispositivo.

[⬇️ Descargar la última APK](https://github.com/Alexandersv010/AsvTools/releases/latest) · [Versiones publicadas](https://github.com/Alexandersv010/AsvTools/releases) · [Cambios](CHANGELOG.md)

**Requisitos:** Android 8.0 o superior. Gratis, sin cuenta y sin registro. Casi todo funciona sin conexión; solo las herramientas de red, las impresoras 3D por red local y la búsqueda de actualizaciones usan internet.

El inicio reúne las 162 herramientas en 20 secciones: el buscador grande abre una búsqueda a pantalla completa con resultados en vivo y bloque «Ir a una sección»; debajo van «Sigue donde lo dejaste» (hasta tres últimas herramientas abiertas, persistente), Favoritos, las tareas en curso y grupos por intención con chips (Comprobar y medir, Escanear, Crear y convertir, Salud y Sistema) más «Ver las 20 secciones». Las tareas largas (escaneos, test de velocidad, duplicados, STL, exportar APK, imágenes a PDF, actualizaciones) siguen en curso al salir de su herramienta: aparecen como tarjetas con progreso arriba del inicio y como notificación persistente con botón Cancelar, y al tocarlas vuelven a la herramienta. Las herramientas usan cabecera con título grande que se pliega, chip de tarea en curso y, en Calculadora y Conversor de texto, panel de resultado fijo abajo. En **Ajustes → Aspecto → Tema** se elige entre **Luz** (claro con tarjetas blancas), **Cristal** (oscuro con luz tenue y tarjetas translúcidas) y **Sereno** (oscuro sin tarjetas, con líneas finas y más aire); el cambio se aplica al instante. Las secciones con muchas herramientas (Red, Salud, Texto y datos, STL y modelos, Batería y sistema, NFC y Seguridad práctica) pliegan sus grupos en filas con chevrón: se abre un grupo cada vez y las demás quedan como filas finas. El buscador de la sección busca también en los grupos cerrados. También incluye un widget de escritorio redimensionable, con una herramienta grande o una lista de hasta 8 accesos directos.

## 📱 Qué puedes hacer

| Bloque | Herramientas | Para qué sirve |
| --- | --- | --- |
| 📶 Red | 33 | Analizar y probar la red: WiFi, QR de Wi-Fi, distancia al router con Wi-Fi RTT, Wi-Fi Direct y Aware, servicios mDNS, mapa de topología, velocidad, DNS, fuga de IP y DNS, whois, traceroute, Wake on LAN, diagnóstico del router, informe en PDF, cámaras y DLNA |
| 🖨️ Impresoras 3D y STL | 13 | Gestionar impresoras OctoPrint y Klipper/Moonraker, analizar G-code, calcular costes, llevar bobinas de filamento y preparar o reparar modelos STL y 3MF |
| ❤️ Salud | 20 | Deporte, comida y mente y descanso: intervalos, test de reacción, comidas, macronutrientes, respiración, meditación, sueño y más |
| 📡 NFC y Bluetooth | 11 | Leer, escribir (también por lotes) y copiar etiquetas NFC, emular tarjetas, consultar familias RFID y escanear o inspeccionar dispositivos Bluetooth BLE |
| 🖼️ Imágenes y documentos | 14 | Metadatos, compresión, cuentagotas con la cámara, póster en varias hojas, escáner a PDF, utilidades de PDF, imágenes a PDF, lectura y generación de códigos QR y de barras, y escaneo de varios códigos a la vez con cola y validación de IMEI |
| 🛡️ Seguridad | 8 | Auditar apps instaladas, revisar firmas, analizar enlaces, calcular huellas SHA-256, detectar root y ocultar mensajes en imágenes |
| 🧰 Utilidades | 45 | Cuadro de mando, copia de seguridad cifrada, notas, mapa de calor WiFi, duplicados por SHA-256, tablas de taller, texto y datos (con conversor JSON↔CSV, unidades y epoch), diagnóstico del móvil (con historial de carga, comprobador de cargador, avisos y chequeo de segunda mano), sensores (con detector de metales), cálculo (con calculadora financiera, materiales de obra, tabla periódica, estadística y área por GPS), mapas sin conexión (también MBTiles) y audio (con rango auditivo) |
| 👥 Clientes | 5 | Cuentas de cliente, modo entrega de Chromecast, visitas en ficha, recordatorios y presupuestos |

Las 20 secciones del hub son: ❤️ Salud, 📶 Red, 🔤 Texto, 🔧 Diagnóstico, 🛡️ Seguridad, 🔵 Bluetooth, 🖼️ Imágenes, 📈 Sensores, 🔋 Sistema, 📡 NFC, 🧮 Cálculo, 🗺️ Mapas, 🔊 Audio, ▦ Códigos, 🧭 Brújula y ruta, 📄 Documentos, 👥 Clientes, 🧰 Utilidades, 🖨️ Impresoras 3D y 🧊 STL y modelos.

### 📶 Red

- **WiFi y velocidad**: redes cercanas con su banda y filtro de 6 GHz, marca del router, test de velocidad con servidor cercano, historial con gráficas, filtro por red y exportación CSV.
- **QR de Wi-Fi**: genera el texto `WIFI:` con WPA/WEP/abierta y opción de red oculta (`H:true`), guarda PNG, comparte, copia y lee un QR de WiFi desde una imagen para rellenar el formulario.
- **Fuga de IP y DNS**: compara la IP pública en tres servicios, revisa la VPN activa, los DNS del sistema y las respuestas de dos resolvers DoH para avisar de posibles fugas.
- **Wi-Fi RTT y cercanía**: distancia al router con 802.11mc (metros, error estimado y número de medidas) y descubrimiento de dispositivos cercanos con Wi-Fi Direct y Wi-Fi Aware.
- **Servicios mDNS**: explorador aparte del descubrimiento general, con servicios agrupados por tipo (`_ipp`, `_airplay`, `_googlecast`, `_http`), host, puerto y TXT resumido.
- **Mapa de topología**: dibuja el router en el centro y los dispositivos del último escaneo a su alrededor, agrupados por tipo (router, móvil, ordenador, impresora, IoT y desconocido). Al tocar un nodo se ve su ficha y se abren el escáner de puertos, Wake-on-LAN y el analizador de red.
- **Diagnóstico**: DNS, whois, traceroute, Wake on LAN, escáner de puertos con certificado TLS ampliado (versiones 1.2 y 1.3, cadena de confianza, nombre, días para caducar y HSTS), diagnóstico del router (doble NAT, UPnP y prueba de un puerto), monitor de estabilidad y comprobador de portal cautivo (URL de detección del sistema, código HTTP, contenido y aviso de redirección o manipulación).
- **Servicios mDNS**: descubre impresoras, altavoces, televisiones y otros servicios de la red local por multicast DNS, agrupados por tipo, con host, puerto, IPv4 y resumen del TXT; se puede parar en cualquier momento.
- **Analizador de red**: escaneo por fases con progreso y cancelar, tipo probable de cada aparato (router, Chromecast, Apple TV, impresora, NAS, cámara IP, móvil u ordenador), memoria por red con dispositivos nuevos, buscador y filtro.
- **Cámaras y DLNA**: descubre cámaras RTSP/ONVIF y dispositivos DLNA/UPnP en la red local, muestra su ficha y envía contenido a un reproductor compatible.
- **Informe de red en PDF**: vista previa con secciones opcionales y nombre para el encabezado.

### 🖨️ Impresoras 3D y STL

- **Impresoras**: perfiles locales de OctoPrint o Klipper/Moonraker, descubrimiento en la red local y monitor en vivo con estado, progreso, temperaturas, pausa, webcam y avisos al terminar o fallar.
- **G-code y coste**: analizador de G-code desde el móvil o desde una impresora, calculadora de material, luz, máquina y margen con historial y CSV. El QR de Wi-Fi está ahora en Red > Wi-Fi.
- **Bobinas de filamento**: inventario local con marca, material, color, diámetro, pesos, precio y fecha de compra; consumo manual o restado con el peso del analizador de G-code; lectura y escritura de etiquetas NFC OpenSpool.
- **Modelos STL**: visor 3D con medidas y peso estimado; reparar, escalar, girar, cortar y convertir entre STL, 3MF y OBJ.
- **Generadores**: crea STL desde una imagen (litofanía, heightmap, silueta o logo), desde texto, desde un QR en relieve o con piezas paramétricas (caja, tubo, arandela, soporte, llavero, prueba de tolerancias).

### ❤️ Salud

- **Deporte**: temporizador de intervalos (HIIT, Tabata, 4x4), diario de entrenamiento, calculadora de fuerza, metrónomo, test de reacción táctil, prueba de forma física, estiramientos guiados y pausas activas.
- **Comida**: diario de comidas, macros e IMC, lector de códigos de barras, recordatorio de agua, planificador de comidas con lista de la compra, temporizador de ayuno y recetario.
- **Mente y descanso**: respiración guiada, meditación con racha, diario de ánimo, ruido blanco e higiene del sueño.

### 📡 NFC y Bluetooth

- **NFC**: lee, escribe, copia el contenido NDEF entre etiquetas, escribe la misma etiqueta en varias seguidas por lotes (con contador, botón de detener y resumen de escritas, protegidas y fallidas) y emula tarjetas, guarda un historial con buscador y consulta una base offline de familias NFC/RFID (MIFARE, NTAG, DESFire, ISO 15693, FeliCa, EMV y más) con sus riesgos. Las bobinas de filamento están en Impresoras 3D.
- **Bluetooth BLE**: escáner con fabricante y emparejados primero, detector, buscador de dispositivos perdidos, inspector GATT con interpretación de características y anuncio de beacons.

### 🖼️ Imágenes y documentos

- **Imágenes**: metadatos EXIF (con apertura f/1.8 cuando la foto la trae), compresión, cuentagotas con la cámara en HEX/RGB/HSL, hashes, códigos 2FA, conversión de varias imágenes a PDF con orden, tamaño A4 o carta, calidad y hasta 50 páginas, y póster en varias hojas (A4 o carta, rejilla o escala, solape, márgenes, marcas de corte y etiquetas).
- **Documentos**: escáner a PDF con recorte, biblioteca local y utilidades de PDF (unir con orden, separar por páginas o rangos, comprimir y pasar a JPG).
- **Códigos**: lectura de QR y códigos de barras con la cámara, escaneo de **varios códigos a la vez** (en imagen o cámara) con cola, «Copiar todo», «Compartir todo», «Vaciar» y validación Luhn de IMEI de 15 dígitos, y generación de QR y de códigos Code 128, Code 39, EAN-13, EAN-8 e ITF.

### 🛡️ Seguridad

- **Auditoría de apps**: riesgo de 0 a 100, permisos explicados y aviso de instalación fuera de tienda; ficha de cada app con su firma SHA-256, fechas y tamaño.
- **Firmas y enlaces**: apps con el mismo certificado o nombres parecidos marcados para revisar, y análisis de enlaces sin abrirlos con reglas locales y reputación opcional.
- **Archivos y root**: huella SHA-256 de un archivo sin subirlo, historial de análisis y detección de root (Magisk, KernelSU, APatch, SuperSU y otros) con pruebas y explicación.
- **Esteganografía**: oculta un mensaje corto en los píxeles de una imagen, con contraseña opcional (PBKDF2 + AES-GCM), guarda una copia PNG y permite leerla desde la app.

### 🧰 Utilidades

- **Organización**: cuadro de mando con favoritas, recientes, estado de la red, última velocidad y rachas de salud; copia de seguridad cifrada con contraseña; notas rápidas; mapa de calor WiFi; y **duplicados por SHA-256** en una o varias carpetas elegidas con el selector del sistema, agrupados primero por tamaño y luego por hash, con total recuperable, selección que conserva siempre una copia, confirmación antes de borrar y progreso cancelable.
- **Alarma con reto**: alarma o temporizador que solo deja de sonar al escanear el código guardado (QR o Code 128) o al escribir la frase larga elegida; muestra la etiqueta, permite cambiar código y frase, deja guardar, imprimir o compartir la vista previa y respeta el reloj y el volumen de alarma del sistema.
- **Texto y datos**: conversor de texto, Base64, hashes, JWT, JSON, **conversor de datos** (JSON↔CSV con detección de coma o punto y coma, avisos de filas con más o menos columnas y ceros a la izquierda; unidades SI/IEC; epoch ↔ fecha local), generador de contraseñas, UUID, lorem y contador.
- **Diagnóstico y sistema**: sensores, batería, hardware, audio, benchmark, **chequeo de móvil de segunda mano** (almacenamiento, píxeles, sensores y batería con puntuación), apps y permisos, carga con **historial de sesiones** (nivel, duración, enchufe, temperatura máxima, gráficas, filtros semana/mes/todo y CSV) y **comprobador de cargador** (media de las últimas 10 lecturas, pico de la sesión y etiquetas guardadas para comparar), **avisos de carga** (nivel alto, nivel bajo y temperatura alta, con interruptores y notificación con sonido y vibración), pantalla, atajos, widget y analizador de almacenamiento.
- **Cálculo y medida**: calculadora multiuso (propina, porcentajes, regla de tres, unidades y tallas), **calculadora financiera** (interés compuesto y simple con aportes y gráfica de evolución, cuota de préstamo, descuento e IVA configurable, margen y ROI), **materiales de obra** (pintura, baldosas, suelo y hormigón), **tabla periódica offline con moles y disoluciones**, **estadística** (percentiles, regresión lineal y polinómica e histograma), calculadoras de RF y electrónica (longitud de onda, pérdida en espacio libre, dBm y mW, divisor de tensión y resistencia de LED con fórmula y pasos), sonómetro, luxómetro, regla calibrada con DPI o tarjeta y transportador, brújula y rastreador GPS con GPX.
- **Tablas de taller**: roscas métricas y Whitworth con broca recomendada, tacos por tamaño de broca y guía rápida, con buscador.
- **Mapas y sensores**: mapa sin conexión con teselas en caché, **mapa MBTiles** desde archivos `.mbtiles` locales (arrastre, zoom, ubicación y brújula), **área por GPS** para recorrer un perímetro y calcular superficie y perímetro, waypoints y conversor de coordenadas; nivel de burbuja, altímetro, velocímetro, afinador y **detector de metales** con el magnetómetro (magnitud en µT, niveles nada / cerca / muy cerca, umbral ajustable, curva de 60 s, referencia, reinicio y vibración).
- **Audio**: generador de tonos, **rango auditivo** (barrido de tono con volumen limitado y aviso de seguridad), tono de emergencia, morse y analizador de espectro con FFT y escala logarítmica.

### 👥 Clientes

- **Cuentas de cliente**: altas con correo propuesto y contraseña dictable, estados (pendiente, creada, entregada), búsqueda y exportación CSV; las contraseñas se guardan cifradas.
- **Modo entrega**: asistente de cuatro pasos para dejar un Chromecast listo en casa del cliente, con resumen para compartir como texto o QR.
- **Seguimiento**: visitas en la ficha de cada cliente, lista global de visitas y recordatorios con aviso local.
- **Presupuestos y recibos**: datos del negocio, líneas, descuento, IVA configurable, numeración automática, estados y PDF.

## ⬇️ Instalación paso a paso

1. Abre la página de [Releases](https://github.com/Alexandersv010/AsvTools/releases/latest) y descarga la APK más reciente (`AsvTools-<versión>.apk`).
2. Abre el archivo descargado desde las notificaciones o desde Descargas.
3. Si Android lo pide, permite instalar apps desconocidas desde el navegador o el gestor de archivos y vuelve atrás.
4. Acepta el aviso del sistema y pulsa **Instalar**.
5. Si ya tenías una versión anterior, se actualiza encima y conserva tus datos.

Instala solo APKs descargadas de las Releases de este repositorio.

## 🔄 Actualizaciones automáticas

Al abrir la app se comprueba en segundo plano si hay una versión nueva publicada en GitHub, como mucho una vez al día. Si la hay, aparece una tarjeta discreta en el hub.

- La descarga muestra barra de progreso y se puede cancelar (también desde la tarjeta del hub o la notificación). Si ya existe una descarga completa y válida de esa versión, no se repite.
- Antes de instalar, la app comprueba el tamaño, el SHA-256 si la Release lo publica, el nombre de paquete y que la firma sea del mismo certificado que AsvTools.
- Si falta el permiso de «instalar apps desconocidas», la app lo explica y abre el ajuste correspondiente. Android siempre pide confirmación antes de instalar.
- En **Ajustes → Actualizaciones** puedes activar o desactivar la comprobación al iniciar, activar «Solo WiFi», ver el último resultado, usar **Buscar actualización ahora** o ignorar una versión.
- La comprobación es anónima: no hay cuentas ni tokens en la app.

## 🔒 Privacidad y permisos

- **Todo se guarda en el móvil**: ajustes, historiales y datos de cada herramienta, en bases de datos y preferencias locales. La copia de seguridad es opcional, se cifra con una contraseña y se guarda donde tú elijas.
- **Claves sensibles cifradas** con el Android Keystore: la clave de API de las impresoras, las contraseñas de clientes y la clave opcional de VirusTotal.
- **Qué sale a internet y por qué**: solo lo que usas desde las herramientas de Red (WiFi, velocidad, DNS, whois, traceroute, escáner de puertos, diagnóstico, cámaras y DLNA), las impresoras 3D de la red local, la reputación opcional de enlaces si la activas y la consulta anónima a GitHub para buscar actualizaciones. No hay servidores propios, ni anuncios, ni telemetría.
- **Permisos**: se piden cuando usas la función que los necesita (ubicación o dispositivos cercanos para WiFi y Bluetooth, cámara para códigos, micrófono para el sonómetro, notificaciones para avisos y recordatorios, acceso de uso y archivos para el analizador de almacenamiento). El permiso para instalar apps desconocidas solo se usa para las actualizaciones.

## 🛠️ Compilar

Necesitas **JDK 17** y el **SDK de Android 35**.

```bash
./gradlew :app:assembleDebug
```

La APK debug queda en `app/build/outputs/apk/debug/app-debug.apk`.

Para ejecutar las pruebas JVM:

```bash
./gradlew :app:testDebugUnitTest
```

La APK release firmada la genera GitHub Actions (`.github/workflows/build-apk.yml`) al empujar un tag `v*`, usando estos secretos del repositorio: `SIGNING_KEY_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` y `SIGNING_KEY_PASSWORD`. El workflow publica el GitHub Release con la APK firmada y las notas de `release-notes/<versión>.md`.

Para firmar en local, crea `keystore.properties` en la raíz (ignorado por git) con `storeFile`, `storePassword`, `keyAlias` y `keyPassword`.

## 🧱 Tecnología y estructura

Kotlin, Jetpack Compose y Material 3, Hilt para inyección de dependencias, Room con migraciones explícitas, DataStore para preferencias, Navigation Compose, kotlinx.serialization, CameraX y ZXing para códigos, y osmdroid para el mapa sin conexión.

- Módulo único `:app`. El código vive en `app/src/main/java/com/alexandersv010/asvtools`, organizado por capas (`core`, `feature`, `settings`) y con una carpeta por herramienta.
- Las pruebas JVM de lógica pura están en `app/src/test/java/com/alexandersv010/asvtools`.
- La lista de servidores del test de velocidad está en `config/speedtest-servers.json`.

## 🏷️ Versiones

Las versiones siguen la regla `1.<herramientas>.<parte gráfica>`: el segundo número sube con herramientas nuevas o cambios de comportamiento y el tercero con cambios visuales. Por ejemplo, `1.16.0` es la versión 16 de herramientas y la 0 de gráficos.

| Versión | Fecha | Novedad |
| --- | --- | --- |
| 1.41.0 | 2027-01-02 | Alarma con QR o frase y comprobador de portal cautivo (la estadística y el consumo de datos ya existían) |
| 1.40.0 | 2027-01-01 | En preparación: nueve herramientas nuevas (área por GPS, rango auditivo, test de reacción, materiales de obra, tablas de taller, fuga de IP/DNS, chequeo de segunda mano, tabla periódica con moles y estadística) y QR de Wi-Fi en Red con red oculta y lector de imagen |
| 1.39.1 | 2026-12-30 | En preparación: diseño Instrumento, Salto y Tarea (inicio con buscador y grupos, herramientas con panel fijo y temas Luz/Cristal/Sereno) |
| 1.39.0 | 2026-12-30 | En preparación: gestor central de tareas en curso con notificación persistente |
| 1.38.1 | 2026-12-30 | En preparación: tres temas visuales (Luz, Cristal y Sereno) con selector en Ajustes → Aspecto |
| 1.38.0 | 2026-12-30 | En preparación: calculadora financiera y duplicados por SHA-256 (el QR de Wi-Fi ya existía como QR de WiFi de la placa) |
| 1.37.0 | 2026-12-29 | En preparación: submenús plegables por grupos en las secciones grandes, sección Clientes renombrada y Bobinas de filamento solo en Impresoras 3D |
| 1.36.0 | 2026-12-29 | En preparación: mapa offline MBTiles, historial y comprobador de carga y detector de metales |
| 1.35.0 | 2026-12-28 | En preparación: avisos de carga, conversor de datos JSON↔CSV/unidades/epoch y escaneo de varios códigos con validación de IMEI |
| 1.34.0 | 2026-12-26 | En preparación: apertura EXIF, escritura NFC por lotes y calculadoras de RF y electrónica (el conversor de coordenadas y la declinación ya existían) |
| 1.33.0 | 2026-12-26 | En preparación: bobinas de filamento con NFC OpenSpool, póster en varias hojas y utilidades de PDF |
| 1.32.0 | 2026-12-25 | En preparación: mapa de topología de la red local (el limpiador EXIF, el afinador y el metrónomo ya existían) |
| 1.31.0 | 2026-12-23 | En preparación: analizador de espectro, regla y transportador, cuentagotas, servicios mDNS y certificado TLS ampliado |
| 1.30.0 | 2026-12-23 | En preparación: Wi-Fi RTT, Wi-Fi Direct/Aware, rumbo del sol y la luna, esteganografía y copia de etiquetas NFC |
| 1.29.0 | 2026-12-21 | Comprobación, descarga e instalación de actualizaciones desde GitHub |
| 1.28.0 | 2026-12-20 | Mejoras en BLE, GATT, NFC, WiFi y escáner de puertos con código propio |
| 1.27.0 | 2026-12-20 | Cámaras RTSP/ONVIF, dispositivos DLNA/UPnP, tarjetas NFC/RFID y detección de root |
| 1.26.0 | 2026-12-20 | Valores libres en todas las listas cerradas: atajos, campo propio y aviso de rango |
| 1.25.1 | 2026-12-19 | Panel único con modos en Conversor de texto y Calculadora, extendido a pantallas con pestañas |
| 1.25.0 | 2026-12-18 | Conversor de texto: mayúsculas, minúsculas, título, oración, alternar e invertir con Unicode |
| 1.24.5 | 2026-12-18 | Calculadoras: tallas escritas a mano con comparación cercana, barra y diámetro personalizables |
| 1.24.4 | 2026-12-17 | Cuadro de mando con botón junto a Ajustes en la barra del hub |
| 1.24.3 | 2026-12-17 | El hub abre siempre; el cuadro de mando se abre desde el hub |
| 1.24.2 | 2026-12-16 | WiFi: red conectada plegable y marca del router desde su MAC/BSSID |
| 1.24.1 | 2026-12-16 | Herramientas a juego con el hub: mismo armazón, tarjetas, botones, campos y hojas |
| 1.24.0 | 2026-12-16 | Utilidades de verdad: códigos de barras, almacenamiento, imágenes a PDF y presupuestos |

El detalle completo de cada versión está en [CHANGELOG.md](CHANGELOG.md) y las notas cortas de cada Release en [release-notes/](release-notes).

## 📦 Última APK publicada (1.29.0)

- **Archivo:** `AsvTools-1.29.0.apk` · [Release v1.29.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.29.0)
- **Versión:** `versionName` 1.29.0 · `versionCode` 42 · Android 8.0 o superior
- **Tamaño:** 7.582.637 bytes (≈ 7,23 MiB)
- **SHA-256:** `fdda34046cdf4b6a24fba0bcd469d9c863c5e4a1bc2e5a4910541f62160afa9f`
- **Firma:** SHA-256 `e1ceef6ae9092b6fda2bc0f64a994680825dc13631358e0a3dc6c03a39bd02f1`
