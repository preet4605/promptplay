package com.promptplay.app.data.assets

import com.promptplay.app.domain.api.AssetCache
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GeneratedAsset
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    SHOOT, JUMP, EXPLOSION, COIN, HIT
}

class ProceduralSfxGenerator(
    private val assetCache: AssetCache
) {
    suspend fun generateSingle(type: SfxType, seed: Int): Result<GeneratedAsset> {
        return try {
            val random = Random(seed)
            val sampleRate = 44100
            val durationSeconds = when (type) {
                SfxType.COIN -> 0.3
                SfxType.SHOOT -> 0.4
                SfxType.JUMP -> 0.5
                SfxType.HIT -> 0.2
                SfxType.EXPLOSION -> 1.0
            }
            val totalSamples = (sampleRate * durationSeconds).toInt()
            val audioData = ShortArray(totalSamples)

            when (type) {
                SfxType.COIN -> {
                    val freq1 = 1200.0 + random.nextDouble() * 200
                    val freq2 = 1600.0 + random.nextDouble() * 200
                    for (i in 0 until totalSamples) {
                        val t = i.toDouble() / sampleRate
                        val freq = if (t < durationSeconds / 2) freq1 else freq2
                        val envelope = 1.0 - (t / durationSeconds)
                        audioData[i] = (sin(2.0 * Math.PI * freq * t) * 32767 * envelope).toInt().toShort()
                    }
                }
                SfxType.SHOOT -> {
                    var freq = 800.0 + random.nextDouble() * 400
                    for (i in 0 until totalSamples) {
                        val t = i.toDouble() / sampleRate
                        freq -= 1000.0 / sampleRate // Slide down
                        if (freq < 100) freq = 100.0
                        val noise = (random.nextDouble() * 2 - 1) * 0.5 // mix sine and noise
                        val envelope = Math.max(0.0, 1.0 - (t / durationSeconds) * 2)
                        val sine = sin(2.0 * Math.PI * freq * t)
                        audioData[i] = ((sine + noise) * 16000 * envelope).toInt().toShort()
                    }
                }
                SfxType.JUMP -> {
                    var freq = 300.0 + random.nextDouble() * 100
                    for (i in 0 until totalSamples) {
                        val t = i.toDouble() / sampleRate
                        freq += 1200.0 / sampleRate // Slide up
                        val envelope = 1.0 - (t / durationSeconds)
                        // Square wave
                        val sine = sin(2.0 * Math.PI * freq * t)
                        val square = if (sine > 0) 1.0 else -1.0
                        audioData[i] = (square * 16000 * envelope).toInt().toShort()
                    }
                }
                SfxType.HIT -> {
                    for (i in 0 until totalSamples) {
                        val t = i.toDouble() / sampleRate
                        val noise = random.nextDouble() * 2 - 1
                        val envelope = Math.max(0.0, 1.0 - (t / (durationSeconds * 0.5)))
                        audioData[i] = (noise * 32767 * envelope).toInt().toShort()
                    }
                }
                SfxType.EXPLOSION -> {
                    for (i in 0 until totalSamples) {
                        val t = i.toDouble() / sampleRate
                        val noise = random.nextDouble() * 2 - 1
                        // Low frequency amplitude modulation
                        val mod = sin(2.0 * Math.PI * 10.0 * t)
                        val envelope = Math.max(0.0, 1.0 - (t / durationSeconds))
                        audioData[i] = (noise * mod * 32767 * envelope).toInt().toShort()
                    }
                }
            }

            // Convert to WAV
            val wavBytes = createWavFile(sampleRate, audioData)
            val key = "sfx_${type.name.lowercase()}_$seed.wav"
            val path = assetCache.put(key, wavBytes, "wav")

            val asset = GeneratedAsset(
                id = key,
                type = AssetType.AUDIO,
                localPath = path,
                prompt = type.name
            )
            Result.success(asset)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun createWavFile(sampleRate: Int, pcmData: ShortArray): ByteArray {
        val bytesPerSample = 2
        val channels = 1
        val byteRate = sampleRate * channels * bytesPerSample
        val dataSize = pcmData.size * bytesPerSample
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)

        // RIFF header
        buffer.put("RIFF".toByteArray())
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray())

        // fmt chunk
        buffer.put("fmt ".toByteArray())
        buffer.putInt(16) // Subchunk1Size
        buffer.putShort(1.toShort()) // AudioFormat (PCM)
        buffer.putShort(channels.toShort())
        buffer.putInt(sampleRate)
        buffer.putInt(byteRate)
        buffer.putShort((channels * bytesPerSample).toShort()) // BlockAlign
        buffer.putShort((bytesPerSample * 8).toShort()) // BitsPerSample

        // data chunk
        buffer.put("data".toByteArray())
        buffer.putInt(dataSize)

        // PCM data
        for (sample in pcmData) {
            buffer.putShort(sample)
        }

        return buffer.array()
    }
}
