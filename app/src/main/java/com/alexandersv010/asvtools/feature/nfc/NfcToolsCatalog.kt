package com.alexandersv010.asvtools.feature.nfc

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.NfcCardReferenceRoute
import com.alexandersv010.asvtools.core.navigation.NfcEmulatorRoute
import com.alexandersv010.asvtools.core.navigation.NfcReaderRoute
import com.alexandersv010.asvtools.core.navigation.NfcWriterRoute

/** Identidad estable de cada herramienta de la sección NFC. */
enum class NfcToolId {
    READER,
    WRITER,
    EMULATOR,
    CARD_REFERENCE,
}

/**
 * Una herramienta NFC.
 *
 * [route] es null mientras no exista: la tarjeta se pinta atenuada como
 * «Próximamente» y no navega a ninguna pantalla vacía.
 */
data class NfcTool(
    val id: NfcToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any? = null,
) : CatalogTool {
    val isAvailable: Boolean get() = route != null
}

/**
 * Catálogo de la sección «NFC».
 *
 * Las tres herramientas están disponibles y cada una abre su propia pantalla.
 */
object NfcToolsCatalog {

    val tools: List<NfcTool> = listOf(
        NfcTool(
            id = NfcToolId.READER,
            titleRes = R.string.tool_nfc_reader_title,
            descriptionRes = R.string.tool_nfc_reader_description,
            icon = Icons.Outlined.Nfc,
            route = NfcReaderRoute,
        ),
        NfcTool(
            id = NfcToolId.WRITER,
            titleRes = R.string.tool_nfc_writer_title,
            descriptionRes = R.string.tool_nfc_writer_description,
            icon = Icons.Outlined.Edit,
            route = NfcWriterRoute,
        ),
        NfcTool(
            id = NfcToolId.EMULATOR,
            titleRes = R.string.tool_nfc_emulator_title,
            descriptionRes = R.string.tool_nfc_emulator_description,
            icon = Icons.Outlined.Smartphone,
            route = NfcEmulatorRoute,
        ),
        NfcTool(
            id = NfcToolId.CARD_REFERENCE,
            titleRes = R.string.tool_nfc_cards_title,
            descriptionRes = R.string.tool_nfc_cards_description,
            icon = Icons.Outlined.CreditCard,
            route = NfcCardReferenceRoute,
        ),
    )
}
