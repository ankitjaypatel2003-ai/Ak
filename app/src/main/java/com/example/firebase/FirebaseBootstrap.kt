package com.example.firebase

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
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
    MISSING_CONFIG,
    FAILED
}

data class FirebaseHealthReport(
    val state: FirebaseInitState = FirebaseInitState.INITIALIZING,
    val applicationId: String = BuildConfig.APPLICATION_ID,
    val hasGoogleAppId: Boolean = false,
    val hasGoogleApiKey: Boolean = false,
    val hasProjectId: Boolean = false,
    val projectId: String = "",
    val storageBucket: String = "",
    val hasRecaptchaSiteKey: Boolean = false,
    val appCheckStatus: String = "Not initialized",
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
 * Single source of truth for safe, non-crashing FirebaseApp & App Check initialization.
 * Never invents credentials and never silently hides missing google-services.json errors.
 */
object FirebaseBootstrap {

    private val _health = MutableStateFlow(FirebaseHealthReport())
    val health: StateFlow<FirebaseHealthReport> = _health.asStateFlow()

    @Volatile
    private var appCheckInstalledForKey: String? = null

    private val lock = Any()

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
            val baseReport = inspectConfigResources(appCtx)

            if (!baseReport.hasCoreResources) {
                val missing = buildList {
                    if (!baseReport.hasGoogleAppId) add("google_app_id")
                    if (!baseReport.hasGoogleApiKey) add("google_api_key")
                    if (!baseReport.hasProjectId) add("project_id")
                }.joinToString(", ")
                val detail = "Missing Firebase config resources ($missing). " +
                    "Ensure app/google-services.json exists and its package_name matches ${appCtx.packageName}, then rebuild."
                Log.e(TAG, detail)
                val report = baseReport.copy(
                    state = FirebaseInitState.MISSING_CONFIG,
                    appCheckStatus = "Skipped (missing config)",
                    isAppCheckInstalled = false,
                    errorDetail = detail
                )
                _health.value = report
                return report
            }

            return try {
                val firebaseApp: FirebaseApp? = FirebaseApp.getApps(appCtx).firstOrNull()
                    ?: FirebaseApp.initializeApp(appCtx)

                if (firebaseApp == null) {
                    val detail = "FirebaseApp.initializeApp() returned null for package ${appCtx.packageName}. " +
                        "Verify app/google-services.json matches applicationId and Google Services plugin ran."
                    Log.e(TAG, detail)
                    val report = baseReport.copy(
                        state = FirebaseInitState.MISSING_CONFIG,
                        appCheckStatus = "Skipped (FirebaseApp null)",
                        isAppCheckInstalled = false,
                        errorDetail = detail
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
                val detail = "Firebase initialization failed: ${e::class.simpleName}: ${e.message ?: "unknown error"}"
                Log.e(TAG, detail, e)
                val report = baseReport.copy(
                    state = FirebaseInitState.FAILED,
                    appCheckStatus = "Failed",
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
                    Log.d(TAG, "App Check debug secret stored.")
                }
                if (appCheckInstalledForKey != persistenceKey) {
                    FirebaseAppCheck.getInstance(firebaseApp).installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    appCheckInstalledForKey = persistenceKey
                    Log.d(TAG, "DebugAppCheckProviderFactory installed.")
                }
                Triple("Debug provider active", true, null)
            } else {
                val resId = getStringRes(appCtx, RECAPTCHA_SITE_KEY_RES)
                val siteKey = readString(appCtx, resId)
                if (siteKey.isBlank()) {
                    val warn = "Release build missing recaptcha_site_key in firebase_applet_config.xml."
                    Log.w(TAG, warn)
                    Triple("Missing reCAPTCHA site key", false, warn)
                } else {
                    if (appCheckInstalledForKey != persistenceKey) {
                        FirebaseAppCheck.getInstance(firebaseApp).installAppCheckProviderFactory(
                            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                        )
                        appCheckInstalledForKey = persistenceKey
                        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                    }
                    Triple("reCAPTCHA active", true, null)
                }
            }
        } catch (e: Exception) {
            val warn = "App Check setup warning: ${e.message ?: e::class.simpleName}"
            Log.e(TAG, warn, e)
            Triple("Warning (${e::class.simpleName})", false, warn)
        }
    }

    /**
     * Guards any Firebase AI call so it never throws an unhandled process crash.
     */
    fun requireReadyApp(): FirebaseApp {
        val current = _health.value
        val existing = runCatching {
            if (FirebaseApp.getApps(appContextOrNull() ?: return@runCatching null).isNotEmpty()) {
                FirebaseApp.getInstance()
            } else null
        }.getOrNull() ?: runCatching { FirebaseApp.getInstance() }.getOrNull()

        if (existing != null) return existing

        val msg = current.errorDetail ?: (
            "Default FirebaseApp is not initialized. Check app/google-services.json matches " +
                "${BuildConfig.APPLICATION_ID} or switch to a free non-Firebase AI provider in Settings."
            )
        throw FirebaseNotConfiguredException(msg, current)
    }

    @Volatile
    private var cachedAppContext: Context? = null

    fun bindApplicationContext(context: Context) {
        cachedAppContext = context.applicationContext ?: context
    }

    private fun appContextOrNull(): Context? = cachedAppContext

    @SuppressLint("DiscouragedApi")
    private fun getStringRes(context: Context, name: String): Int =
        context.resources.getIdentifier(name, "string", context.packageName)

    private fun readString(context: Context, resId: Int): String =
        if (resId != 0) runCatching { context.getString(resId).trim() }.getOrDefault("") else ""
}
