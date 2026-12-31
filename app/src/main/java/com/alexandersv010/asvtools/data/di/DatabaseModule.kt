package com.alexandersv010.asvtools.data.di

import android.content.Context
import androidx.room.Room
import com.alexandersv010.asvtools.data.local.AsvToolsDatabase
import com.alexandersv010.asvtools.data.local.BtDao
import com.alexandersv010.asvtools.data.local.BufferbloatDao
import com.alexandersv010.asvtools.data.local.CarrierQualityDao
import com.alexandersv010.asvtools.data.local.ChargingSessionDao
import com.alexandersv010.asvtools.data.local.ClientAccountDao
import com.alexandersv010.asvtools.data.local.ClientVisitDao
import com.alexandersv010.asvtools.data.local.DashboardDao
import com.alexandersv010.asvtools.data.local.DatabaseMigrations
import com.alexandersv010.asvtools.data.local.FilamentSpoolDao
import com.alexandersv010.asvtools.data.local.FoodDao
import com.alexandersv010.asvtools.data.local.QuickNoteDao
import com.alexandersv010.asvtools.data.local.WifiHeatPointDao
import com.alexandersv010.asvtools.data.local.MindDao
import com.alexandersv010.asvtools.data.local.NetworkAlertsDao
import com.alexandersv010.asvtools.data.local.NetworkDeviceDao
import com.alexandersv010.asvtools.data.local.NfcTagDao
import com.alexandersv010.asvtools.data.local.PressureReadingDao
import com.alexandersv010.asvtools.data.local.PrintCostEstimateDao
import com.alexandersv010.asvtools.data.local.PrinterDao
import com.alexandersv010.asvtools.data.local.QrGeneratedDao
import com.alexandersv010.asvtools.data.local.QrScanDao
import com.alexandersv010.asvtools.data.local.QuoteDao
import com.alexandersv010.asvtools.data.local.ReminderDao
import com.alexandersv010.asvtools.data.local.RouteDao
import com.alexandersv010.asvtools.data.local.ScannedDocumentDao
import com.alexandersv010.asvtools.data.local.ScanDao
import com.alexandersv010.asvtools.data.local.SecurityQueryDao
import com.alexandersv010.asvtools.data.local.SpeedScheduleDao
import com.alexandersv010.asvtools.data.local.SpeedTestDao
import com.alexandersv010.asvtools.data.local.SpeedTestRecordDao
import com.alexandersv010.asvtools.data.local.StabilityDao
import com.alexandersv010.asvtools.data.local.ToolHistoryDao
import com.alexandersv010.asvtools.data.local.TotpAccountDao
import com.alexandersv010.asvtools.data.local.WaypointDao
import com.alexandersv010.asvtools.data.local.WifiCoverageDao
import com.alexandersv010.asvtools.data.local.WolDeviceDao
import com.alexandersv010.asvtools.data.local.WorkoutDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Módulo de Hilt que crea la base de datos Room y expone sus DAO.
 *
 * Las migraciones 1 → 2 … 24 → 25 son explícitas: no hay borrado destructivo
 * de datos.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AsvToolsDatabase =
        Room.databaseBuilder(
            context.applicationContext,
            AsvToolsDatabase::class.java,
            AsvToolsDatabase.DATABASE_NAME,
        )
            .addMigrations(
                DatabaseMigrations.MIGRATION_1_2,
                DatabaseMigrations.MIGRATION_2_3,
                DatabaseMigrations.MIGRATION_3_4,
                DatabaseMigrations.MIGRATION_4_5,
                DatabaseMigrations.MIGRATION_5_6,
                DatabaseMigrations.MIGRATION_6_7,
                DatabaseMigrations.MIGRATION_7_8,
                DatabaseMigrations.MIGRATION_8_9,
                DatabaseMigrations.MIGRATION_9_10,
                DatabaseMigrations.MIGRATION_10_11,
                DatabaseMigrations.MIGRATION_11_12,
                DatabaseMigrations.MIGRATION_12_13,
                DatabaseMigrations.MIGRATION_13_14,
                DatabaseMigrations.MIGRATION_14_15,
                DatabaseMigrations.MIGRATION_15_16,
                DatabaseMigrations.MIGRATION_16_17,
                DatabaseMigrations.MIGRATION_17_18,
                DatabaseMigrations.MIGRATION_18_19,
                DatabaseMigrations.MIGRATION_19_20,
                DatabaseMigrations.MIGRATION_20_21,
                DatabaseMigrations.MIGRATION_21_22,
                DatabaseMigrations.MIGRATION_22_23,
                DatabaseMigrations.MIGRATION_23_24,
                DatabaseMigrations.MIGRATION_24_25,
                DatabaseMigrations.MIGRATION_25_26,
                DatabaseMigrations.MIGRATION_26_27,
                DatabaseMigrations.MIGRATION_27_28,
                DatabaseMigrations.MIGRATION_28_29,
                DatabaseMigrations.MIGRATION_29_30,
                DatabaseMigrations.MIGRATION_30_31,
                DatabaseMigrations.MIGRATION_31_32,
                DatabaseMigrations.MIGRATION_32_33,
                DatabaseMigrations.MIGRATION_33_34,
                DatabaseMigrations.MIGRATION_34_35,
                DatabaseMigrations.MIGRATION_35_36,
            )
            .build()

    @Provides
    fun provideScanDao(database: AsvToolsDatabase): ScanDao = database.scanDao()

    @Provides
    fun provideSecurityQueryDao(database: AsvToolsDatabase): SecurityQueryDao =
        database.securityQueryDao()

    @Provides
    fun provideNetworkDeviceDao(database: AsvToolsDatabase): NetworkDeviceDao =
        database.networkDeviceDao()

    @Provides
    fun provideSpeedTestDao(database: AsvToolsDatabase): SpeedTestDao = database.speedTestDao()

    @Provides
    fun provideSpeedTestRecordDao(database: AsvToolsDatabase): SpeedTestRecordDao =
        database.speedTestRecordDao()

    @Provides
    fun provideStabilityDao(database: AsvToolsDatabase): StabilityDao = database.stabilityDao()

    @Provides
    fun provideBufferbloatDao(database: AsvToolsDatabase): BufferbloatDao =
        database.bufferbloatDao()

    @Provides
    fun provideNfcTagDao(database: AsvToolsDatabase): NfcTagDao = database.nfcTagDao()

    @Provides
    fun provideQrScanDao(database: AsvToolsDatabase): QrScanDao = database.qrScanDao()

    @Provides
    fun provideQrGeneratedDao(database: AsvToolsDatabase): QrGeneratedDao =
        database.qrGeneratedDao()

    @Provides
    fun provideBtDao(database: AsvToolsDatabase): BtDao = database.btDao()

    @Provides
    fun provideRouteDao(database: AsvToolsDatabase): RouteDao = database.routeDao()

    @Provides
    fun provideTotpAccountDao(database: AsvToolsDatabase): TotpAccountDao =
        database.totpAccountDao()

    @Provides
    fun provideWaypointDao(database: AsvToolsDatabase): WaypointDao = database.waypointDao()

    @Provides
    fun providePressureReadingDao(database: AsvToolsDatabase): PressureReadingDao =
        database.pressureReadingDao()

    @Provides
    fun provideNetworkAlertsDao(database: AsvToolsDatabase): NetworkAlertsDao =
        database.networkAlertsDao()

    @Provides
    fun provideWolDeviceDao(database: AsvToolsDatabase): WolDeviceDao =
        database.wolDeviceDao()

    @Provides
    fun provideSpeedScheduleDao(database: AsvToolsDatabase): SpeedScheduleDao =
        database.speedScheduleDao()

    @Provides
    fun provideCarrierQualityDao(database: AsvToolsDatabase): CarrierQualityDao =
        database.carrierQualityDao()

    @Provides
    fun provideWifiCoverageDao(database: AsvToolsDatabase): WifiCoverageDao =
        database.wifiCoverageDao()

    @Provides
    fun provideToolHistoryDao(database: AsvToolsDatabase): ToolHistoryDao =
        database.toolHistoryDao()

    @Provides
    fun provideScannedDocumentDao(database: AsvToolsDatabase): ScannedDocumentDao =
        database.scannedDocumentDao()

    @Provides
    fun provideClientAccountDao(database: AsvToolsDatabase): ClientAccountDao =
        database.clientAccountDao()

    @Provides
    fun provideClientVisitDao(database: AsvToolsDatabase): ClientVisitDao =
        database.clientVisitDao()

    @Provides
    fun provideReminderDao(database: AsvToolsDatabase): ReminderDao = database.reminderDao()

    @Provides
    fun provideWorkoutDao(database: AsvToolsDatabase): WorkoutDao = database.workoutDao()

    @Provides
    fun provideFoodDao(database: AsvToolsDatabase): FoodDao = database.foodDao()

    @Provides
    fun provideMindDao(database: AsvToolsDatabase): MindDao = database.mindDao()

    @Provides
    fun provideQuickNoteDao(database: AsvToolsDatabase): QuickNoteDao = database.quickNoteDao()

    @Provides
    fun provideWifiHeatPointDao(database: AsvToolsDatabase): WifiHeatPointDao =
        database.wifiHeatPointDao()

    @Provides
    fun providePrinterDao(database: AsvToolsDatabase): PrinterDao = database.printerDao()

    @Provides
    fun providePrintCostEstimateDao(database: AsvToolsDatabase): PrintCostEstimateDao =
        database.printCostEstimateDao()

    @Provides
    fun provideQuoteDao(database: AsvToolsDatabase): QuoteDao = database.quoteDao()

    @Provides
    fun provideDashboardDao(database: AsvToolsDatabase): DashboardDao = database.dashboardDao()

    @Provides
    fun provideFilamentSpoolDao(database: AsvToolsDatabase): FilamentSpoolDao =
        database.filamentSpoolDao()

    @Provides
    fun provideChargingSessionDao(database: AsvToolsDatabase): ChargingSessionDao =
        database.chargingSessionDao()
}
