package com.example.firebase

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.example.data.ChatProvider
import com.example.data.ProviderSettings
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException

private const val TAG = "FirebaseBootstrap"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

enum class FirebaseInitState {
    INITIALIZING,
    READY,
    NOT_CONFIGURED,
    DISABLED_BY_USER,
    FAILED
}

data class FirebaseHealthReport(
    val state: FirebaseInitState = FirebaseInitState.NOT_CONFIGURED,
    val applicationId: String = BuildConfig.APPLICATION_ID,
    val hasGoogleAppId: Boolean = false,
    val hasGoogleApiKey: Boolean = false,
    val hasProjectId: Boolean = false,
    val projectId: String = "",
    val storageBucket: String = "",
    val hasRecaptchaSiteKey: Boolean = false,
    val appCheckStatus: String = "Optional • Not active",
    val isAppCheckInstalled: Boolean = false,
    val authStatus: String = "Not required (local Room DB)",
    val firestoreStatus: String = "Not required (local Room DB)",
    val storageStatus: String = "Not required (device MediaStore)",
    val errorDetail: String? = null
) {
    val isReady: Boolean get() = state == FirebaseInitState.READY
    val hasCoreResources: Boolean get() = hasGoogleAppId && hasGoogleApiKey && hasProjectId
}

class FirebaseNotConfiguredException(
    override val message: String,
    val report: FirebaseHealthReport
) : IOException(message)

/**
 * Optional, zero-crash FirebaseApp & App Check initializer.
 * JARVIS works fully without Firebase (offline tools, Room DB, DataStore, Pollinations,
 * MP4 editor, PDF/DOCX/HTML/SRT exports, and REST AI providers).
 * Never invents credentials and never spams startup error banners when unconfigured.
 */
object FirebaseBootstrap {

    private val _health = MutableStateFlow(FirebaseHealthReport())
    val health: StateFlow<FirebaseHealthReport> = _health.asStateFlow()

    @Volatile
    private var appCheckInstalledForKey: String? = null

    @Volatile
    private var optionalEnabled: Boolean = true

    @Volatile
    private var cachedAppContext: Context? = null

    private val lock = Any()

    fun isEnabledByUser(): Boolean = optionalEnabled

    fun setOptionalEnabled(context: Context, enabled: Boolean): FirebaseHealthReport {
        optionalEnabled = enabled
        return if (!enabled) {
            val base = inspectConfigResources(context.applicationContext ?: context)
            val report = base.copy(
                state = FirebaseInitState.DISABLED_BY_USER,
                appCheckStatus = "Off (Optional mode)",
                isAppCheckInstalled = false,
                errorDetail = null
            )
            _health.value = report
            report
        } else {
            initializeSafely(context, null)
        }
    }

    /**
     * Picks the best working provider seamlessly when Firebase is optional/unconfigured:
     * preserves Gemini Free mode via Gemini REST key (or connected Groq / OpenRouter / Muse key).
     */
    fun resolveEffectiveChatProvider(settings: ProviderSettings): ChatProvider {
        if (settings.chatProvider != ChatProvider.FIREBASE_FREE) {
            return settings.chatProvider
        }
        if (optionalEnabled && _health.value.isReady) {
            return ChatProvider.FIREBASE_FREE
        }
        return when {
            settings.geminiApiKey.isNotBlank() -> ChatProvider.GEMINI_REST_KEY
            settings.groqApiKey.isNotBlank() -> ChatProvider.GROQ_FREE
            settings.openRouterApiKey.isNotBlank() -> ChatProvider.OPENROUTER_FREE
            settings.museApiKey.isNotBlank() -> ChatProvider.MUSE_AI_AGENT
            else -> ChatProvider.FIREBASE_FREE
        }
    }

    @SuppressLint("DiscouragedApi")
    fun inspectConfigResources(context: Context): FirebaseHealthReport {
        val appIdRes = getStringRes(context, "google_app_id")
        val apiKeyRes = getStringRes(context, "google_api_key")
        val projectIdRes = getStringRes(context, "project_id")
        val bucketRes = getStringRes(context, "google_storage_bucket")
        val recaptchaRes = getStringRes(context, RECAPTCHA_SITE_KEY_RES)

        val googleAppId = readString(context, appIdRes)
        val googleApiKey = readString(context, apiKeyRes)
        val projectId = readString(context, projectIdRes)
        val bucket = readString(context, bucketRes)
        val recaptchaKey = readString(context, recaptchaRes)

        return FirebaseHealthReport(
            state = FirebaseInitState.INITIALIZING,
            applicationId = context.packageName,
            hasGoogleAppId = googleAppId.isNotBlank(),
            hasGoogleApiKey = googleApiKey.isNotBlank(),
            hasProjectId = projectId.isNotBlank(),
            projectId = projectId,
            storageBucket = bucket,
            hasRecaptchaSiteKey = recaptchaKey.isNotBlank()
        )
    }

    @SuppressLint("ApplySharedPref", "DiscouragedApi")
    fun initializeSafely(context: Context, launchIntent: Intent? = null): FirebaseHealthReport {
        synchronized(lock) {
            val appCtx = context.applicationContext ?: context
            cachedAppContext = appCtx
            val baseReport = inspectConfigResources(appCtx)

            if (!optionalEnabled) {
                val report = baseReport.copy(
                    state = FirebaseInitState.DISABLED_BY_USER,
                    appCheckStatus = "Off (Optional mode)",
                    isAppCheckInstalled = false,
                    errorDetail = null
                )
                _health.value = report
                return report
            }

            if (!baseReport.hasCoreResources) {
                Log.i(TAG, "Optional Firebase is not configured in this build (offline/free REST mode active).")
                val report = baseReport.copy(
                    state = FirebaseInitState.NOT_CONFIGURED,
                    appCheckStatus = "Optional • Not configured",
                    isAppCheckInstalled = false,
                    errorDetail = null
                )
                _health.value = report
                return report
            }

            return try {
                val firebaseApp: FirebaseApp? = FirebaseApp.getApps(appCtx).firstOrNull()
                    ?: FirebaseApp.initializeApp(appCtx)

                if (firebaseApp == null) {
                    Log.i(TAG, "Optional FirebaseApp unavailable in this runtime; continuing in standalone mode.")
                    val report = baseReport.copy(
                        state = FirebaseInitState.NOT_CONFIGURED,
                        appCheckStatus = "Optional • Standalone mode",
                        isAppCheckInstalled = false,
                        errorDetail = null
                    )
                    _health.value = report
                    return report
                }

                val appCheckResult = installAppCheckSafely(appCtx, firebaseApp, launchIntent)
                val report = baseReport.copy(
                    state = FirebaseInitState.READY,
                    appCheckStatus = appCheckResult.first,
                    isAppCheckInstalled = appCheckResult.second,
                    errorDetail = appCheckResult.third
                )
                _health.value = report
                report
            } catch (e: Exception) {
                val detail = "Optional Firebase init issue: ${e::class.simpleName}: ${e.message ?: "unknown"}"
                Log.w(TAG, detail, e)
                val report = baseReport.copy(
                    state = FirebaseInitState.FAILED,
                    appCheckStatus = "Inactive",
                    isAppCheckInstalled = false,
                    errorDetail = detail
                )
                _health.value = report
                report
            }
        }
    }

    @SuppressLint("ApplySharedPref", "DiscouragedApi")
    private fun installAppCheckSafely(
        appCtx: Context,
        firebaseApp: FirebaseApp,
        launchIntent: Intent?
    ): Triple<String, Boolean, String?> {
        return try {
            val persistenceKey = firebaseApp.persistenceKey
            if (BuildConfig.DEBUG) {
                val debugToken = launchIntent?.getStringExtra(DEBUG_TOKEN_EXTRA)
                if (!debugToken.isNullOrEmpty()) {
                    val prefs = appCtx.getSharedPreferences(
                        "$DEBUG_STORE_PREFIX$persistenceKey",
                        Context.MODE_PRIVATE
                    )
                    prefs.edit().putString(DEBUG_SECRET_KEY, debugToken).commit()
                }
                if (appCheckInstalledForKey != persistenceKey) {
                    FirebaseAppCheck.getInstance(firebaseApp).installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    appCheckInstalledForKey = persistenceKey
                }
                Triple("Debug provider active", true, null)
            } else {
                val resId = getStringRes(appCtx, RECAPTCHA_SITE_KEY_RES)
                val siteKey = readString(appCtx, resId)
                if (siteKey.isBlank()) {
                    Triple("reCAPTCHA key not set (optional)", false, null)
                } else {
                    if (appCheckInstalledForKey != persistenceKey) {
                        FirebaseAppCheck.getInstance(firebaseApp).installAppCheckProviderFactory(
                            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                        )
                        appCheckInstalledForKey = persistenceKey
                    }
                    Triple("reCAPTCHA active", true, null)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "App Check optional setup skipped: ${e.message}")
            Triple("Skipped (${e::class.simpleName})", false, null)
        }
    }

    /**
     * Guards optional Firebase AI calls so they never throw an unhandled crash.
     */
    fun requireReadyApp(): FirebaseApp {
        val current = _health.value
        if (!optionalEnabled) {
            throw FirebaseNotConfiguredException(
                "Optional Firebase is turned off in Settings. You can enable it or use a free AI key (Gemini REST, Groq, OpenRouter, or Muse AI).",
                current
            )
        }
        val existing = runCatching {
            val ctx = cachedAppContext ?: return@runCatching null
            if (FirebaseApp.getApps(ctx).isNotEmpty()) FirebaseApp.getInstance() else null
        }.getOrNull()

        if (existing != null && current.isReady) return existing

        val msg = current.errorDetail
            ?: "Firebase is optional and not configured in this build. Offline tools, Pollinations photos, and MP4 Editor work normally — add a free Gemini REST / Groq / OpenRouter key in Settings or connect google-services.json later."
        throw FirebaseNotConfiguredException(msg, current)
    }

    fun bindApplicationContext(context: Context) {
        cachedAppContext = context.applicationContext ?: context
    }

    @SuppressLint("DiscouragedApi")
    private fun getStringRes(context: Context, name: String): Int =
        context.resources.getIdentifier(name, "string", context.packageName)

    private fun readString(context: Context, resId: Int): String =
        if (resId != 0) runCatching { context.getString(resId).trim() }.getOrDefault("") else ""
}
