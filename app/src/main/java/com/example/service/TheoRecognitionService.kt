package com.example.service

import android.content.Intent
import android.speech.RecognitionService
import android.speech.SpeechRecognizer

/**
 * Minimal recognition-service declaration required by VoiceInteractionService metadata.
 *
 * The Theo session UI uses Android's installed default speech-recognition provider
 * directly through SpeechRecognizer when the user taps the microphone. This stub does
 * not record audio or pretend to provide recognition when invoked as a standalone
 * recognition service.
 */
class TheoRecognitionService : RecognitionService() {
  override fun onStartListening(intent: Intent?, callback: Callback?) {
    callback?.error(SpeechRecognizer.ERROR_CLIENT)
  }

  override fun onStopListening(callback: Callback?) = Unit

  override fun onCancel(callback: Callback?) = Unit
}
