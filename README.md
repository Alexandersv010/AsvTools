# 🧰 AsvTools

Ciento veintiocho herramientas de red, impresoras 3D, STL, sensores, imágenes, texto, documentos, clientes, salud, utilidades y seguridad en una app Android. Sin cuentas, sin anuncios y sin telemetría: todo se queda en el dispositivo.

[⬇️ Descargar la última APK](https://github.com/Alexandersv010/AsvTools/releases/latest) · [Cambios](CHANGELOG.md)

**Android 8.0 o superior.** Gratis y sin cuenta. Funciona sin conexión salvo las herramientas de red y las impresoras 3D por red local.

El hub muestra buscador, favoritas y recientes, y las 20 secciones como tarjetas con color. Toca una sección para abrir sus herramientas y marcar favoritas con la estrella.

## Secciones

| Sección | Nº | Qué hace |
| --- | --- | --- |
| ❤️ Salud | 19 | Deporte, alimentación y mente |
| 📶 Red | 26 | WiFi, velocidad, DNS, whois, traceroute, WoL, informe, diagnóstico, cámaras y DLNA |
| 🔤 Texto | 9 | Base64, hashes, JWT, JSON, contraseñas, UUID, lorem, contador y conversor |
| 🔧 Diagnóstico | 6 | Sensores, batería, hardware, audio, benchmark y apps |
| 🛡️ Seguridad | 7 | Auditoría de apps, firmas, enlaces, huellas, historial y detección de root |
| 🔵 Bluetooth | 5 | Escáner, detector, buscador, GATT y beacon |
| 🖼️ Imágenes | 5 | Metadatos, compresión, hashes, 2FA e imágenes a PDF |
| 📈 Sensores | 4 | Burbuja, altímetro, velocímetro y afinador |
| 🔋 Sistema | 5 | Carga, pantalla, atajos, widget, historial y almacenamiento |
| 📡 NFC | 4 | Lee, escribe, emula y consulta familias de tarjetas NFC/RFID |
| 🧮 Cálculo | 3 | Calculadora, sonómetro y luxómetro |
| 🗺️ Mapas | 3 | Coordenadas, waypoints y mapa sin conexión |
| 🔊 Audio | 3 | Tonos, emergencia y morse |
| ▦ Códigos | 3 | Lee QR y barras, genera QR y códigos de barras |
| 🧭 Brújula y ruta | 2 | Brújula y rastreador GPS con GPX |
| 📄 Documentos | 2 | Escáner a PDF y biblioteca |
| 👥 Clientes | 5 | Altas, modo entrega, visitas, recordatorios y presupuestos |
| 🧰 Utilidades | 4 | Cuadro de mando, copia de seguridad, notas y mapa de calor WiFi |
| 🖨️ Impresoras 3D | 4 | Perfiles, monitor en red local, G-code, coste y QR WiFi |
| 🧊 STL y modelos | 9 | Visor, reparar, escalar, girar, cortar, convertir y generar |

Widget del escritorio flexible: el tamaño que quieras, con una herramienta grande o una lista de hasta 8 accesos que abren su herramienta aunque la app esté abierta.

## Novedades de la 1.29.0

- 🔄 **Actualizaciones desde GitHub**: al abrir la app comprueba en segundo plano si hay una versión nueva (como mucho una vez al día) y muestra una tarjeta discreta en el hub.
- ⬇️ **Descarga con progreso y cancelar**, con comprobación de tamaño, SHA-256 si el Release lo publica y firma del mismo certificado antes de abrir el instalador de Android.
- ⚙️ **Ajustes**: interruptor de comprobación al iniciar, «Solo WiFi», último resultado, «Buscar actualización ahora» e ignorar una versión.
- 🔒 Sin cuentas ni tokens en la app. Si el repositorio de GitHub es privado, la API pública no devuelve el Release y la app lo avisa sin errores.
- Un permiso nuevo (`REQUEST_INSTALL_PACKAGES`), sin dependencias nuevas.

## Utilidades de verdad

- **Panel único con modos**: Conversor de texto y Calculadora multiuso (y Generador de tonos, Conversor de coordenadas, Morse, Historial de códigos y Apps y permisos) usan cabecera con punto de color, estrella de favorita y ajustes, chips de modo, un panel de trabajo con entrada, resultado, copiar, compartir y limpiar, y una tarjeta de opciones con interruptores.
- **Conversor de texto**: pasa cualquier texto a MAYÚSCULAS, minúsculas, tipo título, tipo oración, alternar may/min o invertido; quita espacios duplicados y tildes. Funciona con ñ, acentos, signos y emoji, permite encadenar conversiones y editar el resultado antes de copiar o compartir.
- **Generador de códigos de barras**: Code 128, Code 39, EAN-13, EAN-8 e ITF, con validación clara, vista previa, texto opcional, tamaño, PNG y compartir.
- **Analizador de almacenamiento**: uso por tipo con barras, archivos más grandes y duplicados por tamaño y SHA-256; borrar siempre con confirmación del sistema y sin acceso total.
- **Imágenes a PDF**: varias imágenes con orden y vista previa, A4 o carta, encajar o rellenar, calidad y hasta 50 páginas; guardar en Descargas o compartir.
- **Presupuestos y recibos**: datos del negocio, cliente guardado, líneas, descuento, IVA configurable, numeración automática, estados, PDF y resumen como texto.

## Impresoras 3D

- Perfiles locales: nombre, tipo (OctoPrint o Klipper/Moonraker), dirección, volumen, material y webcam opcional; la clave de API se guarda cifrada en el móvil.
- Descubrimiento en la red local por mDNS, SSDP y sondas a los puertos 80 y 4408, con botón de cancelar y alta con un toque.
- Monitor en vivo: estado, trabajo, progreso y temperaturas; pausar, reanudar, cancelar, webcam por foto o MJPEG y avisos al terminar o fallar.
- Analizador de G-code: desde el móvil o desde una impresora en streaming; tiempo del slicer y estimación, filamento, capas, material, boquilla, tamaño y avisos de seguridad.
- Calculadora de coste: material, luz, máquina, precio y margen, con historial local, borrado y CSV.
- QR WiFi para la placa: se guarda como PNG, se comparte o se copia el texto.

## STL y modelos

- Visor 3D con giro, medidas, peso estimado y encaje en el volumen y material del perfil de impresora.
- Reparar: suelda vértices, tapa agujeros simples, quita triángulos malos y arregla normales.
- Escalar y girar: por porcentaje o por medida, giro, centrado y apoyo sobre la cama.
- Cortar: plano X, Y o Z, una o las dos mitades y tapón opcional.
- Convertir: STL binario y ASCII, 3MF y OBJ, sin librerías externas.
- Generar desde imagen: litofanía, heightmap y silueta o logo.
- Generar desde texto: fuentes del sistema, tamaño y altura, con apertura en Reparar STL.
- Generar desde QR: QR en relieve con tamaño recomendado y placa opcional con texto.
- Generar paramétrico: caja, tubo, arandela, soporte en L, organizador, separador, llavero y prueba de tolerancias.

## Salud

### Deporte

- Temporizador de intervalos: HIIT, Tabata y 4x4 con voz y aviso.
- Diario de entrenamiento: sesiones, ejercicios y récords.
- Calculadora de fuerza: 1RM y discos por lado.
- Metrónomo de 30 a 220 BPM.
- Prueba de forma física: marcha de 6 minutos y escalón.
- Estiramientos guiados de 3 a 6 minutos.

### Alimentación

- Diario de comidas con totales y objetivo.
- Macros e IMC con metabolismo basal y gasto total.
- Lector de códigos de barras con base local.
- Recordatorio de agua con historial.
- Planificador de comidas y lista de la compra.
- Temporizador de ayuno con racha.
- Recetario con macros por ración.

### Mente

- Respiración guiada 4-7-8, caja y propia.
- Meditación con racha y calendario.
- Diario de ánimo con gráficas.
- Ruido blanco, rosa, marrón y lluvia.
- Higiene del sueño con ciclos de 90 minutos.
- Pausa activa cada 45, 60 o 90 minutos.

## Analizador de red

- Escaneo por fases (IP, nombres, servicios y puertos) con progreso y botón de cancelar.
- Identifica el tipo probable de cada aparato con su motivo: router, Chromecast, Apple TV, impresora, NAS, cámara IP, móvil u ordenador.
- Pistas sin root: DNS inverso, mDNS/Bonjour, SSDP/UPnP, puertos habituales, cabecera `Server` y fabricante por prefijo OUI local.
- Android no deja leer la MAC de otros equipos en muchas versiones: cuando falta, se dice en pantalla y se identifica por otras pistas.
- Memoria por red: marca los dispositivos nuevos frente al escaneo anterior y conserva el nombre puesto a mano, con buscador y filtro por tipo.

## Red a fondo

- Historial de velocidad: cada test con su red y sus cifras, media de los últimos 7 y 30 días, gráfica de bajada y subida, filtro por red, borrar y CSV.
- Informe de red en PDF: vista previa con casillas para quitar secciones, nombre para el encabezado y compartir con el selector de Android. Nada se sube.
- Diagnóstico del router: doble NAT, redirecciones UPnP si el router las ofrece y prueba de un puerto hacia fuera, con semáforo y pasos en lenguaje llano.
- Test de velocidad con servidor cercano: la opción «Cercano» usa una lista propia de servidores verificados (`config/speedtest-servers.json`) que se refresca sin publicar versión; elige el de menor latencia al iniciar y, si falla, vuelve a Cloudflare.

## Cámaras, DLNA y NFC

- **Cámaras en la red**: descubre cámaras RTSP/ONVIF con WS-Discovery, mDNS (`_rtsp._tcp` y `_onvif._tcp`) y sondeo TCP de los puertos 554, 8554 y 80; lee el `Server` de RTSP sin credenciales, propone la URL probable y permite copiarla o abrirla en un reproductor o navegador. Solo lectura y descubrimiento.
- **Dispositivos DLNA/UPnP**: SSDP para MediaRenderer y MediaServer, ficha con nombre, tipo, IP, puerto, servicios y URL de descripción para copiar o abrir; si hay AVTransport, envía una URL de vídeo, audio o imagen con SetAVTransportURI + Play por SOAP y permite pararla con Stop.
- **Tarjetas NFC y RFID**: base offline de familias (MIFARE Classic, Ultralight, Plus, DESFire, NTAG, ICODE, ISO 15693, FeliCa, ISO 14443-B, EMV, iCLASS y 125 kHz) con búsqueda por nombre, estándar, frecuencia o ATQA/SAK y ficha con qué es, si el móvil puede leerla y riesgos.

## Clientes puerta a puerta

- Modo entrega: asistente de cuatro pasos para dejar un Chromecast listo en casa del cliente (red, cuenta de Google, comprobación y explicación), con datos del cliente y resumen final para compartir como texto o QR.
- Fichas con visitas: cada ficha guarda su historial con fecha, qué se hizo y qué aparato se dejó; la lista de visitas reúne todas y se pueden borrar.
- Recordatorios sueltos: una fecha y una nota, con aviso local a las 9:00. Se editan y se borran, y el permiso de notificaciones se pide solo al guardar el primero.

## Utilidades

- Cuadro de mando: accesos rápidos con tus favoritas y lo más usado, estado de la red (SSID y conexión), última velocidad medida y rachas de salud. Se abre con el botón de la barra superior del hub, junto a Ajustes, o desde Utilidades; la app siempre arranca en el hub.
- Calculadora multiuso: propina, porcentajes, regla de tres, unidades y tallas. En Tallas se escribe el número y se compara con la tabla: si no coincide, muestra la talla inferior y superior más cercanas o la más próxima fuera de rango.
- Calculadora de fuerza: barra escrita a mano con la estándar más cercana y pesos montables cercanos cuando el objetivo no cuadra con los discos.
- Diámetro de filamento en G-code y STL: se escribe a mano y sugiere el estándar más cercano.
- Copia de seguridad completa: todas las tablas y los ajustes en un archivo cifrado con contraseña, con el selector de archivos de Android y sin nube. Al importar avisa antes de reemplazar los datos; una contraseña incorrecta o un archivo dañado no cambian nada.
- Notas rápidas: título, texto, etiquetas, buscador y fijadas arriba, sin sincronización.
- Mapa de calor WiFi: elige una celda de una cuadrícula simple, mide la señal ahí y pinta el punto con su color; con leyenda, media y resumen de zonas flojas.

## Seguridad práctica

- Auditoría de apps: riesgo de 0 a 100, permisos de riesgo e instalación fuera de tienda.
- Ficha de una app: firma SHA-256, firmante, fechas, tamaño y permisos explicados.
- Firmas repetidas y nombres parecidos, marcados para revisar.
- Analizar enlaces sin abrirlos, con avisos locales y reputación opcional.
- Huella SHA-256 de un archivo, sin subirlo, y comparación con un hash pegado.
- Historial de análisis y ajustes con la clave opcional de VirusTotal.
- Detección de root: comprueba paquetes de Magisk, KernelSU, APatch, SuperSU u otros, rutas habituales, `su -v` con tope de 1,5 s y firma del sistema; muestra el veredicto, las pruebas y una explicación en lenguaje llano.

## APK publicada (1.29.0)

- **Archivo:** `AsvTools-1.29.0.apk` · [Release v1.29.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.29.0)
- **Versión:** `versionName` 1.29.0 · `versionCode` 42 · Android 8.0 o superior
- **Tamaño:** 7.582.637 bytes (≈ 7,23 MiB)
- **SHA-256:** `fdda34046cdf4b6a24fba0bcd469d9c863c5e4a1bc2e5a4910541f62160afa9f`
- **Firma:** SHA-256 `e1ceef6ae9092b6fda2bc0f64a994680825dc13631358e0a3dc6c03a39bd02f1`

## APK publicada (1.28.0)

- **Archivo:** `AsvTools-1.28.0.apk` · [Release v1.28.0](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.28.0)
- **Versión:** `versionName` 1.28.0 · `versionCode` 41 · Android 8.0 o superior
- **Tamaño:** 7.543.737 bytes (≈ 7,19 MiB)
- **SHA-256:** `ce920e6b91fb38af7aa6797ceb6f4b1f07e81b0a79f27883352f9b457bb2ca40`
- **Firma:** SHA-256 `e1ceef6ae9092b6fda2bc0f64a994680825dc13631358e0a3dc6c03a39bd02f1`

## APK local pendiente de publicar (1.25.1)

- **Archivo:** `AsvTools-1.25.1.apk` (en la raíz del proyecto, firmada)
- **Versión:** `versionName` 1.25.1 · `versionCode` 38 · Android 8.0 o superior
- **Estado:** pendiente de publicar en GitHub como Release v1.25.1
- **Tamaño:** 7.389.985 bytes (≈ 7,05 MiB)
- **SHA-256:** `fc5d7f80f1227cc74b4c7652eaa9a65bc83401d56091674bc92d83d3642e69b7`
- **Firma:** SHA-256 `e1ceef6ae9092b6fda2bc0f64a994680825dc13631358e0a3dc6c03a39bd02f1`

## APK local pendiente de publicar (1.25.0)

- **Archivo:** `AsvTools-1.25.0.apk` (en la raíz del proyecto, firmada)
- **Versión:** `versionName` 1.25.0 · `versionCode` 37 · Android 8.0 o superior
- **Estado:** pendiente de publicar en GitHub como Release v1.25.0
- **Tamaño:** 7.386.685 bytes (≈ 7,04 MiB)
- **SHA-256:** `39333d1505e3dd436cd7112c03995b411d18aa346c524e6bc1a4e6f5cb35fe31`
- **Firma:** SHA-256 `e1ceef6ae9092b6fda2bc0f64a994680825dc13631358e0a3dc6c03a39bd02f1`

## APK publicada (1.24.4)

- **Archivo:** `AsvTools-1.24.4.apk` · [Release v1.24.4](https://github.com/Alexandersv010/AsvTools/releases/tag/v1.24.4)
- **Versión:** `versionName` 1.24.4 · `versionCode` 35 · Android 8.0 o superior
- **Tamaño:** 7.356.281 bytes (≈ 7,02 MiB)
- **SHA-256:** `e623bd81b77f5d6ba231268de5de0102b2a7c2d4da030ba96ec5e55249696049`

## Compilar

Necesitas JDK 17 y el SDK de Android 35.

```bash
./gradlew :app:assembleDebug
```

La APK firmada la crea GitHub Actions al empujar un tag `v*`. Sin firma, la release local sale como `app-release-unsigned.apk`.

## Versiones

El segundo número es la versión de las herramientas y el tercero la de la parte gráfica: `1.16.0` es la 16 de herramientas y la 0 de gráficos.

| Versión | Fecha | Novedad |
| --- | --- | --- |
| 1.29.0 | 2026-12-21 | Comprobación, descarga e instalación de actualizaciones desde GitHub |
| 1.28.0 | 2026-12-20 | Mejoras en BLE, GATT, NFC, WiFi y escáner de puertos con código propio |
| 1.27.0 | 2026-12-20 | Cámaras RTSP/ONVIF, dispositivos DLNA/UPnP con AVTransport, tarjetas NFC/RFID y detección de root |
| 1.26.0 | 2026-12-20 | Valores libres en todas las listas cerradas: atajos, campo propio y aviso de rango |
| 1.25.1 | 2026-12-19 | Panel único con modos en Conversor de texto y Calculadora, extendido a las demás herramientas con pestañas o modos |
| 1.25.0 | 2026-12-18 | Conversor de texto: mayúsculas, minúsculas, título, oración, alternar e invertir con Unicode |
| 1.24.5 | 2026-12-18 | Calculadoras: tallas escritas a mano con comparación cercana, barra y diámetro personalizables |
| 1.24.4 | 2026-12-17 | Cuadro de mando con botón junto a Ajustes en la barra del hub |
| 1.24.3 | 2026-12-17 | El hub abre siempre; el cuadro de mando se abre desde el hub |
| 1.24.2 | 2026-12-16 | WiFi: red conectada plegable y marca del router desde su MAC/BSSID |
| 1.24.1 | 2026-12-16 | Herramientas a juego con el hub: mismo armazón, tarjetas, botones, campos y hojas en todas las pantallas |
| 1.24.0 | 2026-12-16 | Utilidades de verdad: códigos de barras, almacenamiento, imágenes a PDF y presupuestos |
| 1.23.1 | 2026-12-15 | Hub más práctico: buscador, favoritos, recientes y secciones con color |
| 1.23.0 | 2026-12-15 | Impresoras 3D y STL: monitor en red local, G-code, coste, QR WiFi y herramientas STL |
| 1.22.0 | 2026-12-15 | Test de velocidad: servidor cercano de la lista propia, actualizable sin publicar |
| 1.21.0 | 2026-12-14 | Utilidades: cuadro de mando, copia de seguridad, notas y mapa de calor |
| 1.20.0 | 2026-12-14 | Clientes: modo entrega, visitas en la ficha y recordatorios |
| 1.19.0 | 2026-12-13 | Red a fondo: historial de velocidad, informe PDF y diagnóstico del router |
| 1.18.0 | 2026-12-13 | Analizador de red: MAC si se puede, tipo probable y dispositivos nuevos |
| 1.17.0 | 2026-12-12 | Seguridad práctica: auditoría, firmas, enlaces y huellas |
| 1.16.0 | 2026-12-12 | Widget flexible y accesos directos |
| 1.15.2 | 2026-12-12 | Ajustes más suaves y coherentes |
| 1.15.1 | 2026-12-12 | Salud: deporte, alimentación y mente |
| 1.14.0 | 2026-12-11 | Clientes y sus Chromecast |
| 1.13.0 | 2026-12-06 | Documentos y biblioteca |
