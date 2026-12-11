# 🧰 AsvTools

Setenta y una herramientas de red, sensores, imágenes, texto, documentos y cuentas de clientes en una app Android. Para resolver cosas del móvil sin cuentas, sin anuncios y sin telemetría: todo se queda en el dispositivo.

[⬇️ Descargar la última APK](https://github.com/Alexandersv010/AsvTools/releases/latest) · [Cambios](CHANGELOG.md)

**Android 8.0 o superior.** Gratis y sin cuenta. Funciona sin conexión salvo las herramientas de red.

## Secciones

| Sección | Nº | Qué hace |
| --- | --- | --- |
| 📶 Red | 21 | WiFi, test de velocidad, DNS, whois, traceroute, subred, WoL, ping a juegos y más |
| 📡 NFC | 3 | Lee, escribe y emula etiquetas |
| ▦ Códigos | 2 | Lee QR y barras, y genera QR |
| 🔤 Texto | 8 | Base64, hashes, JWT, JSON, contraseñas, UUID, lorem y contador |
| 🔵 Bluetooth | 5 | Escáner, detector, buscador, GATT y beacon |
| 🧭 Brújula y ruta | 2 | Brújula y rastreador GPS con GPX |
| 🖼️ Imágenes | 4 | Metadatos, compresión, hashes y 2FA |
| 🧮 Cálculo | 3 | Calculadora, sonómetro y luxómetro |
| 🗺️ Mapas | 3 | Coordenadas, waypoints y mapa sin conexión |
| 📈 Sensores | 4 | Burbuja, altímetro, velocímetro y afinador |
| 🔊 Audio | 3 | Tonos, emergencia y morse |
| 🔋 Sistema | 4 | Carga, pantalla, atajos e historial |
| 📄 Documentos | 2 | Escáner a PDF y biblioteca |
| 🔧 Diagnóstico | 6 | Sensores, batería, hardware, audio, benchmark y apps |
| 👥 Clientes | 1 | Altas de cuentas de Google: correo, contraseña y Chromecast |

## Compilar

Necesitas JDK 17 y el SDK de Android 35.

```bash
./gradlew :app:assembleDebug
```

La APK firmada la crea GitHub Actions al empujar un tag `v*`. Sin firma, la release local sale como `app-release-unsigned.apk`.
