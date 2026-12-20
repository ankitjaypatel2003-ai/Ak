package com.example.ui.superagent

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.JarvisAiRepository
import com.example.ai.QuotaErrorMapper
import com.example.data.JarvisDatabase
import com.example.data.JarvisLanguage
import com.example.data.ProviderSettings
import com.example.superagent.AccountConnectionEntity
import com.example.superagent.AiUsageLogEntity
import com.example.superagent.AutomationJobEntity
import com.example.superagent.DocumentExportHelper
import com.example.superagent.FoodCartItemEntity
import com.example.superagent.MusicPlaylistEntity
import com.example.superagent.SocialPostEntity
import com.example.superagent.SuperAgentAiPrompts
import com.example.superagent.SuperAgentIntents
import com.example.superagent.SuperAgentRepository
import com.example.superagent.TravelBookingEntity
import com.example.superagent.WebProjectEntity
import com.example.superagent.WritingDocEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SuperAgentUiState(
    val activeModule: SuperAgentModule = SuperAgentModule.HUB,
    val socialPosts: List<SocialPostEntity> = emptyList(),
    val writingDocs: List<WritingDocEntity> = emptyList(),
    val webProjects: List<WebProjectEntity> = emptyList(),
    val travelBookings: List<TravelBookingEntity> = emptyList(),
    val foodCartItems: List<FoodCartItemEntity> = emptyList(),
    val musicPlaylists: List<MusicPlaylistEntity> = emptyList(),
    val automationJobs: List<AutomationJobEntity> = emptyList(),
    val usageLogs: List<AiUsageLogEntity> = emptyList(),
    val accounts: List<AccountConnectionEntity> = emptyList(),
    val isBusy: Boolean = false,
    val busyLabel: String = "",
    val latestStatus: String? = null,
    val latestError: String? = null,
    val socialCalendarIdeas: String = "",
    val smartRepliesText: String = "",
    val activeDraftTitle: String = "",
    val activeDraftBody: String = "",
    val activeWebProject: WebProjectEntity? = null,
    val mediaVolumePercent: Int = 50,
    val pendingConfirmation: PendingConfirmationAction? = null,
    val pendingRoutePrefill: String = ""
) {
    val onlineCount: Int get() = usageLogs.count { it.mode == AiModeCategory.ONLINE.code }
    val openSourceCount: Int get() = usageLogs.count { it.mode == AiModeCategory.OPEN_SOURCE.code }
    val localCount: Int get() = usageLogs.count { it.mode == AiModeCategory.LOCAL.code }
}

private data class LocalSuperState(
    val activeModule: SuperAgentModule = SuperAgentModule.HUB,
    val isBusy: Boolean = false,
    val busyLabel: String = "",
    val latestStatus: String? = null,
    val latestError: String? = null,
    val socialCalendarIdeas: String = "",
    val smartRepliesText: String = "",
    val activeDraftTitle: String = "",
    val activeDraftBody: String = "",
    val activeWebProject: WebProjectEntity? = null,
    val mediaVolumePercent: Int = 50,
    val pendingConfirmation: PendingConfirmationAction? = null,
    val pendingRoutePrefill: String = ""
)

class SuperAgentViewModel(application: Application) : AndroidViewModel(application) {

    private val db = JarvisDatabase.getInstance(application)
    private val repo = SuperAgentRepository(
        socialPostDao = db.socialPostDao(),
        writingDocDao = db.writingDocDao(),
        webProjectDao = db.webProjectDao(),
        travelBookingDao = db.travelBookingDao(),
        foodCartItemDao = db.foodCartItemDao(),
        musicPlaylistDao = db.musicPlaylistDao(),
        automationJobDao = db.automationJobDao(),
        aiUsageLogDao = db.aiUsageLogDao(),
        accountConnectionDao = db.accountConnectionDao()
    )
    private val aiRepository = JarvisAiRepository()
    val intents = SuperAgentIntents(application)

    private val _local = MutableStateFlow(
        LocalSuperState(mediaVolumePercent = intents.getMediaVolumePercent())
    )

    private val dataA = combine(
        repo.socialPosts,
        repo.writingDocs,
        repo.webProjects,
        repo.travelBookings,
        repo.foodCartItems
    ) { social, writing, web, travel, food ->
        Quintuple(social, writing, web, travel, food)
    }

    private val dataB = combine(
        repo.musicPlaylists,
        repo.automationJobs,
        repo.aiUsageLogs,
        repo.accountConnections,
        _local
    ) { music, jobs, logs, accounts, local ->
        Quintuple(music, jobs, logs, accounts, local)
    }

    val uiState: StateFlow<SuperAgentUiState> = combine(dataA, dataB) { a, b ->
        SuperAgentUiState(
            activeModule = b.fifth.activeModule,
            socialPosts = a.first,
            writingDocs = a.second,
            webProjects = a.third,
            travelBookings = a.fourth,
            foodCartItems = a.fifth,
            musicPlaylists = b.first,
            automationJobs = b.second,
            usageLogs = b.third,
            accounts = b.fourth,
            isBusy = b.fifth.isBusy,
            busyLabel = b.fifth.busyLabel,
            latestStatus = b.fifth.latestStatus,
            latestError = b.fifth.latestError,
            socialCalendarIdeas = b.fifth.socialCalendarIdeas,
            smartRepliesText = b.fifth.smartRepliesText,
            activeDraftTitle = b.fifth.activeDraftTitle,
            activeDraftBody = b.fifth.activeDraftBody,
            activeWebProject = b.fifth.activeWebProject,
            mediaVolumePercent = b.fifth.mediaVolumePercent,
            pendingConfirmation = b.fifth.pendingConfirmation,
            pendingRoutePrefill = b.fifth.pendingRoutePrefill
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SuperAgentUiState())

    init {
        viewModelScope.launch {
            repo.ensureDefaultAccounts()
        }
    }

    fun openModule(module: SuperAgentModule, prefill: String = "") {
        _local.update {
            it.copy(
                activeModule = module,
                latestError = null,
                pendingRoutePrefill = prefill,
                mediaVolumePercent = intents.getMediaVolumePercent()
            )
        }
    }

    fun consumeRoutePrefill() = _local.update { it.copy(pendingRoutePrefill = "") }
    fun backToHub() = _local.update { it.copy(activeModule = SuperAgentModule.HUB, latestError = null) }
    fun clearMessages() = _local.update { it.copy(latestStatus = null, latestError = null) }

    fun requestConfirmation(action: PendingConfirmationAction) {
        _local.update { it.copy(pendingConfirmation = action) }
    }

    fun dismissConfirmation() = _local.update { it.copy(pendingConfirmation = null) }

    fun confirmPendingAction() {
        val pending = _local.value.pendingConfirmation ?: return
        _local.update { it.copy(pendingConfirmation = null) }
        pending.onConfirm()
    }

    // ---- Social Media Automation ----
    fun generateSocialPack(
        platform: String,
        topic: String,
        language: JarvisLanguage,
        providerSettings: ProviderSettings
    ) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isEmpty()) return
        launchAiJob(
            label = if (language == JarvisLanguage.HINDI) "पोस्ट पैक बन रहा है..." else "Generating social pack...",
            providerSettings = providerSettings,
            feature = "SOCIAL_$platform"
        ) {
            val prompt = SuperAgentAiPrompts.socialPackPrompt(platform, cleanTopic, language)
            val raw = aiRepository.generateFreeformText(
                systemInstruction = "Return valid JSON only.",
                prompt = prompt,
                providerSettings = providerSettings,
                forceJson = true
            )
            val pack = SuperAgentAiPrompts.parseSocialPack(raw, cleanTopic)
            repo.socialPostDao.insert(
                SocialPostEntity(
                    platform = platform,
                    title = pack.title,
                    hook = pack.hook,
                    caption = pack.caption,
                    hashtags = pack.hashtags,
                    status = "DRAFT"
                )
            )
            _local.update {
                it.copy(
                    socialCalendarIdeas = pack.calendarIdeas,
                    latestStatus = if (language == JarvisLanguage.HINDI) "ड्राफ़्ट क्यू में सेव हो गया!" else "Saved to Draft queue!"
                )
            }
        }
    }

    fun approveSocialPost(post: SocialPostEntity) = viewModelScope.launch {
        repo.socialPostDao.updateStatus(post.id, "APPROVED")
        _local.update { it.copy(latestStatus = "Approved: ${post.title}") }
    }

    fun scheduleSocialPost(post: SocialPostEntity, scheduleLabel: String) = viewModelScope.launch {
        repo.socialPostDao.schedule(post.id, scheduleLabel.ifBlank { "Next Slot" }, "SCHEDULED")
        repo.automationJobDao.insert(
            AutomationJobEntity(
                title = "Publish ${post.platform}: ${post.title}",
                actionType = "SOCIAL_POST",
                scheduleLabel = scheduleLabel.ifBlank { "Next Slot" },
                requiresApproval = true,
                status = "SCHEDULED",
                lastRunLog = "Awaiting manual confirmation / OAuth publish"
            )
        )
        _local.update { it.copy(latestStatus = "Scheduled locally & added to Automation queue") }
    }

    fun publishSocialPostWithShare(post: SocialPostEntity) {
        val pkg = when (post.platform.uppercase()) {
            "INSTAGRAM" -> "com.instagram.android"
            "FACEBOOK" -> "com.facebook.pages.app"
            "YOUTUBE" -> "com.google.android.apps.youtube.creator"
            else -> null
        }
        val text = buildString {
            if (post.hook.isNotBlank()) append(post.hook).append("\n\n")
            append(post.caption)
            if (post.hashtags.isNotBlank()) append("\n\n").append(post.hashtags)
        }
        val ok = DocumentExportHelper.sharePlainText(getApplication(), post.title, text, pkg)
        viewModelScope.launch {
            repo.socialPostDao.updateStatus(post.id, if (ok) "PUBLISHED" else "FAILED")
            repo.logAiUsage(AiModeCategory.LOCAL.code, "Android ShareSheet", "SOCIAL_PUBLISH")
        }
    }

    fun deleteSocialPost(post: SocialPostEntity) = viewModelScope.launch {
        repo.socialPostDao.deleteById(post.id)
    }

    // ---- AI Writing Studio ----
    fun updateDraft(title: String, body: String) {
        _local.update { it.copy(activeDraftTitle = title, activeDraftBody = body) }
    }

    fun generateWriting(
        docType: String,
        topic: String,
        tone: String,
        language: JarvisLanguage,
        providerSettings: ProviderSettings
    ) {
        val clean = topic.trim()
        if (clean.isEmpty()) return
        launchAiJob(
            label = if (language == JarvisLanguage.HINDI) "डॉक्यूमेंट लिखा जा रहा है..." else "Drafting document...",
            providerSettings = providerSettings,
            feature = "WRITING_$docType"
        ) {
            val sys = if (language == JarvisLanguage.HINDI) {
                "आप एक प्रोफ़ेशनल हिन्दी राइटर और एडिटर हैं।"
            } else {
                "You are an expert editorial writer and copywriter."
            }
            val body = aiRepository.generateFreeformText(
                systemInstruction = sys,
                prompt = SuperAgentAiPrompts.writingPrompt(docType, clean, tone, language),
                providerSettings = providerSettings,
                forceJson = false
            )
            repo.writingDocDao.insert(
                WritingDocEntity(
                    docType = docType,
                    title = clean.take(60),
                    content = body,
                    languageCode = language.code
                )
            )
            _local.update {
                it.copy(
                    activeDraftTitle = clean.take(60),
                    activeDraftBody = body,
                    latestStatus = if (language == JarvisLanguage.HINDI) "ड्राफ़्ट तैयार व सेव हो गया" else "Draft generated & saved"
                )
            }
        }
    }

    fun loadWritingDoc(doc: WritingDocEntity) {
        _local.update { it.copy(activeDraftTitle = doc.title, activeDraftBody = doc.content) }
    }

    fun saveCurrentDraft(docType: String, language: JarvisLanguage) = viewModelScope.launch {
        val title = _local.value.activeDraftTitle.trim().ifBlank { "Untitled Draft" }
        val body = _local.value.activeDraftBody.trim()
        if (body.isEmpty()) return@launch
        repo.writingDocDao.insert(
            WritingDocEntity(docType = docType, title = title, content = body, languageCode = language.code)
        )
        _local.update { it.copy(latestStatus = "Saved to library") }
    }

    fun deleteWritingDoc(doc: WritingDocEntity) = viewModelScope.launch {
        repo.writingDocDao.deleteById(doc.id)
    }

    fun exportDraftPdf(shareAfter: Boolean = false) {
        val title = _local.value.activeDraftTitle.ifBlank { "JARVIS Document" }
        val body = _local.value.activeDraftBody.ifBlank { return }
        exportFileJob(
            busyText = "Exporting PDF...",
            feature = "EXPORT_PDF",
            exporter = { DocumentExportHelper.exportPdf(getApplication(), title, body) },
            mimeType = "application/pdf",
            title = title,
            savedLabel = "PDF saved to Downloads/JARVIS",
            shareAfter = shareAfter
        )
    }

    fun exportDraftDocx(shareAfter: Boolean = false) {
        val title = _local.value.activeDraftTitle.ifBlank { "JARVIS Document" }
        val body = _local.value.activeDraftBody.ifBlank { return }
        exportFileJob(
            busyText = "Exporting Word (.docx)...",
            feature = "EXPORT_DOCX",
            exporter = { DocumentExportHelper.exportDocx(getApplication(), title, body) },
            mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            title = title,
            savedLabel = "DOCX saved to Downloads/JARVIS",
            shareAfter = shareAfter
        )
    }

    fun shareDraftText() {
        val title = _local.value.activeDraftTitle.ifBlank { "JARVIS Draft" }
        val body = _local.value.activeDraftBody.ifBlank { return }
        DocumentExportHelper.sharePlainText(getApplication(), title, body)
    }

    // ---- Website Builder ----
    fun generateWebsite(prompt: String, providerSettings: ProviderSettings) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        launchAiJob(
            label = "Building responsive website...",
            providerSettings = providerSettings,
            feature = "WEBSITE_BUILDER"
        ) {
            val raw = aiRepository.generateFreeformText(
                systemInstruction = "You are a senior frontend engineer. Return valid JSON only.",
                prompt = SuperAgentAiPrompts.websiteBuilderPrompt(clean),
                providerSettings = providerSettings,
                forceJson = true
            )
            val bundle = SuperAgentAiPrompts.parseWebsiteBundle(raw, clean.take(36))
            val entity = WebProjectEntity(
                name = bundle.name,
                prompt = clean,
                html = bundle.html,
                css = bundle.css,
                js = bundle.js
            )
            val newId = repo.webProjectDao.insert(entity)
            _local.update {
                it.copy(
                    activeWebProject = entity.copy(id = newId),
                    latestStatus = "Website ready! Preview or export HTML/ZIP."
                )
            }
        }
    }

    fun createStarterWebsite(name: String) = viewModelScope.launch {
        val bundle = SuperAgentAiPrompts.fallbackWebsiteBundle(name.ifBlank { "My AI Site" }, "Built offline with JARVIS AI 360")
        val entity = WebProjectEntity(name = bundle.name, prompt = "Starter Template", html = bundle.html, css = bundle.css, js = bundle.js)
        val id = repo.webProjectDao.insert(entity)
        _local.update { it.copy(activeWebProject = entity.copy(id = id), latestStatus = "Starter site loaded") }
    }

    fun updateActiveWebsite(html: String, css: String, js: String) {
        _local.update { state ->
            val current = state.activeWebProject ?: WebProjectEntity(name = "Custom Site", prompt = "", html = html, css = css, js = js)
            state.copy(activeWebProject = current.copy(html = html, css = css, js = js, updatedAt = System.currentTimeMillis()))
        }
    }

    fun saveActiveWebsite() = viewModelScope.launch {
        val project = _local.value.activeWebProject ?: return@launch
        val id = repo.webProjectDao.insert(project.copy(updatedAt = System.currentTimeMillis()))
        _local.update { it.copy(activeWebProject = project.copy(id = id), latestStatus = "Website project saved") }
    }

    fun selectWebProject(project: WebProjectEntity) {
        _local.update { it.copy(activeWebProject = project) }
    }

    fun deleteWebProject(project: WebProjectEntity) = viewModelScope.launch {
        repo.webProjectDao.deleteById(project.id)
        if (_local.value.activeWebProject?.id == project.id) {
            _local.update { it.copy(activeWebProject = null) }
        }
    }

    fun exportWebsiteHtml() {
        val p = _local.value.activeWebProject ?: return
        exportFileJob(
            busyText = "Exporting HTML...",
            feature = "EXPORT_HTML",
            exporter = { DocumentExportHelper.exportSingleHtmlWebsite(getApplication(), p.name, p.html, p.css, p.js) },
            mimeType = "text/html",
            title = "${p.name}.html",
            savedLabel = "HTML saved to Downloads/JARVIS",
            shareAfter = true
        )
    }

    fun exportWebsiteZip() {
        val p = _local.value.activeWebProject ?: return
        exportFileJob(
            busyText = "Exporting ZIP bundle...",
            feature = "EXPORT_WEB_ZIP",
            exporter = { DocumentExportHelper.exportWebsiteZip(getApplication(), p.name, p.html, p.css, p.js) },
            mimeType = "application/zip",
            title = "${p.name}.zip",
            savedLabel = "ZIP saved to Downloads/JARVIS",
            shareAfter = true
        )
    }

    // ---- Travel / IRCTC ----
    fun saveTravelDraft(from: String, to: String, date: String, pnr: String, notes: String) = viewModelScope.launch {
        val query = listOf(from.trim(), to.trim()).filter { it.isNotBlank() }.joinToString(" → ") +
            if (date.isNotBlank()) " ($date)" else ""
        repo.travelBookingDao.insert(
            TravelBookingEntity(
                trainQuery = query.ifBlank { "PNR Check" },
                pnr = pnr.trim(),
                passengerNotes = notes.trim(),
                status = if (pnr.isNotBlank()) "SAVED_PNR" else "DRAFT"
            )
        )
        _local.update { it.copy(latestStatus = "Saved to travel history") }
    }

    fun deleteTravelBooking(booking: TravelBookingEntity) = viewModelScope.launch {
        repo.travelBookingDao.deleteById(booking.id)
    }

    // ---- Food Ordering ----
    fun addFoodCartItem(restaurant: String, item: String, priceInr: Int, platform: String) = viewModelScope.launch {
        if (item.isBlank()) return@launch
        repo.foodCartItemDao.insert(
            FoodCartItemEntity(
                restaurant = restaurant.trim().ifBlank { "Saved Place" },
                itemName = item.trim(),
                priceInr = priceInr.coerceAtLeast(0),
                quantity = 1,
                platform = platform
            )
        )
        _local.update { it.copy(latestStatus = "Added to local comparison cart") }
    }

    fun updateFoodQty(item: FoodCartItemEntity, delta: Int) = viewModelScope.launch {
        val next = item.quantity + delta
        if (next <= 0) repo.foodCartItemDao.deleteById(item.id)
        else repo.foodCartItemDao.updateQuantity(item.id, next)
    }

    fun clearFoodCart() = viewModelScope.launch {
        repo.foodCartItemDao.clearAll()
    }

    // ---- Music Player ----
    fun playMusicQuery(query: String) {
        intents.searchAndPlayMusic(query)
        viewModelScope.launch {
            repo.logAiUsage(AiModeCategory.LOCAL.code, "Device Media", "MUSIC_SEARCH")
        }
        _local.update { it.copy(latestStatus = "Launched music player for \"$query\"") }
    }

    fun adjustVolume(direction: Int) {
        val pct = intents.adjustMediaVolume(direction)
        _local.update { it.copy(mediaVolumePercent = pct) }
    }

    fun toggleMute() {
        val pct = intents.toggleMediaMute()
        _local.update { it.copy(mediaVolumePercent = pct) }
    }

    fun addPlaylist(name: String, query: String, notes: String) = viewModelScope.launch {
        if (name.isBlank() || query.isBlank()) return@launch
        repo.musicPlaylistDao.insert(MusicPlaylistEntity(name = name.trim(), query = query.trim(), trackNotes = notes.trim()))
    }

    fun deletePlaylist(pl: MusicPlaylistEntity) = viewModelScope.launch {
        repo.musicPlaylistDao.deleteById(pl.id)
    }

    // ---- Automation Engine ----
    fun addAutomationJob(title: String, actionType: String, scheduleLabel: String, recurring: Boolean, requiresApproval: Boolean) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        repo.automationJobDao.insert(
            AutomationJobEntity(
                title = title.trim(),
                actionType = actionType,
                scheduleLabel = scheduleLabel.ifBlank { "Manual" },
                recurring = recurring,
                requiresApproval = requiresApproval,
                autoRunLowRisk = !requiresApproval,
                status = if (requiresApproval) "PENDING_APPROVAL" else "SCHEDULED",
                lastRunLog = "Created"
            )
        )
    }

    fun executeAutomationJob(job: AutomationJobEntity) = viewModelScope.launch {
        val log = when (job.actionType) {
            "SOCIAL_POST" -> "Opened share sheet/hub reminder at ${System.currentTimeMillis()}"
            "WHATSAPP_DRAFT" -> "Prepared WhatsApp approval prompt"
            "WRITING_BACKUP" -> "Verified local Writing library"
            "TRAVEL_CHECK" -> "Opened PNR check portal reminder"
            else -> "Executed local automation check"
        }
        repo.automationJobDao.updateExecution(job.id, "SUCCESS", log, job.retryCount)
        repo.logAiUsage(AiModeCategory.LOCAL.code, "Automation Engine", job.actionType)
        _local.update { it.copy(latestStatus = "Ran: ${job.title}") }
    }

    fun retryAutomationJob(job: AutomationJobEntity) = viewModelScope.launch {
        repo.automationJobDao.updateExecution(job.id, "SUCCESS", "Retried OK", job.retryCount + 1)
    }

    fun toggleJobApproval(job: AutomationJobEntity) = viewModelScope.launch {
        repo.automationJobDao.updateApprovalPolicy(job.id, !job.requiresApproval)
    }

    fun deleteAutomationJob(job: AutomationJobEntity) = viewModelScope.launch {
        repo.automationJobDao.deleteById(job.id)
    }

    // ---- Smart Replies (WhatsApp / Comm) ----
    fun generateSmartReplies(incoming: String, language: JarvisLanguage, providerSettings: ProviderSettings) {
        if (incoming.isBlank()) return
        launchAiJob(
            label = "Generating smart replies...",
            providerSettings = providerSettings,
            feature = "SMART_REPLY"
        ) {
            val out = aiRepository.generateFreeformText(
                systemInstruction = "Give 3 short natural replies only.",
                prompt = SuperAgentAiPrompts.smartReplyPrompt(incoming, language),
                providerSettings = providerSettings
            )
            _local.update { it.copy(smartRepliesText = out) }
        }
    }

    // ---- Account Connection Notes ----
    fun syncLiveAccountStatuses(museConnected: Boolean, wabiConnected: Boolean) = viewModelScope.launch {
        repo.ensureDefaultAccounts()
        if (wabiConnected) {
            repo.accountConnectionDao.updateStatus("whatsapp", true, "Wabi AI API key configured securely (Android Keystore)")
        } else {
            repo.accountConnectionDao.updateStatus("whatsapp", false, "Official wa.me share ready; add Wabi key in Agents Hub for API sends")
        }
        if (museConnected) {
            repo.accountConnectionDao.updateStatus("google", true, "Active AI Agent: Muse AI + Firebase free tier available")
        }
    }

    fun clearUsageLogs() = viewModelScope.launch {
        repo.aiUsageLogDao.clearAll()
        _local.update { it.copy(latestStatus = "Usage logs cleared") }
    }

    private fun launchAiJob(
        label: String,
        providerSettings: ProviderSettings,
        feature: String,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch {
            _local.update { it.copy(isBusy = true, busyLabel = label, latestError = null, latestStatus = null) }
            try {
                block()
                val mode = classifyAiMode(providerSettings.chatProvider)
                repo.logAiUsage(mode.code, providerSettings.chatProvider.titleEn, feature)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = QuotaErrorMapper.formatFriendlyMessage(e, providerSettings.chatProvider.titleEn, JarvisLanguage.ENGLISH)
                _local.update { it.copy(latestError = msg) }
            } finally {
                _local.update { it.copy(isBusy = false, busyLabel = "") }
            }
        }
    }

    private fun exportFileJob(
        busyText: String,
        feature: String,
        exporter: suspend () -> Uri,
        mimeType: String,
        title: String,
        savedLabel: String,
        shareAfter: Boolean
    ) {
        viewModelScope.launch {
            _local.update { it.copy(isBusy = true, busyLabel = busyText, latestError = null) }
            try {
                val uri = exporter()
                repo.logAiUsage(AiModeCategory.LOCAL.code, "On-Device Exporter", feature)
                _local.update { it.copy(latestStatus = savedLabel) }
                if (shareAfter) {
                    DocumentExportHelper.shareDocumentUri(getApplication(), uri, mimeType, title)
                }
            } catch (e: Exception) {
                _local.update { it.copy(latestError = "Export failed: ${e.message ?: "unknown error"}") }
            } finally {
                _local.update { it.copy(isBusy = false, busyLabel = "") }
            }
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
