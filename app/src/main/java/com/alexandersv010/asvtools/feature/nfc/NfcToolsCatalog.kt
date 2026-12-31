package com.alexandersv010.asvtools.feature.nfc

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogGroup
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.NfcBatchWriteRoute
import com.alexandersv010.asvtools.core.navigation.NfcCardReferenceRoute
import com.alexandersv010.asvtools.core.navigation.NfcCloneRoute
import com.alexandersv010.asvtools.core.navigation.NfcEmulatorRoute
import com.alexandersv010.asvtools.core.navigation.NfcReaderRoute
import com.alexandersv010.asvtools.core.navigation.NfcWriterRoute

/** Identidad estable de cada herramienta de la sección NFC. */
enum class NfcToolId {
    READER,
    WRITER,
    BATCH_WRITE,
    CLONE,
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

/** Grupo de herramientas de «NFC». */
data class NfcToolsGroup(
    @StringRes override val titleRes: Int,
    override val tools: List<NfcTool>,
) : CatalogGroup

/**
 * Catálogo de la sección «NFC».
 *
 * Las seis herramientas están disponibles y cada una abre su propia pantalla.
 * Las bobinas de filamento viven solo en «Impresoras 3D».
 */
object NfcToolsCatalog {

    val groups: List<NfcToolsGroup> = listOf(
        NfcToolsGroup(
            titleRes = R.string.nfc_tools_group_read,
            tools = listOf(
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
                    id = NfcToolId.BATCH_WRITE,
                    titleRes = R.string.tool_nfc_batch_title,
                    descriptionRes = R.string.tool_nfc_batch_description,
                    icon = Icons.Outlined.Nfc,
                    route = NfcBatchWriteRoute,
                ),
                NfcTool(
                    id = NfcToolId.CLONE,
                    titleRes = R.string.tool_nfc_clone_title,
                    descriptionRes = R.string.tool_nfc_clone_description,
                    icon = Icons.Outlined.ContentCopy,
                    route = NfcCloneRoute,
                ),
            ),
        ),
        NfcToolsGroup(
            titleRes = R.string.nfc_tools_group_explore,
            tools = listOf(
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
            ),
        ),
    )

    val tools: List<NfcTool> = groups.flatMap { group -> group.tools }
}
