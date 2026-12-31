package com.alexandersv010.asvtools.feature.health

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.ActiveBreaksRoute
import com.alexandersv010.asvtools.core.navigation.BreathingRoute
import com.alexandersv010.asvtools.core.navigation.FastingRoute
import com.alexandersv010.asvtools.core.navigation.MeditationRoute
import com.alexandersv010.asvtools.core.navigation.MoodRoute
import com.alexandersv010.asvtools.core.navigation.SleepRoute
import com.alexandersv010.asvtools.core.navigation.WhiteNoiseRoute
import com.alexandersv010.asvtools.core.navigation.FitnessTestRoute
import com.alexandersv010.asvtools.core.navigation.FoodBarcodeRoute
import com.alexandersv010.asvtools.core.navigation.FoodDiaryRoute
import com.alexandersv010.asvtools.core.navigation.IntervalTimerRoute
import com.alexandersv010.asvtools.core.navigation.MacrosRoute
import com.alexandersv010.asvtools.core.navigation.MealPlanRoute
import com.alexandersv010.asvtools.core.navigation.RecipesRoute
import com.alexandersv010.asvtools.core.navigation.ReactionTestRoute
import com.alexandersv010.asvtools.core.navigation.WaterRoute
import com.alexandersv010.asvtools.core.navigation.MetronomeRoute
import com.alexandersv010.asvtools.core.navigation.StrengthCalcRoute
import com.alexandersv010.asvtools.core.navigation.StretchingRoute
import com.alexandersv010.asvtools.core.navigation.WorkoutDiaryRoute
import com.alexandersv010.asvtools.core.tools.CatalogGroup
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
    @StringRes override val titleRes: Int,
    override val tools: List<HealthTool>,
) : CatalogGroup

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
                    titleRes = R.string.health_reaction_title,
                    descriptionRes = R.string.health_reaction_description,
                    icon = Icons.Outlined.TouchApp,
                    route = ReactionTestRoute,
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
                HealthTool(
                    titleRes = R.string.mind_break_title,
                    descriptionRes = R.string.mind_break_description,
                    icon = Icons.Outlined.DirectionsWalk,
                    route = ActiveBreaksRoute,
                ),
            ),
        ),
        HealthGroup(
            titleRes = R.string.health_group_food,
            tools = listOf(
                HealthTool(
                    titleRes = R.string.food_diary_title,
                    descriptionRes = R.string.food_diary_description,
                    icon = Icons.Outlined.Restaurant,
                    route = FoodDiaryRoute,
                ),
                HealthTool(
                    titleRes = R.string.food_macros_title,
                    descriptionRes = R.string.food_macros_description,
                    icon = Icons.Outlined.MonitorWeight,
                    route = MacrosRoute,
                ),
                HealthTool(
                    titleRes = R.string.food_barcode_title,
                    descriptionRes = R.string.food_barcode_description,
                    icon = Icons.Outlined.QrCodeScanner,
                    route = FoodBarcodeRoute,
                ),
                HealthTool(
                    titleRes = R.string.food_water_title,
                    descriptionRes = R.string.food_water_description,
                    icon = Icons.Outlined.WaterDrop,
                    route = WaterRoute,
                ),
                HealthTool(
                    titleRes = R.string.food_plan_title,
                    descriptionRes = R.string.food_plan_description,
                    icon = Icons.Outlined.CalendarMonth,
                    route = MealPlanRoute,
                ),
                HealthTool(
                    titleRes = R.string.food_fasting_title,
                    descriptionRes = R.string.food_fasting_description,
                    icon = Icons.Outlined.Timer,
                    route = FastingRoute,
                ),
                HealthTool(
                    titleRes = R.string.food_recipes_title,
                    descriptionRes = R.string.food_recipes_description,
                    icon = Icons.Outlined.MenuBook,
                    route = RecipesRoute,
                ),
            ),
        ),
        HealthGroup(
            titleRes = R.string.health_group_mind,
            tools = listOf(
                HealthTool(
                    titleRes = R.string.mind_breathing_title,
                    descriptionRes = R.string.mind_breathing_description,
                    icon = Icons.Outlined.Air,
                    route = BreathingRoute,
                ),
                HealthTool(
                    titleRes = R.string.mind_meditation_title,
                    descriptionRes = R.string.mind_meditation_description,
                    icon = Icons.Outlined.SelfImprovement,
                    route = MeditationRoute,
                ),
                HealthTool(
                    titleRes = R.string.mind_mood_title,
                    descriptionRes = R.string.mind_mood_description,
                    icon = Icons.Outlined.Mood,
                    route = MoodRoute,
                ),
                HealthTool(
                    titleRes = R.string.mind_noise_title,
                    descriptionRes = R.string.mind_noise_description,
                    icon = Icons.Outlined.GraphicEq,
                    route = WhiteNoiseRoute,
                ),
                HealthTool(
                    titleRes = R.string.mind_sleep_title,
                    descriptionRes = R.string.mind_sleep_description,
                    icon = Icons.Outlined.Bedtime,
                    route = SleepRoute,
                ),
            ),
        ),
    )

    val tools: List<HealthTool> = groups.flatMap { group -> group.tools }
}
