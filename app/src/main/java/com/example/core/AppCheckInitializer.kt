package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.tasks.await

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val TOKEN_STORE_PREFIX = "com.google.firebase.appcheck.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

@Volatile
private var factoryInstalled = false

@Volatile
private var lastTokenSource: String = "uninitialized"

@Volatile
private var lastCacheCleared: Boolean = false

@Volatile
private var lastInitError: String? = null

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val debugPrefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val previousSecret = debugPrefs.getString(DEBUG_SECRET_KEY, null)
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
            var secretChanged = false

            if (!debugToken.isNullOrEmpty()) {
                // Synchronous commit ensures secret is persisted before DebugAppCheckProviderFactory reads it.
                debugPrefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                if (previousSecret != debugToken) {
                    // Clear any cached App Check token minted from a previous or invalid secret.
                    context.getSharedPreferences(
                        "$TOKEN_STORE_PREFIX$persistenceKey",
                        Context.MODE_PRIVATE
                    ).edit().clear().commit()
                    secretChanged = true
                    lastCacheCleared = true
                } else {
                    lastCacheCleared = false
                }
                lastTokenSource = "intent"
                Log.d(TAG, "App Check debug secret configured from Intent (secretChanged=$secretChanged).")
            } else {
                lastTokenSource = if (!previousSecret.isNullOrEmpty()) "persisted" else "auto-generated"
                lastCacheCleared = false
                Log.w(TAG, "No debug token found in Intent extra (source=$lastTokenSource).")
            }

            if (!factoryInstalled || secretChanged) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                factoryInstalled = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed (reinstalled=$secretChanged).")
            }
            lastInitError = null
        } else {
            if (!factoryInstalled) {
                val resId = context.resources.getIdentifier(
                    RECAPTCHA_SITE_KEY_RES,
                    "string",
                    context.packageName
                )
                if (resId != 0) {
                    val siteKey = context.getString(resId)
                    if (siteKey.isNotBlank()) {
                        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                        )
                        factoryInstalled = true
                        lastTokenSource = "recaptcha"
                        lastInitError = null
                        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                    } else {
                        lastTokenSource = "missing-recaptcha"
                        lastInitError = "recaptcha_site_key is blank"
                        Log.e(TAG, "recaptcha_site_key resource string is blank.")
                    }
                } else {
                    lastTokenSource = "missing-recaptcha"
                    lastInitError = "recaptcha_site_key resource not found"
                    Log.e(TAG, "recaptcha_site_key string resource not found in package.")
                }
            }
        }
    } catch (e: Exception) {
        lastInitError = e.localizedMessage ?: e.javaClass.simpleName
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

fun appCheckTokenSource(): String = lastTokenSource

fun appCheckDiagnosticSummary(): String {
    val mode = if (BuildConfig.DEBUG) "debug" else "release"
    val suffix = try {
        FirebaseApp.getInstance().options.applicationId.takeLast(6)
    } catch (_: Exception) {
        "unknown"
    }
    val errPart = lastInitError?.let { ", initErr=$it" }.orEmpty()
    val cachePart = if (lastCacheCleared) ", cacheCleared=true" else ""
    return "mode=$mode, source=$lastTokenSource, app=...$suffix$cachePart$errPart"
}

/**
 * Explicitly forces Firebase App Check to mint a fresh token when the user taps Retry.
 * Returns null on success, or an error detail string if attestation itself fails.
 */
suspend fun forceRefreshAppCheckToken(): String? = try {
    FirebaseAppCheck.getInstance().getAppCheckToken(true).await()
    null
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Exception) {
    Log.e(TAG, "Force App Check token refresh failed", e)
    e.localizedMessage?.replace('\n', ' ')?.trim()?.take(180)
        ?: e.javaClass.simpleName
}

/**
 * Returns this device's own debug UUID ONLY in debug builds when no launch Intent token
 * was supplied, so developers testing on a physical device can register it in Firebase Console
 * without hunting through Logcat. Never returns a release key or injected Intent token.
 */
fun getLocalDebugTokenForRegistration(context: Context): String? {
    if (!BuildConfig.DEBUG || lastTokenSource == "intent") return null
    return try {
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        prefs.getString(DEBUG_SECRET_KEY, null)?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}
