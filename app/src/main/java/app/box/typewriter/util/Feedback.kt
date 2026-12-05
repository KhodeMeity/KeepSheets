package app.box.typewriter.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import app.box.typewriter.R
import kotlin.random.Random

/** Low-latency key sounds. Samples live in res/raw (synthesised WAVs - swap in your own freely). */
class TypeSounds(context: Context) {
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val keyId = pool.load(context, R.raw.key_click, 1)
    private val spaceId = pool.load(context, R.raw.key_space, 1)

    /** Slight random pitch so a run of keys does not sound like a machine gun of one sample. */
    fun key(backspace: Boolean = false) {
        val rate = if (backspace) 0.78f + Random.nextFloat() * 0.06f else 0.94f + Random.nextFloat() * 0.14f
        pool.play(keyId, if (backspace) 0.55f else 0.8f, if (backspace) 0.55f else 0.8f, 1, 0, rate)
    }

    fun space() {
        pool.play(spaceId, 0.9f, 0.9f, 1, 0, 0.97f + Random.nextFloat() * 0.06f)
    }

    /** New line: a soft low thunk (the old bell sample is no longer played). */
    fun carriageReturn() {
        pool.play(spaceId, 0.7f, 0.7f, 1, 0, 0.88f)
    }
}

/** Fine-grained vibration patterns (plain key ticks use Compose's LocalHapticFeedback instead). */
class Haptics(context: Context) {
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun play(effect: VibrationEffect) {
        val v = vibrator ?: return
        if (v.hasVibrator()) v.vibrate(effect)
    }

    fun space() {
        if (Build.VERSION.SDK_INT >= 29) play(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
        else play(VibrationEffect.createOneShot(14, 70))
    }

    /** Heavy thunk, then the carriage rattling home, then a small bell tap. */
    fun carriageReturn() {
        val timings = longArrayOf(0, 22, 35, 8, 18, 8, 60, 10)
        val amps = intArrayOf(0, 140, 0, 50, 0, 40, 0, 90)
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        if (v.hasAmplitudeControl()) v.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
        else v.vibrate(VibrationEffect.createWaveform(timings, -1))
    }
}
