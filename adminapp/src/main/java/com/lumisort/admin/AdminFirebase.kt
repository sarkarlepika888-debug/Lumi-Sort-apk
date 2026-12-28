package com.lumisort.admin

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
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

  fun mapEmailPasswordAuthError(errorCode: String?, rawMessage: String?): String =
    when (errorCode) {
      "ERROR_OPERATION_NOT_ALLOWED" ->
        "Email/Password sign-in is disabled. Enable it in Firebase Console → Authentication → Sign-in method."
      "ERROR_USER_NOT_FOUND" ->
        "No Email/Password login found for this account yet. Link your password once in Web Admin → Profile."
      "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
        "Email/Password did not match. Make sure Email/Password is linked to $OWNER_EMAIL in Web Admin → Profile using your existing password."
      "ERROR_INVALID_EMAIL" ->
        "Please enter a valid owner email address."
      "ERROR_WEAK_PASSWORD" ->
        "Firebase Email/Password requires at least 6 characters."
      "ERROR_TOO_MANY_REQUESTS" ->
        "Too many failed attempts. Wait a minute and try again."
      "ERROR_NETWORK_REQUEST_FAILED" ->
        "No internet connection. Please check your network and try again."
      else ->
        rawMessage?.takeIf { it.isNotBlank() }
          ?: "Login failed. Check your email, password, and internet connection."
    }

  private fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }
}

suspend fun signInAdminWithEmailPassword(
  context: Context,
  email: String,
  password: String,
): Result<Unit> {
  val cleanEmail = email.trim()
  val cleanPw = AdminFirebase.normalizePasswordUnicode(password)
  if (!AdminFirebase.isOwnerEmail(cleanEmail)) {
    return Result.failure(
      IllegalArgumentException("Access denied. Only ${AdminFirebase.OWNER_EMAIL} can sign in.")
    )
  }
  if (cleanPw.isEmpty()) {
    return Result.failure(IllegalArgumentException("Please enter your password."))
  }
  return try {
    AdminFirebase.auth(context)
      .signInWithEmailAndPassword(cleanEmail, cleanPw)
      .await()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: FirebaseAuthInvalidUserException) {
    Result.failure(
      IllegalStateException(AdminFirebase.mapEmailPasswordAuthError(e.errorCode, e.localizedMessage))
    )
  } catch (e: FirebaseAuthInvalidCredentialsException) {
    Result.failure(
      IllegalStateException(AdminFirebase.mapEmailPasswordAuthError(e.errorCode, e.localizedMessage))
    )
  } catch (e: FirebaseAuthException) {
    Result.failure(
      IllegalStateException(AdminFirebase.mapEmailPasswordAuthError(e.errorCode, e.localizedMessage))
    )
  } catch (e: Exception) {
    Result.failure(
      IllegalStateException(AdminFirebase.mapEmailPasswordAuthError(null, e.localizedMessage))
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
