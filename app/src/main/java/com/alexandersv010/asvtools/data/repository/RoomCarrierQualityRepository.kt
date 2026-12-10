package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.CarrierQualityDao
import com.alexandersv010.asvtools.data.local.entity.CarrierQualitySampleEntity
import com.alexandersv010.asvtools.feature.networktools.carrierquality.CarrierQualityRepository
import com.alexandersv010.asvtools.feature.networktools.carrierquality.CarrierSample
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Implementación de [CarrierQualityRepository] sobre Room. */
@Singleton
class RoomCarrierQualityRepository @Inject constructor(
    private val dao: CarrierQualityDao,
) : CarrierQualityRepository {

    override fun observeSamples(): Flow<List<CarrierSample>> =
        dao.observeAll().map { entities -> entities.map { entity -> entity.toSample() } }

    override suspend fun save(sample: CarrierSample): Long = dao.insert(
        CarrierQualitySampleEntity(
            operator = sample.operator,
            roaming = sample.roaming,
            networkType = sample.networkType,
            latencyMs = sample.latencyMs,
            jitterMs = sample.jitterMs,
            lossPercent = sample.lossPercent,
            downMbps = sample.downMbps,
            createdAt = sample.createdAt,
        ),
    )

    override suspend fun deleteAll() = dao.deleteAll()

    override suspend fun deleteGroup(operator: String, roaming: Boolean) =
        dao.deleteGroup(operator, roaming)

    private fun CarrierQualitySampleEntity.toSample(): CarrierSample = CarrierSample(
        id = id,
        operator = operator,
        roaming = roaming,
        networkType = networkType,
        latencyMs = latencyMs,
        jitterMs = jitterMs,
        lossPercent = lossPercent,
        downMbps = downMbps,
        createdAt = createdAt,
    )
}
