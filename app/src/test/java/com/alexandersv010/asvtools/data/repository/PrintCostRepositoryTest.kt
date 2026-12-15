package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.PrintCostEstimateDao
import com.alexandersv010.asvtools.data.local.entity.PrintCostEstimateEntity
import com.alexandersv010.asvtools.feature.printers.cost.PrintCostCsv
import com.alexandersv010.asvtools.feature.printers.cost.PrintCostInput
import com.alexandersv010.asvtools.feature.printers.cost.PrintCostMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del repositorio de costes con un DAO falso y del CSV que exporta. */
class PrintCostRepositoryTest {

    private class FakeDao : PrintCostEstimateDao {
        private val rows = mutableListOf<PrintCostEstimateEntity>()
        private val state = MutableStateFlow<List<PrintCostEstimateEntity>>(emptyList())
        private var nextId = 1L

        override suspend fun insert(estimate: PrintCostEstimateEntity): Long {
            val id = nextId++
            rows += estimate.copy(id = id)
            publish()
            return id
        }

        override fun observeAll(): Flow<List<PrintCostEstimateEntity>> = state

        override suspend fun getAll(): List<PrintCostEstimateEntity> = state.value

        override suspend fun deleteById(estimateId: Long) {
            rows.removeAll { row -> row.id == estimateId }
            publish()
        }

        override suspend fun deleteAll() {
            rows.clear()
            publish()
        }

        private fun publish() {
            state.value = rows.sortedWith(
                compareByDescending<PrintCostEstimateEntity> { row -> row.createdAt }
                    .thenByDescending { row -> row.id },
            )
        }
    }

    private val input = PrintCostInput(
        grams = 100.0,
        pricePerKg = 25.0,
        hours = 10.0,
        averageWatts = 100.0,
        pricePerKwh = 0.20,
        machineCostPerHour = 0.30,
        marginPercent = 30.0,
        units = 2,
    )

    @Test
    fun `guardar calcula el resultado y lo expone en el flujo`() = runBlocking {
        val dao = FakeDao()
        val repository = RoomPrintCostRepository(dao)

        val id = repository.save("  Busto  ", input)

        assertEquals(1L, id)
        val saved = repository.observeAll().first()
        assertEquals(1, saved.size)
        val estimate = saved.single()
        assertEquals("Busto", estimate.name)
        assertTrue(estimate.createdAt > 0L)
        assertEquals(input, estimate.input)
        assertEquals(PrintCostMath.calculate(input), estimate.result)
        assertEquals(5.7, estimate.result.totalCost, 1e-9)
        assertEquals(3.705, estimate.result.pricePerUnit, 1e-9)
    }

    @Test
    fun `guardar sin nombre usa Calculo y recorta nombres largos`() = runBlocking {
        val dao = FakeDao()
        val repository = RoomPrintCostRepository(dao)

        repository.save("   ", input)
        repository.save("x".repeat(120), input)

        val saved = repository.getAll()
        assertEquals(2, saved.size)
        assertTrue(saved.any { estimate -> estimate.name == "Cálculo" })
        assertTrue(saved.any { estimate -> estimate.name.length == 80 })
    }

    @Test
    fun `borrar un calculo y borrar todos`() = runBlocking {
        val dao = FakeDao()
        val repository = RoomPrintCostRepository(dao)
        val first = repository.save("Primero", input)
        repository.save("Segundo", input)
        assertEquals(2, repository.getAll().size)

        repository.delete(first)
        val remaining = repository.observeAll().first()
        assertEquals(1, remaining.size)
        assertNotEquals(first, remaining.single().id)
        assertEquals("Segundo", remaining.single().name)

        repository.deleteAll()
        assertTrue(repository.getAll().isEmpty())
        assertTrue(repository.observeAll().first().isEmpty())
    }

    @Test
    fun `el CSV tiene todas las columnas y una fila por calculo`() = runBlocking {
        val dao = FakeDao()
        val repository = RoomPrintCostRepository(dao)
        repository.save("Caja", input)
        repository.save("Tapa", input.copy(units = 1))

        val estimates = repository.getAll()
        val rows = PrintCostCsv.rows(estimates)

        assertEquals(17, PrintCostCsv.header.size)
        assertEquals(listOf("Nombre", "Coste total (EUR)", "Precio por pieza (EUR)"), listOf(
            PrintCostCsv.header[0],
            PrintCostCsv.header[13],
            PrintCostCsv.header[15],
        ))
        assertEquals(2, rows.size)
        rows.forEach { row ->
            assertEquals(PrintCostCsv.header.size, row.size)
        }
        assertTrue(rows.any { row -> row[0] == "Caja" && row[9] == "2" })
        assertTrue(rows.any { row -> row[0] == "Tapa" && row[9] == "1" })
    }
}
