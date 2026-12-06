# AsvTools

[Repositorio en GitHub](https://github.com/Alexandersv010/AsvTools) · [Descargar la APK](https://github.com/Alexandersv010/AsvTools/releases/latest) · versión **1.2.0** (versionCode 7)

App Android de utilidades de red y NFC, creada por y para **Alexandersv010**.

## Qué es AsvTools

AsvTools reúne en un solo sitio las herramientas de red que se usan a diario:
descubrir qué hay en la red local, analizar puertos, encontrar servicios
mDNS/SSDP, medir la estabilidad y el bufferbloat de la conexión, comprobar el DNS, leer las redes WiFi cercanas y la actual y leer, escribir y
emular etiquetas NFC. Todo se ejecuta en el dispositivo,
sin cuentas, sin servidores propios y sin enviar datos fuera. La interfaz y esta
documentación están en español; los identificadores del código, en inglés.

## Descargar la APK

La app se compila en la nube con GitHub Actions en cada push a `main`, en cada
pull request, al lanzarlo a mano y en los tags `v*`. No hace falta instalar
Android Studio ni el SDK para descargarla:

1. Abre la pestaña **Actions** del repositorio y entra al workflow
   **Compilar APK**.
2. Elige la ejecución más reciente en verde.
3. Baja hasta **Artifacts** y descarga:
   - `asvtools-release-signed` → `AsvTools-1.2.0.apk`, la **APK de release
     firmada** que se instala en el móvil.
   - `asvtools-release-unsigned` → el release sin firmar; solo se genera si la
     ejecución no tenía los secretos de firma.
   - `asvtools-debug-apk` → `app-debug.apk`, firmada con la clave de debug.
4. Si la ejecución salió de un tag `v*`, el Release correspondiente también
   lleva adjunta `AsvTools-1.2.0.apk`, con las notas del `CHANGELOG.md`.

Enlace directo al workflow:
<https://github.com/Alexandersv010/AsvTools/actions/workflows/build-apk.yml>

Los Releases **v1.0.0** y **v1.1.0** se conservan intactos; **v1.2.0** es el último.

## Herramientas de Red

AsvTools 1.1.0 añade el módulo **Herramientas de Red** al hub, junto al
analizador de red, el test de velocidad y el lector WiFi.

### Índice de Herramientas de Red

| Herramienta | Qué hace | Dónde se ejecuta |
| --- | --- | --- |
| Escáner de puertos | Comprueba puertos TCP habituales de un host | Dispositivo y red local |
| mDNS/SSDP | Descubre servicios y dispositivos anunciados en la red local | Multidifusión local |
| Monitor de estabilidad | Registra latencia, pérdida y jitter de forma continuada | Servicio en primer plano |
| Bufferbloat | Mide la latencia bajo carga de descarga y subida | Servidor de test HTTPS |
| Comprobador de DNS | Compara la resolución del sistema, la del router y DoH | UDP/53 y HTTPS |

### Escáner de puertos

- Analiza un host IPv4 o un nombre de host y comprueba los puertos TCP
  habituales.
- Muestra qué puertos están abiertos, el tiempo de respuesta y el estado del
  análisis, con progreso y cancelación.
- Usa conexiones TCP normales: no necesita root, no abre sockets raw y no
  intenta explotar ningún servicio.
- El historial guarda el host, los puertos y el resultado para poder repetir el
  análisis. Solo debe usarse en equipos propios o con autorización expresa.

### mDNS/SSDP

- Activa la multidifusión local (`CHANGE_WIFI_MULTICAST_STATE`) y escucha los
  anuncios mDNS y SSDP de la red WiFi.
- Lista los servicios encontrados, su nombre, su host y su dirección, para saber
  qué hay en la red local sin escanear a ciegas.
- Todo ocurre en la red local: no consulta Internet, no se conecta a los
  servicios remotos y no modifica los dispositivos descubiertos.

### Monitor de estabilidad

- Ejecuta un servicio en primer plano (`FOREGROUND_SERVICE` y
  `FOREGROUND_SERVICE_SPECIAL_USE`) con su notificación.
- Registra la latencia medida por TCP y calcula pérdida y jitter sobre las
  muestras.
- Muestra el historial en la app, con resumen y **exportación a CSV** mediante
  `FileProvider`, igual que los demás historiales.
- El servicio se puede detener desde la app o desde la notificación; no deja el
  proceso oculto.

### Bufferbloat

- Mide primero la latencia sin carga y después vuelve a medirla mientras genera
  descargas y subidas en paralelo.
- Compara la latencia base con la latencia bajo carga y calcula una nota **A–F**
  para explicar el bufferbloat de forma comprensible.
- Muestra la gráfica de las tres fases, el resultado y el historial, con
  **exportación a CSV** y comparación entre pruebas.
- Usa el servidor de velocidad HTTPS configurado; no hay tráfico HTTP sin TLS.

### Comprobador de DNS

- Resuelve un dominio con el DNS del sistema, con resolutores públicos conocidos
  por UDP/53 y con DNS sobre HTTPS (DoH).
- Compara las respuestas, detecta respuestas distintas o sospechosas y avisa de
  un posible secuestro de DNS sin afirmar que lo sea con total certeza.
- Muestra el detalle de cada resolución y permite **compartir el resultado como
  texto**; no guarda las consultas en la base de datos.
- No cambia la configuración DNS del dispositivo ni requiere root.

## Permisos y por qué

| Permiso | Para qué |
| --- | --- |
| `ACCESS_NETWORK_STATE` | Saber si hay red y de qué tipo (WiFi, datos, Ethernet) |
| `ACCESS_WIFI_STATE` | Leer el estado y los datos de la WiFi |
| `CHANGE_WIFI_STATE` | Lanzar escaneos de redes WiFi cercanas |
| `CHANGE_WIFI_MULTICAST_STATE` | Recibir mDNS/SSDP en la red local |
| `INTERNET` | Test de velocidad, comprobador DNS, escáner de puertos y consultas a servidores HTTPS |
| `ACCESS_FINE_LOCATION` | Escanear WiFi en Android 12 y anteriores y leer el SSID |
| `ACCESS_COARSE_LOCATION` | Apoyo a la ubicación aproximada |
| `NEARBY_WIFI_DEVICES` | Escanear WiFi en Android 13+ sin ubicación (`neverForLocation`) |
| `POST_NOTIFICATIONS` | Mostrar la notificación del monitor de estabilidad en Android 13+ |
| `FOREGROUND_SERVICE` | Mantener el monitor de estabilidad en primer plano |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Declarar el uso especial del servicio del monitor |
| `NFC` | Leer y escribir etiquetas y emular una Type 4 con HCE (`uses-feature` opcional) |

Los permisos se piden desde un helper reutilizable (`core/permissions`), siempre
tras un diálogo que explica para qué se usan. El analizador de red se puede
lanzar aunque se denieguen: en ese caso el SSID aparece como «WiFi» y la
MAC/hostname pueden faltar. El lector WiFi los necesita: sin permiso o con la
ubicación apagada, las redes salen sin nombre y la pantalla avisa con un botón
para revisar los permisos o abrir la ubicación. No se guarda ni se envía nada
fuera del dispositivo.

## Seguridad de red: sin tráfico en claro

La 1.1.0 **retira** `android:usesCleartextTraffic="true"` del manifiesto. Los
servidores de velocidad incluidos usan **solo HTTPS**, el DNS sobre HTTPS usa
TLS, mDNS/SSDP son multidifusión local y el escáner de puertos no habla HTTP.
Los servidores personalizados de Ajustes deben ser **HTTPS**: no se admite `http`.

No se añadió `networkSecurityConfig` porque no hay dominios HTTP concretos que
permitir. Permitir HTTP en dominios arbitrarios exigiría un manifiesto de red
abierto, justo lo que se quiere evitar.

## Capturas descritas (sin imágenes)

- **Hub**: una cuadrícula de tarjetas (Analizador de red, Test de velocidad,
  WiFi y Herramientas de Red). Cada tarjeta muestra su estado real: «Último
  escaneo: hace 2 h · 7 dispositivos», «Último test: 320,4 ↓ / 120,1 ↑ Mbps ·
  hace 5 min» o «Red actual: Casa · señal buena». Abajo, en pequeño, la pista
  cuando no hay datos y la versión de la app.
- **Analizador de red**: arriba el resumen de la red actual; debajo el botón de
  escanear, la barra de progreso con los hosts y la lista de dispositivos con
  icono, IP, fabricante y tipo estimado. En el historial, una fila por escaneo
  con fecha, red y número de dispositivos, y botones para comparar y exportar.
- **Test de velocidad**: un velocímetro grande con la velocidad actual en Mbps,
  las fases (Latencia → Descarga → Subida), el botón Iniciar/Cancelar y, al
  terminar, la tarjeta con ping, jitter, descarga y subida (media y pico),
  servidor y fecha.
- **WiFi**: la ficha de la red conectada (SSID, IP, máscara, gateway, DNS,
  canal, banda, seguridad, señal), la lista de redes cercanas con barras de
  señal, filtros y agrupación mesh, el gráfico de congestión por canal y el
  detalle de cada red.
- **NFC**: índice con lector, escritor y emulador. El lector muestra la ficha de
  la etiqueta y una tarjeta por registro; el escritor, el formulario, la
  previsualización del NDEF y la hoja de confirmación; el emulador, el contenido
  elegido y el estado «esperando un lector…» con los SELECT recibidos.
- **Herramientas de Red**: un índice con las cinco herramientas, cada una con
  su icono, una línea de descripción y su último resultado. Dentro, el escáner
  de puertos muestra el host y la tabla de puertos; mDNS/SSDP, la lista de
  servicios; estabilidad, la gráfica y el historial; bufferbloat, las tres fases
  y la nota; DNS, las tres resoluciones comparadas.
- **Ajustes**: tema (sistema/claro/oscuro), servidores del test de velocidad,
  estado de los permisos y versión.

## Versiones de Android soportadas

- **Android 8.0 (API 26)** o posterior; objetivo **Android 15 (API 35)**.
- Compilación verificada con SDK 35. Hay diferencias reales según la versión y
  la ROM; cada herramienta explica abajo qué se degrada.
- Tema Material 3 con color semilla azul-cian tecnológico, modo claro y oscuro.

## Versiones

| Versión | versionCode | Fecha | Contenido |
| --- | --- | --- | --- |
| 1.2.0 | 7 | 2026-12-06 | Herramientas NFC: lector, escritor y emulador; historial con origen; Room 7 |
| 1.1.0 | 6 | 2026-12-05 | Herramientas de Red, fuera el tráfico en claro, workflow con APK firmada |
| 1.0.0 | 5 | 2026 | Analizador de red, test de velocidad y lector WiFi |

## Cada herramienta y sus límites reales

### Analizador de red

1. **Red actual**: `NetworkInfoProvider` lee `ConnectivityManager` y
   `LinkProperties` (IP local, prefijo, gateway y DNS) y `WifiManager` para el
   SSID. Con datos móviles, VPN u otra red no se escanea.
2. **Plan**: `ScanPlan` calcula los hosts. Un prefijo /24 o menor escanea ese
   subnet; una red más grande se limita al bloque /24 del dispositivo; nunca más
   de 512 hosts. La UI avisa de ambos límites.
3. **Ping sweep**: cada IP con `InetAddress.isReachable(1000 ms)` en
   `Dispatchers.IO`, con un semáforo de 32 pings simultáneos.
4. **Enriquecido**: MAC desde `/proc/net/arp`, hostname con DNS inverso best
   effort, fabricante desde la tabla OUI local y tipo estimado (OUI + nombre).
5. **Guardado**: Room en una sola transacción; `firstSeen` se conserva si la MAC
   ya estaba en el historial.

Límites: solo IPv4 y hosts que respondan a ping; la tabla ARP puede estar vacía
en Android 10+ o en ROMs que la restringen; AP isolation deja solo al gateway;
redes mayores que /24 se recortan; MAC aleatoria por red; hostnames y tipo de
dispositivo son aproximados; la tabla OUI local tiene 250 prefijos y no consulta
internet.

### Test de velocidad

Sin librerías de terceros: solo `HttpURLConnection`, `Socket` y corrutinas.

1. **Latencia (TCP)**: 11 handshakes TCP al host configurado; se descarta el
   primero y con los 10 restantes se calcula la mediana (ping) y la media de la
   diferencia absoluta entre muestras consecutivas (jitter). No se usa ICMP.
2. **Descarga**: streaming contra
   `https://speed.cloudflare.com/__down?bytes=25000000`; 1,5 s de calentamiento
   descartados y una ventana de 10 s, con muestras cada 250 ms. Pico = mayor
   muestra; media = descartando las 2 primeras muestras (TCP slow start).
3. **Subida**: POST de bloques de 4 MB con longitud fija a
   `https://speed.cloudflare.com/__up`, contando bytes escritos con flush. Misma
   ventana, pico y media.
4. **Servidores**: se cambian en Ajustes (URL de descarga, URL de subida, host y
   puerto de latencia), con validación **solo HTTPS** y guardados en DataStore.
5. **Resultado**: se guarda en Room y se muestra con fecha, servidor y cifras;
   el historial compara con el test anterior con flechas y color.

Límites: los resultados dependen de la red, del servidor y de la carga del
momento; **no son comparables 1:1 con Ookla**. Cancelar corta de verdad la
conexión en curso, también al pasar a segundo plano.

Consumo aproximado por test (datos de tu tarifa): descarga ~11,5 s de tráfico
(1,5 s de calentamiento + 10 s); a 100 Mbps son ~144 MB. Subida ~11,5 s más
4 MB de calentamiento; a 50 Mbps son ~76 MB. Un test típico 100/50 gasta unos
**220 MB**. A más velocidad, más consumo.

### Lector WiFi

Todo sale de `ConnectivityManager`, `LinkProperties`, `WifiManager` y
`ScanResult`, sin librerías nuevas.

- **Red conectada**: IP, máscara (desde el prefijo), gateway y DNS desde
  `LinkProperties`; SSID, BSSID, enlace, frecuencia y señal desde `WifiManager`
  solo si la red es WiFi. El servidor DHCP se lee de `DhcpInfo` cuando la ROM lo
  expone.
- **Canal, banda y ancho**: desde la frecuencia (tabla de 2,4 GHz y pasos de
  5 MHz en 5 y 6 GHz) y desde `ScanResult.channelWidth` o la frecuencia central
  (20/40/80/160 MHz).
- **Seguridad y estándar**: desde las capacidades del `ScanResult` y desde
  `WifiInfo.getWifiStandard` (Android 11+). Antes se muestra «No disponible».
- **Señal**: dBm directo, porcentaje con `calculateSignalLevel` y etiqueta por
  umbrales (-50/-60/-70 dBm). La distancia es una estimación log-distance.
- **Redes cercanas**: receptor de `SCAN_RESULTS_AVAILABLE_ACTION` registrado con
  `ContextCompat.registerReceiver` antes de escanear, timeout de 10 s y baja
  garantizada; agrupación por SSID (ocultas por BSSID), filtros y gráfico de
  congestión por canal.

¿Por qué pide ubicación? Android exige ubicación (Android 12 y anteriores) o
dispositivos cercanos (Android 13+) para leer los SSID, y los servicios de
ubicación tienen que estar encendidos. AsvTools solo lee los datos del escaneo.

Límites: Android permite **4 escaneos cada 2 minutos** en primer plano y
`startScan` devuelve `false`; la pantalla muestra una cuenta atrás antes de
reintentar. Con la ubicación apagada el SSID llega vacío y la red sale como
«Red oculta». `DhcpInfo` está obsoleto desde Android 12: el servidor DHCP puede
faltar y el gateway se saca de `LinkProperties`. El estándar solo existe desde
Android 11. El ancho y el canal se infieren. La distancia no tiene en cuenta
muros. En datos móviles o Ethernet no hay SSID, canal ni señal. Algunas ROMs no
rellenan `wifiStandard`; los routers mesh pueden usar BSSID distinto por banda.

## Exportar el historial a CSV

- En el **historial de red**, en el **historial de velocidad**, en el historial
  del **monitor de estabilidad**, en el del **bufferbloat** y en el **historial
  NFC** hay un botón «Exportar CSV» (icono de descarga).
- Escribe un archivo en la caché de la app (`exports/`) y abre el selector del
  sistema para compartirlo con `FileProvider` (autoridad
  `com.alexandersv010.asvtools.fileprovider`, carpeta `exports/` y permiso
  temporal de lectura). Solo se comparte el CSV: nunca el resto de la caché.
- Columnas del historial de red: `escaneo_id`, `fecha`, `red`,
  `puerta_de_enlace`, `ip_local`, `subred`, `duracion_ms`, `dispositivos`, `ip`,
  `mac`, `nombre`, `fabricante`, `tipo`, `primera_vez`, `ultima_vez`,
  `tiempo_respuesta_ms` (una fila por dispositivo).
- Columnas del historial de velocidad: `test_id`, `fecha`, `ping_ms`,
  `jitter_ms`, `descarga_mbps`, `descarga_pico_mbps`, `subida_mbps`,
  `subida_pico_mbps`, `servidor`, `error`.
- Columnas del historial NFC: `etiqueta_id`, `fecha`, `origen`, `tipo`,
  `resumen`, `uid`, `tecnologias`, `capacidad_bytes`, `escribible`,
  `contenido`.
- Si la escritura falla, la pantalla muestra «No se pudo exportar el CSV.
  Inténtalo de nuevo.» y no hay crash.

## Hub: estado y pie

Cada tarjeta del hub muestra su estado real desde Room (último escaneo y último
test, con Flow) y desde la red actual (WiFi, datos o Ethernet). Si una
herramienta no tiene datos, la tarjeta dice «Sin datos todavía». En el pie, en
pequeño, aparece una pista cuando no hay ningún dato y la versión de la app.

## Herramientas NFC

La sección NFC del hub abre tres herramientas que comparten el parser y el
constructor de NDEF. Todo ocurre en el dispositivo y el historial vive en Room.
Los permisos `NFC` están declarados y el hardware NFC es opcional: en un móvil
sin NFC las pantallas lo explican y el resto de la app sigue funcionando.

### Lector

- Interpreta URI, texto (UTF-8/UTF-16 con idioma), Smart Poster, WiFi en formato
  WSC y en el formato propio de AsvTools, vCard y MIME genérico; lo que no
  entiende se muestra con su TNF, tipo y tamaño.
- Usa `enableReaderMode` con NFC-A/B/F/V y lo desactiva al salir: no retiene el
  lector en segundo plano.
- El guardado es explícito («Guardar en historial»); además se puede compartir,
  copiar y exportar el historial a CSV.

### Escritor

- Contenidos: URL (si falta el esquema se añade `https://`), WiFi WSC (SSID,
  contraseña, WPA/WPA2/WPA3/abierta y aviso de red oculta), vCard (nombre,
  teléfono, correo, empresa y web), texto plano y «Abrir AsvTools»
  (`asvtools://open`).
- La previsualización es exacta: construye el `NdefMessage`, lo vuelve a parsear
  con el parser del lector y muestra tipo, tamaño y resumen.
- Antes de escribir pide confirmación con el contenido y el aviso de que
  sobrescribe la etiqueta; nunca escribe sin pulsar el botón y acercarla.
- Escribe con `Ndef` (conexión, comprobación de `maxSize`, `writeNdefMessage` y
  `close` en `finally`); si no hay NDEF usa `NdefFormatable`. Una etiqueta
  bloqueada o demasiado pequeña se explica sin escribir nada, con timeout y
  reintento manual.
- Bloqueo opcional como solo lectura (`makeReadOnly`), apagado por defecto,
  escondido en «Opciones avanzadas» y con una segunda confirmación irreversible.
- La espera usa `enableForegroundDispatch` con un `PendingIntent` propio y se
  apaga al salir; nunca convive con el reader mode del lector.

### Emulador Type 4

- El móvil se comporta como una etiqueta **NFC Forum Type 4** con el NDEF
  elegido, mediante un `HostApduService` y el AID `D2760000850101` en el grupo
  `other` (nunca `payment`).
- Responde SELECT del AID (solo `9000`, sin FCI, por compatibilidad con iOS),
  SELECT del CC y del fichero NDEF, y READ BINARY con offset y longitud. El
  resto de comandos se rechazan y **no implementa escritura**.
- El CC se anuncia como versión 2.0, MLe `003B`, MLc `0034` y acceso de
  escritura `00`: la etiqueta es de solo lectura.
- Máximo **1022 bytes** de NDEF. Solo funciona con AsvTools abierta, la pantalla
  encendida, el móvil desbloqueado y el NFC activado; al salir o pausar se
  suelta el servicio preferido. La pantalla cuenta los SELECT recibidos.
- El último contenido emulado se guarda en DataStore y reaparece seleccionado.

### Historial y límites

- Cada lectura guardada y cada escritura correcta van a `nfc_tags`; la columna
  `origin` distingue **leída** de **escrita** en el historial, el detalle y el
  CSV (`origen`).
- El emulador es solo ISO-DEP sobre NFC-A/B: **no** emula Type 2 ni MIFARE
  Ultralight/Classic, **no** clona tarjetas de hotel, portal, gimnasio ni
  transporte y **no** sirve para pagos ni tarjetas bancarias. Hay que mantener
  el móvil a pocos centímetros del lector.
- Escribir y emular no se pueden usar a la vez: el emulador no acepta
  escrituras y el escritor usa el foreground dispatch, no el servicio HCE.

## Cómo compilar

Requisitos:

- **JDK 17**.
- **Android Studio** reciente (Ladybug o posterior) con el SDK de Android 35
  (Platform 35, Build-Tools 35 y, si se instala en un móvil, Platform-Tools).
- El proyecto usa el wrapper de Gradle incluido (Gradle 8.11.1) y un
  `local.properties` con `sdk.dir=...` si no se abre en Android Studio.

Debug:

```bash
./gradlew assembleDebug
```

APK en `app/build/outputs/apk/debug/app-debug.apk`.

Release:

```bash
./gradlew assembleRelease
```

Compila con R8 (`isMinifyEnabled` e `isShrinkResources`) y las reglas de
`app/proguard-rules.pro` que protegen Room, Hilt y las rutas `@Serializable`.
No hay keystore en el repositorio: el APK sale sin firmar en
`app/build/outputs/apk/release/app-release-unsigned.apk`.

## Firma y release

El repositorio **nunca** contiene keystores ni contraseñas. La firma es
opcional: si no hay datos, el release se genera sin firmar y todo sigue
compilando.

### Firmar en local

1. Genera el keystore (una sola vez):

   ```bash
   keytool -genkeypair -v -keystore release.jks -alias asvtools \
     -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Crea `keystore.properties` en la raíz (ya está en `.gitignore`):

   ```properties
   storeFile=release.jks
   storePassword=TU_CONTRASEÑA
   keyAlias=asvtools
   keyPassword=TU_CONTRASEÑA
   ```

3. Compila y obtén el APK firmado:

   ```bash
   ./gradlew assembleRelease
   ```

   Sale en `app/build/outputs/apk/release/app-release.apk`. Sin
   `keystore.properties`, el archivo es `app-release-unsigned.apk`.

Para comprobar el certificado:

```bash
apksigner verify --print-certs \
  app/build/outputs/apk/release/app-release.apk
```

### Firmar en GitHub Actions

El workflow `build-apk.yml` exige los secretos de firma en los **tags `v*`**:
decodifica el keystore, lo pasa a Gradle, verifica la APK con `apksigner`,
la renombra a `AsvTools-{versión}.apk` y la adjunta al Release. Configura
estos cuatro secretos en **Settings → Secrets and variables → Actions**:

| Secreto | Valor |
| --- | --- |
| `SIGNING_KEY_BASE64` | El keystore `release.jks` en base64 |
| `SIGNING_STORE_PASSWORD` | La contraseña del keystore |
| `SIGNING_KEY_ALIAS` | El alias de la clave (`asvtools`) |
| `SIGNING_KEY_PASSWORD` | La contraseña de la clave |

Para generar el base64 en Linux:

```bash
base64 -w0 release.jks > release.jks.b64
gh secret set SIGNING_KEY_BASE64 < release.jks.b64
gh secret set SIGNING_STORE_PASSWORD
gh secret set SIGNING_KEY_ALIAS
gh secret set SIGNING_KEY_PASSWORD
rm release.jks.b64
```

Borra el `.b64` después de subirlo: contiene la clave privada. Nunca lo
commitees (`.gitignore` también lo excluye).

Si faltan los secretos en un tag, el workflow **falla a propósito**: no publica
un release sin firmar. En `main` sin secretos, el workflow sube el release sin
firmar como artifact y el workflow sigue en verde.

## Cómo añadir una herramienta nueva en 5 pasos

1. Crea su paquete en `feature/` con su pantalla (y su ViewModel si tiene
   estado), como las demás.
2. Declara su ruta `@Serializable` en
   `core/navigation/AsvToolsDestinations.kt`.
3. Añade su destino al `NavHost` de `core/ui/AsvToolsApp.kt`.
4. Añade un `Tool` a la lista de `ToolRegistry` con su id, textos, icono y ruta.
   A partir de ahí aparece sola en el hub.
5. Añade sus textos a `res/values/strings.xml` y, si tiene estado en el hub, un
   `HubToolStatus` y su texto en `HubScreen`. Si tiene historial, exporta su CSV
   con `CsvShareManager` como los otros.

## Estructura de paquetes

```
app/src/main/java/com/alexandersv010/asvtools/
├── AsvToolsApplication.kt        Application con Hilt
├── MainActivity.kt               Actividad única; splash y tema global
├── core/                         Código compartido
│   ├── export/                   CSV, FileProvider y compartir
│   ├── navigation/               Rutas tipadas @Serializable
│   ├── permissions/              Permisos + helper con Accompanist
│   ├── theme/                    Colores, tipografía, tema y modo
│   ├── tools/                    Tool + ToolRegistry (registro del hub)
│   └── ui/                       Navegación, tiempo relativo y helpers
├── feature/
│   ├── hub/                      Hub: estado real, tarjeta y pie
│   ├── networkscan/              Analizador de red
│   │   ├── NetworkInfoProvider   Red actual
│   │   ├── ScanPlan              Hosts y límites
│   │   ├── NetworkScanner        Ping sweep con concurrencia
│   │   ├── ArpTableReader        MACs desde /proc/net/arp
│   │   ├── HostnameResolver      DNS inverso
│   │   ├── OuiLookup             Fabricante desde la tabla OUI
│   │   ├── DeviceTypeClassifier  Tipo estimado
│   │   ├── NetworkScanViewModel  Estado, cancelación y guardado
│   │   ├── NetworkScanScreen     Resumen, progreso y resultados
│   │   ├── ScanHistory*          Historial + exportar CSV
│   │   ├── ScanDetail*           Detalle de un escaneo
│   │   ├── ScanComparison*       Comparación de dos escaneos
│   │   └── ScanComponents        Filas, diálogos y estados
│   ├── speedtest/                Test de velocidad
│   │   ├── SpeedTestEngine       Latencia TCP, descarga y subida
│   │   ├── SpeedTestTargets      Servidores + validación
│   │   ├── SpeedTestViewModel    Fases, progreso y guardado
│   │   ├── SpeedTestScreen       Velocímetro, fases y resultado
│   │   ├── SpeedGauge            Arco del velocímetro con Canvas
│   │   └── SpeedTestHistory*     Historial + exportar CSV
│   ├── wifi/                     Lector WiFi
│   │   ├── data/                 WifiInfoProvider y WifiScanner
│   │   ├── WifiModels            Bandas, seguridad, señal y derivaciones
│   │   ├── WifiViewModel         Red, escaneo, filtros y cuenta atrás
│   │   ├── WifiScreen            Resumen, lista, congestión y detalle
│   │   └── WifiComponents        Tarjetas, filas, gráfico y diálogo
│   ├── networktools/             Herramientas de Red
│   │   ├── NetworkToolsScreen     Índice de las cinco herramientas
│   │   ├── portscan/             Escáner de puertos
│   │   ├── discovery/            mDNS/SSDP
│   │   ├── stability/            Monitor de estabilidad + CSV
│   │   ├── bufferbloat/          Bufferbloat + CSV
│   │   └── dnstest/              Comprobador DNS
│   └── nfc/                      Herramientas NFC
│       ├── NfcToolsScreen        Índice de las tres herramientas
│       ├── reader/               Lector, parser y formato
│       ├── writer/               Escritor NDEF y confirmación
│       └── emulator/             Emulador Type 4 con HCE
├── settings/                     Ajustes: tema, servidores y versión
└── data/                         Persistencia local
    ├── di/                       Módulos de Hilt
    ├── local/                    Room, DAO y entidades
    └── repository/               Repositorios con Flow
```

Recursos: textos en `values/strings.xml`, temas base en `values/` y
`values-night/`, colores de recursos (icono y splash) en `values/colors.xml`,
tabla OUI en `res/raw/oui_prefixes.json`, icono adaptativo y
`res/xml/file_paths.xml` para FileProvider.

## Arquitectura

- **MVVM**: cada pantalla con estado tiene su `ViewModel` con
  `StateFlow<UiState>`, recogido con `collectAsStateWithLifecycle()`.
- **Inyección de dependencias**: Hilt; los repositorios y el escaneo son
  inyectables y los módulos de `data/di` deciden la implementación.
- **Persistencia**: Room para escaneos, dispositivos, tests de velocidad,
  estabilidad, bufferbloat y etiquetas NFC; DataStore Preferences para el tema,
  los servidores del test y el último contenido emulado.
- **Concurrencia**: corrutinas con `Semaphore` para limitar pings y
  resoluciones; el trabajo pesado fuera del hilo principal y cancelable.
- **Navegación**: rutas tipadas `@Serializable` con Navigation Compose.

## Esquema de Room (versión 7)

- `scans`: `id`, `timestamp`, `networkName`, `gatewayIp`, `localIp`,
  `subnetPrefix`, `deviceCount`, `durationMs`.
- `devices`: `id`, `scanId` (FK con índice y borrado en cascada), `ip`, `mac`,
  `hostname`, `vendor`, `deviceType`, `isOnline`, `firstSeen`, `lastSeen`,
  `responseTimeMs`.
- `speed_test_results`: `id`, `timestamp`, `pingMs`, `jitterMs`, `downloadMbps`,
  `downloadPeakMbps`, `uploadMbps`, `uploadPeakMbps`, `serverUrl`, `error`.
- `stability_sessions`: sesión del monitor de estabilidad.
- `stability_samples`: muestras de latencia, pérdida y jitter de cada sesión.
- `bufferbloat_results`: latencia base, latencia bajo carga, nota A–F y fecha.
- `nfc_tags`: `id`, `timestamp`, `type`, `summary`, `content`, `technologies`,
  `capacityBytes`, `isWritable`, `uid` y `origin` (`READ`/`WRITE`).

La base va por la **versión 7**. Las migraciones 2 → 3, 3 → 4 y 4 → 5 añaden las
tablas de las Herramientas de Red; la 5 → 6 crea `nfc_tags` y la 6 → 7 añade
`origin` con valor por defecto `READ`. Todas están declaradas a mano y no se usa
`fallbackToDestructiveMigration`: los datos se conservan.

## Aviso legal

AsvTools es una herramienta para **tu propia red**. Escanear puertos o redes
ajenas sin permiso no está bien y puede ser ilegal: no lo hagas. El análisis WiFi
es pasivo (solo lee lo que el sistema expone) y no se conecta a redes ajenas, no
captura tráfico ni descifra nada. El escáner de puertos y el de mDNS/SSDP solo
deben usarse en equipos propios o con autorización expresa. Úsala solo en redes
propias o con permiso.

Hecho con cariño para Alexandersv010.
