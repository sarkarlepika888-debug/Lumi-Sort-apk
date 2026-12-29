package com.lumisort.admin

import android.app.Activity
import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.OAuthProvider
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
          .setGcmSenderId("186386684966")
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

  internal fun buildGoogleOAuthProvider(auth: FirebaseAuth): OAuthProvider =
    OAuthProvider.newBuilder("google.com", auth)
      .addCustomParameter("prompt", "select_account")
      .addCustomParameter("login_hint", OWNER_EMAIL)
      .build()

  private fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }
}

/**
 * Real Google Sign-In via Firebase Auth's web OAuth provider flow (Custom Tab).
 * Explicitly passes the named FirebaseAuth instance ("LumiSortAdmin") to OAuthProvider.newBuilder
 * because the 1-arg overload looks up the uninitialized [DEFAULT] FirebaseApp and crashes.
 * Strictly enforces sarkarlepika888@gmail.com only.
 */
suspend fun signInAdminWithGoogle(activity: Activity): Result<String> {
  if (activity.isFinishing || activity.isDestroyed) {
    return Result.failure(IllegalStateException("Screen closed before sign-in could start. Please try again."))
  }
  return try {
    val auth = AdminFirebase.auth(activity)
    val provider = AdminFirebase.buildGoogleOAuthProvider(auth)
    val pending = auth.pendingAuthResult
    val authResult =
      if (pending != null) {
        pending.await()
      } else {
        auth.startActivityForSignInWithProvider(activity, provider).await()
      }
    val email = authResult.user?.email.orEmpty().trim()
    if (!AdminFirebase.isOwnerEmail(email)) {
      runCatching { auth.signOut() }
      Result.failure(
        IllegalArgumentException("Access denied for $email. Use ${AdminFirebase.OWNER_EMAIL} only.")
      )
    } else {
      Result.success(email)
    }
  } catch (e: CancellationException) {
    throw e
  } catch (t: Throwable) {
    Result.failure(
      IllegalStateException(t.localizedMessage ?: "Google Sign-In failed. Please try again.")
    )
  }
}

fun signOutAdmin(
  context: Context,
  scope: CoroutineScope,
  onDone: () -> Unit,
) {
  scope.launch {
    withContext(NonCancellable) {
      runCatching { AdminFirebase.auth(context).signOut() }
      onDone()
    }
  }
}
