package com.alexandersv010.asvtools.feature.security

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.AppDetailRoute
import com.alexandersv010.asvtools.core.navigation.FileHashRoute
import com.alexandersv010.asvtools.core.navigation.LinkAnalysisRoute
import com.alexandersv010.asvtools.core.navigation.RootDetectionRoute
import com.alexandersv010.asvtools.core.navigation.SecurityAuditRoute
import com.alexandersv010.asvtools.core.navigation.SecurityHistoryRoute
import com.alexandersv010.asvtools.core.navigation.SecuritySignaturesRoute
import com.alexandersv010.asvtools.core.navigation.StegoHideRoute
import com.alexandersv010.asvtools.core.tools.CatalogGroup
import com.alexandersv010.asvtools.core.tools.CatalogTool

/** Identidad estable de cada herramienta de «Seguridad práctica». */
enum class SecurityToolId {
    AUDIT,
    APP_INFO,
    SIGNATURES,
    LINK,
    FILE_HASH,
    HISTORY,
    ROOT_DETECTION,
    STEGANOGRAPHY,
}

/** Una herramienta de la sección. */
data class SecurityTool(
    val id: SecurityToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any,
) : CatalogTool

/** Grupo de herramientas de «Seguridad práctica». */
data class SecurityGroup(
    @StringRes override val titleRes: Int,
    override val tools: List<SecurityTool>,
) : CatalogGroup

/** Catálogo de la sección, en el orden de la pantalla índice. */
object SecurityCatalog {

    val groups: List<SecurityGroup> = listOf(
        SecurityGroup(
            titleRes = R.string.security_group_apps,
            tools = listOf(
                SecurityTool(
                    id = SecurityToolId.AUDIT,
                    titleRes = R.string.security_tool_audit_title,
                    descriptionRes = R.string.security_tool_audit_description,
                    icon = Icons.Outlined.Apps,
                    route = SecurityAuditRoute,
                ),
                SecurityTool(
                    id = SecurityToolId.APP_INFO,
                    titleRes = R.string.security_tool_info_title,
                    descriptionRes = R.string.security_tool_info_description,
                    icon = Icons.Outlined.Info,
                    route = AppDetailRoute(packageName = ""),
                ),
                SecurityTool(
                    id = SecurityToolId.SIGNATURES,
                    titleRes = R.string.security_tool_signatures_title,
                    descriptionRes = R.string.security_tool_signatures_description,
                    icon = Icons.Outlined.Fingerprint,
                    route = SecuritySignaturesRoute,
                ),
            ),
        ),
        SecurityGroup(
            titleRes = R.string.security_group_files,
            tools = listOf(
                SecurityTool(
                    id = SecurityToolId.LINK,
                    titleRes = R.string.security_tool_link_title,
                    descriptionRes = R.string.security_tool_link_description,
                    icon = Icons.Outlined.Link,
                    route = LinkAnalysisRoute,
                ),
                SecurityTool(
                    id = SecurityToolId.FILE_HASH,
                    titleRes = R.string.security_tool_hash_title,
                    descriptionRes = R.string.security_tool_hash_description,
                    icon = Icons.Outlined.InsertDriveFile,
                    route = FileHashRoute,
                ),
                SecurityTool(
                    id = SecurityToolId.HISTORY,
                    titleRes = R.string.security_tool_history_title,
                    descriptionRes = R.string.security_tool_history_description,
                    icon = Icons.Outlined.History,
                    route = SecurityHistoryRoute,
                ),
                SecurityTool(
                    id = SecurityToolId.ROOT_DETECTION,
                    titleRes = R.string.security_tool_root_title,
                    descriptionRes = R.string.security_tool_root_description,
                    icon = Icons.Outlined.Security,
                    route = RootDetectionRoute,
                ),
                SecurityTool(
                    id = SecurityToolId.STEGANOGRAPHY,
                    titleRes = R.string.security_tool_stego_title,
                    descriptionRes = R.string.security_tool_stego_description,
                    icon = Icons.Outlined.VisibilityOff,
                    route = StegoHideRoute,
                ),
            ),
        ),
    )

    val tools: List<SecurityTool> = groups.flatMap { group -> group.tools }
}
