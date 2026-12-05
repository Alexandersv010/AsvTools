# Registro de cambios de AsvTools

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
