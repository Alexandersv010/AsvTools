package com.alexandersv010.asvtools.feature.health.food

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material3.AssistChip
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.feature.codes.scanner.BarcodeCameraPreview
import com.alexandersv010.asvtools.feature.codes.scanner.BarcodeFormats
import kotlinx.coroutines.delay

/** Lector de código de barras de alimentos con base local. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodBarcodeScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FoodBarcodeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var torchOn by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasPermission = granted },
    )

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    androidx.compose.material3.Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.food_barcode_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (uiState.scanning && hasPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                ) {
                    BarcodeCameraPreview(
                        torchOn = torchOn,
                        formats = BarcodeFormats.all,
                        onBarcode = { scan -> viewModel.onBarcode(scan.text) },
                        onError = viewModel::noCamera,
                        modifier = Modifier.fillMaxSize(),
                    )
                    IconButton(
                        onClick = { torchOn = !torchOn },
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        Icon(
                            imageVector = if (torchOn) {
                                Icons.Outlined.FlashOff
                            } else {
                                Icons.Outlined.FlashOn
                            },
                            contentDescription = stringResource(id = R.string.food_barcode_torch),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    uiState.scanning -> {
                        Text(
                            text = if (hasPermission) {
                                stringResource(id = R.string.food_barcode_scanning)
                            } else {
                                stringResource(id = R.string.food_barcode_no_permission)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        ManualBarcodeField(onLookup = viewModel::manualLookup)
                    }

                    uiState.product == null -> NewProductForm(
                        barcode = uiState.barcode,
                        onSave = viewModel::saveProduct,
                        onScanAgain = viewModel::scanAgain,
                    )

                    else -> ProductCard(
                        product = uiState.product!!,
                        grams = uiState.grams,
                        slot = uiState.slot,
                        onGrams = viewModel::setGrams,
                        onSlot = viewModel::setSlot,
                        onAddDiary = viewModel::addToDiary,
                        onAddShopping = viewModel::addToShopping,
                        onScanAgain = viewModel::scanAgain,
                    )
                }

                uiState.notice?.let { notice ->
                    val text = when (notice) {
                        FoodNotice.SAVED -> stringResource(id = R.string.food_barcode_saved)
                        FoodNotice.ADDED_DIARY -> stringResource(id = R.string.food_barcode_added_diary)
                        FoodNotice.ADDED_SHOPPING ->
                            stringResource(id = R.string.food_barcode_added_shopping)
                        FoodNotice.NOT_FOUND ->
                            stringResource(id = R.string.food_barcode_not_found, uiState.barcode)
                        FoodNotice.NO_CAMERA -> stringResource(id = R.string.food_barcode_no_camera)
                    }
                    Notice(text = text)
                    LaunchedEffect(notice) {
                        delay(3_000)
                        viewModel.clearNotice()
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualBarcodeField(onLookup: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = code,
            onValueChange = { text -> code = text.filter(Char::isDigit) },
            label = { Text(text = stringResource(id = R.string.food_barcode_manual)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        Button(onClick = { onLookup(code) }, enabled = code.length >= 6) {
            Text(text = stringResource(id = R.string.food_barcode_search))
        }
    }
}

@Composable
private fun NewProductForm(
    barcode: String,
    onSave: (String, Int, Double, Double, Double) -> Unit,
    onScanAgain: () -> Unit,
) {
    var nombre by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var prot by remember { mutableStateOf("") }
    var gras by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.food_barcode_new_title, barcode),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(id = R.string.food_barcode_per_100),
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text(text = stringResource(id = R.string.food_field_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = kcal,
                onValueChange = { kcal = it.filter(Char::isDigit) },
                label = { Text(text = stringResource(id = R.string.food_field_kcal)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MacroField(prot, { prot = it }, stringResource(id = R.string.food_field_protein))
                MacroField(gras, { gras = it }, stringResource(id = R.string.food_field_fat))
                MacroField(carbs, { carbs = it }, stringResource(id = R.string.food_field_carbs))
            }
            Button(
                onClick = {
                    onSave(
                        nombre,
                        kcal.toIntOrNull() ?: 0,
                        prot.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        gras.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        carbs.replace(',', '.').toDoubleOrNull() ?: 0.0,
                    )
                },
                enabled = nombre.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.food_barcode_save_product))
            }
            OutlinedButton(onClick = onScanAgain, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(id = R.string.food_barcode_scan_again))
            }
        }
    }
}

@Composable
private fun ProductCard(
    product: FoodProduct,
    grams: String,
    slot: MealSlot,
    onGrams: (String) -> Unit,
    onSlot: (MealSlot) -> Unit,
    onAddDiary: () -> Unit,
    onAddShopping: () -> Unit,
    onScanAgain: () -> Unit,
) {
    val portion = (grams.replace(',', '.').toDoubleOrNull() ?: 100.0) / 100.0
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = product.nombre, style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(
                    id = R.string.food_barcode_product_macros,
                    (product.calorias * portion).toInt(),
                    NutritionMath.formatGrams(product.proteinas * portion),
                    NutritionMath.formatGrams(product.grasas * portion),
                    NutritionMath.formatGrams(product.carbohidratos * portion),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(
                value = grams,
                onValueChange = { text -> onGrams(text.filter { it.isDigit() || it == ',' }) },
                label = { Text(text = stringResource(id = R.string.food_field_grams)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(id = R.string.food_barcode_slot),
                style = MaterialTheme.typography.labelLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MealSlot.entries.forEach { option ->
                    AssistChip(
                        onClick = { onSlot(option) },
                        label = {
                            Text(
                                text = mealLabel(option),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        leadingIcon = if (slot == option) {
                            { Text(text = "✓") }
                        } else {
                            null
                        },
                    )
                }
            }
            Button(onClick = onAddDiary, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(id = R.string.food_barcode_add_diary))
            }
            OutlinedButton(onClick = onAddShopping, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(id = R.string.food_barcode_add_shopping))
            }
            OutlinedButton(onClick = onScanAgain, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(id = R.string.food_barcode_scan_again))
            }
        }
    }
}

@Composable
internal fun mealLabel(slot: MealSlot): String = when (slot) {
    MealSlot.BREAKFAST -> stringResource(id = R.string.food_meal_short_breakfast)
    MealSlot.LUNCH -> stringResource(id = R.string.food_meal_short_lunch)
    MealSlot.DINNER -> stringResource(id = R.string.food_meal_short_dinner)
    MealSlot.SNACK -> stringResource(id = R.string.food_meal_short_snack)
}
