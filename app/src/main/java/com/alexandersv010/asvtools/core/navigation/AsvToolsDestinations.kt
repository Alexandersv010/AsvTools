package com.alexandersv010.asvtools.core.navigation

import kotlinx.serialization.Serializable

// Rutas tipadas de la app. Cada pantalla tiene su propia ruta serializable,
// así la navegación no depende de cadenas de texto sueltas.

/** Hub de herramientas: pantalla de inicio. */
@Serializable
data object HubRoute

/** Pantalla de una sección del hub, con buscador y herramientas. */
@Serializable
data class HubSectionRoute(val sectionId: String)

/**
 * Enlace directo del widget y de otras apps: `asvtools://tool/<toolId>`.
 *
 * No pinta nada: resuelve la herramienta y abre su ruta normal. Un id
 * desconocido vuelve al hub.
 */
@Serializable
data class WidgetToolRoute(val toolId: String)

/** Herramientas de Red: índice agrupado por tipos. */
@Serializable
data object NetworkToolsRoute

/** Analizador de red: escaneo de la red local. */
@Serializable
data object NetworkScanRoute

/** Mapa de topología: router en el centro y dispositivos alrededor. */
@Serializable
data object NetworkTopologyRoute

/** Escáner de puertos TCP; [host] llega relleno desde el mapa de topología. */
@Serializable
data class PortScanRoute(val host: String = "")

/** Descubrimiento mDNS/Bonjour y SSDP/UPnP. */
@Serializable
data object DiscoveryRoute

/** Explorador de servicios mDNS agrupados por tipo. */
@Serializable
data object MdnsServicesRoute

/** Cámaras RTSP/ONVIF en la red local. */
@Serializable
data object CameraDiscoveryRoute

/** Dispositivos DLNA/UPnP y envío a AVTransport. */
@Serializable
data object DlnaDiscoveryRoute

/** Monitor de estabilidad: latencia, jitter, pérdida e historial. */
@Serializable
data object StabilityRoute

/** Historial de sesiones del monitor de estabilidad. */
@Serializable
data object StabilityHistoryRoute

/** Detalle de una sesión de estabilidad guardada. */
@Serializable
data class StabilityDetailRoute(val sessionId: Long)

/** Test de bufferbloat: reposo, carga y recuperación. */
@Serializable
data object BufferbloatRoute

/** Historial de resultados de bufferbloat. */
@Serializable
data object BufferbloatHistoryRoute

/** Detalle de un resultado de bufferbloat guardado. */
@Serializable
data class BufferbloatDetailRoute(val resultId: Long)

/** Comprobador de DNS: resolutores actuales, públicos y DoH. */
@Serializable
data object DnsTestRoute

/** Alertas de red: dispositivos conocidos y aviso de apariciones nuevas. */
@Serializable
data object NetworkAlertsRoute

/** Consumo de datos por app, con móvil y WiFi separados. */
@Serializable
data object DataUsageRoute

/** Comprobador de portal cautivo con la URL de detección del sistema. */
@Serializable
data object CaptivePortalRoute

/** IP pública con país, ciudad, ASN, proveedor y estado de VPN. */
@Serializable
data object PublicIpRoute

/** Whois/RDAP de un dominio o una IP. */
@Serializable
data object WhoisRoute

/** Consultas DNS por tipo y propagación entre resolutores. */
@Serializable
data object DnsLookupRoute

/** Calculadora de subred IPv4 e IPv6, sin red. */
@Serializable
data object SubnetRoute

/** Calidad de la red móvil por operador y roaming. */
@Serializable
data object CarrierQualityRoute

/** Mapa de cobertura WiFi por habitaciones. */
@Serializable
data object WifiCoverageRoute

/** Puertos abiertos del propio móvil. */
@Serializable
data object SelfPortsRoute

/** Ping a servidores de juegos con TCP. */
@Serializable
data object GamePingRoute

/** Programaciones del test de velocidad y su historial. */
@Serializable
data object SpeedMonitorRoute

/** Traceroute con comprobación de MTU. */
@Serializable
data object TracerouteRoute

/** Wake-on-LAN; [name] y [mac] llegan rellenos desde el mapa de topología. */
@Serializable
data class WolRoute(
    val name: String = "",
    val mac: String = "",
)

/** Historial de escaneos guardados. */
@Serializable
data object ScanHistoryRoute

/** Detalle de un escaneo guardado. */
@Serializable
data class ScanDetailRoute(val scanId: Long)

/** Comparación de dos escaneos; -1 significa "elige los dos últimos". */
@Serializable
data class ScanComparisonRoute(
    val firstScanId: Long = -1L,
    val secondScanId: Long = -1L,
)

/** Test de velocidad (pendiente de implementar en la siguiente pieza). */
@Serializable
data object SpeedTestRoute

/** Historial de los tests de velocidad, con su red y sus medias. */
@Serializable
data object SpeedTestHistoryRoute

/** Informe de red en PDF, con vista previa. */
@Serializable
data object NetworkReportRoute

/** Diagnóstico del router: doble NAT, UPnP y prueba de puerto. */
@Serializable
data object RouterDiagnosisRoute

/** Sección NFC: lector, escritor y emulador. */
@Serializable
data object NfcToolsRoute

/** Copiar el NDEF de una etiqueta a otra. */
@Serializable
data object NfcCloneRoute

/** Lector de etiquetas NFC. */
@Serializable
data object NfcReaderRoute

/** Escritor de etiquetas NFC. */
@Serializable
data object NfcWriterRoute

/** Escritura de la misma etiqueta NDEF en varias etiquetas seguidas. */
@Serializable
data object NfcBatchWriteRoute

/** Emulador de etiqueta NFC Type 4. */
@Serializable
data object NfcEmulatorRoute

/** Historial de etiquetas NFC guardadas. */
@Serializable
data object NfcHistoryRoute

/** Detalle de una etiqueta NFC guardada. */
@Serializable
data class NfcDetailRoute(val tagId: Long)

/** Base offline de familias de tarjetas NFC y RFID. */
@Serializable
data object NfcCardReferenceRoute

/** Códigos: lector de QR y de barras, y (más adelante) generador. */
@Serializable
data object CodesRoute

/** Lector de códigos con la cámara o desde una imagen. */
@Serializable
data object CodesScannerRoute

/** Escaneo de varios códigos a la vez, con cola y validación de IMEI. */
@Serializable
data object CodesMultiScanRoute

/** Generador de QR; -1 significa un borrador nuevo. */
@Serializable
data class CodesGeneratorRoute(val generatedId: Long = -1L)

/** Generador de códigos de barras: Code 128, Code 39, EAN-13, EAN-8 e ITF. */
@Serializable
data object BarcodeGeneratorRoute

/** Historial de códigos leídos. */
@Serializable
data object CodesHistoryRoute

/** Texto y datos: índice de utilidades de texto. */
@Serializable
data object TextToolsRoute

/** Base64 y codificación/decodificación URL. */
@Serializable
data object TextCodecRoute

/** Hashes y HMAC-SHA256. */
@Serializable
data object TextHashRoute

/** Decodificador de JWT sin verificar la firma. */
@Serializable
data object TextJwtRoute

/** Formateador, minificador y validador de JSON. */
@Serializable
data object TextJsonRoute

/** Generador de contraseñas y frases. */
@Serializable
data object TextPasswordRoute

/** Generador de UUID v4. */
@Serializable
data object TextUuidRoute

/** Generador de Lorem ipsum. */
@Serializable
data object TextLoremRoute

/** Contador de caracteres, palabras y líneas. */
@Serializable
data object TextCounterRoute

/** Conversor de texto: mayúsculas, minúsculas, título, oración y más. */
@Serializable
data object TextConverterRoute

/** Conversor de datos: CSV ↔ JSON, unidades SI/IEC y epoch ↔ fecha local. */
@Serializable
data object TextDataConverterRoute

/** Brújula y ruta: índice de orientación y recorridos. */
@Serializable
data object CompassToolsRoute

/** Brújula: rumbo, precisión y declinación magnética. */
@Serializable
data object CompassRoute

/** Rumbo del sol y de la luna con hora y GPS, sin magnetómetro. */
@Serializable
data object SunMoonRoute

/** Rastreador de ruta: mapa OpenStreetMap, grabación y panel en vivo. */
@Serializable
data object RouteTrackerRoute

/** Historial de rutas grabadas. */
@Serializable
data object RouteHistoryRoute

/** Detalle de una ruta guardada. */
@Serializable
data class RouteDetailRoute(val routeId: Long)

/** Imágenes y privacidad: índice de metadatos y tamaño. */
@Serializable
data object ImagesToolsRoute

/**
 * Limpiar metadatos. [sharedImageUri] llega rellena cuando la foto se comparte
 * desde otra app; vacía significa que se elegirá con el selector.
 */
@Serializable
data class ImageMetadataRoute(val sharedImageUri: String = "")

/** Redimensionar y comprimir; acepta también una foto compartida. */
@Serializable
data class ImageCompressRoute(val sharedImageUri: String = "")

/**
 * Comparar archivos por hash. [sharedFileUri] llega rellena cuando el archivo
 * se comparte desde otra app; vacía significa que se elegirá con el selector.
 */
@Serializable
data class ImageHashRoute(val sharedFileUri: String = "")

/** Varias imágenes a PDF: reordenar, tamaño de página, ajuste y calidad. */
@Serializable
data object ImagesToPdfRoute

/** Póster en varias hojas: rejilla de A4 o carta con solape y marcas de corte. */
@Serializable
data object PosterRoute

/** Cálculo y medición: índice de calculadoras y medidores. */
@Serializable
data object CalcMeasureRoute

/** Calculadora multiuso con pestañas; todo se calcula en el móvil. */
@Serializable
data object CalculatorRoute

/** Sonómetro aproximado con el micrófono. */
@Serializable
data object SoundMeterRoute

/** Regla calibrada con DPI o tarjeta y transportador en pantalla. */
@Serializable
data object RulerRoute

/** Medidor de luz con el sensor de luz ambiental. */
@Serializable
data object LightMeterRoute

/** Calculadora financiera: interés, préstamos, descuento e IVA, margen y ROI. */
@Serializable
data object FinanceCalcRoute

/** Calculadoras de radiofrecuencia y electrónica básica. */
@Serializable
data object RfCalcRoute

/** Batería y sistema: índice de carga, pantalla, atajos e historial. */
@Serializable
data object SystemToolsRoute

/** Diagnóstico de carga en vivo y comparación de cargadores. */
@Serializable
data object ChargingDiagnosticRoute

/** Avisos de carga por nivel alto, nivel bajo y temperatura. */
@Serializable
data object BatteryAlertsRoute

/** Historial de sesiones de carga, con filtros, gráficas y CSV. */
@Serializable
data object ChargingHistoryRoute

/** Test de colores, píxeles y multitáctil. */
@Serializable
data object ScreenTestRoute

/** Favoritas, atajos dinámicos y widget. */
@Serializable
data object ShortcutsWidgetRoute

/** Historial global de todas las herramientas. */
@Serializable
data object GlobalHistoryRoute

/** Analizador de almacenamiento: uso por tipo, grandes y duplicados. */
@Serializable
data object StorageAnalyzerRoute

/** Documentos: escáner de PDF y biblioteca local. */
@Serializable
data object DocumentsRoute

/** Escáner: cámara, esquinas y varias páginas. */
@Serializable
data object DocumentScannerRoute

/** Documentos guardados: lista, búsqueda y acciones. */
@Serializable
data object DocumentLibraryRoute

/** Utilidades de PDF: unir, separar, comprimir y pasar a JPG. */
@Serializable
data object PdfToolsRoute

/** Diagnóstico del dispositivo: índice de sensores, hardware y apps. */
@Serializable
data object DeviceToolsRoute

/** Sensores en vivo con gráficas y lista completa. */
@Serializable
data object DeviceSensorsRoute

/** Batería real: salud, capacidad, temperatura y gráficas. */
@Serializable
data object DeviceBatteryRoute

/** Almacenamiento, RAM, CPU y datos del sistema. */
@Serializable
data object DeviceHardwareRoute

/** Test de altavoz y micrófono. */
@Serializable
data object AvTestRoute

/** Benchmark ligero de CPU y RAM. */
@Serializable
data object DeviceBenchmarkRoute

/** Apps instaladas, exportar APK y revisar permisos. */
@Serializable
data object PackagesRoute

/** Seguridad práctica: índice de auditoría, ficha y firmas. */
@Serializable
data object SecurityRoute

/** Auditoría de apps instaladas, con riesgo, filtros y CSV. */
@Serializable
data object SecurityAuditRoute

/** Ficha de una app; un paquete vacío abre el buscador. */
@Serializable
data class AppDetailRoute(val packageName: String = "")

/** Firmas repetidas y nombres parecidos. */
@Serializable
data object SecuritySignaturesRoute

/** Analizar un enlace sin abrirlo. */
@Serializable
data object LinkAnalysisRoute

/** Huella SHA-256 de un archivo elegido. */
@Serializable
data object FileHashRoute

/** Historial de análisis de seguridad guardados. */
@Serializable
data object SecurityHistoryRoute

/** Ajustes de la sección: clave opcional, reputación y consumo. */
@Serializable
data object SecuritySettingsRoute

/** Detección de root: señales, gestor probable y explicación. */
@Serializable
data object RootDetectionRoute

/** Ocultar texto en una imagen con esteganografía LSB. */
@Serializable
data object StegoHideRoute

/** Leer el texto oculto en una imagen. */
@Serializable
data object StegoReadRoute

/** Audio: índice de tonos, emergencias y morse. */
@Serializable
data object AudioRoute

/** Generador de tonos, ruido blanco/rosa y barridos de frecuencia. */
@Serializable
data object ToneGeneratorRoute

/** Analizador de espectro de audio con FFT y escala logarítmica. */
@Serializable
data object SpectrumRoute

/** Silbato y sirena de emergencia, con linterna opcional. */
@Serializable
data object AudioEmergencyRoute

/** Morse con linterna, tonos o los dos. */
@Serializable
data object MorseRoute

/** Cuentagotas: color del centro de la cámara en HEX, RGB y HSL. */
@Serializable
data object EyedropperRoute

/** Códigos 2FA (TOTP) con las cuentas cifradas en el Keystore. */
@Serializable
data object TotpRoute

/** Mapas y GPS: índice de coordenadas, mapas y navegación. */
@Serializable
data object MapsGpsRoute

/** Conversor de coordenadas: decimal, GMS, GDM, UTM y MGRS. */
@Serializable
data object CoordinateConverterRoute

/** Waypoints: lista de puntos guardados. */
@Serializable
data object WaypointsRoute

/**
 * Alta o edición de un waypoint. [waypointId] -1 crea uno nuevo; [hasPoint]
 * indica que [latitude] y [longitude] vienen ya rellenas desde el conversor.
 */
@Serializable
data class WaypointEditRoute(
    val waypointId: Long = -1L,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val hasPoint: Boolean = false,
)

/** Detalle de un waypoint guardado. */
@Serializable
data class WaypointDetailRoute(val waypointId: Long)

/** Mapa sin conexión; [waypointId] mayor que 0 abre con ese waypoint elegido. */
@Serializable
data class OfflineMapRoute(val waypointId: Long = -1L)

/** Mapa offline desde un archivo MBTiles local (teselas ráster). */
@Serializable
data object MbTilesMapRoute

/** Sensores: índice de movimiento y entorno. */
@Serializable
data object SensorsRoute

/** Nivel de burbuja con el acelerómetro y el cero guardado. */
@Serializable
data object BubbleLevelRoute

/** Detector de metales con el magnetómetro y referencia ajustable. */
@Serializable
data object MetalDetectorRoute

/** Altímetro y barómetro, con GPS opcional e historial de lecturas. */
@Serializable
data object AltimeterRoute

/** Velocímetro HUD por GPS. */
@Serializable
data object SpeedometerRoute

/** Afinador con el micrófono: cromático, guitarra y bajo. */
@Serializable
data object TunerRoute

/** Bluetooth: escáner BLE y futuras herramientas de radio. */
@Serializable
data object BtToolsRoute

/** Escáner BLE: dispositivos cercanos, filtros y umbral de señal. */
@Serializable
data object BtScannerRoute

/** Historial de dispositivos BLE conocidos. */
@Serializable
data object BtHistoryRoute

/** Detalle de un dispositivo BLE por dirección MAC. */
@Serializable
data class BtDeviceDetailRoute(val address: String)

/** Detector de rastreadores BLE: vigilancia por sesiones y avisos. */
@Serializable
data object BtTrackerRoute

/** Ajustes del detector: dispositivos ignorados. */
@Serializable
data object BtTrackerSettingsRoute

/** Buscador de un dispositivo BLE por señal (radar de cercanía). */
@Serializable
data object BtFinderRoute

/** Inspector GATT: conexión, servicios, lecturas y escrituras. */
@Serializable
data object BtGattRoute

/** Emulador de beacon BLE: iBeacon y Eddystone. */
@Serializable
data object BtBeaconRoute

/** Salud: deporte, alimentación y mente. */
@Serializable
data object HealthRoute

/** Temporizador de intervalos con voz, pitido y vibración. */
@Serializable
data object IntervalTimerRoute

/** Diario de entrenamiento: sesiones y ejercicios. */
@Serializable
data object WorkoutDiaryRoute

/** Alta o edición de una sesión; -1 crea una nueva. */
@Serializable
data class WorkoutSessionRoute(val sessionId: Long = -1L)

/** Calculadora de 1RM, porcentajes y discos. */
@Serializable
data object StrengthCalcRoute

/** Metrónomo de cadencia para correr o pedalear. */
@Serializable
data object MetronomeRoute

/** Prueba de forma física: marcha de 6 minutos y escalón de Harvard. */
@Serializable
data object FitnessTestRoute

/** Estiramientos guiados con cuenta atrás y voz. */
@Serializable
data object StretchingRoute

/** Diario de comidas con totales y objetivo. */
@Serializable
data object FoodDiaryRoute

/** Macros, IMC y gasto total. */
@Serializable
data object MacrosRoute

/** Lector de códigos de barras de alimentos. */
@Serializable
data object FoodBarcodeRoute

/** Recordatorio de agua. */
@Serializable
data object WaterRoute

/** Planificador de comidas y lista de la compra. */
@Serializable
data object MealPlanRoute

/** Temporizador de ayuno. */
@Serializable
data object FastingRoute

/** Recetario con macros. */
@Serializable
data object RecipesRoute

/** Alta o edición de una receta; -1 crea una nueva. */
@Serializable
data class RecipeEditRoute(val recipeId: Long = -1L)

/** Respiración guiada. */
@Serializable
data object BreathingRoute

/** Meditación con racha. */
@Serializable
data object MeditationRoute

/** Diario de ánimo. */
@Serializable
data object MoodRoute

/** Ruido blanco en segundo plano. */
@Serializable
data object WhiteNoiseRoute

/** Higiene del sueño. */
@Serializable
data object SleepRoute

/** Pausas activas. */
@Serializable
data object ActiveBreaksRoute

/** Clientes: altas de cuentas de Google y su Chromecast. */
@Serializable
data object ClientsRoute

/** Alta o edición de una cuenta de cliente; -1 crea una nueva. */
@Serializable
data class ClientAccountFormRoute(val accountId: Long = -1L)

/** Detalle de una cuenta de cliente guardada. */
@Serializable
data class ClientAccountDetailRoute(val accountId: Long)

/** Modo entrega: asistente para dejar un Chromecast listo en casa del cliente. */
@Serializable
data object DeliveryModeRoute

/** Visitas de todos los clientes, de la más reciente a la más antigua. */
@Serializable
data object ClientVisitsRoute

/** Recordatorios sueltos con fecha y nota. */
@Serializable
data object RemindersRoute

/** Presupuestos y recibos: lista, búsqueda y orden por fecha. */
@Serializable
data object QuotesRoute

/** Alta o edición de un presupuesto o recibo; -1 crea uno nuevo. */
@Serializable
data class QuoteFormRoute(
    val quoteId: Long = -1L,
    val type: String = "QUOTE",
)

/** Detalle de un presupuesto o recibo guardado. */
@Serializable
data class QuoteDetailRoute(val quoteId: Long)

/** Alta o edición de un recordatorio; -1 crea uno nuevo. */
@Serializable
data class ReminderFormRoute(val reminderId: Long = -1L)

/** Utilidades: cuadro de mando, copia de seguridad, notas y mapa de calor. */
@Serializable
data object UtilitiesRoute

/** Cuadro de mando: accesos rápidos, red, velocidad y rachas. Se abre desde el hub. */
@Serializable
data object DashboardRoute

/** Copia de seguridad completa, cifrada con contraseña. */
@Serializable
data object BackupRoute

/** Notas rápidas con etiquetas, buscador y fijadas. */
@Serializable
data object QuickNotesRoute

/** Mapa de calor WiFi sobre una cuadrícula simple. */
@Serializable
data object WifiHeatmapRoute

/** Duplicados por SHA-256 en carpetas elegidas con el selector del sistema. */
@Serializable
data object DuplicateFinderRoute

/** WiFi: redes cercanas e información de la red actual. */
@Serializable
data object WifiRoute

/** Distancia al router con Wi-Fi RTT (802.11mc). */
@Serializable
data object WifiRttRoute

/** Dispositivos cercanos con Wi-Fi Direct y Wi-Fi Aware. */
@Serializable
data object NearbyWifiRoute

/** Impresoras 3D: índice de la sección. */
@Serializable
data object PrintersRoute

/** Impresoras 3D: lista de perfiles guardados y descubrimiento local. */
@Serializable
data object PrinterListRoute

/** Alta o edición de una impresora; -1 crea una nueva. */
@Serializable
data class PrinterFormRoute(
    val printerId: Long = -1L,
    val prefillName: String = "",
    val prefillType: String = "",
    val prefillUrl: String = "",
)

/** Monitor de una impresora: estado, control, avisos y cámara. */
@Serializable
data class PrinterMonitorRoute(val printerId: Long)

/** Analizador de G-code: tiempo, filamento, capas y avisos de seguridad. */
@Serializable
data object GcodeAnalyzerRoute

/** Calculadora de coste y consumo; admite gramos y horas del analizador. */
@Serializable
data class PrintCostRoute(
    val prefillGrams: Double = -1.0,
    val prefillHours: Double = -1.0,
)

/** QR WiFi de la placa de la impresora. */
@Serializable
data object WifiQrRoute

/** Bobinas de filamento: inventario local, consumo y etiquetas NFC OpenSpool. */
@Serializable
data object FilamentSpoolsRoute

/** STL y modelos 3D: índice de la sección. */
@Serializable
data object StlsRoute

/** STL: visor 3D y medidas del modelo. */
@Serializable
data object StlViewerRoute

/** STL: reparación básica de la malla. */
@Serializable
data object StlRepairRoute

/** STL: escalar, girar, centrar y apoyar sobre la cama. */
@Serializable
data object StlTransformRoute

/** STL: cortar por un plano X, Y o Z. */
@Serializable
data object StlCutRoute

/** STL: convertir entre STL, 3MF y OBJ. */
@Serializable
data object StlConvertRoute

/** STL: generar desde una imagen (litofanía, heightmap o silueta). */
@Serializable
data object StlImageRoute

/** STL: generar desde texto con una fuente del sistema. */
@Serializable
data object StlTextRoute

/** STL: generar un QR extruido, con placa y texto opcionales. */
@Serializable
data object StlQrRoute

/** STL: piezas paramétricas (caja, tubo, arandela, soporte, organizador...). */
@Serializable
data object StlParametricRoute

/** Área por GPS: recorre el perímetro y calcula superficie y perímetro. */
@Serializable
data object GpsAreaRoute

/** Rango auditivo: barrido de tono para estimar el límite audible. */
@Serializable
data object HearingRangeRoute

/** Test de reacción táctil en milisegundos. */
@Serializable
data object ReactionTestRoute

/** Calculadora de materiales de obra: pintura, baldosas, suelo y hormigón. */
@Serializable
data object MaterialsCalcRoute

/** Tablas de taller: roscas, brocas y tacos. */
@Serializable
data object WorkshopTablesRoute

/** Alarma o temporizador que se quita con un QR, un código o una frase. */
@Serializable
data object QrAlarmRoute

/** Test de fuga de IP pública y DNS. */
@Serializable
data object IpLeakTestRoute

/** Chequeo de móvil de segunda mano con puntuación. */
@Serializable
data object SecondHandCheckRoute

/** Tabla periódica offline y calculadora de moles y disoluciones. */
@Serializable
data object PeriodicTableRoute

/** Estadística: percentiles, regresiones e histograma. */
@Serializable
data object StatisticsRoute

/** Ajustes de la app. */
@Serializable
data object SettingsRoute
