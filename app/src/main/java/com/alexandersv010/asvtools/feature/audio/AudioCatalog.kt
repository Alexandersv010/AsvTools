package com.alexandersv010.asvtools.feature.audio

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.AudioEmergencyRoute
import com.alexandersv010.asvtools.core.navigation.HearingRangeRoute
import com.alexandersv010.asvtools.core.navigation.MorseRoute
import com.alexandersv010.asvtools.core.navigation.SpectrumRoute
import com.alexandersv010.asvtools.core.navigation.ToneGeneratorRoute

/** Identidad estable de cada herramienta de la sección. */
enum class AudioToolId {
    TONE_GENERATOR,
    EMERGENCY,
    MORSE,
    SPECTRUM,
    HEARING_RANGE,
}

/** Una herramienta de «Audio»; [route] null la pinta como «Próximamente». */
data class AudioTool(
    val id: AudioToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any? = null,
) : CatalogTool {
    val isAvailable: Boolean get() = route != null
}

/** Grupo de herramientas con su título visible. */
data class AudioToolGroup(
    @StringRes val titleRes: Int,
    val tools: List<AudioTool>,
)

/**
 * Catálogo de «Audio».
 *
 * El generador de tonos vivía antes en «Cálculo y medición»; ahora es la
 * primera tarjeta de esta sección, sin duplicar la entrada. Las tres
 * herramientas están disponibles y funcionan sin conexión.
 */
object AudioCatalog {

    val groups: List<AudioToolGroup> = listOf(
        AudioToolGroup(
            titleRes = R.string.audio_tools_group_generators,
            tools = listOf(
                AudioTool(
                    id = AudioToolId.TONE_GENERATOR,
                    titleRes = R.string.audio_tool_tone_title,
                    descriptionRes = R.string.audio_tool_tone_description,
                    icon = Icons.Outlined.MusicNote,
                    route = ToneGeneratorRoute,
                ),
                AudioTool(
                    id = AudioToolId.EMERGENCY,
                    titleRes = R.string.audio_tool_emergency_title,
                    descriptionRes = R.string.audio_tool_emergency_description,
                    icon = Icons.Outlined.NotificationsActive,
                    route = AudioEmergencyRoute,
                ),
            ),
        ),
        AudioToolGroup(
            titleRes = R.string.audio_tools_group_signals,
            tools = listOf(
                AudioTool(
                    id = AudioToolId.MORSE,
                    titleRes = R.string.audio_tool_morse_title,
                    descriptionRes = R.string.audio_tool_morse_description,
                    icon = Icons.Outlined.GraphicEq,
                    route = MorseRoute,
                ),
                AudioTool(
                    id = AudioToolId.SPECTRUM,
                    titleRes = R.string.audio_tool_spectrum_title,
                    descriptionRes = R.string.audio_tool_spectrum_description,
                    icon = Icons.AutoMirrored.Outlined.ShowChart,
                    route = SpectrumRoute,
                ),
                AudioTool(
                    id = AudioToolId.HEARING_RANGE,
                    titleRes = R.string.audio_tool_hearing_title,
                    descriptionRes = R.string.audio_tool_hearing_description,
                    icon = Icons.Outlined.Hearing,
                    route = HearingRangeRoute,
                ),
            ),
        ),
    )
}
