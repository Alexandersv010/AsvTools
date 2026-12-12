package com.alexandersv010.asvtools.feature.system.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.core.theme.AsvToolsTheme
import com.alexandersv010.asvtools.feature.system.shortcuts.FavoritesWidgetProvider
import com.alexandersv010.asvtools.settings.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint

/**
 * Pantalla de configuración de un widget.
 *
 * El lanzador la abre antes de colocar el widget y con una pulsación larga
 * después. Guarda el modo y las herramientas por `appWidgetId` en
 * [WidgetStore], repinta ese widget y devuelve `RESULT_OK`. Si se cancela,
 * devuelve `RESULT_CANCELED` y el lanzador no lo coloca.
 */
@AndroidEntryPoint
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)

        val widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val stored = if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetConfig()
        } else {
            WidgetStore.read(this, widgetId)
        }

        setContent {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
            val fontScale by settingsViewModel.fontScale.collectAsStateWithLifecycle()

            AsvToolsTheme(themeMode = themeMode) {
                WidgetConfigScreen(
                    initialMode = stored.mode,
                    initialTools = stored.tools,
                    onCancel = { finish() },
                    onSave = { mode, tools ->
                        save(widgetId, WidgetConfig(mode = mode, tools = tools))
                    },
                )
            }
        }
    }

    private fun save(widgetId: Int, config: WidgetConfig) {
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        WidgetStore.write(this, widgetId, config)
        FavoritesWidgetProvider.refresh(this, widgetId)
        setResult(
            RESULT_OK,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
        )
        finish()
    }
}
