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
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import java.security.MessageDigest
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

  fun hashAdminPassword(raw: String): String = sha256Hex("lumisort-admin-v1:${raw.trim()}")

  fun hashGamePassword(raw: String): String = sha256Hex("lumisort-game-v1:${raw.trim()}")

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
      onError("Google Sign-In was cancelled.")
    } catch (_: NoCredentialException) {
      onError("No Google account found on this phone. Add your Google account in Settings.")
    } catch (_: GetCredentialProviderConfigurationException) {
      onError("Google Play Services is unavailable on this device.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      onError(e.localizedMessage ?: "Google Sign-In failed.")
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
