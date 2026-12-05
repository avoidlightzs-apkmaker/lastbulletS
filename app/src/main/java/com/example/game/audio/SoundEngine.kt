package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine(private val context: Context) {

    private val sampleRate = 22050
    private val soundPool: SoundPool
    private val soundIds = mutableMapOf<String, Int>()
    private var ambientTrack: AudioTrack? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    @Volatile var masterVolume: Float = 1.0f
    @Volatile var sfxVolume: Float = 0.9f
    @Volatile var ambientVolume: Float = 0.5f
        set(value) {
            field = value
            updateAmbientVolume()
        }
    @Volatile var calloutsEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var ambientEnabled: Boolean = true
        set(value) {
            field = value
            updateAmbientPlayback()
        }

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(14)
            .setAudioAttributes(attrs)
            .build()

        prepareSounds()
        prepareAmbientDrone()
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    tts?.setPitch(0.72f)
                    tts?.setSpeechRate(1.06f)
                }
            }
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    private fun pickMaleVoice(locale: Locale, personaId: Int): Voice? {
        val engine = tts ?: return null
        val allVoices = try {
            engine.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        if (allVoices.isEmpty()) return null

        val langPrefix = locale.language.lowercase()
        val matchingLang = allVoices.filter {
            it.locale.language.equals(langPrefix, ignoreCase = true) && !it.isNetworkConnectionRequired
        }.ifEmpty {
            allVoices.filter { it.locale.language.equals(langPrefix, ignoreCase = true) }
        }
        if (matchingLang.isEmpty()) return null

        val knownFemaleTokens = listOf(
            "female", "woman", "girl", "-f-", "_f_",
            "x-sfg", "x-sfb", "x-sfc", "x-sfd", "x-tpf", "x-iog", "x-tpc",
            "x-gba", "x-gbc", "x-efu", "x-tmc", "x-aua", "x-auc"
        )
        val knownMaleTokens = listOf(
            "male", "man", "-m-", "_m_",
            "x-iol", "x-iom", "x-iob", "x-tpd", "x-rjs", "x-gbd", "x-aub", "x-aud",
            "x-mfm", "x-ama", "osman", "kerem", "cem", "tolga",
            "david", "mark", "guy", "george", "daniel", "ryan", "oliver", "liam", "noah", "eric"
        )

        val nonFemale = matchingLang.filter { v ->
            val lower = v.name.lowercase()
            val featStr = v.features.joinToString(",").lowercase()
            val explicitlyMale = "male" in lower && "female" !in lower
            explicitlyMale || knownFemaleTokens.none { it in lower || it in featStr }
        }

        val strictMale = nonFemale.filter { v ->
            val lower = v.name.lowercase()
            val featStr = v.features.joinToString(",").lowercase()
            ("male" in lower && "female" !in lower) ||
                ("male" in featStr && "female" !in featStr) ||
                knownMaleTokens.any { it in lower }
        }.sortedBy { it.name }

        val pool = strictMale.ifEmpty { nonFemale.sortedBy { it.name } }.ifEmpty { matchingLang.sortedBy { it.name } }
        val safeIdx = ((personaId % pool.size) + pool.size) % pool.size
        return pool[safeIdx]
    }

    fun speakCallout(
        text: String,
        lang: String,
        pitch: Float = 0.72f,
        speechRate: Float = 1.06f,
        personaId: Int = 0
    ) {
        if (!calloutsEnabled || !sfxEnabled || !ttsReady) return
        try {
            val locale = if (lang == "TR") Locale("tr", "TR") else Locale.US
            val selectedVoice = pickMaleVoice(locale, personaId)
            if (selectedVoice != null) {
                tts?.voice = selectedVoice
            } else {
                tts?.language = locale
            }
            tts?.setPitch(pitch.coerceIn(0.55f, 0.92f))
            tts?.setSpeechRate(speechRate.coerceIn(0.85f, 1.32f))
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "callout_${System.nanoTime()}")
        } catch (_: Exception) {
        }
    }

    fun playPersonaVocal(prefix: String, personaId: Int, volume: Float = 0.9f, rate: Float = 1.0f) {
        val idx = ((personaId % 4) + 4) % 4
        val specificKey = "${prefix}_$idx"
        if (soundIds.containsKey(specificKey)) {
            play(specificKey, volume, rate)
        } else {
            play(prefix, volume, rate)
        }
    }

    private fun prepareSounds() {
        registerSound("mag7", synthesizeMag7())
        registerSound("pump", synthesizePumpRack())
        registerSound("pistol", synthesizePistol())
        registerSound("rifle", synthesizeRifle())
        registerSound("sniper", synthesizeSniper())
        registerSound("reload", synthesizeReload())
        registerSound("empty", synthesizeEmptyClick())
        registerSound("hit", synthesizeHitmarker(false))
        registerSound("headshot", synthesizeHitmarker(true))
        registerSound("cloak", synthesizeCloak())
        registerSound("groan", synthesizeZombieGroan())
        registerSound("zstep", synthesizeZombieStep())
        registerSound("zdeath", synthesizeZombieDeath())
        registerSound("pickup", synthesizePickup())
        registerSound("turret", synthesizeTurretShot())
        registerSound("build", synthesizeBuildUpgrade())
        // 4 distinct manly voice banks (0 = Mehmet baritone, 1 = Berk gruff, 2 = Arda deep bass, 3 = Deniz heavy growl)
        val voiceFreqs = doubleArrayOf(104.0, 122.0, 86.0, 112.0)
        for (i in 0 until 4) {
            registerSound("laugh_$i", synthesizeManicLaugh(voiceFreqs[i], i))
            registerSound("shout_$i", synthesizeBattleShout(voiceFreqs[i], i))
            registerSound("hurt_$i", synthesizeHurt(voiceFreqs[i], i))
        }
        registerSound("laugh", soundIds["laugh_0"]!!)
        registerSound("shout", soundIds["shout_0"]!!)
        registerSound("hurt", soundIds["hurt_0"]!!)
        registerSound("step", synthesizeFootstep())
        registerSound("jump", synthesizeJump())
        registerSound("land", synthesizeLand())
        registerSound("melee", synthesizeMeleeSwing())
        registerSound("meleehit", synthesizeMeleeHit())
        registerSound("nade_throw", synthesizeNadeThrow())
        registerSound("explosion", synthesizeExplosion())
    }

    private fun registerSound(key: String, id: Int) {
        soundIds[key] = id
    }

    private fun registerSound(key: String, samples: ShortArray) {
        val file = File(context.cacheDir, "sfx_$key.wav")
        writeWav(file, samples, sampleRate)
        val id = soundPool.load(file.absolutePath, 1)
        soundIds[key] = id
    }

    private fun prepareAmbientDrone() {
        val durationSec = 4.0
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        val rnd = Random(99)
        var filtered = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val phase1 = 2.0 * PI * 48.0 * t
            val phase2 = 2.0 * PI * 72.0 * t
            val lfo = 0.5 + 0.5 * sin(2.0 * PI * 0.25 * t)
            val noise = rnd.nextDouble(-1.0, 1.0)
            filtered = filtered * 0.96 + noise * 0.04
            val v = (sin(phase1) * 0.22 + sin(phase2) * 0.10) * lfo + filtered * 0.35
            samples[i] = (v.coerceIn(-1.0, 1.0) * 6000).toInt().toShort()
        }
        val bytes = ByteArray(samples.size * 2)
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(samples)
        val track = AudioTrack(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build(),
            AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build(),
            bytes.size,
            AudioTrack.MODE_STATIC,
            AudioManager.AUDIO_SESSION_ID_GENERATE
        )
        track.write(bytes, 0, bytes.size)
        track.setLoopPoints(0, count, -1)
        ambientTrack = track
        updateAmbientVolume()
        updateAmbientPlayback()
    }

    private fun updateAmbientVolume() {
        try {
            val v = (masterVolume * ambientVolume).coerceIn(0f, 1f)
            ambientTrack?.setVolume(v)
        } catch (_: Exception) {
        }
    }

    private fun updateAmbientPlayback() {
        val track = ambientTrack ?: return
        try {
            if (ambientEnabled) {
                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    track.play()
                }
            } else {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
            }
        } catch (_: IllegalStateException) {
        }
    }

    fun play(key: String, volume: Float = 0.85f, rate: Float = 1.0f) {
        if (!sfxEnabled) return
        val id = soundIds[key] ?: return
        val finalVol = (volume * sfxVolume * masterVolume).coerceIn(0f, 1f)
        if (finalVol <= 0.01f) return
        soundPool.play(id, finalVol, finalVol, 1, 0, rate.coerceIn(0.6f, 1.5f))
    }

    fun release() {
        soundPool.release()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        try {
            ambientTrack?.stop()
            ambientTrack?.release()
        } catch (_: Exception) {
        }
        ambientTrack = null
    }

    private fun synthesizeManicLaugh(baseHz: Double, seed: Int): ShortArray {
        val count = (sampleRate * 0.72).toInt()
        val out = ShortArray(count)
        val rnd = Random(200 + seed)
        val pulseRate = 5.4 + seed * 0.45
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            // Deep chesty masculine "HA-HA-HA-HA" bursts with vocal-cord rasp
            val pulse = sin(2.0 * PI * pulseRate * t).coerceAtLeast(0.0)
            val pitch = baseHz + 16.0 * sin(2.0 * PI * 2.8 * t) - 10.0 * t
            val chest = sin(2.0 * PI * pitch * t) * 0.62 +
                sin(2.0 * PI * (pitch * 0.5) * t) * 0.24 +
                sin(2.0 * PI * (pitch * 2.0) * t) * 0.22 +
                sin(2.0 * PI * (pitch * 3.0) * t) * 0.10
            val rasp = rnd.nextDouble(-0.14, 0.14)
            val env = exp(-t * 1.25)
            out[i] = (((chest + rasp) * pulse * env).coerceIn(-1.0, 1.0) * 26000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeBattleShout(baseHz: Double, seed: Int): ShortArray {
        val count = (sampleRate * 0.34).toInt()
        val out = ShortArray(count)
        val rnd = Random(300 + seed)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val pitch = baseHz + 10.0 * sin(PI * (t / 0.34)) - 18.0 * t
            val grit = sin(2.0 * PI * pitch * t) * 0.58 +
                sin(2.0 * PI * (pitch * 0.5) * t) * 0.28 +
                sin(2.0 * PI * (pitch * 2.0) * t) * 0.24 +
                rnd.nextDouble(-0.16, 0.16)
            val env = sin(PI * (t / 0.34))
            out[i] = ((grit * env).coerceIn(-1.0, 1.0) * 24000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeFootstep(): ShortArray {
        val count = (sampleRate * 0.09).toInt()
        val out = ShortArray(count)
        val rnd = Random(71)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val thud = sin(2.0 * PI * 92.0 * t) * exp(-t * 42.0)
            val grit = rnd.nextDouble(-1.0, 1.0) * exp(-t * 55.0) * 0.55
            out[i] = ((thud + grit).coerceIn(-1.0, 1.0) * 14000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeJump(): ShortArray {
        val count = (sampleRate * 0.16).toInt()
        val out = ShortArray(count)
        val rnd = Random(72)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val sweep = sin(2.0 * PI * (120.0 + 340.0 * t) * t) * exp(-t * 14.0)
            val air = rnd.nextDouble(-1.0, 1.0) * exp(-t * 18.0) * 0.3
            out[i] = ((sweep * 0.7 + air).coerceIn(-1.0, 1.0) * 16000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeLand(): ShortArray {
        val count = (sampleRate * 0.15).toInt()
        val out = ShortArray(count)
        val rnd = Random(73)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val bass = sin(2.0 * PI * (88.0 * exp(-t * 12.0) + 32.0) * t) * exp(-t * 19.0)
            val gravel = rnd.nextDouble(-1.0, 1.0) * exp(-t * 30.0) * 0.5
            out[i] = ((bass + gravel).coerceIn(-1.0, 1.0) * 20000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeMeleeSwing(): ShortArray {
        val count = (sampleRate * 0.18).toInt()
        val out = ShortArray(count)
        val rnd = Random(74)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            lp = lp * 0.65 + rnd.nextDouble(-1.0, 1.0) * 0.35
            val env = sin(PI * (t / 0.18))
            out[i] = ((lp * env).coerceIn(-1.0, 1.0) * 19000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeMeleeHit(): ShortArray {
        val count = (sampleRate * 0.17).toInt()
        val out = ShortArray(count)
        val rnd = Random(75)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val punch = sin(2.0 * PI * 145.0 * t) * exp(-t * 24.0)
            val crunch = rnd.nextDouble(-1.0, 1.0) * exp(-t * 32.0) * 0.85
            out[i] = ((punch + crunch).coerceIn(-1.0, 1.0) * 25000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeNadeThrow(): ShortArray {
        val count = (sampleRate * 0.14).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val pin = sin(2.0 * PI * 2400.0 * t) * exp(-t * 48.0)
            val whoosh = sin(2.0 * PI * (260.0 + 400.0 * t) * t) * exp(-t * 16.0)
            out[i] = ((pin * 0.5 + whoosh * 0.6).coerceIn(-1.0, 1.0) * 16000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeExplosion(): ShortArray {
        val count = (sampleRate * 0.85).toInt()
        val out = ShortArray(count)
        val rnd = Random(77)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val boom = sin(2.0 * PI * (95.0 * exp(-t * 7.0) + 28.0) * t) * exp(-t * 4.5)
            lp = lp * 0.82 + rnd.nextDouble(-1.0, 1.0) * 0.18
            val blast = lp * exp(-t * 3.8)
            val crack = rnd.nextDouble(-1.0, 1.0) * exp(-t * 14.0) * 0.7
            val v = (boom * 0.95 + blast * 0.9 + crack).coerceIn(-1.0, 1.0)
            out[i] = (v * 32000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeZombieStep(): ShortArray {
        val count = (sampleRate * 0.11).toInt()
        val out = ShortArray(count)
        val rnd = Random(78)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val shuffle = rnd.nextDouble(-1.0, 1.0) * exp(-t * 32.0) * 0.55
            val tap = sin(2.0 * PI * 76.0 * t) * exp(-t * 30.0)
            out[i] = ((shuffle + tap).coerceIn(-1.0, 1.0) * 11000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeZombieDeath(): ShortArray {
        val count = (sampleRate * 0.44).toInt()
        val out = ShortArray(count)
        val rnd = Random(79)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val drop = sin(2.0 * PI * (180.0 - 110.0 * t) * t) * exp(-t * 4.5)
            val splat = rnd.nextDouble(-1.0, 1.0) * exp(-t * 11.0) * 0.65
            out[i] = ((drop * 0.7 + splat).coerceIn(-1.0, 1.0) * 20000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeMag7(): ShortArray {
        val count = (sampleRate * 0.45).toInt()
        val out = ShortArray(count)
        val rnd = Random(12)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val punch = sin(2.0 * PI * (120.0 * exp(-t * 16.0) + 36.0) * t) * exp(-t * 11.0)
            val crack = rnd.nextDouble(-1.0, 1.0) * exp(-t * 18.0)
            lp = lp * 0.72 + rnd.nextDouble(-1.0, 1.0) * 0.28
            val tail = lp * exp(-t * 6.0) * 0.75
            val v = (punch * 0.95 + crack * 0.85 + tail * 0.6).coerceIn(-1.0, 1.0)
            out[i] = (v * 31000).toInt().toShort()
        }
        return out
    }

    private fun synthesizePumpRack(): ShortArray {
        val count = (sampleRate * 0.22).toInt()
        val out = ShortArray(count)
        val rnd = Random(24)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env1 = exp(-((t - 0.03) * 45.0).let { it * it })
            val env2 = exp(-((t - 0.13) * 45.0).let { it * it })
            val metal = (sin(2.0 * PI * 920.0 * t) + 0.5 * rnd.nextDouble(-1.0, 1.0)) * (env1 + env2)
            out[i] = (metal.coerceIn(-1.0, 1.0) * 18000).toInt().toShort()
        }
        return out
    }

    private fun synthesizePistol(): ShortArray {
        val count = (sampleRate * 0.24).toInt()
        val out = ShortArray(count)
        val rnd = Random(31)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val thump = sin(2.0 * PI * (180.0 * exp(-t * 25.0) + 60.0) * t) * exp(-t * 20.0)
            val snap = rnd.nextDouble(-1.0, 1.0) * exp(-t * 24.0)
            val v = (thump * 0.75 + snap * 0.85).coerceIn(-1.0, 1.0)
            out[i] = (v * 26000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeRifle(): ShortArray {
        val count = (sampleRate * 0.26).toInt()
        val out = ShortArray(count)
        val rnd = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val body = sin(2.0 * PI * (150.0 * exp(-t * 20.0) + 52.0) * t) * exp(-t * 16.0)
            val crack = rnd.nextDouble(-1.0, 1.0) * exp(-t * 19.0)
            val v = (body * 0.8 + crack * 0.9).coerceIn(-1.0, 1.0)
            out[i] = (v * 27000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeSniper(): ShortArray {
        val count = (sampleRate * 0.62).toInt()
        val out = ShortArray(count)
        val rnd = Random(53)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val boom = sin(2.0 * PI * (140.0 * exp(-t * 10.0) + 34.0) * t) * exp(-t * 7.5)
            val crack = rnd.nextDouble(-1.0, 1.0) * exp(-t * 16.0)
            lp = lp * 0.85 + rnd.nextDouble(-1.0, 1.0) * 0.15
            val echo = lp * exp(-t * 4.2) * 0.7
            val v = (boom * 0.9 + crack * 0.9 + echo).coerceIn(-1.0, 1.0)
            out[i] = (v * 31500).toInt().toShort()
        }
        return out
    }

    private fun synthesizeReload(): ShortArray {
        val count = (sampleRate * 0.35).toInt()
        val out = ShortArray(count)
        val rnd = Random(64)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val c1 = exp(-((t - 0.05) * 55.0).let { it * it })
            val c2 = exp(-((t - 0.24) * 50.0).let { it * it })
            val tone = (sin(2.0 * PI * 760.0 * t) * 0.6 + rnd.nextDouble(-1.0, 1.0) * 0.5) * (c1 + c2)
            out[i] = (tone.coerceIn(-1.0, 1.0) * 18000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeEmptyClick(): ShortArray {
        val count = (sampleRate * 0.08).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val v = sin(2.0 * PI * 1450.0 * t) * exp(-t * 55.0)
            out[i] = (v.coerceIn(-1.0, 1.0) * 16000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeHitmarker(headshot: Boolean): ShortArray {
        val count = (sampleRate * (if (headshot) 0.16 else 0.07)).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val v = if (headshot) {
                (sin(2.0 * PI * 2400.0 * t) * 0.55 + sin(2.0 * PI * 3600.0 * t) * 0.45) * exp(-t * 22.0)
            } else {
                sin(2.0 * PI * 1650.0 * t) * exp(-t * 60.0)
            }
            out[i] = (v.coerceIn(-1.0, 1.0) * 20000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeCloak(): ShortArray {
        val count = (sampleRate * 0.55).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = 920.0 - 660.0 * (t / 0.55)
            val mod = sin(2.0 * PI * 24.0 * t) * 0.35 + 0.65
            val v = sin(2.0 * PI * freq * t) * mod * exp(-t * 3.8)
            out[i] = (v.coerceIn(-1.0, 1.0) * 22000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeZombieGroan(): ShortArray {
        val count = (sampleRate * 0.55).toInt()
        val out = ShortArray(count)
        val rnd = Random(77)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = 108.0 - 34.0 * (t / 0.55)
            val saw = ((t * freq) % 1.0) * 2.0 - 1.0
            val grit = rnd.nextDouble(-0.35, 0.35)
            val env = sin(PI * (t / 0.55))
            val v = (saw * 0.65 + grit) * env
            out[i] = (v.coerceIn(-1.0, 1.0) * 19000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeHurt(baseHz: Double, seed: Int): ShortArray {
        val count = (sampleRate * 0.26).toInt()
        val out = ShortArray(count)
        val rnd = Random(88 + seed)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val pitch = baseHz * (1.0 - 0.35 * t)
            val grunt = sin(2.0 * PI * pitch * t) * 0.6 + sin(2.0 * PI * (pitch * 0.5) * t) * 0.3
            val v = (grunt + rnd.nextDouble(-0.35, 0.35)) * exp(-t * 10.5)
            out[i] = (v.coerceIn(-1.0, 1.0) * 25000).toInt().toShort()
        }
        return out
    }

    private fun synthesizePickup(): ShortArray {
        val count = (sampleRate * 0.22).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val f = if (t < 0.09) 620.0 else 940.0
            val v = sin(2.0 * PI * f * t) * exp(-t * 11.0)
            out[i] = (v.coerceIn(-1.0, 1.0) * 18000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeTurretShot(): ShortArray {
        val count = (sampleRate * 0.14).toInt()
        val out = ShortArray(count)
        val rnd = Random(91)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val v = (sin(2.0 * PI * 320.0 * t) * 0.5 + rnd.nextDouble(-0.6, 0.6)) * exp(-t * 24.0)
            out[i] = (v.coerceIn(-1.0, 1.0) * 17000).toInt().toShort()
        }
        return out
    }

    private fun synthesizeBuildUpgrade(): ShortArray {
        val count = (sampleRate * 0.30).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val hit1 = exp(-((t - 0.02) * 35.0).let { it * it }) * sin(2.0 * PI * 520.0 * t)
            val hit2 = exp(-((t - 0.15) * 35.0).let { it * it }) * sin(2.0 * PI * 780.0 * t)
            out[i] = ((hit1 + hit2).coerceIn(-1.0, 1.0) * 20000).toInt().toShort()
        }
        return out
    }

    private fun writeWav(file: File, samples: ShortArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray())
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray())
        buffer.put("fmt ".toByteArray())
        buffer.putInt(16)
        buffer.putShort(1.toShort())
        buffer.putShort(1.toShort())
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 2)
        buffer.putShort(2.toShort())
        buffer.putShort(16.toShort())
        buffer.put("data".toByteArray())
        buffer.putInt(dataSize)
        for (s in samples) {
            buffer.putShort(s)
        }
        FileOutputStream(file).use { it.write(buffer.array()) }
    }
}
