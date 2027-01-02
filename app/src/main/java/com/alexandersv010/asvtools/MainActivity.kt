package com.alexandersv010.asvtools

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.core.content.SharedFileInbox
import com.alexandersv010.asvtools.core.navigation.ToolLaunch
import com.alexandersv010.asvtools.core.tasks.TaskToolLaunch
import com.alexandersv010.asvtools.core.theme.AsvToolsTheme
import com.alexandersv010.asvtools.core.ui.AsvToolsApp
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteDispatcher
import com.alexandersv010.asvtools.feature.utilities.alarm.AlarmLaunch
import com.alexandersv010.asvtools.settings.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint

/**
 * Única actividad de la app.
 *
 * Aquí se aplica el tema global: Luz, Cristal o Sereno viene de los ajustes
 * persistentes, así que un cambio en Ajustes se refleja en toda la UI sin
 * reiniciar la actividad.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash nativo: el tema muestra el color semilla y el icono hasta
        // que Compose pinta el primer frame (sin pantalla en blanco).
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Si la app se abrió compartiendo una foto, se abre «Limpiar metadatos».
        // Solo en la creación inicial: tras rotar o recrear no se repite.
        if (savedInstanceState == null) {
            SharedFileInbox.publish(intent)
            // Un atajo o el widget pueden pedir una herramienta concreta.
            notifyUnknownTool(intent)
        }

        setContent {
            // El ViewModel vive en la Activity: el tema se decide antes que la navegación.
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
            val fontScale by settingsViewModel.fontScale.collectAsStateWithLifecycle()

            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = density.density,
                    fontScale = density.fontScale * fontScale,
                ),
            ) {
                AsvToolsTheme(themeMode = themeMode) {
                    AsvToolsApp()
                }
            }
        }
    }

    /**
     * El foreground dispatch del escritor entrega aquí la etiqueta.
     *
     * `singleTop` evita crear otra actividad mientras se espera, así que el
     * Tag llega como intent nuevo y se publica en el flujo del escritor. Un
     * intent de `asvtools://open` no trae etiqueta y se ignora.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        NfcWriteDispatcher.publish(intent)
        SharedFileInbox.publish(intent)
        notifyUnknownTool(intent)
    }

    /** Publica la herramienta pedida y avisa si el id ya no existe. */
    private fun notifyUnknownTool(intent: Intent?) {
        if (AlarmLaunch.publishFromIntent(intent)) return
        if (TaskToolLaunch.publishFromIntent(intent)) return
        if (ToolLaunch.publishFromIntent(intent)) {
            Toast.makeText(this, R.string.widget_tool_unknown, Toast.LENGTH_SHORT).show()
        }
    }
}
