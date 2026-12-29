package com.lumisort.admin

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class OAuthCallbackPayload(
  val idToken: String,
  val accessToken: String,
  val state: String,
  val error: String,
)

object AdminFirebase {
  const val OWNER_EMAIL = "sarkarlepika888@gmail.com"
  const val OAUTH_CALLBACK_SCHEME = "anlumisort"
  const val OAUTH_CALLBACK_HOST = "auth"
  private const val APP_NAME = "LumiSortAdmin"
  private val STATE_REGEX = Regex("^[A-Za-z0-9_-]{16,128}$")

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
          .setGcmSenderId(context.getString(R.string.firebase_messaging_sender_id))
          .build()
      return FirebaseApp.initializeApp(context.applicationContext, options, APP_NAME).also {
        cachedApp = it
      }
    }
  }

  fun auth(context: Context): FirebaseAuth =
    FirebaseAuth.getInstance(ensureApp(context)).also { fbAuth ->
      runCatching {
        val domain = context.getString(R.string.firebase_auth_domain).trim()
        if (domain.isNotEmpty()) fbAuth.setCustomAuthDomain(domain)
      }
    }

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

  fun generateOAuthState(): String {
    val bytes = ByteArray(24)
    SecureRandom().nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
  }

  fun isValidOAuthState(state: String?): Boolean =
    !state.isNullOrBlank() && STATE_REGEX.matches(state.trim())

  fun buildWebOAuthBridgeUri(context: Context, state: String): Uri =
    Uri.parse(context.getString(R.string.web_oauth_bridge_url))
      .buildUpon()
      .appendQueryParameter("state", state)
      .build()

  fun parseOAuthCallbackUri(uri: Uri?): OAuthCallbackPayload? {
    if (uri == null) return null
    if (!OAUTH_CALLBACK_SCHEME.equals(uri.scheme, ignoreCase = true)) return null
    if (!OAUTH_CALLBACK_HOST.equals(uri.host, ignoreCase = true)) return null
    val rawParams = uri.fragment?.takeIf { it.isNotBlank() } ?: uri.encodedQuery.orEmpty()
    val parsed = Uri.Builder().encodedQuery(rawParams).build()
    return OAuthCallbackPayload(
      idToken = parsed.getQueryParameter("idToken").orEmpty().trim(),
      accessToken = parsed.getQueryParameter("accessToken").orEmpty().trim(),
      state = parsed.getQueryParameter("state").orEmpty().trim(),
      error = parsed.getQueryParameter("error").orEmpty().trim(),
    )
  }

  private fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }
}

/**
 * Launches the exact same Web Firebase Google Sign-In flow (on authorized domain
 * sarkarlepika888-debug.github.io) in the user's browser and returns to anlumisort://auth.
 * Completely avoids native Android GenericIdpActivity INVALID_APP_ID errors.
 */
fun launchWebGoogleSignIn(activity: Activity, state: String): Result<Unit> {
  if (activity.isFinishing || activity.isDestroyed) {
    return Result.failure(IllegalStateException("Screen closed before sign-in could start. Please try again."))
  }
  return try {
    val uri = AdminFirebase.buildWebOAuthBridgeUri(activity, state)
    val intent =
      Intent(Intent.ACTION_VIEW, uri).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    activity.startActivity(intent)
    Result.success(Unit)
  } catch (_: ActivityNotFoundException) {
    Result.failure(IllegalStateException("No browser found on this device to complete Google Sign-In."))
  } catch (t: Throwable) {
    Result.failure(IllegalStateException(t.localizedMessage ?: "Could not open Google Sign-In."))
  }
}

/**
 * Exchanges the Google OAuth token returned from the Web bridge via Firebase Auth's
 * signInWithCredential endpoint (verified to accept Google ID tokens with zero INVALID_APP_ID).
 * Strictly enforces sarkarlepika888@gmail.com and email verification.
 */
suspend fun completeGoogleTokenSignIn(
  context: Context,
  idToken: String,
  accessToken: String,
): Result<String> {
  if (idToken.isBlank() && accessToken.isBlank()) {
    return Result.failure(IllegalStateException("Google did not return a sign-in token. Please try again."))
  }
  return try {
    val auth = AdminFirebase.auth(context)
    val credential =
      GoogleAuthProvider.getCredential(
        idToken.ifBlank { null },
        accessToken.ifBlank { null },
      )
    val authResult = auth.signInWithCredential(credential).await()
    val user = authResult.user
    val email = user?.email.orEmpty().trim()
    if (!AdminFirebase.isOwnerEmail(email) || user?.isEmailVerified != true) {
      runCatching { auth.signOut() }
      Result.failure(
        IllegalArgumentException("Access denied for ${email.ifBlank { "this account" }}. Use ${AdminFirebase.OWNER_EMAIL} only.")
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
