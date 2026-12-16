package com.alexandersv010.asvtools.feature.clients

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.ClientVisitsRoute
import com.alexandersv010.asvtools.core.navigation.ClientsRoute
import com.alexandersv010.asvtools.core.navigation.DeliveryModeRoute
import com.alexandersv010.asvtools.core.navigation.QuotesRoute
import com.alexandersv010.asvtools.core.navigation.RemindersRoute
import com.alexandersv010.asvtools.core.tools.CatalogTool

/** Una herramienta de la sección «Clientes». */
data class ClientAccountsTool(
    override val titleRes: Int,
    override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any,
) : CatalogTool

/**
 * Catálogo de la sección «Clientes».
 *
 * Cuatro herramientas para el trabajo puerta a puerta: preparar el alta de la
 * cuenta, el asistente de entrega del Chromecast, las visitas de cada ficha y
 * los recordatorios sueltos. La cuenta de Google la crea Alex en la pantalla
 * del sistema; la app no puede ni debe hacerlo.
 */
object ClientAccountsCatalog {

    val tools: List<ClientAccountsTool> = listOf(
        ClientAccountsTool(
            titleRes = R.string.tool_clients_title,
            descriptionRes = R.string.tool_clients_description,
            icon = Icons.Outlined.ManageAccounts,
            route = ClientsRoute,
        ),
        ClientAccountsTool(
            titleRes = R.string.tool_delivery_title,
            descriptionRes = R.string.tool_delivery_description,
            icon = Icons.Outlined.Cast,
            route = DeliveryModeRoute,
        ),
        ClientAccountsTool(
            titleRes = R.string.tool_client_visits_title,
            descriptionRes = R.string.tool_client_visits_description,
            icon = Icons.AutoMirrored.Outlined.EventNote,
            route = ClientVisitsRoute,
        ),
        ClientAccountsTool(
            titleRes = R.string.tool_reminders_title,
            descriptionRes = R.string.tool_reminders_description,
            icon = Icons.Outlined.NotificationsActive,
            route = RemindersRoute,
        ),
        ClientAccountsTool(
            titleRes = R.string.tool_quotes_title,
            descriptionRes = R.string.tool_quotes_description,
            icon = Icons.Outlined.ReceiptLong,
            route = QuotesRoute,
        ),
    )
}
