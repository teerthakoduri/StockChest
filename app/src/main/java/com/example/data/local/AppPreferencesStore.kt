package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

fun interface UserGeminiKeyProvider {
  fun getApiKey(): String?
}

enum class AiForecastMode(val storageKey: String, val label: String) {
  BOTH_OPTIONAL("both_optional", "Both (Flexible)"),
  BUILTIN_MATH("builtin_math", "Built-in Math"),
  GEMINI_BYOK("gemini_byok", "Own Gemini Key");

  companion object {
    fun fromKey(raw: String?): AiForecastMode =
      entries.firstOrNull { it.storageKey == raw } ?: BOTH_OPTIONAL
  }
}

object TermsLegalCopy {
  const val CURRENT_TERMS_VERSION = 1
  const val GEMINI_AI_STUDIO_URL = "https://aistudio.google.com/apikey"
  const val GITHUB_REPO_URL =
    "https://github.com/teerthakoduri/StockChest"

  val sections: List<Pair<String, String>> =
    listOf(
      "1. Vibe-Coded & Zero-Liability Disclaimer" to
        "StockChest is an experimental, vibe-coded open-source application created by Teertha Koduri ($GITHUB_REPO_URL) and provided strictly \"AS IS\" without any warranty of any kind. The creator (Teertha Koduri) takes zero responsibility or liability if the app fails, breaks, crashes, loses inventory data, or causes any financial or operational loss. By using this app, you agree not to pursue any legal claims or proceedings against Teertha Koduri.",
      "2. Open-Source Authority to Rebuild (MIT)" to
        "Everyone who downloads this app or its source code has complete authority under the MIT License (Copyright (c) 2026 Teertha Koduri) to inspect, modify, customize, fork, and rebuild it freely for personal or business use, at their own discretion and risk.",
      "3. Your Own Gemini AI Tokens (Chat Box & Forecasts)" to
        "All Gemini AI features—including the AI chat box and neural demand forecasts—are completely optional. Users can choose Built-in Math Only (0 tokens), Own Gemini Key, or Both inside the AI tab. If you use Gemini AI, your own Google AI Studio key is encrypted locally on your device and never sent to the developer or Firestore.",
      "4. Cloud Storage & App Permissions" to
        "• Google Sign-In & Cloud Firestore: Your SKUs, warehouse bins, purchase orders, and stock logs are synced to your personal authenticated workspace (users/{uid}) with offline caching.\n" +
          "• Camera Permission (Optional): Requested only at runtime when you open the live barcode/QR scanner.\n" +
          "• File Export & Backup (Zero-Permission): Uses Android's system document picker only when you export or restore CSV/JSON files.",
    )
}

class AppPreferencesStore(context: Context) : UserGeminiKeyProvider {
  private val appContext = context.applicationContext

  private val appPrefs =
    appContext.getSharedPreferences(PREFS_APP_NAME, Context.MODE_PRIVATE)
  private val keyPrefs =
    appContext.getSharedPreferences(PREFS_KEY_NAME, Context.MODE_PRIVATE)

  private val _termsAccepted =
    MutableStateFlow(appPrefs.getInt(KEY_TERMS_VERSION, 0) >= TermsLegalCopy.CURRENT_TERMS_VERSION)
  val termsAccepted: StateFlow<Boolean> = _termsAccepted.asStateFlow()

  private val _aiSetupSkipped =
    MutableStateFlow(appPrefs.getBoolean(KEY_AI_SKIPPED, false))
  val aiSetupSkipped: StateFlow<Boolean> = _aiSetupSkipped.asStateFlow()

  private val _darkThemeEnabled =
    MutableStateFlow(appPrefs.getBoolean(KEY_DARK_THEME, false))
  val darkThemeEnabled: StateFlow<Boolean> = _darkThemeEnabled.asStateFlow()

  private val _aiForecastMode =
    MutableStateFlow(AiForecastMode.fromKey(appPrefs.getString(KEY_AI_MODE, null)))
  val aiForecastMode: StateFlow<AiForecastMode> = _aiForecastMode.asStateFlow()

  private val _maskedKeyPreview = MutableStateFlow(computeMaskedPreview())
  val maskedKeyPreview: StateFlow<String?> = _maskedKeyPreview.asStateFlow()

  private val _hasUserGeminiKey = MutableStateFlow(!getApiKey().isNullOrBlank())
  val hasUserGeminiKey: StateFlow<Boolean> = _hasUserGeminiKey.asStateFlow()

  private val _isDemoModeActive =
    MutableStateFlow(appPrefs.getBoolean(KEY_DEMO_MODE_ACTIVE, false))
  val isDemoModeActive: StateFlow<Boolean> = _isDemoModeActive.asStateFlow()

  fun acceptTerms() {
    appPrefs
      .edit()
      .putInt(KEY_TERMS_VERSION, TermsLegalCopy.CURRENT_TERMS_VERSION)
      .putLong(KEY_TERMS_ACCEPTED_AT, System.currentTimeMillis())
      .apply()
    _termsAccepted.value = true
  }

  fun markAiSkipped(skipped: Boolean) {
    appPrefs.edit().putBoolean(KEY_AI_SKIPPED, skipped).apply()
    _aiSetupSkipped.value = skipped
  }

  fun setDarkThemeEnabled(enabled: Boolean) {
    appPrefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
    _darkThemeEnabled.value = enabled
  }

  fun setAiForecastMode(mode: AiForecastMode) {
    appPrefs.edit().putString(KEY_AI_MODE, mode.storageKey).apply()
    _aiForecastMode.value = mode
  }

  fun getSelectedWorkspaceId(userUid: String): String =
    appPrefs.getString("selected_ws_$userUid", userUid)?.takeIf { it.isNotBlank() } ?: userUid

  fun setSelectedWorkspaceId(userUid: String, workspaceId: String) {
    appPrefs.edit().putString("selected_ws_$userUid", workspaceId).apply()
  }

  fun setDemoModeActive(active: Boolean) {
    appPrefs.edit().putBoolean(KEY_DEMO_MODE_ACTIVE, active).apply()
    _isDemoModeActive.value = active
  }

  fun saveUserGeminiKey(rawKey: String): Boolean {
    val clean = rawKey.trim()
    if (clean.isBlank()) return false
    val encrypted = encryptWithKeystore(clean) ?: return false
    keyPrefs.edit().putString(KEY_GEMINI_ENCRYPTED, encrypted).apply()
    appPrefs.edit().putBoolean(KEY_AI_SKIPPED, false).apply()
    _aiSetupSkipped.value = false
    _hasUserGeminiKey.value = true
    _maskedKeyPreview.value = maskApiKey(clean)
    return true
  }

  fun clearUserGeminiKey() {
    keyPrefs.edit().remove(KEY_GEMINI_ENCRYPTED).apply()
    _hasUserGeminiKey.value = false
    _maskedKeyPreview.value = null
  }

  override fun getApiKey(): String? {
    val encoded = keyPrefs.getString(KEY_GEMINI_ENCRYPTED, null)?.takeIf { it.isNotBlank() } ?: return null
    return decryptWithKeystore(encoded)?.takeIf { it.isNotBlank() }
  }

  private fun computeMaskedPreview(): String? = getApiKey()?.let(::maskApiKey)

  private fun getOrCreateAesKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
    if (existing != null) return existing
    val keyGenerator =
      KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec =
      KeyGenParameterSpec.Builder(
          KEYSTORE_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    keyGenerator.init(spec)
    return keyGenerator.generateKey()
  }

  private fun encryptWithKeystore(plaintext: String): String? =
    runCatching {
      val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
      val iv = cipher.iv
      val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
      val combined = ByteArray(1 + iv.size + ciphertext.size)
      combined[0] = iv.size.toByte()
      System.arraycopy(iv, 0, combined, 1, iv.size)
      System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
      Base64.encodeToString(combined, Base64.NO_WRAP)
    }.getOrNull()

  private fun decryptWithKeystore(encoded: String): String? =
    runCatching {
      val combined = Base64.decode(encoded, Base64.NO_WRAP)
      val ivLen = combined[0].toInt() and 0xFF
      if (ivLen <= 0 || combined.size <= 1 + ivLen) return@runCatching null
      val iv = combined.copyOfRange(1, 1 + ivLen)
      val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
      val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
      val key = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey ?: return@runCatching null
      val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
      String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }.getOrNull()

  companion object {
    const val PREFS_APP_NAME = "stockpulse_app_prefs"
    const val PREFS_KEY_NAME = "stockpulse_ai_key_prefs"
    private const val KEY_TERMS_VERSION = "terms_accepted_version"
    private const val KEY_TERMS_ACCEPTED_AT = "terms_accepted_at"
    private const val KEY_AI_SKIPPED = "ai_setup_skipped"
    private const val KEY_DARK_THEME = "dark_theme_enabled"
    private const val KEY_AI_MODE = "ai_forecast_mode"
    private const val KEY_DEMO_MODE_ACTIVE = "demo_mode_active"
    private const val KEY_GEMINI_ENCRYPTED = "gemini_api_key_enc"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "stockpulse_gemini_key_aes"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"

    fun maskApiKey(key: String): String {
      val trimmed = key.trim()
      if (trimmed.length <= 8) return "••••${trimmed.takeLast(2)}"
      return "${trimmed.take(4)}••••${trimmed.takeLast(4)}"
    }
  }
}
