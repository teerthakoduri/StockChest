package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AuthUiState {
  data object Loading : AuthUiState
  data class SignedOut(val errorMessage: String? = null) : AuthUiState
  data class SignedIn(
    val uid: String,
    val displayName: String,
    val email: String,
  ) : AuthUiState
}

class AuthViewModel : ViewModel() {
  private val firebaseAuth = Firebase.auth
  private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Loading)
  val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

  private val _isSigningIn = MutableStateFlow(false)
  val isSigningIn: StateFlow<Boolean> = _isSigningIn.asStateFlow()

  private var autoSignInAttempted = false

  init {
    val currentUser = firebaseAuth.currentUser
    if (currentUser != null) {
      _authState.value = currentUser.toSignedInState()
    } else {
      _authState.value = AuthUiState.SignedOut()
    }
  }

  fun attemptAutoSignInIfNeeded(context: Context) {
    if (firebaseAuth.currentUser != null) {
      val user = firebaseAuth.currentUser!!
      _authState.value = user.toSignedInState()
      viewModelScope.launch { ensureUserProfileDoc(context, user) }
      return
    }
    if (autoSignInAttempted) return
    autoSignInAttempted = true
    val hostContext = context.findActivity() ?: context

    viewModelScope.launch {
      try {
        val credentialManager = CredentialManager.create(hostContext)
        val googleIdOption =
          GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(hostContext.getString(R.string.default_web_client_id))
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val result = credentialManager.getCredential(context = hostContext, request = request)
        val credential = result.credential
        if (credential is CustomCredential &&
          credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
          val idTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
          val authResult =
            firebaseAuth
              .signInWithCredential(GoogleAuthProvider.getCredential(idTokenCredential.idToken, null))
              .await()
          val user = authResult.user
          if (user != null) {
            _authState.value = user.toSignedInState()
            viewModelScope.launch { ensureUserProfileDoc(hostContext, user) }
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (_: NoCredentialException) {
        if (firebaseAuth.currentUser == null && !_isSigningIn.value) {
          _authState.value = AuthUiState.SignedOut()
        }
      } catch (e: Exception) {
        Log.d("AuthViewModel", "Silent auto sign-in skipped: ${e.message}")
        if (firebaseAuth.currentUser == null && !_isSigningIn.value) {
          _authState.value = AuthUiState.SignedOut()
        }
      }
    }
  }

  fun signInWithGoogle(context: Context) {
    if (_isSigningIn.value) return
    val hostContext = context.findActivity() ?: context
    _authState.value = AuthUiState.SignedOut(null)
    viewModelScope.launch {
      _isSigningIn.value = true
      try {
        val credentialManager = CredentialManager.create(hostContext)
        val signInWithGoogleOption =
          GetSignInWithGoogleOption.Builder(hostContext.getString(R.string.default_web_client_id))
            .build()
        val request =
          GetCredentialRequest.Builder().addCredentialOption(signInWithGoogleOption).build()
        val result = credentialManager.getCredential(context = hostContext, request = request)
        val credential = result.credential
        if (credential is CustomCredential &&
          credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
          val idTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
          val authResult =
            firebaseAuth
              .signInWithCredential(GoogleAuthProvider.getCredential(idTokenCredential.idToken, null))
              .await()
          val user = authResult.user
          if (user != null) {
            _authState.value = user.toSignedInState()
            viewModelScope.launch { ensureUserProfileDoc(hostContext, user) }
          } else {
            _authState.value = AuthUiState.SignedOut("Sign-in succeeded without a Firebase user.")
          }
        } else {
          _authState.value = AuthUiState.SignedOut("Unsupported credential type returned.")
        }
      } catch (e: GetCredentialCancellationException) {
        Log.w("AuthViewModel", "Google Sign-In cancelled or dismissed: ${e.message}", e)
        _authState.value =
          AuthUiState.SignedOut(
            "Google Sign-In did not complete. Check your internet connection, tap Continue with Google again, or make sure the APK was built from AI Studio with the registered keystore."
          )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("AuthViewModel", "Google sign-in failed", e)
        _authState.value =
          AuthUiState.SignedOut(
            e.localizedMessage ?: "Google Sign-In failed. Check internet and Play Services."
          )
      } finally {
        _isSigningIn.value = false
      }
    }
  }

  fun signOut(context: Context) {
    viewModelScope.launch {
      withContext(NonCancellable) {
        runCatching {
          CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
        firebaseAuth.signOut()
        _authState.value = AuthUiState.SignedOut()
      }
    }
  }

  private suspend fun ensureUserProfileDoc(context: Context, user: FirebaseUser) {
    runCatching {
      val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
      val payload =
        hashMapOf(
          "uid" to user.uid,
          "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Warehouse Owner"),
          "email" to (user.email ?: ""),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      db.collection("users").document(user.uid).set(payload, SetOptions.merge()).await()
    }.onFailure { e ->
      if (e is CancellationException) throw e
      Log.w("AuthViewModel", "Failed to sync user profile doc: ${e.message}")
    }
  }

  private fun FirebaseUser.toSignedInState(): AuthUiState.SignedIn =
    AuthUiState.SignedIn(
      uid = uid,
      displayName = displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore("@") ?: "User",
      email = email.orEmpty(),
    )

  private tailrec fun Context.findActivity(): Activity? =
    when (this) {
      is Activity -> this
      is ContextWrapper -> baseContext.findActivity()
      else -> null
    }
}
