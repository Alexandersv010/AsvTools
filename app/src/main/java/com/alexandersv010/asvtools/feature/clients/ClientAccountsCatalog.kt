package com.alexandersv010.asvtools.feature.clients

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.ClientsRoute
import com.alexandersv010.asvtools.core.tools.CatalogTool

/** La herramienta de la sección «Clientes». */
data class ClientAccountsTool(
    override val titleRes: Int,
    override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any,
) : CatalogTool

/**
 * Catálogo de la sección «Clientes».
 *
 * Una sola herramienta: prepara el alta (correo y contraseña), abre la pantalla
 * del sistema y guarda cada cuenta con su Chromecast. La cuenta de Google la
 * crea Alex en esa pantalla; la app no puede ni debe hacerlo.
 */
object ClientAccountsCatalog {

    val tools: List<ClientAccountsTool> = listOf(
        ClientAccountsTool(
            titleRes = R.string.tool_clients_title,
            descriptionRes = R.string.tool_clients_description,
            icon = Icons.Outlined.ManageAccounts,
            route = ClientsRoute,
        ),
    )
}
