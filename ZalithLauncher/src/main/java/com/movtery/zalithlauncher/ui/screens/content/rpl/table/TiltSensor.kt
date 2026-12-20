package com.movtery.zalithlauncher.ui.screens.content.rpl.table

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs

/**
 * Inclinação do aparelho, já normalizada para -1..1 nos dois eixos da TELA
 * (x: esquerda/direita, y: frente/trás), seja em paisagem ou retrato.
 *
 * Quem lê [x] e [y] dentro de um graphicsLayer/drawBehind só invalida o desenho,
 * sem recompor nada.
 */
@Stable
class TiltState {
    var x by mutableFloatStateOf(0f)
        private set
    var y by mutableFloatStateOf(0f)
        private set

    internal fun set(nx: Float, ny: Float) {
        if (abs(nx - x) > EPS) x = nx
        if (abs(ny - y) > EPS) y = ny
    }

    internal fun reset() {
        x = 0f
        y = 0f
    }

    private companion object {
        const val EPS = 0.002f
    }
}

/**
 * Liga o acelerômetro só enquanto a tela está em RESUMED e desliga ao pausar,
 * então não gasta bateria com o launcher em segundo plano.
 */
@Composable
fun rememberTiltState(enabled: Boolean = true): TiltState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state = remember { TiltState() }

    DisposableEffect(enabled, lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (!enabled || sensorManager == null || sensor == null) {
            onDispose { }
        } else {
            val listener = TiltListener(state) { displayRotation(context) }
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME ->
                        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                    Lifecycle.Event.ON_PAUSE -> {
                        sensorManager.unregisterListener(listener)
                        listener.reset()
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                sensorManager.unregisterListener(listener)
                listener.reset()
            }
        }
    }
    return state
}

@Suppress("DEPRECATION")
private fun displayRotation(context: Context): Int =
    (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation

/**
 * Duas médias móveis: uma rápida (suaviza o tremor) e uma bem lenta (o "ponto neutro").
 * A inclinação é a diferença entre as duas, então não precisa calibrar: a posição em que
 * a pessoa segura o celular vira o centro sozinha, em uns 3 segundos.
 */
private class TiltListener(
    private val state: TiltState,
    private val rotation: () -> Int,
) : SensorEventListener {

    private var fastX = 0f
    private var fastY = 0f
    private var slowX = 0f
    private var slowY = 0f
    private var primed = false

    fun reset() {
        primed = false
        state.reset()
    }

    override fun onSensorChanged(event: SensorEvent) {
        val ax = event.values[0]
        val ay = event.values[1]
        val az = event.values[2]

        // Eixo x do aparelho convertido para o eixo x da tela, conforme a rotação.
        val screenX = when (rotation()) {
            Surface.ROTATION_90 -> -ay
            Surface.ROTATION_180 -> -ax
            Surface.ROTATION_270 -> ay
            else -> ax
        }
        // Se o efeito sair invertido no seu gosto, troque o sinal aqui.
        val rawX = -screenX
        val rawY = az

        if (!primed) {
            fastX = rawX; slowX = rawX
            fastY = rawY; slowY = rawY
            primed = true
        }
        fastX += (rawX - fastX) * FAST
        fastY += (rawY - fastY) * FAST
        slowX += (rawX - slowX) * SLOW
        slowY += (rawY - slowY) * SLOW

        state.set(
            ((fastX - slowX) / RANGE).coerceIn(-1f, 1f),
            ((fastY - slowY) / RANGE).coerceIn(-1f, 1f),
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val FAST = 0.18f
        const val SLOW = 0.006f
        /** m/s² de diferença que valem "inclinação máxima" (cerca de 25 graus). */
        const val RANGE = 4.5f
    }
}
