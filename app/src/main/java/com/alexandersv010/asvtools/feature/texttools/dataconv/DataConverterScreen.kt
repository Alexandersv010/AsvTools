package com.alexandersv010.asvtools.feature.texttools.dataconv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.feature.texttools.ChoiceChips
import com.alexandersv010.asvtools.feature.texttools.MonospaceInput
import com.alexandersv010.asvtools.feature.texttools.OutputCard
import com.alexandersv010.asvtools.feature.texttools.SectionLabel
import com.alexandersv010.asvtools.feature.texttools.TextToolScaffold
import com.alexandersv010.asvtools.feature.texttools.ToolIntro
import com.alexandersv010.asvtools.feature.texttools.WarningCard
import java.util.Locale

/**
 * Conversor de datos: CSV ↔ JSON, unidades de datos SI/IEC y marcas de tiempo
 * epoch ↔ fecha local. Todo el cálculo está en [DataConverterMath].
 */
@Composable
fun DataConverterScreen(onBack: () -> Unit) {
    var modeName by rememberSaveable { mutableStateOf(DataConverterMode.CSV_TO_JSON.name) }
    val mode = runCatching { DataConverterMode.valueOf(modeName) }
        .getOrDefault(DataConverterMode.CSV_TO_JSON)

    var csvInput by rememberSaveable { mutableStateOf("") }
    var jsonInput by rememberSaveable { mutableStateOf("") }
    var jsonDelimiter by rememberSaveable { mutableStateOf(",") }
    var unitInput by rememberSaveable { mutableStateOf("1") }
    var fromUnitName by rememberSaveable { mutableStateOf(DataUnit.MB.name) }
    var toUnitName by rememberSaveable { mutableStateOf(DataUnit.MIB.name) }
    var epochInput by rememberSaveable { mutableStateOf("") }
    var dateInput by rememberSaveable { mutableStateOf("") }
    var output by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var messageIsError by rememberSaveable { mutableStateOf(false) }
    var warnings by rememberSaveable { mutableStateOf(listOf<String>()) }

    fun runConversion(action: () -> String, success: String) {
        warnings = emptyList()
        val result = runCatching(action)
        if (result.isSuccess) {
            output = result.getOrThrow()
            message = success
            messageIsError = false
        } else {
            output = ""
            message = result.exceptionOrNull()?.message ?: "No se pudo convertir."
            messageIsError = true
        }
    }

    fun runCsvToJson() {
        warnings = emptyList()
        val result = runCatching { DataConverterMath.csvToJson(csvInput) }
        if (result.isSuccess) {
            val conversion = result.getOrThrow()
            output = conversion.output
            val delimiter = if (conversion.delimiter == ';') "punto y coma (;)" else "coma (,)"
            val warningTexts = conversion.warnings.map { warning ->
                val lineText = if (warning.kind == CsvWarningKind.TOO_MANY_COLUMNS) {
                    "Línea ${warning.line}: ${warning.actual} columnas (se esperaban ${warning.expected}); se ignoran las sobrantes."
                } else {
                    "Línea ${warning.line}: ${warning.actual} columnas (se esperaban ${warning.expected}); las que faltan quedan vacías."
                }
                lineText
            }
            warnings = warningTexts
            message = "Delimitador detectado: $delimiter · ${conversion.rowCount} filas y ${conversion.columnCount} columnas."
            messageIsError = false
        } else {
            output = ""
            message = result.exceptionOrNull()?.message ?: "No se pudo convertir el CSV."
            messageIsError = true
        }
    }

    TextToolScaffold(
        title = stringResource(id = R.string.tool_data_converter_title),
        onBack = onBack,
    ) {
        ToolIntro(stringResource(id = R.string.data_converter_intro))

        ChoiceChips(
            labels = DataConverterMode.entries.map { item ->
                stringResource(id = item.labelRes())
            },
            selectedIndex = mode.ordinal,
            onSelected = { index ->
                modeName = DataConverterMode.entries[index].name
                output = ""
                message = null
                warnings = emptyList()
            },
        )

        when (mode) {
            DataConverterMode.CSV_TO_JSON -> {
                MonospaceInput(
                    value = csvInput,
                    onValueChange = {
                        csvInput = it
                        message = null
                        warnings = emptyList()
                    },
                    label = stringResource(id = R.string.data_converter_csv_input),
                    minLines = 6,
                    maxLines = 14,
                )
                Text(
                    text = stringResource(id = R.string.data_converter_csv_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { runCsvToJson() },
                    enabled = csvInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.data_converter_csv_to_json))
                }
            }

            DataConverterMode.JSON_TO_CSV -> {
                MonospaceInput(
                    value = jsonInput,
                    onValueChange = {
                        jsonInput = it
                        message = null
                        warnings = emptyList()
                    },
                    label = stringResource(id = R.string.data_converter_json_input),
                    minLines = 6,
                    maxLines = 14,
                )
                SectionLabel(stringResource(id = R.string.data_converter_delimiter_label))
                ChoiceChips(
                    labels = listOf(
                        stringResource(id = R.string.data_converter_delimiter_comma),
                        stringResource(id = R.string.data_converter_delimiter_semicolon),
                    ),
                    selectedIndex = if (jsonDelimiter == ";") 1 else 0,
                    onSelected = { index -> jsonDelimiter = if (index == 1) ";" else "," },
                )
                Button(
                    onClick = {
                        runConversion(
                            action = {
                                DataConverterMath.jsonToCsv(jsonInput, jsonDelimiter[0]).output
                            },
                            success = "JSON convertido a CSV.",
                        )
                    },
                    enabled = jsonInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.data_converter_json_to_csv))
                }
            }

            DataConverterMode.UNITS -> {
                val fromUnit = runCatching { DataUnit.valueOf(fromUnitName) }
                    .getOrDefault(DataUnit.MB)
                val toUnit = runCatching { DataUnit.valueOf(toUnitName) }
                    .getOrDefault(DataUnit.MIB)
                OutlinedTextField(
                    value = unitInput,
                    onValueChange = { unitInput = it },
                    label = { Text(text = stringResource(id = R.string.data_converter_value_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                SectionLabel(stringResource(id = R.string.data_converter_from_unit))
                ChoiceChips(
                    labels = DataUnit.entries.map { unit -> unit.label },
                    selectedIndex = DataUnit.entries.indexOf(fromUnit),
                    onSelected = { index -> fromUnitName = DataUnit.entries[index].name },
                )
                SectionLabel(stringResource(id = R.string.data_converter_to_unit))
                ChoiceChips(
                    labels = DataUnit.entries.map { unit -> unit.label },
                    selectedIndex = DataUnit.entries.indexOf(toUnit),
                    onSelected = { index -> toUnitName = DataUnit.entries[index].name },
                )
                val rawValue = unitInput.trim().replace(',', '.').toDoubleOrNull()
                val converted = rawValue?.let { value ->
                    DataConverterMath.convertBytes(value, fromUnit, toUnit)
                }
                val unitOutput = if (converted == null) {
                    ""
                } else {
                    "${DataConverterMath.formatNumber(rawValue)} ${fromUnit.label} = " +
                        "${DataConverterMath.formatNumber(converted)} ${toUnit.label}"
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(id = R.string.data_converter_unit_result),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = unitOutput.ifEmpty {
                                stringResource(id = R.string.data_converter_unit_invalid)
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                            ),
                        )
                    }
                }
                Text(
                    text = stringResource(id = R.string.data_converter_unit_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                warnings = emptyList()
            }

            DataConverterMode.EPOCH -> {
                OutlinedTextField(
                    value = epochInput,
                    onValueChange = { epochInput = it },
                    label = { Text(text = stringResource(id = R.string.data_converter_epoch_label)) },
                    placeholder = { Text(text = "1700000000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        runConversion(
                            action = {
                                val result = DataConverterMath.epochToLocal(epochInput)
                                    ?: throw IllegalArgumentException("Epoch no válido.")
                                "Local: ${result.localText}\nSegundos: ${result.seconds}\nMilisegundos: ${result.millis}"
                            },
                            success = "Epoch convertido a fecha local.",
                        )
                    },
                    enabled = epochInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.data_converter_epoch_to_date))
                }

                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it },
                    label = { Text(text = stringResource(id = R.string.data_converter_date_label)) },
                    placeholder = { Text(text = "2026-12-28 18:30:00") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = {
                        runConversion(
                            action = {
                                val result = DataConverterMath.localToEpoch(dateInput)
                                    ?: throw IllegalArgumentException("Fecha no válida.")
                                "Fecha local: ${result.localText}\nSegundos: ${result.seconds}\nMilisegundos: ${result.millis}"
                            },
                            success = "Fecha local convertida a epoch.",
                        )
                    },
                    enabled = dateInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.data_converter_date_to_epoch))
                }
                Text(
                    text = stringResource(id = R.string.data_converter_epoch_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        message?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (messageIsError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
        }

        warnings.forEach { warning -> WarningCard(text = warning) }

        if (mode != DataConverterMode.UNITS) {
            OutputCard(
                title = stringResource(id = R.string.data_converter_result),
                text = output,
            )
        }
    }
}

private fun DataConverterMode.labelRes(): Int = when (this) {
    DataConverterMode.CSV_TO_JSON -> R.string.data_converter_mode_csv_json
    DataConverterMode.JSON_TO_CSV -> R.string.data_converter_mode_json_csv
    DataConverterMode.UNITS -> R.string.data_converter_mode_units
    DataConverterMode.EPOCH -> R.string.data_converter_mode_epoch
}
