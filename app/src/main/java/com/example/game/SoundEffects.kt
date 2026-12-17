package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SoundEffects {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  fun playTap(enabled: Boolean) {
    if (!enabled) return
    scope.launch {
      playSweep(startFreq = 560.0, endFreq = 490.0, durationMs = 75, volume = 0.85, rich = true)
    }
  }

  fun playWaterPour(enabled: Boolean, stepIndex: Int) {
    if (!enabled) return
    scope.launch {
      val baseFreq = 390.0 + stepIndex * 80.0
      playSweep(
        startFreq = baseFreq,
        endFreq = baseFreq * 1.65,
        durationMs = 130,
        volume = 0.90,
        rich = true,
      )
    }
  }

  fun playTubeComplete(enabled: Boolean) {
    if (!enabled) return
    scope.launch {
      val notes = listOf(523.25, 659.25, 783.99, 1046.50)
      notes.forEachIndexed { idx, freq ->
        if (idx > 0) delay(48)
        playSweep(
          startFreq = freq,
          endFreq = freq,
          durationMs = 175,
          volume = 0.85,
          triangle = true,
          rich = true,
        )
      }
    }
  }

  private fun playSweep(
    startFreq: Double,
    endFreq: Double,
    durationMs: Int,
    volume: Double,
    triangle: Boolean = false,
    rich: Boolean = false,
  ) {
    val sampleRate = 22050
    val numSamples = (sampleRate * durationMs) / 1000
    if (numSamples <= 0) return

    val samples = ShortArray(numSamples)
    var phase = 0.0
    for (i in 0 until numSamples) {
      val t = i.toDouble() / numSamples
      val freq =
        if (startFreq == endFreq) startFreq
        else startFreq * (endFreq / startFreq).pow(t)
      phase += 2.0 * PI * freq / sampleRate

      val baseWave =
        if (triangle) {
          val norm = (phase / (2.0 * PI)) % 1.0
          4.0 * abs(norm - 0.5) - 1.0
        } else {
          sin(phase)
        }

      // Add harmonic brightness so mobile speakers project crisp audio at any volume level
      val wave =
        if (rich) {
          (baseWave * 0.72 + sin(phase * 2.0) * 0.22 + sin(phase * 3.0) * 0.08).coerceIn(-1.0, 1.0)
        } else {
          baseWave
        }

      val attack = (i / (sampleRate * 0.006)).coerceIn(0.0, 1.0)
      val decay = exp(-2.4 * t)
      val amplitude = (wave * attack * decay * volume * Short.MAX_VALUE).toInt()
      samples[i] = amplitude.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }

    runCatching {
      val minBuf =
        AudioTrack.getMinBufferSize(
          sampleRate,
          AudioFormat.CHANNEL_OUT_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        )
      val track =
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(maxOf(minBuf, samples.size * 2))
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

      track.setVolume(1.0f)
      track.write(samples, 0, samples.size)
      track.play()
      Thread.sleep(durationMs.toLong() + 30L)
      track.stop()
      track.release()
    }
  }
}
