package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.engine.GameSoundEvent
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class RacingSoundEngine {

    private val sampleRate = 22050
    private val bufferSamples = 512

    @Volatile private var running = false
    @Volatile private var paused = false
    @Volatile private var isRacing = false

    @Volatile private var targetRpm = 0.2f
    @Volatile private var targetAccel = false
    @Volatile private var targetBrake = false
    @Volatile private var targetNitro = false
    @Volatile private var targetTurnHard = false

    @Volatile var musicVolume = 0.65f
    @Volatile var sfxVolume = 0.85f

    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    // One-shot sound envelopes
    @Volatile private var coinTimer = 0f
    @Volatile private var nitroPickupTimer = 0f
    @Volatile private var nearMissTimer = 0f
    @Volatile private var crashTimer = 0f
    @Volatile private var clickTimer = 0f

    fun start() {
        if (running) return
        running = true
        paused = false

        audioThread = Thread {
            val channelMono = AudioFormat.CHANNEL_OUT_MONO
            val pcmEncoding = AudioFormat.ENCODING_PCM_16BIT
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                channelMono,
                pcmEncoding
            ).coerceAtLeast(bufferSamples * 4)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setChannelMask(channelMono)
                        .setEncoding(pcmEncoding)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            if (!paused) {
                track.play()
            }

            val pcm = ShortArray(bufferSamples)
            val dt = 1f / sampleRate
            val rng = Random(77)

            var enginePhase = 0.0
            var smoothRpm = 0.2f
            var musicTime = 0.0
            var lpNoise = 0f
            var bpPrev = 0f

            val bassNotes = floatArrayOf(73.42f, 73.42f, 87.31f, 98.00f, 73.42f, 73.42f, 110.00f, 98.00f)
            val arpNotes = floatArrayOf(293.66f, 349.23f, 440.00f, 523.25f, 440.00f, 349.23f, 329.63f, 392.00f)

            while (running) {
                if (paused) {
                    try {
                        Thread.sleep(40)
                    } catch (_: InterruptedException) {
                        break
                    }
                    continue
                }

                val mVol = musicVolume
                val sVol = sfxVolume
                val racingNow = isRacing

                for (i in 0 until bufferSamples) {
                    var mix = 0f
                    val white = rng.nextFloat() * 2f - 1f
                    lpNoise = lpNoise * 0.86f + white * 0.14f

                    // 1. Procedural Synthwave Racing Music Loop (132 BPM -> 0.4545s/beat)
                    if (mVol > 0.01f) {
                        val beatPos = musicTime * (132.0 / 60.0)
                        val beatFrac = (beatPos % 1.0).toFloat()
                        val stepIndex = (beatPos * 2.0).toInt() % 8
                        val barStep = (beatPos * 4.0).toInt() % 8

                        // Kick drum on every beat
                        val kickEnv = exp(-beatFrac * 11f)
                        val kickFreq = 52f + 120f * exp(-beatFrac * 24f)
                        val kick = sin(2.0 * PI * kickFreq * (beatFrac / 2.2)).toFloat() * kickEnv * 0.42f

                        // Snare on beats 2 & 4
                        val isSnareBeat = ((beatPos.toInt() % 2) == 1)
                        val snare = if (isSnareBeat) white * exp(-beatFrac * 14f) * 0.18f else 0f

                        // Driving octave bassline
                        val bassF = bassNotes[stepIndex]
                        val bassPhase = (musicTime * bassF) % 1.0
                        val bassSaw = (bassPhase * 2.0 - 1.0).toFloat()
                        val bassEnv = exp(-((beatPos * 2.0) % 1.0).toFloat() * 3.8f)
                        val bass = bassSaw * bassEnv * 0.20f

                        // Synth arpeggio
                        val arpF = arpNotes[barStep]
                        val arpSub = ((beatPos * 4.0) % 1.0).toFloat()
                        val arp = sin(2.0 * PI * arpF * musicTime).toFloat() * exp(-arpSub * 5.5f) * 0.11f

                        val musicGain = if (racingNow) mVol * 0.62f else mVol * 0.45f
                        mix += (kick + snare + bass + arp) * musicGain
                    }

                    // 2. Real-time Supercar Engine + Nitro + Tire Screech
                    if (racingNow && sVol > 0.01f) {
                        smoothRpm += (targetRpm - smoothRpm) * 0.0025f
                        val baseHz = 48.0 + smoothRpm * 165.0
                        enginePhase += baseHz * dt
                        if (enginePhase >= 1.0) enginePhase -= 1.0

                        val p = enginePhase * 2.0 * PI
                        val throttleBoost = if (targetAccel || targetNitro) 1.0f else 0.58f
                        val engineWave = (
                            sin(p * 0.5) * 0.40 +
                            sin(p) * 0.55 +
                            sin(p * 2.0) * 0.36 +
                            sin(p * 3.0) * 0.24 +
                            sin(p * 4.0) * 0.14
                        ).toFloat() * 0.24f * throttleBoost

                        // Exhaust growl
                        val exhaust = lpNoise * (0.09f + smoothRpm * 0.12f) * throttleBoost
                        mix += (engineWave + exhaust) * sVol

                        // Nitro jet turbine boost
                        if (targetNitro) {
                            val whine = sin(2.0 * PI * (680f + smoothRpm * 520f) * musicTime).toFloat() * 0.12f
                            val whoosh = (white - bpPrev) * 0.26f
                            bpPrev = white * 0.7f
                            mix += (whine + whoosh) * sVol
                        }

                        // Tire screech when braking or hard cornering
                        if (targetBrake || targetTurnHard) {
                            val squeal = sin(2.0 * PI * 1420.0 * musicTime + sin(musicTime * 45.0) * 0.4).toFloat()
                            val level = if (targetBrake) 0.08f else 0.05f
                            mix += (squeal * 0.6f + white * 0.4f) * level * sVol
                        }
                    }

                    // 3. One-shot SFX
                    if (sVol > 0.01f) {
                        if (coinTimer > 0f) {
                            val t = 0.18f - coinTimer
                            val freq = if (t < 0.07f) 987.77f else 1318.51f
                            mix += sin(2.0 * PI * freq * t).toFloat() * exp(-t * 14f) * 0.35f * sVol
                            coinTimer -= dt
                        }
                        if (nitroPickupTimer > 0f) {
                            val t = 0.30f - nitroPickupTimer
                            val freq = 420f + t * 1800f
                            mix += sin(2.0 * PI * freq * t).toFloat() * exp(-t * 7f) * 0.35f * sVol
                            nitroPickupTimer -= dt
                        }
                        if (nearMissTimer > 0f) {
                            val t = 0.26f - nearMissTimer
                            val whoosh = lpNoise * sin((t / 0.26f) * PI).toFloat() * 0.55f
                            val chime = sin(2.0 * PI * (720f + t * 900f) * t).toFloat() * exp(-t * 10f) * 0.22f
                            mix += (whoosh + chime) * sVol
                            nearMissTimer -= dt
                        }
                        if (crashTimer > 0f) {
                            val t = 0.45f - crashTimer
                            val thud = sin(2.0 * PI * (95f * exp(-t * 8f) + 32f) * t).toFloat() * exp(-t * 7f) * 0.65f
                            val crunch = white * exp(-t * 11f) * 0.50f
                            mix += (thud + crunch) * sVol
                            crashTimer -= dt
                        }
                        if (clickTimer > 0f) {
                            val t = 0.05f - clickTimer
                            mix += sin(2.0 * PI * 860f * t).toFloat() * exp(-t * 55f) * 0.24f * sVol
                            clickTimer -= dt
                        }
                    }

                    val clamped = mix.coerceIn(-0.92f, 0.92f)
                    pcm[i] = (clamped * 32767f).toInt().toShort()
                    musicTime += dt
                }

                try {
                    audioTrack?.write(pcm, 0, bufferSamples)
                } catch (_: IllegalStateException) {
                    break
                }
            }
        }.apply {
            name = "ApexSoundThread"
            isDaemon = true
            start()
        }
    }

    fun updateRaceAudio(
        racing: Boolean,
        rpm: Float,
        accel: Boolean,
        brake: Boolean,
        nitro: Boolean,
        turnHard: Boolean
    ) {
        isRacing = racing
        targetRpm = rpm
        targetAccel = accel
        targetBrake = brake
        targetNitro = nitro
        targetTurnHard = turnHard
    }

    fun triggerEvent(event: GameSoundEvent) {
        when (event) {
            GameSoundEvent.COIN -> coinTimer = 0.18f
            GameSoundEvent.NITRO_PICKUP -> nitroPickupTimer = 0.30f
            GameSoundEvent.NEAR_MISS -> nearMissTimer = 0.26f
            GameSoundEvent.CRASH -> crashTimer = 0.45f
        }
    }

    fun playUiClick() {
        clickTimer = 0.05f
    }

    fun pause() {
        paused = true
        try {
            audioTrack?.pause()
        } catch (_: Exception) {
        }
    }

    fun resume() {
        paused = false
        try {
            audioTrack?.play()
        } catch (_: Exception) {
        }
    }

    fun release() {
        running = false
        paused = false
        audioThread?.interrupt()
        audioThread = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }
}
