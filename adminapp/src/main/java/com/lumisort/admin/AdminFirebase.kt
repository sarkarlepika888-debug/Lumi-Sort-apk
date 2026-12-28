package com.lumisort.admin

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object AdminFirebase {
  const val OWNER_EMAIL = "sarkarlepika888@gmail.com"
  private const val APP_NAME = "LumiSortAdmin"

  @Volatile private var cachedApp: FirebaseApp? = null

  fun ensureApp(context: Context): FirebaseApp {
    cachedApp?.let { return it }
    synchronized(this) {
      cachedApp?.let { return it }
      val existing = FirebaseApp.getApps(context).firstOrNull { it.name == APP_NAME }
      if (existing != null) {
        cachedApp = existing
        return existing
      }
      val options =
        FirebaseOptions.Builder()
          .setApiKey(context.getString(R.string.firebase_api_key))
          .setApplicationId(context.getString(R.string.firebase_app_id))
          .setProjectId(context.getString(R.string.firebase_project_id))
          .setStorageBucket(context.getString(R.string.firebase_storage_bucket))
          .build()
      return FirebaseApp.initializeApp(context.applicationContext, options, APP_NAME).also {
        cachedApp = it
      }
    }
  }

  fun auth(context: Context): FirebaseAuth = FirebaseAuth.getInstance(ensureApp(context))

  fun firestore(context: Context): FirebaseFirestore =
    FirebaseFirestore.getInstance(ensureApp(context), context.getString(R.string.firestore_database_id))

  fun isOwnerEmail(email: String?): Boolean =
    !email.isNullOrBlank() && email.trim().equals(OWNER_EMAIL, ignoreCase = true)

  fun normalizePasswordUnicode(raw: String): String =
    Normalizer.normalize(raw, Normalizer.Form.NFC).trim()

  fun normalizeHint(raw: String): String =
    Normalizer.normalize(raw, Normalizer.Form.NFC)
      .trim()
      .replace(Regex("\\s+"), " ")
      .lowercase(Locale.ROOT)

  fun hashAdminPassword(raw: String): String =
    sha256Hex("lumisort-admin-v1:${normalizePasswordUnicode(raw)}")

  fun hashAdminPasswordLegacy(raw: String): String =
    sha256Hex("lumisort-admin-v1:${raw.trim()}")

  fun verifyAdminSecret(
    rawInput: String,
    storedHash: String?,
    storedHint: String,
    isHintOnly: Boolean = false,
  ): Boolean {
    val clean = normalizePasswordUnicode(rawInput)
    if (clean.isEmpty()) return false
    val savedHintNorm = if (storedHint.isNotBlank()) normalizeHint(storedHint) else ""
    if (isHintOnly) {
      return savedHintNorm.isNotEmpty() && normalizeHint(clean) == savedHintNorm
    }
    if (!storedHash.isNullOrBlank() && storedHash.length == 64) {
      val nfcHash = hashAdminPassword(rawInput)
      if (nfcHash.equals(storedHash, ignoreCase = true)) return true
      val legacyHash = hashAdminPasswordLegacy(rawInput)
      if (legacyHash.equals(storedHash, ignoreCase = true)) return true
    }
    if (savedHintNorm.isNotEmpty() && normalizeHint(clean) == savedHintNorm) return true
    return false
  }

  private fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }
}

tailrec fun Context?.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

fun attemptSilentAdminSignIn(
  context: Context,
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onRestored: () -> Unit,
) {
  if (runCatching { AdminFirebase.auth(context).currentUser != null }.getOrDefault(true)) return
  val activity = context.findActivity() ?: return
  val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull() ?: return
  val googleIdOption =
    GetGoogleIdOption.Builder()
      .setServerClientId(clientId)
      .setFilterByAuthorizedAccounts(true)
      .setAutoSelectEnabled(true)
      .build()
  val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        AdminFirebase.auth(context)
          .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
          .await()
        onRestored()
      }
    } catch (_: NoCredentialException) {
      // No previously authorized account — stay silent
    } catch (_: GetCredentialCancellationException) {
      // Dismissed — stay silent
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Stay silent on background restore attempt
    }
  }
}

fun launchGoogleSignIn(
  context: Context,
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onSuccess: () -> Unit,
  onError: (String) -> Unit,
) {
  val activity =
    context.findActivity()
      ?: run {
        onError("Unable to open Google Sign-In right now.")
        return
      }
  val clientId = context.getString(R.string.default_web_client_id)
  val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        AdminFirebase.auth(context)
          .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
          .await()
        onSuccess()
      } else {
        onError("Unexpected Google credential returned.")
      }
    } catch (_: GetCredentialCancellationException) {
      onError("Google Sign-In was cancelled. Tap Verify Google Account to try again.")
    } catch (_: NoCredentialException) {
      onError("No Google account found on this phone. Add your owner Google account in Settings.")
    } catch (_: GetCredentialProviderConfigurationException) {
      onError("Google Play Services is unavailable on this device.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      val raw = e.localizedMessage.orEmpty()
      val friendly =
        if (raw.contains("28444") || raw.contains("DEVELOPER_ERROR", ignoreCase = true) || raw.contains("reauth", ignoreCase = true)) {
          "Google Sign-In app config mismatch (${e.localizedMessage ?: "error"}). Register package com.aistudio.lumisortadmin.xkpqzr in Firebase Console or use the Web Admin Panel."
        } else {
          raw.ifBlank { "Google Sign-In failed." }
        }
      onError(friendly)
    }
  }
}

fun signOutAdmin(
  context: Context,
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onDone: () -> Unit,
) {
  scope.launch {
    withContext(NonCancellable) {
      runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
      runCatching { AdminFirebase.auth(context).signOut() }
      onDone()
    }
  }
}
