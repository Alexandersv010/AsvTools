package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.PrintCostEstimateDao
import com.alexandersv010.asvtools.data.local.entity.PrintCostEstimateEntity
import com.alexandersv010.asvtools.feature.printers.cost.PrintCostEstimate
import com.alexandersv010.asvtools.feature.printers.cost.PrintCostInput
import com.alexandersv010.asvtools.feature.printers.cost.PrintCostMath
import com.alexandersv010.asvtools.feature.printers.cost.PrintCostResult
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Repositorio de los cálculos de coste guardados. */
interface PrintCostRepository {
    fun observeAll(): Flow<List<PrintCostEstimate>>
    suspend fun save(name: String, input: PrintCostInput): Long
    suspend fun delete(id: Long)
    suspend fun deleteAll()
    suspend fun getAll(): List<PrintCostEstimate>
}

@Singleton
class RoomPrintCostRepository @Inject constructor(
    private val dao: PrintCostEstimateDao,
) : PrintCostRepository {

    override fun observeAll(): Flow<List<PrintCostEstimate>> =
        dao.observeAll().map { rows -> rows.map { row -> row.toModel() } }

    override suspend fun save(name: String, input: PrintCostInput): Long =
        withContext(Dispatchers.IO) {
            val result = PrintCostMath.calculate(input)
            val cleanName = name.trim().ifEmpty { "Cálculo" }.take(80)
            dao.insert(
                PrintCostEstimateEntity(
                    name = cleanName,
                    grams = input.grams,
                    pricePerKg = input.pricePerKg,
                    hours = input.hours,
                    watts = input.averageWatts,
                    pricePerKwh = input.pricePerKwh,
                    machineCostPerHour = input.machineCostPerHour,
                    marginPercent = input.marginPercent,
                    units = input.units,
                    materialCost = result.materialCost,
                    energyCost = result.energyCost,
                    machineCost = result.machineCost,
                    totalCost = result.totalCost,
                    salePriceWithMargin = result.salePriceWithMargin,
                    costPerUnit = result.costPerUnit,
                    pricePerUnit = result.pricePerUnit,
                    profitTotal = result.profitTotal,
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }

    override suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    override suspend fun deleteAll() = withContext(Dispatchers.IO) {
        dao.deleteAll()
    }

    override suspend fun getAll(): List<PrintCostEstimate> = withContext(Dispatchers.IO) {
        dao.getAll().map { row -> row.toModel() }
    }

    private fun PrintCostEstimateEntity.toModel(): PrintCostEstimate = PrintCostEstimate(
        id = id,
        name = name,
        createdAt = createdAt,
        input = PrintCostInput(
            grams = grams,
            pricePerKg = pricePerKg,
            hours = hours,
            averageWatts = watts,
            pricePerKwh = pricePerKwh,
            machineCostPerHour = machineCostPerHour,
            marginPercent = marginPercent,
            units = units,
        ),
        result = PrintCostResult(
            materialCost = materialCost,
            energyCost = energyCost,
            machineCost = machineCost,
            totalCost = totalCost,
            salePriceWithMargin = salePriceWithMargin,
            costPerUnit = costPerUnit,
            pricePerUnit = pricePerUnit,
            profitTotal = profitTotal,
        ),
    )
}
