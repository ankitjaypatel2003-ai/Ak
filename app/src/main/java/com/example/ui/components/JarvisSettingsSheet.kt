package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.bluetooth.BluetoothManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatProvider
import com.example.data.ImageProvider
import com.example.data.JarvisLanguage
import com.example.data.JarvisSettings
import com.example.data.JarvisStrings
import com.example.data.StoredApiKeys
import com.example.data.VideoProvider
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DimHudLine
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.HudSurfaceHighlight
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaBlue
import kotlin.math.roundToInt

@Composable
fun JarvisSettingsScreen(
    settings: JarvisSettings,
    storedKeys: StoredApiKeys,
    strings: JarvisStrings,
    hindiVoiceAvailable: Boolean,
    micPermissionGranted: Boolean,
    speechServiceAvailable: Boolean,
    onSelectLanguage: (JarvisLanguage) -> Unit,
    onSelectChatProvider: (ChatProvider) -> Unit,
    onSelectImageProvider: (ImageProvider) -> Unit,
    onSelectVideoProvider: (VideoProvider) -> Unit,
    onSaveKeysAndModels: (StoredApiKeys, String, String, String, String) -> Unit,
    onClearKeys: () -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onContinuousVoiceChange: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onHonorificChange: (String) -> Unit,
    onOpenTtsSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onClearHistory: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAgentsHub: (() -> Unit)? = null,
    onFirebaseOptionalChange: (Boolean) -> Unit = {}
) {
    BackHandler(onBack = onClose)

    val context = androidx.compose.ui.platform.LocalContext.current
    val deviceTelemetry = remember { readDeviceTelemetry(context) }
    var showClearDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        JarvisHudBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconButton(
                    glyph = LiquidGlassGlyph.BACK,
                    contentDescription = stringResource(R.string.cd_close_settings),
                    onClick = onClose,
                    lensSize = 38.dp,
                    tone = LiquidGlassTone.CYAN,
                    modifier = Modifier.testTag("close_settings_button")
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            HorizontalDivider(color = DimHudLine.copy(alpha = 0.6f))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Language Card
                HudSettingsCard(
                    title = strings.languageSection,
                    glyph = LiquidGlassGlyph.TRANSLATE,
                    tone = LiquidGlassTone.CYAN
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        JarvisLanguage.entries.forEach { lang ->
                            val selected = settings.language == lang
                            Surface(
                                onClick = { onSelectLanguage(lang) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) HudSurfaceHighlight else HudSurfaceElevated,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) ArcCyan else DimHudLine
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_lang_${lang.code}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (selected) {
                                        LiquidGlassIcon(
                                            glyph = LiquidGlassGlyph.CHECK,
                                            contentDescription = null,
                                            size = 20.dp,
                                            tone = LiquidGlassTone.CYAN,
                                            showLens = false
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = lang.nativeLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) ArcCyan else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Free-First AI Providers Card
                ProviderSettingsCard(
                    settings = settings,
                    storedKeys = storedKeys,
                    strings = strings,
                    onSelectChatProvider = onSelectChatProvider,
                    onSelectImageProvider = onSelectImageProvider,
                    onSelectVideoProvider = onSelectVideoProvider,
                    onSaveKeysAndModels = onSaveKeysAndModels,
                    onClearKeys = onClearKeys,
                    onOpenAgentsHub = onOpenAgentsHub
                )

                // 2b. Optional Firebase Connection & Future Setup Card
                FirebaseDiagnosticsCard(
                    isHindi = settings.language == JarvisLanguage.HINDI,
                    firebaseOptionalEnabled = settings.firebaseOptionalEnabled,
                    onToggleFirebaseOptional = onFirebaseOptionalChange
                )

                // 3. Plan, Privacy, Security & Live Device Telemetry Card
                HudSettingsCard(
                    title = strings.statusSection,
                    glyph = LiquidGlassGlyph.SECURITY,
                    tone = LiquidGlassTone.EMERALD
                ) {
                    val hi = settings.language == JarvisLanguage.HINDI
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatusRow(
                            title = if (hi) "सक्रिय चैट प्रोवाइडर" else "Active Chat Provider",
                            badge = if (hi) settings.chatProvider.badgeHi else settings.chatProvider.badgeEn,
                            state = StatusKind.OK,
                            glyph = LiquidGlassGlyph.ONLINE_AI
                        )
                        StatusRow(
                            title = if (hi) "सक्रिय AI फोटो प्रोवाइडर" else "Active Image Provider",
                            badge = if (hi) settings.imageProvider.badgeHi else settings.imageProvider.badgeEn,
                            state = if (settings.imageProvider.requiresBlaze) StatusKind.WARN else StatusKind.OK,
                            glyph = LiquidGlassGlyph.IMAGE_GENERATOR
                        )
                        StatusRow(
                            title = if (hi) "लोकल MP4 वीडियो एडिटर व एक्सपोर्ट" else "Local MP4 Video Editor & Export",
                            badge = if (hi) "100% फ़्री • ऑफ़लाइन" else "100% Free • Offline",
                            state = StatusKind.OK,
                            glyph = LiquidGlassGlyph.LOCAL_AI
                        )
                        StatusRow(
                            title = if (hi) "Wi-Fi / नेटवर्क" else "Wi-Fi / Network",
                            badge = deviceTelemetry.networkLabel(hi),
                            state = if (deviceTelemetry.networkOnline) StatusKind.OK else StatusKind.WARN,
                            glyph = LiquidGlassGlyph.WIFI
                        )
                        StatusRow(
                            title = if (hi) "बैटरी स्तर" else "Battery Level",
                            badge = deviceTelemetry.batteryLabel,
                            state = if (deviceTelemetry.batteryPct >= 20) StatusKind.OK else StatusKind.WARN,
                            glyph = LiquidGlassGlyph.BATTERY
                        )
                        StatusRow(
                            title = "Bluetooth",
                            badge = deviceTelemetry.bluetoothLabel(hi),
                            state = if (deviceTelemetry.bluetoothOn) StatusKind.OK else StatusKind.INFO,
                            glyph = LiquidGlassGlyph.BLUETOOTH
                        )
                        StatusRow(
                            title = if (hi) "माइक्रोफ़ोन अनुमति (RECORD_AUDIO)" else "Microphone Permission (RECORD_AUDIO)",
                            badge = if (micPermissionGranted) (if (hi) "अनुमत" else "Granted") else (if (hi) "आवश्यक" else "Needed"),
                            state = if (micPermissionGranted) StatusKind.OK else StatusKind.WARN,
                            glyph = LiquidGlassGlyph.MICROPHONE
                        )
                        StatusRow(
                            title = if (hi) "Android स्पीच रिकग्निशन सेवा" else "Android Speech Recognition Service",
                            badge = if (speechServiceAvailable) (if (hi) "उपलब्ध" else "Available") else (if (hi) "फॉलबैक मोड" else "Fallback Intent"),
                            state = if (speechServiceAvailable) StatusKind.OK else StatusKind.INFO,
                            glyph = LiquidGlassGlyph.VOICE_ASSISTANT
                        )
                        StatusRow(
                            title = if (hi) "हिन्दी TTS आवाज़ पैक (hi-IN)" else "Hindi TTS Voice Pack (hi-IN)",
                            badge = if (hindiVoiceAvailable) (if (hi) "तैयार" else "Ready") else (if (hi) "डाउनलोड करें" else "Install in TTS"),
                            state = if (hindiVoiceAvailable) StatusKind.OK else StatusKind.WARN,
                            glyph = LiquidGlassGlyph.NOTIFICATIONS
                        )
                        StatusRow(
                            title = if (hi) "गोपनीयता • AES-256 लोकल एन्क्रिप्शन" else "Privacy • AES-256 Local Keystore",
                            badge = if (hi) "सुरक्षित" else "Secured",
                            state = StatusKind.OK,
                            glyph = LiquidGlassGlyph.PRIVACY
                        )
                        StatusRow(
                            title = if (hi) "क्रेडिट कार्ड / Blaze बिलिंग" else "Credit Card / Blaze Billing",
                            badge = if (hi) "ज़रूरी नहीं" else "NOT Required",
                            state = StatusKind.OK,
                            glyph = LiquidGlassGlyph.SECURITY
                        )

                        if (!micPermissionGranted) {
                            OutlinedButton(
                                onClick = onOpenAppSettings,
                                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_open_app_permissions")
                            ) {
                                Text(
                                    text = if (hi) "ऐप अनुमति सेटिंग खोलें" else "Open App Permission Settings",
                                    color = ArcCyan
                                )
                            }
                        }
                    }
                }

                // 3. Voice, Continuous Loop & TTS Card
                HudSettingsCard(
                    title = strings.voiceSection,
                    glyph = LiquidGlassGlyph.VOICE_ASSISTANT,
                    tone = LiquidGlassTone.VIOLET
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.autoSpeakLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.autoSpeakDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = settings.autoSpeak,
                            onCheckedChange = onAutoSpeakChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianVoid,
                                checkedTrackColor = ArcCyan,
                                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                uncheckedTrackColor = HudSurfaceElevated
                            ),
                            modifier = Modifier.testTag("settings_autospeak_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.continuousSettingLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.continuousSettingDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = settings.continuousVoice,
                            onCheckedChange = onContinuousVoiceChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianVoid,
                                checkedTrackColor = ListeningEmerald,
                                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                uncheckedTrackColor = HudSurfaceElevated
                            ),
                            modifier = Modifier.testTag("settings_continuous_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val speedDisplay = ((settings.speechRate * 100).roundToInt() / 100f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.speechSpeedLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("${speedDisplay}x", style = MaterialTheme.typography.labelLarge, color = ArcCyan)
                    }
                    Slider(
                        value = settings.speechRate,
                        onValueChange = onSpeechRateChange,
                        valueRange = 0.7f..1.45f,
                        colors = SliderDefaults.colors(thumbColor = ArcCyan, activeTrackColor = ArcCyan, inactiveTrackColor = DimHudLine),
                        modifier = Modifier.testTag("settings_speed_slider")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val pitchDisplay = ((settings.speechPitch * 100).roundToInt() / 100f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.speechPitchLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("${pitchDisplay}x", style = MaterialTheme.typography.labelLarge, color = ArcCyan)
                    }
                    Slider(
                        value = settings.speechPitch,
                        onValueChange = onSpeechPitchChange,
                        valueRange = 0.75f..1.25f,
                        colors = SliderDefaults.colors(thumbColor = ArcCyan, activeTrackColor = ArcCyan, inactiveTrackColor = DimHudLine),
                        modifier = Modifier.testTag("settings_pitch_slider")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = settings.customHonorific,
                        onValueChange = onHonorificChange,
                        label = { Text(strings.honorificLabel) },
                        placeholder = { Text(settings.language.defaultHonorific) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ArcCyan,
                            unfocusedBorderColor = DimHudLine,
                            focusedLabelColor = ArcCyan,
                            cursorColor = ArcCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_honorific_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (!hindiVoiceAvailable) {
                        Text(
                            text = strings.ttsHindiMissingHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCoral,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenTtsSettings,
                        border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_tts_system_button")
                    ) {
                        Text(strings.ttsVoiceCheckButton, color = ArcCyan, style = MaterialTheme.typography.titleSmall)
                    }
                }

                // 4. Voice Command Guide Card
                HudSettingsCard(
                    title = strings.guideSectionTitle,
                    glyph = LiquidGlassGlyph.TIPS,
                    tone = LiquidGlassTone.HYBRID
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        strings.guideItems.forEach { tip ->
                            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("▸", color = ArcCyan, style = MaterialTheme.typography.bodyMedium)
                                Text(tip, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // 5. Clear History Action
                Button(
                    onClick = { showClearDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = AlertCoral
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("settings_clear_history_button")
                ) {
                    LiquidGlassIcon(
                        glyph = LiquidGlassGlyph.DELETE,
                        contentDescription = stringResource(R.string.cd_clear_history),
                        size = 22.dp,
                        tone = LiquidGlassTone.CORAL,
                        showLens = false
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.clearHistoryButton, style = MaterialTheme.typography.titleSmall)
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = HudSurface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text(strings.clearHistoryConfirmTitle) },
            text = { Text(strings.clearHistoryConfirmBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    },
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text(strings.confirmClear, color = AlertCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.cancel, color = ArcCyan)
                }
            }
        )
    }
}

private enum class StatusKind { OK, WARN, INFO }

private data class DeviceTelemetrySnapshot(
    val networkOnline: Boolean,
    val isWifi: Boolean,
    val batteryPct: Int,
    val bluetoothOn: Boolean,
    val bluetoothKnown: Boolean
) {
    fun networkLabel(hi: Boolean): String = when {
        !networkOnline -> if (hi) "ऑफ़लाइन" else "Offline"
        isWifi -> "Wi-Fi • Online"
        else -> if (hi) "मोबाइल डेटा" else "Cellular • Online"
    }

    val batteryLabel: String get() = if (batteryPct >= 0) "$batteryPct%" else "—"

    fun bluetoothLabel(hi: Boolean): String = when {
        !bluetoothKnown -> if (hi) "चेक अनुपलब्ध" else "Protected"
        bluetoothOn -> if (hi) "चालू" else "On"
        else -> if (hi) "बंद" else "Off"
    }
}

private fun readDeviceTelemetry(context: Context): DeviceTelemetrySnapshot {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
    val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    val wifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1

    var btKnown = false
    var btOn = false
    try {
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        if (adapter != null) {
            btOn = adapter.isEnabled
            btKnown = true
        }
    } catch (_: SecurityException) {
        btKnown = false
    }

    return DeviceTelemetrySnapshot(
        networkOnline = online,
        isWifi = wifi,
        batteryPct = pct,
        bluetoothOn = btOn,
        bluetoothKnown = btKnown
    )
}

@Composable
private fun StatusRow(
    title: String,
    badge: String,
    state: StatusKind,
    glyph: LiquidGlassGlyph = LiquidGlassGlyph.INFO
) {
    val tint = when (state) {
        StatusKind.OK -> ListeningEmerald
        StatusKind.WARN -> AlertCoral
        StatusKind.INFO -> PlasmaBlue
    }
    val tone = when (state) {
        StatusKind.OK -> LiquidGlassTone.EMERALD
        StatusKind.WARN -> LiquidGlassTone.CORAL
        StatusKind.INFO -> LiquidGlassTone.VIOLET
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = HudSurfaceElevated.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassIcon(glyph = glyph, contentDescription = null, size = 26.dp, tone = tone)
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
    }
}

@Composable
private fun HudSettingsCard(
    title: String,
    glyph: LiquidGlassGlyph,
    tone: LiquidGlassTone = LiquidGlassTone.HYBRID,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = HudSurface.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassIcon(glyph = glyph, contentDescription = null, size = 30.dp, tone = tone)
                Text(title, style = MaterialTheme.typography.titleMedium, color = ArcCyan)
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}
