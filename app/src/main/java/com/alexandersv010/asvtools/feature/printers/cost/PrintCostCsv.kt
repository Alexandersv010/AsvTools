package com.alexandersv010.asvtools.feature.printers.cost

import com.alexandersv010.asvtools.core.export.csvDate
import com.alexandersv010.asvtools.core.export.csvNumber

/** Columnas y filas del CSV de cálculos de coste guardados. */
object PrintCostCsv {

    val header: List<String> = listOf(
        "Nombre",
        "Fecha",
        "Gramos",
        "Precio kg (EUR)",
        "Horas",
        "Potencia (W)",
        "Precio kWh (EUR)",
        "Maquina (EUR/h)",
        "Margen (%)",
        "Unidades",
        "Coste material (EUR)",
        "Coste electrico (EUR)",
        "Coste maquina (EUR)",
        "Coste total (EUR)",
        "Precio con margen (EUR)",
        "Precio por pieza (EUR)",
        "Beneficio (EUR)",
    )

    fun rows(estimates: List<PrintCostEstimate>): List<List<String>> = estimates.map { estimate ->
        val input = estimate.input
        val result = estimate.result
        listOf(
            estimate.name,
            csvDate(estimate.createdAt),
            csvNumber(input.grams),
            csvNumber(input.pricePerKg),
            csvNumber(input.hours),
            csvNumber(input.averageWatts),
            csvNumber(input.pricePerKwh),
            csvNumber(input.machineCostPerHour),
            csvNumber(input.marginPercent),
            input.units.toString(),
            csvNumber(result.materialCost),
            csvNumber(result.energyCost),
            csvNumber(result.machineCost),
            csvNumber(result.totalCost),
            csvNumber(result.salePriceWithMargin),
            csvNumber(result.pricePerUnit),
            csvNumber(result.profitTotal),
        )
    }
}
