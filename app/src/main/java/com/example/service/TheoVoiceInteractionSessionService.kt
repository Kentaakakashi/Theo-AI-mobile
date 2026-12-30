package com.example.service

import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService

/** Creates the UI session requested by Android's assistant gesture. */
class TheoVoiceInteractionSessionService : VoiceInteractionSessionService() {
  override fun onNewSession(args: Bundle): VoiceInteractionSession {
    TheoDiagnosticLogger.info("VOICE_ASSISTANT", "Android requested a Theo assistant session")
    return TheoVoiceInteractionSession(this)
  }
}
