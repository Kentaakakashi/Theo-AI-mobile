package com.example.service

import android.service.voice.VoiceInteractionService

/**
 * Lightweight system entry point for Theo.
 *
 * Keep this service idle and cheap. Android may keep the selected assistant's
 * VoiceInteractionService alive so it can respond to system assistant invocations.
 * Hotword detection is deliberately not started here yet.
 */
class TheoVoiceInteractionService : VoiceInteractionService() {
  override fun onReady() {
    super.onReady()
    TheoDiagnosticLogger.info("VOICE_ASSISTANT", "Theo is registered as the active system voice interaction service")
  }
}
