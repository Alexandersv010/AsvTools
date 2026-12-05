# Registro de cambios de AsvTools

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
