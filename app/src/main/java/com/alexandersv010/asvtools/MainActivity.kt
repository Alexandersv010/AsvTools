package com.alexandersv010.asvtools

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.core.theme.AsvToolsTheme
import com.alexandersv010.asvtools.core.ui.AsvToolsApp
import com.alexandersv010.asvtools.settings.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint

/**
 * Única actividad de la app.
 *
 * Aquí se aplica el tema global: el modo (claro/oscuro/sistema) viene de los
 * ajustes persistentes, así que un cambio en Ajustes se refleja en toda la UI
 * sin reiniciar la actividad.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash nativo: el tema muestra el color semilla y el icono hasta
        // que Compose pinta el primer frame (sin pantalla en blanco).
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            // El ViewModel vive en la Activity: el tema se decide antes que la navegación.
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()

            AsvToolsTheme(themeMode = themeMode) {
                AsvToolsApp()
            }
        }
    }
}
