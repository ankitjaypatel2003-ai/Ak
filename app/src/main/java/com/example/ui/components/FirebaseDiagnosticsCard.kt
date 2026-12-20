package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.firebase.FirebaseBootstrap
import com.example.firebase.FirebaseHealthReport
import com.example.firebase.FirebaseInitState
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DimHudLine
import com.example.ui.theme.GlassViolet
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid

/**
 * Real-time Firebase configuration & initialization diagnostics card (Free-first, zero fake states).
 */
@Composable
fun FirebaseDiagnosticsCard(
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val report by FirebaseBootstrap.health.collectAsStateWithLifecycle()

    val accent = when (report.state) {
        FirebaseInitState.READY -> ListeningEmerald
        FirebaseInitState.INITIALIZING -> ArcCyan
        FirebaseInitState.MISSING_CONFIG, FirebaseInitState.FAILED -> AlertCoral
    }

    val stateBadge = when (report.state) {
        FirebaseInitState.READY -> if (isHindi) "तैयार (Initialized)" else "Initialized"
        FirebaseInitState.INITIALIZING -> if (isHindi) "जाँच जारी..." else "Initializing..."
        FirebaseInitState.MISSING_CONFIG -> if (isHindi) "Config गायब" else "Config Missing"
        FirebaseInitState.FAILED -> if (isHindi) "त्रुटि (Failed)" else "Init Failed"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = HudSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.48f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("firebase_diagnostics_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassIcon(
                    glyph = LiquidGlassGlyph.SECURITY,
                    contentDescription = null,
                    size = 28.dp,
                    tone = when (report.state) {
                        FirebaseInitState.READY -> LiquidGlassTone.EMERALD
                        FirebaseInitState.INITIALIZING -> LiquidGlassTone.CYAN
                        else -> LiquidGlassTone.CORAL
                    }
                )
                Text(
                    text = if (isHindi) "Firebase स्थिति व डायग्नोस्टिक्स" else "Firebase Init & Diagnostics",
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = stateBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            DiagLine("applicationId", report.applicationId, ArcCyan)
            DiagLine(
                "google-services.json",
                if (report.hasCoreResources) (report.projectId.ifBlank { "Configured" }) else "Missing / Mismatched",
                if (report.hasCoreResources) ListeningEmerald else AlertCoral
            )
            DiagLine("App Check", report.appCheckStatus, if (report.isAppCheckInstalled) ListeningEmerald else GlassViolet)
            DiagLine("Auth / Firestore / Storage", if (isHindi) "ज़रूरी नहीं (फ़्री लोकल)" else "Disabled (Free Local Room)", ListeningEmerald)

            report.errorDetail?.let { detail ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HudSurfaceElevated,
                    border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertCoral,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = { FirebaseBootstrap.initializeSafely(context) },
                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("firebase_retry_init_button")
            ) {
                LiquidGlassIcon(
                    glyph = LiquidGlassGlyph.REFRESH,
                    contentDescription = null,
                    size = 18.dp,
                    tone = LiquidGlassTone.CYAN,
                    showLens = false
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isHindi) "Firebase दोबारा जाँचें / इनिशियलाइज़ करें" else "Re-check / Retry Firebase Init",
                    color = ArcCyan
                )
            }
        }
    }
}

@Composable
fun FirebaseUnavailableBanner(
    report: FirebaseHealthReport,
    isHindi: Boolean,
    onRetry: () -> Unit,
    onSwitchProvider: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HudSurfaceElevated.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("firebase_unavailable_banner")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassIcon(
                    glyph = LiquidGlassGlyph.WARNING,
                    contentDescription = null,
                    size = 24.dp,
                    tone = LiquidGlassTone.CORAL
                )
                Text(
                    text = if (isHindi) {
                        "Firebase कॉन्फ़िगर नहीं है — ऑफ़लाइन टूल्स, Pollinations व MP4 एडिटर सामान्य चल रहे हैं।"
                    } else {
                        "Firebase unavailable (${report.state.name}) — offline tools, Pollinations & MP4 editor still work."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
            report.errorDetail?.let { detail ->
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = AlertCoral,
                    maxLines = 3
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRetry,
                    border = BorderStroke(1.dp, ArcCyan),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("banner_firebase_retry")
                ) { Text(if (isHindi) "पुनः प्रयास" else "Retry Init", color = ArcCyan, maxLines = 1) }

                Button(
                    onClick = onSwitchProvider,
                    colors = ButtonDefaults.buttonColors(containerColor = ListeningEmerald, contentColor = ObsidianVoid),
                    modifier = Modifier
                        .weight(1.2f)
                        .minimumInteractiveComponentSize()
                        .testTag("banner_switch_free_provider")
                ) { Text(if (isHindi) "फ़्री AI बदलें" else "Switch Free AI", maxLines = 1) }
            }
        }
    }
}

@Composable
private fun DiagLine(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelSmall, color = valueColor)
    }
}
