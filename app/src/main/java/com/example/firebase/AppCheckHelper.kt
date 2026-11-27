package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_SECRET_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val PREF_NAME = "com.google.firebase.appcheck.debug.store.%s"
private const val PREF_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun configureAppCheck(context: Context, intent: Intent? = null) {
  try {
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    val app = FirebaseApp.getInstance()
    val appCheck = FirebaseAppCheck.getInstance(app)

    if (BuildConfig.DEBUG) {
      val token =
        intent?.getStringExtra(DEBUG_SECRET_EXTRA)?.takeIf { it.isNotBlank() }
          ?: runCatching {
            val field = BuildConfig::class.java.getField(DEBUG_SECRET_EXTRA)
            (field.get(null) as? String)?.takeIf { it.isNotBlank() }
          }.getOrNull()

      if (!token.isNullOrBlank()) {
        val prefsName = String.format(PREF_NAME, app.persistenceKey)
        // Must commit() synchronously before DebugAppCheckProviderFactory reads it
        context
          .getSharedPreferences(prefsName, Context.MODE_PRIVATE)
          .edit()
          .putString(PREF_KEY, token)
          .commit()
        Log.d(TAG, "App Check debug secret configured.")
      }
      appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    } else {
      val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
      val siteKey = if (resId != 0) context.getString(resId) else ""
      if (siteKey.isNotBlank()) {
        appCheck.installAppCheckProviderFactory(
          RecaptchaAppCheckProviderFactory.getInstance(siteKey)
        )
      } else {
        Log.e(TAG, "recaptcha_site_key resource is missing or blank.")
      }
    }
  } catch (e: Exception) {
    Log.e(TAG, "Failed to initialize Firebase App Check", e)
  }
}
