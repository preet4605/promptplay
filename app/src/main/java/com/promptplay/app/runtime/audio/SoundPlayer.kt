package com.promptplay.app.runtime.audio

import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GameManifest

class SoundPlayer(manifest: GameManifest?) {
    private val TAG = "SoundPlayer"
    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<String, Int>()
    private val loadedSounds = mutableSetOf<Int>()

    init {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(10)
            .setAudioAttributes(audioAttributes)
            .build()

        soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSounds.add(sampleId)
            }
        }

        // Preload all audio assets
        manifest?.assets?.filter { it.type == AssetType.AUDIO }?.forEach { asset ->
            try {
                val path = asset.src.removePrefix("file://")
                val soundId = soundPool?.load(path, 1)
                if (soundId != null) {
                    soundIds[asset.id] = soundId
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to load audio asset: \${asset.id}", e)
            }
        }
    }

    fun playSound(name: String) {
        val soundId = soundIds[name]
        if (soundId != null && loadedSounds.contains(soundId)) {
            soundPool?.play(soundId, 1f, 1f, 1, 0, 1f)
        } else {
            Log.w(TAG, "Sound not found or not loaded yet: $name")
        }
    }

    fun release() {
        soundPool?.release()
        soundPool = null
        soundIds.clear()
        loadedSounds.clear()
    }
}
