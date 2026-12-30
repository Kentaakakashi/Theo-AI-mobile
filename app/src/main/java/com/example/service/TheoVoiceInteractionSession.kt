package com.example.service

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.example.MainActivity
import com.example.viewmodel.AccountViewModel
import com.example.viewmodel.TheoViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/** The system-owned assistant window. It shares Theo's app-scoped chat runtime. */
class TheoVoiceInteractionSession(context: Context) : VoiceInteractionSession(context) {

  private val application = context.applicationContext as Application
  private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val accountStore = ViewModelStore()
  private val accountOwner = object : ViewModelStoreOwner {
    override val viewModelStore: ViewModelStore = accountStore
  }
  private val accountViewModel by lazy {
    ViewModelProvider(
      accountOwner,
      ViewModelProvider.AndroidViewModelFactory.getInstance(application)
    )[AccountViewModel::class.java]
  }
  private val theoViewModel by lazy { TheoViewModel.getShared(application) }
  private var assistantView: TheoAssistantSessionView? = null

  override fun onCreateContentView(): android.view.View {
    val panel = TheoAssistantSessionView(
      context = application,
      onSendMessage = { text ->
        val account = accountViewModel.uiState.value
        if (!account.isConfigured || account.isReady) theoViewModel.sendMessage(text)
        else openTheoApp()
      },
      onConfirmAction = { action -> theoViewModel.executeDeviceAction(action) },
      onDismissAction = { theoViewModel.dismissPendingAction() },
      onSelectApp = { packageName -> theoViewModel.selectAppForPendingRequest(packageName) },
      onOpenTheo = ::openTheoApp,
      onCloseSession = { finish() }
    )
    assistantView = panel

    sessionScope.launch {
      var startedVoiceForInvocation = false
      accountViewModel.uiState.collect { state ->
        when {
          !state.isConfigured || state.isReady -> {
            panel.showReady()
            if (!startedVoiceForInvocation) {
              startedVoiceForInvocation = true
              panel.startVoiceInputForAssistantGesture()
            }
          }
          state.isLoading -> panel.showAccountLoading()
          else -> panel.showAccountRequired(
            state.error ?: "Sign in and finish your Theo profile before using the system assistant."
          )
        }
      }
    }
    sessionScope.launch { theoViewModel.messages.collect(panel::renderMessages) }
    sessionScope.launch { theoViewModel.uiState.collect(panel::renderState) }
    theoViewModel.refreshScreenAutomationStatus()
    return panel
  }

  override fun onShow(args: Bundle?, showFlags: Int) {
    super.onShow(args, showFlags)
    theoViewModel.refreshScreenAutomationStatus()
  }

  override fun onHide() {
    assistantView?.stopListening()
    super.onHide()
  }

  override fun onDestroy() {
    assistantView?.destroy()
    assistantView = null
    sessionScope.cancel()
    accountStore.clear()
    super.onDestroy()
  }

  private fun openTheoApp() {
    val intent = Intent(application, MainActivity::class.java).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startAssistantActivity(intent)
    } else {
      application.startActivity(intent)
    }
  }
}
