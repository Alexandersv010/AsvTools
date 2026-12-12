package com.alexandersv010.asvtools.feature.health

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.FitnessTestRoute
import com.alexandersv010.asvtools.core.navigation.IntervalTimerRoute
import com.alexandersv010.asvtools.core.navigation.MetronomeRoute
import com.alexandersv010.asvtools.core.navigation.StrengthCalcRoute
import com.alexandersv010.asvtools.core.navigation.StretchingRoute
import com.alexandersv010.asvtools.core.navigation.WorkoutDiaryRoute
import com.alexandersv010.asvtools.core.tools.CatalogTool

/** Una herramienta de «Salud». */
data class HealthTool(
    override val titleRes: Int,
    override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any,
) : CatalogTool

/** Un grupo de la sección, con su título y sus herramientas. */
data class HealthGroup(
    @StringRes val titleRes: Int,
    val tools: List<HealthTool>,
)

/**
 * Catálogo de «Salud».
 *
 * En esta pieza solo el grupo de deporte; alimentación y mente llegan en las
 * siguientes y se añaden aquí sin tocar la navegación.
 */
object HealthCatalog {

    val groups: List<HealthGroup> = listOf(
        HealthGroup(
            titleRes = R.string.health_group_sport,
            tools = listOf(
                HealthTool(
                    titleRes = R.string.health_interval_title,
                    descriptionRes = R.string.health_interval_description,
                    icon = Icons.Outlined.Timer,
                    route = IntervalTimerRoute,
                ),
                HealthTool(
                    titleRes = R.string.health_diary_title,
                    descriptionRes = R.string.health_diary_description,
                    icon = Icons.Outlined.FitnessCenter,
                    route = WorkoutDiaryRoute,
                ),
                HealthTool(
                    titleRes = R.string.health_strength_title,
                    descriptionRes = R.string.health_strength_description,
                    icon = Icons.Outlined.Calculate,
                    route = StrengthCalcRoute,
                ),
                HealthTool(
                    titleRes = R.string.health_metronome_title,
                    descriptionRes = R.string.health_metronome_description,
                    icon = Icons.Outlined.GraphicEq,
                    route = MetronomeRoute,
                ),
                HealthTool(
                    titleRes = R.string.health_fitness_title,
                    descriptionRes = R.string.health_fitness_description,
                    icon = Icons.Outlined.DirectionsRun,
                    route = FitnessTestRoute,
                ),
                HealthTool(
                    titleRes = R.string.health_stretch_title,
                    descriptionRes = R.string.health_stretch_description,
                    icon = Icons.Outlined.SelfImprovement,
                    route = StretchingRoute,
                ),
            ),
        ),
    )

    val tools: List<HealthTool> = groups.flatMap { group -> group.tools }
}
