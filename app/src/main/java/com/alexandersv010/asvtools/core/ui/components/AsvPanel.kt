package com.alexandersv010.asvtools.core.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.sectionAccent
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.feature.hub.HubViewModel
import com.alexandersv010.asvtools.feature.hub.favoriteNoticeText

/**
 * Acento de las pantallas con «Panel único con modos».
 *
 * Texto y datos y Cálculo y medida usan los colores de la maqueta; las demás
 * secciones conservan el color de sección del hub.
 */
@Composable
fun panelAccent(section: ToolId): Color = when (section) {
    ToolId.TEXT_TOOLS -> Color(0xFF9C8CFF)
    ToolId.CALC_MEASURE -> Color(0xFF48C6E8)
    else -> sectionAccent(section)
}

/** Texto oscuro o blanco según el brillo del acento, para que siempre se lea. */
fun onPanelAccent(accent: Color): Color =
    if (accent.luminance() > 0.32f) Color(0xFF12151A) else Color.White

/** Clave estable del hub para una herramienta de una sección. */
fun hubToolKey(section: ToolId, titleRes: Int): String = "${section.name}:$titleRes"

/**
 * Cabecera del panel: volver, punto del color de la sección, título y, a la
 * derecha, estrella de favorita y engranaje de ajustes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsvPanelScaffold(
    toolId: ToolId,
    title: String,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    favoriteKey: String? = null,
    snackbarHost: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val accent = panelAccent(toolId)
    val favorite = rememberPanelFavorite(favoriteKey)
    CompositionLocalProvider(
        LocalAsvToolSection provides toolId,
        LocalAsvToolHeaderEnabled provides false,
    ) {
        Scaffold(
            modifier = modifier,
            snackbarHost = snackbarHost,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(id = R.string.action_back),
                            )
                        }
                    },
                    actions = {
                        actions()
                        if (favoriteKey != null) {
                            IconButton(onClick = favorite.onToggle) {
                                Icon(
                                    imageVector = if (favorite.isFavorite) {
                                        Icons.Filled.Star
                                    } else {
                                        Icons.Outlined.StarBorder
                                    },
                                    contentDescription = stringResource(
                                        id = if (favorite.isFavorite) {
                                            R.string.hub_favorite_remove
                                        } else {
                                            R.string.hub_favorite_add
                                        },
                                    ),
                                    tint = if (favorite.isFavorite) {
                                        accent
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(
                                    id = R.string.hub_settings_content_description,
                                ),
                            )
                        }
                    },
                )
            },
            content = content,
        )
    }
}

private data class PanelFavorite(
    val isFavorite: Boolean,
    val onToggle: () -> Unit,
)

@Composable
private fun rememberPanelFavorite(key: String?): PanelFavorite {
    if (key == null) return PanelFavorite(isFavorite = false, onToggle = {})
    val viewModel: HubViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isFavorite = state.favorites.any { favorite -> favorite.key == key }
    return PanelFavorite(
        isFavorite = isFavorite,
        onToggle = {
            val message = favoriteNoticeText(context, state.favorites, key)
            viewModel.toggleFavorite(key)
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        },
    )
}

/** Fila de modos deslizable con chips redondeados; el activo usa el acento. */
@Composable
fun AsvModeChips(
    labels: List<String>,
    selectedIndex: Int,
    accent: Color,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    edgePadding: Dp = 16.dp,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = edgePadding, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { index, label ->
            PillChip(
                label = label,
                selected = index == selectedIndex,
                accent = accent,
                onClick = { onSelected(index) },
                enabled = enabled,
            )
        }
    }
}

/** Chips pequeños para atajos y opciones exclusivas dentro de un panel. */
@Composable
fun AsvQuickChips(
    labels: List<String>,
    selectedIndex: Int,
    accent: Color,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { index, label ->
            PillChip(
                label = label,
                selected = index == selectedIndex,
                accent = accent,
                onClick = { onSelected(index) },
                compact = true,
            )
        }
    }
}

@Composable
private fun PillChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    compact: Boolean = false,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = if (selected) accent else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            selected -> onPanelAccent(accent)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = if (selected) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        },
    ) {
        Text(
            text = label,
            style = if (compact) {
                MaterialTheme.typography.labelMedium
            } else {
                MaterialTheme.typography.labelLarge
            },
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(
                horizontal = if (compact) 12.dp else 16.dp,
                vertical = if (compact) 6.dp else 9.dp,
            ),
        )
    }
}

/** Tarjeta grande y redondeada del panel de trabajo. */
@Composable
fun AsvPanelCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.large),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/** Etiqueta corta en mayúsculas dentro del panel. */
@Composable
fun AsvPanelLabel(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color? = null,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp,
        color = accent ?: MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Separador suave del panel. */
@Composable
fun AsvPanelDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    )
}

/** Fila de acciones del panel: Copiar relleno y botones redondos de compartir y limpiar. */
@Composable
fun AsvPanelActions(
    copyText: String,
    onClear: () -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
    onShare: (() -> Unit)? = null,
    copyEnabled: Boolean = copyText.isNotEmpty(),
    clearEnabled: Boolean = true,
    copiedMessage: String = stringResource(id = R.string.text_tools_copied),
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val copyLabel = stringResource(id = R.string.text_tools_copy)
    val clearLabel = stringResource(id = R.string.text_tools_clear)
    val shareLabel = stringResource(id = R.string.action_share)
    val contentColor = onPanelAccent(accent)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = {
                clipboard.setText(AnnotatedString(copyText))
                Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
            },
            enabled = copyEnabled && copyText.isNotEmpty(),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = contentColor,
                disabledContainerColor = accent.copy(alpha = 0.35f),
                disabledContentColor = contentColor.copy(alpha = 0.55f),
            ),
            contentPadding = PaddingValues(horizontal = 20.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
        ) {
            Text(
                text = copyLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onShare != null) {
            AsvRoundIconButton(
                icon = Icons.Outlined.Share,
                description = shareLabel,
                onClick = onShare,
                enabled = copyEnabled && copyText.isNotEmpty(),
            )
        }
        AsvRoundIconButton(
            icon = Icons.Outlined.Close,
            description = clearLabel,
            onClick = onClear,
            enabled = clearEnabled,
        )
    }
}

/** Botón redondo de icono con borde suave. */
@Composable
fun AsvRoundIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** Tarjeta aparte con opciones que se activan o desactivan con interruptores. */
@Composable
fun AsvOptionsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.large),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            content = content,
        )
    }
}

/** Fila de opción con interruptor. */
@Composable
fun AsvSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = onPanelAccent(accent),
                checkedTrackColor = accent,
                checkedBorderColor = accent,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
    }
}
