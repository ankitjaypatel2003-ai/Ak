package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.JarvisLanguage
import com.example.data.JarvisStrings
import com.example.data.ResearchHistoryEntity
import com.example.ui.ResearchUiState
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DimHudLine
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaBlue

@Composable
fun ResearchScreen(
    query: String,
    language: JarvisLanguage,
    researchState: ResearchUiState,
    history: List<ResearchHistoryEntity>,
    strings: JarvisStrings,
    onQueryChange: (String) -> Unit,
    onSearch: (String?) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenGoogle: (String) -> Unit,
    onSpeakSummary: (String) -> Unit,
    onSendToChat: () -> Unit,
    onOpenHistory: (ResearchHistoryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val quickTopics = if (language == JarvisLanguage.HINDI) {
        listOf("आज की टेक न्यूज़", "भारत में सोने का भाव", "Moto G54 5G फ़ीचर्स", "ISRO ताज़ा मिशन")
    } else {
        listOf("Latest AI news today", "Android 16 features", "ISRO latest mission", "Best budget 5G phones India")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = HudSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text(strings.researchHint) },
                    leadingIcon = {
                        LiquidGlassIcon(glyph = LiquidGlassGlyph.SEARCH, contentDescription = null, size = 24.dp, tone = LiquidGlassTone.CYAN, showLens = false)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(null) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArcCyan,
                        unfocusedBorderColor = DimHudLine,
                        cursorColor = ArcCyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("research_query_input")
                )

                Button(
                    onClick = { onSearch(null) },
                    enabled = query.isNotBlank() && researchState !is ResearchUiState.Loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcCyan,
                        contentColor = ObsidianVoid
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("research_submit_button")
                ) {
                    LiquidGlassIcon(
                        glyph = LiquidGlassGlyph.INTERNET_SEARCH,
                        contentDescription = null,
                        size = 20.dp,
                        tone = LiquidGlassTone.ICE,
                        showLens = false,
                        isProcessing = researchState is ResearchUiState.Loading
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.researchBtn)
                }
            }
        }

        // Quick smart research chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(quickTopics) { topic ->
                Surface(
                    onClick = { onSearch(topic) },
                    shape = RoundedCornerShape(12.dp),
                    color = HudSurfaceElevated,
                    border = BorderStroke(1.dp, PlasmaBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = topic,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        when (val st = researchState) {
            is ResearchUiState.Idle -> Unit
            is ResearchUiState.Loading -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = HudSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = ArcCyan, modifier = Modifier.size(24.dp))
                        Text(strings.researchLoading, color = ArcCyan)
                    }
                }
            }
            is ResearchUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassIcon(glyph = LiquidGlassGlyph.WARNING, contentDescription = null, size = 26.dp, tone = LiquidGlassTone.CORAL)
                            Text(st.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        if (query.isNotBlank()) {
                            OutlinedButton(onClick = { onOpenGoogle(query) }) {
                                Text(strings.researchOpenGoogleBtn, color = ArcCyan)
                            }
                        }
                    }
                }
            }
            is ResearchUiState.Success -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = HudSurface.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("research_result_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = st.query,
                                style = MaterialTheme.typography.titleMedium,
                                color = ArcCyan,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            LiquidGlassIconButton(
                                glyph = LiquidGlassGlyph.VOLUME_UP,
                                contentDescription = stringResource(R.string.cd_speak_message),
                                onClick = { onSpeakSummary(st.result.summary) },
                                lensSize = 36.dp,
                                tone = LiquidGlassTone.CYAN
                            )
                        }

                        Text(
                            text = st.result.summary,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (st.result.sources.isNotEmpty()) {
                            Text(
                                text = strings.researchSourcesTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = PlasmaBlue
                            )
                            st.result.sources.forEach { src ->
                                Surface(
                                    onClick = { onOpenUrl(src.uri) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = HudSurfaceElevated,
                                    border = BorderStroke(1.dp, DimHudLine),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        LiquidGlassIcon(
                                            glyph = LiquidGlassGlyph.EXTERNAL,
                                            contentDescription = stringResource(R.string.cd_open_source),
                                            size = 24.dp,
                                            tone = LiquidGlassTone.CYAN
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = src.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (src.domain.isNotBlank()) {
                                                Text(
                                                    text = src.domain,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSendToChat,
                                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("research_send_to_chat_button")
                            ) {
                                LiquidGlassIcon(glyph = LiquidGlassGlyph.SEND, contentDescription = null, size = 18.dp, tone = LiquidGlassTone.CYAN, showLens = false)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.researchSaveToChatBtn, color = ArcCyan, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onOpenGoogle(st.query) },
                                border = BorderStroke(1.dp, DimHudLine),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text(strings.researchOpenGoogleBtn, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (history.isNotEmpty()) {
            Text(
                text = strings.researchHistoryTitle,
                style = MaterialTheme.typography.labelLarge,
                color = ArcCyan
            )
            history.take(8).forEach { entry ->
                Surface(
                    onClick = { onOpenHistory(entry) },
                    shape = RoundedCornerShape(14.dp),
                    color = HudSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, DimHudLine),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassIcon(glyph = LiquidGlassGlyph.HISTORY, contentDescription = null, size = 30.dp, tone = LiquidGlassTone.VIOLET)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.query,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = entry.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
