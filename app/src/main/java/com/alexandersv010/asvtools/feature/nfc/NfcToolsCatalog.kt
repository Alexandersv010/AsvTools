package com.alexandersv010.asvtools.feature.nfc

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.NfcReaderRoute

/** Identidad estable de cada herramienta de la sección NFC. */
enum class NfcToolId {
    READER,
    WRITER,
    EMULATOR,
}

/**
 * Una herramienta NFC.
 *
 * [route] es null mientras no exista: la tarjeta se pinta atenuada como
 * «Próximamente» y no navega a ninguna pantalla vacía.
 */
data class NfcTool(
    val id: NfcToolId,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector,
    val route: Any? = null,
) {
    val isAvailable: Boolean get() = route != null
}

/**
 * Catálogo de la sección «NFC».
 *
 * El lector está disponible en esta pieza; el escritor y el emulador llegarán
 * en las siguientes y se anuncian sin abrir pantallas falsas.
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
        ),
        NfcTool(
            id = NfcToolId.EMULATOR,
            titleRes = R.string.tool_nfc_emulator_title,
            descriptionRes = R.string.tool_nfc_emulator_description,
            icon = Icons.Outlined.Smartphone,
        ),
    )
}
