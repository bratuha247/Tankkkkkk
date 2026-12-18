package com.example.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class MusicTrack {
    NONE, INTRO, MENU, BATTLE, VICTORY, DEFEAT
}

enum class SoundEffect {
    BUTTON_CLICK,
    CANNON_FIRE,
    LASER_FIRE,
    EXPLOSION_SMALL,
    EXPLOSION_BIG,
    HIT_ARMOR,
    SHIELD_UP,
    POWERUP,
    UPGRADE,
    STAR_EARN
}

class SoundEngine(private val context: Context) {

    private val sampleRate = 22050
    private var musicVolume: Float = 0.65f
    private var sfxVolume: Float = 0.85f
    private var currentTrack: MusicTrack = MusicTrack.NONE
    private var isPaused: Boolean = false

    private val soundPool: SoundPool?
    private val sfxMap = mutableMapOf<SoundEffect, Int>()

    @Volatile
    private var musicThread: Thread? = null

    @Volatile
    private var musicRunning = false

    @Volatile
    private var activeTrack: AudioTrack? = null

    init {
        soundPool = runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            SoundPool.Builder()
                .setMaxStreams(8)
                .setAudioAttributes(attrs)
                .build()
        }.getOrNull()

        if (soundPool != null) {
            Thread { preloadSfx() }.apply {
                isDaemon = true
                name = "TankSfxPreload"
                start()
            }
        }
    }

    fun setVolumes(music: Float, sfx: Float) {
        musicVolume = music.coerceIn(0f, 1f)
        sfxVolume = sfx.coerceIn(0f, 1f)
        runCatching {
            activeTrack?.setVolume(musicVolume * 0.45f)
        }
        if (musicVolume <= 0.01f && currentTrack != MusicTrack.NONE) {
            stopMusicLoopOnly()
        } else if (musicVolume > 0.01f && currentTrack != MusicTrack.NONE && !musicRunning && !isPaused) {
            startMusicThread(currentTrack)
        }
    }

    fun playSfx(effect: SoundEffect) {
        if (sfxVolume <= 0.01f || isPaused) return
        val id = sfxMap[effect] ?: return
        runCatching {
            soundPool?.play(id, sfxVolume, sfxVolume, 1, 0, 1f)
        }
    }

    fun playMusic(track: MusicTrack) {
        if (currentTrack == track && musicRunning) return
        currentTrack = track
        stopMusicLoopOnly()
        if (track == MusicTrack.NONE || musicVolume <= 0.01f || isPaused) return
        startMusicThread(track)
    }

    fun pauseAudio() {
        isPaused = true
        stopMusicLoopOnly()
        runCatching { soundPool?.autoPause() }
    }

    fun resumeAudio() {
        isPaused = false
        runCatching { soundPool?.autoResume() }
        if (currentTrack != MusicTrack.NONE && musicVolume > 0.01f) {
            startMusicThread(currentTrack)
        }
    }

    fun release() {
        stopMusicLoopOnly()
        runCatching { soundPool?.release() }
    }

    private fun stopMusicLoopOnly() {
        musicRunning = false
        runCatching {
            activeTrack?.pause()
            activeTrack?.flush()
            activeTrack?.release()
        }
        activeTrack = null
        musicThread?.interrupt()
        musicThread = null
    }

    private fun startMusicThread(track: MusicTrack) {
        stopMusicLoopOnly()
        musicRunning = true
        val samples = synthesizeMusicLoop(track)
        val thread = Thread {
            runCatching {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                val audioTrack = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                activeTrack = audioTrack
                audioTrack.setVolume(musicVolume * 0.45f)
                audioTrack.play()

                val oneShot = track == MusicTrack.VICTORY || track == MusicTrack.DEFEAT
                var loopsDone = 0
                while (musicRunning && !Thread.currentThread().isInterrupted) {
                    var offset = 0
                    while (offset < samples.size && musicRunning && !Thread.currentThread().isInterrupted) {
                        val chunk = minOf(2048, samples.size - offset)
                        val written = audioTrack.write(samples, offset, chunk)
                        if (written <= 0) break
                        offset += written
                    }
                    loopsDone++
                    if (oneShot && loopsDone >= 1) break
                }
                runCatching {
                    audioTrack.stop()
                    audioTrack.release()
                }
            }
        }.apply {
            isDaemon = true
            name = "TankMusic-$track"
            start()
        }
        musicThread = thread
    }

    private fun preloadSfx() {
        val dir = File(context.cacheDir, "sfx_wav").apply { mkdirs() }
        SoundEffect.entries.forEach { effect ->
            runCatching {
                val file = File(dir, "${effect.name.lowercase()}.wav")
                if (!file.exists()) {
                    val pcm = synthesizeSfx(effect)
                    writeWavFile(file, pcm, sampleRate)
                }
                soundPool?.load(file.absolutePath, 1)?.let { id ->
                    sfxMap[effect] = id
                }
            }
        }
    }

    private fun synthesizeSfx(effect: SoundEffect): ShortArray {
        val rng = Random(effect.ordinal * 1337)
        return when (effect) {
            SoundEffect.BUTTON_CLICK -> {
                val len = (sampleRate * 0.055f).toInt()
                ShortArray(len) { i ->
                    val t = i.toFloat() / sampleRate
                    val env = exp(-t * 45f)
                    val s = sin(2 * PI * 760.0 * t) + 0.4 * sin(2 * PI * 1140.0 * t)
                    (s * env * 14000.0).toInt().coerceIn(-32767, 32767).toShort()
                }
            }
            SoundEffect.CANNON_FIRE -> {
                val len = (sampleRate * 0.16f).toInt()
                ShortArray(len) { i ->
                    val t = i.toFloat() / sampleRate
                    val freq = 190.0 * exp(-t * 14.0) + 45.0
                    val punch = sin(2 * PI * freq * t)
                    val noise = (rng.nextFloat() * 2f - 1f) * exp(-t * 24f)
                    val env = exp(-t * 18f)
                    ((punch * 0.7f + noise * 0.55f) * env * 22000f).toInt().coerceIn(-32767, 32767).toShort()
                }
            }
            SoundEffect.LASER_FIRE -> {
                val len = (sampleRate * 0.18f).toInt()
                ShortArray(len) { i ->
                    val t = i.toFloat() / sampleRate
                    val freq = 980.0 * exp(-t * 9.0) + 220.0
                    val sq = if (sin(2 * PI * freq * t) > 0) 1.0 else -1.0
                    val env = exp(-t * 14f)
                    (sq * env * 14000.0).toInt().coerceIn(-32767, 32767).toShort()
                }
            }
            SoundEffect.EXPLOSION_SMALL -> {
                val len = (sampleRate * 0.25f).toInt()
                ShortArray(len) { i ->
                    val t = i.toFloat() / sampleRate
                    val noise = rng.nextFloat() * 2f - 1f
                    val boom = sin(2 * PI * (95.0 * exp(-t * 6.0) + 30.0) * t).toFloat()
                    val env = exp(-t * 12f)
                    ((noise * 0.65f + boom * 0.55f) * env * 22000f).toInt().coerceIn(-32767, 32767).toShort()
                }
            }
            SoundEffect.EXPLOSION_BIG -> {
                val len = (sampleRate * 0.45f).toInt()
                ShortArray(len) { i ->
                    val t = i.toFloat() / sampleRate
                    val noise = rng.nextFloat() * 2f - 1f
                    val sub = sin(2 * PI * (72.0 * exp(-t * 4.0) + 26.0) * t).toFloat()
                    val env = exp(-t * 6.5f)
                    ((noise * 0.65f + sub * 0.7f) * env * 26000f).toInt().coerceIn(-32767, 32767).toShort()
                }
            }
            SoundEffect.HIT_ARMOR -> {
                val len = (sampleRate * 0.08f).toInt()
                ShortArray(len) { i ->
                    val t = i.toFloat() / sampleRate
                    val clank = sin(2 * PI * 420.0 * t) + sin(2 * PI * 690.0 * t) * 0.6
                    val env = exp(-t * 35f)
                    (clank * env * 13000.0).toInt().coerceIn(-32767, 32767).toShort()
                }
            }
            SoundEffect.SHIELD_UP -> {
                val len = (sampleRate * 0.28f).toInt()
                ShortArray(len) { i ->
                    val t = i.toFloat() / sampleRate
                    val freq = 320.0 + t * 1400.0
                    val env = sin(PI * (i.toDouble() / len))
                    (sin(2 * PI * freq * t) * env * 16000.0).toInt().coerceIn(-32767, 32767).toShort()
                }
            }
            SoundEffect.POWERUP -> {
                val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
                val len = (sampleRate * 0.28f).toInt()
                ShortArray(len) { i ->
                    val step = (i * notes.size / len).coerceAtMost(notes.lastIndex)
                    val t = i.toFloat() / sampleRate
                    val env = (1f - i.toFloat() / len)
                    (sin(2 * PI * notes[step] * t) * env * 16000.0).toInt().coerceIn(-32767, 32767).toShort()
                }
            }
            SoundEffect.UPGRADE -> {
                val notes = doubleArrayOf(440.0, 554.37, 659.25, 880.0)
                val len = (sampleRate * 0.24f).toInt()
                ShortArray(len) { i ->
                    val step = (i * notes.size / len).coerceAtMost(notes.lastIndex)
                    val t = i.toFloat() / sampleRate
                    val env = exp(-t * 6f)
                    (sin(2 * PI * notes[step] * t) * env * 17000.0).toInt().coerceIn(-32767, 32767).toShort()
                }
            }
            SoundEffect.STAR_EARN -> {
                val len = (sampleRate * 0.16f).toInt()
                ShortArray(len) { i ->
                    val t = i.toFloat() / sampleRate
                    val env = exp(-t * 14f)
                    val tone = sin(2 * PI * 880.0 * t) + 0.5 * sin(2 * PI * 1318.5 * t)
                    (tone * env * 14000.0).toInt().coerceIn(-32767, 32767).toShort()
                }
            }
        }
    }

    private fun synthesizeMusicLoop(track: MusicTrack): ShortArray {
        val melodyFreqs: DoubleArray
        val bassFreqs: DoubleArray
        val stepDurSec: Float
        when (track) {
            MusicTrack.INTRO -> {
                stepDurSec = 0.24f
                melodyFreqs = doubleArrayOf(220.0, 0.0, 261.63, 293.66, 329.63, 0.0, 293.66, 246.94, 220.0, 0.0, 329.63, 392.0, 440.0, 0.0, 392.0, 329.63)
                bassFreqs = doubleArrayOf(110.0, 110.0, 110.0, 110.0, 130.81, 130.81, 146.83, 146.83, 110.0, 110.0, 110.0, 110.0, 164.81, 164.81, 146.83, 130.81)
            }
            MusicTrack.MENU -> {
                stepDurSec = 0.22f
                melodyFreqs = doubleArrayOf(293.66, 349.23, 440.0, 349.23, 392.0, 440.0, 523.25, 440.0, 293.66, 349.23, 440.0, 523.25, 587.33, 523.25, 440.0, 392.0)
                bassFreqs = doubleArrayOf(146.83, 0.0, 146.83, 146.83, 174.61, 0.0, 174.61, 196.0, 146.83, 0.0, 146.83, 146.83, 196.0, 174.61, 164.81, 146.83)
            }
            MusicTrack.BATTLE -> {
                stepDurSec = 0.15f
                melodyFreqs = doubleArrayOf(329.63, 329.63, 0.0, 392.0, 440.0, 392.0, 329.63, 293.66, 329.63, 329.63, 493.88, 440.0, 392.0, 329.63, 293.66, 246.94)
                bassFreqs = doubleArrayOf(110.0, 110.0, 164.81, 110.0, 110.0, 110.0, 146.83, 130.81, 110.0, 110.0, 164.81, 110.0, 130.81, 146.83, 164.81, 146.83)
            }
            MusicTrack.VICTORY -> {
                stepDurSec = 0.16f
                melodyFreqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 783.99, 1046.5, 1174.66, 1046.5)
                bassFreqs = doubleArrayOf(261.63, 261.63, 392.0, 261.63, 392.0, 523.25, 587.33, 523.25)
            }
            MusicTrack.DEFEAT -> {
                stepDurSec = 0.25f
                melodyFreqs = doubleArrayOf(392.0, 349.23, 329.63, 293.66, 261.63, 246.94, 220.0, 196.0)
                bassFreqs = doubleArrayOf(196.0, 174.61, 164.81, 146.83, 130.81, 123.47, 110.0, 98.0)
            }
            MusicTrack.NONE -> return ShortArray(0)
        }

        val stepSamples = (sampleRate * stepDurSec).toInt()
        val total = stepSamples * melodyFreqs.size
        return ShortArray(total) { i ->
            val stepIdx = (i / stepSamples).coerceAtMost(melodyFreqs.lastIndex)
            val localIdx = i % stepSamples
            val localT = localIdx.toFloat() / sampleRate
            val t = i.toDouble() / sampleRate

            val env = exp(-localT * 4.5f)
            val melFreq = melodyFreqs[stepIdx]
            val bassFreq = bassFreqs[stepIdx]

            val melWave = if (melFreq > 0.0) {
                val raw = sin(2 * PI * melFreq * t)
                (if (raw > 0) 0.5 else -0.5) * env
            } else 0.0

            val bassWave = if (bassFreq > 0.0) {
                sin(2 * PI * bassFreq * t) * 0.65
            } else 0.0

            val sample = (melWave * 0.55 + bassWave * 0.45) * 12000.0
            sample.toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun writeWavFile(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray())
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray())
        buffer.put("fmt ".toByteArray())
        buffer.putInt(16)
        buffer.putShort(1) // PCM
        buffer.putShort(1) // Mono
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 2)
        buffer.putShort(2)
        buffer.putShort(16)
        buffer.put("data".toByteArray())
        buffer.putInt(dataSize)
        pcm.forEach { buffer.putShort(it) }
        FileOutputStream(file).use { it.write(buffer.array()) }
    }
}
