# Registro de cambios de AsvTools

## 1.2.0 — 2026-12-06

Esta versión añade las **Herramientas NFC** con lector, escritor y emulador de
etiquetas. `versionCode` pasa a **7** y `versionName` a **1.2.0**.

### Sección NFC

- Nuevo índice **NFC** en el hub con las tres herramientas y su estado.
- Permisos `NFC` y `uses-feature` de NFC opcional: el resto de la app sigue
  funcionando en móviles sin NFC.

### Lector de etiquetas

- Interpreta URI, texto (UTF-8/UTF-16 con idioma), Smart Poster, WiFi en formato
  WSC y en el formato propio de AsvTools, vCard y MIME genérico; lo desconocido
  se muestra con su TNF, tipo y tamaño.
- `enableReaderMode` con NFC-A/B/F/V, desactivado al salir de la pantalla.
- Guardado explícito en el historial, compartir, copiar y exportar a CSV.

### Escritor de etiquetas

- Contenidos: URL (normaliza el esquema a `https://`), WiFi WSC (WPA, WPA2, WPA3
  y abierta, con aviso de red oculta), vCard, texto plano y «Abrir AsvTools»
  mediante `asvtools://open`.
- Previsualización exacta construyendo el NDEF y parseándolo con el parser del
  lector, con tipo, tamaño y resumen.
- Confirmación previa con el contenido y aviso de sobrescritura; nunca escribe
  sin pulsar el botón y acercar la etiqueta.
- Escritura con `Ndef` (conexión, comprobación de `maxSize`, escritura y cierre
  en `finally`) y `NdefFormatable` cuando no hay NDEF; errores claros si no cabe
  o está bloqueada, con timeout y reintento manual.
- Bloqueo opcional como solo lectura, apagado por defecto y con doble
  confirmación irreversible.
- `enableForegroundDispatch` propio durante la espera, sin convivir con el
  reader mode.

### Emulador de etiqueta Type 4

- El móvil se comporta como una etiqueta **NFC Forum Type 4** con el NDEF
  elegido, mediante `HostApduService` y el AID `D2760000850101` en el grupo
  `other`.
- CC versión 2.0, MLe `003B`, MLc `0034` y escritura cerrada: se anuncia como
  solo lectura. READ BINARY con offset y longitud; el resto de comandos se
  rechazan y no se implementa escritura.
- SELECT del AID con solo `9000`, sin FCI, por compatibilidad con iOS.
- Hasta 1022 bytes de NDEF; solo con la app abierta, pantalla encendida, móvil
  desbloqueado y NFC activo. La pantalla muestra los SELECT recibidos.
- El último contenido emulado se guarda en DataStore y reaparece seleccionado.

### Historial y base de datos

- `nfc_tags.origin` distingue **leída** de **escrita** en el historial, el
  detalle y el CSV (`origen`).
- **Room 7**: la migración 5 → 6 crea `nfc_tags` y la 6 → 7 añade `origin` con
  valor por defecto `READ`. Sin migración destructiva; los historiales
  anteriores se conservan.

### Build, CI y documentación

- `versionName` 1.2.0 y `versionCode` 7; agentes de usuario de velocidad
  `AsvTools/1.2.0`.
- El workflow toma el nombre del APK del `versionName`
  (`AsvTools-1.2.0.apk`) y los tags `v*` exigen los cuatro secretos `SIGNING_*`.
- README con la sección NFC, sus límites reales y el esquema de Room 7.

## 1.1.0 — 2026-12-05

Esta versión añade las **Herramientas de Red** y cierra el tráfico en claro de
la app. `versionCode` pasa a **6** y `versionName` a **1.1.0**.

### Herramientas de Red (nuevo índice)

- Nuevo módulo **Herramientas de Red** en el hub, con acceso a las cinco
  herramientas y a sus últimos resultados.
- Navegación tipada para el índice y para cada herramienta.

### Escáner de puertos

- Analiza un host IPv4 o un nombre y comprueba los puertos TCP habituales.
- Muestra puertos abiertos, tiempos y progreso, con cancelación.
- Historico de análisis y exportación a CSV.
- Solo conexiones TCP normales: sin root, sin sockets raw y sin explotar
  servicios.

### mDNS/SSDP

- Descubre servicios y dispositivos anunciados en la red local con
  multidifusión (`CHANGE_WIFI_MULTICAST_STATE`).
- Lista nombre, host y dirección de cada servicio encontrado.
- Sin conexiones a los servicios ni cambios en los dispositivos.

### Monitor de estabilidad

- Servicio en primer plano con notificación (`FOREGROUND_SERVICE` y
  `FOREGROUND_SERVICE_SPECIAL_USE`).
- Registra latencia TCP, pérdida y jitter, y muestra el historial con
  exportación a CSV.
- Se puede detener desde la app o desde la notificación.

### Bufferbloat

- Mide la latencia base y la latencia bajo carga de descarga y subida.
- Calcula una nota **A–F** y muestra las tres fases, el historial y la
  exportación a CSV.
- Compara pruebas anteriores con flechas y color.

### Comprobador de DNS

- Comprueba el DNS del sistema, resolutores públicos por UDP/53 y DNS sobre
  HTTPS (DoH).
- Compara respuestas y avisa de posibles secuestros de DNS sin afirmarlo con
  certeza.
- Permite compartir el resultado como texto; no guarda las consultas.

### Seguridad de red

- **Retirado** `android:usesCleartextTraffic="true"` del manifiesto.
- Los servidores incluidos usan solo HTTPS; los personalizados de Ajustes deben
  ser HTTPS.
- Sin `networkSecurityConfig`: no se permiten dominios HTTP concretos ni
  excepciones globales.
- Los agentes de usuario de velocidad pasan a `AsvTools/1.1.0`.

### Base de datos

- **Room 5**: nuevas tablas `stability_sessions`, `stability_samples` y
  `bufferbloat_results`.
- Migraciones 2 → 3, 3 → 4 y 4 → 5 declaradas a mano; sin migración
  destructiva.
- Los historiales anteriores se conservan.

### Build, CI y documentación

- Workflow `build-apk.yml`: compila debug y release, decodifica el keystore
  desde `SIGNING_KEY_BASE64`, firma la release, la verifica con
  `apksigner verify` y la adjunta al Release como
  `AsvTools-1.1.0.apk`.
- Los tags `v*` **exigen** los secretos de firma; si faltan, el workflow falla
  y no publica una APK sin firmar.
- En `main` sin secretos se sube el release sin firmar como artifact y el
  workflow sigue en verde.
- README actualizado con las Herramientas de Red, los permisos, la versión 5 de
  Room, la firma y la tabla de versiones.
- Emulación NFC planificada para **1.2.0**; no se incluye en esta versión.

## 1.0.0 — 2026

Primera versión completa de AsvTools.

### Hub

- Cada tarjeta muestra su estado real: último escaneo (hora y dispositivos),
  último test de velocidad (descarga y subida) y red actual (SSID y señal).
- Estado vacío («Sin datos todavía») y versión de la app en un pie discreto.

### Analizador de red

- Escaneo real de la red local, progreso, cancelación y guardado en Room.
- Historial, detalle y comparación entre escaneos.
- **Exportar el historial a CSV** y compartirlo con `FileProvider`.

### Test de velocidad

- Latencia TCP, descarga y subida con velocímetro, fases y resultado.
- Servidores configurables y aviso de consumo de datos.
- Historial con comparación y **exportación a CSV**.

### WiFi

- Ficha de la red conectada: SSID, BSSID, IP, máscara, gateway, DNS, DHCP,
  enlace, frecuencia, canal, banda, ancho, seguridad, estándar y señal.
- Redes cercanas con filtros, agrupación mesh, congestión por canal y detalle.
- Cuenta atrás cuando Android limita los escaneos.

### Acabado

- Splash con `core-splashscreen` (color semilla e icono, sin pantalla blanca).
- Tema claro/oscuro, textos del sistema al 130 %, iconos con descripción y
  objetivos táctiles de 48 dp.
- Release con R8 y `isShrinkResources`, reglas para Room, Hilt y rutas
  `@Serializable`.
- README completo (herramientas, límites, permisos, compilación y aviso legal).
