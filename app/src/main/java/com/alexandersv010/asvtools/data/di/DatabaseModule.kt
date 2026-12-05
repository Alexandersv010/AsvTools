package com.alexandersv010.asvtools.data.di

import android.content.Context
import androidx.room.Room
import com.alexandersv010.asvtools.data.local.AsvToolsDatabase
import com.alexandersv010.asvtools.data.local.DatabaseMigrations
import com.alexandersv010.asvtools.data.local.ScanDao
import com.alexandersv010.asvtools.data.local.SpeedTestDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Módulo de Hilt que crea la base de datos Room y expone sus DAO.
 *
 * Las migraciones 1 → 2 y 2 → 3 son explícitas: no hay borrado destructivo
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
            )
            .build()

    @Provides
    fun provideScanDao(database: AsvToolsDatabase): ScanDao = database.scanDao()

    @Provides
    fun provideSpeedTestDao(database: AsvToolsDatabase): SpeedTestDao = database.speedTestDao()
}
