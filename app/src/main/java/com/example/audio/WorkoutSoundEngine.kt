package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.model.SoundPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

class WorkoutSoundEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeMediaPlayer: MediaPlayer? = null
    private var activeLoudnessEnhancer: LoudnessEnhancer? = null
    private var activeJob: Job? = null

    fun playSound(
        presetId: String,
        customUriString: String? = null,
        useAlarmStream: Boolean = true
    ) {
        val preset = SoundPreset.fromId(presetId)
        stopPreview()

        if (preset == SoundPreset.CUSTOM_URI && !customUriString.isNullOrBlank()) {
            playCustomUri(customUriString, useAlarmStream)
            return
        }

        activeJob = scope.launch {
            runCatching {
                val samples = synthesizePreset(preset)
                playPcmSamples(samples, useAlarmStream, boostGainMb = DEFAULT_LOUDNESS_BOOST_MB)
            }.onFailure { err ->
                Log.w(TAG, "Audio synthesis playback failed: ${err.message}")
            }
        }
    }

    fun playCountdownTick(useAlarmStream: Boolean = true) {
        scope.launch {
            runCatching {
                val samples = generateTick()
                playPcmSamples(samples, useAlarmStream, boostGainMb = TICK_LOUDNESS_BOOST_MB)
            }
        }
    }

    fun playCompletionFanfare(
        presetId: String,
        customUriString: String? = null,
        useAlarmStream: Boolean = true
    ) {
        val preset = SoundPreset.fromId(presetId)
        if (preset == SoundPreset.CUSTOM_URI && !customUriString.isNullOrBlank()) {
            playCustomUri(customUriString, useAlarmStream)
            return
        }
        activeJob = scope.launch {
            runCatching {
                val samples = synthesizePreset(preset)
                playPcmSamples(samples, useAlarmStream, boostGainMb = DEFAULT_LOUDNESS_BOOST_MB)
                delay(220)
                playPcmSamples(generateFinishChime(), useAlarmStream, boostGainMb = DEFAULT_LOUDNESS_BOOST_MB)
            }
        }
    }

    fun stopPreview() {
        activeJob?.cancel()
        activeJob = null
        releaseEnhancer()
        runCatching {
            activeMediaPlayer?.stop()
            activeMediaPlayer?.release()
        }
        activeMediaPlayer = null
    }

    private fun releaseEnhancer() {
        runCatching {
            activeLoudnessEnhancer?.enabled = false
            activeLoudnessEnhancer?.release()
        }
        activeLoudnessEnhancer = null
    }

    private fun playCustomUri(uriString: String, useAlarmStream: Boolean) {
        activeJob = scope.launch {
            runCatching {
                val uri = Uri.parse(uriString)
                val player = MediaPlayer()
                val attrs = AudioAttributes.Builder()
                    .setUsage(
                        if (useAlarmStream) AudioAttributes.USAGE_ALARM
                        else AudioAttributes.USAGE_NOTIFICATION
                    )
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                player.setAudioAttributes(attrs)
                player.setVolume(1.0f, 1.0f)
                player.setDataSource(context, uri)
                player.prepare()
                val enhancer = createLoudnessEnhancer(player.audioSessionId, CUSTOM_LOUDNESS_BOOST_MB)
                activeLoudnessEnhancer = enhancer
                player.setOnCompletionListener {
                    releaseEnhancer()
                    runCatching { it.release() }
                    if (activeMediaPlayer === it) activeMediaPlayer = null
                }
                activeMediaPlayer = player
                player.start()
                // Auto-stop very long ringtones after 6 seconds for workout alerts
                delay(6000)
                if (activeMediaPlayer === player) {
                    releaseEnhancer()
                    runCatching {
                        if (player.isPlaying) player.stop()
                        player.release()
                    }
                    activeMediaPlayer = null
                }
            }.onFailure { err ->
                Log.w(TAG, "Custom URI playback failed, falling back to digital beep: ${err.message}")
                runCatching {
                    playPcmSamples(synthesizePreset(SoundPreset.DIGITAL_BEEP), useAlarmStream, DEFAULT_LOUDNESS_BOOST_MB)
                }
            }
        }
    }

    fun vibrate(patternType: VibrationPattern = VibrationPattern.STANDARD) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return

            val timings = when (patternType) {
                VibrationPattern.TICK -> longArrayOf(0, 45)
                VibrationPattern.STANDARD -> longArrayOf(0, 180, 90, 180)
                VibrationPattern.WORK_START -> longArrayOf(0, 260, 80, 120, 80, 260)
                VibrationPattern.ALARM -> longArrayOf(0, 400, 150, 400, 150, 500)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        }
    }

    private fun playPcmSamples(
        samples: ShortArray,
        useAlarmStream: Boolean,
        boostGainMb: Int
    ) {
        val bufferBytes = samples.size * 2
        val attributes = AudioAttributes.Builder()
            .setUsage(
                if (useAlarmStream) AudioAttributes.USAGE_ALARM
                else AudioAttributes.USAGE_NOTIFICATION
            )
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        val enhancer = createLoudnessEnhancer(track.audioSessionId, boostGainMb)
        track.setVolume(AudioTrack.getMaxVolume())
        track.write(samples, 0, samples.size)
        track.play()
        val durationMs = (samples.size * 1000L) / SAMPLE_RATE
        Thread.sleep(durationMs + 90L)
        runCatching {
            enhancer?.enabled = false
            enhancer?.release()
        }
        runCatching {
            track.stop()
            track.release()
        }
    }

    private fun createLoudnessEnhancer(audioSessionId: Int, targetGainMb: Int): LoudnessEnhancer? {
        return runCatching {
            LoudnessEnhancer(audioSessionId).apply {
                setTargetGain(targetGainMb)
                enabled = true
            }
        }.onFailure { err ->
            Log.d(TAG, "LoudnessEnhancer unavailable on this device: ${err.message}")
        }.getOrNull()
    }

    /**
     * Soft-saturates and boosts amplitude near full scale for high perceived gym loudness
     * without harsh digital clipping.
     */
    private fun maximizeSample(raw: Double, drive: Double = 2.1): Short {
        val saturated = tanh(raw * drive)
        return (saturated * 0.99 * Short.MAX_VALUE)
            .toInt()
            .coerceIn(-32767, 32767)
            .toShort()
    }

    private fun synthesizePreset(preset: SoundPreset): ShortArray {
        return when (preset) {
            SoundPreset.GYM_BELL -> generateGymBell()
            SoundPreset.WHISTLE -> generateWhistle()
            SoundPreset.DIGITAL_BEEP -> generateTripleBeep()
            SoundPreset.POWER_HORN -> generatePowerHorn()
            SoundPreset.ZEN_CHIME -> generateZenChime()
            SoundPreset.CUSTOM_URI -> generateTripleBeep()
        }
    }

    private fun generateGymBell(): ShortArray {
        val duration = 1.15
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-3.4 * t)
            val env2 = exp(-5.2 * t)
            val wave = (
                0.65 * sin(2.0 * PI * 740.0 * t) +
                    0.42 * sin(2.0 * PI * 1488.0 * t) * env2 +
                    0.30 * sin(2.0 * PI * 2217.0 * t) * env2 +
                    0.22 * sin(2.0 * PI * 2990.0 * t) * exp(-8.5 * t)
                ) * env
            val hitBoost = if (t < 0.008) t / 0.008 else 1.0
            out[i] = maximizeSample(wave * hitBoost, drive = 2.4)
        }
        return out
    }

    private fun generateWhistle(): ShortArray {
        val duration = 0.72
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.015).coerceIn(0.0, 1.0)
            val release = ((duration - t) / 0.05).coerceIn(0.0, 1.0)
            val trill = 2780.0 + 190.0 * sin(2.0 * PI * 32.0 * t)
            phase += 2.0 * PI * trill / SAMPLE_RATE
            val wave = (0.85 * sin(phase) + 0.30 * sin(2.0 * phase)) * attack * release
            out[i] = maximizeSample(wave, drive = 2.2)
        }
        return out
    }

    private fun generateTripleBeep(): ShortArray {
        val duration = 0.72
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        val windows = listOf(0.0..0.12, 0.20..0.32, 0.40..0.66)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var amp = 0.0
            for ((idx, win) in windows.withIndex()) {
                if (t in win) {
                    val localT = t - win.start
                    val len = win.endInclusive - win.start
                    val fadeIn = (localT / 0.006).coerceIn(0.0, 1.0)
                    val fadeOut = ((len - localT) / 0.012).coerceIn(0.0, 1.0)
                    val freq = if (idx == 2) 1318.5 else 987.7
                    amp = (0.90 * sin(2.0 * PI * freq * t) + 0.30 * sin(4.0 * PI * freq * t)) * fadeIn * fadeOut
                }
            }
            out[i] = maximizeSample(amp, drive = 2.4)
        }
        return out
    }

    private fun generatePowerHorn(): ShortArray {
        val duration = 0.88
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = (t / 0.025).coerceIn(0.0, 1.0) * ((duration - t) / 0.10).coerceIn(0.0, 1.0)
            val base = 0.56 * sin(2.0 * PI * 392.0 * t) +
                0.44 * sin(2.0 * PI * 494.0 * t) +
                0.32 * sin(2.0 * PI * 784.0 * t) +
                0.22 * sin(2.0 * PI * 988.0 * t)
            out[i] = maximizeSample(base * env, drive = 2.5)
        }
        return out
    }

    private fun generateZenChime(): ShortArray {
        val duration = 1.30
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-2.3 * t) * (t / 0.012).coerceIn(0.0, 1.0)
            val wave = 0.72 * sin(2.0 * PI * 523.25 * t) +
                0.38 * sin(2.0 * PI * 1046.5 * t) * exp(-3.2 * t) +
                0.20 * sin(2.0 * PI * 1567.98 * t) * exp(-4.5 * t)
            out[i] = maximizeSample(wave * env, drive = 2.2)
        }
        return out
    }

    private fun generateTick(): ShortArray {
        val duration = 0.10
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = (t / 0.004).coerceIn(0.0, 1.0) * exp(-20.0 * t)
            val wave = (0.85 * sin(2.0 * PI * 1080.0 * t) + 0.25 * sin(2.0 * PI * 2160.0 * t)) * env
            out[i] = maximizeSample(wave, drive = 2.3)
        }
        return out
    }

    private fun generateFinishChime(): ShortArray {
        val duration = 0.78
        val count = (SAMPLE_RATE * duration).toInt()
        val out = ShortArray(count)
        val notes = listOf(523.25, 659.25, 783.99)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val noteIndex = (t / 0.14).toInt().coerceAtMost(notes.lastIndex)
            val localT = t - noteIndex * 0.14
            val freq = notes[noteIndex]
            val env = exp(-4.2 * localT) * (localT / 0.006).coerceIn(0.0, 1.0)
            val wave = (0.85 * sin(2.0 * PI * freq * t) + 0.25 * sin(4.0 * PI * freq * t)) * env
            out[i] = maximizeSample(wave, drive = 2.3)
        }
        return out
    }

    enum class VibrationPattern {
        TICK,
        STANDARD,
        WORK_START,
        ALARM
    }

    companion object {
        private const val TAG = "WorkoutSoundEngine"
        private const val SAMPLE_RATE = 44100
        private const val DEFAULT_LOUDNESS_BOOST_MB = 1100 // +11 dB hardware boost
        private const val TICK_LOUDNESS_BOOST_MB = 850     // +8.5 dB boost for 3-2-1 pips
        private const val CUSTOM_LOUDNESS_BOOST_MB = 900   // +9 dB boost for custom sounds
    }
}
