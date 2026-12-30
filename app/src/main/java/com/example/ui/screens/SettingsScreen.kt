package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.composables.icons.lucide.R as LucideR
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AiModelType
import com.example.model.AnimationIntensity
import com.example.service.DeviceActionHandler
import com.example.service.parseGeminiApiKeys
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.TheoCyan
import com.example.ui.theme.TheoDarkBackground
import com.example.ui.theme.TheoErrorRed
import com.example.ui.theme.TheoOnlineGreen
import com.example.ui.theme.TheoSurfaceBorder
import com.example.ui.theme.TheoSurfaceBorderSubtle
import com.example.ui.theme.TheoSurfaceCard
import com.example.ui.theme.TheoSurfaceDeep
import com.example.ui.theme.TheoSurfaceGlass
import com.example.ui.theme.TheoTextMuted
import com.example.ui.theme.TheoTextPrimary
import com.example.ui.theme.TheoTextSecondary
import com.example.ui.theme.TheoViolet
import com.example.ui.theme.TheoWarningAmber
import com.example.viewmodel.TheoUiState

@Composable
fun SettingsScreen(
  uiState: TheoUiState,
  isDefaultAssistant: Boolean,
  hasMicrophonePermission: Boolean,
  onSetDefaultAssistant: () -> Unit,
  onRequestMicrophonePermission: () -> Unit,
  onSaveSettings: (AiModelType, AnimationIntensity, String, String) -> Unit,
  onTestQwen: () -> Unit,
  onTestGemini: () -> Unit,
  onTestGroq: () -> Unit,
  onClearChat: () -> Unit,
  onToggleSpeech: () -> Unit,
  isScreenAutomationEnabled: Boolean,
  isNotificationAccessEnabled: Boolean,
  isScreenAutomationRunning: Boolean,
  isLiveScreenSenseEnabled: Boolean,
  hasPersistentScreenMemoryFolder: Boolean,
  onChoosePersistentScreenMemoryFolder: () -> Unit,
  onConfigureScreenAutomation: () -> Unit,
  onConfigureNotificationAccess: () -> Unit = {},
  onToggleLiveScreenSense: () -> Unit,
  onStopScreenAutomation: () -> Unit,
  onOpenMemory: () -> Unit,
  modifier: Modifier = Modifier
) {
  var selectedModel by remember(uiState.activeModel) { mutableStateOf(uiState.activeModel) }
  var selectedIntensity by remember(uiState.animationIntensity) { mutableStateOf(uiState.animationIntensity) }
  var apiKeyInput by remember(uiState.customApiKey) { mutableStateOf(uiState.customApiKey) }
  var groqApiKeyInput by remember(uiState.groqApiKey) { mutableStateOf(uiState.groqApiKey) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Transparent)
      .statusBarsPadding()

  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp)
    ) {
      Spacer(modifier = Modifier.height(8.dp))
      // Title
      Text(
        text = "Settings",
        color = TheoTextPrimary,
        fontSize = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.65).sp
      )
      Text(
        text = "Make Theo work the way you want",
        color = TheoCyan,
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal
      )

      Spacer(modifier = Modifier.height(16.dp))

      SettingsSectionHeader(icon = LucideR.drawable.lucide_ic_sparkles, title = "System assistant")
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .liquidGlassSurface(RoundedCornerShape(12.dp), tint = TheoSurfaceGlass, gloss = 0.14f)
          .border(1.dp, if (isDefaultAssistant) TheoCyan.copy(alpha = 0.45f) else TheoSurfaceBorderSubtle, RoundedCornerShape(12.dp))
          .padding(14.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
          Text(
            text = if (isDefaultAssistant) "THEO IS YOUR DEFAULT ASSISTANT" else "Use Theo outside the app",
            color = if (isDefaultAssistant) TheoOnlineGreen else TheoTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Set Theo as Android's digital assistant to open its compact chat panel from the system assistant gesture. Whether long-pressing the power button launches that gesture is controlled by OriginOS.",
            color = TheoTextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp
          )
          Button(
            onClick = onSetDefaultAssistant,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = if (isDefaultAssistant) TheoSurfaceCard else TheoCyan)
          ) {
            Text(
              if (isDefaultAssistant) "Manage default assistant" else "Make Theo my default assistant",
              color = if (isDefaultAssistant) TheoCyan else TheoDarkBackground,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (hasMicrophonePermission) "Microphone permission granted" else "Voice input permission needed",
                color = if (hasMicrophonePermission) TheoOnlineGreen else TheoWarningAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
              )
              Text(
                text = "Voice capture starts only after you invoke Theo or tap the mic. No always-listening wake word is enabled.",
                color = TheoTextSecondary,
                fontSize = 10.sp,
                lineHeight = 14.sp
              )
            }
            Button(
              onClick = onRequestMicrophonePermission,
              enabled = !hasMicrophonePermission,
              colors = ButtonDefaults.buttonColors(containerColor = TheoSurfaceCard)
            ) {
              Text(if (hasMicrophonePermission) "Granted" else "Allow", color = TheoCyan, fontSize = 11.sp)
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Section 1: Model Selection
      SettingsSectionHeader(icon = LucideR.drawable.lucide_ic_cloud, title = "AI model")
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AiModelType.entries.forEach { model ->
          val isSelected = selectedModel == model
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(if (isSelected) TheoSurfaceGlass else TheoSurfaceCard)
              .liquidGlassSurface(RoundedCornerShape(12.dp), tint = if (isSelected) TheoSurfaceGlass else TheoSurfaceCard, gloss = if (isSelected) 0.14f else 0.06f)
              .border(
                if (isSelected) 1.dp else 0.8.dp,
                if (isSelected) TheoCyan.copy(alpha = 0.38f) else TheoSurfaceBorderSubtle,
                RoundedCornerShape(12.dp)
              )
              .clickable {
                selectedModel = model
                onSaveSettings(model, selectedIntensity, apiKeyInput, groqApiKeyInput)
              }
              .padding(12.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(18.dp)
                  .clip(CircleShape)
                  .border(2.dp, if (isSelected) TheoCyan else TheoTextMuted, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                if (isSelected) {
                  Box(
                    modifier = Modifier
                      .size(10.dp)
                      .clip(CircleShape)
                      .background(TheoCyan)
                  )
                }
              }

              Spacer(modifier = Modifier.width(12.dp))

              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = model.displayName,
                    color = TheoTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "[${model.shortBadge}]",
                    color = if (model == AiModelType.LOCAL_QWEN) TheoWarningAmber else TheoCyan,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = if (model == AiModelType.LOCAL_QWEN) {
                    "Qwen3-1.7B runs inside Theo on this phone. Download the model once below; no Termux server or host URL is needed."
                  } else model.description,
                  color = TheoTextSecondary,
                  fontSize = 11.sp,
                  lineHeight = 15.sp
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      Spacer(modifier = Modifier.height(8.dp))

      // Native on-device Qwen model setup: the model weights are downloaded once,
      // then loaded directly by llama.cpp inside this app (no localhost server).
      SettingsSectionHeader(icon = LucideR.drawable.lucide_ic_smartphone, title = "On-device Qwen Runtime")
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color.Transparent)
                .liquidGlassSurface(RoundedCornerShape(12.dp), tint = TheoSurfaceGlass, gloss = 0.12f)
          .border(1.dp, TheoSurfaceBorderSubtle, RoundedCornerShape(12.dp))
          .padding(14.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Download and load Qwen3-1.7B Q4_K_M for offline text generation. The model is saved to Download/qwen-model/Qwen3-1.7B-Q4_K_M.gguf, outside Theo's app data, so it remains after uninstall/reinstall. Theo creates Download/qwen-model automatically if it does not exist. Android will ask you to allow Theo to manage files for this persistent storage. The first download is about 1.11 GB; inference uses phone RAM and CPU. The model is not bundled in the APK.",
            color = TheoTextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
          )
          Button(
            onClick = onTestQwen,
            enabled = !uiState.isTestingQwen,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = TheoSurfaceCard)
          ) {
            if (uiState.isTestingQwen) {
              CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                strokeWidth = 2.dp,
                color = TheoCyan
              )
              Spacer(modifier = Modifier.width(7.dp))
              Text("Preparing local Qwen…", color = TheoCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            } else {
              Icon(
                painter = painterResource(id = LucideR.drawable.lucide_ic_refresh_cw),
                contentDescription = null,
                tint = TheoCyan,
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(7.dp))
              Text(
                if (uiState.qwenStatusMessage.startsWith("Ready")) "Verify / Load Qwen" else "Download & Load Qwen (~1.1 GB)",
                color = TheoCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
              )
            }
          }
          Text(
            text = uiState.qwenStatusMessage,
            color = when {
              uiState.qwenStatusMessage.startsWith("Ready") -> TheoOnlineGreen
              uiState.isTestingQwen -> TheoCyan
              uiState.qwenStatusMessage.contains("failed", ignoreCase = true) ||
                uiState.qwenStatusMessage.contains("error", ignoreCase = true) -> TheoWarningAmber
              else -> TheoTextMuted
            },
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            lineHeight = 14.sp
          )
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Section 3: Gemini Cloud API Keys
      SettingsSectionHeader(icon = LucideR.drawable.lucide_ic_key_round, title = "Gemini API keys")
      val configuredApiKeys = parseGeminiApiKeys(apiKeyInput)
      var apiKeyDraft by remember { mutableStateOf("") }
      var editingApiKeyIndex by remember { mutableStateOf<Int?>(null) }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color.Transparent)
                .liquidGlassSurface(RoundedCornerShape(12.dp), tint = TheoSurfaceGlass, gloss = 0.12f)
          .border(1.dp, TheoSurfaceBorderSubtle, RoundedCornerShape(12.dp))
          .padding(14.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Add each Gemini API key separately. Paste a key below, then tap Add API. You can edit or remove any saved key. Use a key created in Google AI Studio—not an OAuth token, Google password, or service-account JSON. Keys are stored privately on this device and excluded from Android backup. Theo uses only your configured keys (no simulated AI answers).",
            color = TheoTextSecondary,
            fontSize = 12.sp,
            lineHeight = 16.sp
          )

          Button(
            onClick = onTestGemini,
            enabled = !uiState.isTestingGemini && configuredApiKeys.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = TheoSurfaceCard)
          ) {
            if (uiState.isTestingGemini) {
              CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = TheoCyan)
              Spacer(modifier = Modifier.width(7.dp))
            } else {
              Icon(painter = painterResource(id = LucideR.drawable.lucide_ic_refresh_cw), contentDescription = null, tint = TheoCyan, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(7.dp))
            }
            Text("Test Gemini API", color = TheoCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }

          Text(
            text = uiState.geminiStatusMessage,
            color = when {
              uiState.geminiStatusMessage.startsWith("Connected") -> TheoOnlineGreen
              uiState.isTestingGemini -> TheoCyan
              uiState.geminiStatusMessage == "Not tested yet" -> TheoTextMuted
              else -> TheoWarningAmber
            },
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            lineHeight = 14.sp
          )

          if (configuredApiKeys.isEmpty()) {
            Text(
              text = "NO API KEYS CONFIGURED",
              color = TheoWarningAmber,
              fontFamily = FontFamily.Monospace,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
          } else {
            configuredApiKeys.forEachIndexed { index, key ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(Color.Transparent)
                .liquidGlassSurface(RoundedCornerShape(8.dp), tint = TheoSurfaceDeep, gloss = 0.06f)
                  .border(1.dp, TheoSurfaceBorderSubtle, RoundedCornerShape(8.dp))
                  .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "API ${index + 1}",
                    color = TheoTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = "••••••••" + key.takeLast(4),
                    color = TheoTextSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                  )
                }
                Button(
                  onClick = {
                    apiKeyDraft = key
                    editingApiKeyIndex = index
                  },
                  contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = TheoSurfaceCard)
                ) {
                  Text("Edit", color = TheoCyan, fontSize = 11.sp)
                }
                Button(
                  onClick = {
                    val updatedKeys = configuredApiKeys.toMutableList().also { it.removeAt(index) }
                    apiKeyInput = updatedKeys.joinToString("\n")
                    editingApiKeyIndex = null
                    apiKeyDraft = ""
                    onSaveSettings(selectedModel, selectedIntensity, apiKeyInput, groqApiKeyInput)
                  },
                  contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = TheoErrorRed.copy(alpha = 0.16f))
                ) {
                  Text("Delete", color = TheoErrorRed, fontSize = 11.sp)
                }
              }
            }
          }

          OutlinedTextField(
            value = apiKeyDraft,
            onValueChange = { apiKeyDraft = it },
            placeholder = { Text("Paste Gemini API key here") },
            label = { Text(if (editingApiKeyIndex == null) "New API key" else "Edit API key ${editingApiKeyIndex!! + 1}") },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
              fontFamily = FontFamily.Monospace,
              fontSize = 12.sp,
              color = TheoTextPrimary
            ),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = TheoCyan,
              unfocusedBorderColor = TheoSurfaceBorder
            ),
            modifier = Modifier.fillMaxWidth()
          )

          if (apiKeyDraft.isNotBlank()) {
            Button(
              onClick = {
                val cleanKey = apiKeyDraft.trim()
                val updatedKeys = configuredApiKeys.toMutableList()
                val editIndex = editingApiKeyIndex
                if (editIndex != null && editIndex in updatedKeys.indices) {
                  updatedKeys[editIndex] = cleanKey
                } else if (cleanKey !in updatedKeys) {
                  updatedKeys.add(cleanKey)
                }
                apiKeyInput = updatedKeys.distinct().joinToString("\n")
                onSaveSettings(selectedModel, selectedIntensity, apiKeyInput, groqApiKeyInput)
                apiKeyDraft = ""
                editingApiKeyIndex = null
              },
              modifier = Modifier.fillMaxWidth(),
              colors = ButtonDefaults.buttonColors(containerColor = TheoCyan)
            ) {
              Icon(
                painter = painterResource(id = LucideR.drawable.lucide_ic_check),
                contentDescription = null,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(if (editingApiKeyIndex == null) "Add API" else "Save API", color = TheoDarkBackground, fontWeight = FontWeight.Bold)
            }
          }

          if (editingApiKeyIndex != null) {
            Button(
              onClick = {
                apiKeyDraft = ""
                editingApiKeyIndex = null
              },
              modifier = Modifier.fillMaxWidth(),
              colors = ButtonDefaults.buttonColors(containerColor = TheoSurfaceCard)
            ) {
              Text("Cancel edit", color = TheoTextSecondary)
            }
          }

          Text(
            text = "HTTP 401 usually means a key is invalid. HTTP 403 can indicate project/API access or key restrictions.",
            color = TheoTextMuted,
            fontSize = 10.sp,
            lineHeight = 14.sp
          )
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      Spacer(modifier = Modifier.height(20.dp))

      // Groq cloud vision provider credentials. Stored locally; never hard-code keys.
      SettingsSectionHeader(icon = LucideR.drawable.lucide_ic_key_round, title = "Groq Qwen Vision Credentials")
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color.Transparent)
                .liquidGlassSurface(RoundedCornerShape(12.dp), tint = TheoSurfaceGlass, gloss = 0.12f)
          .border(1.dp, TheoSurfaceBorderSubtle, RoundedCornerShape(12.dp))
          .padding(14.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Used for cloud screenshot understanding with Groq-hosted Qwen vision. Screenshots are sent only when you explicitly run a screen task. Keep this key private; never paste it into chat.",
            color = TheoTextSecondary,
            fontSize = 12.sp,
            lineHeight = 16.sp
          )
          OutlinedTextField(
            value = groqApiKeyInput,
            onValueChange = {
              groqApiKeyInput = it
              onSaveSettings(selectedModel, selectedIntensity, apiKeyInput, it)
            },
            label = { Text("Groq API key") },
            placeholder = { Text("gsk_…") },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
              fontFamily = FontFamily.Monospace,
              fontSize = 12.sp,
              color = TheoTextPrimary
            ),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = TheoCyan,
              unfocusedBorderColor = TheoSurfaceBorder
            ),
            modifier = Modifier.fillMaxWidth()
          )
          Button(
            onClick = onTestGroq,
            enabled = !uiState.isTestingGroq && groqApiKeyInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = TheoSurfaceCard)
          ) {
            if (uiState.isTestingGroq) {
              CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = TheoCyan)
              Spacer(modifier = Modifier.width(6.dp))
            } else {
              Icon(painter = painterResource(id = LucideR.drawable.lucide_ic_refresh_cw), contentDescription = null, tint = TheoCyan, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(6.dp))
            }
            Text("Test Groq API", color = TheoCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
          Text(
            text = uiState.groqStatusMessage,
            color = when {
              uiState.groqStatusMessage.startsWith("Groq API key accepted") -> TheoOnlineGreen
              uiState.isTestingGroq || uiState.groqStatusMessage == "Not tested yet" -> TheoTextMuted
              else -> TheoWarningAmber
            },
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            lineHeight = 14.sp
          )
          Text(
            text = if (groqApiKeyInput.isBlank()) "NOT CONFIGURED" else "KEY SAVED ON THIS DEVICE",
            color = if (groqApiKeyInput.isBlank()) TheoWarningAmber else TheoOnlineGreen,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      // Section 4: Motion & Battery Optimization
      SettingsSectionHeader(icon = LucideR.drawable.lucide_ic_sliders_horizontal, title = "Motion & Thermal Profile")
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AnimationIntensity.entries.forEach { intensity ->
          val isSelected = selectedIntensity == intensity
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(if (isSelected) TheoSurfaceGlass else TheoSurfaceCard)
              .liquidGlassSurface(RoundedCornerShape(12.dp), tint = if (isSelected) TheoSurfaceGlass else TheoSurfaceCard, gloss = if (isSelected) 0.14f else 0.06f)
              .border(1.dp, if (isSelected) TheoViolet.copy(alpha = 0.30f) else TheoSurfaceBorderSubtle, RoundedCornerShape(12.dp))
              .clickable {
                selectedIntensity = intensity
                onSaveSettings(selectedModel, intensity, apiKeyInput, groqApiKeyInput)
              }
              .padding(12.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = intensity.label,
                color = if (isSelected) TheoViolet else TheoTextPrimary,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
              )
              if (isSelected) {
                Icon(
                  painter = painterResource(id = LucideR.drawable.lucide_ic_check),
                  contentDescription = null,
                  tint = TheoViolet,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Section 5: Voice & Speech Output
      SettingsSectionHeader(icon = LucideR.drawable.lucide_ic_volume_2, title = "Voice Synthesis (TTS)")
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color.Transparent)
                .liquidGlassSurface(RoundedCornerShape(12.dp), tint = TheoSurfaceGlass, gloss = 0.12f)
          .border(1.dp, TheoSurfaceBorderSubtle, RoundedCornerShape(12.dp))
          .padding(14.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "Speak Responses",
              color = TheoTextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Choose how Theo sounds using Android text-to-speech",
              color = TheoTextSecondary,
              fontSize = 11.sp
            )
          }

          Switch(
            checked = uiState.isSpeechEnabled,
            onCheckedChange = { onToggleSpeech() },
            colors = SwitchDefaults.colors(
              checkedThumbColor = TheoCyan,
              checkedTrackColor = TheoCyan.copy(alpha = 0.3f),
              uncheckedThumbColor = TheoTextMuted,
              uncheckedTrackColor = TheoSurfaceDeep
            )
          )
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      SettingsSectionHeader(icon = LucideR.drawable.lucide_ic_shield_check, title = "Notification & Playback Access")
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color.Transparent)
                .liquidGlassSurface(RoundedCornerShape(12.dp), tint = TheoSurfaceGlass, gloss = 0.12f)
          .border(1.dp, TheoSurfaceBorderSubtle, RoundedCornerShape(12.dp))
          .padding(14.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = if (isNotificationAccessEnabled) "Notification access enabled" else "Notification access not enabled",
            color = if (isNotificationAccessEnabled) TheoOnlineGreen else TheoTextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Optional Android-granted access lets Theo inspect active media-session metadata (track, artist and playback state) and, only for explicit related requests, read recent notification previews. Previews can contain private content. Theo does not separately cache raw previews or write them to diagnostic logs, and does not include them in unrelated tasks. Theo's answer may be saved in chat history like other replies and may mention relevant details. After verified playback, Theo may store an app-specific workflow hint containing only generic action types—not song titles, chat text, screenshots or notification previews. Enable this only if you want those features.",
            color = TheoTextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp
          )
          Button(
            onClick = onConfigureNotificationAccess,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = TheoSurfaceCard)
          ) {
            Text(if (isNotificationAccessEnabled) "Manage Notification Access" else "Enable Notification & Playback Access", color = TheoCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Live Screen Sense is separate from task automation and only runs after an explicit toggle.
      SettingsSectionHeader(icon = LucideR.drawable.lucide_ic_scan_eye, title = "Live Screen Sense")
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color.Transparent)
          .liquidGlassSurface(RoundedCornerShape(12.dp), tint = TheoSurfaceGlass, gloss = 0.14f)
          .border(1.dp, if (isLiveScreenSenseEnabled) TheoCyan.copy(alpha = 0.55f) else TheoSurfaceBorderSubtle, RoundedCornerShape(12.dp))
          .padding(14.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isLiveScreenSenseEnabled) "SCREEN SENSE ACTIVE" else "Screen Sense is off",
                color = if (isLiveScreenSenseEnabled) TheoOnlineGreen else TheoTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Periodic screen understanding with a floating live capsule.",
                color = TheoTextSecondary,
                fontSize = 11.sp
              )
            }
            Box(
              modifier = Modifier.size(8.dp).clip(CircleShape)
                .background(if (isLiveScreenSenseEnabled) TheoOnlineGreen else TheoTextMuted)
            )
          }
          Text(
            text = "When enabled, Theo captures a frame about every 5 seconds while another app is foregrounded, then asks Gemini to describe what is visible. If Gemini fails and a Groq key is configured, Groq may be used as an alternate. Frames are sent over the internet for analysis, held in memory only, and not saved by Theo. This is periodic sampling—not a continuous video stream. Avoid enabling it on passwords, banking, private chats, or other sensitive screens. Android 11+ and Theo's Accessibility permission are required.",
            color = TheoTextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp
          )
          Text(
            text = if (hasPersistentScreenMemoryFolder) "Persistent app memory folder: connected" else "Persistent app memory: not configured",
            color = if (hasPersistentScreenMemoryFolder) TheoOnlineGreen else TheoWarningAmber,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
          )
          Text(
            text = "Theo can save screen descriptions and recall what it learned about each app. Screenshots themselves are never stored. Choose a folder outside Theo so the memory file can survive app updates and normally an uninstall.",
            color = TheoTextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp
          )
          Button(
            onClick = onChoosePersistentScreenMemoryFolder,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = TheoSurfaceCard)
          ) {
            Text(if (hasPersistentScreenMemoryFolder) "Change Persistent Memory Folder" else "Choose Persistent Memory Folder", color = TheoCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = onToggleLiveScreenSense,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isLiveScreenSenseEnabled) TheoErrorRed.copy(alpha = 0.18f) else TheoCyan
            )
          ) {
            Text(
              if (isLiveScreenSenseEnabled) "Stop Live Screen Sense" else "Start Live Screen Sense",
              color = if (isLiveScreenSenseEnabled) TheoErrorRed else TheoDarkBackground,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Screen-aware automation: opt-in Android accessibility tree, no screenshot persistence.
      SettingsSectionHeader(icon = LucideR.drawable.lucide_ic_workflow, title = "Screen-aware Automation")
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color.Transparent)
                .liquidGlassSurface(RoundedCornerShape(12.dp), tint = TheoSurfaceGlass, gloss = 0.12f)
          .border(1.dp, TheoSurfaceBorderSubtle, RoundedCornerShape(12.dp))
          .padding(14.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isScreenAutomationEnabled) "Accessibility service enabled" else "Accessibility service not enabled",
                color = if (isScreenAutomationEnabled) TheoOnlineGreen else TheoTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = if (isScreenAutomationRunning) "A screen task is currently running" else "Inspect accessible labels and operate controls in other apps at your request.",
                color = TheoTextSecondary,
                fontSize = 11.sp
              )
            }
            Button(
              onClick = onConfigureScreenAutomation,
              colors = ButtonDefaults.buttonColors(containerColor = TheoSurfaceCard)
            ) {
              Text(if (isScreenAutomationEnabled) "Manage" else "Enable", color = TheoCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
          }
          Text(
            text = "Screen labels are sent to the selected planner while a screen task runs. On Android 11+, Theo attempts one-off screenshot capture; screenshots may be sent to Groq Qwen vision or your configured Gemini fallback for that task only and are not saved. Editable values are excluded from the accessibility tree, but may be visible in a screenshot. Some devices block native screenshot capture; Theo retries one transient failure, then continues only with available accessible information. Coordinate taps are rejected unless a current visual description explicitly identifies a control and no accessible controls are available.",
            color = TheoTextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp
          )
          if (isScreenAutomationRunning) {
            Button(
              onClick = onStopScreenAutomation,
              colors = ButtonDefaults.buttonColors(containerColor = TheoErrorRed.copy(alpha = 0.18f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text("Stop running task", color = TheoErrorRed, fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Section 6: Data & Chat History
      SettingsSectionHeader(icon = LucideR.drawable.lucide_ic_message_square, title = "Data & chat history")
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color.Transparent)
          .liquidGlassSurface(RoundedCornerShape(12.dp), tint = TheoSurfaceGlass, gloss = 0.12f)
          .border(1.dp, TheoSurfaceBorderSubtle, RoundedCornerShape(12.dp))
          .padding(14.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Saved memories", color = TheoTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("Review, correct, and remove facts Theo keeps on this phone.", color = TheoTextSecondary, fontSize = 11.sp)
          }
          Button(onClick = onOpenMemory) {
            Text("Manage", fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color.Transparent)
                .liquidGlassSurface(RoundedCornerShape(12.dp), tint = TheoSurfaceGlass, gloss = 0.12f)
          .border(1.dp, TheoSurfaceBorderSubtle, RoundedCornerShape(12.dp))
          .padding(14.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "Clear chat history",
              color = TheoTextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Removes conversation messages. Saved memories stay.",
              color = TheoTextSecondary,
              fontSize = 11.sp
            )
          }

          Button(
            onClick = onClearChat,
            colors = ButtonDefaults.buttonColors(containerColor = TheoErrorRed.copy(alpha = 0.2f)),
            modifier = Modifier.border(1.dp, TheoErrorRed.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
          ) {
            Text("Clear", color = TheoErrorRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun SettingsSectionHeader(icon: Int, title: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.padding(bottom = 8.dp)
  ) {
    Icon(
      painter = painterResource(id = icon),
      contentDescription = null,
      tint = TheoCyan,
      modifier = Modifier.size(16.dp)
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = title,
      color = TheoTextPrimary,
      fontFamily = FontFamily.SansSerif,
      fontSize = 13.sp,
      fontWeight = FontWeight.SemiBold,
      letterSpacing = 0.2.sp
    )
  }
}
