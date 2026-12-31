package com.alexandersv010.asvtools.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migraciones explícitas de la base de datos de AsvTools.
 *
 * Nunca se usa `fallbackToDestructiveMigration`: los escaneos del analizador de
 * red, los resultados de velocidad y las rutas grabadas se conservan al
 * actualizar.
 */
object DatabaseMigrations {

    /**
     * Versión 1 → 2: añade la tabla `speed_test_results` del test de velocidad.
     *
     * El SQL debe coincidir exactamente con lo que genera Room para
     * [com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity]:
     * si cambia, Room detecta la diferencia de esquema al abrir la base.
     */
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `speed_test_results` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `pingMs` INTEGER NOT NULL,
                    `jitterMs` INTEGER NOT NULL,
                    `downloadMbps` REAL NOT NULL,
                    `downloadPeakMbps` REAL NOT NULL,
                    `uploadMbps` REAL NOT NULL,
                    `uploadPeakMbps` REAL NOT NULL,
                    `serverUrl` TEXT NOT NULL,
                    `error` TEXT
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 2 → 3: guarda el nombre y el host del servidor usado en cada
     * resultado del test de velocidad. Las filas antiguas se conservan con
     * cadena vacía (la UI las muestra como «Servidor no registrado»).
     */
    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE `speed_test_results` ADD COLUMN `serverName` TEXT NOT NULL DEFAULT ''",
            )
            database.execSQL(
                "ALTER TABLE `speed_test_results` ADD COLUMN `serverHost` TEXT NOT NULL DEFAULT ''",
            )
        }
    }

    /**
     * Versión 3 → 4: añade las sesiones del monitor de estabilidad y sus
     * muestras. No se borra ni se transforma ningún dato anterior.
     *
     * El SQL coincide con las entidades [StabilitySessionEntity] y
     * [StabilitySampleEntity]; Room valida el esquema al abrir la base.
     */
    val MIGRATION_3_4: Migration = object : Migration(3, 4) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `stability_sessions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `startedAt` INTEGER NOT NULL,
                    `endedAt` INTEGER NOT NULL,
                    `host` TEXT NOT NULL,
                    `method` TEXT NOT NULL,
                    `intervalMs` INTEGER NOT NULL,
                    `sampleCount` INTEGER NOT NULL,
                    `lostCount` INTEGER NOT NULL,
                    `lossPercent` REAL NOT NULL,
                    `averageMs` REAL,
                    `minMs` INTEGER,
                    `maxMs` INTEGER,
                    `jitterMs` REAL,
                    `quality` TEXT NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `stability_samples` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `sessionId` INTEGER NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `latencyMs` INTEGER,
                    `method` TEXT NOT NULL,
                    FOREIGN KEY(`sessionId`) REFERENCES `stability_sessions`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_stability_samples_sessionId` " +
                    "ON `stability_samples` (`sessionId`)",
            )
        }
    }

    /**
     * Versión 4 → 5: añade el historial de bufferbloat. No se borra ni se
     * transforma ningún dato anterior.
     *
     * El SQL coincide con [BufferbloatResultEntity]; Room valida el esquema al
     * abrir la base de datos.
     */
    val MIGRATION_4_5: Migration = object : Migration(4, 5) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `bufferbloat_results` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `host` TEXT NOT NULL,
                    `loadServer` TEXT NOT NULL,
                    `baselineMs` REAL NOT NULL,
                    `loadedMs` REAL NOT NULL,
                    `recoveryMs` REAL,
                    `baselineP95Ms` REAL NOT NULL,
                    `loadedP95Ms` REAL NOT NULL,
                    `deltaMs` REAL NOT NULL,
                    `increasePercent` REAL NOT NULL,
                    `grade` TEXT NOT NULL,
                    `reliable` INTEGER NOT NULL,
                    `loadBytes` INTEGER NOT NULL,
                    `baselineSamples` INTEGER NOT NULL,
                    `loadedSamples` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 5 → 6: añade el historial de etiquetas NFC. No se borra ni se
     * transforma ningún dato anterior.
     *
     * El SQL coincide con [NfcTagEntity]; Room valida el esquema al abrir la
     * base de datos. `isWritable` es nullable porque una etiqueta sin NDEF no
     * permite saber si es escribible.
     */
    val MIGRATION_5_6: Migration = object : Migration(5, 6) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `nfc_tags` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `type` TEXT NOT NULL,
                    `summary` TEXT NOT NULL,
                    `content` TEXT NOT NULL,
                    `technologies` TEXT NOT NULL,
                    `capacityBytes` INTEGER NOT NULL,
                    `isWritable` INTEGER,
                    `uid` TEXT NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 6 → 7: distingue lecturas de escrituras en el historial NFC.
     *
     * Las filas anteriores son lecturas, así que el valor por defecto es
     * `READ`; las escrituras del escritor se insertan con `WRITE`. No se borra
     * ni se transforma ningún dato.
     */
    val MIGRATION_6_7: Migration = object : Migration(6, 7) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE `nfc_tags` ADD COLUMN `origin` TEXT NOT NULL DEFAULT 'READ'",
            )
        }
    }

    /**
     * Versión 7 → 8: añade el historial de códigos `qr_scans`.
     *
     * El SQL coincide con [com.alexandersv010.asvtools.data.local.entity.QrScanEntity];
     * Room valida el esquema al abrir la base. No se toca ninguna tabla
     * existente: los escaneos, tests y etiquetas se conservan.
     */
    val MIGRATION_7_8: Migration = object : Migration(7, 8) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `qr_scans` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `format` TEXT NOT NULL,
                    `value` TEXT NOT NULL,
                    `detectedType` TEXT NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 8 → 9: añade el historial de QR generados `qr_generated`.
     *
     * El SQL coincide con [com.alexandersv010.asvtools.data.local.entity.QrGeneratedEntity];
     * Room valida el esquema al abrir la base. No se toca ninguna tabla
     * existente: lecturas, etiquetas y pruebas se conservan.
     */
    val MIGRATION_8_9: Migration = object : Migration(8, 9) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `qr_generated` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `type` TEXT NOT NULL,
                    `label` TEXT NOT NULL,
                    `value` TEXT NOT NULL,
                    `errorCorrection` TEXT NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 9 → 10: añade los dispositivos BLE conocidos y sus avistamientos.
     *
     * El SQL coincide con [BtDeviceEntity] y [BtSightingEntity]. El índice
     * compuesto por dirección y fecha acelera el historial y la media de RSSI.
     * No se toca ninguna tabla existente.
     */
    val MIGRATION_9_10: Migration = object : Migration(9, 10) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `bt_devices` (
                    `address` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `firstSeen` INTEGER NOT NULL,
                    `lastSeen` INTEGER NOT NULL,
                    `maxRssi` INTEGER NOT NULL,
                    `avgRssi` REAL NOT NULL,
                    `manufacturer` TEXT,
                    `isFavorite` INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY(`address`)
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `bt_sightings` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `address` TEXT NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `rssi` INTEGER NOT NULL,
                    FOREIGN KEY(`address`) REFERENCES `bt_devices`(`address`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_bt_sightings_address_timestamp` " +
                    "ON `bt_sightings` (`address`, `timestamp`)",
            )
        }
    }

    /**
     * Versión 10 → 11: añade los ignorados y las sesiones del detector de
     * rastreadores. No se modifica ni se borra ninguna tabla de la versión 10.
     *
     * El SQL coincide con [BtIgnoredEntity] y [BtWatchSessionEntity].
     */
    val MIGRATION_10_11: Migration = object : Migration(10, 11) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `bt_ignored` (
                    `address` TEXT NOT NULL,
                    `label` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    PRIMARY KEY(`address`)
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `bt_watch_sessions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `address` TEXT NOT NULL,
                    `label` TEXT NOT NULL,
                    `startedAt` INTEGER NOT NULL,
                    `endedAt` INTEGER NOT NULL,
                    `scanSessions` INTEGER NOT NULL,
                    `presentMs` INTEGER NOT NULL,
                    `meanRssi` REAL NOT NULL,
                    `maxRssi` INTEGER NOT NULL,
                    `lastSeen` INTEGER NOT NULL,
                    `sampleCount` INTEGER NOT NULL,
                    `movementHits` INTEGER NOT NULL,
                    `movementWindows` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_bt_watch_sessions_address` " +
                    "ON `bt_watch_sessions` (`address`)",
            )
        }
    }

    /**
     * Versión 11 → 12: añade el rastreador de ruta con sus puntos.
     *
     * `routes` guarda el resumen que pinta el historial; `route_points`
     * conserva cada fix GPS. La clave foránea borra los puntos en cascada y
     * los índices aceleran la lectura de una ruta y su orden temporal. No se
     * toca ninguna tabla anterior.
     *
     * El SQL coincide con [com.alexandersv010.asvtools.data.local.entity.RouteEntity]
     * y [com.alexandersv010.asvtools.data.local.entity.RoutePointEntity]; Room
     * valida el esquema al abrir la base de datos.
     */
    val MIGRATION_11_12: Migration = object : Migration(11, 12) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `routes` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `startedAt` INTEGER NOT NULL,
                    `endedAt` INTEGER,
                    `durationMs` INTEGER NOT NULL,
                    `distanceMeters` REAL NOT NULL,
                    `elevationGainMeters` REAL NOT NULL,
                    `maxSpeedMps` REAL NOT NULL,
                    `averageSpeedMps` REAL NOT NULL,
                    `pointCount` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `route_points` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `routeId` INTEGER NOT NULL,
                    `pointIndex` INTEGER NOT NULL,
                    `latitude` REAL NOT NULL,
                    `longitude` REAL NOT NULL,
                    `altitude` REAL,
                    `accuracy` REAL NOT NULL,
                    `speedMps` REAL,
                    `bearing` REAL,
                    `timestamp` INTEGER NOT NULL,
                    FOREIGN KEY(`routeId`) REFERENCES `routes`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_route_points_routeId` " +
                    "ON `route_points` (`routeId`)",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_route_points_timestamp` " +
                    "ON `route_points` (`timestamp`)",
            )
        }
    }

    /**
     * Versión 12 → 13: añade las estadísticas completas a `routes`.
     *
     * Solo se añaden columnas a la tabla de resumen: `route_points` se queda
     * intacta, así que las rutas ya grabadas conservan todos sus puntos. Las
     * columnas nuevas arrancan en 0 (o null para las altitudes, que pueden no
     * existir) y se rellenan al volver a guardar una ruta.
     *
     * El SQL debe coincidir con [com.alexandersv010.asvtools.data.local.entity.RouteEntity]
     * incluidos los `defaultValue`; Room compara las columnas al abrir la base.
     */
    val MIGRATION_12_13: Migration = object : Migration(12, 13) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE `routes` ADD COLUMN `movingDurationMs` INTEGER NOT NULL DEFAULT 0",
            )
            database.execSQL(
                "ALTER TABLE `routes` ADD COLUMN `bestPaceMps` REAL NOT NULL DEFAULT 0",
            )
            database.execSQL(
                "ALTER TABLE `routes` ADD COLUMN `currentSpeedMps` REAL NOT NULL DEFAULT 0",
            )
            database.execSQL(
                "ALTER TABLE `routes` ADD COLUMN `elevationLossMeters` REAL NOT NULL DEFAULT 0",
            )
            database.execSQL(
                "ALTER TABLE `routes` ADD COLUMN `minAltitudeMeters` REAL",
            )
            database.execSQL(
                "ALTER TABLE `routes` ADD COLUMN `maxAltitudeMeters` REAL",
            )
            database.execSQL(
                "ALTER TABLE `routes` ADD COLUMN `averageAccuracyMeters` REAL NOT NULL DEFAULT 0",
            )
            database.execSQL(
                "ALTER TABLE `routes` ADD COLUMN `signalLostMs` INTEGER NOT NULL DEFAULT 0",
            )
            database.execSQL(
                "ALTER TABLE `routes` ADD COLUMN `signalLostPercent` REAL NOT NULL DEFAULT 0",
            )
        }
    }

    /**
     * Versión 13 → 14: añade las cuentas TOTP con su secreto cifrado.
     *
     * El secreto nunca se guarda en claro: `secretoCifrado` son los bytes de
     * AES-GCM en Base64 y `iv` el vector de inicialización; la clave vive en el
     * Android Keystore. No se toca ninguna tabla anterior, así que rutas,
     * historiales y ajustes se conservan.
     *
     * El SQL coincide con [com.alexandersv010.asvtools.data.local.entity.TotpAccountEntity];
     * Room valida el esquema al abrir la base de datos.
     */
    val MIGRATION_13_14: Migration = object : Migration(13, 14) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `totp_accounts` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `emisor` TEXT NOT NULL,
                    `cuenta` TEXT NOT NULL,
                    `secretoCifrado` TEXT NOT NULL,
                    `iv` TEXT NOT NULL,
                    `digitos` INTEGER NOT NULL,
                    `periodo` INTEGER NOT NULL,
                    `algoritmo` TEXT NOT NULL,
                    `orden` INTEGER NOT NULL,
                    `creado` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 14 → 15: añade los waypoints de «Mapas y GPS».
     *
     * No se toca ninguna tabla anterior: rutas, historiales y cuentas TOTP se
     * conservan. El SQL coincide con [WaypointEntity]; Room valida el esquema al
     * abrir la base de datos.
     */
    val MIGRATION_14_15: Migration = object : Migration(14, 15) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `waypoints` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `notes` TEXT NOT NULL,
                    `latitude` REAL NOT NULL,
                    `longitude` REAL NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 15 → 16: añade las lecturas del altímetro de «Sensores».
     *
     * No se toca ninguna tabla anterior. El SQL coincide con
     * [PressureReadingEntity]; Room valida el esquema al abrir la base de datos.
     */
    val MIGRATION_15_16: Migration = object : Migration(15, 16) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `pressure_readings` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `pressureHpa` REAL NOT NULL,
                    `altitudeM` REAL NOT NULL,
                    `note` TEXT NOT NULL,
                    `recordedAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 16 → 17: añade los dispositivos conocidos y sus avistamientos de
     * las alertas de red. No se toca ninguna tabla anterior.
     *
     * El SQL coincide con [KnownNetworkDeviceEntity] y [NetworkSightingEntity],
     * con la clave foránea en cascada y los dos índices; Room valida el esquema
     * al abrir la base de datos.
     */
    val MIGRATION_16_17: Migration = object : Migration(16, 17) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `network_known_devices` (
                    `deviceKey` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `ip` TEXT NOT NULL,
                    `mac` TEXT,
                    `vendor` TEXT,
                    `deviceType` TEXT NOT NULL,
                    `firstSeen` INTEGER NOT NULL,
                    `lastSeen` INTEGER NOT NULL,
                    `seenCount` INTEGER NOT NULL,
                    `isKnown` INTEGER NOT NULL,
                    PRIMARY KEY(`deviceKey`)
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `network_sightings` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `deviceKey` TEXT NOT NULL,
                    `ip` TEXT NOT NULL,
                    `seenAt` INTEGER NOT NULL,
                    FOREIGN KEY(`deviceKey`) REFERENCES `network_known_devices`(`deviceKey`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_network_sightings_deviceKey` " +
                    "ON `network_sightings` (`deviceKey`)",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_network_sightings_seenAt` " +
                    "ON `network_sightings` (`seenAt`)",
            )
        }
    }

    /**
     * Versión 17 → 18: añade los equipos de Wake-on-LAN.
     *
     * No se toca ninguna tabla anterior. El SQL coincide con
     * [WolDeviceEntity]; Room valida el esquema al abrir la base de datos.
     */
    val MIGRATION_17_18: Migration = object : Migration(17, 18) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `wol_devices` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `mac` TEXT NOT NULL,
                    `broadcast` TEXT NOT NULL,
                    `port` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 18 → 19: añade las programaciones del test de velocidad y sus
     * resultados. No se toca ninguna tabla anterior.
     *
     * `speed_schedule_results` no lleva clave foránea: borrar una programación
     * conserva su historial. El SQL coincide con [SpeedScheduleEntity] y
     * [SpeedScheduleResultEntity].
     */
    val MIGRATION_18_19: Migration = object : Migration(18, 19) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `speed_schedules` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `label` TEXT NOT NULL,
                    `mode` TEXT NOT NULL,
                    `intervalHours` INTEGER NOT NULL,
                    `hourOfDay` INTEGER NOT NULL,
                    `minuteOfHour` INTEGER NOT NULL,
                    `thresholdDownloadMbps` REAL,
                    `thresholdUploadMbps` REAL,
                    `thresholdPingMs` INTEGER,
                    `enabled` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `speed_schedule_results` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `scheduleId` INTEGER NOT NULL,
                    `scheduleName` TEXT NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `downloadMbps` REAL NOT NULL,
                    `uploadMbps` REAL NOT NULL,
                    `pingMs` INTEGER NOT NULL,
                    `jitterMs` INTEGER NOT NULL,
                    `failed` INTEGER NOT NULL,
                    `errorText` TEXT,
                    `thresholdCrossed` INTEGER NOT NULL,
                    `thresholdText` TEXT
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 19 → 20: añade la calidad por operador y el mapa de cobertura
     * WiFi. No se toca ninguna tabla anterior.
     *
     * `wifi_room_scans` lleva clave foránea en cascada sobre `wifi_rooms` y su
     * índice. El SQL coincide con [CarrierQualitySampleEntity],
     * [WifiRoomEntity] y [WifiRoomScanEntity].
     */
    val MIGRATION_19_20: Migration = object : Migration(19, 20) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `carrier_quality_samples` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `operator` TEXT NOT NULL,
                    `roaming` INTEGER NOT NULL,
                    `networkType` TEXT NOT NULL,
                    `latencyMs` INTEGER NOT NULL,
                    `jitterMs` INTEGER NOT NULL,
                    `lossPercent` REAL NOT NULL,
                    `downMbps` REAL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `wifi_rooms` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `wifi_room_scans` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `roomId` INTEGER NOT NULL,
                    `ssid` TEXT NOT NULL,
                    `bssid` TEXT NOT NULL,
                    `rssi` INTEGER NOT NULL,
                    `channel` INTEGER,
                    `band` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    FOREIGN KEY(`roomId`) REFERENCES `wifi_rooms`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_wifi_room_scans_roomId` " +
                    "ON `wifi_room_scans` (`roomId`)",
            )
        }
    }

    /**
     * Versión 20 → 21: añade el registro ligero del historial global.
     *
     * Solo se crea `tool_history` con sus dos índices. Ninguna tabla anterior
     * cambia, así que escaneos, rutas, códigos, etiquetas NFC y medidas se
     * conservan. El SQL coincide con [ToolHistoryEntity]; Room valida el
     * esquema al abrir la base de datos.
     */
    val MIGRATION_20_21: Migration = object : Migration(20, 21) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tool_history` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `kind` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `subtitle` TEXT NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `toolId` TEXT
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_tool_history_timestamp` " +
                    "ON `tool_history` (`timestamp`)",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_tool_history_kind` " +
                    "ON `tool_history` (`kind`)",
            )
        }
    }

    /**
     * Versión 21 → 22: añade los metadatos de los documentos escaneados.
     *
     * Solo se crea `scanned_documents` con su índice; los PDF viven en el
     * almacenamiento propio y no pasan por la base. Ninguna tabla anterior
     * cambia. El SQL coincide con [ScannedDocumentEntity]; Room valida el
     * esquema al abrir la base de datos.
     */
    val MIGRATION_21_22: Migration = object : Migration(21, 22) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `scanned_documents` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `filePath` TEXT NOT NULL,
                    `pageCount` INTEGER NOT NULL,
                    `sizeBytes` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_scanned_documents_createdAt` " +
                    "ON `scanned_documents` (`createdAt`)",
            )
        }
    }

    /**
     * Versión 22 → 23: añade las cuentas de clientes de «Altas de clientes».
     *
     * Solo se crea `client_accounts` con sus dos índices; ninguna tabla
     * anterior cambia. La contraseña viaja cifrada en `contrasenaCifrada` e
     * `iv`. El SQL coincide con [ClientAccountEntity]; Room valida el esquema al
     * abrir la base de datos.
     */
    val MIGRATION_22_23: Migration = object : Migration(22, 23) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `client_accounts` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `cliente` TEXT NOT NULL,
                    `correo` TEXT NOT NULL,
                    `etiqueta` TEXT NOT NULL,
                    `estado` TEXT NOT NULL,
                    `notas` TEXT NOT NULL,
                    `contrasenaCifrada` TEXT NOT NULL,
                    `iv` TEXT NOT NULL,
                    `creadoEn` INTEGER NOT NULL,
                    `estadoCambiadoEn` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_client_accounts_estado` " +
                    "ON `client_accounts` (`estado`)",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_client_accounts_creadoEn` " +
                    "ON `client_accounts` (`creadoEn`)",
            )
        }
    }

    /**
     * Versión 23 → 24: añade el diario de entrenamiento de «Salud».
     *
     * Solo se crean `workout_sessions` y `workout_sets` con sus índices y la
     * clave foránea en cascada; ninguna tabla anterior cambia. El SQL coincide
     * con [WorkoutSessionEntity] y [WorkoutSetEntity]; Room valida el esquema al
     * abrir la base de datos.
     */
    val MIGRATION_23_24: Migration = object : Migration(23, 24) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `workout_sessions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `fecha` INTEGER NOT NULL,
                    `tipo` TEXT NOT NULL,
                    `duracionMin` INTEGER NOT NULL,
                    `notas` TEXT NOT NULL,
                    `creadoEn` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_workout_sessions_fecha` " +
                    "ON `workout_sessions` (`fecha`)",
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `workout_sets` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `sessionId` INTEGER NOT NULL,
                    `ejercicio` TEXT NOT NULL,
                    `series` INTEGER NOT NULL,
                    `pesoKg` REAL NOT NULL,
                    `repeticiones` INTEGER NOT NULL,
                    `distanciaKm` REAL NOT NULL,
                    `tiempoMin` INTEGER NOT NULL,
                    `orden` INTEGER NOT NULL,
                    FOREIGN KEY(`sessionId`) REFERENCES `workout_sessions`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_workout_sets_sessionId` " +
                    "ON `workout_sets` (`sessionId`)",
            )
        }
    }

    /**
     * Versión 24 → 25: añade las tablas de «Alimentación».
     *
     * Diario, productos de código de barras, agua, plan, lista de la compra,
     * recetas con sus ingredientes y ayunos. Ninguna tabla anterior cambia:
     * el diario de entrenamiento y sus ejercicios se conservan. El SQL coincide
     * con las entidades de `FoodEntities`; Room valida el esquema al abrir.
     */
    val MIGRATION_24_25: Migration = object : Migration(24, 25) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `food_entries` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `fecha` INTEGER NOT NULL,
                    `comida` TEXT NOT NULL,
                    `nombre` TEXT NOT NULL,
                    `cantidad` TEXT NOT NULL,
                    `calorias` INTEGER NOT NULL,
                    `proteinas` REAL NOT NULL,
                    `grasas` REAL NOT NULL,
                    `carbohidratos` REAL NOT NULL,
                    `creadoEn` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_food_entries_fecha` " +
                    "ON `food_entries` (`fecha`)",
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `food_products` (
                    `barcode` TEXT NOT NULL,
                    `nombre` TEXT NOT NULL,
                    `calorias` INTEGER NOT NULL,
                    `proteinas` REAL NOT NULL,
                    `grasas` REAL NOT NULL,
                    `carbohidratos` REAL NOT NULL,
                    `creadoEn` INTEGER NOT NULL,
                    PRIMARY KEY(`barcode`)
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `water_log` (
                    `fecha` INTEGER NOT NULL,
                    `vasos` INTEGER NOT NULL,
                    `ml` INTEGER NOT NULL,
                    PRIMARY KEY(`fecha`)
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `meal_plan` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `fecha` INTEGER NOT NULL,
                    `comida` TEXT NOT NULL,
                    `nombre` TEXT NOT NULL,
                    `calorias` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_meal_plan_fecha` " +
                    "ON `meal_plan` (`fecha`)",
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `shopping_items` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `nombre` TEXT NOT NULL,
                    `marcado` INTEGER NOT NULL,
                    `creadoEn` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recipes` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `nombre` TEXT NOT NULL,
                    `pasos` TEXT NOT NULL,
                    `favorita` INTEGER NOT NULL,
                    `raciones` INTEGER NOT NULL,
                    `creadoEn` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recipe_items` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `recipeId` INTEGER NOT NULL,
                    `nombre` TEXT NOT NULL,
                    `cantidad` TEXT NOT NULL,
                    `calorias` INTEGER NOT NULL,
                    `proteinas` REAL NOT NULL,
                    `grasas` REAL NOT NULL,
                    `carbohidratos` REAL NOT NULL,
                    `orden` INTEGER NOT NULL,
                    FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recipe_items_recipeId` " +
                    "ON `recipe_items` (`recipeId`)",
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `fasts` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `inicio` INTEGER NOT NULL,
                    `fin` INTEGER,
                    `horasObjetivo` INTEGER NOT NULL,
                    `completado` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 25 → 26: añade las tablas del grupo «Mente».
     *
     * Ánimo, meditaciones, hábitos de sueño y pausas activas. Las tablas de
     * Deporte y Alimentación no cambian.
     */
    val MIGRATION_25_26: Migration = object : Migration(25, 26) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `mood_entries` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `fecha` INTEGER NOT NULL,
                    `animo` INTEGER NOT NULL,
                    `etiqueta` TEXT NOT NULL,
                    `nota` TEXT NOT NULL,
                    `creadoEn` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_mood_entries_fecha` " +
                    "ON `mood_entries` (`fecha`)",
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `meditation_sessions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `inicio` INTEGER NOT NULL,
                    `duracionMin` INTEGER NOT NULL,
                    `completada` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `sleep_check` (
                    `fecha` INTEGER NOT NULL,
                    `habitos` INTEGER NOT NULL,
                    PRIMARY KEY(`fecha`)
                )
                """.trimIndent(),
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `active_breaks` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `fecha` INTEGER NOT NULL,
                    `creadoEn` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 26 → 27: añade el historial de «Seguridad práctica».
     *
     * Una fila por consulta de app, enlace o archivo, con su objetivo, un
     * resumen corto, la puntuación y la fecha. No guarda la clave de
     * VirusTotal, ni archivos, ni la lista de apps. No toca ninguna tabla
     * anterior. El SQL coincide con
     * [com.alexandersv010.asvtools.data.local.entity.SecurityQueryEntity].
     */
    val MIGRATION_26_27: Migration = object : Migration(26, 27) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `security_queries` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `tipo` TEXT NOT NULL,
                    `objetivo` TEXT NOT NULL,
                    `resumen` TEXT NOT NULL,
                    `puntuacion` INTEGER NOT NULL,
                    `creadoEn` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 27 → 28: añade `network_devices`, la memoria de dispositivos del
     * analizador de red por SSID.
     *
     * Una fila por red e IP, con la MAC si Android la deja leer, el nombre
     * puesto a mano, el tipo probable, su motivo y la marca de «nuevo». No toca
     * ninguna tabla anterior. El SQL coincide con
     * [com.alexandersv010.asvtools.data.local.entity.NetworkDeviceEntity].
     */
    val MIGRATION_27_28: Migration = object : Migration(27, 28) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `network_devices` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `network` TEXT NOT NULL,
                    `ip` TEXT NOT NULL,
                    `mac` TEXT,
                    `name` TEXT,
                    `customName` TEXT,
                    `kind` TEXT NOT NULL,
                    `vendor` TEXT,
                    `reason` TEXT NOT NULL,
                    `firstSeen` INTEGER NOT NULL,
                    `lastSeen` INTEGER NOT NULL,
                    `isNew` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_network_devices_network` " +
                    "ON `network_devices` (`network`)",
            )
        }
    }

    /**
     * Versión 28 → 29: añade `speed_tests`, el historial de velocidad con la
     * red (SSID), las cifras y si fue por datos móviles.
     *
     * No toca `speed_test_results` (historial antiguo): los tests anteriores a
     * la 1.19.0 no existen en la tabla nueva y la lista empieza vacía, sin
     * inventar filas. El SQL coincide con [SpeedTestRecordEntity].
     */
    val MIGRATION_28_29: Migration = object : Migration(28, 29) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `speed_tests` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `network` TEXT NOT NULL,
                    `downloadMbps` REAL NOT NULL,
                    `uploadMbps` REAL NOT NULL,
                    `pingMs` INTEGER NOT NULL,
                    `jitterMs` INTEGER NOT NULL,
                    `serverName` TEXT NOT NULL,
                    `serverHost` TEXT NOT NULL,
                    `isMobile` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_speed_tests_timestamp` " +
                    "ON `speed_tests` (`timestamp`)",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_speed_tests_network` " +
                    "ON `speed_tests` (`network`)",
            )
        }
    }

    /**
     * Versión 29 → 30: añade las visitas de los clientes y los recordatorios
     * sueltos.
     *
     * `client_visits` cuelga de `client_accounts` con borrado en cascada: las
     * cuentas, sus contraseñas y todo lo anterior se conservan. Ninguna tabla
     * existente cambia. El SQL coincide con [ClientVisitEntity] y
     * [ReminderEntity]; Room valida el esquema al abrir la base de datos.
     */
    val MIGRATION_29_30: Migration = object : Migration(29, 30) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `client_visits` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `clientId` INTEGER NOT NULL,
                    `visitAt` INTEGER NOT NULL,
                    `work` TEXT NOT NULL,
                    `device` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    FOREIGN KEY(`clientId`) REFERENCES `client_accounts`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_client_visits_clientId` " +
                    "ON `client_visits` (`clientId`)",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_client_visits_visitAt` " +
                    "ON `client_visits` (`visitAt`)",
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `reminders` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `note` TEXT NOT NULL,
                    `dueAt` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_reminders_dueAt` " +
                    "ON `reminders` (`dueAt`)",
            )
        }
    }

    /**
     * Versión 30 → 31: añade las notas rápidas y los puntos del mapa de calor
     * WiFi.
     *
     * `quick_notes` guarda título, texto, etiquetas y la marca de fijada;
     * `wifi_heat_points` guarda la celda de la cuadrícula y la señal medida.
     * Ninguna tabla anterior cambia. El SQL coincide con [QuickNoteEntity] y
     * [WifiHeatPointEntity]; Room valida el esquema al abrir la base de datos.
     */
    val MIGRATION_30_31: Migration = object : Migration(30, 31) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `quick_notes` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `title` TEXT NOT NULL,
                    `body` TEXT NOT NULL,
                    `tags` TEXT NOT NULL,
                    `pinned` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_quick_notes_pinned` " +
                    "ON `quick_notes` (`pinned`)",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_quick_notes_updatedAt` " +
                    "ON `quick_notes` (`updatedAt`)",
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `wifi_heat_points` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `label` TEXT NOT NULL,
                    `cellX` INTEGER NOT NULL,
                    `cellY` INTEGER NOT NULL,
                    `rssiDbm` INTEGER NOT NULL,
                    `measuredAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_wifi_heat_points_measuredAt` " +
                    "ON `wifi_heat_points` (`measuredAt`)",
            )
        }
    }

    /**
     * Versión 31 → 32: añade `printers` con los perfiles de impresoras 3D.
     *
     * La clave de API se guarda cifrada (texto y vector de inicialización en
     * Base64, ambos en columnas aparte). El SQL coincide con [PrinterEntity];
     * Room valida el esquema al abrir la base de datos.
     */
    val MIGRATION_31_32: Migration = object : Migration(31, 32) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `printers` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `baseUrl` TEXT NOT NULL,
                    `apiKeyCipher` TEXT NOT NULL,
                    `apiKeyIv` TEXT NOT NULL,
                    `webcamUrl` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 32 → 33: añade `print_cost_estimates` con los cálculos de coste
     * de impresión guardados y su índice por fecha.
     *
     * El SQL coincide con [PrintCostEstimateEntity]; Room valida el esquema al
     * abrir la base de datos.
     */
    val MIGRATION_32_33: Migration = object : Migration(32, 33) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `print_cost_estimates` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `grams` REAL NOT NULL,
                    `pricePerKg` REAL NOT NULL,
                    `hours` REAL NOT NULL,
                    `watts` REAL NOT NULL,
                    `pricePerKwh` REAL NOT NULL,
                    `machineCostPerHour` REAL NOT NULL,
                    `marginPercent` REAL NOT NULL,
                    `units` INTEGER NOT NULL,
                    `materialCost` REAL NOT NULL,
                    `energyCost` REAL NOT NULL,
                    `machineCost` REAL NOT NULL,
                    `totalCost` REAL NOT NULL,
                    `salePriceWithMargin` REAL NOT NULL,
                    `costPerUnit` REAL NOT NULL,
                    `pricePerUnit` REAL NOT NULL,
                    `profitTotal` REAL NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_print_cost_estimates_createdAt` " +
                    "ON `print_cost_estimates` (`createdAt`)",
            )
        }
    }

    /**
     * Versión 33 → 34: añade `quote_documents` (presupuestos y recibos) y
     * `quote_clients` (clientes guardados para reutilizarlos).
     *
     * El SQL coincide con [QuoteDocumentEntity] y [QuoteClientEntity]; Room
     * valida el esquema al abrir la base de datos.
     */
    val MIGRATION_33_34: Migration = object : Migration(33, 34) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `quote_documents` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `docType` TEXT NOT NULL,
                    `series` TEXT NOT NULL,
                    `number` INTEGER NOT NULL,
                    `dateMillis` INTEGER NOT NULL,
                    `status` TEXT NOT NULL,
                    `clientName` TEXT NOT NULL,
                    `clientNif` TEXT NOT NULL,
                    `clientAddress` TEXT NOT NULL,
                    `notes` TEXT NOT NULL,
                    `linesJson` TEXT NOT NULL,
                    `discountPercent` INTEGER NOT NULL,
                    `vatPercent` INTEGER NOT NULL,
                    `subtotalCents` INTEGER NOT NULL,
                    `discountCents` INTEGER NOT NULL,
                    `taxCents` INTEGER NOT NULL,
                    `totalCents` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_quote_documents_docType` " +
                    "ON `quote_documents` (`docType`)",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_quote_documents_dateMillis` " +
                    "ON `quote_documents` (`dateMillis`)",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_quote_documents_updatedAt` " +
                    "ON `quote_documents` (`updatedAt`)",
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `quote_clients` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `nif` TEXT NOT NULL,
                    `address` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Versión 34 → 35: añade `filament_spools`, el inventario local de bobinas
     * de filamento, con su índice por fecha de edición.
     *
     * El SQL coincide con [FilamentSpoolEntity]; Room valida el esquema al
     * abrir la base de datos. No se toca ninguna tabla anterior.
     */
    val MIGRATION_34_35: Migration = object : Migration(34, 35) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `filament_spools` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `brand` TEXT NOT NULL,
                    `material` TEXT NOT NULL,
                    `colorName` TEXT NOT NULL,
                    `colorHex` TEXT NOT NULL,
                    `diameterMm` REAL NOT NULL,
                    `initialGrams` REAL NOT NULL,
                    `remainingGrams` REAL NOT NULL,
                    `price` REAL NOT NULL,
                    `purchaseDate` TEXT NOT NULL,
                    `minTempC` INTEGER NOT NULL,
                    `maxTempC` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_filament_spools_updatedAt` " +
                    "ON `filament_spools` (`updatedAt`)",
            )
        }
    }

    /**
     * Versión 35 → 36: añade `charging_sessions`, el historial de sesiones de
     * carga con su índice por fecha de inicio.
     *
     * El SQL coincide con [ChargingSessionEntity]; Room valida el esquema al
     * abrir la base de datos. No se toca ninguna tabla anterior.
     */
    val MIGRATION_35_36: Migration = object : Migration(35, 36) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `charging_sessions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `startedAt` INTEGER NOT NULL,
                    `endedAt` INTEGER NOT NULL,
                    `startLevel` INTEGER NOT NULL,
                    `endLevel` INTEGER NOT NULL,
                    `maxTempC` REAL NOT NULL,
                    `plugType` TEXT NOT NULL,
                    `samplesText` TEXT NOT NULL
                )
                """.trimIndent(),
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_charging_sessions_startedAt` " +
                    "ON `charging_sessions` (`startedAt`)",
            )
        }
    }
}
