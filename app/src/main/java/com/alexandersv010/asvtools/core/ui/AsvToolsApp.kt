package com.alexandersv010.asvtools.core.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.alexandersv010.asvtools.BuildConfig
import com.alexandersv010.asvtools.core.content.SharedFileInbox
import com.alexandersv010.asvtools.core.navigation.AudioEmergencyRoute
import com.alexandersv010.asvtools.core.navigation.BarcodeGeneratorRoute
import com.alexandersv010.asvtools.core.navigation.ClientAccountDetailRoute
import com.alexandersv010.asvtools.core.navigation.ClientAccountFormRoute
import com.alexandersv010.asvtools.core.navigation.ClientVisitsRoute
import com.alexandersv010.asvtools.core.navigation.ClientsRoute
import com.alexandersv010.asvtools.core.navigation.DeliveryModeRoute
import com.alexandersv010.asvtools.core.navigation.QuoteDetailRoute
import com.alexandersv010.asvtools.core.navigation.QuoteFormRoute
import com.alexandersv010.asvtools.core.navigation.QuotesRoute
import com.alexandersv010.asvtools.core.navigation.ReminderFormRoute
import com.alexandersv010.asvtools.core.navigation.RemindersRoute
import com.alexandersv010.asvtools.core.navigation.ActiveBreaksRoute
import com.alexandersv010.asvtools.core.navigation.BreathingRoute
import com.alexandersv010.asvtools.core.navigation.FastingRoute
import com.alexandersv010.asvtools.core.navigation.MeditationRoute
import com.alexandersv010.asvtools.core.navigation.MoodRoute
import com.alexandersv010.asvtools.core.navigation.SleepRoute
import com.alexandersv010.asvtools.core.navigation.WhiteNoiseRoute
import com.alexandersv010.asvtools.core.navigation.FitnessTestRoute
import com.alexandersv010.asvtools.core.navigation.FoodBarcodeRoute
import com.alexandersv010.asvtools.core.navigation.FoodDiaryRoute
import com.alexandersv010.asvtools.core.navigation.HealthRoute
import com.alexandersv010.asvtools.core.navigation.MacrosRoute
import com.alexandersv010.asvtools.core.navigation.MealPlanRoute
import com.alexandersv010.asvtools.core.navigation.RecipeEditRoute
import com.alexandersv010.asvtools.core.navigation.RecipesRoute
import com.alexandersv010.asvtools.core.navigation.WaterRoute
import com.alexandersv010.asvtools.core.navigation.IntervalTimerRoute
import com.alexandersv010.asvtools.core.navigation.MetronomeRoute
import com.alexandersv010.asvtools.core.navigation.StrengthCalcRoute
import com.alexandersv010.asvtools.core.navigation.StretchingRoute
import com.alexandersv010.asvtools.core.navigation.WorkoutDiaryRoute
import com.alexandersv010.asvtools.core.navigation.WorkoutSessionRoute
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import com.alexandersv010.asvtools.core.navigation.AvTestRoute
import com.alexandersv010.asvtools.core.navigation.BatteryAlertsRoute
import com.alexandersv010.asvtools.core.navigation.ChargingDiagnosticRoute
import com.alexandersv010.asvtools.core.navigation.ChargingHistoryRoute
import com.alexandersv010.asvtools.core.navigation.DeviceBenchmarkRoute
import com.alexandersv010.asvtools.core.navigation.DeviceBatteryRoute
import com.alexandersv010.asvtools.core.navigation.DeviceHardwareRoute
import com.alexandersv010.asvtools.core.navigation.DeviceSensorsRoute
import com.alexandersv010.asvtools.core.navigation.DeviceToolsRoute
import com.alexandersv010.asvtools.core.navigation.PackagesRoute
import com.alexandersv010.asvtools.core.navigation.AppDetailRoute
import com.alexandersv010.asvtools.core.navigation.SecurityAuditRoute
import com.alexandersv010.asvtools.core.navigation.SecurityRoute
import com.alexandersv010.asvtools.core.navigation.SecuritySignaturesRoute
import com.alexandersv010.asvtools.core.navigation.FileHashRoute
import com.alexandersv010.asvtools.core.navigation.LinkAnalysisRoute
import com.alexandersv010.asvtools.core.navigation.SecurityHistoryRoute
import com.alexandersv010.asvtools.core.navigation.SecuritySettingsRoute
import com.alexandersv010.asvtools.core.navigation.RootDetectionRoute
import com.alexandersv010.asvtools.core.navigation.DocumentLibraryRoute
import com.alexandersv010.asvtools.core.navigation.DocumentScannerRoute
import com.alexandersv010.asvtools.core.navigation.DocumentsRoute
import com.alexandersv010.asvtools.core.navigation.GlobalHistoryRoute
import com.alexandersv010.asvtools.core.navigation.ScreenTestRoute
import com.alexandersv010.asvtools.core.navigation.ShortcutsWidgetRoute
import com.alexandersv010.asvtools.core.navigation.StorageAnalyzerRoute
import com.alexandersv010.asvtools.core.navigation.SystemToolsRoute
import com.alexandersv010.asvtools.core.navigation.ToolLaunch
import com.alexandersv010.asvtools.core.tasks.TaskTool
import com.alexandersv010.asvtools.core.tasks.TaskToolLaunch
import com.alexandersv010.asvtools.core.navigation.WidgetToolRoute
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import com.alexandersv010.asvtools.core.navigation.AudioRoute
import com.alexandersv010.asvtools.core.navigation.MorseRoute
import com.alexandersv010.asvtools.core.navigation.BtBeaconRoute
import com.alexandersv010.asvtools.core.navigation.BtDeviceDetailRoute
import com.alexandersv010.asvtools.core.navigation.BtFinderRoute
import com.alexandersv010.asvtools.core.navigation.BtGattRoute
import com.alexandersv010.asvtools.core.navigation.BtHistoryRoute
import com.alexandersv010.asvtools.core.navigation.BtScannerRoute
import com.alexandersv010.asvtools.core.navigation.AltimeterRoute
import com.alexandersv010.asvtools.core.navigation.BtToolsRoute
import com.alexandersv010.asvtools.core.navigation.BubbleLevelRoute
import com.alexandersv010.asvtools.core.navigation.BtTrackerRoute
import com.alexandersv010.asvtools.core.navigation.BtTrackerSettingsRoute
import com.alexandersv010.asvtools.core.navigation.BufferbloatDetailRoute
import com.alexandersv010.asvtools.core.navigation.BufferbloatHistoryRoute
import com.alexandersv010.asvtools.core.navigation.BufferbloatRoute
import com.alexandersv010.asvtools.core.navigation.CalcMeasureRoute
import com.alexandersv010.asvtools.core.navigation.CalculatorRoute
import com.alexandersv010.asvtools.core.navigation.CodesGeneratorRoute
import com.alexandersv010.asvtools.core.navigation.CodesHistoryRoute
import com.alexandersv010.asvtools.core.navigation.CodesRoute
import com.alexandersv010.asvtools.core.navigation.CodesMultiScanRoute
import com.alexandersv010.asvtools.core.navigation.CodesScannerRoute
import com.alexandersv010.asvtools.core.navigation.CompassRoute
import com.alexandersv010.asvtools.core.navigation.CompassToolsRoute
import com.alexandersv010.asvtools.core.navigation.CoordinateConverterRoute
import com.alexandersv010.asvtools.core.navigation.CameraDiscoveryRoute
import com.alexandersv010.asvtools.core.navigation.DiscoveryRoute
import com.alexandersv010.asvtools.core.navigation.EyedropperRoute
import com.alexandersv010.asvtools.core.navigation.MdnsServicesRoute
import com.alexandersv010.asvtools.core.navigation.RulerRoute
import com.alexandersv010.asvtools.core.navigation.FinanceCalcRoute
import com.alexandersv010.asvtools.core.navigation.RfCalcRoute
import com.alexandersv010.asvtools.core.navigation.SpectrumRoute
import com.alexandersv010.asvtools.core.navigation.DlnaDiscoveryRoute
import com.alexandersv010.asvtools.core.navigation.CarrierQualityRoute
import com.alexandersv010.asvtools.core.navigation.DnsTestRoute
import com.alexandersv010.asvtools.core.navigation.SelfPortsRoute
import com.alexandersv010.asvtools.core.navigation.WifiCoverageRoute
import com.alexandersv010.asvtools.core.navigation.GamePingRoute
import com.alexandersv010.asvtools.core.navigation.SpeedMonitorRoute
import com.alexandersv010.asvtools.core.navigation.HubRoute
import com.alexandersv010.asvtools.core.navigation.HubSectionRoute
import com.alexandersv010.asvtools.core.navigation.ImageCompressRoute
import com.alexandersv010.asvtools.core.navigation.ImageHashRoute
import com.alexandersv010.asvtools.core.navigation.ImageMetadataRoute
import com.alexandersv010.asvtools.core.navigation.ImagesToolsRoute
import com.alexandersv010.asvtools.core.navigation.FilamentSpoolsRoute
import com.alexandersv010.asvtools.core.navigation.ImagesToPdfRoute
import com.alexandersv010.asvtools.core.navigation.PdfToolsRoute
import com.alexandersv010.asvtools.core.navigation.PosterRoute
import com.alexandersv010.asvtools.core.navigation.LightMeterRoute
import com.alexandersv010.asvtools.core.navigation.MapsGpsRoute
import com.alexandersv010.asvtools.core.navigation.SoundMeterRoute
import com.alexandersv010.asvtools.core.navigation.ToneGeneratorRoute
import com.alexandersv010.asvtools.core.navigation.TotpRoute
import com.alexandersv010.asvtools.core.navigation.NetworkReportRoute
import com.alexandersv010.asvtools.core.navigation.NetworkScanRoute
import com.alexandersv010.asvtools.core.navigation.NetworkTopologyRoute
import com.alexandersv010.asvtools.core.navigation.NetworkToolsRoute
import com.alexandersv010.asvtools.core.navigation.NfcCardReferenceRoute
import com.alexandersv010.asvtools.core.navigation.NfcDetailRoute
import com.alexandersv010.asvtools.core.navigation.NfcEmulatorRoute
import com.alexandersv010.asvtools.core.navigation.NfcHistoryRoute
import com.alexandersv010.asvtools.core.navigation.NfcReaderRoute
import com.alexandersv010.asvtools.core.navigation.NfcToolsRoute
import com.alexandersv010.asvtools.core.navigation.NfcWriterRoute
import com.alexandersv010.asvtools.core.navigation.NfcBatchWriteRoute
import com.alexandersv010.asvtools.core.navigation.PortScanRoute
import com.alexandersv010.asvtools.core.navigation.RouteDetailRoute
import com.alexandersv010.asvtools.core.navigation.RouterDiagnosisRoute
import com.alexandersv010.asvtools.core.navigation.RouteHistoryRoute
import com.alexandersv010.asvtools.core.navigation.RouteTrackerRoute
import com.alexandersv010.asvtools.core.navigation.ScanComparisonRoute
import com.alexandersv010.asvtools.core.navigation.ScanDetailRoute
import com.alexandersv010.asvtools.core.navigation.ScanHistoryRoute
import com.alexandersv010.asvtools.core.navigation.SensorsRoute
import com.alexandersv010.asvtools.core.navigation.SettingsRoute
import com.alexandersv010.asvtools.core.navigation.SpeedometerRoute
import com.alexandersv010.asvtools.core.navigation.SpeedTestHistoryRoute
import com.alexandersv010.asvtools.core.navigation.DataUsageRoute
import com.alexandersv010.asvtools.core.navigation.DnsLookupRoute
import com.alexandersv010.asvtools.core.navigation.NetworkAlertsRoute
import com.alexandersv010.asvtools.core.navigation.PublicIpRoute
import com.alexandersv010.asvtools.core.navigation.SubnetRoute
import com.alexandersv010.asvtools.core.navigation.TracerouteRoute
import com.alexandersv010.asvtools.core.navigation.WhoisRoute
import com.alexandersv010.asvtools.core.navigation.WolRoute
import com.alexandersv010.asvtools.core.navigation.SpeedTestRoute
import com.alexandersv010.asvtools.core.navigation.StabilityDetailRoute
import com.alexandersv010.asvtools.core.navigation.StabilityHistoryRoute
import com.alexandersv010.asvtools.core.navigation.StabilityRoute
import com.alexandersv010.asvtools.core.navigation.TextCodecRoute
import com.alexandersv010.asvtools.core.navigation.TextConverterRoute
import com.alexandersv010.asvtools.core.navigation.TextDataConverterRoute
import com.alexandersv010.asvtools.core.navigation.TextCounterRoute
import com.alexandersv010.asvtools.core.navigation.TextHashRoute
import com.alexandersv010.asvtools.core.navigation.TextJsonRoute
import com.alexandersv010.asvtools.core.navigation.TextJwtRoute
import com.alexandersv010.asvtools.core.navigation.TextLoremRoute
import com.alexandersv010.asvtools.core.navigation.TextPasswordRoute
import com.alexandersv010.asvtools.core.navigation.TextToolsRoute
import com.alexandersv010.asvtools.core.navigation.TextUuidRoute
import com.alexandersv010.asvtools.core.navigation.TunerRoute
import com.alexandersv010.asvtools.core.navigation.MbTilesMapRoute
import com.alexandersv010.asvtools.core.navigation.MetalDetectorRoute
import com.alexandersv010.asvtools.core.navigation.OfflineMapRoute
import com.alexandersv010.asvtools.core.navigation.WaypointDetailRoute
import com.alexandersv010.asvtools.core.navigation.WaypointEditRoute
import com.alexandersv010.asvtools.core.navigation.WaypointsRoute
import com.alexandersv010.asvtools.core.navigation.WifiRoute
import com.alexandersv010.asvtools.core.navigation.WifiRttRoute
import com.alexandersv010.asvtools.core.navigation.NearbyWifiRoute
import com.alexandersv010.asvtools.core.navigation.SunMoonRoute
import com.alexandersv010.asvtools.core.navigation.NfcCloneRoute
import com.alexandersv010.asvtools.core.navigation.StegoHideRoute
import com.alexandersv010.asvtools.core.navigation.StegoReadRoute
import com.alexandersv010.asvtools.core.navigation.UtilitiesRoute
import com.alexandersv010.asvtools.core.navigation.DashboardRoute
import com.alexandersv010.asvtools.core.navigation.BackupRoute
import com.alexandersv010.asvtools.core.navigation.QuickNotesRoute
import com.alexandersv010.asvtools.core.navigation.WifiHeatmapRoute
import com.alexandersv010.asvtools.core.navigation.DuplicateFinderRoute
import com.alexandersv010.asvtools.core.navigation.PrintersRoute
import com.alexandersv010.asvtools.core.navigation.PrinterListRoute
import com.alexandersv010.asvtools.core.navigation.PrinterFormRoute
import com.alexandersv010.asvtools.core.navigation.PrinterMonitorRoute
import com.alexandersv010.asvtools.core.navigation.GcodeAnalyzerRoute
import com.alexandersv010.asvtools.core.navigation.PrintCostRoute
import com.alexandersv010.asvtools.core.navigation.WifiQrRoute
import com.alexandersv010.asvtools.feature.printers.gcode.GcodeAnalyzerScreen
import com.alexandersv010.asvtools.feature.printers.cost.PrintCostScreen
import com.alexandersv010.asvtools.feature.networktools.wifiqr.WifiQrScreen
import com.alexandersv010.asvtools.feature.maps.area.GpsAreaScreen
import com.alexandersv010.asvtools.feature.audio.hearing.HearingRangeScreen
import com.alexandersv010.asvtools.feature.health.reaction.ReactionTestScreen
import com.alexandersv010.asvtools.feature.calc.materials.MaterialsCalcScreen
import com.alexandersv010.asvtools.feature.utilities.workshop.WorkshopTablesScreen
import com.alexandersv010.asvtools.feature.utilities.alarm.AlarmChallengeScreen
import com.alexandersv010.asvtools.feature.utilities.alarm.AlarmLaunch
import com.alexandersv010.asvtools.feature.networktools.ipleak.IpLeakTestScreen
import com.alexandersv010.asvtools.feature.device.secondhand.SecondHandCheckScreen
import com.alexandersv010.asvtools.feature.calc.chemistry.PeriodicTableScreen
import com.alexandersv010.asvtools.feature.calc.statistics.StatisticsScreen
import com.alexandersv010.asvtools.core.navigation.GpsAreaRoute
import com.alexandersv010.asvtools.core.navigation.HearingRangeRoute
import com.alexandersv010.asvtools.core.navigation.ReactionTestRoute
import com.alexandersv010.asvtools.core.navigation.MaterialsCalcRoute
import com.alexandersv010.asvtools.core.navigation.WorkshopTablesRoute
import com.alexandersv010.asvtools.core.navigation.IpLeakTestRoute
import com.alexandersv010.asvtools.core.navigation.SecondHandCheckRoute
import com.alexandersv010.asvtools.core.navigation.PeriodicTableRoute
import com.alexandersv010.asvtools.core.navigation.StatisticsRoute
import com.alexandersv010.asvtools.core.navigation.QrAlarmRoute
import com.alexandersv010.asvtools.core.navigation.CaptivePortalRoute
import com.alexandersv010.asvtools.core.navigation.StlsRoute
import com.alexandersv010.asvtools.core.navigation.StlViewerRoute
import com.alexandersv010.asvtools.core.navigation.StlRepairRoute
import com.alexandersv010.asvtools.core.navigation.StlTransformRoute
import com.alexandersv010.asvtools.core.navigation.StlCutRoute
import com.alexandersv010.asvtools.core.navigation.StlConvertRoute
import com.alexandersv010.asvtools.core.navigation.StlImageRoute
import com.alexandersv010.asvtools.core.navigation.StlParametricRoute
import com.alexandersv010.asvtools.core.navigation.StlQrRoute
import com.alexandersv010.asvtools.core.navigation.StlTextRoute
import com.alexandersv010.asvtools.feature.stl.StlSectionScreen
import com.alexandersv010.asvtools.feature.stl.StlTool
import com.alexandersv010.asvtools.feature.stl.StlToolScreen
import com.alexandersv010.asvtools.feature.stl.generators.StlGeneratorScreen
import com.alexandersv010.asvtools.feature.stl.generators.StlGeneratorTool
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.feature.bluetooth.BtToolsScreen
import com.alexandersv010.asvtools.feature.bluetooth.beacon.BeaconEmulatorScreen
import com.alexandersv010.asvtools.feature.bluetooth.beacon.BeaconEmulatorViewModel
import com.alexandersv010.asvtools.feature.bluetooth.detail.BtDeviceDetailScreen
import com.alexandersv010.asvtools.feature.bluetooth.detail.BtDeviceDetailViewModel
import com.alexandersv010.asvtools.feature.bluetooth.finder.BtFinderScreen
import com.alexandersv010.asvtools.feature.bluetooth.finder.BtFinderViewModel
import com.alexandersv010.asvtools.feature.bluetooth.gatt.GattInspectorScreen
import com.alexandersv010.asvtools.feature.bluetooth.gatt.GattInspectorViewModel
import com.alexandersv010.asvtools.feature.bluetooth.history.BtHistoryScreen
import com.alexandersv010.asvtools.feature.bluetooth.history.BtHistoryViewModel
import com.alexandersv010.asvtools.feature.bluetooth.scanner.BleScannerScreen
import com.alexandersv010.asvtools.feature.bluetooth.scanner.BleScannerViewModel
import com.alexandersv010.asvtools.feature.bluetooth.tracker.BtTrackerScreen
import com.alexandersv010.asvtools.feature.bluetooth.tracker.BtTrackerSettingsScreen
import com.alexandersv010.asvtools.feature.bluetooth.tracker.BtTrackerSettingsViewModel
import com.alexandersv010.asvtools.feature.bluetooth.tracker.BtTrackerViewModel
import com.alexandersv010.asvtools.feature.calc.CalculatorScreen
import com.alexandersv010.asvtools.feature.calc.CalculatorViewModel
import com.alexandersv010.asvtools.feature.calc.CalcToolsScreen
import com.alexandersv010.asvtools.feature.calc.light.LightMeterScreen
import com.alexandersv010.asvtools.feature.calc.light.LightMeterViewModel
import com.alexandersv010.asvtools.feature.calc.sound.SoundMeterScreen
import com.alexandersv010.asvtools.feature.calc.sound.SoundMeterViewModel
import com.alexandersv010.asvtools.feature.calc.ruler.RulerScreen
import com.alexandersv010.asvtools.feature.calc.ruler.RulerViewModel
import com.alexandersv010.asvtools.feature.calc.rf.RfCalcScreen
import com.alexandersv010.asvtools.feature.calc.rf.RfCalcViewModel
import com.alexandersv010.asvtools.feature.calc.finance.FinanceCalcScreen
import com.alexandersv010.asvtools.feature.calc.finance.FinanceCalcViewModel
import com.alexandersv010.asvtools.feature.audio.spectrum.SpectrumScreen
import com.alexandersv010.asvtools.feature.audio.spectrum.SpectrumViewModel
import com.alexandersv010.asvtools.feature.images.eyedropper.EyedropperScreen
import com.alexandersv010.asvtools.feature.images.eyedropper.EyedropperViewModel
import com.alexandersv010.asvtools.feature.networktools.mdnsservices.MdnsServicesScreen
import com.alexandersv010.asvtools.feature.networktools.mdnsservices.MdnsServicesViewModel
import com.alexandersv010.asvtools.feature.networktools.topology.NetworkTopologyScreen
import com.alexandersv010.asvtools.feature.networktools.topology.TopologyViewModel
import com.alexandersv010.asvtools.feature.audio.AudioScreen
import com.alexandersv010.asvtools.feature.audio.emergency.EmergencyScreen
import com.alexandersv010.asvtools.feature.audio.emergency.EmergencyViewModel
import com.alexandersv010.asvtools.feature.audio.morse.MorseScreen
import com.alexandersv010.asvtools.feature.audio.morse.MorseViewModel
import com.alexandersv010.asvtools.feature.audio.tonegen.ToneScreen
import com.alexandersv010.asvtools.feature.audio.tonegen.ToneViewModel
import com.alexandersv010.asvtools.feature.docs.DocsScreen
import com.alexandersv010.asvtools.feature.docs.library.DocumentLibraryScreen
import com.alexandersv010.asvtools.feature.docs.library.DocumentLibraryViewModel
import com.alexandersv010.asvtools.feature.docs.scanner.DocumentScannerScreen
import com.alexandersv010.asvtools.feature.docs.scanner.DocumentScannerViewModel
import com.alexandersv010.asvtools.feature.device.DeviceScreen
import com.alexandersv010.asvtools.feature.device.avtest.AvTestScreen
import com.alexandersv010.asvtools.feature.device.avtest.AvTestViewModel
import com.alexandersv010.asvtools.feature.device.battery.DeviceBatteryScreen
import com.alexandersv010.asvtools.feature.device.battery.DeviceBatteryViewModel
import com.alexandersv010.asvtools.feature.device.benchmark.BenchmarkScreen
import com.alexandersv010.asvtools.feature.device.benchmark.BenchmarkViewModel
import com.alexandersv010.asvtools.feature.device.hardware.HardwareScreen
import com.alexandersv010.asvtools.feature.device.hardware.HardwareViewModel
import com.alexandersv010.asvtools.feature.device.packages.PackagesScreen
import com.alexandersv010.asvtools.feature.device.packages.PackagesViewModel
import com.alexandersv010.asvtools.feature.device.sensors.DeviceSensorsScreen
import com.alexandersv010.asvtools.feature.device.sensors.SensorsViewModel
import com.alexandersv010.asvtools.feature.security.AppDetailScreen
import com.alexandersv010.asvtools.feature.security.AppDetailViewModel
import com.alexandersv010.asvtools.feature.security.SecurityAuditScreen
import com.alexandersv010.asvtools.feature.security.root.RootDetectionScreen
import com.alexandersv010.asvtools.feature.security.root.RootDetectionViewModel
import com.alexandersv010.asvtools.feature.security.SecurityAuditViewModel
import com.alexandersv010.asvtools.feature.security.SecurityScreen
import com.alexandersv010.asvtools.feature.security.SignaturesScreen
import com.alexandersv010.asvtools.feature.security.SignaturesViewModel
import com.alexandersv010.asvtools.feature.security.FileHashScreen
import com.alexandersv010.asvtools.feature.security.FileHashViewModel
import com.alexandersv010.asvtools.feature.security.LinkScreen
import com.alexandersv010.asvtools.feature.security.LinkViewModel
import com.alexandersv010.asvtools.feature.security.SecurityHistoryScreen
import com.alexandersv010.asvtools.feature.security.SecurityHistoryViewModel
import com.alexandersv010.asvtools.feature.security.SecuritySettingsScreen
import com.alexandersv010.asvtools.feature.security.SecuritySettingsViewModel
import com.alexandersv010.asvtools.feature.system.SystemScreen
import com.alexandersv010.asvtools.feature.system.battery.BatteryAlertsScreen
import com.alexandersv010.asvtools.feature.system.charging.ChargingHistoryScreen
import com.alexandersv010.asvtools.feature.system.charging.ChargingHistoryViewModel
import com.alexandersv010.asvtools.feature.system.charging.ChargingScreen
import com.alexandersv010.asvtools.feature.system.charging.ChargingViewModel
import com.alexandersv010.asvtools.feature.system.history.GlobalHistoryScreen
import com.alexandersv010.asvtools.feature.system.history.GlobalHistoryViewModel
import com.alexandersv010.asvtools.feature.system.screentest.ScreenTestScreen
import com.alexandersv010.asvtools.feature.system.storage.StorageAnalyzerScreen
import com.alexandersv010.asvtools.feature.clients.quotes.QuoteDetailScreen
import com.alexandersv010.asvtools.feature.clients.quotes.QuoteFormScreen
import com.alexandersv010.asvtools.feature.clients.quotes.QuotesScreen
import com.alexandersv010.asvtools.feature.system.shortcuts.ShortcutsScreen
import com.alexandersv010.asvtools.feature.system.shortcuts.ShortcutsViewModel
import com.alexandersv010.asvtools.feature.maps.MapsGpsScreen
import com.alexandersv010.asvtools.feature.maps.coordinates.CoordinateConverterScreen
import com.alexandersv010.asvtools.feature.maps.coordinates.CoordinateConverterViewModel
import com.alexandersv010.asvtools.feature.maps.waypoints.WaypointDetailScreen
import com.alexandersv010.asvtools.feature.maps.waypoints.WaypointDetailViewModel
import com.alexandersv010.asvtools.feature.maps.waypoints.WaypointEditScreen
import com.alexandersv010.asvtools.feature.maps.waypoints.WaypointEditViewModel
import com.alexandersv010.asvtools.feature.maps.waypoints.WaypointsScreen
import com.alexandersv010.asvtools.feature.maps.waypoints.WaypointsViewModel
import com.alexandersv010.asvtools.feature.maps.mbtiles.MbTilesMapScreen
import com.alexandersv010.asvtools.feature.maps.mbtiles.MbTilesViewModel
import com.alexandersv010.asvtools.feature.maps.offline.OfflineMapScreen
import com.alexandersv010.asvtools.feature.maps.offline.OfflineMapViewModel
import com.alexandersv010.asvtools.feature.codes.CodesToolsScreen
import com.alexandersv010.asvtools.feature.codes.scanner.MultiScanScreen
import com.alexandersv010.asvtools.feature.codes.barcode.BarcodeGeneratorScreen
import com.alexandersv010.asvtools.feature.codes.generator.QrGeneratorScreen
import com.alexandersv010.asvtools.feature.codes.generator.QrGeneratorViewModel
import com.alexandersv010.asvtools.feature.texttools.TextToolsScreen
import com.alexandersv010.asvtools.feature.texttools.converter.TextConverterScreen
import com.alexandersv010.asvtools.feature.texttools.dataconv.DataConverterScreen
import com.alexandersv010.asvtools.feature.utilities.UtilitiesScreen
import com.alexandersv010.asvtools.feature.printers.PrintersScreen
import com.alexandersv010.asvtools.feature.printers.spools.FilamentSpoolsScreen
import com.alexandersv010.asvtools.feature.printers.PrinterListScreen
import com.alexandersv010.asvtools.feature.printers.PrinterFormScreen
import com.alexandersv010.asvtools.feature.printers.PrinterMonitorScreen
import com.alexandersv010.asvtools.feature.dashboard.DashboardRouteScreen
import com.alexandersv010.asvtools.feature.backup.BackupRouteScreen
import com.alexandersv010.asvtools.feature.utilities.notes.QuickNotesRouteScreen
import com.alexandersv010.asvtools.feature.utilities.heatmap.WifiHeatmapRouteScreen
import com.alexandersv010.asvtools.feature.utilities.duplicates.DuplicateFinderScreen
import com.alexandersv010.asvtools.feature.utilities.duplicates.DuplicateFinderViewModel
import com.alexandersv010.asvtools.feature.texttools.codec.TextCodecScreen
import com.alexandersv010.asvtools.feature.texttools.counter.TextCounterScreen
import com.alexandersv010.asvtools.feature.texttools.hash.HashScreen
import com.alexandersv010.asvtools.feature.texttools.json.JsonScreen
import com.alexandersv010.asvtools.feature.texttools.jwt.JwtScreen
import com.alexandersv010.asvtools.feature.texttools.lorem.LoremScreen
import com.alexandersv010.asvtools.feature.texttools.password.PasswordScreen
import com.alexandersv010.asvtools.feature.texttools.uuid.UuidScreen
import com.alexandersv010.asvtools.feature.codes.history.CodesHistoryScreen
import com.alexandersv010.asvtools.feature.codes.history.CodesHistoryViewModel
import com.alexandersv010.asvtools.feature.codes.scanner.CodesScannerScreen
import com.alexandersv010.asvtools.feature.codes.scanner.CodesScannerViewModel
import com.alexandersv010.asvtools.feature.compass.CompassScreen
import com.alexandersv010.asvtools.feature.compass.CompassToolsScreen
import com.alexandersv010.asvtools.feature.compass.CompassViewModel
import com.alexandersv010.asvtools.feature.compass.route.RouteDetailScreen
import com.alexandersv010.asvtools.feature.compass.route.RouteDetailViewModel
import com.alexandersv010.asvtools.feature.compass.route.processing.RouteExportFormat
import com.alexandersv010.asvtools.feature.compass.route.RouteHistoryScreen
import com.alexandersv010.asvtools.feature.compass.route.RouteHistoryViewModel
import com.alexandersv010.asvtools.feature.compass.route.RouteTrackerScreen
import com.alexandersv010.asvtools.feature.compass.route.RouteViewModel
import com.alexandersv010.asvtools.feature.filehash.HashComparisonScreen
import com.alexandersv010.asvtools.feature.filehash.HashComparisonViewModel
import com.alexandersv010.asvtools.feature.hub.HubScreen
import com.alexandersv010.asvtools.feature.hub.HubSectionScreen
import com.alexandersv010.asvtools.feature.hub.HubViewModel
import com.alexandersv010.asvtools.feature.images.PrivacyToolsScreen
import com.alexandersv010.asvtools.feature.images.exif.MetadataScreen
import com.alexandersv010.asvtools.feature.images.exif.MetadataViewModel
import com.alexandersv010.asvtools.feature.images.pdf.ImagesToPdfScreen
import com.alexandersv010.asvtools.feature.images.poster.PosterScreen
import com.alexandersv010.asvtools.feature.docs.pdf.PdfToolsScreen
import com.alexandersv010.asvtools.feature.images.resize.CompressScreen
import com.alexandersv010.asvtools.feature.images.resize.CompressViewModel
import com.alexandersv010.asvtools.feature.totp.TotpScreen
import com.alexandersv010.asvtools.feature.totp.TotpViewModel
import com.alexandersv010.asvtools.feature.networkscan.NetworkScanScreen
import com.alexandersv010.asvtools.feature.networkscan.NetworkScanViewModel
import com.alexandersv010.asvtools.feature.networkscan.ScanComparisonScreen
import com.alexandersv010.asvtools.feature.networkscan.ScanComparisonViewModel
import com.alexandersv010.asvtools.feature.networkscan.ScanDetailScreen
import com.alexandersv010.asvtools.feature.networkscan.ScanDetailViewModel
import com.alexandersv010.asvtools.feature.networkscan.ScanHistoryScreen
import com.alexandersv010.asvtools.feature.networkscan.ScanHistoryViewModel
import com.alexandersv010.asvtools.feature.networktools.NetworkToolsScreen
import com.alexandersv010.asvtools.feature.networktools.alerts.NetworkAlertsScreen
import com.alexandersv010.asvtools.feature.networktools.datausage.DataUsageScreen
import com.alexandersv010.asvtools.feature.networktools.captiveportal.CaptivePortalScreen
import com.alexandersv010.asvtools.feature.networktools.carrierquality.CarrierQualityScreen
import com.alexandersv010.asvtools.feature.networktools.dns.DnsLookupScreen
import com.alexandersv010.asvtools.feature.networktools.selfports.SelfPortsScreen
import com.alexandersv010.asvtools.feature.networktools.wificoverage.WifiCoverageScreen
import com.alexandersv010.asvtools.feature.networktools.gameping.GamePingScreen
import com.alexandersv010.asvtools.feature.networktools.scheduledspeed.SpeedMonitorScreen
import com.alexandersv010.asvtools.feature.networktools.publicip.PublicIpScreen
import com.alexandersv010.asvtools.feature.networktools.subnet.SubnetScreen
import com.alexandersv010.asvtools.feature.networktools.traceroute.TracerouteScreen
import com.alexandersv010.asvtools.feature.networktools.whois.WhoisScreen
import com.alexandersv010.asvtools.feature.networktools.wol.WolScreen
import com.alexandersv010.asvtools.feature.networktools.bufferbloat.BufferbloatDetailScreen
import com.alexandersv010.asvtools.feature.networktools.bufferbloat.BufferbloatDetailViewModel
import com.alexandersv010.asvtools.feature.networktools.bufferbloat.BufferbloatHistoryScreen
import com.alexandersv010.asvtools.feature.networktools.bufferbloat.BufferbloatHistoryViewModel
import com.alexandersv010.asvtools.feature.networktools.bufferbloat.BufferbloatScreen
import com.alexandersv010.asvtools.feature.networktools.bufferbloat.BufferbloatViewModel
import com.alexandersv010.asvtools.feature.networktools.cameras.CameraDiscoveryScreen
import com.alexandersv010.asvtools.feature.networktools.cameras.CameraDiscoveryViewModel
import com.alexandersv010.asvtools.feature.networktools.discovery.DiscoveryScreen
import com.alexandersv010.asvtools.feature.networktools.discovery.DiscoveryViewModel
import com.alexandersv010.asvtools.feature.networktools.dlna.DlnaDiscoveryScreen
import com.alexandersv010.asvtools.feature.networktools.dlna.DlnaViewModel
import com.alexandersv010.asvtools.feature.networktools.dnstest.DnsTestScreen
import com.alexandersv010.asvtools.feature.networktools.dnstest.DnsTestViewModel
import com.alexandersv010.asvtools.feature.networktools.portscan.PortScanScreen
import com.alexandersv010.asvtools.feature.networktools.portscan.PortScanViewModel
import com.alexandersv010.asvtools.feature.networktools.stability.StabilityDetailScreen
import com.alexandersv010.asvtools.feature.networktools.stability.StabilityDetailViewModel
import com.alexandersv010.asvtools.feature.networktools.stability.StabilityHistoryScreen
import com.alexandersv010.asvtools.feature.networktools.stability.StabilityHistoryViewModel
import com.alexandersv010.asvtools.feature.networktools.stability.StabilityScreen
import com.alexandersv010.asvtools.feature.networktools.stability.StabilityViewModel
import com.alexandersv010.asvtools.feature.nfc.NfcToolsScreen
import com.alexandersv010.asvtools.feature.nfc.cards.NfcCardReferenceScreen
import com.alexandersv010.asvtools.feature.nfc.emulator.NfcEmulatorScreen
import com.alexandersv010.asvtools.feature.nfc.emulator.NfcEmulatorViewModel
import com.alexandersv010.asvtools.feature.nfc.history.NfcDetailScreen
import com.alexandersv010.asvtools.feature.nfc.history.NfcDetailViewModel
import com.alexandersv010.asvtools.feature.nfc.history.NfcHistoryScreen
import com.alexandersv010.asvtools.feature.nfc.history.NfcHistoryViewModel
import com.alexandersv010.asvtools.feature.nfc.reader.NfcReaderScreen
import com.alexandersv010.asvtools.feature.nfc.reader.NfcReaderViewModel
import com.alexandersv010.asvtools.feature.nfc.clone.NfcCloneScreen
import com.alexandersv010.asvtools.feature.nfc.clone.NfcCloneViewModel
import com.alexandersv010.asvtools.feature.networktools.wifirtt.WifiRttScreen
import com.alexandersv010.asvtools.feature.networktools.wifirtt.WifiRttViewModel
import com.alexandersv010.asvtools.feature.networktools.wifidirect.NearbyWifiScreen
import com.alexandersv010.asvtools.feature.networktools.wifidirect.NearbyWifiViewModel
import com.alexandersv010.asvtools.feature.compass.sunmoon.SunMoonScreen
import com.alexandersv010.asvtools.feature.compass.sunmoon.SunMoonViewModel
import com.alexandersv010.asvtools.feature.security.stego.StegoHideScreen
import com.alexandersv010.asvtools.feature.security.stego.StegoHideViewModel
import com.alexandersv010.asvtools.feature.security.stego.StegoReadScreen
import com.alexandersv010.asvtools.feature.security.stego.StegoReadViewModel
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriterScreen
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriterViewModel
import com.alexandersv010.asvtools.feature.nfc.batch.NfcBatchWriteScreen
import com.alexandersv010.asvtools.feature.nfc.batch.NfcBatchWriteViewModel
import com.alexandersv010.asvtools.feature.sensors.SensorsScreen
import com.alexandersv010.asvtools.feature.sensors.altimeter.AltimeterScreen
import com.alexandersv010.asvtools.feature.sensors.altimeter.AltimeterViewModel
import com.alexandersv010.asvtools.feature.sensors.bubble.BubbleLevelScreen
import com.alexandersv010.asvtools.feature.sensors.bubble.BubbleLevelViewModel
import com.alexandersv010.asvtools.feature.sensors.metaldetector.MetalDetectorScreen
import com.alexandersv010.asvtools.feature.sensors.metaldetector.MetalDetectorViewModel
import com.alexandersv010.asvtools.feature.sensors.speedometer.SpeedometerScreen
import com.alexandersv010.asvtools.feature.sensors.speedometer.SpeedometerViewModel
import com.alexandersv010.asvtools.feature.sensors.tuner.TunerScreen
import com.alexandersv010.asvtools.feature.sensors.tuner.TunerViewModel
import com.alexandersv010.asvtools.feature.networktools.report.NetworkReportRouteScreen
import com.alexandersv010.asvtools.feature.networktools.routerdiagnosis.RouterDiagnosisScreen
import com.alexandersv010.asvtools.feature.networktools.routerdiagnosis.RouterDiagnosisViewModel
import com.alexandersv010.asvtools.feature.networktools.speedhistory.SpeedHistoryScreen
import com.alexandersv010.asvtools.feature.networktools.speedhistory.SpeedHistoryViewModel
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestScreen
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestViewModel
import com.alexandersv010.asvtools.feature.health.FitnessTestScreen
import com.alexandersv010.asvtools.feature.health.HealthScreen
import com.alexandersv010.asvtools.feature.health.food.FastingScreen
import com.alexandersv010.asvtools.feature.health.food.FoodBarcodeScreen
import com.alexandersv010.asvtools.feature.health.food.FoodDiaryScreen
import com.alexandersv010.asvtools.feature.health.food.MacrosScreen
import com.alexandersv010.asvtools.feature.health.food.MealPlanScreen
import com.alexandersv010.asvtools.feature.health.food.RecipeEditScreen
import com.alexandersv010.asvtools.feature.health.food.RecipesScreen
import com.alexandersv010.asvtools.feature.health.food.WaterScreen
import com.alexandersv010.asvtools.feature.health.mind.ActiveBreaksScreen
import com.alexandersv010.asvtools.feature.health.mind.BreathingScreen
import com.alexandersv010.asvtools.feature.health.mind.MeditationScreen
import com.alexandersv010.asvtools.feature.health.mind.MoodScreen
import com.alexandersv010.asvtools.feature.health.mind.SleepScreen
import com.alexandersv010.asvtools.feature.health.mind.WhiteNoiseScreen
import com.alexandersv010.asvtools.feature.health.IntervalTimerScreen
import com.alexandersv010.asvtools.feature.health.MetronomeScreen
import com.alexandersv010.asvtools.feature.health.StrengthCalcScreen
import com.alexandersv010.asvtools.feature.health.StretchingScreen
import com.alexandersv010.asvtools.feature.health.WorkoutDiaryScreen
import com.alexandersv010.asvtools.feature.health.WorkoutSessionScreen
import com.alexandersv010.asvtools.feature.clients.ClientAccountDetailScreen
import com.alexandersv010.asvtools.feature.clients.ClientAccountFormScreen
import com.alexandersv010.asvtools.feature.clients.ClientAccountsScreen
import com.alexandersv010.asvtools.feature.clients.ClientVisitsRouteScreen
import com.alexandersv010.asvtools.feature.clients.delivery.DeliveryModeRouteScreen
import com.alexandersv010.asvtools.feature.clients.reminders.ReminderFormRouteScreen
import com.alexandersv010.asvtools.feature.clients.reminders.RemindersRouteScreen
import com.alexandersv010.asvtools.feature.wifi.WifiScreen
import com.alexandersv010.asvtools.feature.wifi.WifiViewModel
import com.alexandersv010.asvtools.settings.SettingsScreen
import com.alexandersv010.asvtools.settings.SettingsViewModel

/**
 * Gráfico de navegación de AsvTools.
 *
 * El hub es el destino inicial. Cada herramienta tiene su pantalla; el
 * analizador de red y el test de velocidad tienen además historial.
 */
@Composable
fun AsvToolsApp(
    navController: NavHostController = rememberNavController(),
) {
    // Un archivo compartido desde otra app abre su herramienta una sola vez:
    // las fotos van a «Limpiar metadatos» y el resto a «Comparar por hash».
    val sharedFile by SharedFileInbox.file.collectAsStateWithLifecycle()
    LaunchedEffect(sharedFile) {
        val file = sharedFile ?: return@LaunchedEffect
        SharedFileInbox.consume()
        val uri = file.uri.toString()
        if (file.mimeType?.startsWith("image/") == true) {
            navController.navigate(ImageMetadataRoute(sharedImageUri = uri))
        } else {
            navController.navigate(ImageHashRoute(sharedFileUri = uri))
        }
    }

    // Un atajo dinámico o el widget piden una herramienta concreta: se abre
    // aunque la app ya estuviera en otra pantalla, y atrás vuelve al hub.
    val pendingTool by ToolLaunch.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingTool) {
        val toolId = pendingTool ?: return@LaunchedEffect
        ToolLaunch.consume()
        ToolRegistry.tools.firstOrNull { tool -> tool.id == toolId }?.let { tool ->
            navController.navigate(tool.route) {
                popUpTo<HubRoute> { inclusive = false }
                launchSingleTop = true
            }
        } ?: navController.navigate(HubRoute) { popUpTo<HubRoute> { inclusive = true } }
    }

    // La notificación o la tarjeta de una tarea piden su herramienta exacta.
    val pendingTaskTool by TaskToolLaunch.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingTaskTool) {
        val tool = pendingTaskTool ?: return@LaunchedEffect
        TaskToolLaunch.consume()
        navController.navigate(tool.route) {
            popUpTo<HubRoute> { inclusive = false }
            launchSingleTop = true
        }
    }

    // La notificación de la alarma pide abrir su pantalla.
    val pendingAlarm by AlarmLaunch.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingAlarm) {
        if (!pendingAlarm) return@LaunchedEffect
        AlarmLaunch.consume()
        navController.navigate(QrAlarmRoute) {
            popUpTo<HubRoute> { inclusive = false }
            launchSingleTop = true
        }
    }

    // Un toque con una herramienta que ya no existe vuelve al hub.
    val pendingHome by ToolLaunch.pendingHome.collectAsStateWithLifecycle()
    LaunchedEffect(pendingHome) {
        if (!pendingHome) return@LaunchedEffect
        ToolLaunch.consumeHome()
        navController.navigate(HubRoute) { popUpTo<HubRoute> { inclusive = true } }
    }

    NavHost(
        navController = navController,
        startDestination = HubRoute,
        enterTransition = {
            fadeIn(animationSpec = tween(220)) +
                slideInHorizontally(animationSpec = tween(220)) { width -> width / 12 }
        },
        exitTransition = { fadeOut(animationSpec = tween(150)) },
        popEnterTransition = {
            fadeIn(animationSpec = tween(220)) +
                slideInHorizontally(animationSpec = tween(220)) { width -> -width / 12 }
        },
        popExitTransition = { fadeOut(animationSpec = tween(150)) },
    ) {
        composable<HubRoute> {
            val viewModel: HubViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val updateState by viewModel.updateState.collectAsStateWithLifecycle()
            val tasks by viewModel.tasks.collectAsStateWithLifecycle()

            HubScreen(
                uiState = uiState,
                onToolClick = { tool ->
                    viewModel.recordToolOpen(tool.key)
                    tool.route?.let { route -> navController.navigate(route) }
                },
                onSectionClick = { sectionId ->
                    navController.navigate(HubSectionRoute(sectionId = sectionId.name))
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onRecentClick = { recent ->
                    viewModel.recordToolOpen(recent.key)
                    recent.route?.let { route -> navController.navigate(route) }
                },
                onMoveSection = viewModel::moveSection,
                onResetOrder = viewModel::resetOrder,
                onDashboardClick = { navController.navigate(DashboardRoute) },
                onSettingsClick = { navController.navigate(SettingsRoute) },
                updateState = updateState,
                tasks = tasks,
                onTaskOpen = { toolKey ->
                    TaskTool.fromKey(toolKey)?.route?.let { route ->
                        navController.navigate(route) {
                            popUpTo<HubRoute> { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                },
                onTaskCancel = viewModel::cancelTask,
                onUpdateDownload = viewModel::downloadUpdate,
                onUpdateCancel = viewModel::cancelUpdateDownload,
                onUpdateInstall = viewModel::installUpdate,
                onUpdateIgnore = viewModel::ignoreUpdate,
                onUpdateOpenInstallSettings = viewModel::openUpdateInstallSettings,
                onUpdateRefreshPermission = viewModel::refreshUpdatePermission,
            )
        }

        composable<HubSectionRoute> { backStackEntry ->
            val viewModel: HubViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val route = backStackEntry.toRoute<HubSectionRoute>()

            HubSectionScreen(
                sectionId = route.sectionId,
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onToolClick = { tool ->
                    viewModel.recordToolOpen(tool.key)
                    tool.route?.let { target -> navController.navigate(target) }
                },
                onToggleFavorite = viewModel::toggleFavorite,
            )
        }

        composable<NetworkToolsRoute> {
            NetworkToolsScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<WifiRttRoute> {
            val viewModel: WifiRttViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            WifiRttScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSearch = viewModel::search,
                onPermissionChanged = viewModel::refreshSupport,
                onShowDetailsChanged = viewModel::setShowDetails,
                onOpenSettings = viewModel::openSettings,
                onCloseSettings = viewModel::closeSettings,
            )
        }

        composable<NearbyWifiRoute> {
            val viewModel: NearbyWifiViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            NearbyWifiScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onStart = viewModel::start,
                onStop = viewModel::stop,
                onPermissionChanged = viewModel::refreshSupport,
                onModeChanged = viewModel::setMode,
                onOpenSettings = viewModel::openSettings,
                onCloseSettings = viewModel::closeSettings,
            )
        }

        composable<AudioRoute> {
            AudioScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<NetworkAlertsRoute> {
            NetworkAlertsScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<DataUsageRoute> {
            DataUsageScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<PublicIpRoute> {
            PublicIpScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<WhoisRoute> {
            WhoisScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<DnsLookupRoute> {
            DnsLookupScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<SubnetRoute> {
            SubnetScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<CarrierQualityRoute> {
            CarrierQualityScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<WifiCoverageRoute> {
            WifiCoverageScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<SelfPortsRoute> {
            SelfPortsScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<GamePingRoute> {
            GamePingScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<SpeedMonitorRoute> {
            SpeedMonitorScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<TracerouteRoute> {
            TracerouteScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<WolRoute> {
            WolScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<NetworkScanRoute> {
            val viewModel: NetworkScanViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            NetworkScanScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onScanClick = viewModel::startScan,
                onCancelScan = viewModel::cancelScan,
                onRefreshNetwork = viewModel::refreshNetwork,
                onOpenHistory = { navController.navigate(ScanHistoryRoute) },
                onOpenComparison = { navController.navigate(ScanComparisonRoute()) },
                onResumed = viewModel::onScreenResumed,
                onAppMovedToBackground = viewModel::onAppMovedToBackground,
                onSavedNoticeShown = viewModel::onSavedNoticeShown,
                onQueryChange = viewModel::onQueryChange,
                onKindFilterChange = viewModel::onKindFilterChange,
                onRenameDevice = viewModel::renameDevice,
            )
        }

        composable<NetworkTopologyRoute> {
            val viewModel: TopologyViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            NetworkTopologyScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onRefresh = viewModel::refresh,
                onNodeSelected = viewModel::selectNode,
                onOpenNetworkScan = { navController.navigate(NetworkScanRoute) },
                onOpenPortScan = { host -> navController.navigate(PortScanRoute(host = host)) },
                onOpenWol = { name, mac -> navController.navigate(WolRoute(name = name, mac = mac)) },
            )
        }

        composable<PortScanRoute> {
            val viewModel: PortScanViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            PortScanScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onHostChanged = viewModel::onHostChanged,
                onDeviceSelected = viewModel::onDeviceSelected,
                onAllCommonPortsToggled = viewModel::onAllCommonPortsToggled,
                onPortToggled = viewModel::onPortToggled,
                onCustomPortsChanged = viewModel::onCustomPortsChanged,
                onScan = viewModel::startScan,
                onCancel = viewModel::cancelScan,
            )
        }

        composable<DiscoveryRoute> {
            val viewModel: DiscoveryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DiscoveryScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSearch = viewModel::startDiscovery,
                onCancel = viewModel::cancelDiscovery,
            )
        }

        composable<MdnsServicesRoute> {
            val viewModel: MdnsServicesViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MdnsServicesScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onScan = viewModel::scan,
                onStop = viewModel::stop,
            )
        }

        composable<CameraDiscoveryRoute> {
            val viewModel: CameraDiscoveryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CameraDiscoveryScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSearch = viewModel::startSearch,
                onCancel = viewModel::cancelSearch,
            )
        }

        composable<DlnaDiscoveryRoute> {
            val viewModel: DlnaViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DlnaDiscoveryScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSearch = viewModel::startSearch,
                onCancel = viewModel::cancelSearch,
                onMediaUrlChange = viewModel::onMediaUrlChange,
                onSendMedia = viewModel::sendMedia,
                onStopMedia = viewModel::stopMedia,
                onNoticeShown = viewModel::onNoticeShown,
            )
        }

        composable<StabilityRoute> {
            val viewModel: StabilityViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            StabilityScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onHostChanged = viewModel::onHostChanged,
                onUseGateway = viewModel::onUseGateway,
                onUseLastScan = viewModel::onUseLastScan,
                onIntervalSelected = viewModel::onIntervalSelected,
                onStartService = viewModel::startWithService,
                onStartLocal = viewModel::startLocal,
                onStop = viewModel::stop,
                onOpenHistory = { navController.navigate(StabilityHistoryRoute) },
                onAppMovedToBackground = viewModel::onAppMovedToBackground,
            )
        }

        composable<StabilityHistoryRoute> {
            val viewModel: StabilityHistoryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            StabilityHistoryScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenSession = { sessionId ->
                    navController.navigate(StabilityDetailRoute(sessionId = sessionId))
                },
                onDeleteAll = viewModel::deleteAll,
            )
        }

        composable<StabilityDetailRoute> {
            val viewModel: StabilityDetailViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val exportState by viewModel.exportState.collectAsStateWithLifecycle()

            StabilityDetailScreen(
                uiState = uiState,
                exportState = exportState,
                onBack = { navController.popBackStack() },
                onDeleted = { navController.popBackStack() },
                onExportCsv = viewModel::exportCsv,
                onExportHandled = viewModel::onExportHandled,
                onDeleteSession = viewModel::deleteSession,
                onDeleteErrorDismissed = viewModel::onDeleteErrorDismissed,
            )
        }

        composable<BufferbloatRoute> {
            val viewModel: BufferbloatViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BufferbloatScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onStart = viewModel::startTest,
                onCancel = viewModel::cancelTest,
                onOpenHistory = { navController.navigate(BufferbloatHistoryRoute) },
            )
        }

        composable<BufferbloatHistoryRoute> {
            val viewModel: BufferbloatHistoryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val exportState by viewModel.exportState.collectAsStateWithLifecycle()

            BufferbloatHistoryScreen(
                uiState = uiState,
                exportState = exportState,
                onBack = { navController.popBackStack() },
                onOpenResult = { resultId ->
                    navController.navigate(BufferbloatDetailRoute(resultId = resultId))
                },
                onExportCsv = viewModel::exportCsv,
                onExportHandled = viewModel::onExportHandled,
                onDeleteAll = viewModel::deleteAll,
            )
        }

        composable<BufferbloatDetailRoute> {
            val viewModel: BufferbloatDetailViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BufferbloatDetailScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onDeleted = { navController.popBackStack() },
                onDeleteResult = viewModel::deleteResult,
                onDeleteErrorDismissed = viewModel::onDeleteErrorDismissed,
            )
        }

        composable<DnsTestRoute> {
            val viewModel: DnsTestViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DnsTestScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onStart = viewModel::startTest,
                onCancel = viewModel::cancelTest,
                onShare = viewModel::shareResult,
                onShareHandled = viewModel::onShareHandled,
            )
        }

        composable<CaptivePortalRoute> {
            CaptivePortalScreen(onBack = { navController.popBackStack() })
        }

        composable<ScanHistoryRoute> {
            val viewModel: ScanHistoryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val exportState by viewModel.exportState.collectAsStateWithLifecycle()

            ScanHistoryScreen(
                uiState = uiState,
                exportState = exportState,
                onBack = { navController.popBackStack() },
                onOpenScan = { scanId -> navController.navigate(ScanDetailRoute(scanId = scanId)) },
                onOpenComparison = { navController.navigate(ScanComparisonRoute()) },
                onExportCsv = viewModel::exportCsv,
                onExportHandled = viewModel::onExportHandled,
            )
        }

        composable<ScanDetailRoute> {
            val viewModel: ScanDetailViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            ScanDetailScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
            )
        }

        composable<ScanComparisonRoute> {
            val viewModel: ScanComparisonViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            ScanComparisonScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSelectFirst = viewModel::onFirstScanSelected,
                onSelectSecond = viewModel::onSecondScanSelected,
            )
        }

        composable<SpeedTestRoute> {
            val viewModel: SpeedTestViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val serverSelection by viewModel.serverSelection.collectAsStateWithLifecycle()
            val targets by viewModel.targets.collectAsStateWithLifecycle()

            SpeedTestScreen(
                uiState = uiState,
                serverSelection = serverSelection,
                targets = targets,
                onSaveTargets = viewModel::saveTargets,
                onBack = { navController.popBackStack() },
                onStartTest = viewModel::startTest,
                onCancelTest = viewModel::cancelTest,
                onOpenHistory = { navController.navigate(SpeedTestHistoryRoute) },
                onServerSelected = viewModel::onServerSelected,
                onRefreshServerPings = viewModel::refreshServerPings,
                onRefreshNearbyServers = viewModel::refreshNearbyServers,
                onChangeServer = viewModel::chooseAnotherServer,
                onAppMovedToBackground = viewModel::onAppMovedToBackground,
            )
        }

        composable<SpeedTestHistoryRoute> {
            val viewModel: SpeedHistoryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val exportState by viewModel.exportState.collectAsStateWithLifecycle()

            SpeedHistoryScreen(
                uiState = uiState,
                exportState = exportState,
                onBack = { navController.popBackStack() },
                onNetworkSelected = viewModel::onNetworkSelected,
                onDeleteTest = viewModel::deleteTest,
                onDeleteAll = viewModel::deleteAll,
                onExportCsv = viewModel::exportCsv,
                onExportHandled = viewModel::onExportHandled,
            )
        }

        composable<NetworkReportRoute> {
            NetworkReportRouteScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<RouterDiagnosisRoute> {
            val viewModel: RouterDiagnosisViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            RouterDiagnosisScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onPortChanged = viewModel::onPortChanged,
                onStart = viewModel::startDiagnosis,
                onNoticeShown = viewModel::onNoticeShown,
            )
        }

        composable<NfcToolsRoute> {
            NfcToolsScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<NfcCardReferenceRoute> {
            NfcCardReferenceScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<NfcReaderRoute> {
            val viewModel: NfcReaderViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            NfcReaderScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenHistory = { navController.navigate(NfcHistoryRoute) },
                onTagDiscovered = viewModel::onTagDiscovered,
                onSaveTag = viewModel::saveTag,
                onNoticeShown = viewModel::onNoticeShown,
            )
        }

        composable<NfcCloneRoute> {
            val viewModel: NfcCloneViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            NfcCloneScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onTagDiscovered = viewModel::onTagDiscovered,
                onWriteAnother = viewModel::writeAnother,
                onRetryTarget = viewModel::retryTarget,
                onChangeSource = viewModel::changeSource,
            )
        }

        composable<NfcWriterRoute> {
            val viewModel: NfcWriterViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            NfcWriterScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenHistory = { navController.navigate(NfcHistoryRoute) },
                onDraftChanged = viewModel::updateDraft,
                onLockAfterWriteChanged = viewModel::setLockAfterWrite,
                onStartWrite = viewModel::startWrite,
                onCancelWrite = viewModel::cancelWrite,
                onRetryWrite = viewModel::retryWrite,
                onWriteAnother = viewModel::writeAnother,
                onBackToForm = viewModel::backToForm,
                onConfirmLock = viewModel::confirmLock,
                onDismissLock = viewModel::dismissLockConfirmation,
            )
        }

        composable<NfcBatchWriteRoute> {
            val viewModel: NfcBatchWriteViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            NfcBatchWriteScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenHistory = { navController.navigate(NfcHistoryRoute) },
                onDraftChanged = viewModel::updateDraft,
                onTotalChanged = viewModel::onTotalChanged,
                onStartBatch = viewModel::startBatch,
                onStopBatch = viewModel::stopBatch,
                onRestartBatch = viewModel::restartBatch,
                onBackToForm = viewModel::backToForm,
            )
        }

        composable<NfcEmulatorRoute> {
            val viewModel: NfcEmulatorViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            NfcEmulatorScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onDraftChanged = viewModel::updateDraft,
                onStart = viewModel::startEmulation,
                onStop = viewModel::stopEmulation,
                onErrorDismissed = viewModel::dismissError,
            )
        }

        composable<NfcHistoryRoute> {
            val viewModel: NfcHistoryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val exportState by viewModel.exportState.collectAsStateWithLifecycle()

            NfcHistoryScreen(
                uiState = uiState,
                exportState = exportState,
                onBack = { navController.popBackStack() },
                onOpenTag = { tagId ->
                    navController.navigate(NfcDetailRoute(tagId = tagId))
                },
                onExportCsv = viewModel::exportCsv,
                onExportHandled = viewModel::onExportHandled,
                onDeleteAll = viewModel::deleteAll,
                onQueryChange = viewModel::onQueryChange,
            )
        }

        composable<NfcDetailRoute> {
            val viewModel: NfcDetailViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            NfcDetailScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onDeleted = { navController.popBackStack() },
                onDeleteTag = viewModel::deleteTag,
                onDeleteErrorDismissed = viewModel::onDeleteErrorDismissed,
            )
        }

        composable<CompassToolsRoute> {
            CompassToolsScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<CompassRoute> {
            val viewModel: CompassViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CompassScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onScreenVisible = viewModel::onScreenVisible,
                onScreenHidden = viewModel::onScreenHidden,
                onTrueNorthChanged = viewModel::onTrueNorthChanged,
                onKeepScreenOnChanged = viewModel::onKeepScreenOnChanged,
            )
        }

        composable<SunMoonRoute> {
            val viewModel: SunMoonViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SunMoonScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onScreenVisible = viewModel::onScreenVisible,
                onScreenHidden = viewModel::onScreenHidden,
                onPermissionChanged = viewModel::refreshPermission,
                onUse24HourChanged = viewModel::setUse24Hour,
                onShowMoonChanged = viewModel::setShowMoon,
                onOpenSettings = viewModel::openSettings,
                onCloseSettings = viewModel::closeSettings,
            )
        }

        composable<RouteTrackerRoute> {
            val viewModel: RouteViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            RouteTrackerScreen(
                uiState = uiState,
                settings = settings,
                onBack = { navController.popBackStack() },
                onOpenHistory = { navController.navigate(RouteHistoryRoute) },
                onStart = viewModel::start,
                onPause = viewModel::pause,
                onResume = viewModel::resume,
                onFinish = viewModel::finish,
                onDismissError = viewModel::dismissError,
                onFilterChanged = viewModel::setFilterEnabled,
                onSnapChanged = viewModel::setSnapToRoadsEnabled,
                onEndpointChanged = viewModel::setValhallaEndpoint,
                onApiKeyChanged = viewModel::setValhallaApiKey,
            )
        }

        composable<RouteHistoryRoute> {
            val viewModel: RouteHistoryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            RouteHistoryScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenRoute = { routeId ->
                    navController.navigate(RouteDetailRoute(routeId = routeId))
                },
            )
        }

        composable<RouteDetailRoute> {
            val viewModel: RouteDetailViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            RouteDetailScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onDeleted = { navController.popBackStack() },
                onDeleteRoute = viewModel::deleteRoute,
                onDeleteErrorDismissed = viewModel::dismissDeleteError,
                onShareGpx = { viewModel.share(RouteExportFormat.GPX) },
                onShareCsv = { viewModel.share(RouteExportFormat.CSV) },
                onSaveGpx = { viewModel.saveToDownloads(RouteExportFormat.GPX) },
                onSaveCsv = { viewModel.saveToDownloads(RouteExportFormat.CSV) },
                onShareHandled = viewModel::onShareHandled,
                onNoticeShown = viewModel::onNoticeShown,
            )
        }

        composable<BtToolsRoute> {
            BtToolsScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<BtScannerRoute> {
            val viewModel: BleScannerViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BleScannerScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenHistory = { navController.navigate(BtHistoryRoute) },
                onStartScan = viewModel::startScan,
                onStopScan = viewModel::stopScan,
                onOpenDevice = { address ->
                    navController.navigate(BtDeviceDetailRoute(address = address))
                },
                onNoticeShown = viewModel::onNoticeShown,
                onRefreshBluetooth = viewModel::refreshBluetoothState,
            )
        }

        composable<BtTrackerRoute> {
            val viewModel: BtTrackerViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BtTrackerScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(BtTrackerSettingsRoute) },
                onStartWatch = viewModel::startWatch,
                onStopWatch = viewModel::stopWatch,
                onMarkAsMine = viewModel::markAsMine,
                onDismissAlert = viewModel::dismissAlert,
                onMovedToBackground = viewModel::onMovedToBackground,
                onLeftScreen = viewModel::onLeftScreen,
                onRefreshBluetooth = viewModel::refreshBluetoothState,
            )
        }

        composable<BtTrackerSettingsRoute> {
            val viewModel: BtTrackerSettingsViewModel = hiltViewModel()
            val ignored by viewModel.ignored.collectAsStateWithLifecycle()

            BtTrackerSettingsScreen(
                ignored = ignored,
                onBack = { navController.popBackStack() },
                onRemove = viewModel::remove,
            )
        }

        composable<BtFinderRoute> {
            val viewModel: BtFinderViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BtFinderScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onStartDiscovery = viewModel::startDiscovery,
                onStopDiscovery = viewModel::stopDiscovery,
                onSelectDevice = viewModel::selectDevice,
                onStartSearch = viewModel::startSearch,
                onStopSearch = viewModel::stopSearch,
                onChooseAnother = viewModel::chooseAnother,
                onSoundChanged = viewModel::setSoundEnabled,
                onVibrationChanged = viewModel::setVibrationEnabled,
                onMovedToBackground = viewModel::onMovedToBackground,
                onLeftScreen = viewModel::onLeftScreen,
                onRefreshBluetooth = viewModel::refreshBluetoothState,
            )
        }

        composable<BtGattRoute> {
            val viewModel: GattInspectorViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            GattInspectorScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onStartScan = viewModel::startScan,
                onStopScan = viewModel::stopScan,
                onSelectDevice = viewModel::selectDevice,
                onConnect = viewModel::connect,
                onDisconnect = viewModel::disconnect,
                onRetry = viewModel::retryConnection,
                onRead = viewModel::readCharacteristic,
                onWrite = viewModel::writeCharacteristic,
                onToggleNotifications = viewModel::toggleNotifications,
                onClearReadLog = viewModel::clearReadLog,
                onClearNotificationLog = viewModel::clearNotificationLog,
                onMovedToBackground = viewModel::onMovedToBackground,
                onLeftScreen = viewModel::onLeftScreen,
                onRefreshBluetooth = viewModel::refreshBluetoothState,
                onNoticeShown = viewModel::onNoticeShown,
            )
        }

        composable<BtBeaconRoute> {
            val viewModel: BeaconEmulatorViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BeaconEmulatorScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onDraftChanged = viewModel::updateDraft,
                onGenerateNamespace = viewModel::generateNamespace,
                onGenerateInstance = viewModel::generateInstance,
                onStart = viewModel::start,
                onStop = viewModel::stop,
                onPause = viewModel::onPause,
                onRefreshBluetooth = viewModel::refreshEnvironment,
                onErrorDismissed = viewModel::dismissError,
            )
        }

        composable<BtHistoryRoute> {
            val viewModel: BtHistoryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BtHistoryScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenDevice = { address ->
                    navController.navigate(BtDeviceDetailRoute(address = address))
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onClearHistory = viewModel::clearHistory,
            )
        }

        composable<BtDeviceDetailRoute> {
            val viewModel: BtDeviceDetailViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BtDeviceDetailScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
            )
        }

        composable<CodesRoute> {
            CodesToolsScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<CodesMultiScanRoute> {
            MultiScanScreen(onBack = { navController.popBackStack() })
        }

        composable<CodesScannerRoute> {
            val viewModel: CodesScannerViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CodesScannerScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenHistory = { navController.navigate(CodesHistoryRoute) },
                onTorchChanged = viewModel::setTorch,
                onBarcodeDetected = viewModel::onBarcode,
                onFormatModeChanged = viewModel::setFormatMode,
                onClearScan = viewModel::clearScan,
                onSaveNoticeShown = viewModel::onSaveNoticeShown,
            )
        }

        composable<CodesGeneratorRoute> {
            val viewModel: QrGeneratorViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            QrGeneratorScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenHistory = { navController.navigate(CodesHistoryRoute) },
                onDraftChanged = viewModel::updateDraft,
                onErrorCorrectionChanged = viewModel::setErrorCorrection,
                onImageSizeChanged = viewModel::setImageSize,
                onCustomImageSizeChanged = viewModel::onCustomImageSizeChanged,
                onSave = viewModel::savePng,
                onShare = viewModel::share,
                onShareHandled = viewModel::onShareHandled,
                onNoticeShown = viewModel::onNoticeShown,
                onPermissionDenied = viewModel::onPermissionDenied,
            )
        }

        composable<BarcodeGeneratorRoute> {
            BarcodeGeneratorScreen(onBack = { navController.popBackStack() })
        }

        composable<CodesHistoryRoute> {
            val viewModel: CodesHistoryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val exportState by viewModel.exportState.collectAsStateWithLifecycle()
            val shareState by viewModel.shareState.collectAsStateWithLifecycle()

            CodesHistoryScreen(
                uiState = uiState,
                exportState = exportState,
                shareState = shareState,
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onFilterSelected = viewModel::onFilterSelected,
                onOpenGenerated = { id ->
                    navController.navigate(CodesGeneratorRoute(generatedId = id))
                },
                onShareGenerated = viewModel::shareGenerated,
                onDeleteGenerated = viewModel::deleteGenerated,
                onExportCsv = viewModel::exportCsv,
                onExportHandled = viewModel::onExportHandled,
                onShareHandled = viewModel::onShareHandled,
                onDeleteAll = viewModel::deleteAll,
            )
        }

        composable<TextToolsRoute> {
            TextToolsScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<TextCodecRoute> {
            TextCodecScreen(onBack = { navController.popBackStack() })
        }

        composable<TextHashRoute> {
            HashScreen(onBack = { navController.popBackStack() })
        }

        composable<TextJwtRoute> {
            JwtScreen(onBack = { navController.popBackStack() })
        }

        composable<TextJsonRoute> {
            JsonScreen(onBack = { navController.popBackStack() })
        }

        composable<TextPasswordRoute> {
            PasswordScreen(onBack = { navController.popBackStack() })
        }

        composable<TextUuidRoute> {
            UuidScreen(onBack = { navController.popBackStack() })
        }

        composable<TextLoremRoute> {
            LoremScreen(onBack = { navController.popBackStack() })
        }

        composable<TextCounterRoute> {
            TextCounterScreen(onBack = { navController.popBackStack() })
        }

        composable<TextConverterRoute> {
            TextConverterScreen(
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(SettingsRoute) },
            )
        }

        composable<TextDataConverterRoute> {
            DataConverterScreen(onBack = { navController.popBackStack() })
        }

        composable<ImagesToolsRoute> {
            PrivacyToolsScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<ImageMetadataRoute> {
            val viewModel: MetadataViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MetadataScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onImagePicked = viewModel::load,
                onToggleField = viewModel::toggleField,
                onRemoveAllChanged = viewModel::setRemoveAll,
                onSave = viewModel::save,
                onShare = viewModel::share,
                onShareHandled = viewModel::onShareHandled,
                onNoticeShown = viewModel::onNoticeShown,
                onPermissionDenied = viewModel::onPermissionDenied,
            )
        }

        composable<ImageCompressRoute> {
            val viewModel: CompressViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CompressScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onImagePicked = viewModel::load,
                onModeChanged = viewModel::setMode,
                onPercentChanged = viewModel::setPercent,
                onMaxWidthChanged = viewModel::setMaxWidth,
                onWidthChanged = viewModel::setWidth,
                onHeightChanged = viewModel::setHeight,
                onKeepAspectChanged = viewModel::setKeepAspect,
                onFormatChanged = viewModel::setFormat,
                onQualityChanged = viewModel::setQuality,
                onStripMetadataChanged = viewModel::setStripMetadata,
                onSave = viewModel::save,
                onShare = viewModel::share,
                onShareHandled = viewModel::onShareHandled,
                onNoticeShown = viewModel::onNoticeShown,
                onPermissionDenied = viewModel::onPermissionDenied,
            )
        }

        composable<ImagesToPdfRoute> {
            ImagesToPdfScreen(onBack = { navController.popBackStack() })
        }

        composable<ImageHashRoute> {
            val viewModel: HashComparisonViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            HashComparisonScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onPick = viewModel::load,
                onClear = viewModel::clear,
                onCancel = viewModel::cancel,
                onRetry = viewModel::retry,
                onHashAnyway = viewModel::hashAnyway,
                onNoticeShown = viewModel::onNoticeShown,
            )
        }

        composable<EyedropperRoute> {
            val viewModel: EyedropperViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            EyedropperScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onColorSampled = viewModel::onColorSampled,
                onPinColor = viewModel::pinColor,
                onSavePinned = viewModel::savePinned,
                onRemoveSaved = viewModel::removeSaved,
                onClearSaved = viewModel::clearSaved,
                onCameraError = viewModel::onCameraError,
            )
        }

        composable<TotpRoute> {
            val viewModel: TotpViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            TotpScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onLinkChanged = viewModel::setLink,
                onAdd = { viewModel.addLink() },
                onScanningChanged = viewModel::setScanning,
                onScanned = viewModel::onScanned,
                onQueryChanged = viewModel::setQuery,
                onDelete = viewModel::delete,
                onMove = viewModel::move,
                onNoticeShown = viewModel::onNoticeShown,
            )
        }

        composable<CalcMeasureRoute> {
            CalcToolsScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<MapsGpsRoute> {
            MapsGpsScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<SensorsRoute> {
            SensorsScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<BubbleLevelRoute> {
            val viewModel: BubbleLevelViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BubbleLevelScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onScreenVisible = viewModel::onScreenVisible,
                onScreenHidden = viewModel::onScreenHidden,
                onCalibrate = viewModel::calibrate,
                onResetZero = viewModel::resetZero,
                onSensitivityChanged = viewModel::setSensitivity,
                onFeedbackChanged = viewModel::setFeedbackEnabled,
            )
        }

        composable<MetalDetectorRoute> {
            val viewModel: MetalDetectorViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MetalDetectorScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onScreenVisible = viewModel::onScreenVisible,
                onScreenHidden = viewModel::onScreenHidden,
                onThresholdChanged = viewModel::setThreshold,
                onSetReference = viewModel::setReference,
                onReset = viewModel::reset,
            )
        }

        composable<AltimeterRoute> {
            val viewModel: AltimeterViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            AltimeterScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onScreenVisible = viewModel::onScreenVisible,
                onScreenHidden = viewModel::onScreenHidden,
                onNoteChanged = viewModel::onNoteChanged,
                onSaveReading = viewModel::saveReading,
                onToggleRecording = viewModel::toggleRecording,
                onSeaLevelChanged = viewModel::applySeaLevelHpa,
                onAdjustWithGps = viewModel::adjustReferenceWithGps,
                onRefreshGps = viewModel::refreshGps,
                onDeleteReading = viewModel::requestDelete,
                onConfirmDelete = viewModel::confirmDelete,
                onDismissDelete = viewModel::dismissDelete,
                onRequestDeleteAll = viewModel::requestDeleteAll,
                onConfirmDeleteAll = viewModel::confirmDeleteAll,
                onDismissDeleteAll = viewModel::dismissDeleteAll,
            )
        }

        composable<SpeedometerRoute> {
            val viewModel: SpeedometerViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SpeedometerScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onScreenVisible = viewModel::onScreenVisible,
                onScreenHidden = viewModel::onScreenHidden,
                onUnitChanged = viewModel::setUnit,
                onKeepScreenOnChanged = viewModel::setKeepScreenOn,
                onLandscapeChanged = viewModel::setLandscape,
                onMirrorChanged = viewModel::setMirror,
                onResetStats = viewModel::resetStats,
                onRefreshPermission = viewModel::refreshPermission,
            )
        }

        composable<TunerRoute> {
            val viewModel: TunerViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            TunerScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onStart = viewModel::start,
                onStop = viewModel::stop,
                onReferenceChanged = viewModel::previewReferenceA4,
                onReferenceCommitted = viewModel::commitReferenceA4,
                onInstrumentChanged = viewModel::setInstrument,
                onScreenHidden = viewModel::onScreenHidden,
                onRefreshPermission = viewModel::refreshPermission,
            )
        }

        composable<CoordinateConverterRoute> {
            val viewModel: CoordinateConverterViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CoordinateConverterScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onModeSelected = viewModel::onModeSelected,
                onDecimalLatChanged = viewModel::onDecimalLatChanged,
                onDecimalLonChanged = viewModel::onDecimalLonChanged,
                onDmsLatChanged = viewModel::onDmsLatChanged,
                onDmsLonChanged = viewModel::onDmsLonChanged,
                onDdmLatChanged = viewModel::onDdmLatChanged,
                onDdmLonChanged = viewModel::onDdmLonChanged,
                onUtmZoneBandChanged = viewModel::onUtmZoneBandChanged,
                onUtmEastingChanged = viewModel::onUtmEastingChanged,
                onUtmNorthingChanged = viewModel::onUtmNorthingChanged,
                onMgrsChanged = viewModel::onMgrsChanged,
                onSaveWaypoint = { latitude, longitude ->
                    navController.navigate(
                        WaypointEditRoute(
                            latitude = latitude,
                            longitude = longitude,
                            hasPoint = true,
                        ),
                    )
                },
            )
        }

        composable<WaypointsRoute> {
            val viewModel: WaypointsViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            WaypointsScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(WaypointEditRoute()) },
                onOpen = { id -> navController.navigate(WaypointDetailRoute(id)) },
                onEdit = { id -> navController.navigate(WaypointEditRoute(waypointId = id)) },
                onDeleteRequest = viewModel::requestDelete,
                onDeleteConfirm = viewModel::confirmDelete,
                onDeleteDismiss = viewModel::dismissDelete,
                onQueryChanged = viewModel::onQueryChanged,
                onSortChanged = viewModel::onSortChanged,
            )
        }

        composable<WaypointEditRoute> {
            val viewModel: WaypointEditViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            WaypointEditScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onNameChanged = viewModel::onNameChanged,
                onNotesChanged = viewModel::onNotesChanged,
                onLatitudeChanged = viewModel::onLatitudeChanged,
                onLongitudeChanged = viewModel::onLongitudeChanged,
                onUseCurrentLocation = viewModel::useCurrentLocation,
                onSave = viewModel::save,
                onSaved = { navController.popBackStack() },
            )
        }

        composable<WaypointDetailRoute> {
            val viewModel: WaypointDetailViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            WaypointDetailScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onEdit = {
                    uiState.waypoint?.let { waypoint ->
                        navController.navigate(WaypointEditRoute(waypointId = waypoint.id))
                    }
                },
                onDelete = viewModel::delete,
                onDeleted = { navController.popBackStack() },
                onRefreshLocation = viewModel::refreshLocation,
                onGoToMap = {
                    uiState.waypoint?.let { waypoint ->
                        navController.navigate(OfflineMapRoute(waypointId = waypoint.id))
                    }
                },
                onGenerateQr = viewModel::generateQr,
                onShareQr = viewModel::shareQr,
                onShareHandled = viewModel::onShareHandled,
                onDismissDeleteError = viewModel::dismissDeleteError,
            )
        }

        composable<OfflineMapRoute> {
            val viewModel: OfflineMapViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            OfflineMapScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onScreenVisible = viewModel::onScreenVisible,
                onScreenHidden = viewModel::onScreenHidden,
                onRefreshPermissions = viewModel::refreshPermissions,
                onSelectWaypoint = viewModel::selectWaypoint,
                onModeChanged = viewModel::onModeChanged,
                onMapTap = viewModel::onMapTap,
                onUndo = viewModel::undoMeasurePoint,
                onClear = viewModel::clearMeasure,
            )
        }

        composable<MbTilesMapRoute> {
            val viewModel: MbTilesViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MbTilesMapScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onScreenVisible = viewModel::onScreenVisible,
                onScreenHidden = viewModel::onScreenHidden,
                onRefreshPermissions = viewModel::refreshPermissions,
                onImportFile = viewModel::importFile,
                onSelectFile = viewModel::selectFile,
                onDeleteFile = viewModel::deleteFile,
                onPan = viewModel::panBy,
                onZoomBy = viewModel::zoomBy,
                onCenterLocation = viewModel::centerOnLocation,
                onRequestTiles = viewModel::requestTiles,
                onNoticeShown = viewModel::onNoticeShown,
            )
        }

        composable<CalculatorRoute> {
            val viewModel: CalculatorViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CalculatorScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onTabSelected = viewModel::onTabSelected,
                onTipAmountChanged = viewModel::onTipAmountChanged,
                onTipPercentChanged = viewModel::onTipPercentChanged,
                onTipPeopleChanged = viewModel::onTipPeopleChanged,
                onTipRoundUpChanged = viewModel::onTipRoundUpChanged,
                onPercentModeChanged = viewModel::onPercentModeChanged,
                onPercentAChanged = viewModel::onPercentAChanged,
                onPercentBChanged = viewModel::onPercentBChanged,
                onVatEnabledChanged = viewModel::onVatEnabledChanged,
                onVatRateChanged = viewModel::onVatRateChanged,
                onVatCustomChanged = viewModel::onVatCustomChanged,
                onRuleInverseChanged = viewModel::onRuleInverseChanged,
                onRuleAChanged = viewModel::onRuleAChanged,
                onRuleBChanged = viewModel::onRuleBChanged,
                onRuleCChanged = viewModel::onRuleCChanged,
                onUnitCategoryChanged = viewModel::onUnitCategoryChanged,
                onUnitFromChanged = viewModel::onUnitFromChanged,
                onUnitToChanged = viewModel::onUnitToChanged,
                onUnitFromTextChanged = viewModel::onUnitFromTextChanged,
                onUnitToTextChanged = viewModel::onUnitToTextChanged,
                onSizeKindChanged = viewModel::onSizeKindChanged,
                onSizeAudienceChanged = viewModel::onSizeAudienceChanged,
                onSizeUnitChanged = viewModel::onSizeUnitChanged,
                onSizeValueChanged = viewModel::onSizeValueChanged,
            )
        }

        composable<SoundMeterRoute> {
            val viewModel: SoundMeterViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SoundMeterScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onStart = viewModel::start,
                onStop = viewModel::stop,
                onResetStats = viewModel::resetStats,
                onCalibrationChanged = viewModel::onCalibrationChanged,
                onScreenHidden = viewModel::onScreenHidden,
            )
        }

        composable<RulerRoute> {
            val viewModel: RulerViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            RulerScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onTabSelected = viewModel::setTab,
                onProtractorAngleChanged = viewModel::setProtractorAngle,
                onCalibrationModeChanged = viewModel::setCalibrationMode,
                onCalibrationScaleChanged = viewModel::setCalibrationScale,
                onResetCalibration = viewModel::resetCalibration,
            )
        }

        composable<RfCalcRoute> {
            val viewModel: RfCalcViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            RfCalcScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onModeSelected = viewModel::onModeSelected,
                onFieldChanged = viewModel::onFieldChanged,
            )
        }

        composable<FinanceCalcRoute> {
            val viewModel: FinanceCalcViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            FinanceCalcScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onModeSelected = viewModel::onModeSelected,
                onInterestKindSelected = viewModel::onInterestKindSelected,
                onFrequencySelected = viewModel::onFrequencySelected,
                onPriceIncludesVatChanged = viewModel::onPriceIncludesVatChanged,
                onFieldChanged = viewModel::onFieldChanged,
            )
        }

        composable<LightMeterRoute> {
            val viewModel: LightMeterViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LightMeterScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onReset = viewModel::reset,
                onScreenVisible = viewModel::onScreenVisible,
                onScreenHidden = viewModel::onScreenHidden,
            )
        }

        composable<SpectrumRoute> {
            val viewModel: SpectrumViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SpectrumScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onScreenVisible = viewModel::onScreenVisible,
                onScreenHidden = viewModel::onScreenHidden,
                onPermissionChanged = viewModel::onPermissionChanged,
                onTogglePause = viewModel::togglePause,
                onWindowChanged = viewModel::setWindow,
                onScaleChanged = viewModel::setScale,
            )
        }

        composable<ToneGeneratorRoute> {
            val viewModel: ToneViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            ToneScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onTabSelected = viewModel::onTabSelected,
                onStartStop = viewModel::onStartStop,
                onFrequencyTextChanged = viewModel::onFrequencyTextChanged,
                onFrequencySliderChanged = viewModel::onFrequencySliderChanged,
                onFrequencySliderFinished = viewModel::onFrequencySliderFinished,
                onVolumeChanged = viewModel::onVolumeChanged,
                onVolumeChangedFinished = viewModel::onVolumeChangedFinished,
                onNoiseKindChanged = viewModel::onNoiseKindChanged,
                onSweepStartChanged = viewModel::onSweepStartChanged,
                onSweepEndChanged = viewModel::onSweepEndChanged,
                onSweepDurationChanged = viewModel::onSweepDurationChanged,
                onSweepLogarithmicChanged = viewModel::onSweepLogarithmicChanged,
                onSweepLoopChanged = viewModel::onSweepLoopChanged,
                onDismissFocusNotice = viewModel::onDismissFocusNotice,
                onScreenHidden = viewModel::onScreenHidden,
            )
        }

        composable<AudioEmergencyRoute> {
            val viewModel: EmergencyViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            EmergencyScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSoundSelected = viewModel::onSoundSelected,
                onTorchChanged = viewModel::onTorchChanged,
                onStartStop = viewModel::onStartStop,
                onCameraPermissionResult = viewModel::onCameraPermissionResult,
                onScreenHidden = viewModel::onScreenHidden,
            )
        }

        composable<MorseRoute> {
            val viewModel: MorseViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MorseScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onTextChanged = viewModel::onTextChanged,
                onModeSelected = viewModel::onModeSelected,
                onWpmChanged = viewModel::onWpmChanged,
                onToneChanged = viewModel::onToneChanged,
                onSos = viewModel::onSos,
                onStartStop = viewModel::onStartStop,
                onCameraPermissionResult = viewModel::onCameraPermissionResult,
                onScreenHidden = viewModel::onScreenHidden,
            )
        }

        composable<WifiRoute> {
            val viewModel: WifiViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            WifiScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onRefresh = viewModel::refreshAll,
                onScan = viewModel::scanNearby,
                onFilterSelected = viewModel::onFilterSelected,
                onNetworkSelected = viewModel::onNetworkSelected,
                onToggleConnectedCollapsed = viewModel::toggleConnectedCollapsed,
                onScreenVisible = viewModel::onScreenVisible,
                onScreenHidden = viewModel::onScreenHidden,
                onAppMovedToBackground = viewModel::onAppMovedToBackground,
            )
        }

        composable<SystemToolsRoute> {
            SystemScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<BatteryAlertsRoute> {
            BatteryAlertsScreen(onBack = { navController.popBackStack() })
        }

        composable<ChargingDiagnosticRoute> {
            val viewModel: ChargingViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            ChargingScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onMarkComparison = viewModel::onMarkComparison,
                onClearComparison = viewModel::onClearComparison,
                onSaveToHistory = viewModel::onSaveToHistory,
                onSavedNoticeShown = viewModel::onSavedNoticeShown,
                onChargerLabelChanged = viewModel::onChargerLabelChanged,
                onSaveCharger = viewModel::onSaveCharger,
                onDeleteCharger = viewModel::onDeleteCharger,
                onChargerNoticeShown = viewModel::onChargerNoticeShown,
            )
        }

        composable<ChargingHistoryRoute> {
            val viewModel: ChargingHistoryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val exportState by viewModel.exportState.collectAsStateWithLifecycle()

            ChargingHistoryScreen(
                uiState = uiState,
                exportState = exportState,
                onBack = { navController.popBackStack() },
                onScreenVisible = viewModel::onScreenVisible,
                onScreenHidden = viewModel::onScreenHidden,
                onFinishActive = viewModel::finishActiveSession,
                onRangeSelected = viewModel::onRangeSelected,
                onExportCsv = viewModel::exportCsv,
                onExportHandled = viewModel::onExportHandled,
            )
        }

        composable<ScreenTestRoute> {
            ScreenTestScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable<ShortcutsWidgetRoute> {
            val viewModel: ShortcutsViewModel = hiltViewModel()
            val favorites by viewModel.favorites.collectAsStateWithLifecycle()

            ShortcutsScreen(
                favorites = favorites,
                onBack = { navController.popBackStack() },
                onToggleFavorite = viewModel::toggle,
            )
        }

        composable<StorageAnalyzerRoute> {
            StorageAnalyzerScreen(onBack = { navController.popBackStack() })
        }

        composable<GlobalHistoryRoute> {
            val viewModel: GlobalHistoryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            GlobalHistoryScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onQueryChanged = viewModel::onQueryChanged,
                onKindSelected = viewModel::onKindSelected,
                onSinceSelected = viewModel::onSinceSelected,
                onDeleteEntry = viewModel::deleteEntry,
                onDeleteAll = viewModel::deleteAll,
                onOpenEntry = { entry ->
                    entry.toolId
                        ?.let { id -> ToolRegistry.tools.firstOrNull { tool -> tool.id == id } }
                        ?.let { tool -> navController.navigate(tool.route) }
                },
            )
        }

        composable<DocumentsRoute> {
            DocsScreen(
                onBack = { navController.popBackStack() },
                onScan = { navController.navigate(DocumentScannerRoute) },
                onLibrary = { navController.navigate(DocumentLibraryRoute) },
                onPdfTools = { navController.navigate(PdfToolsRoute) },
            )
        }

        composable<PdfToolsRoute> {
            PdfToolsScreen(onBack = { navController.popBackStack() })
        }

        composable<PosterRoute> {
            PosterScreen(onBack = { navController.popBackStack() })
        }

        composable<FilamentSpoolsRoute> {
            FilamentSpoolsScreen(onBack = { navController.popBackStack() })
        }

        composable<DocumentScannerRoute> {
            val viewModel: DocumentScannerViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DocumentScannerScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenLibrary = {
                    navController.navigate(DocumentLibraryRoute) {
                        popUpTo<DocumentScannerRoute> { inclusive = true }
                    }
                },
                onPhoto = viewModel::onImageCaptured,
                onPicked = viewModel::onImagePicked,
                onCameraError = viewModel::onCameraError,
                onMoveCorner = viewModel::moveCorner,
                onAutoDetect = viewModel::redetectCorners,
                onResetCorners = viewModel::resetCorners,
                onGrayscale = viewModel::setGrayscale,
                onContrast = viewModel::setContrast,
                onTogglePreview = viewModel::togglePreview,
                onAddPage = viewModel::addPage,
                onCaptureAnother = viewModel::captureAnother,
                onRemovePage = viewModel::removePage,
                onMovePage = viewModel::movePage,
                onName = viewModel::setName,
                onResolution = viewModel::setResolution,
                onCustomResolutionChanged = viewModel::onCustomResolutionChanged,
                onSave = viewModel::save,
                onNoticeShown = viewModel::onNoticeShown,
            )
        }

        composable<DocumentLibraryRoute> {
            val viewModel: DocumentLibraryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DocumentLibraryScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onQuery = viewModel::setQuery,
                fileUri = viewModel::fileUri,
                onShareRecorded = viewModel::recordShare,
                onNoViewer = viewModel::onNoViewer,
                onAskDelete = viewModel::askDelete,
                onConfirmDelete = viewModel::confirmDelete,
                onCancelDelete = viewModel::cancelDelete,
                onStartRename = viewModel::startRename,
                onRenameText = viewModel::updateRenameText,
                onConfirmRename = viewModel::confirmRename,
                onCancelRename = viewModel::cancelRename,
                onNoticeShown = viewModel::onNoticeShown,
            )
        }

        composable<DeviceToolsRoute> {
            DeviceScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<DeviceSensorsRoute> {
            val viewModel: SensorsViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DeviceSensorsScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onVisible = viewModel::onScreenVisible,
                onHidden = viewModel::onScreenHidden,
                onTogglePause = viewModel::togglePause,
                onReset = viewModel::reset,
            )
        }

        composable<DeviceBatteryRoute> {
            val viewModel: DeviceBatteryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DeviceBatteryScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onVisible = viewModel::onScreenVisible,
                onHidden = viewModel::onScreenHidden,
            )
        }

        composable<DeviceHardwareRoute> {
            val viewModel: HardwareViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            HardwareScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
            )
        }

        composable<AvTestRoute> {
            val viewModel: AvTestViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            AvTestScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onChannel = viewModel::setChannel,
                onToggleSpeaker = viewModel::toggleSpeaker,
                onStartRecording = viewModel::startRecording,
                onStopRecording = viewModel::stopRecording,
                onToggleRecordingPlayback = viewModel::toggleRecordingPlayback,
                onPermissionDenied = viewModel::onPermissionDenied,
                onHidden = viewModel::onScreenHidden,
            )
        }

        composable<DeviceBenchmarkRoute> {
            val viewModel: BenchmarkViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BenchmarkScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onRun = viewModel::run,
            )
        }

        composable<PackagesRoute> {
            val viewModel: PackagesViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current

            PackagesScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenGlobalSettings = { navController.navigate(SettingsRoute) },
                onTab = viewModel::setTab,
                onQuery = viewModel::setQuery,
                onPermissionQuery = viewModel::setPermissionQuery,
                onExport = viewModel::startExport,
                onExportTo = viewModel::exportTo,
                onCancelExport = viewModel::cancelExport,
                onShareApk = viewModel::shareApk,
                onOpenSettings = { packageName ->
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:$packageName"),
                            ),
                        )
                    }
                },
                onNoticeShown = viewModel::onNoticeShown,
            )
        }

        composable<SecurityRoute> {
            SecurityScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
                onOpenSettings = { navController.navigate(SecuritySettingsRoute) },
            )
        }

        composable<RootDetectionRoute> {
            val viewModel: RootDetectionViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            RootDetectionScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onCheckAgain = viewModel::runDetection,
            )
        }

        composable<StegoHideRoute> {
            val viewModel: StegoHideViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            StegoHideScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenRead = { navController.navigate(StegoReadRoute) },
                onImagePicked = viewModel::onImagePicked,
                onMessageChanged = viewModel::onMessageChanged,
                onEncryptChanged = viewModel::onEncryptChanged,
                onPasswordChanged = viewModel::onPasswordChanged,
                onTogglePasswordVisible = viewModel::togglePasswordVisible,
                onSave = viewModel::save,
                onPermissionDenied = viewModel::onPermissionDenied,
                onNoticeShown = viewModel::onNoticeShown,
            )
        }

        composable<StegoReadRoute> {
            val viewModel: StegoReadViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            StegoReadScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onImagePicked = viewModel::onImagePicked,
                onPasswordChanged = viewModel::onPasswordChanged,
                onTogglePasswordVisible = viewModel::togglePasswordVisible,
                onRead = viewModel::read,
            )
        }

        composable<SecurityAuditRoute> {
            val viewModel: SecurityAuditViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val exportState by viewModel.exportState.collectAsStateWithLifecycle()

            SecurityAuditScreen(
                uiState = uiState,
                exportState = exportState,
                onBack = { navController.popBackStack() },
                onQuery = viewModel::setQuery,
                onFilter = viewModel::setFilter,
                onRefresh = { viewModel.load(force = true) },
                onOpenApp = { packageName ->
                    navController.navigate(AppDetailRoute(packageName = packageName))
                },
                onExportCsv = viewModel::exportCsv,
                onExportHandled = viewModel::onExportHandled,
            )
        }

        composable<AppDetailRoute> {
            val viewModel: AppDetailViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            AppDetailScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onQuery = viewModel::setQuery,
                onOpenApp = { packageName ->
                    navController.navigate(AppDetailRoute(packageName = packageName))
                },
            )
        }

        composable<SecuritySignaturesRoute> {
            val viewModel: SignaturesViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SignaturesScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onRefresh = { viewModel.load(force = true) },
            )
        }

        composable<LinkAnalysisRoute> {
            val viewModel: LinkViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LinkScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onUrlChange = viewModel::setUrl,
                onAnalyze = viewModel::analyze,
                onCheckReputation = viewModel::checkReputation,
            )
        }

        composable<FileHashRoute> {
            val viewModel: FileHashViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            FileHashScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onFilePicked = viewModel::onFilePicked,
                onPastedHashChange = viewModel::setPastedHash,
                onCompare = viewModel::compare,
                onCheckReputation = viewModel::checkReputation,
            )
        }

        composable<SecurityHistoryRoute> {
            val viewModel: SecurityHistoryViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SecurityHistoryScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onDelete = viewModel::delete,
                onClearAll = viewModel::clearAll,
            )
        }

        composable<SecuritySettingsRoute> {
            val viewModel: SecuritySettingsViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SecuritySettingsScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onKeyDraftChange = viewModel::setKeyDraft,
                onSaveKey = viewModel::saveKey,
                onClearKey = viewModel::clearKey,
                onReputationChange = viewModel::setReputationEnabled,
            )
        }

        composable<HealthRoute> {
            HealthScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<IntervalTimerRoute> {
            IntervalTimerScreen(onBack = { navController.popBackStack() })
        }

        composable<WorkoutDiaryRoute> {
            WorkoutDiaryScreen(
                onBack = { navController.popBackStack() },
                onNew = { navController.navigate(WorkoutSessionRoute()) },
                onOpen = { sessionId ->
                    navController.navigate(WorkoutSessionRoute(sessionId = sessionId))
                },
            )
        }

        composable<WorkoutSessionRoute> {
            WorkoutSessionScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }

        composable<StrengthCalcRoute> {
            StrengthCalcScreen(onBack = { navController.popBackStack() })
        }

        composable<MetronomeRoute> {
            MetronomeScreen(onBack = { navController.popBackStack() })
        }

        composable<FitnessTestRoute> {
            FitnessTestScreen(onBack = { navController.popBackStack() })
        }

        composable<StretchingRoute> {
            StretchingScreen(onBack = { navController.popBackStack() })
        }

        composable<FoodDiaryRoute> {
            FoodDiaryScreen(onBack = { navController.popBackStack() })
        }

        composable<MacrosRoute> {
            MacrosScreen(onBack = { navController.popBackStack() })
        }

        composable<FoodBarcodeRoute> {
            FoodBarcodeScreen(onBack = { navController.popBackStack() })
        }

        composable<WaterRoute> {
            WaterScreen(onBack = { navController.popBackStack() })
        }

        composable<MealPlanRoute> {
            MealPlanScreen(onBack = { navController.popBackStack() })
        }

        composable<FastingRoute> {
            FastingScreen(onBack = { navController.popBackStack() })
        }

        composable<RecipesRoute> {
            RecipesScreen(
                onBack = { navController.popBackStack() },
                onAddRecipe = { navController.navigate(RecipeEditRoute()) },
                onEditRecipe = { recipeId ->
                    navController.navigate(RecipeEditRoute(recipeId = recipeId))
                },
            )
        }

        composable<RecipeEditRoute> {
            RecipeEditScreen(onBack = { navController.popBackStack() })
        }

        composable<BreathingRoute> {
            BreathingScreen(onBack = { navController.popBackStack() })
        }

        composable<MeditationRoute> {
            MeditationScreen(onBack = { navController.popBackStack() })
        }

        composable<MoodRoute> {
            MoodScreen(onBack = { navController.popBackStack() })
        }

        composable<WhiteNoiseRoute> {
            WhiteNoiseScreen(onBack = { navController.popBackStack() })
        }

        composable<SleepRoute> {
            SleepScreen(onBack = { navController.popBackStack() })
        }

        composable<ActiveBreaksRoute> {
            ActiveBreaksScreen(onBack = { navController.popBackStack() })
        }

        composable<ClientsRoute> {
            ClientAccountsScreen(
                onBack = { navController.popBackStack() },
                onNew = { navController.navigate(ClientAccountFormRoute()) },
                onOpen = { accountId ->
                    navController.navigate(ClientAccountDetailRoute(accountId = accountId))
                },
            )
        }

        composable<ClientAccountFormRoute> {
            ClientAccountFormScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }

        composable<ClientAccountDetailRoute> {
            ClientAccountDetailScreen(
                onBack = { navController.popBackStack() },
                onEdit = { accountId ->
                    navController.navigate(ClientAccountFormRoute(accountId = accountId))
                },
                onDeleted = { navController.popBackStack() },
            )
        }

        composable<DeliveryModeRoute> {
            DeliveryModeRouteScreen(onBack = { navController.popBackStack() })
        }

        composable<ClientVisitsRoute> {
            ClientVisitsRouteScreen(
                onBack = { navController.popBackStack() },
                onOpenClients = {
                    navController.navigate(ClientsRoute) { launchSingleTop = true }
                },
            )
        }

        composable<QuotesRoute> {
            QuotesScreen(
                onBack = { navController.popBackStack() },
                onNewQuote = { navController.navigate(QuoteFormRoute(type = "QUOTE")) },
                onNewReceipt = { navController.navigate(QuoteFormRoute(type = "RECEIPT")) },
                onOpen = { quoteId -> navController.navigate(QuoteDetailRoute(quoteId = quoteId)) },
            )
        }

        composable<QuoteFormRoute> {
            QuoteFormScreen(
                onBack = { navController.popBackStack() },
                onSaved = { quoteId ->
                    navController.navigate(QuoteDetailRoute(quoteId = quoteId)) {
                        popUpTo<QuotesRoute> { inclusive = false }
                    }
                },
            )
        }

        composable<QuoteDetailRoute> {
            QuoteDetailScreen(
                onBack = { navController.popBackStack() },
                onEdit = { quoteId ->
                    navController.navigate(QuoteFormRoute(quoteId = quoteId))
                },
                onDuplicated = { newId ->
                    navController.navigate(QuoteDetailRoute(quoteId = newId)) {
                        popUpTo<QuotesRoute> { inclusive = false }
                    }
                },
                onDeleted = { navController.popBackStack() },
            )
        }

        composable<RemindersRoute> {
            RemindersRouteScreen(
                onBack = { navController.popBackStack() },
                onNew = { navController.navigate(ReminderFormRoute()) },
                onOpen = { reminderId ->
                    navController.navigate(ReminderFormRoute(reminderId = reminderId))
                },
            )
        }

        composable<ReminderFormRoute> {
            ReminderFormRouteScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }

        composable<WidgetToolRoute>(
            deepLinks = listOf(navDeepLink<WidgetToolRoute>(basePath = "asvtools://tool")),
        ) { entry ->
            val request = entry.toRoute<WidgetToolRoute>()
            LaunchedEffect(request.toolId) {
                val tool = ToolRegistry.tools.firstOrNull { item ->
                    item.id.name == request.toolId
                }
                if (tool != null) {
                    navController.navigate(tool.route) {
                        popUpTo<WidgetToolRoute> { inclusive = true }
                        launchSingleTop = true
                    }
                } else {
                    navController.popBackStack()
                }
            }
        }

        composable<UtilitiesRoute> {
            UtilitiesScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<PrintersRoute> {
            PrintersScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<PrinterListRoute> {
            PrinterListScreen(
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(PrinterFormRoute()) },
                onEdit = { printerId ->
                    navController.navigate(PrinterFormRoute(printerId = printerId))
                },
                onOpen = { printerId ->
                    navController.navigate(PrinterMonitorRoute(printerId = printerId))
                },
                onAddDiscovered = { name, type, url ->
                    navController.navigate(
                        PrinterFormRoute(
                            prefillName = name,
                            prefillType = type,
                            prefillUrl = url,
                        ),
                    )
                },
            )
        }

        composable<PrinterFormRoute> {
            PrinterFormScreen(onBack = { navController.popBackStack() })
        }

        composable<PrinterMonitorRoute> {
            PrinterMonitorScreen(
                onBack = { navController.popBackStack() },
                onEdit = { printerId ->
                    navController.navigate(PrinterFormRoute(printerId = printerId))
                },
            )
        }

        composable<GcodeAnalyzerRoute> {
            GcodeAnalyzerScreen(
                onBack = { navController.popBackStack() },
                onUseInCost = { grams, hours ->
                    navController.navigate(
                        PrintCostRoute(prefillGrams = grams, prefillHours = hours),
                    )
                },
            )
        }

        composable<PrintCostRoute> {
            PrintCostScreen(onBack = { navController.popBackStack() })
        }

        composable<WifiQrRoute> {
            WifiQrScreen(onBack = { navController.popBackStack() })
        }

        composable<GpsAreaRoute> {
            GpsAreaScreen(onBack = { navController.popBackStack() })
        }

        composable<HearingRangeRoute> {
            HearingRangeScreen(onBack = { navController.popBackStack() })
        }

        composable<ReactionTestRoute> {
            ReactionTestScreen(onBack = { navController.popBackStack() })
        }

        composable<MaterialsCalcRoute> {
            MaterialsCalcScreen(onBack = { navController.popBackStack() })
        }

        composable<WorkshopTablesRoute> {
            WorkshopTablesScreen(onBack = { navController.popBackStack() })
        }

        composable<IpLeakTestRoute> {
            IpLeakTestScreen(onBack = { navController.popBackStack() })
        }

        composable<SecondHandCheckRoute> {
            SecondHandCheckScreen(onBack = { navController.popBackStack() })
        }

        composable<PeriodicTableRoute> {
            PeriodicTableScreen(onBack = { navController.popBackStack() })
        }

        composable<StatisticsRoute> {
            StatisticsScreen(onBack = { navController.popBackStack() })
        }

        composable<QrAlarmRoute> {
            AlarmChallengeScreen(onBack = { navController.popBackStack() })
        }

        composable<StlsRoute> {
            StlSectionScreen(
                onBack = { navController.popBackStack() },
                onOpenTool = { route -> navController.navigate(route) },
            )
        }

        composable<StlViewerRoute> {
            StlToolScreen(tool = StlTool.VIEWER, onBack = { navController.popBackStack() })
        }

        composable<StlRepairRoute> {
            StlToolScreen(tool = StlTool.REPAIR, onBack = { navController.popBackStack() })
        }

        composable<StlTransformRoute> {
            StlToolScreen(tool = StlTool.TRANSFORM, onBack = { navController.popBackStack() })
        }

        composable<StlCutRoute> {
            StlToolScreen(tool = StlTool.CUT, onBack = { navController.popBackStack() })
        }

        composable<StlConvertRoute> {
            StlToolScreen(tool = StlTool.CONVERT, onBack = { navController.popBackStack() })
        }

        composable<StlImageRoute> {
            StlGeneratorScreen(
                tool = StlGeneratorTool.IMAGE,
                onBack = { navController.popBackStack() },
                onOpenRepair = { navController.navigate(StlRepairRoute) },
            )
        }

        composable<StlTextRoute> {
            StlGeneratorScreen(
                tool = StlGeneratorTool.TEXT,
                onBack = { navController.popBackStack() },
                onOpenRepair = { navController.navigate(StlRepairRoute) },
            )
        }

        composable<StlQrRoute> {
            StlGeneratorScreen(
                tool = StlGeneratorTool.QR,
                onBack = { navController.popBackStack() },
                onOpenRepair = { navController.navigate(StlRepairRoute) },
            )
        }

        composable<StlParametricRoute> {
            StlGeneratorScreen(
                tool = StlGeneratorTool.PARAMETRIC,
                onBack = { navController.popBackStack() },
                onOpenRepair = { navController.navigate(StlRepairRoute) },
            )
        }

        composable<DashboardRoute> {
            DashboardRouteScreen(
                onOpenTool = { tool -> navController.navigate(tool.route) },
                onOpenSpeedTest = { navController.navigate(SpeedTestRoute) },
                onOpenSpeedHistory = { navController.navigate(SpeedTestHistoryRoute) },
                onOpenHealth = { navController.navigate(HealthRoute) },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onBack = { navController.popBackStack() },
            )
        }

        composable<BackupRoute> {
            BackupRouteScreen(onBack = { navController.popBackStack() })
        }

        composable<QuickNotesRoute> {
            QuickNotesRouteScreen(onBack = { navController.popBackStack() })
        }

        composable<WifiHeatmapRoute> {
            WifiHeatmapRouteScreen(onBack = { navController.popBackStack() })
        }

        composable<DuplicateFinderRoute> {
            val viewModel: DuplicateFinderViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DuplicateFinderScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onAddFolder = viewModel::addFolder,
                onRemoveFolder = viewModel::removeFolder,
                onStartScan = viewModel::startScan,
                onCancelScan = viewModel::cancelScan,
                onToggleFile = viewModel::toggle,
                onSelectExtras = viewModel::selectExtras,
                onRequestDelete = viewModel::requestDelete,
                onDismissConfirm = viewModel::dismissConfirm,
                onConfirmDelete = viewModel::confirmDelete,
            )
        }

        composable<SettingsRoute> {
            val viewModel: SettingsViewModel = hiltViewModel()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val fontScale by viewModel.fontScale.collectAsStateWithLifecycle()
            val cacheBytes by viewModel.cacheBytes.collectAsStateWithLifecycle()
            val updateState by viewModel.updateState.collectAsStateWithLifecycle()
            val permissionsState = rememberPermissionsRequest()

            SettingsScreen(
                themeMode = themeMode,
                fontScale = fontScale,
                cacheBytes = cacheBytes,
                appVersion = BuildConfig.VERSION_NAME,
                permissionsState = permissionsState,
                onThemeModeSelected = viewModel::onThemeModeSelected,
                onFontScaleSelected = viewModel::onFontScaleSelected,
                onResetSectionOrder = viewModel::resetSectionOrder,
                onClearRecent = viewModel::clearRecent,
                onClearHistory = viewModel::clearHistory,
                onClearCache = viewModel::clearCache,
                onOpenHistory = { navController.navigate(GlobalHistoryRoute) },
                onOpenShortcuts = { navController.navigate(ShortcutsWidgetRoute) },
                updateState = updateState,
                onUpdateCheckEnabled = viewModel::setUpdateCheckEnabled,
                onUpdateWifiOnly = viewModel::setUpdateWifiOnly,
                onUpdateCheckNow = viewModel::checkUpdateNow,
                onUpdateDownload = viewModel::downloadUpdate,
                onUpdateCancel = viewModel::cancelUpdateDownload,
                onUpdateInstall = viewModel::installUpdate,
                onUpdateIgnore = viewModel::ignoreUpdate,
                onUpdateClearIgnored = viewModel::clearIgnoredUpdate,
                onUpdateOpenInstallSettings = viewModel::openUpdateInstallSettings,
                onUpdateRefreshPermission = viewModel::refreshUpdatePermission,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
