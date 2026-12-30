package com.vicenav.gta6.data

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * GTA 6 GPS Voice Guidance Engine (Cantonese / English via Android TTS)
 * Supports Master Voice ON/OFF switch and configurable speech rate.
 */
class NavigationVoiceEngine(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false
    private var lastSpokenKey: String = ""

    override fun onInit(status: Int) {
        isReady = (status == TextToSpeech.SUCCESS)
    }

    fun speakTurn(
        step: RouteStep,
        distanceMeters: Int,
        settings: UserSettings
    ) {
        if (!isReady || !settings.voiceEnabled || settings.voiceLanguage == VoiceLanguage.OFF) return
        val key = "${step.instructionText}_${distanceMeters / 50}"
        if (key == lastSpokenKey) return
        lastSpokenKey = key

        val locale = when (settings.voiceLanguage) {
            VoiceLanguage.CANTONESE -> Locale("yue", "HK")
            VoiceLanguage.ENGLISH -> Locale.US
            VoiceLanguage.OFF -> return
        }
        val res = tts?.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = if (settings.voiceLanguage == VoiceLanguage.CANTONESE) Locale.TRADITIONAL_CHINESE else Locale.US
        }
        tts?.setSpeechRate(settings.voiceSpeed.rate)

        val distFormatted = GoogleMapsApiClient.formatDistanceGta6(distanceMeters, settings.distanceUnit)
        val phrase = when (settings.voiceLanguage) {
            VoiceLanguage.CANTONESE -> when (step.maneuver) {
                ManeuverType.ARRIVE -> "你已經到達目的地 ${step.roadName}"
                else -> "前面 $distFormatted，${step.instructionText}"
            }
            VoiceLanguage.ENGLISH -> when (step.maneuver) {
                ManeuverType.ARRIVE -> "You have arrived at ${step.roadName}."
                else -> "In $distFormatted, ${step.instructionText}"
            }
            VoiceLanguage.OFF -> return
        }

        tts?.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "gta6_nav_${System.currentTimeMillis()}")
    }

    fun testSpeak(settings: UserSettings) {
        if (!isReady || !settings.voiceEnabled || settings.voiceLanguage == VoiceLanguage.OFF) return
        val locale = if (settings.voiceLanguage == VoiceLanguage.CANTONESE) Locale("yue", "HK") else Locale.US
        val res = tts?.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = if (settings.voiceLanguage == VoiceLanguage.CANTONESE) Locale.TRADITIONAL_CHINESE else Locale.US
        }
        tts?.setSpeechRate(settings.voiceSpeed.rate)
        val sample = if (settings.voiceLanguage == VoiceLanguage.CANTONESE) {
            "Vice Nav GPS 語音導航測試正常，祝你行車愉快。"
        } else {
            "Vice Nav GPS voice guidance online."
        }
        tts?.speak(sample, TextToSpeech.QUEUE_FLUSH, null, "gta6_test_${System.currentTimeMillis()}")
    }

    fun speakRerouting(settings: UserSettings) {
        if (!isReady || !settings.voiceEnabled || settings.voiceLanguage == VoiceLanguage.OFF) return
        val locale = if (settings.voiceLanguage == VoiceLanguage.CANTONESE) Locale("yue", "HK") else Locale.US
        val res = tts?.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = if (settings.voiceLanguage == VoiceLanguage.CANTONESE) Locale.TRADITIONAL_CHINESE else Locale.US
        }
        tts?.setSpeechRate(settings.voiceSpeed.rate)
        val phrase = if (settings.voiceLanguage == VoiceLanguage.CANTONESE) {
            "已偏離航道，正在為你重新規劃路線。"
        } else {
            "Off route, recalculating."
        }
        lastSpokenKey = ""
        tts?.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "gta6_reroute_${System.currentTimeMillis()}")
    }

    fun speakHazardAlert(hazard: RoadHazard, distanceMeters: Int, settings: UserSettings) {
        if (!isReady || !settings.voiceEnabled || settings.voiceLanguage == VoiceLanguage.OFF) return
        val key = "hazard_${hazard.id}_${distanceMeters / 150}"
        if (key == lastSpokenKey) return
        lastSpokenKey = key

        val locale = if (settings.voiceLanguage == VoiceLanguage.CANTONESE) Locale("yue", "HK") else Locale.US
        val res = tts?.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = if (settings.voiceLanguage == VoiceLanguage.CANTONESE) Locale.TRADITIONAL_CHINESE else Locale.US
        }
        tts?.setSpeechRate(settings.voiceSpeed.rate)

        val distStr = GoogleMapsApiClient.formatDistanceGta6(distanceMeters, settings.distanceUnit)
        val phrase = if (settings.voiceLanguage == VoiceLanguage.CANTONESE) {
            "${hazard.type.alertPhraseCantonese}，距離 $distStr"
        } else {
            "${hazard.type.alertPhraseEn} in $distStr"
        }
        tts?.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "gta6_haz_${System.currentTimeMillis()}")
    }

    fun reset() {
        lastSpokenKey = ""
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
