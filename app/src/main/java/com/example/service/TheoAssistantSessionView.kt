package com.example.service

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.data.MessageEntity
import com.example.model.AssistantState
import com.example.viewmodel.PendingAppSelection
import com.example.viewmodel.TheoUiState
import java.util.Locale

/**
 * A compact native View surface hosted by Android's VoiceInteractionSession window.
 * It intentionally reuses the existing Theo chat/action pipeline instead of creating a
 * second assistant implementation.
 */
class TheoAssistantSessionView(
  context: Context,
  private val onSendMessage: (String) -> Unit,
  private val onConfirmAction: (String) -> Unit,
  private val onDismissAction: () -> Unit,
  private val onSelectApp: (String) -> Unit,
  private val onOpenTheo: () -> Unit,
  private val onCloseSession: () -> Unit
) : LinearLayout(context) {

  private val statusLabel = TextView(context)
  private val transcript = LinearLayout(context).apply {
    orientation = VERTICAL
  }
  private val transcriptScroll = ScrollView(context)
  private val actionPanel = LinearLayout(context).apply {
    orientation = VERTICAL
    visibility = GONE
  }
  private val accountPanel = LinearLayout(context).apply {
    orientation = VERTICAL
    visibility = GONE
  }
  private val composer = LinearLayout(context).apply {
    orientation = HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
  }
  private val input = EditText(context)
  private val micButton = TextView(context)
  private val sendButton = TextView(context)
  private var speechRecognizer: SpeechRecognizer? = null
  private var pendingActionTag: String? = null
  private var voiceModeActive = false
  private var recognizerActive = false
  private var automaticRetryCount = 0
  private var lastRenderedAssistantState: AssistantState? = null
  private var autoListenRunnable: Runnable? = null

  init {
    orientation = VERTICAL
    setPadding(dp(18), dp(16), dp(18), dp(14))
    background = GradientDrawable(
      GradientDrawable.Orientation.TOP_BOTTOM,
      intArrayOf(Color.rgb(18, 25, 42), Color.rgb(8, 12, 23))
    ).apply {
      val top = dp(28).toFloat()
      val bottom = dp(18).toFloat()
      setCornerRadii(floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom))
      setStroke(dp(1), Color.argb(58, 190, 215, 255))
    }

    val header = LinearLayout(context).apply {
      orientation = HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
    }
    val orb = TextView(context).apply {
      text = "T"
      textSize = 19f
      typeface = Typeface.DEFAULT_BOLD
      setTextColor(Color.rgb(13, 22, 39))
      gravity = Gravity.CENTER
      background = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.rgb(185, 218, 255))
      }
    }
    header.addView(orb, LayoutParams(dp(40), dp(40)))
    val titleGroup = LinearLayout(context).apply {
      orientation = VERTICAL
      setPadding(dp(11), 0, 0, 0)
    }
    titleGroup.addView(label("THEO", 17f, Color.WHITE, true))
    titleGroup.addView(label("SYSTEM ASSISTANT", 9f, Color.rgb(150, 177, 211), true))
    header.addView(titleGroup, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    val close = actionText("×", Color.rgb(205, 218, 238), Color.argb(24, 255, 255, 255)) {
      stopListening()
      onCloseSession()
    }
    header.addView(close, LayoutParams(dp(38), dp(38)))
    addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    statusLabel.text = "Ready. Say what you need, or type below."
    statusLabel.textSize = 12f
    statusLabel.setTextColor(Color.rgb(201, 218, 241))
    statusLabel.setPadding(dp(12), dp(8), dp(12), dp(8))
    statusLabel.background = GradientDrawable().apply {
      cornerRadius = dp(16).toFloat()
      setColor(Color.argb(28, 180, 210, 255))
      setStroke(dp(1), Color.argb(30, 180, 210, 255))
    }
    addView(
      statusLabel,
      LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
        topMargin = dp(12)
        bottomMargin = dp(8)
      }
    )

    transcriptScroll.isFillViewport = true
    transcriptScroll.isVerticalScrollBarEnabled = false
    transcriptScroll.addView(transcript)
    addView(
      transcriptScroll,
      LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
    )

    addView(actionPanel, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    addView(accountPanel, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    composer.background = GradientDrawable().apply {
      cornerRadius = dp(24).toFloat()
      setColor(Color.argb(34, 255, 255, 255))
      setStroke(dp(1), Color.argb(34, 220, 235, 255))
    }
    composer.setPadding(dp(5), dp(4), dp(5), dp(4))
    micButton.text = "🎙"
    micButton.textSize = 18f
    micButton.gravity = Gravity.CENTER
    micButton.setTextColor(Color.WHITE)
    micButton.setOnClickListener {
      if (recognizerActive) {
        voiceModeActive = false
        stopListening()
        statusLabel.text = "Voice paused. Tap the microphone when you're ready."
      } else {
        voiceModeActive = true
        startVoiceInput()
      }
    }
    composer.addView(micButton, LayoutParams(dp(42), dp(42)))

    input.hint = "Message Theo…"
    input.setTextColor(Color.WHITE)
    input.setHintTextColor(Color.rgb(146, 161, 187))
    input.textSize = 14f
    input.setSingleLine(false)
    input.maxLines = 3
    input.setPadding(dp(8), dp(8), dp(8), dp(8))
    input.background = null
    input.imeOptions = EditorInfo.IME_ACTION_SEND
    input.setOnEditorActionListener { _, actionId, _ ->
      if (actionId == EditorInfo.IME_ACTION_SEND) {
        submitInput()
        true
      } else false
    }
    composer.addView(input, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

    sendButton.text = "↑"
    sendButton.textSize = 22f
    sendButton.typeface = Typeface.DEFAULT_BOLD
    sendButton.gravity = Gravity.CENTER
    sendButton.setTextColor(Color.rgb(12, 24, 42))
    sendButton.background = GradientDrawable().apply {
      shape = GradientDrawable.OVAL
      setColor(Color.rgb(190, 220, 255))
    }
    sendButton.setOnClickListener { submitInput() }
    composer.addView(sendButton, LayoutParams(dp(40), dp(40)))
    addView(
      composer,
      LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
        topMargin = dp(10)
      }
    )

    val privacyNote = label(
      "Microphone starts only when you tap it. Wake-word listening is not enabled.",
      9f,
      Color.rgb(120, 140, 170),
      false
    )
    privacyNote.setPadding(dp(2), dp(8), dp(2), 0)
    addView(privacyNote, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    showWelcome()
  }

  fun renderMessages(messages: List<MessageEntity>) {
    transcript.removeAllViews()
    if (messages.isEmpty()) {
      showWelcome()
      return
    }
    messages.takeLast(7).forEach { message ->
      val row = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = if (message.isUser) Gravity.END else Gravity.START
        setPadding(0, dp(4), 0, dp(4))
      }
      val bubble = TextView(context).apply {
        text = message.text
        textSize = 13f
        setTextColor(if (message.isUser) Color.rgb(235, 244, 255) else Color.rgb(224, 234, 249))
        setPadding(dp(12), dp(9), dp(12), dp(9))
        maxWidth = dp(300)
        background = GradientDrawable().apply {
          cornerRadius = dp(17).toFloat()
          setColor(if (message.isUser) Color.rgb(39, 57, 82) else Color.argb(45, 255, 255, 255))
          setStroke(dp(1), Color.argb(28, 220, 235, 255))
        }
      }
      row.addView(bubble, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
      transcript.addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }
    transcriptScroll.post { transcriptScroll.fullScroll(View.FOCUS_DOWN) }
  }

  fun renderState(state: TheoUiState) {
    val previousState = lastRenderedAssistantState
    lastRenderedAssistantState = state.assistantState
    when {
      !voiceModeActive -> cancelAutoListen()
      state.assistantState == AssistantState.THINKING ||
        state.assistantState == AssistantState.SPEAKING -> cancelAutoListen()
      state.assistantState == AssistantState.IDLE &&
        (previousState == AssistantState.THINKING || previousState == AssistantState.SPEAKING) -> {
        // Give Android TTS time to start. If speech begins, the SPEAKING transition
        // cancels this timer and a shorter timer is scheduled when speech completes.
        scheduleAutoListen(if (previousState == AssistantState.SPEAKING) 550L else 2_000L)
      }
    }

    statusLabel.text = when (state.assistantState) {
      AssistantState.LISTENING -> "Listening…"
      AssistantState.THINKING -> state.currentThinkingStep.ifBlank { "Theo is thinking…" }
      AssistantState.SPEAKING -> "Theo is speaking…"
      AssistantState.OFFLINE -> "Theo is offline. Check the configured provider."
      AssistantState.IDLE -> "Ready. What do you need?"
    }

    actionPanel.removeAllViews()
    val action = state.pendingActionTag
    pendingActionTag = action
    if (action != null) {
      actionPanel.visibility = VISIBLE
      actionPanel.addView(label("This action needs your approval.", 12f, Color.rgb(255, 214, 145), true))
      val buttonRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
      }
      buttonRow.addView(
        actionText("Confirm", Color.rgb(10, 23, 40), Color.rgb(185, 220, 255)) {
          onConfirmAction(action)
        },
        LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(6) }
      )
      buttonRow.addView(
        actionText("Dismiss", Color.rgb(236, 190, 190), Color.argb(35, 255, 110, 110)) {
          onDismissAction()
        },
        LayoutParams(0, dp(42), 1f)
      )
      actionPanel.addView(buttonRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
      actionPanel.setPadding(0, dp(8), 0, dp(4))
    } else {
      actionPanel.visibility = GONE
    }

    state.pendingAppSelection?.let { selection ->
      actionPanel.visibility = VISIBLE
      actionPanel.addView(label("Choose the app Theo should open:", 12f, Color.WHITE, true))
      selection.candidates.forEach { candidate ->
        actionPanel.addView(
          actionText(candidate.label, Color.WHITE, Color.argb(34, 255, 255, 255)) {
            onSelectApp(candidate.packageName)
          },
          LayoutParams(LayoutParams.MATCH_PARENT, dp(40)).apply { topMargin = dp(4) }
        )
      }
    }
  }

  fun showAccountLoading() {
    setAccountGate("Checking your Theo account…", showButton = false)
  }

  fun showAccountRequired(message: String) {
    setAccountGate(message, showButton = true)
  }

  fun showReady() {
    accountPanel.visibility = GONE
    transcriptScroll.visibility = VISIBLE
    composer.visibility = VISIBLE
    actionPanel.visibility = GONE
    if (!recognizerActive) statusLabel.text = "Ready · say what you need or type below."
  }

  /**
   * A deliberate Android assistant gesture is an explicit user invocation, so start
   * the normal one-shot speech recognizer immediately when the user has granted
   * microphone access. This is not an always-on hotword listener.
   */
  fun startVoiceInputForAssistantGesture() {
    voiceModeActive = true
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED
    ) {
      startVoiceInput()
    } else {
      statusLabel.text = "Microphone permission is needed for voice. You can still type below."
    }
  }

  /** Stop the current capture and prevent an automatic restart while the assistant is hidden. */
  fun pauseVoiceInput() {
    voiceModeActive = false
    cancelAutoListen()
    stopListening()
  }

  fun stopListening() {
    cancelAutoListen()
    recognizerActive = false
    updateMicButton()
    runCatching { speechRecognizer?.cancel() }
  }

  fun destroy() {
    pauseVoiceInput()
    runCatching { speechRecognizer?.destroy() }
    speechRecognizer = null
  }

  private fun updateMicButton() {
    micButton.text = if (recognizerActive) "■" else "🎙"
    micButton.contentDescription = if (recognizerActive) "Stop voice input" else "Start voice input"
    micButton.setTextColor(if (recognizerActive) Color.rgb(255, 187, 187) else Color.WHITE)
  }

  private fun cancelAutoListen() {
    autoListenRunnable?.let(::removeCallbacks)
    autoListenRunnable = null
  }

  private fun scheduleAutoListen(delayMs: Long) {
    cancelAutoListen()
    val next = Runnable {
      autoListenRunnable = null
      if (voiceModeActive &&
        lastRenderedAssistantState == AssistantState.IDLE &&
        !recognizerActive
      ) {
        startVoiceInput()
      }
    }
    autoListenRunnable = next
    postDelayed(next, delayMs)
  }

  private fun setAccountGate(message: String, showButton: Boolean) {
    transcriptScroll.visibility = GONE
    actionPanel.visibility = GONE
    composer.visibility = GONE
    accountPanel.visibility = VISIBLE
    accountPanel.removeAllViews()
    accountPanel.addView(label(message, 13f, Color.rgb(230, 238, 250), true))
    if (showButton) {
      accountPanel.addView(
        actionText("Open Theo to finish setup", Color.rgb(10, 23, 40), Color.rgb(185, 220, 255)) {
          onOpenTheo()
        },
        LayoutParams(LayoutParams.MATCH_PARENT, dp(44)).apply { topMargin = dp(12) }
      )
    }
  }

  private fun showWelcome() {
    transcript.removeAllViews()
    val welcome = LinearLayout(context).apply {
      orientation = VERTICAL
      gravity = Gravity.CENTER
      setPadding(dp(8), dp(18), dp(8), dp(18))
    }
    val mark = TextView(context).apply {
      text = "✦"
      textSize = 34f
      gravity = Gravity.CENTER
      setTextColor(Color.rgb(186, 218, 255))
    }
    welcome.addView(mark, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    welcome.addView(
      label("What can I do for you?", 21f, Color.rgb(239, 245, 255), true).apply {
        gravity = Gravity.CENTER
      },
      LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
        topMargin = dp(6)
      }
    )
    welcome.addView(
      label("Speak naturally. I can open apps, help with your phone, or answer questions.", 12f, Color.rgb(155, 176, 207), false).apply {
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(7), dp(12), dp(12))
      },
      LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    )

    val firstRow = LinearLayout(context).apply {
      orientation = HORIZONTAL
      gravity = Gravity.CENTER
    }
    firstRow.addView(
      actionText("Open Discord", Color.rgb(225, 238, 255), Color.argb(42, 160, 197, 245)) {
        onSendMessage("Can you open Discord for me?")
      },
      LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(5) }
    )
    firstRow.addView(
      actionText("Open last app", Color.rgb(225, 238, 255), Color.argb(42, 160, 197, 245)) {
        onSendMessage("Open the last app I was using")
      },
      LayoutParams(0, dp(42), 1f).apply { leftMargin = dp(5) }
    )
    welcome.addView(firstRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    welcome.addView(
      actionText("What's on my screen?", Color.rgb(225, 238, 255), Color.argb(28, 160, 197, 245)) {
        onSendMessage("What's on my screen?")
      },
      LayoutParams(LayoutParams.MATCH_PARENT, dp(42)).apply { topMargin = dp(8) }
    )
    transcript.addView(welcome, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
  }

  private fun submitInput() {
    val command = input.text?.toString()?.trim().orEmpty()
    if (command.isBlank()) return
    input.text?.clear()
    stopListening()
    onSendMessage(command)
  }

  private fun startVoiceInput() {
    if (recognizerActive) return
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
      statusLabel.text = "Microphone permission is needed. Open Theo's app settings to enable it."
      val settingsIntent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
      ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { context.startActivity(settingsIntent) }
      return
    }
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
      statusLabel.text = "No Android speech-recognition provider is available."
      return
    }

    try {
      if (speechRecognizer == null) {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).also { recognizer ->
          recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) {
              recognizerActive = true
              updateMicButton()
              statusLabel.text = "Listening · take your time."
            }
            override fun onBeginningOfSpeech() {
              recognizerActive = true
              updateMicButton()
              statusLabel.text = "Hearing you…"
            }
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
              statusLabel.text = "Got it · processing…"
            }
            override fun onError(error: Int) {
              val wasActive = recognizerActive
              recognizerActive = false
              updateMicButton()
              if (error == SpeechRecognizer.ERROR_CLIENT && !wasActive) return

              val partialText = input.text?.toString()?.trim().orEmpty()
              if (voiceModeActive &&
                partialText.isBlank() &&
                (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
                automaticRetryCount < 1
              ) {
                automaticRetryCount += 1
                statusLabel.text = "Didn't catch that · listening again…"
                postDelayed({ if (voiceModeActive) startVoiceInput() }, 450L)
                return
              }

              statusLabel.text = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error. Check the mic and try again."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission was not granted."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech provider network unavailable. Check your connection."
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "I didn't catch enough. You can edit the text or tap the mic to retry."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech service is busy. Try the mic again in a moment."
                SpeechRecognizer.ERROR_SERVER -> "Speech provider returned an error. Try again."
                else -> "Voice input failed. You can type instead."
              }
            }
            override fun onResults(results: android.os.Bundle?) {
              recognizerActive = false
              updateMicButton()
              automaticRetryCount = 0
              val spokenText = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
              if (spokenText.isNotBlank()) {
                input.setText(spokenText)
                input.setSelection(input.text.length)
                submitInput()
              } else {
                statusLabel.text = "No words were recognized. Tap the mic to try again."
              }
            }
            override fun onPartialResults(partialResults: android.os.Bundle?) {
              val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
              if (!partial.isNullOrBlank()) {
                input.setText(partial)
                input.setSelection(input.text.length)
                statusLabel.text = "Hearing you…"
              }
            }
            override fun onEvent(eventType: Int, params: android.os.Bundle?) = Unit
          })
        }
      }
      val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        // Ask compatible recognizers to tolerate natural pauses. Some OEM speech
        // providers ignore these hints, but they do not shorten the listening window.
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2_200)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4_500)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Theo")
      }
      // Mark the request active before calling into the provider. The Android
      // session may receive an initial onShow and an account-ready callback almost
      // together; this guard prevents two startListening calls racing each other.
      recognizerActive = true
      updateMicButton()
      statusLabel.text = "Starting microphone…"
      speechRecognizer?.startListening(intent)
    } catch (error: Exception) {
      recognizerActive = false
      updateMicButton()
      statusLabel.text = "Couldn't start voice input: ${error.localizedMessage ?: "speech provider error"}"
      TheoDiagnosticLogger.error("VOICE_ASSISTANT", "SpeechRecognizer could not start", error)
    }
  }

  private fun label(text: String, sizeSp: Float, color: Int, bold: Boolean): TextView =
    TextView(context).apply {
      this.text = text
      textSize = sizeSp
      setTextColor(color)
      if (bold) typeface = Typeface.DEFAULT_BOLD
    }

  private fun actionText(text: String, textColor: Int, fillColor: Int, onClick: () -> Unit): TextView =
    TextView(context).apply {
      this.text = text
      textSize = 12f
      typeface = Typeface.DEFAULT_BOLD
      gravity = Gravity.CENTER
      setTextColor(textColor)
      background = GradientDrawable().apply {
        cornerRadius = dp(18).toFloat()
        setColor(fillColor)
      }
      setPadding(dp(10), dp(8), dp(10), dp(8))
      setOnClickListener { onClick() }
    }

  private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

}
