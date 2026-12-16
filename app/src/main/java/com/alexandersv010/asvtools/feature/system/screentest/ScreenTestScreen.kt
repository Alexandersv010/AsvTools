package com.alexandersv010.asvtools.feature.system.screentest

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.alexandersv010.asvtools.R

/**
 * Test de pantalla completo.
 *
 * Primero seis colores planos (rojo, verde, azul, blanco, negro y gris) para
 * ver píxeles muertos y uniformidad; luego una prueba multitáctil. Mientras
 * dura, la pantalla va inmersiva y al brillo máximo; al salir se restauran el
 * brillo y las barras.
 */
@Composable
fun ScreenTestScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var colorIndex by rememberSaveable { mutableIntStateOf(0) }
    var inMultitouch by rememberSaveable { mutableStateOf(false) }
    var touchState by remember { mutableStateOf(TouchState()) }
    var positions by remember { mutableStateOf<Map<Long, Offset>>(emptyMap()) }

    KeepScreenBrightAndImmersive()

    val background = if (inMultitouch) Color(0xFF101010) else Color(SCREEN_TEST_COLORS[colorIndex])
    val onBackground = if (inMultitouch || !isLightColor(SCREEN_TEST_COLORS[colorIndex])) {
        Color.White
    } else {
        Color.Black
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .then(
                if (inMultitouch) {
                    Modifier.pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { change -> change.pressed }
                                positions = pressed.associate { change ->
                                    change.id.value to change.position
                                }
                                touchState = touchState.withPointers(
                                    pressed.map { change -> change.id.value }.toSet(),
                                )
                                event.changes.forEach { change -> change.consume() }
                            }
                        }
                    }
                } else {
                    Modifier.clickable {
                        val next = nextColorIndex(colorIndex)
                        if (next == null) {
                            inMultitouch = true
                            touchState = TouchState()
                        } else {
                            colorIndex = next
                        }
                    }
                },
            ),
    ) {
        if (inMultitouch) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                positions.forEach { (_, position) ->
                    drawCircle(
                        color = Color(0xFF00E676),
                        radius = 48.dp.toPx(),
                        center = position,
                    )
                }
            }
        }

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(id = R.string.screen_test_exit),
                tint = onBackground,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (inMultitouch) {
                Text(
                    text = stringResource(
                        id = R.string.screen_test_touch_count,
                        touchState.activePointers.size,
                        touchState.maxPointers,
                    ),
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(id = R.string.screen_test_touch_hint),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalButton(
                        onClick = { touchState = TouchState() },
                    ) {
                        Text(text = stringResource(id = R.string.screen_test_reset))
                    }
                    Button(onClick = onBack) {
                        Text(text = stringResource(id = R.string.screen_test_exit))
                    }
                }
            } else {
                Text(
                    text = stringResource(id = R.string.screen_test_color_hint),
                    color = onBackground,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(
                        id = R.string.screen_test_progress,
                        colorIndex + 1,
                        SCREEN_TEST_COLORS.size,
                    ),
                    color = onBackground,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** Brillo al máximo y pantalla inmersiva mientras dura el test. */
@Composable
private fun KeepScreenBrightAndImmersive() {
    val context = LocalContext.current
    val view = LocalView.current

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousBrightness = window?.attributes?.screenBrightness
        val previousBehavior = controller?.systemBarsBehavior

        window?.let { current ->
            current.attributes = current.attributes.apply { screenBrightness = 1f }
        }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            window?.let { current ->
                current.attributes = current.attributes.apply {
                    screenBrightness =
                        previousBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
            controller?.systemBarsBehavior = previousBehavior
                ?: WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
