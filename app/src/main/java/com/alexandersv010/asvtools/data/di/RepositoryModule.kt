package com.alexandersv010.asvtools.data.di

import com.alexandersv010.asvtools.data.repository.BtRepository
import com.alexandersv010.asvtools.data.repository.ClientAccountRepository
import com.alexandersv010.asvtools.data.repository.ClientVisitRepository
import com.alexandersv010.asvtools.data.repository.DocumentRepository
import com.alexandersv010.asvtools.data.repository.FilamentSpoolRepository
import com.alexandersv010.asvtools.data.repository.BufferbloatRepository
import com.alexandersv010.asvtools.data.repository.ChargingHistoryRepository
import com.alexandersv010.asvtools.data.repository.GlobalHistoryRepository
import com.alexandersv010.asvtools.data.repository.NetworkAlertsRepository
import com.alexandersv010.asvtools.data.repository.MindRepository
import com.alexandersv010.asvtools.data.repository.NutritionRepository
import com.alexandersv010.asvtools.data.repository.PrintCostRepository
import com.alexandersv010.asvtools.data.repository.PrinterRepository
import com.alexandersv010.asvtools.data.repository.NfcTagRepository
import com.alexandersv010.asvtools.data.repository.QrGeneratedRepository
import com.alexandersv010.asvtools.data.repository.QuickNoteRepository
import com.alexandersv010.asvtools.data.repository.WifiHeatmapRepository
import com.alexandersv010.asvtools.data.repository.QrScanRepository
import com.alexandersv010.asvtools.data.repository.RoomBtRepository
import com.alexandersv010.asvtools.data.repository.RoomBufferbloatRepository
import com.alexandersv010.asvtools.data.repository.RoomChargingHistoryRepository
import com.alexandersv010.asvtools.data.repository.RoomClientAccountRepository
import com.alexandersv010.asvtools.data.repository.RoomClientVisitRepository
import com.alexandersv010.asvtools.data.repository.RoomDocumentRepository
import com.alexandersv010.asvtools.data.repository.RoomFilamentSpoolRepository
import com.alexandersv010.asvtools.data.repository.RoomGlobalHistoryRepository
import com.alexandersv010.asvtools.data.repository.RoomCarrierQualityRepository
import com.alexandersv010.asvtools.data.repository.RoomNetworkAlertsRepository
import com.alexandersv010.asvtools.data.repository.RoomMindRepository
import com.alexandersv010.asvtools.data.repository.RoomNutritionRepository
import com.alexandersv010.asvtools.data.repository.RoomPrintCostRepository
import com.alexandersv010.asvtools.data.repository.RoomPrinterRepository
import com.alexandersv010.asvtools.data.repository.RoomNfcTagRepository
import com.alexandersv010.asvtools.data.repository.RoomQrGeneratedRepository
import com.alexandersv010.asvtools.data.repository.RoomQuickNoteRepository
import com.alexandersv010.asvtools.data.repository.RoomWifiHeatmapRepository
import com.alexandersv010.asvtools.data.repository.RoomReminderRepository
import com.alexandersv010.asvtools.data.repository.RoomRouteRepository
import com.alexandersv010.asvtools.data.repository.RoomQrScanRepository
import com.alexandersv010.asvtools.data.repository.RoomScanRepository
import com.alexandersv010.asvtools.data.repository.RoomSpeedHistoryRepository
import com.alexandersv010.asvtools.data.repository.RoomSpeedScheduleRepository
import com.alexandersv010.asvtools.data.repository.RoomSpeedTestResultRepository
import com.alexandersv010.asvtools.data.repository.RoomStabilityRepository
import com.alexandersv010.asvtools.data.repository.RoomTotpRepository
import com.alexandersv010.asvtools.data.repository.RoomWifiCoverageRepository
import com.alexandersv010.asvtools.data.repository.RoomWolRepository
import com.alexandersv010.asvtools.data.repository.RoomWorkoutRepository
import com.alexandersv010.asvtools.data.repository.ReminderRepository
import com.alexandersv010.asvtools.data.repository.RouteRepository
import com.alexandersv010.asvtools.data.repository.ScanRepository
import com.alexandersv010.asvtools.data.repository.SpeedHistoryRepository
import com.alexandersv010.asvtools.data.repository.SpeedTestResultRepository
import com.alexandersv010.asvtools.data.repository.StabilityRepository
import com.alexandersv010.asvtools.data.repository.TotpRepository
import com.alexandersv010.asvtools.data.repository.WorkoutRepository
import com.alexandersv010.asvtools.feature.networktools.carrierquality.CarrierQualityRepository
import com.alexandersv010.asvtools.feature.networktools.scheduledspeed.SpeedScheduleRepository
import com.alexandersv010.asvtools.feature.networktools.wificoverage.WifiCoverageRepository
import com.alexandersv010.asvtools.feature.networktools.wol.WolRepository
import com.alexandersv010.asvtools.feature.hub.DataStoreHubPreferences
import com.alexandersv010.asvtools.feature.hub.HubPreferencesRepository
import com.alexandersv010.asvtools.feature.speedtest.data.DataStoreSpeedTestNearbyServersRepository
import com.alexandersv010.asvtools.feature.speedtest.data.DataStoreSpeedTestTargetsRepository
import com.alexandersv010.asvtools.feature.speedtest.data.SpeedTestNearbyServersRepository
import com.alexandersv010.asvtools.feature.speedtest.data.SpeedTestTargetsRepository
import com.alexandersv010.asvtools.feature.system.shortcuts.DataStoreFavoritesRepository
import com.alexandersv010.asvtools.feature.system.shortcuts.FavoritesRepository
import com.alexandersv010.asvtools.settings.data.DataStoreThemeRepository
import com.alexandersv010.asvtools.settings.data.ThemeRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Módulo de Hilt que enlaza las interfaces con sus implementaciones.
 *
 * Las pantallas piden la interfaz; aquí se decide qué implementación usan.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindThemeRepository(
        implementation: DataStoreThemeRepository,
    ): ThemeRepository

    @Binds
    @Singleton
    abstract fun bindScanRepository(
        implementation: RoomScanRepository,
    ): ScanRepository

    @Binds
    @Singleton
    abstract fun bindSpeedTestTargetsRepository(
        implementation: DataStoreSpeedTestTargetsRepository,
    ): SpeedTestTargetsRepository

    @Binds
    @Singleton
    abstract fun bindSpeedTestNearbyServersRepository(
        implementation: DataStoreSpeedTestNearbyServersRepository,
    ): SpeedTestNearbyServersRepository

    @Binds
    @Singleton
    abstract fun bindSpeedTestResultRepository(
        implementation: RoomSpeedTestResultRepository,
    ): SpeedTestResultRepository

    @Binds
    @Singleton
    abstract fun bindSpeedHistoryRepository(
        implementation: RoomSpeedHistoryRepository,
    ): SpeedHistoryRepository

    @Binds
    @Singleton
    abstract fun bindStabilityRepository(
        implementation: RoomStabilityRepository,
    ): StabilityRepository

    @Binds
    @Singleton
    abstract fun bindBufferbloatRepository(
        implementation: RoomBufferbloatRepository,
    ): BufferbloatRepository

    @Binds
    @Singleton
    abstract fun bindNfcTagRepository(
        implementation: RoomNfcTagRepository,
    ): NfcTagRepository

    @Binds
    @Singleton
    abstract fun bindQrScanRepository(
        implementation: RoomQrScanRepository,
    ): QrScanRepository

    @Binds
    @Singleton
    abstract fun bindQrGeneratedRepository(
        implementation: RoomQrGeneratedRepository,
    ): QrGeneratedRepository

    @Binds
    @Singleton
    abstract fun bindBtRepository(
        implementation: RoomBtRepository,
    ): BtRepository

    @Binds
    @Singleton
    abstract fun bindRouteRepository(
        implementation: RoomRouteRepository,
    ): RouteRepository

    @Binds
    @Singleton
    abstract fun bindTotpRepository(
        implementation: RoomTotpRepository,
    ): TotpRepository

    @Binds
    @Singleton
    abstract fun bindNetworkAlertsRepository(
        implementation: RoomNetworkAlertsRepository,
    ): NetworkAlertsRepository

    @Binds
    @Singleton
    abstract fun bindWolRepository(
        implementation: RoomWolRepository,
    ): WolRepository

    @Binds
    @Singleton
    abstract fun bindSpeedScheduleRepository(
        implementation: RoomSpeedScheduleRepository,
    ): SpeedScheduleRepository

    @Binds
    @Singleton
    abstract fun bindCarrierQualityRepository(
        implementation: RoomCarrierQualityRepository,
    ): CarrierQualityRepository

    @Binds
    @Singleton
    abstract fun bindWifiCoverageRepository(
        implementation: RoomWifiCoverageRepository,
    ): WifiCoverageRepository

    @Binds
    @Singleton
    abstract fun bindGlobalHistoryRepository(
        implementation: RoomGlobalHistoryRepository,
    ): GlobalHistoryRepository

    @Binds
    @Singleton
    abstract fun bindFavoritesRepository(
        implementation: DataStoreFavoritesRepository,
    ): FavoritesRepository

    @Binds
    @Singleton
    abstract fun bindHubPreferencesRepository(
        implementation: DataStoreHubPreferences,
    ): HubPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindDocumentRepository(
        implementation: RoomDocumentRepository,
    ): DocumentRepository

    @Binds
    @Singleton
    abstract fun bindClientAccountRepository(
        implementation: RoomClientAccountRepository,
    ): ClientAccountRepository

    @Binds
    @Singleton
    abstract fun bindClientVisitRepository(
        implementation: RoomClientVisitRepository,
    ): ClientVisitRepository

    @Binds
    @Singleton
    abstract fun bindReminderRepository(
        implementation: RoomReminderRepository,
    ): ReminderRepository

    @Binds
    @Singleton
    abstract fun bindWorkoutRepository(
        implementation: RoomWorkoutRepository,
    ): WorkoutRepository

    @Binds
    @Singleton
    abstract fun bindNutritionRepository(
        implementation: RoomNutritionRepository,
    ): NutritionRepository

    @Binds
    @Singleton
    abstract fun bindMindRepository(
        implementation: RoomMindRepository,
    ): MindRepository

    @Binds
    @Singleton
    abstract fun bindQuickNoteRepository(
        implementation: RoomQuickNoteRepository,
    ): QuickNoteRepository

    @Binds
    @Singleton
    abstract fun bindWifiHeatmapRepository(
        implementation: RoomWifiHeatmapRepository,
    ): WifiHeatmapRepository

    @Binds
    @Singleton
    abstract fun bindPrinterRepository(
        implementation: RoomPrinterRepository,
    ): PrinterRepository

    @Binds
    @Singleton
    abstract fun bindPrintCostRepository(
        implementation: RoomPrintCostRepository,
    ): PrintCostRepository

    @Binds
    @Singleton
    abstract fun bindFilamentSpoolRepository(
        implementation: RoomFilamentSpoolRepository,
    ): FilamentSpoolRepository

    @Binds
    @Singleton
    abstract fun bindChargingHistoryRepository(
        implementation: RoomChargingHistoryRepository,
    ): ChargingHistoryRepository
}
