package com.example.data

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

@Volatile
private var appCheckConfigured = false

fun ensureFirebaseInitialized(context: Context): Boolean {
    val appContext = context.applicationContext
    return try {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            true
        } else if (FirebaseApp.initializeApp(appContext) != null) {
            true
        } else {
            val options = buildFirebaseOptionsFromResources(appContext)
            if (options != null) {
                FirebaseApp.initializeApp(appContext, options) != null
            } else {
                Log.e(TAG, "FirebaseOptions could not be resolved from APK resources (missing google-services.json at build time).")
                false
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize FirebaseApp", e)
        false
    }
}

private fun buildFirebaseOptionsFromResources(appContext: Context): FirebaseOptions? {
    val candidatePackages = listOf(appContext.packageName, "com.example").distinct()
    fun findString(name: String): String? {
        for (pkg in candidatePackages) {
            val id = appContext.resources.getIdentifier(name, "string", pkg)
            if (id != 0) {
                val value = appContext.getString(id)
                if (value.isNotBlank()) return value
            }
        }
        return null
    }

    val appId = findString("google_app_id") ?: return null
    val apiKey = findString("google_api_key") ?: return null
    val builder = FirebaseOptions.Builder()
        .setApplicationId(appId)
        .setApiKey(apiKey)
    findString("project_id")?.let { builder.setProjectId(it) }
    findString("gcm_defaultSenderId")?.let { builder.setGcmSenderId(it) }
    findString("google_storage_bucket")?.let { builder.setStorageBucket(it) }
    return builder.build()
}

fun configureAppCheck(context: Context, intent: Intent?) {
    val appContext = context.applicationContext
    try {
        if (!ensureFirebaseInitialized(appContext)) {
            Log.e(TAG, "Skipping App Check setup because Default FirebaseApp is not initialized.")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = appContext.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() ensures DebugAppCheckProviderFactory reads the token immediately.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            if (!appCheckConfigured || !debugToken.isNullOrEmpty()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckConfigured = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            }
        } else if (!appCheckConfigured) {
            val resId = appContext.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                appContext.packageName
            )
            if (resId != 0) {
                val siteKey = appContext.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    appCheckConfigured = true
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
