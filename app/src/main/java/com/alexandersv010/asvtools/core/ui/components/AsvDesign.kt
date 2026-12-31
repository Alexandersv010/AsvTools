package com.alexandersv010.asvtools.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card as M3Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton as M3FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton as M3OutlinedButton
import androidx.compose.material3.OutlinedCard as M3OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold as M3Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton as M3TextButton
import androidx.compose.material3.TopAppBar as M3TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardElevation
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.TopAppBarDefaults as M3TopAppBarDefaults
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import android.widget.Toast
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.LocalAppTheme
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.ThemeMode
import com.alexandersv010.asvtools.core.theme.sectionAccent
import com.alexandersv010.asvtools.core.tools.HubCatalog
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import com.alexandersv010.asvtools.core.tools.ToolSectionMapper
import com.alexandersv010.asvtools.core.tools.sectionIntroRes
import androidx.compose.material3.contentColorFor

/**
 * Sistema visual común de las herramientas de AsvTools.
 *
 * Repite los tokens del hub: tarjetas suaves sin sombra, esquinas redondeadas,
 * cabecera teñida con el color de la sección, tipografía y márgenes iguales.
 * Las pantallas pueden usar los componentes con nombre `Asv...` o los
 * envoltorios `Scaffold`, `TopAppBar`, `Card`, `OutlinedCard`, `Button`,
 * `OutlinedButton`, `FilledTonalButton` y `TextButton`, que conservan la firma
 * de Material 3 y aplican estos valores por defecto.
 */

/** Sección activa; la fija [AsvToolScaffold] o se deduce de la ruta actual. */
val LocalAsvToolSection = staticCompositionLocalOf<ToolId?> { null }

/** Permite apagar la franja de sección en pantallas especiales. */
val LocalAsvToolHeaderEnabled = staticCompositionLocalOf { true }

@Composable
private fun asvCardShape(): Shape = when (LocalAppTheme.current) {
    ThemeMode.SERENO -> RoundedCornerShape(Radius.medium)
    else -> RoundedCornerShape(Radius.group)
}

@Composable
private fun asvCardColors(): CardColors = CardDefaults.cardColors(
    containerColor = if (LocalAppTheme.current == ThemeMode.SERENO) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    },
    contentColor = MaterialTheme.colorScheme.onSurface,
)

@Composable
private fun asvCardElevation(): CardElevation = CardDefaults.cardElevation(
    defaultElevation = if (LocalAppTheme.current == ThemeMode.LUZ) 2.dp else 0.dp,
)

/** Borde de tarjeta: sombra y filo claro en Luz, brillo sutil en Cristal, nada en Sereno. */
@Composable
private fun asvCardBorder(): BorderStroke? = when (LocalAppTheme.current) {
    ThemeMode.LUZ -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ThemeMode.CRISTAL -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ThemeMode.SERENO -> null
}

@Composable
private fun asvOutlinedCardBorder(): BorderStroke = when (LocalAppTheme.current) {
    ThemeMode.LUZ -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ThemeMode.CRISTAL -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ThemeMode.SERENO -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun asvOutlinedCardColors(): CardColors = CardDefaults.outlinedCardColors(
    containerColor = if (LocalAppTheme.current == ThemeMode.SERENO) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    },
    contentColor = MaterialTheme.colorScheme.onSurface,
)

/**
 * Cuadro de icono con el acento de la sección.
 *
 * Luz: fondo pastel suave. Cristal: fondo radial con un poco de brillo y un
 * filo tenue. Sereno: círculo limpio, sin tarjeta.
 */
@Composable
fun AsvIconBadge(
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    contentDescription: String? = null,
) {
    val theme = LocalAppTheme.current
    val shape = if (theme == ThemeMode.SERENO) {
        CircleShape
    } else {
        RoundedCornerShape(Radius.small)
    }
    val background: Brush? = if (theme == ThemeMode.CRISTAL) {
        Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.40f), accent.copy(alpha = 0.13f)),
        )
    } else {
        null
    }
    val badgeModifier = modifier
        .size(size)
        .clip(shape)
        .then(
            if (background != null) {
                Modifier.background(background)
            } else {
                Modifier.background(
                    accent.copy(alpha = if (theme == ThemeMode.LUZ) 0.12f else 0.16f),
                )
            },
        )
        .then(
            if (theme == ThemeMode.CRISTAL) {
                Modifier.border(1.dp, accent.copy(alpha = 0.22f), shape)
            } else {
                Modifier
            },
        )
    Box(modifier = badgeModifier, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accent,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Sección de la herramienta visible según la ruta de navegación actual. */
@Composable
fun rememberCurrentToolSection(): ToolId? {
    val explicit = LocalAsvToolSection.current
    if (explicit != null) return explicit
    val owner: ViewModelStoreOwner? = LocalViewModelStoreOwner.current
    val route = (owner as? NavBackStackEntry)?.destination?.route
    return ToolSectionMapper.sectionForRoute(route)
}

/** Franja compacta con el icono y la frase corta de la sección. */
@Composable
fun AsvSectionStrip(
    section: ToolId,
    modifier: Modifier = Modifier,
) {
    val tool = ToolRegistry.tools.firstOrNull { item -> item.id == section }
    val accent = sectionAccent(section)
    val theme = LocalAppTheme.current
    val row: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(
                horizontal = if (theme == ThemeMode.SERENO) Spacing.xs else Spacing.md,
                vertical = Spacing.sm,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tool != null) {
                AsvIconBadge(
                    icon = tool.icon,
                    accent = accent,
                    size = 36.dp,
                    iconSize = 20.dp,
                )
            }
            Spacer(modifier = Modifier.width(Spacing.md))
            Text(
                text = stringResource(id = sectionIntroRes(section)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
    if (theme == ThemeMode.SERENO) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        ) {
            row()
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            shape = RoundedCornerShape(Radius.group),
            color = if (theme == ThemeMode.CRISTAL) {
                accent.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = asvCardBorder(),
            shadowElevation = if (theme == ThemeMode.LUZ) 1.dp else 0.dp,
        ) {
            row()
        }
    }
}

/** Tarjeta grande de sección, como la del hub, para índices y portadas. */
@Composable
fun AsvSectionHero(
    section: ToolId,
    modifier: Modifier = Modifier,
) {
    val tool = ToolRegistry.tools.firstOrNull { item -> item.id == section }
    val accent = sectionAccent(section)
    val theme = LocalAppTheme.current
    val row: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tool != null) {
                AsvIconBadge(
                    icon = tool.icon,
                    accent = accent,
                    size = 56.dp,
                    iconSize = 30.dp,
                )
            }
            Spacer(modifier = Modifier.size(Spacing.md))
            Text(
                text = stringResource(id = sectionIntroRes(section)),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
        }
    }
    if (theme == ThemeMode.SERENO) {
        Column(modifier = modifier.fillMaxWidth()) {
            row()
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
    } else {
        Card(modifier = modifier.fillMaxWidth()) {
            row()
        }
    }
}

/** Armazón común de una herramienta, con sección explícita. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsvToolScaffold(
    toolId: ToolId,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    header: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    contentWindowInsets: androidx.compose.foundation.layout.WindowInsets =
        ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    CompositionLocalProvider(
        LocalAsvToolSection provides toolId,
        LocalAsvToolHeaderEnabled provides header,
    ) {
        Scaffold(
            modifier = modifier,
            topBar = {
                TopAppBar(
                    title = { Text(text = title) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(id = R.string.action_back),
                            )
                        }
                    },
                    actions = actions,
                )
            },
            floatingActionButton = floatingActionButton,
            bottomBar = bottomBar,
            snackbarHost = snackbarHost,
            contentWindowInsets = contentWindowInsets,
            content = content,
        )
    }
}

/** Variante con columna con scroll y márgenes iguales en todas las herramientas. */
@Composable
fun AsvToolColumnScaffold(
    toolId: ToolId,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    header: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    AsvToolScaffold(
        toolId = toolId,
        title = title,
        onBack = onBack,
        modifier = modifier,
        header = header,
        actions = actions,
        snackbarHost = snackbarHost,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = Spacing.lg, top = Spacing.xs, end = Spacing.lg, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            content = content,
        )
    }
}

/** Envoltorio de Scaffold con el fondo y la franja de sección del hub. */
@Composable
fun Scaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    containerColor: Color = Color.Transparent,
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    contentWindowInsets: androidx.compose.foundation.layout.WindowInsets =
        ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    val section = rememberCurrentToolSection()
    val showHeader = LocalAsvToolHeaderEnabled.current
    M3Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                topBar()
                if (showHeader && section != null) {
                    AsvSectionStrip(section = section)
                }
            }
        },
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        containerColor = containerColor,
        contentColor = contentColor,
        contentWindowInsets = contentWindowInsets,
        content = content,
    )
}

/** Envoltorio de TopAppBar con el fondo del tema y sin sombra. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    expandedHeight: Dp = M3TopAppBarDefaults.TopAppBarExpandedHeight,
    windowInsets: androidx.compose.foundation.layout.WindowInsets =
        M3TopAppBarDefaults.windowInsets,
    colors: TopAppBarColors = M3TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = Color.Transparent,
    ),
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    M3TopAppBar(
        title = title,
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        expandedHeight = expandedHeight,
        windowInsets = windowInsets,
        colors = colors,
        scrollBehavior = scrollBehavior,
    )
}

/** Tarjeta suave del hub, con ambas firmas de Material 3. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = asvCardShape(),
    colors: CardColors = asvCardColors(),
    elevation: CardElevation = asvCardElevation(),
    border: BorderStroke? = asvCardBorder(),
    content: @Composable ColumnScope.() -> Unit,
) {
    M3Card(
        modifier = modifier,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        content = content,
    )
}

@Composable
fun Card(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = asvCardShape(),
    colors: CardColors = asvCardColors(),
    elevation: CardElevation = asvCardElevation(),
    border: BorderStroke? = asvCardBorder(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    M3Card(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        interactionSource = interactionSource,
        content = content,
    )
}

/** Tarjeta con borde suave, alineada con los tokens del hub. */
@Composable
fun OutlinedCard(
    modifier: Modifier = Modifier,
    shape: Shape = asvCardShape(),
    colors: CardColors = asvOutlinedCardColors(),
    elevation: CardElevation = asvCardElevation(),
    border: BorderStroke = asvOutlinedCardBorder(),
    content: @Composable ColumnScope.() -> Unit,
) {
    M3OutlinedCard(
        modifier = modifier,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        content = content,
    )
}

@Composable
fun OutlinedCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = asvCardShape(),
    colors: CardColors = asvOutlinedCardColors(),
    elevation: CardElevation = asvCardElevation(),
    border: BorderStroke = asvOutlinedCardBorder(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    M3OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        interactionSource = interactionSource,
        content = content,
    )
}

private val AsvButtonShape = RoundedCornerShape(Radius.medium)

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = AsvButtonShape,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    M3Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = AsvButtonShape,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ),
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    M3OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = shape,
        colors = colors,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = AsvButtonShape,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ),
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    M3FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = AsvButtonShape,
    colors: ButtonColors = ButtonDefaults.textButtonColors(
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ),
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    M3TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = colors,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

/** Botón principal con texto e icono opcional, a lo ancho si se pide. */
@Composable
fun AsvPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
        }
        Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Botón secundario con el mismo tamaño y radio que el principal. */
@Composable
fun AsvSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
        }
        Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Campo de texto con el radio y los márgenes del hub. */
@Composable
fun AsvToolTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    isError: Boolean = false,
    supportingText: String? = null,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    textStyle: androidx.compose.ui.text.TextStyle = LocalTextStyle.current,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        placeholder = placeholder?.let { text -> { Text(text = text) } },
        leadingIcon = leadingIcon?.let { icon -> { Icon(icon, contentDescription = null) } },
        supportingText = supportingText?.let { text -> { Text(text = text) } },
        isError = isError,
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        textStyle = textStyle,
        shape = RoundedCornerShape(Radius.medium),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Chip de selección con la forma del hub. */
@Composable
fun AsvChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = { Text(text = label) },
        shape = RoundedCornerShape(Radius.small),
        modifier = modifier,
    )
}

/** Tarjeta de resultado con título y acciones opcionales. */
@Composable
fun AsvResultCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    accent: Color? = null,
    action: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (accent != null) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(accent),
                        )
                        Spacer(modifier = Modifier.width(Spacing.sm))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    action()
                }
            }
            content()
        }
    }
}

/** Fila de acciones para copiar y compartir un resultado. */
@Composable
fun AsvCopyShareRow(
    text: String,
    modifier: Modifier = Modifier,
    onShare: (() -> Unit)? = null,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val copiedMessage = stringResource(id = R.string.text_tools_copied)
    val copyLabel = stringResource(id = R.string.text_tools_copy)
    val shareLabel = stringResource(id = R.string.action_share)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                clipboard.setText(AnnotatedString(text))
                Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
            },
            enabled = text.isNotEmpty(),
        ) {
            Icon(imageVector = Icons.Outlined.ContentCopy, contentDescription = copyLabel)
        }
        if (onShare != null) {
            AsvSecondaryButton(
                text = shareLabel,
                onClick = onShare,
                enabled = text.isNotEmpty(),
                icon = Icons.Outlined.Share,
            )
        }
    }
}

/** Estado vacío con icono opcional, centrado y con el texto del hub. */
@Composable
fun AsvEmptyState(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xl, horizontal = Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(Radius.medium))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            AsvSecondaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

/** Carga con texto corto opcional. */
@Composable
fun AsvLoading(
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.lg),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        if (text != null) {
            Spacer(modifier = Modifier.width(Spacing.md))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Error corto, con reintento opcional. */
@Composable
fun AsvErrorState(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    retryLabel: String = stringResource(id = R.string.action_retry),
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.medium),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                )
            }
            if (onRetry != null) {
                AsvSecondaryButton(text = retryLabel, onClick = onRetry)
            }
        }
    }
}

/** Forma de las hojas inferiores: redondeada arriba, algo más contenida en Sereno. */
@Composable
fun asvSheetShape(): Shape = RoundedCornerShape(
    topStart = if (LocalAppTheme.current == ThemeMode.SERENO) Radius.group else Radius.large,
    topEnd = if (LocalAppTheme.current == ThemeMode.SERENO) Radius.group else Radius.large,
)

/** Fondo de las hojas inferiores según el tema (blanco, translúcido u oscuro plano). */
@Composable
fun asvSheetContainerColor(): Color = MaterialTheme.colorScheme.surfaceContainerLow

/** Hoja de ajustes común, con título y contenido con scroll. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsvSettingsSheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = sheetState,
        shape = asvSheetShape(),
        containerColor = asvSheetContainerColor(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}
