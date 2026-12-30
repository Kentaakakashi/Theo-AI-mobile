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

  init {
    orientation = VERTICAL
    setPadding(dp(18), dp(16), dp(18), dp(14))
    background = GradientDrawable(
      GradientDrawable.Orientation.TOP_BOTTOM,
      intArrayOf(Color.rgb(18, 25, 42), Color.rgb(8, 12, 23))
    ).apply {
      cornerRadius = dp(26).toFloat()
      setStroke(dp(1), Color.argb(48, 190, 215, 255))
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
    statusLabel.setTextColor(Color.rgb(170, 190, 220))
    statusLabel.setPadding(0, dp(12), 0, dp(9))
    addView(statusLabel, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

    transcriptScroll.isFillViewport = true
    transcriptScroll.isVerticalScrollBarEnabled = false
    transcriptScroll.addView(transcript)
    addView(
      transcriptScroll,
      LayoutParams(LayoutParams.MATCH_PARENT, dp(220), 1f)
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
    micButton.setOnClickListener { startVoiceInput() }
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
    statusLabel.text = "Ready. Say what you need, or type below."
  }

  /**
   * A deliberate Android assistant gesture is an explicit user invocation, so start
   * the normal one-shot speech recognizer immediately when the user has granted
   * microphone access. This is not an always-on hotword listener.
   */
  fun startVoiceInputForAssistantGesture() {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
      PackageManager.PERMISSION_GRANTED
    ) {
      startVoiceInput()
    } else {
      statusLabel.text = "Ready. Grant microphone access in Theo Settings to speak immediately; typing still works."
    }
  }

  fun stopListening() {
    runCatching { speechRecognizer?.stopListening() }
  }

  fun destroy() {
    runCatching { speechRecognizer?.cancel() }
    runCatching { speechRecognizer?.destroy() }
    speechRecognizer = null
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
    transcript.addView(
      label("Hey. I'm Theo. Open an app, ask a question, or give me a task.", 14f, Color.rgb(220, 232, 250), false)
    )
  }

  private fun submitInput() {
    val command = input.text?.toString()?.trim().orEmpty()
    if (command.isBlank()) return
    input.text?.clear()
    stopListening()
    onSendMessage(command)
  }

  private fun startVoiceInput() {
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
              statusLabel.text = "Listening. Speak your command."
            }
            override fun onBeginningOfSpeech() {
              statusLabel.text = "Hearing you…"
            }
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
              statusLabel.text = "Processing voice input…"
            }
            override fun onError(error: Int) {
              statusLabel.text = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission was not granted."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech provider network unavailable."
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Didn't catch that. Tap the mic and try again."
                else -> "Voice input failed. You can type instead."
              }
            }
            override fun onResults(results: android.os.Bundle?) {
              val spokenText = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
              if (spokenText.isNotBlank()) {
                input.setText(spokenText)
                submitInput()
              } else {
                statusLabel.text = "No words were recognized. Try again or type instead."
              }
            }
            override fun onPartialResults(partialResults: android.os.Bundle?) {
              val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
              if (!partial.isNullOrBlank()) statusLabel.text = partial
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
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Theo")
      }
      speechRecognizer?.startListening(intent)
    } catch (error: Exception) {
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
