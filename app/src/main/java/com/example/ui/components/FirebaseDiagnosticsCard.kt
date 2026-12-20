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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.firebase.FirebaseBootstrap
import com.example.firebase.FirebaseInitState
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.GlassViolet
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid

/**
 * Optional Firebase connection & future setup card (Liquid Glass, free-first, zero fake states).
 * Never shows scary error banners when Firebase is not configured or turned off.
 */
@Composable
fun FirebaseDiagnosticsCard(
    isHindi: Boolean,
    firebaseOptionalEnabled: Boolean = true,
    onToggleFirebaseOptional: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val report by FirebaseBootstrap.health.collectAsStateWithLifecycle()

    val accent = when (report.state) {
        FirebaseInitState.READY -> ListeningEmerald
        FirebaseInitState.INITIALIZING, FirebaseInitState.NOT_CONFIGURED -> ArcCyan
        FirebaseInitState.DISABLED_BY_USER -> GlassViolet
        FirebaseInitState.FAILED -> AlertCoral
    }

    val stateBadge = when (report.state) {
        FirebaseInitState.READY -> if (isHindi) "कनेक्टेड (फ्री)" else "Connected (Free)"
        FirebaseInitState.INITIALIZING -> if (isHindi) "जाँच जारी..." else "Checking..."
        FirebaseInitState.NOT_CONFIGURED -> if (isHindi) "वैकल्पिक • बंद" else "Optional • Off"
        FirebaseInitState.DISABLED_BY_USER -> if (isHindi) "आपने बंद किया" else "Turned Off"
        FirebaseInitState.FAILED -> if (isHindi) "सेटअप जाँचें" else "Check Setup"
    }

    val iconTone = when (report.state) {
        FirebaseInitState.READY -> LiquidGlassTone.EMERALD
        FirebaseInitState.INITIALIZING, FirebaseInitState.NOT_CONFIGURED -> LiquidGlassTone.CYAN
        FirebaseInitState.DISABLED_BY_USER -> LiquidGlassTone.VIOLET
        FirebaseInitState.FAILED -> LiquidGlassTone.CORAL
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = HudSurface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("firebase_diagnostics_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    tone = iconTone
                )
                Text(
                    text = if (isHindi) "Firebase कनेक्शन (वैकल्पिक)" else "Optional Firebase Connection",
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = stateBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Optional Enable/Disable toggle for future setup
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HudSurfaceElevated.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isHindi) "Firebase AI उपयोग करें" else "Use Optional Firebase AI",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isHindi) {
                                "बंद होने पर भी सभी लोकल टूल्स, Pollinations व REST AI चलते रहेंगे"
                            } else {
                                "Off by default works fine — local tools, Pollinations & REST AI stay active"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = firebaseOptionalEnabled,
                        onCheckedChange = onToggleFirebaseOptional,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = ArcCyan,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = HudSurface
                        ),
                        modifier = Modifier.testTag("firebase_optional_switch")
                    )
                }
            }

            DiagLine("applicationId", report.applicationId, ArcCyan)
            DiagLine(
                "google-services.json",
                when {
                    report.hasCoreResources -> report.projectId.ifBlank { if (isHindi) "कनेक्टेड" else "Configured" }
                    else -> if (isHindi) "अभी नहीं जोड़ा गया (वैकल्पिक)" else "Not added yet (optional)"
                },
                if (report.hasCoreResources) ListeningEmerald else GlassViolet
            )
            DiagLine(
                "App Check",
                report.appCheckStatus,
                if (report.isAppCheckInstalled) ListeningEmerald else GlassViolet
            )
            DiagLine(
                "Auth / Firestore / Storage",
                if (isHindi) "ज़रूरी नहीं (फ़्री लोकल)" else "Not required (Free Local)",
                ListeningEmerald
            )

            // Calm future setup guidance when not configured
            if (!report.isReady && report.state != FirebaseInitState.FAILED) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HudSurfaceElevated.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isHindi) {
                            "भविष्य में जोड़ने के लिए: कोई पेड प्लान ज़रूरी नहीं है। app/ में google-services.json ('${report.applicationId}') जोड़कर रीबिल्ड करें, या ऊपर AI Providers में फ्री Gemini REST / Groq / OpenRouter Key उपयोग करें।"
                        } else {
                            "Future setup (no paid plan needed): Place google-services.json matching '${report.applicationId}' in app/ and rebuild — or use a free Gemini REST, Groq, OpenRouter, or Muse AI key above."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Only show coral detail box for unexpected runtime failures
            report.errorDetail?.let { detail ->
                if (report.state == FirebaseInitState.FAILED) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HudSurfaceElevated,
                        border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.45f)),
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
            }

            OutlinedButton(
                onClick = {
                    if (!firebaseOptionalEnabled) {
                        onToggleFirebaseOptional(true)
                    } else {
                        FirebaseBootstrap.initializeSafely(context)
                    }
                },
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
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
                    tone = iconTone,
                    showLens = false
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        !firebaseOptionalEnabled -> if (isHindi) "वैकल्पिक Firebase चालू करें व जाँचें" else "Enable & Check Firebase Connection"
                        else -> if (isHindi) "कनेक्शन दोबारा जाँचें" else "Test / Re-check Firebase Connection"
                    },
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun DiagLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelSmall, color = valueColor)
    }
}
