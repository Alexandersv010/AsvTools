package com.alexandersv010.asvtools.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.alexandersv010.asvtools.data.local.entity.BtDeviceEntity
import com.alexandersv010.asvtools.data.local.entity.BtIgnoredEntity
import com.alexandersv010.asvtools.data.local.entity.BtSightingEntity
import com.alexandersv010.asvtools.data.local.entity.BtWatchSessionEntity
import com.alexandersv010.asvtools.data.local.entity.BufferbloatResultEntity
import com.alexandersv010.asvtools.data.local.entity.CarrierQualitySampleEntity
import com.alexandersv010.asvtools.data.local.entity.ChargingSessionEntity
import com.alexandersv010.asvtools.data.local.entity.ClientAccountEntity
import com.alexandersv010.asvtools.data.local.entity.ClientVisitEntity
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.FastEntity
import com.alexandersv010.asvtools.data.local.entity.FilamentSpoolEntity
import com.alexandersv010.asvtools.data.local.entity.FoodEntryEntity
import com.alexandersv010.asvtools.data.local.entity.FoodProductEntity
import com.alexandersv010.asvtools.data.local.entity.ActiveBreakEntity
import com.alexandersv010.asvtools.data.local.entity.MealPlanEntity
import com.alexandersv010.asvtools.data.local.entity.MeditationSessionEntity
import com.alexandersv010.asvtools.data.local.entity.MoodEntryEntity
import com.alexandersv010.asvtools.data.local.entity.RecipeEntity
import com.alexandersv010.asvtools.data.local.entity.RecipeItemEntity
import com.alexandersv010.asvtools.data.local.entity.ShoppingItemEntity
import com.alexandersv010.asvtools.data.local.entity.SleepCheckEntity
import com.alexandersv010.asvtools.data.local.entity.WaterLogEntity
import com.alexandersv010.asvtools.data.local.entity.KnownNetworkDeviceEntity
import com.alexandersv010.asvtools.data.local.entity.NetworkDeviceEntity
import com.alexandersv010.asvtools.data.local.entity.NetworkSightingEntity
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import com.alexandersv010.asvtools.data.local.entity.PressureReadingEntity
import com.alexandersv010.asvtools.data.local.entity.PrintCostEstimateEntity
import com.alexandersv010.asvtools.data.local.entity.PrinterEntity
import com.alexandersv010.asvtools.data.local.entity.QrGeneratedEntity
import com.alexandersv010.asvtools.data.local.entity.QuickNoteEntity
import com.alexandersv010.asvtools.data.local.entity.QuoteClientEntity
import com.alexandersv010.asvtools.data.local.entity.QuoteDocumentEntity
import com.alexandersv010.asvtools.data.local.entity.ReminderEntity
import com.alexandersv010.asvtools.data.local.entity.QrScanEntity
import com.alexandersv010.asvtools.data.local.entity.RouteEntity
import com.alexandersv010.asvtools.data.local.entity.RoutePointEntity
import com.alexandersv010.asvtools.data.local.entity.ScannedDocumentEntity
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedScheduleEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedScheduleResultEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedTestRecordEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySampleEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity
import com.alexandersv010.asvtools.data.local.entity.ToolHistoryEntity
import com.alexandersv010.asvtools.data.local.entity.TotpAccountEntity
import com.alexandersv010.asvtools.data.local.entity.WaypointEntity
import com.alexandersv010.asvtools.data.local.entity.WifiHeatPointEntity
import com.alexandersv010.asvtools.data.local.entity.WifiRoomEntity
import com.alexandersv010.asvtools.data.local.entity.WifiRoomScanEntity
import com.alexandersv010.asvtools.data.local.entity.WolDeviceEntity
import com.alexandersv010.asvtools.data.local.entity.SecurityQueryEntity
import com.alexandersv010.asvtools.data.local.entity.WorkoutSessionEntity
import com.alexandersv010.asvtools.data.local.entity.WorkoutSetEntity

/**
 * Base de datos local de AsvTools.
 *
 * Versión 36: añade `charging_sessions` (historial de sesiones de carga con
 * nivel, duración, enchufe, temperatura máxima y muestras para las gráficas).
 *
 * Versión 35: añade `filament_spools` (inventario local de bobinas de filamento).
 *
 * Versión 34: añade `quote_documents` (presupuestos y recibos con sus líneas
 * en JSON y los importes en céntimos) y `quote_clients` (clientes guardados).
 *
 * Versión 33: añade `print_cost_estimates` (cálculos de coste de impresión
 * guardados).
 *
 * Versión 32: añade `printers` (perfiles de impresoras 3D con su clave de API
 * cifrada).
 *
 * Versión 31: añade `quick_notes` (notas rápidas con etiquetas y fijadas) y
 * `wifi_heat_points` (puntos medidos del mapa de calor WiFi).
 *
 * Versión 30: añade `client_visits` (historial de visitas de cada cliente) y
 * `reminders` (avisos sueltos con fecha y nota).
 *
 * Versión 29: añade `speed_tests`, el historial de velocidad con la red
 * (SSID), las cifras y si el test fue por datos móviles.
 *
 * Versión 28: añade `network_devices`, la memoria por red del analizador de
 * red (IP, MAC si existe, nombre puesto a mano, tipo y motivo).
 *
 * Versión 27: añade `security_queries`, el resumen de las consultas de
 * «Seguridad práctica». No guarda la lista de apps.
 *
 * Versión 26: añade las tablas de «Mente»: ánimo, meditación, sueño y pausas.
 *
 * Versión 25: añade las tablas de «Alimentación»: diario, productos, agua,
 * plan, lista de la compra, recetas con ingredientes y ayunos.
 *
 * Versión 24: añade `workout_sessions` y `workout_sets` para el diario de
 * entrenamiento de «Salud».
 *
 * Versión 23: añade `client_accounts` para las cuentas de clientes; la
 * contraseña se guarda cifrada con una clave del Android Keystore.
 *
 * Versión 22: añade `scanned_documents` para los PDF del escáner.
 *
 * Versión 21: añade `tool_history` para las acciones del historial global.
 *
 * Versión 20: escaneos de red, sus dispositivos, resultados del test de
 * velocidad, sesiones de estabilidad, resultados de bufferbloat, etiquetas NFC,
 * códigos leídos, códigos generados, dispositivos BLE con sus avistamientos,
 * las tablas del detector de rastreadores, las rutas con sus puntos y sus
 * estadísticas (`routes` y `route_points`), las cuentas TOTP con su secreto
 * cifrado (`totp_accounts`), los waypoints de «Mapas y GPS» (`waypoints`), las
 * lecturas del altímetro (`pressure_readings`), los dispositivos conocidos de
 * las alertas de red (`network_known_devices` y `network_sightings`) y los
 * equipos de Wake-on-LAN (`wol_devices`) y las programaciones del test de
 * velocidad con su historial (`speed_schedules` y `speed_schedule_results`), la
 * calidad por operador (`carrier_quality_samples`) y el mapa de cobertura WiFi
 * (`wifi_rooms` y `wifi_room_scans`).
 * Las migraciones 1 → 2 … 19 → 20 están en [DatabaseMigrations] y se registran
 * en el builder de Hilt.
 */
@Database(
    entities = [
        ScanEntity::class,
        DeviceEntity::class,
        SpeedTestResultEntity::class,
        StabilitySessionEntity::class,
        StabilitySampleEntity::class,
        BufferbloatResultEntity::class,
        NfcTagEntity::class,
        QrScanEntity::class,
        QrGeneratedEntity::class,
        BtDeviceEntity::class,
        BtSightingEntity::class,
        BtIgnoredEntity::class,
        BtWatchSessionEntity::class,
        RouteEntity::class,
        RoutePointEntity::class,
        TotpAccountEntity::class,
        WaypointEntity::class,
        PressureReadingEntity::class,
        KnownNetworkDeviceEntity::class,
        NetworkSightingEntity::class,
        WolDeviceEntity::class,
        SpeedScheduleEntity::class,
        SpeedScheduleResultEntity::class,
        CarrierQualitySampleEntity::class,
        WifiRoomEntity::class,
        WifiRoomScanEntity::class,
        ToolHistoryEntity::class,
        ScannedDocumentEntity::class,
        ClientAccountEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        FoodEntryEntity::class,
        FoodProductEntity::class,
        WaterLogEntity::class,
        MealPlanEntity::class,
        ShoppingItemEntity::class,
        RecipeEntity::class,
        RecipeItemEntity::class,
        FastEntity::class,
        MoodEntryEntity::class,
        MeditationSessionEntity::class,
        SleepCheckEntity::class,
        ActiveBreakEntity::class,
        SecurityQueryEntity::class,
        NetworkDeviceEntity::class,
        SpeedTestRecordEntity::class,
        ClientVisitEntity::class,
        ReminderEntity::class,
        QuickNoteEntity::class,
        WifiHeatPointEntity::class,
        PrinterEntity::class,
        PrintCostEstimateEntity::class,
        QuoteDocumentEntity::class,
        QuoteClientEntity::class,
        FilamentSpoolEntity::class,
        ChargingSessionEntity::class,
    ],
    version = 36,
    exportSchema = true,
)
abstract class AsvToolsDatabase : RoomDatabase() {

    abstract fun scanDao(): ScanDao

    abstract fun speedTestDao(): SpeedTestDao

    abstract fun speedTestRecordDao(): SpeedTestRecordDao

    abstract fun stabilityDao(): StabilityDao

    abstract fun bufferbloatDao(): BufferbloatDao

    abstract fun nfcTagDao(): NfcTagDao

    abstract fun qrScanDao(): QrScanDao

    abstract fun qrGeneratedDao(): QrGeneratedDao

    abstract fun btDao(): BtDao

    abstract fun routeDao(): RouteDao

    abstract fun totpAccountDao(): TotpAccountDao

    abstract fun waypointDao(): WaypointDao

    abstract fun pressureReadingDao(): PressureReadingDao

    abstract fun networkAlertsDao(): NetworkAlertsDao

    abstract fun wolDeviceDao(): WolDeviceDao

    abstract fun speedScheduleDao(): SpeedScheduleDao

    abstract fun carrierQualityDao(): CarrierQualityDao

    abstract fun wifiCoverageDao(): WifiCoverageDao

    abstract fun toolHistoryDao(): ToolHistoryDao

    abstract fun scannedDocumentDao(): ScannedDocumentDao

    abstract fun clientAccountDao(): ClientAccountDao

    abstract fun workoutDao(): WorkoutDao

    abstract fun foodDao(): FoodDao

    abstract fun mindDao(): MindDao

    abstract fun securityQueryDao(): SecurityQueryDao

    abstract fun networkDeviceDao(): NetworkDeviceDao

    abstract fun clientVisitDao(): ClientVisitDao

    abstract fun reminderDao(): ReminderDao

    abstract fun quickNoteDao(): QuickNoteDao

    abstract fun wifiHeatPointDao(): WifiHeatPointDao

    abstract fun printerDao(): PrinterDao

    abstract fun printCostEstimateDao(): PrintCostEstimateDao

    abstract fun quoteDao(): QuoteDao

    abstract fun dashboardDao(): DashboardDao

    abstract fun filamentSpoolDao(): FilamentSpoolDao

    abstract fun chargingSessionDao(): ChargingSessionDao

    companion object {
        const val DATABASE_NAME = "asvtools.db"

        /** Versión actual; la copia de seguridad la usa para validar el archivo. */
        const val VERSION = 36
    }
}
