# AsvTools

[Repositorio en GitHub](https://github.com/Alexandersv010/AsvTools) · [Descargar la APK](https://github.com/Alexandersv010/AsvTools/releases/latest) · versión **1.4.0** (versionCode 9)

App Android de utilidades de red, NFC, códigos, texto y Bluetooth, creada por y para
**Alexandersv010**.

## Qué es AsvTools

AsvTools reúne en un solo sitio las herramientas de red que se usan a diario:
descubrir qué hay en la red local, analizar puertos, encontrar servicios
mDNS/SSDP, medir la estabilidad y el bufferbloat de la conexión, comprobar el
DNS y leer las redes WiFi cercanas y la actual. Añade la lectura, escritura y
emulación de etiquetas NFC, el escaneo y la generación de códigos QR y de
barras, y ocho utilidades de texto. Todo se ejecuta en el dispositivo, sin
cuentas, sin servidores propios y sin enviar datos fuera. La interfaz y esta
documentación están en español; los identificadores del código, en inglés.

## Descargar la APK

La app se compila en la nube con GitHub Actions en cada push a `main`, en cada
pull request, al lanzarlo a mano y en los tags `v*`. No hace falta instalar
Android Studio ni el SDK para descargarla:

1. Abre la pestaña **Actions** del repositorio y entra al workflow
   **Compilar APK**.
2. Elige la ejecución más reciente en verde.
3. Baja hasta **Artifacts** y descarga:
   - `asvtools-release-signed` → `AsvTools-1.3.0.apk`, la **APK de release
     firmada** que se instala en el móvil.
   - `asvtools-release-unsigned` → el release sin firmar; solo se genera si la
     ejecución no tenía los secretos de firma.
   - `asvtools-debug-apk` → `app-debug.apk`, firmada con la clave de debug.
4. Si la ejecución salió de un tag `v*`, el Release correspondiente también
   lleva adjunta `AsvTools-1.3.0.apk`, con las notas del `CHANGELOG.md`.

Enlace directo al workflow:
<https://github.com/Alexandersv010/AsvTools/actions/workflows/build-apk.yml>

El APK release sin firmar de la 1.3.0 ocupa **3.481.901 B** (unos 3,5 MB);
el firmado que se publica en el Release puede variar unos bytes por la firma.

Los Releases **v1.0.0**, **v1.1.0** y **v1.2.0** se conservan intactos;
**v1.3.0** es el último.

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

## Bluetooth

La sección **Bluetooth** del hub reúne el escáner BLE, el **detector de
rastreadores**, el **buscador de dispositivos por señal**, el **inspector
GATT** y el **emulador de beacons**. Funcionan solo con la app abierta y la
pantalla encendida: no hay servicio en segundo plano ni escaneo oculto.

### Escáner BLE

- Escanea durante 60 s como máximo y muestra nombre, dirección, RSSI, tendencia,
fabricante, servicios y si el dispositivo es conectable.
- Filtra por nombre o dirección y por señal mínima; al detener el escaneo guarda
los dispositivos y sus avistamientos en Room.
- El historial permite marcar favoritos y borrar los no favoritos. Los
avistamientos de más de 30 días se eliminan al guardar.
- En Android 12+ pide `BLUETOOTH_SCAN` y `BLUETOOTH_CONNECT`; como no usa
`neverForLocation`, también puede exigir ubicación precisa. En Android 11 o
anterior la ubicación es obligatoria.

### Buscar dispositivo por señal

- Un escaneo de descubrimiento de 15 s lista los dispositivos detectados
  ordenados por RSSI. Se puede filtrar por nombre o dirección, elegir uno de la
  lista o fijar manualmente uno guardado en el historial del escáner.
- La búsqueda filtra por la dirección MAC elegida y muestra un círculo y una
  barra que crecen con la señal, el valor en dBm, las barras y el máximo/mínimo
  de la sesión, además del tiempo buscando.
- **Tendencia**: compara la media de los últimos 5 s con la de los 5 s
  anteriores. Entra en «te acercas» o «te alejas» con una diferencia de 3 dB y
  solo vuelve a «estable» si la diferencia baja a 1 dB; entre ambos valores
  conserva el estado para que no parpadee.
- **Suavizado**: mediana móvil de las últimas 3 muestras y media exponencial
  `0,7 × anterior + 0,3 × mediana`. La barra, el dBm, el máximo/mínimo y el
  pitido usan el valor suavizado.
- **Pitido**: tono corto y agudo de 90 ms con `ToneGenerator`; la cadencia va de
  una vez cada 2 s con señal muy débil a 5 veces por segundo con señal fuerte
  (intervalo limitado a 200–2000 ms). Hay interruptores de sonido y vibración
  (35 ms); en modo silencio no suena. Los recursos se liberan al parar o salir.
- **Sesión**: botón de parar, contador y pantalla encendida mientras se busca.
  La búsqueda se detiene al pasar a segundo plano o salir de la pantalla, con
  aviso. Si el dispositivo deja de anunciarse más de 10 s, se avisa de que puede
  estar fuera de alcance o dormido sin terminar la sesión.
- **Sin persistencia nueva**: no se guarda la última búsqueda y Room sigue en la
  versión 11. La señal depende de la orientación del móvil, del cuerpo, de la
  funda y de los obstáculos; es una pista de cercanía, no una distancia exacta.
  Si el dispositivo usa MAC privada rotativa, puede dejar de coincidir con la
  dirección fijada.

### Inspector GATT

- Elige un dispositivo del escaneo o del histórico y pulsa **Conectar**. La
  conexión usa `connectGatt` con `TRANSPORT_LE`, pide un MTU de 247 y descubre
  los servicios al recibir el MTU (con un respaldo de 2 s si el callback no
  llega). Hay un solo `BluetoothGatt` abierto.
- **Estados**: conectando, descubriendo, conectado y error. El timeout de
  conexión es de 15 s y el de descubrimiento otros 15 s. La conexión se cierra
  al salir, al pasar a segundo plano, al desconectar y ante cualquier fallo de
  conexión u operación.
- **Error 133**: se cierra el GATT, se espera 700 ms y se reintenta una sola
  vez. Si el segundo intento vuelve a devolver 133, se muestra un mensaje
  específico y no se insiste más.
- **Árbol GATT**: UUID completo y nombre estándar cuando se conoce; tabla
  propia de servicios 0x1800–0x1812, salud, información del dispositivo,
  batería y servicios habituales; propiedades de lectura, escritura,
  notificación e indicación; y descriptores con su UUID. Los UUID desconocidos
  se muestran tal cual, sin inventar nombres.
- **Lecturas**: botón por característica legible. El registro guarda hora, hex,
  ASCII imprimible e interpretación de `0x2A00` (nombre), `0x2A19` (batería),
  `0x2A24` (modelo), `0x2A25` (serie), `0x2A26` (firmware), `0x2A27` (hardware)
  y `0x2A29` (fabricante).
- **Notificaciones**: se activan escribiendo el CCCD `0x2902` con `0x0100`
  para notificar o `0x0200` para indicar. El registro en vivo muestra hora, hex
  y ASCII, destaca los valores que cambian, se limita a 500 entradas y se puede
  limpiar o copiar.
- **Escritura**: solo en características que la admiten; campo hex y campo de
  texto (si hay hex, manda el hex), confirmación previa con aviso de riesgo y
  escritura con respuesta por defecto, con opción sin respuesta cuando la
  característica la soporta.
- **Sin persistencia**: las lecturas, notificaciones y escrituras viven solo en
  memoria. No hay tablas nuevas ni cambios en Room; la base sigue en la versión
  11. La conexión consume batería de ambos lados y no se puede probar el
  comportamiento real de un dispositivo sin hardware BLE.

### Emulador de beacon

- Anuncia un beacon falso con `BluetoothLeAdvertiser` en modo
  `ADVERTISE_MODE_LOW_LATENCY`, potencia de TX alta y no conectable. Solo
  funciona con la app abierta y la pantalla encendida; se para en `onPause`, al
  salir y al destruir el ViewModel.
- **iBeacon**: manufacturer data de Apple (`0x004C`) con tipo `0x02`, longitud
  `0x15`, UUID de 16 bytes, `major`/`minor` de 0 a 65535 y TX power de
  calibración (por defecto −59 dBm). El UUID se valida con el formato
  `xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx`.
- **Eddystone-UID**: servicio `0xFEAA`, trama `0x00`, namespace de 10 bytes e
  instance de 6 bytes en hex, más TX power. Los botones de aleatorio generan
  ambos valores con `SecureRandom`.
- **Eddystone-URL**: servicio `0xFEAA`, trama `0x10`, potencias y URL. El
  acortado básico reconoce `http://`, `https://`, sus variantes con `www.` y los
  sufijos `.com/`, `.org/`, `.edu/`, `.net/`, `.info/`, `.biz/`, `.gov/` (con y
  sin barra). La URL debe ser ASCII y caber en el paquete.
- **Tamaños**: iBeacon 30 bytes, Eddystone-UID 25 bytes y Eddystone-URL 10 bytes
  más la URL codificada. Todos se comprueban contra el máximo BLE de 31 bytes.
- **Errores**: se comprueba `isMultipleAdvertisementSupported` y se traducen los
  `ADVERTISE_FAILED_*` (datos demasiado grandes, demasiados anunciantes, ya
  iniciado, error interno y función no soportada) a mensajes legibles.
- **Permisos**: `BLUETOOTH_ADVERTISE` en Android 12+; por debajo se usan los
  permisos normales `BLUETOOTH` y `BLUETOOTH_ADMIN` ya declarados. La pantalla
  explica el permiso y ofrece abrir los ajustes si se deniega.
- **Controles y persistencia**: empezar/parar, indicador con tipo, valores
  activos, bytes y tiempo emitiendo, botón de copiar y pantalla encendida. El
  formulario se guarda en DataStore Preferences para reaparecer; no hay tablas
  nuevas ni cambios en Room (sigue en la versión 11).

### Detector de rastreadores

- **Vigilancia por sesiones**: 30 s de escaneo y 30 s de descanso, con un máximo
de 60 min o parada manual. La pantalla se mantiene encendida. Al pasar a segundo
plano se detiene y se avisa de que solo funciona con la app abierta y
desbloqueada.
- **Puntuación local (0–9)** por dispositivo, con los datos observados:
  - sesiones vistas: 2–3 → 1 punto, 4–5 → 2, 6 o más → 3;
  - tiempo presente: 5–14 min → 1, 15–29 → 2, 30 o más → 3;
  - RSSI estable: +1 si la media reciente no ha caído más de 20 dB respecto al
    máximo y la media no es peor de −90 dBm;
  - movimiento: +2 si la correlación absoluta entre la media de RSSI de cada
    ventana y la energía del acelerómetro es ≥ 0,55 con al menos 3 ventanas con
    movimiento; +1 si la correlación es ≥ 0,35 con 2 ventanas o hay al menos 3
    cambios de tendencia mientras el móvil se mueve.
- **Estados**: *observando*; *sospechoso* si la puntuación es ≥ 3 o hay 3
sesiones y 10 min; *probable rastreador* si hay al menos 3 sesiones, 15 min,
RSSI estable, evidencia de movimiento y puntuación ≥ 5. No se inventan
porcentajes: la ficha muestra sesiones, minutos, RSSI medio, señal estable o no
y la correlación/ventanas/giros.
- **Pistas de tipo**, solo orientativas: iBeacon (`02 15` de Apple), Eddystone
(`FEAA`), Find My de Apple (`12 19` en `manufacturerData`), Tile (`FEED`/`FEEC`
o fabricante `0x00C7`), Chipolo (`FE33`), SmartTag de Samsung (`FD5A`/`FD59`),
sin nombre, no conectable y fabricantes típicos de etiquetas.
- **Aviso**: al pasar a probable se muestra un diálogo con consejos y los
botones **Es mío** (lo añade a ignorados) y **Dejar de vigilar**. Si hay permiso
de notificaciones, también se envía una notificación local con el sonido normal
del sistema; no se usa un tono personalizado. Sin permiso, el aviso en pantalla
sigue funcionando.
- **Ignorados**: los dispositivos marcados como «Es mío» se guardan en
`bt_ignored` y se pueden quitar desde los ajustes de la herramienta. Las
sesiones de vigilancia se resumen en `bt_watch_sessions`.

**Privacidad**: todo ocurre en el dispositivo. El detector no hace peticiones
de red, no usa cuentas ni servidores y no sube direcciones, nombres, RSSI ni
sesiones. La única persistencia son las dos tablas locales del detector; ni el
buscador, ni el inspector GATT ni el emulador de beacon guardan datos de sesión.
El formulario del emulador sí se recuerda en DataStore, sin datos de emisión.
La vigilancia se para al salir de la pantalla, al pasar a segundo plano y a los
60 min.

**Límites reales**: muchos AirTag, Tile y otras etiquetas cambian de dirección
MAC, por lo que cada anuncio puede parecer un dispositivo nuevo; hay redes y
modos de bajo consumo que no se pueden ver; el móvil puede no recibir anuncios
si la ubicación está apagada; y la puntuación es una heurística, no una prueba
de que alguien te siga. Sin acelerómetro no se puede comprobar el movimiento y
la puntuación máxima baja. Esta herramienta no sustituye a revisar a mano
bolsillos, bolso, coche y funda, ni a contactar con las autoridades si
corresponde.

## Permisos y por qué

| Permiso | Para qué |
| --- | --- |
| `ACCESS_NETWORK_STATE` | Saber si hay red y de qué tipo (WiFi, datos, Ethernet) |
| `ACCESS_WIFI_STATE` | Leer el estado y los datos de la WiFi |
| `CHANGE_WIFI_STATE` | Lanzar escaneos de redes WiFi cercanas |
| `CHANGE_WIFI_MULTICAST_STATE` | Recibir mDNS/SSDP en la red local |
| `INTERNET` | Test de velocidad, comprobador DNS, escáner de puertos y consultas a servidores HTTPS |
| `ACCESS_FINE_LOCATION` | Escanear WiFi en Android 12 y anteriores, leer el SSID y conservar beacons BLE sin `neverForLocation` |
| `ACCESS_COARSE_LOCATION` | Apoyo a la ubicación aproximada |
| `NEARBY_WIFI_DEVICES` | Escanear WiFi en Android 13+ sin ubicación (`neverForLocation`) |
| `BLUETOOTH` / `BLUETOOTH_ADMIN` | Escanear BLE en Android 6–11 (`maxSdkVersion="30"`) |
| `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT` | Buscar y leer dispositivos BLE en Android 12+, sin `neverForLocation` para no filtrar beacons |
| `POST_NOTIFICATIONS` | Notificación del monitor de estabilidad y aviso local del detector de rastreadores en Android 13+ |
| `FOREGROUND_SERVICE` | Mantener el monitor de estabilidad en primer plano |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Declarar el uso especial del servicio del monitor |
| `NFC` | Leer y escribir etiquetas y emular una Type 4 con HCE (`uses-feature` opcional) |
| `CAMERA` | Leer códigos QR y de barras con la cámara (`uses-feature` opcional) |
| `VIBRATE` | Vibración corta al detectar un código y al buscar un dispositivo por señal |
| `WRITE_EXTERNAL_STORAGE` | Guardar PNG en `Pictures/AsvTools` solo hasta Android 9 (`maxSdkVersion="28"`) |

Los permisos se piden desde un helper reutilizable (`core/permissions`), siempre
tras un diálogo que explica para qué se usan. El analizador de red se puede
lanzar aunque se denieguen: en ese caso el SSID aparece como «WiFi» y la
MAC/hostname pueden faltar. El lector WiFi los necesita: sin permiso o con la
ubicación apagada, las redes salen sin nombre y la pantalla avisa con un botón
para revisar los permisos o abrir la ubicación. No se guarda ni se envía nada
fuera del dispositivo.

La cámara es opcional: sin ella, el lector lo explica y permite abrir el
historial. El permiso de almacenamiento solo se declara hasta Android 9; en
Android 10 o posterior el PNG se guarda con MediaStore sin permiso.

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
  WiFi, Herramientas de Red, NFC, Códigos y Texto y datos). Cada tarjeta
  muestra su estado real: «Último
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
- **Códigos**: índice con lector y generador. El lector muestra la cámara con
  recuadro guía y linterna, o la ficha del código detectado; el generador, los
  ocho formularios, la corrección de errores, el tamaño del PNG y la vista
  previa; el historial, las pestañas Escaneados y Generados.
- **Texto y datos**: índice con ocho tarjetas. Cada pantalla muestra su entrada,
  las opciones y el resultado seleccionable con botón de copiar; el JWT y el JSON
  usan tarjetas separadas para cabecera, payload y salida.
- **Bluetooth**: índice con escáner, detector, buscador por señal, inspector
  GATT y emulador de beacons. El detector muestra los ciclos de
  escaneo/descanso, el tiempo, los dispositivos con su estado, puntuación,
  sesiones, minutos, RSSI y pistas, y un diálogo de aviso cuando algo pasa a
  probable; los ajustes listan los ignorados con un botón para quitarlos. El
  inspector muestra la conexión, el MTU, el árbol de servicios y los registros
  de lectura y notificaciones. El emulador muestra el formulario por tipo, los
  bytes del anuncio y el estado de emisión con el tiempo y los valores activos.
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
| 1.4.0 | 9 | 2026-12-07 | Bluetooth: escáner BLE, detector de rastreadores con vigilancia 30/30, puntuación local, pistas, avisos e ignorados, buscador por señal con radar, tendencia y pitidos, inspector GATT con conexión, lecturas, notificaciones y escritura, y emulador de beacons iBeacon/Eddystone; Room 11 |
| 1.3.0 | 8 | 2026-12-07 | Códigos: lector ZXing de 13 formatos, generador QR e historial; Texto y datos con 8 herramientas; Room 9 |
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
  del **monitor de estabilidad**, en el del **bufferbloat**, en el **historial
  NFC** y en la pestaña **Escaneados** de Códigos hay un botón «Exportar CSV»
  (icono de descarga).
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
- Columnas del historial de códigos escaneados: `codigo_id`, `fecha`,
  `formato`, `tipo`, `valor`.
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

## Códigos

La sección **Códigos** del hub reúne el lector de QR y códigos de barras, el
generador de QR y un historial con pestañas. Todo se procesa en el dispositivo:
no hay servicios de Google, cuentas ni envío de imágenes o contenidos.

### Lector

- Vista previa con CameraX y decodificación con **ZXing 3.5.3**. ML Kit ya no
  forma parte de la app.
- Reconoce **13 formatos en total**: QR, Data Matrix, Aztec, PDF417, Code 39,
  Code 93, Code 128, Codabar, ITF, EAN-13, EAN-8, UPC-A y UPC-E. Se puede
  alternar entre «Todos» y «Solo QR».
- El permiso de cámara se explica antes de pedirlo y se puede abrir Ajustes si
  se deniega. Si el móvil no tiene cámara, la pantalla lo dice.
- **Linterna** mientras se escanea, recuadro guía y lectura desde una **imagen
  de la galería** (`PickVisualMedia`, sin permisos de almacenamiento).
- Al detectar un código la vista se congela, hay una vibración corta y aparece
  la ficha del contenido con las acciones del tipo detectado.
- Guardado explícito en el historial, compartir, copiar y **exportar a CSV** los
  códigos escaneados.

### Generador

- Ocho tipos: **texto, URL, WiFi, vCard, email, SMS, teléfono y ubicación**.
- WiFi con WPA/WPA2, WEP y red abierta, contraseña y aviso de red oculta.
- Contacto con nombre, **puesto**, teléfono, email, empresa y **sitio web**. La
  vCard se construye con el mismo módulo que el escritor NFC, así que incluye
  `TITLE`, `URL` y el resto de campos habituales.
- Corrección de errores **L, M, Q y H** (M por defecto), PNG de **512, 1024 o
  2048 px**, margen de 4 módulos y vista previa en vivo con aviso si el
  contenido no cabe.
- **Guardar** en `Pictures/AsvTools` con MediaStore; hasta Android 9 se pide
  `WRITE_EXTERNAL_STORAGE`. Los nombres son del estilo
  `qr-wifi-casa-20261207_183000.png`.
- **Compartir** el PNG con FileProvider y **copiar** el contenido al
  portapapeles.

### Historial

- Pestañas **Escaneados** y **Generados**.
- Los escaneados se abren, comparten, borran y exportan a CSV. Los generados se
  reabren en el formulario (incluido el puesto y la web del contacto),
  comparten y borran.
- Borrar una entrada del historial **no** elimina el PNG ya guardado en
  `Pictures/AsvTools`.

## Texto y datos

Ocho utilidades locales, sin permisos y sin conexión. Cada pantalla tiene su
propio botón de copiar y funciona en tema claro y oscuro.

| Herramienta | Qué hace |
| --- | --- |
| Base64 y URL | Codifica y decodifica Base64 estándar o URL-safe, con o sin relleno, y componentes o query de URL, con intercambio de entrada y salida |
| Hashes y HMAC | MD5, SHA-1, SHA-256 y SHA-512 sobre UTF-8 en hexadecimal minúscula o Base64, más HMAC-SHA256 con clave opcional |
| JWT | Decodifica cabecera y payload en JSON indentado, muestra `exp`, `iat` y `nbf` como fechas y avisa si el token está caducado |
| JSON | Formatea con sangría de 2 o 4 espacios, minifica y valida indicando línea, columna y posición |
| Contraseñas | Longitud 8–64, juegos de caracteres, exclusión de `0O1lI`, frases de palabras, entropía en bits y fortaleza con `SecureRandom` |
| UUID | Genera uno o varios UUID v4 y los copia juntos |
| Lorem ipsum | Genera párrafos, frases o palabras, con cantidad configurable e inicio clásico opcional |
| Contador de texto | Cuenta caracteres con y sin espacios, palabras y líneas, y estima el tiempo de lectura a 200 palabras por minuto |

> **JWT:** la utilidad **no verifica la firma**. Solo decodifica el contenido;
> un token puede leerse aunque su firma no sea válida. No se usa para
> autenticar ni para comprobar la identidad de un emisor.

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
│   ├── content/                  URL y vCard compartidos entre NFC y QR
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
│   ├── bluetooth/                Escáner, detector, buscador, GATT y beacon
│   │   ├── scanner/              Escaneo, filtros e historial
│   │   ├── tracker/              Vigilancia, puntuación, pistas e ignorados
│   │   ├── finder/               Radar, tendencia, pitidos y sesión
│   │   ├── gatt/                 Conexión, árbol, lecturas y escritura
│   │   └── beacon/               Emulador iBeacon y Eddystone
│   ├── nfc/                      Herramientas NFC
│   │   ├── NfcToolsScreen        Índice de las tres herramientas
│   │   ├── reader/               Lector, parser y formato
│   │   ├── writer/               Escritor NDEF y confirmación
│   │   └── emulator/             Emulador Type 4 con HCE
│   ├── codes/                    Códigos QR y de barras
│   │   ├── scanner/              CameraX + ZXing, galería y linterna
│   │   ├── generator/            Formulario, QR, PNG e historial
│   │   └── history/              Escaneados/Generados + CSV
│   └── texttools/                Texto y datos
│       ├── codec/ hash/ jwt/ json/
│       └── password/ uuid/ lorem/ counter/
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
  estabilidad, bufferbloat, etiquetas NFC, códigos escaneados, QR generados y
  las tablas del detector de rastreadores; DataStore Preferences para el tema,
  los servidores del test, el último contenido NFC y el formulario del emulador
  de beacon.
- **Concurrencia**: corrutinas con `Semaphore` para limitar pings y
  resoluciones; el trabajo pesado fuera del hilo principal y cancelable.
- **Navegación**: rutas tipadas `@Serializable` con Navigation Compose.

## Esquema de Room (versión 11)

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
- `qr_scans`: `id`, `timestamp`, `format`, `value` y `detectedType`.
- `qr_generated`: `id`, `timestamp`, `type`, `label`, `value` y
  `errorCorrection`.
- `bt_devices`: `address` (PK), `name`, `type`, `firstSeen`, `lastSeen`,
  `maxRssi`, `avgRssi`, `manufacturer` e `isFavorite`.
- `bt_sightings`: `id`, `address` (FK a `bt_devices` con cascada), `timestamp`
  y `rssi`.
- `bt_ignored`: `address` (PK), `label` y `createdAt`.
- `bt_watch_sessions`: `id`, `address`, `label`, `startedAt`, `endedAt`,
  `scanSessions`, `presentMs`, `meanRssi`, `maxRssi`, `lastSeen`,
  `sampleCount`, `movementHits` y `movementWindows`, con índice por `address`.

La base va por la **versión 11**. Las migraciones 2 → 3, 3 → 4 y 4 → 5 añaden las
tablas de las Herramientas de Red; la 5 → 6 crea `nfc_tags`, la 6 → 7 añade
`origin`, la 7 → 8 crea `qr_scans`, la 8 → 9 crea `qr_generated`, la 9 → 10
crea `bt_devices` y `bt_sightings`, y la 10 → 11 crea `bt_ignored` y
`bt_watch_sessions`. Todas están declaradas a mano y registradas en
`DatabaseModule`; no se usa `fallbackToDestructiveMigration`, así que los datos
se conservan.

## Aviso legal

AsvTools es una herramienta para **tu propia red**. Escanear puertos o redes
ajenas sin permiso no está bien y puede ser ilegal: no lo hagas. El análisis WiFi
es pasivo (solo lee lo que el sistema expone) y no se conecta a redes ajenas, no
captura tráfico ni descifra nada. El escáner de puertos y el de mDNS/SSDP solo
deben usarse en equipos propios o con autorización expresa. Úsala solo en redes
propias o con permiso.

Hecho con cariño para Alexandersv010.
