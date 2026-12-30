package com.example

import android.os.Bundle
import android.content.Intent
import android.Manifest
import android.app.role.RoleManager
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.service.TheoDiagnosticLogger
import com.example.ui.components.LocalTheoGlassBackdrop
import com.example.ui.components.TheoBottomNavigation
import com.example.ui.screens.AccountGateScreen
import com.example.ui.screens.ActivityHistoryScreen
import com.example.ui.screens.CoreAssistantScreen
import com.example.ui.screens.DiagnosticConsoleScreen
import com.example.ui.screens.MemoryMatrixScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TheoDarkBackground
import com.example.ui.theme.TheoTheme
import com.example.viewmodel.AccountViewModel
import com.example.viewmodel.TheoViewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

class MainActivity : ComponentActivity() {

  private val viewModel: TheoViewModel by lazy { TheoViewModel.getShared(application) }
  private val accountViewModel: AccountViewModel by viewModels()

  private var isDefaultAssistant by mutableStateOf(false)
  private var hasMicrophonePermission by mutableStateOf(false)

  private val assistantRoleLauncher =
    registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      refreshAssistantCapabilities()
    }

  private val microphonePermissionLauncher =
    registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasMicrophonePermission = granted
    }

  private fun refreshAssistantCapabilities() {
    isDefaultAssistant = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
      getSystemService(RoleManager::class.java)?.let { roleManager ->
        roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT) &&
          roleManager.isRoleHeld(RoleManager.ROLE_ASSISTANT)
      } == true
    } else false
    hasMicrophonePermission = ContextCompat.checkSelfPermission(
      this,
      Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
  }

  private fun requestTheoAssistantRole() {
    if (isDefaultAssistant) {
      runCatching {
        startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
      }.onFailure {
        TheoDiagnosticLogger.error("VOICE_ASSISTANT", "Could not open default assistant settings", it)
      }
      return
    }
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
      val roleManager = getSystemService(RoleManager::class.java)
      if (roleManager?.isRoleAvailable(RoleManager.ROLE_ASSISTANT) == true) {
        assistantRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT))
        return
      }
    }
    runCatching {
      startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
    }.onFailure {
      TheoDiagnosticLogger.error("VOICE_ASSISTANT", "Could not open default assistant settings", it)
    }
  }

  private fun requestTheoMicrophonePermission() {
    microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    refreshAssistantCapabilities()
    TheoDiagnosticLogger.initialize(applicationContext)
    TheoDiagnosticLogger.info("LIFECYCLE", "MainActivity onCreate", "savedInstanceState=${savedInstanceState != null}")
    val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
      TheoDiagnosticLogger.error("CRASH", "Uncaught exception on thread ${thread.name}", throwable)
      previousHandler?.uncaughtException(thread, throwable)
    }
    setContent {
      TheoTheme {
        val accountState by accountViewModel.uiState.collectAsState()
        if (!accountState.isConfigured || accountState.isReady) {
          TheoMainContent(
            viewModel = viewModel,
            isDefaultAssistant = isDefaultAssistant,
            hasMicrophonePermission = hasMicrophonePermission,
            onSetDefaultAssistant = ::requestTheoAssistantRole,
            onRequestMicrophonePermission = ::requestTheoMicrophonePermission
          )
        } else {
          AccountGateScreen(
            state = accountState,
            onGoogleSignIn = { accountViewModel.signIn(this@MainActivity) },
            onSaveProfile = { username, displayName ->
              accountViewModel.saveProfile(username, displayName)
            }
          )
        }
      }
    }
  }

  override fun onStart() { super.onStart(); TheoDiagnosticLogger.info("LIFECYCLE", "MainActivity onStart") }
  override fun onResume() {
    super.onResume()
    TheoDiagnosticLogger.info("LIFECYCLE", "MainActivity onResume")
    viewModel.refreshScreenAutomationStatus()
    refreshAssistantCapabilities()
  }
  override fun onPause() { TheoDiagnosticLogger.info("LIFECYCLE", "MainActivity onPause"); super.onPause() }
  override fun onDestroy() { TheoDiagnosticLogger.info("LIFECYCLE", "MainActivity onDestroy", "changingConfigurations=$isChangingConfigurations"); super.onDestroy() }
}

@Composable
fun TheoMainContent(
  viewModel: TheoViewModel,
  isDefaultAssistant: Boolean,
  hasMicrophonePermission: Boolean,
  onSetDefaultAssistant: () -> Unit,
  onRequestMicrophonePermission: () -> Unit
) {
  val ambientBackdrop = rememberLayerBackdrop(onDraw = {
    val glowA = Offset(size.width * 0.88f, size.height * 0.18f)
    val glowB = Offset(size.width * 0.08f, size.height * 0.70f)
    drawRect(Brush.verticalGradient(listOf(Color(0xFF10172A), Color(0xFF060811), Color(0xFF080B16))))
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x283A9BFF), Color(0x0D5972DF), Color.Transparent),
        center = glowA,
        radius = size.minDimension * 0.82f
      ),
      radius = size.minDimension * 0.82f,
      center = glowA
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x242E5BCA), Color(0x0D6B43A5), Color.Transparent),
        center = glowB,
        radius = size.minDimension * 0.76f
      ),
      radius = size.minDimension * 0.76f,
      center = glowB
    )
  })
  val uiState by viewModel.uiState.collectAsState()
  val context = LocalContext.current
  val memoryFolderPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocumentTree()
  ) { uri ->
    if (uri != null) {
      val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
      val permissionGranted = runCatching {
        context.contentResolver.takePersistableUriPermission(uri, flags)
      }.isSuccess
      if (permissionGranted) viewModel.setPersistentScreenMemoryFolder(uri.toString())
    }
  }
  val messages by viewModel.messages.collectAsState()
  val memories by viewModel.memories.collectAsState()
  val activities by viewModel.activities.collectAsState()

  // Handle hardware back navigation: return to Core tab if on secondary tab
  BackHandler(enabled = uiState.currentTab != 0) {
    viewModel.setTab(0)
  }

  CompositionLocalProvider(
    LocalTheoGlassBackdrop provides ambientBackdrop
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(TheoDarkBackground)
    ) {
      // Keep the captured scene full-height beneath the floating dock. A Scaffold bottomBar
      // shortens the source area and leaves the glass dock trying to refract an empty strip.
      Box(
        modifier = Modifier
          .fillMaxSize()
          .layerBackdrop(ambientBackdrop)
      ) {
      Canvas(Modifier.fillMaxSize()) {
        val glowA = Offset(size.width * 0.88f, size.height * 0.18f)
        val glowB = Offset(size.width * 0.08f, size.height * 0.70f)
        drawRect(Brush.verticalGradient(listOf(Color(0xFF10172A), Color(0xFF060811), Color(0xFF080B16))))
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0x283A9BFF), Color(0x0D5972DF), Color.Transparent),
            center = glowA,
            radius = size.minDimension * 0.82f
          ),
          radius = size.minDimension * 0.82f,
          center = glowA
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0x242E5BCA), Color(0x0D6B43A5), Color.Transparent),
            center = glowB,
            radius = size.minDimension * 0.76f
          ),
          radius = size.minDimension * 0.76f,
          center = glowB
        )
      }
      AnimatedContent(
        modifier = Modifier.fillMaxSize().padding(bottom = 108.dp),
        targetState = uiState.currentTab,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "TabContentAnimation"
      ) { targetTab ->
        when (targetTab) {
          0 -> CoreAssistantScreen(
            uiState = uiState,
            messages = messages,
            onSendMessage = { viewModel.sendMessage(it) },
            onInputChange = { viewModel.setInputText(it) },
            onOrbClick = { viewModel.onOrbClicked() },
            onToggleSpeech = { viewModel.toggleSpeech() },
            onOpenSettings = { viewModel.setTab(4) },
            onExecuteAction = { viewModel.executeDeviceAction(it) },
            onDismissAction = { viewModel.dismissPendingAction() },
            onSelectApp = { viewModel.selectAppForPendingRequest(it) },
            onCancelAppSelection = { viewModel.dismissAppSelection() }
          )

          1 -> MemoryMatrixScreen(
            memories = memories,
            searchQuery = uiState.memorySearchQuery,
            selectedCategory = uiState.selectedCategoryFilter,
            onSearchChange = { viewModel.setMemorySearchQuery(it) },
            onCategorySelect = { viewModel.setCategoryFilter(it) },
            onAddMemory = { cat, k, v -> viewModel.addMemory(cat, k, v) },
            onUpdateMemory = { id, cat, k, v -> viewModel.updateMemory(id, cat, k, v) },
            onDeleteMemory = { viewModel.deleteMemory(it) }
          )

          2 -> ActivityHistoryScreen(
            activities = activities,
            onClearHistory = { viewModel.clearActivities() }
          )

          3 -> DiagnosticConsoleScreen()

          4 -> SettingsScreen(
            uiState = uiState,
            isDefaultAssistant = isDefaultAssistant,
            hasMicrophonePermission = hasMicrophonePermission,
            onSetDefaultAssistant = onSetDefaultAssistant,
            onRequestMicrophonePermission = onRequestMicrophonePermission,
            onSaveSettings = { model, anim, key, groqKey ->
              viewModel.updateSettings(model, anim, key, groqKey)
            },
            onTestQwen = { viewModel.prepareLocalQwen() },
            onTestGemini = { viewModel.testGeminiConnection() },
            onTestGroq = { viewModel.testGroqConnection() },
            onClearChat = { viewModel.clearChatHistory() },
            onToggleSpeech = { viewModel.toggleSpeech() },
            isScreenAutomationEnabled = uiState.isScreenAutomationEnabled,
            isNotificationAccessEnabled = uiState.isNotificationAccessEnabled,
            isScreenAutomationRunning = uiState.isScreenAutomationRunning,
            isLiveScreenSenseEnabled = uiState.isLiveScreenSenseEnabled,
            hasPersistentScreenMemoryFolder = uiState.hasPersistentScreenMemoryFolder,
            onChoosePersistentScreenMemoryFolder = { memoryFolderPicker.launch(null) },
            onConfigureScreenAutomation = { viewModel.openAccessibilitySettings() },
            onConfigureNotificationAccess = { viewModel.openNotificationAccessSettings() },
            onToggleLiveScreenSense = { viewModel.toggleLiveScreenSense() },
            onStopScreenAutomation = { viewModel.stopScreenAutomation() },
            onOpenMemory = { viewModel.setTab(1) }
          )
        }
      }
    }
      TheoBottomNavigation(
        currentTab = uiState.currentTab,
        onTabSelected = { viewModel.setTab(it) },
        modifier = Modifier.align(Alignment.BottomCenter)
      )
    }
  }
}
