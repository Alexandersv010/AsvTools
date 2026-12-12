package com.alexandersv010.asvtools.feature.health.mind

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.alexandersv010.asvtools.MainActivity
import com.alexandersv010.asvtools.R
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Ruidos que genera el sintetizador, sin archivos de audio. */
enum class NoiseType(val token: String) {
    WHITE("BLANCO"),
    PINK("ROSA"),
    BROWN("MARRON"),
    RAIN("LLUVIA"),
    ;

    companion object {
        fun fromToken(token: String?): NoiseType =
            entries.firstOrNull { type -> type.token == token } ?: WHITE
    }
}

/**
 * Generador de ruido en memoria.
 *
 * Blanco: números al azar. Rosa: filtro de Paul Kellet. Marrón: integración del
 * blanco. Lluvia: rosa con paso bajo y una modulación lenta de amplitud. Todo
 * dura 6 s y se repite en bucle con [AudioTrack], así no hay archivos.
 */
object WhiteNoiseEngine {

    const val SAMPLE_RATE = 44_100
    private const val SECONDS = 6

    fun samples(type: NoiseType): ShortArray {
        val total = SAMPLE_RATE * SECONDS
        val output = ShortArray(total)
        var brown = 0.0
        var b0 = 0.0
        var b1 = 0.0
        var b2 = 0.0
        var b3 = 0.0
        var b4 = 0.0
        var b5 = 0.0
        var b6 = 0.0
        var lowPass = 0.0

        for (index in 0 until total) {
            val white = Random.nextDouble(-1.0, 1.0)
            val value = when (type) {
                NoiseType.WHITE -> white * 0.35

                NoiseType.PINK -> {
                    b0 = 0.99886 * b0 + white * 0.0555179
                    b1 = 0.99332 * b1 + white * 0.0750759
                    b2 = 0.96900 * b2 + white * 0.1538520
                    b3 = 0.86650 * b3 + white * 0.3104856
                    b4 = 0.55000 * b4 + white * 0.5329522
                    b5 = -0.7616 * b5 - white * 0.0168980
                    val pink = b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362
                    b6 = white * 0.115926
                    pink * 0.05
                }

                NoiseType.BROWN -> {
                    brown = (brown + 0.02 * white).coerceIn(-1.0, 1.0)
                    brown * 0.5
                }

                NoiseType.RAIN -> {
                    b0 = 0.99886 * b0 + white * 0.0555179
                    val pink = b0 + white * 0.02
                    lowPass += (pink - lowPass) * 0.35
                    val drop = 0.9 + 0.1 * sin(2 * PI * 0.13 * index / SAMPLE_RATE)
                    lowPass * drop * 0.16
                }
            }
            output[index] = (value.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return output
    }
}

/**
 * Servicio en primer plano que reproduce el ruido en bucle.
 *
 * Se puede cerrar desde la notificación o con la acción STOP. El temporizador
 * apaga el sonido y el servicio sin depender de la pantalla.
 */
class WhiteNoiseService : Service() {

    private var track: AudioTrack? = null
    private val handler = Handler(Looper.getMainLooper())
    private val stopRunnable = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            shutdown()
            return START_NOT_STICKY
        }

        val type = NoiseType.fromToken(intent?.getStringExtra(EXTRA_TYPE))
        val volume = (intent?.getFloatExtra(EXTRA_VOLUME, 0.5f) ?: 0.5f).coerceIn(0f, 1f)
        val minutes = intent?.getIntExtra(EXTRA_MINUTES, 0) ?: 0

        startForeground(NOTIFICATION_ID, buildNotification(type))
        play(type, volume)

        handler.removeCallbacks(stopRunnable)
        if (minutes > 0) {
            handler.postDelayed(stopRunnable, minutes * 60_000L)
        }
        return START_NOT_STICKY
    }

    private fun play(type: NoiseType, volume: Float) {
        track?.release()
        val samples = WhiteNoiseEngine.samples(type)
        val bufferBytes = samples.size * 2
        val newTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(WhiteNoiseEngine.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(bufferBytes)
            .build()

        newTrack.write(samples, 0, samples.size)
        newTrack.setLoopPoints(0, samples.size, -1)
        newTrack.setVolume(volume)
        newTrack.play()
        track = newTrack
    }

    private fun buildNotification(type: NoiseType): android.app.Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                getString(R.string.mind_noise_title),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, WhiteNoiseService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stability)
            .setContentTitle(getString(R.string.mind_noise_notification))
            .setContentText(getString(R.string.mind_noise_notification_text))
            .setContentIntent(open)
            .addAction(0, getString(R.string.mind_stop), stop)
            .setOngoing(true)
            .build()
    }

    private fun shutdown() {
        handler.removeCallbacks(stopRunnable)
        track?.let { audio ->
            runCatching { audio.stop() }
            audio.release()
        }
        track = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(stopRunnable)
        track?.let { audio ->
            runCatching { audio.stop() }
            audio.release()
        }
        track = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.alexandersv010.asvtools.STOP_NOISE"
        private const val CHANNEL = "white_noise"
        private const val NOTIFICATION_ID = 4_203
        const val EXTRA_TYPE = "type"
        const val EXTRA_VOLUME = "volume"
        const val EXTRA_MINUTES = "minutes"

        fun start(context: Context, type: NoiseType, volume: Float, minutes: Int) {
            val intent = Intent(context, WhiteNoiseService::class.java).apply {
                putExtra(EXTRA_TYPE, type.token)
                putExtra(EXTRA_VOLUME, volume)
                putExtra(EXTRA_MINUTES, minutes)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, WhiteNoiseService::class.java).setAction(ACTION_STOP),
            )
        }
    }
}
