package com.lumisort.admin

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class AdminViewModel(application: Application) : AndroidViewModel(application) {
  private val ctx = application.applicationContext
  private val auth = AdminFirebase.auth(ctx)
  private val db = AdminFirebase.firestore(ctx)
  private val authPrefs = ctx.getSharedPreferences("admin_auth_prefs", Context.MODE_PRIVATE)

  private val _ui = MutableStateFlow(AdminUiState())
  val ui: StateFlow<AdminUiState> = _ui.asStateFlow()

  private var listeners = mutableListOf<ListenerRegistration>()
  private var securityListener: ListenerRegistration? = null
  private var storedAdminHash: String? = null
  private var storedHint: String = ""
  private var pendingUnlockInput: String? = null
  private var pendingUnlockIsHint: Boolean = false
  private var pendingForgotReset: Boolean = false
  private var rawPlayers: List<Map<String, Any?>> = emptyList()
  private var rawAdEvents: List<Pair<String, Map<String, Any?>>> = emptyList()
  private var rawScreenEvents: List<Map<String, Any?>> = emptyList()
  private var rawWebsiteEvents: List<Map<String, Any?>> = emptyList()
  private var rawAppInstalls: List<Pair<String, Map<String, Any?>>> = emptyList()
  private var rawReferrals: List<Pair<String, Map<String, Any?>>> = emptyList()
  private var rawReferralCodes: Map<String, String> = emptyMap()
  private var hasPrunedOldAdEvents = false
  private var adminLevelSyncCounter = 1

  private fun normalizeHint(raw: String): String = AdminFirebase.normalizeHint(raw)

  private fun cacheSecurity(hash: String?, hint: String) {
    val editor = authPrefs.edit()
    if (!hash.isNullOrBlank() && hash.length == 64) {
      editor.putString(KEY_CACHED_HASH, hash)
      editor.putBoolean(KEY_SECURITY_CONFIGURED, true)
    }
    if (hint.isNotBlank()) {
      editor.putString(KEY_CACHED_HINT, hint.trim())
    }
    editor.apply()
  }

  private fun loadCachedSecurity() {
    val cachedHash = authPrefs.getString(KEY_CACHED_HASH, null)
    if (!cachedHash.isNullOrBlank() && cachedHash.length == 64 && storedAdminHash.isNullOrBlank()) {
      storedAdminHash = cachedHash
    }
    val cachedHint = authPrefs.getString(KEY_CACHED_HINT, "").orEmpty().trim()
    if (cachedHint.isNotEmpty() && storedHint.isEmpty()) {
      storedHint = cachedHint
    }
  }

  private fun hasCachedSecurityConfigured(): Boolean =
    authPrefs.getBoolean(KEY_SECURITY_CONFIGURED, false) ||
      (authPrefs.getString(KEY_CACHED_HASH, null)?.length == 64)

  init {
    refreshAuthState()
  }

  fun refreshAuthState() {
    val user = auth.currentUser
    if (user == null) {
      stopListeners()
      stopSecurityListener()
      authPrefs.edit().remove(KEY_VERIFIED_UID).apply()
      loadCachedSecurity()
      val localKnown = hasCachedSecurityConfigured()
      if (localKnown) {
        _ui.value =
          AdminUiState(
            door = AdminDoor.PASSWORD_GATE,
            isSecurityConfigured = true,
            cloudSetupKnown = true,
            securityHint = storedHint,
          )
        return
      }
      _ui.value = AdminUiState(door = AdminDoor.PASSWORD_GATE, isSecurityConfigured = true, isLoading = true)
      viewModelScope.launch {
        val cloudConfigured =
          runCatching {
            val snap =
              runCatching { db.collection("admin_setup_status").document("global").get(Source.SERVER).await() }
                .getOrElse { db.collection("admin_setup_status").document("global").get().await() }
            snap.exists() && safeBoolean(snap, "configured", false)
          }.getOrDefault(false)
        if (cloudConfigured) {
          authPrefs.edit().putBoolean(KEY_SECURITY_CONFIGURED, true).apply()
          _ui.value =
            AdminUiState(
              door = AdminDoor.PASSWORD_GATE,
              isSecurityConfigured = true,
              cloudSetupKnown = true,
              isLoading = false,
            )
        } else {
          _ui.value =
            AdminUiState(
              door = AdminDoor.AUTH_GATE,
              isSecurityConfigured = false,
              cloudSetupKnown = false,
              isLoading = false,
            )
        }
      }
      return
    }
    _ui.update {
      it.copy(
        signedInEmail = user.email,
        signedInUid = user.uid,
        isLoading = true,
        authError = null,
      )
    }
    viewModelScope.launch {
      val cachedUid = authPrefs.getString(KEY_VERIFIED_UID, null)
      val authorized =
        try {
          when {
            AdminFirebase.isOwnerEmail(user.email) && user.isEmailVerified -> true
            cachedUid == user.uid -> true
            else -> db.collection("admins").document(user.uid).get().await().exists()
          }
        } catch (_: Exception) {
          cachedUid == user.uid || AdminFirebase.isOwnerEmail(user.email)
        }
      if (!authorized) {
        authPrefs.edit().remove(KEY_VERIFIED_UID).apply()
        pendingUnlockInput = null
        pendingUnlockIsHint = false
        pendingForgotReset = false
        runCatching { auth.signOut() }
        _ui.update {
          it.copy(
            isLoading = false,
            isAuthorizedOwner = false,
            door = AdminDoor.AUTH_GATE,
            authError = "Access denied for ${user.email ?: user.uid}. Use ${AdminFirebase.OWNER_EMAIL} only.",
            passwordError = null,
            hasWrongAttempt = false,
          )
        }
        return@launch
      }
      authPrefs.edit().putString(KEY_VERIFIED_UID, user.uid).apply()
      if (pendingForgotReset) {
        pendingForgotReset = false
        _ui.update {
          it.copy(
            isLoading = false,
            isAuthorizedOwner = true,
            isSecurityConfigured = true,
            cloudSetupKnown = true,
            authError = null,
            passwordError = null,
            hasWrongAttempt = false,
            door = AdminDoor.FORGOT_RESET_GATE,
          )
        }
        return@launch
      }
      loadSecurityConfig()
    }
  }

  companion object {
    private const val KEY_VERIFIED_UID = "verified_owner_uid"
    private const val KEY_CACHED_HASH = "cached_pw_hash"
    private const val KEY_CACHED_HINT = "cached_pw_hint"
    private const val KEY_SECURITY_CONFIGURED = "security_configured"
    private const val KEY_PENDING_OAUTH_STATE = "pending_oauth_state"
    private const val KEY_PENDING_FORGOT_RESET = "pending_forgot_reset"
  }

  private fun stopSecurityListener() {
    securityListener?.let { runCatching { it.remove() } }
    securityListener = null
  }

  private fun startSecurityListener() {
    stopSecurityListener()
    securityListener =
      runCatching {
        db.collection("admin_private").document("security").addSnapshotListener { snap, err ->
          if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
          runCatching {
            val nextHash = safeString(snap, "passwordHash")
            if (nextHash.isNotBlank()) storedAdminHash = nextHash
            val nextHint = safeString(snap, "hint").trim()
            if (nextHint.isNotEmpty()) storedHint = nextHint
            cacheSecurity(storedAdminHash, storedHint)
            val configured = storedAdminHash?.length == 64 || hasCachedSecurityConfigured()
            _ui.update { it.copy(isSecurityConfigured = configured, securityHint = storedHint) }
          }
        }
      }.getOrNull()
  }

  private fun safeString(snap: DocumentSnapshot, field: String, fallback: String = ""): String =
    when (val v = runCatching { snap.get(field) }.getOrNull()) {
      is String -> v
      else -> fallback
    }

  private fun safeBoolean(snap: DocumentSnapshot, field: String, fallback: Boolean): Boolean =
    when (val v = runCatching { snap.get(field) }.getOrNull()) {
      is Boolean -> v
      else -> fallback
    }

  private fun safeLong(snap: DocumentSnapshot, field: String, fallback: Long = 0L): Long =
    when (val v = runCatching { snap.get(field) }.getOrNull()) {
      is Number -> v.toLong()
      is String -> v.trim().toLongOrNull() ?: fallback
      else -> fallback
    }

  private suspend fun loadSecurityConfig() {
    loadCachedSecurity()
    try {
      val docRef = db.collection("admin_private").document("security")
      val snap = runCatching { docRef.get(Source.SERVER).await() }.getOrElse { docRef.get().await() }
      if (snap.exists()) {
        val nextHash = safeString(snap, "passwordHash")
        if (nextHash.isNotBlank()) storedAdminHash = nextHash
        val hint = safeString(snap, "hint").trim()
        if (hint.isNotEmpty()) storedHint = hint
        cacheSecurity(storedAdminHash, storedHint)
      }
      val configured = storedAdminHash?.length == 64 || hasCachedSecurityConfigured()
      startSecurityListener()
      val queued = pendingUnlockInput
      val queuedIsHint = pendingUnlockIsHint
      pendingUnlockInput = null
      pendingUnlockIsHint = false
      if (!queued.isNullOrBlank() && configured) {
        _ui.update {
          it.copy(
            isLoading = false,
            isAuthorizedOwner = true,
            isSecurityConfigured = true,
            securityHint = storedHint,
            authError = null,
            passwordError = null,
            hasWrongAttempt = false,
            door = AdminDoor.PASSWORD_GATE,
          )
        }
        if (queuedIsHint) submitHintUnlock(queued, null) else submitUnlockPassword(queued, null)
        return
      }
      _ui.update {
        it.copy(
          isLoading = false,
          isAuthorizedOwner = true,
          isSecurityConfigured = configured,
          cloudSetupKnown = configured,
          securityHint = storedHint,
          authError = null,
          passwordError = null,
          hasWrongAttempt = false,
          door = AdminDoor.PASSWORD_GATE,
        )
      }
    } catch (e: Exception) {
      val cachedConfigured = hasCachedSecurityConfigured() && storedAdminHash?.length == 64
      val queued = pendingUnlockInput
      val queuedIsHint = pendingUnlockIsHint
      pendingUnlockInput = null
      pendingUnlockIsHint = false
      if (cachedConfigured && !queued.isNullOrBlank()) {
        _ui.update {
          it.copy(
            isLoading = false,
            isAuthorizedOwner = true,
            isSecurityConfigured = true,
            securityHint = storedHint,
            authError = null,
            passwordError = null,
            door = AdminDoor.PASSWORD_GATE,
          )
        }
        if (queuedIsHint) submitHintUnlock(queued, null) else submitUnlockPassword(queued, null)
        return
      }
      _ui.update {
        it.copy(
          isLoading = false,
          isAuthorizedOwner = true,
          isSecurityConfigured = cachedConfigured || hasCachedSecurityConfigured(),
          securityHint = storedHint,
          passwordError = e.localizedMessage ?: "Failed to load password settings. Check internet connection.",
          door = AdminDoor.PASSWORD_GATE,
        )
      }
    }
  }

  fun startGoogleSignIn(activity: Activity, forForgotReset: Boolean) {
    val state = AdminFirebase.generateOAuthState()
    authPrefs.edit()
      .putString(KEY_PENDING_OAUTH_STATE, state)
      .putBoolean(KEY_PENDING_FORGOT_RESET, forForgotReset)
      .apply()
    pendingForgotReset = forForgotReset
    _ui.update { it.copy(isLoading = false, authError = null, passwordError = null) }
    val result = launchWebGoogleSignIn(activity, state)
    result.onFailure { err ->
      authPrefs.edit()
        .remove(KEY_PENDING_OAUTH_STATE)
        .remove(KEY_PENDING_FORGOT_RESET)
        .apply()
      pendingForgotReset = false
      pendingUnlockInput = null
      pendingUnlockIsHint = false
      val msg = err.message ?: "Google Sign-In failed. Please try again."
      _ui.update {
        it.copy(
          isLoading = false,
          authError = if (it.door == AdminDoor.AUTH_GATE) msg else null,
          passwordError = if (it.door != AdminDoor.AUTH_GATE) msg else null,
        )
      }
    }
  }

  fun handleOAuthCallback(payload: OAuthCallbackPayload) {
    val expectedState = authPrefs.getString(KEY_PENDING_OAUTH_STATE, null)
    val savedForgotReset = authPrefs.getBoolean(KEY_PENDING_FORGOT_RESET, false)
    authPrefs.edit()
      .remove(KEY_PENDING_OAUTH_STATE)
      .remove(KEY_PENDING_FORGOT_RESET)
      .apply()

    if (payload.error.isNotBlank()) {
      pendingForgotReset = false
      pendingUnlockInput = null
      pendingUnlockIsHint = false
      _ui.update {
        it.copy(
          isLoading = false,
          authError = if (it.door == AdminDoor.AUTH_GATE) payload.error else null,
          passwordError = if (it.door != AdminDoor.AUTH_GATE) payload.error else null,
        )
      }
      return
    }

    if (expectedState.isNullOrBlank() || payload.state != expectedState) {
      pendingForgotReset = false
      pendingUnlockInput = null
      pendingUnlockIsHint = false
      val msg = "Sign-in verification expired. Please try again."
      _ui.update {
        it.copy(
          isLoading = false,
          authError = if (it.door == AdminDoor.AUTH_GATE) msg else null,
          passwordError = if (it.door != AdminDoor.AUTH_GATE) msg else null,
        )
      }
      return
    }

    _ui.update { it.copy(isLoading = true, authError = null, passwordError = null) }
    viewModelScope.launch {
      val result = completeGoogleTokenSignIn(ctx, payload.idToken, payload.accessToken)
      result.fold(
        onSuccess = {
          pendingForgotReset = savedForgotReset
          refreshAuthState()
        },
        onFailure = { err ->
          pendingForgotReset = false
          pendingUnlockInput = null
          pendingUnlockIsHint = false
          val msg = err.message ?: "Google Sign-In failed. Please try again."
          _ui.update {
            it.copy(
              isLoading = false,
              authError = if (it.door == AdminDoor.AUTH_GATE) msg else null,
              passwordError = if (it.door != AdminDoor.AUTH_GATE) msg else null,
            )
          }
        },
      )
    }
  }

  private suspend fun syncCloudSetupStatusFlag() {
    runCatching {
      db.collection("admin_setup_status")
        .document("global")
        .set(mapOf("configured" to true, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
    }
  }

  fun setupAdminPassword(adminPw: String, confirmAdminPw: String, hint: String) {
    val cleanAdmin = AdminFirebase.normalizePasswordUnicode(adminPw)
    val cleanConfirm = AdminFirebase.normalizePasswordUnicode(confirmAdminPw)
    when {
      hasCachedSecurityConfigured() -> setPasswordError("Password already exists. Reconnect to internet to sign in instead of resetting.")
      cleanAdmin.length < 4 -> setPasswordError("Password must be at least 4 characters.")
      cleanAdmin != cleanConfirm -> setPasswordError("Passwords do not match.")
      else -> {
        _ui.update { it.copy(isLoading = true, passwordError = null) }
        viewModelScope.launch {
          try {
            val adminHash = AdminFirebase.hashAdminPassword(cleanAdmin)
            val payload =
              mutableMapOf<String, Any>(
                "passwordHash" to adminHash,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            val cleanHint = AdminFirebase.normalizePasswordUnicode(hint).take(60)
            if (cleanHint.isNotEmpty()) payload["hint"] = cleanHint
            db.collection("admin_private").document("security").set(payload).await()
            syncCloudSetupStatusFlag()
            storedAdminHash = adminHash
            storedHint = cleanHint
            cacheSecurity(adminHash, cleanHint)
            startSecurityListener()
            _ui.update {
              it.copy(
                isLoading = false,
                isSecurityConfigured = true,
                cloudSetupKnown = true,
                securityHint = cleanHint,
                hasWrongAttempt = false,
                passwordError = null,
                door = AdminDoor.ADMIN_PANEL,
                statusMessage = "Admin password saved!",
              )
            }
            startLiveListeners()
          } catch (e: CancellationException) {
            throw e
          } catch (e: Throwable) {
            _ui.update {
              it.copy(
                isLoading = false,
                passwordError = e.localizedMessage ?: "Could not save password.",
              )
            }
          }
        }
      }
    }
  }

  fun resetForgottenPassword(adminPw: String, confirmAdminPw: String, hint: String) {
    val cleanAdmin = AdminFirebase.normalizePasswordUnicode(adminPw)
    val cleanConfirm = AdminFirebase.normalizePasswordUnicode(confirmAdminPw)
    when {
      cleanAdmin.length < 4 -> setPasswordError("Password must be at least 4 characters.")
      cleanAdmin != cleanConfirm -> setPasswordError("Passwords do not match.")
      else -> {
        _ui.update { it.copy(isLoading = true, passwordError = null) }
        viewModelScope.launch {
          try {
            val adminHash = AdminFirebase.hashAdminPassword(cleanAdmin)
            val cleanHint = AdminFirebase.normalizePasswordUnicode(hint).take(60).ifEmpty { storedHint }
            val payload =
              mutableMapOf<String, Any>(
                "passwordHash" to adminHash,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            if (cleanHint.isNotEmpty()) payload["hint"] = cleanHint
            db.collection("admin_private").document("security").set(payload).await()
            syncCloudSetupStatusFlag()
            storedAdminHash = adminHash
            storedHint = cleanHint
            cacheSecurity(adminHash, cleanHint)
            startSecurityListener()
            _ui.update {
              it.copy(
                isLoading = false,
                isSecurityConfigured = true,
                cloudSetupKnown = true,
                securityHint = cleanHint,
                hasWrongAttempt = false,
                passwordError = null,
                door = AdminDoor.ADMIN_PANEL,
                statusMessage = "Password reset successfully!",
              )
            }
            startLiveListeners()
          } catch (e: CancellationException) {
            throw e
          } catch (e: Throwable) {
            _ui.update {
              it.copy(
                isLoading = false,
                passwordError = e.localizedMessage ?: "Could not reset password.",
              )
            }
          }
        }
      }
    }
  }

  fun submitUnlockPassword(rawPw: String, activity: Activity?) {
    val clean = AdminFirebase.normalizePasswordUnicode(rawPw)
    if (clean.isEmpty()) {
      setPasswordError(ctx.getString(R.string.please_enter_password))
      return
    }
    if (auth.currentUser == null || !_ui.value.isAuthorizedOwner) {
      loadCachedSecurity()
      if (storedAdminHash?.length == 64 || storedHint.isNotBlank()) {
        val localOk = AdminFirebase.verifyAdminSecret(rawPw, storedAdminHash, storedHint, isHintOnly = false)
        if (!localOk) {
          markWrongAttempt()
          return
        }
      }
      if (activity != null) {
        pendingUnlockInput = rawPw
        pendingUnlockIsHint = false
        startGoogleSignIn(activity, forForgotReset = false)
      } else {
        setPasswordError("Google verification required to restore cloud access.")
      }
      return
    }
    viewModelScope.launch {
      try {
        loadCachedSecurity()
        var ok = AdminFirebase.verifyAdminSecret(rawPw, storedAdminHash, storedHint, isHintOnly = false)
        if (!ok) {
          val fetched =
            runCatching {
              val ref = db.collection("admin_private").document("security")
              runCatching { ref.get(Source.SERVER).await() }.getOrElse { ref.get().await() }
            }.getOrNull()
          if (fetched != null && fetched.exists()) {
            val nextHash = safeString(fetched, "passwordHash")
            if (nextHash.isNotBlank()) storedAdminHash = nextHash
            val nextHint = safeString(fetched, "hint").trim()
            if (nextHint.isNotEmpty()) storedHint = nextHint
            cacheSecurity(storedAdminHash, storedHint)
          }
          ok = AdminFirebase.verifyAdminSecret(rawPw, storedAdminHash, storedHint, isHintOnly = false)
        }
        if (ok) {
          _ui.update {
            it.copy(
              authError = null,
              passwordError = null,
              hasWrongAttempt = false,
              isLoading = false,
              door = AdminDoor.ADMIN_PANEL,
            )
          }
          startLiveListeners()
        } else {
          markWrongAttempt()
        }
      } catch (e: CancellationException) {
        throw e
      } catch (t: Throwable) {
        setPasswordError(t.localizedMessage ?: "Could not verify password. Please try again.")
      }
    }
  }

  fun submitHintUnlock(rawHint: String, activity: Activity?) {
    val clean = AdminFirebase.normalizePasswordUnicode(rawHint)
    if (clean.isEmpty()) {
      setPasswordError("Please enter your hint.")
      return
    }
    if (auth.currentUser == null || !_ui.value.isAuthorizedOwner) {
      loadCachedSecurity()
      if (storedHint.isNotBlank()) {
        val localOk = AdminFirebase.verifyAdminSecret(rawHint, storedAdminHash, storedHint, isHintOnly = true)
        if (!localOk) {
          markWrongHint()
          return
        }
      }
      if (activity != null) {
        pendingUnlockInput = rawHint
        pendingUnlockIsHint = true
        startGoogleSignIn(activity, forForgotReset = false)
      } else {
        setPasswordError("Google verification required to restore cloud access.")
      }
      return
    }
    viewModelScope.launch {
      try {
        loadCachedSecurity()
        var ok = AdminFirebase.verifyAdminSecret(rawHint, storedAdminHash, storedHint, isHintOnly = true)
        if (!ok) {
          val fetched =
            runCatching {
              val ref = db.collection("admin_private").document("security")
              runCatching { ref.get(Source.SERVER).await() }.getOrElse { ref.get().await() }
            }.getOrNull()
          if (fetched != null && fetched.exists()) {
            val nextHash = safeString(fetched, "passwordHash")
            if (nextHash.isNotBlank()) storedAdminHash = nextHash
            val nextHint = safeString(fetched, "hint").trim()
            if (nextHint.isNotEmpty()) storedHint = nextHint
            cacheSecurity(storedAdminHash, storedHint)
          }
          ok = AdminFirebase.verifyAdminSecret(rawHint, storedAdminHash, storedHint, isHintOnly = true)
        }
        if (ok) {
          _ui.update {
            it.copy(
              authError = null,
              passwordError = null,
              hasWrongAttempt = false,
              isLoading = false,
              door = AdminDoor.ADMIN_PANEL,
            )
          }
          startLiveListeners()
        } else {
          markWrongHint()
        }
      } catch (e: CancellationException) {
        throw e
      } catch (t: Throwable) {
        setPasswordError(t.localizedMessage ?: "Could not verify hint. Please try again.")
      }
    }
  }

  fun lockBackToPasswordGate() {
    stopListeners()
    pendingForgotReset = false
    _ui.update {
      it.copy(
        passwordError = null,
        authError = null,
        hasWrongAttempt = false,
        statusMessage = null,
        door =
          if (it.isSecurityConfigured || it.cloudSetupKnown || hasCachedSecurityConfigured())
            AdminDoor.PASSWORD_GATE
          else AdminDoor.AUTH_GATE,
      )
    }
  }

  fun clearMessages() {
    _ui.update { it.copy(statusMessage = null, passwordError = null, authError = null) }
  }

  fun setAuthError(msg: String) {
    pendingUnlockInput = null
    pendingUnlockIsHint = false
    _ui.update {
      it.copy(
        isLoading = false,
        authError = msg,
        passwordError = null,
        hasWrongAttempt = false,
      )
    }
  }

  private fun setPasswordError(msg: String) {
    _ui.update { it.copy(passwordError = msg, isLoading = false) }
  }

  private fun markWrongAttempt() {
    _ui.update {
      it.copy(
        passwordError = ctx.getString(R.string.wrong_password),
        hasWrongAttempt = true,
        isLoading = false,
      )
    }
  }

  private fun markWrongHint() {
    _ui.update {
      it.copy(
        passwordError = ctx.getString(R.string.wrong_hint),
        hasWrongAttempt = true,
        isLoading = false,
      )
    }
  }

  private fun addSafeListener(register: () -> ListenerRegistration) {
    runCatching { listeners += register() }
  }

  private fun startLiveListeners() {
    stopListeners()
    hasPrunedOldAdEvents = false

    addSafeListener {
      db.collection("website_controls").document("global").addSnapshotListener { snap, err ->
        if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
        runCatching {
          _ui.update { s ->
            s.copy(
              website =
                s.website.copy(
                  websiteOn = safeBoolean(snap, "website_on", true),
                  downloadButtonOn = safeBoolean(snap, "download_button_on", true),
                  websiteAdsOn = safeBoolean(snap, "website_ads_on", true),
                  maintenanceMessage =
                    safeString(snap, "maintenance_message", "Website is under maintenance"),
                  existsInDb = true,
                )
            )
          }
        }
      }
    }

    addSafeListener {
      db.collection("website_events").addSnapshotListener { snap, err ->
        if (err != null) return@addSnapshotListener
        runCatching {
          rawWebsiteEvents = snap?.documents?.map { it.data.orEmpty() }.orEmpty()
          recomputeWebsiteStats()
        }
      }
    }

    addSafeListener {
      db.collection("adminControls").document("global").addSnapshotListener { snap, err ->
        if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
        runCatching {
          val d = snap.data.orEmpty()
          _ui.update { s ->
            s.copy(
              adControls =
                GameAdControlsState(
                  adsOn = d["ads_on"] as? Boolean ?: true,
                  bannerAdsOn = d["banner_ads_on"] as? Boolean ?: true,
                  interstitialAdsOn = d["interstitial_ads_on"] as? Boolean ?: true,
                  rewardedAdsOn = d["rewarded_ads_on"] as? Boolean ?: true,
                  admobEnabled = d["admob_enabled"] as? Boolean ?: true,
                  monetagEnabled = d["monetag_enabled"] as? Boolean ?: false,
                  adsterraEnabled = d["adsterra_enabled"] as? Boolean ?: false,
                  bannerAdUnitId = d["banner_ad_unit_id"] as? String ?: s.adControls.bannerAdUnitId,
                  interstitialAdUnitId =
                    d["interstitial_ad_unit_id"] as? String ?: s.adControls.interstitialAdUnitId,
                  rewardedAdUnitId =
                    d["rewarded_ad_unit_id"] as? String ?: s.adControls.rewardedAdUnitId,
                  monetagZoneId = d["monetag_zone_id"] as? String ?: "",
                  adsterraKey = d["adsterra_key"] as? String ?: "",
                  interstitialAfterLevel = (d["interstitial_after_level"] as? Number)?.toInt() ?: 3,
                  levelWinCoins = (d["level_win_coins"] as? Number)?.toInt() ?: 25,
                  dailyBonusCoins = (d["daily_bonus_coins"] as? Number)?.toInt() ?: 10,
                  doubleCoinMultiplier = (d["double_coin_multiplier"] as? Number)?.toInt() ?: 2,
                  specialOfferCoins = (d["special_offer_coins"] as? Number)?.toInt() ?: 100,
                  freeCoinsBonus = (d["free_coins_bonus"] as? Number)?.toInt() ?: 25,
                  tournamentPrizePool = (d["tournament_prize_pool"] as? Number)?.toInt() ?: 5000,
                  storeDiscountPercent = (d["store_discount_percent"] as? Number)?.toInt() ?: 0,
                  dailyBonusEnabled = d["daily_bonus_enabled"] as? Boolean ?: true,
                  storeEnabled = d["store_enabled"] as? Boolean ?: true,
                  leaderboardEnabled = d["leaderboard_enabled"] as? Boolean ?: true,
                  specialOfferEnabled = d["special_offer_enabled"] as? Boolean ?: true,
                  hintsEnabled = d["hints_enabled"] as? Boolean ?: true,
                  extraGlassEnabled = d["extra_glass_enabled"] as? Boolean ?: true,
                  skipLevelEnabled = d["skip_level_enabled"] as? Boolean ?: true,
                  maintenanceMode = d["maintenance_mode"] as? Boolean ?: false,
                  maintenanceMessage =
                    d["maintenance_message"] as? String ?: s.adControls.maintenanceMessage,
                  homeNoticeEnabled = d["home_notice_enabled"] as? Boolean ?: false,
                  homeNoticeBanner = d["home_notice_banner"] as? String ?: "",
                  testAdsEnabled = d["test_ads_enabled"] as? Boolean ?: false,
                  testAdsDeviceId = d["test_ads_device_id"] as? String ?: "",
                  newUpdateEnabled = d["new_update_enabled"] as? Boolean ?: false,
                  updateVersion = d["update_version"] as? String ?: "1.0.8",
                  updateMessage = d["update_message"] as? String ?: "",
                  updateLink = d["update_link"] as? String ?: "",
                  oneSignalAppId = d["onesignal_app_id"] as? String ?: "",
                  existsInDb = true,
                )
            )
          }
          recomputeAdReports()
        }
      }
    }

    addSafeListener {
      db.collection("players").addSnapshotListener { snap, err ->
        if (err != null) return@addSnapshotListener
        runCatching {
          rawPlayers = snap?.documents?.map { it.data.orEmpty() + ("_docId" to it.id) }.orEmpty()
          recomputePlayers()
          recomputeReferralStats()
        }
      }
    }

    addSafeListener {
      db.collection("ad_events").addSnapshotListener { snap, err ->
        if (err != null) return@addSnapshotListener
        runCatching {
          rawAdEvents = snap?.documents?.map { it.id to it.data.orEmpty() }.orEmpty()
          pruneExpiredAdEvents()
          recomputeAdReports()
        }
      }
    }

    addSafeListener {
      db.collection("screen_events").addSnapshotListener { snap, err ->
        if (err != null) return@addSnapshotListener
        runCatching {
          rawScreenEvents = snap?.documents?.map { it.data.orEmpty() }.orEmpty()
          recomputeMostViewed()
        }
      }
    }

    addSafeListener {
      db.collection("ad_earnings").document("summary").addSnapshotListener { snap, err ->
        if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
        runCatching {
          val d = snap.data.orEmpty()
          _ui.update { s ->
            s.copy(
              adEarnings =
                s.adEarnings.copy(
                  rewardedRevenueUsd = (d["rewardedRevenueUsd"] as? Number)?.toDouble() ?: 0.0,
                  interstitialRevenueUsd = (d["interstitialRevenueUsd"] as? Number)?.toDouble() ?: 0.0,
                  bannerRevenueUsd = (d["bannerRevenueUsd"] as? Number)?.toDouble() ?: 0.0,
                  admobRevenueUsd = (d["admobRevenueUsd"] as? Number)?.toDouble() ?: 0.0,
                  admobImpressions = (d["admobImpressions"] as? Number)?.toLong() ?: 0L,
                  monetagRevenueUsd = (d["monetagRevenueUsd"] as? Number)?.toDouble() ?: 0.0,
                  monetagImpressions = (d["monetagImpressions"] as? Number)?.toLong() ?: 0L,
                  adsterraRevenueUsd = (d["adsterraRevenueUsd"] as? Number)?.toDouble() ?: 0.0,
                  adsterraImpressions = (d["adsterraImpressions"] as? Number)?.toLong() ?: 0L,
                  usdToInrRate = (d["usdToInrRate"] as? Number)?.toDouble() ?: 85.0,
                  existsInDb = true,
                )
            )
          }
        }
      }
    }

    addSafeListener {
      db.collection("notifications").addSnapshotListener { snap, err ->
        if (err != null) return@addSnapshotListener
        runCatching {
          val rows =
            snap?.documents?.map { doc ->
              val d = doc.data.orEmpty()
              val expMs = (d["expiresAt"] as? Timestamp)?.toDate()?.time ?: 0L
              val createdMs = (d["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
              NotificationItemRow(
                id = doc.id,
                title = (d["title"] as? String).orEmpty(),
                message = (d["message"] as? String).orEmpty(),
                target = (d["target"] as? String).orEmpty().ifBlank { "all" },
                fcmStatus = (d["fcmStatus"] as? String).orEmpty().ifBlank { "queued" },
                fcmError = (d["fcmError"] as? String).orEmpty(),
                pushProvider = (d["pushProvider"] as? String).orEmpty(),
                pushStatus = (d["pushStatus"] as? String).orEmpty(),
                pushError = (d["pushError"] as? String).orEmpty(),
                expiresAtMs = expMs,
                createdAtMs = createdMs,
              )
            }?.sortedWith(compareByDescending<NotificationItemRow> { it.createdAtMs }.thenByDescending { it.expiresAtMs })
              .orEmpty()
          _ui.update { it.copy(notifications = rows) }
        }
      }
    }

    addSafeListener {
      db.collection("fcm_tokens").addSnapshotListener { snap, err ->
        if (err != null) return@addSnapshotListener
        runCatching {
          val activeDevices = snap?.documents?.count { (it.data?.get("enabled") as? Boolean) != false } ?: 0
          _ui.update { it.copy(fcmDeviceCount = activeDevices) }
        }
      }
    }

    addSafeListener {
      db.collection("website_country_counts").addSnapshotListener { snap, err ->
        if (err != null) return@addSnapshotListener
        runCatching {
          val rows =
            snap?.documents?.mapNotNull { doc ->
              val d = doc.data.orEmpty()
              val code = (d["countryCode"] as? String).orEmpty().trim().uppercase(Locale.ROOT)
              val name = (d["countryName"] as? String).orEmpty().trim()
              val count = (d["count"] as? Number)?.toInt() ?: 0
              if (!isRealCountryName(name) || code == "ZZ" || code.length != 2 || count <= 0) null
              else WebsiteCountryRow(code, name, count)
            }?.sortedWith(compareByDescending<WebsiteCountryRow> { it.count }.thenBy { it.countryName })
              .orEmpty()
          _ui.update {
            it.copy(
              websiteCountries = rows,
              totalWebsiteCountryVisitors = rows.sumOf { r -> r.count },
            )
          }
        }
      }
    }

    addSafeListener {
      db.collection("admin_private").document("level_override").addSnapshotListener { snap, err ->
        if (err != null) return@addSnapshotListener
        runCatching {
          if (snap != null && snap.exists()) {
            val sync = safeLong(snap, "syncId", 0L).toInt()
            val lvl = safeLong(snap, "targetLevel", 1L).toInt().coerceIn(1, 100)
            val active = safeBoolean(snap, "active", true)
            if (sync >= adminLevelSyncCounter) adminLevelSyncCounter = sync + 1
            _ui.update { it.copy(adminTargetLevel = lvl, adminLevelPinnedActive = active) }
          } else {
            _ui.update { it.copy(adminLevelPinnedActive = false) }
          }
        }
      }
    }

    addSafeListener {
      db.collection("admin_private").document("onesignal_config").addSnapshotListener { snap, err ->
        if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
        runCatching {
          _ui.update { s ->
            s.copy(
              oneSignal =
                OneSignalConfigState(
                  appId = safeString(snap, "appId").trim(),
                  restApiKey = safeString(snap, "restApiKey").trim(),
                  enabled = safeBoolean(snap, "enabled", false),
                  existsInDb = true,
                )
            )
          }
        }
      }
    }

    addSafeListener {
      db.collection("app_installs").addSnapshotListener { snap, err ->
        if (err != null) return@addSnapshotListener
        runCatching {
          rawAppInstalls = snap?.documents?.map { it.id to it.data.orEmpty() }.orEmpty()
          recomputeWebsiteStats()
        }
      }
    }

    addSafeListener {
      db.collection("referral_codes").addSnapshotListener { snap, err ->
        if (err != null) return@addSnapshotListener
        runCatching {
          val map = mutableMapOf<String, String>()
          snap?.documents?.forEach { doc ->
            val code = doc.id.trim().uppercase(Locale.US)
            val ownerName = safeString(doc, "ownerName").trim()
            if (code.isNotEmpty() && ownerName.isNotEmpty()) {
              map[code] = ownerName
            }
          }
          rawReferralCodes = map
          recomputeReferralStats()
        }
      }
    }

    addSafeListener {
      db.collection("referrals").addSnapshotListener { snap, err ->
        if (err != null) return@addSnapshotListener
        runCatching {
          rawReferrals = snap?.documents?.map { it.id to it.data.orEmpty() }.orEmpty()
          recomputeReferralStats()
        }
      }
    }
  }

  private fun stopListeners() {
    listeners.forEach { runCatching { it.remove() } }
    listeners.clear()
  }

  private fun recomputeWebsiteStats() {
    val tKey = normalizeDayKey(dayKeyFromCalendar(Calendar.getInstance()))
    val utcToday = AdminAnalyticsHelpers.utcDayKey(System.currentTimeMillis())
    var today = 0
    var total = 0
    var clicks = 0
    val clickDayKeys = mutableListOf<String>()
    val clickSources = mutableListOf<String>()
    for (ev in rawWebsiteEvents) {
      when (ev["eventType"] as? String) {
        "visit" -> {
          total++
          if (normalizeDayKey(ev["dayKey"] as? String) == tKey) today++
        }
        "download_click" -> {
          clicks++
          val rawDay = (ev["dayKey"] as? String).orEmpty()
          clickDayKeys.add(rawDay)
          clickSources.add((ev["source"] as? String).orEmpty())
        }
      }
    }
    val installRows =
      rawAppInstalls.map { (docId, d) ->
        AppInstallRow(
          deviceHash = (d["deviceHash"] as? String).orEmpty().ifBlank { docId },
          dayKey = (d["dayKey"] as? String).orEmpty(),
          source = AdminAnalyticsHelpers.normalizeSource(d["source"] as? String),
          appVersion = (d["appVersion"] as? String).orEmpty(),
          isDeveloperDevice = d["isDeveloperDevice"] as? Boolean ?: false,
          referralCode = (d["referralCode"] as? String).orEmpty(),
          userId = (d["userId"] as? String).orEmpty(),
          createdAtMs = (d["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L,
        )
      }
    val downloadsStats =
      AdminAnalyticsHelpers.aggregateDownloads(
        installs = installRows,
        websiteDownloadClickDayKeys = clickDayKeys,
        websiteDownloadClickSources = clickSources,
        todayIso = utcToday,
      )
    _ui.update { s ->
      s.copy(
        website = s.website.copy(visitorsToday = today, totalVisitors = total, downloadClicks = clicks),
        downloadsStats = downloadsStats,
      )
    }
  }

  private fun recomputeReferralStats() {
    val utcToday = AdminAnalyticsHelpers.utcDayKey(System.currentTimeMillis())
    val playerNamesByUid =
      rawPlayers.associate { d ->
        ((d["_docId"] as? String).orEmpty()) to ((d["playerName"] as? String).orEmpty().trim())
      }
    val referralRows =
      rawReferrals.map { (docId, d) ->
        val inviteeUid = (d["inviteeUid"] as? String).orEmpty().ifBlank { docId }
        val inviterUid = (d["inviterUid"] as? String).orEmpty()
        val code = (d["referralCode"] as? String).orEmpty().trim().uppercase(Locale.US)
        val joinedMs = (d["joinedAt"] as? Timestamp)?.toDate()?.time ?: 0L
        val resolvedInviterName =
          (d["inviterName"] as? String)?.trim().orEmpty()
            .ifBlank { rawReferralCodes[code].orEmpty() }
            .ifBlank { playerNamesByUid[inviterUid].orEmpty() }
            .ifBlank { "Player ${inviterUid.take(6)}" }
        val resolvedInviteeName =
          (d["inviteeName"] as? String)?.trim().orEmpty()
            .ifBlank { playerNamesByUid[inviteeUid].orEmpty() }
            .ifBlank { "Player ${inviteeUid.take(6)}" }
        ReferralAdminRow(
          inviteeUid = inviteeUid,
          inviteeName = resolvedInviteeName,
          inviteeEmail = (d["inviteeEmail"] as? String).orEmpty().trim(),
          inviterUid = inviterUid,
          inviterName = resolvedInviterName,
          inviterEmail = (d["inviterEmail"] as? String).orEmpty().trim(),
          referralCode = code,
          dayKey = (d["dayKey"] as? String).orEmpty().ifBlank {
            if (joinedMs > 0L) AdminAnalyticsHelpers.utcDayKey(joinedMs) else ""
          },
          joinedAtMs = joinedMs,
          status = (d["status"] as? String).orEmpty().ifBlank { "joined" },
          level5Completed = d["level5Completed"] as? Boolean ?: false,
          rewardClaimed = d["rewardClaimed"] as? Boolean ?: false,
        )
      }
    val stats = AdminAnalyticsHelpers.aggregateReferrals(referralRows, utcToday)
    _ui.update { it.copy(referralStats = stats) }
  }

  private fun recomputePlayers() {
    val now = System.currentTimeMillis()
    val tKey = normalizeDayKey(dayKeyFromCalendar(Calendar.getInstance()))
    val rows =
      rawPlayers.map { d ->
        val onlineFlag = d["online"] as? Boolean ?: false
        val seenMs =
          ((d["lastActive"] as? Timestamp)?.toDate()?.time)
            ?: ((d["lastSeenAt"] as? Timestamp)?.toDate()?.time)
            ?: 0L
        val isOnline =
          if (!onlineFlag) false else seenMs == 0L || seenMs >= now - 10 * 60 * 1000L
        PlayerRow(
          uid = (d["_docId"] as? String).orEmpty(),
          playerName = (d["playerName"] as? String) ?: "Player",
          level = (d["level"] as? Number)?.toInt() ?: 1,
          unlockedLevel = (d["unlockedLevel"] as? Number)?.toInt() ?: 1,
          coins = (d["coins"] as? Number)?.toLong() ?: 0L,
          online = isOnline,
          countryName = (d["countryName"] as? String)?.trim().orEmpty(),
          city = (d["city"] as? String)?.ifBlank { "Unknown" } ?: "Unknown",
          region = (d["timeZoneRegion"] as? String)?.ifBlank { "" } ?: "",
          banned = d["banned"] as? Boolean ?: false,
          adminCoinSyncId = (d["adminCoinSyncId"] as? Number)?.toLong() ?: 0L,
        )
      }.sortedByDescending { it.coins }

    val activeToday =
      rawPlayers.count { d -> normalizeDayKey(d["activeDayKey"] as? String) == tKey }
    val totalCoins = rows.sumOf { it.coins }

    val myUid = auth.currentUser?.uid.orEmpty()
    val adminDoc = rows.find { it.uid == myUid } ?: rows.maxByOrNull { it.level }

    // Real countries ONLY — exclude Unknown, Global, ZZ, blank entries
    val byCountry =
      rows.filter { isRealCountryName(it.countryName) }
        .groupBy { it.countryName }
        .map { (country, list) ->
          val cityMap =
            list.groupBy { p ->
              listOf(p.region, p.city).filter { isRealCountryName(it) }
                .joinToString(" > ")
                .ifBlank { p.city }
            }.filter { isRealCountryName(it.key) }
              .map { it.key to it.value.size }
              .sortedByDescending { it.second }
          CountryBreakdown(country, list.size, cityMap)
        }.sortedWith(compareByDescending<CountryBreakdown> { it.count }.thenBy { it.countryName })

    val locations =
      rows.filter { isRealCountryName(it.countryName) }
        .groupBy { p ->
          listOf(p.city, p.countryName).filter { isRealCountryName(it) }.joinToString(", ")
        }.filter { it.key.isNotBlank() }
        .map { it.key to it.value.size }
        .sortedByDescending { it.second }

    _ui.update {
      it.copy(
        players = rows,
        totalUsers = rows.size,
        usersOnlineNow = rows.count { p -> p.online },
        todayActiveUsers = activeToday,
        totalCoinsAllUsers = totalCoins,
        adminCurrentLevel = adminDoc?.level ?: 1,
        adminUnlockedLevel = adminDoc?.unlockedLevel ?: 1,
        countries = byCountry,
        totalCountryDownloads = byCountry.sumOf { c -> c.count },
        downloadLocations = locations,
      )
    }
  }

  private fun isRealCountryName(raw: String): Boolean {
    val clean = raw.trim()
    if (clean.length < 2) return false
    val lower = clean.lowercase(Locale.ROOT)
    return lower != "unknown" && lower != "global" && lower != "zz" && lower != "n/a" && lower != "none"
  }

  private fun last7DayKeys(): List<Pair<String, String>> {
    val sdf = SimpleDateFormat("MMM d", Locale.US)
    val result = mutableListOf<Pair<String, String>>()
    for (offset in 6 downTo 0) {
      val cal = Calendar.getInstance()
      cal.add(Calendar.DAY_OF_YEAR, -offset)
      val key = normalizeDayKey(dayKeyFromCalendar(cal))
      val label = if (offset == 0) "Today" else sdf.format(cal.time)
      result += key to label
    }
    return result
  }

  private fun pruneExpiredAdEvents() {
    if (hasPrunedOldAdEvents || rawAdEvents.isEmpty()) return
    hasPrunedOldAdEvents = true
    val validKeys = last7DayKeys().map { it.first }.toSet()
    val expired =
      rawAdEvents.filter { (_, data) ->
        val k = normalizeDayKey(data["dayKey"] as? String)
        k.isNotEmpty() && k !in validKeys
      }
    if (expired.isEmpty()) return
    viewModelScope.launch {
      expired.take(40).forEach { (id, _) ->
        runCatching { db.collection("ad_events").document(id).delete().await() }
      }
    }
  }

  private fun recomputeAdReports() {
    val days = last7DayKeys()
    val validKeys = days.map { it.first }.toSet()
    val todayKey = days.lastOrNull()?.first.orEmpty()
    val byDay = mutableMapOf<String, IntArray>() // req, load, fail, watched
    days.forEach { byDay[it.first] = IntArray(4) }

    var bReq = 0; var bLoad = 0; var bFail = 0; var bWatch = 0
    var iReq = 0; var iLoad = 0; var iFail = 0; var iWatch = 0
    var rReq = 0; var rLoad = 0; var rFail = 0; var rWatch = 0

    for ((_, data) in rawAdEvents) {
      // Strictly exclude ALL test ad events from real earnings/ad report counters
      if (data["isTestAd"] == true) continue
      val k = normalizeDayKey(data["dayKey"] as? String)
      val type = data["adType"] as? String ?: continue
      val status = data["status"] as? String ?: continue
      if (k in validKeys) {
        val arr = byDay[k] ?: continue
        when (status) {
          "request" -> arr[0]++
          "loaded" -> arr[1]++
          "failed" -> arr[2]++
          "watched" -> arr[3]++
        }
      }
      // Live format counters reset fresh every day (Today ONLY)
      if (k == todayKey) {
        when (type) {
          "banner" -> when (status) {
            "request" -> bReq++; "loaded" -> bLoad++; "failed" -> bFail++; "watched" -> bWatch++
          }
          "interstitial" -> when (status) {
            "request" -> iReq++; "loaded" -> iLoad++; "failed" -> iFail++; "watched" -> iWatch++
          }
          "rewarded" -> when (status) {
            "request" -> rReq++; "loaded" -> rLoad++; "failed" -> rFail++; "watched" -> rWatch++
          }
        }
      }
    }

    val totalReq = bReq + iReq + rReq
    val totalFail = bFail + iFail + rFail
    val ctrl = _ui.value.adControls
    val badge =
      when {
        !ctrl.adsOn -> "ADS OFF"
        totalReq >= 5 && totalFail.toDouble() / totalReq >= 0.7 -> "LIMIT"
        totalReq >= 5 && totalFail.toDouble() / totalReq >= 0.35 -> "AD PROBLEM"
        else -> "RUN ADS"
      }

    val weekly =
      days.map { (k, label) ->
        val a = byDay[k] ?: IntArray(4)
        DailyAdReportRow(k, label, a[0], a[1], a[2], a[3])
      }

    _ui.update {
      it.copy(
        adStatusBadge = badge,
        bannerStats = AdFormatStats(bReq, bLoad, bFail, bWatch),
        interstitialStats = AdFormatStats(iReq, iLoad, iFail, iWatch),
        rewardedStats = AdFormatStats(rReq, rLoad, rFail, rWatch),
        weeklyAdReport = weekly,
      )
    }
    recomputeMostViewed()
  }

  private fun recomputeMostViewed() {
    val realAdEvents = rawAdEvents.filter { it.second["isTestAd"] != true }
    val adCounts =
      mapOf(
        "Rewarded Ad" to realAdEvents.count { it.second["adType"] == "rewarded" && it.second["status"] == "watched" },
        "Interstitial Ad" to realAdEvents.count { it.second["adType"] == "interstitial" && it.second["status"] == "watched" },
        "Banner Ad" to realAdEvents.count { it.second["adType"] == "banner" && it.second["status"] == "watched" },
      ).entries.sortedByDescending { it.value }
        .mapIndexed { idx, e ->
          MostViewedItem(e.key, e.value, if (idx == 0 && e.value > 0) "MOST WATCHED" else null)
        }

    val screenCounts =
      rawScreenEvents.groupBy { (it["screenName"] as? String).orEmpty().ifBlank { "home" } }
        .map { (k, list) -> prettyScreenName(k) to list.size }
        .sortedByDescending { it.second }
        .mapIndexed { idx, p ->
          MostViewedItem(p.first, p.second, if (idx == 0 && p.second > 0) "TOP" else null)
        }

    _ui.update { it.copy(mostWatchedAds = adCounts, mostViewedScreens = screenCounts) }
  }

  fun saveWebsiteControls(next: WebsiteControlsState) {
    viewModelScope.launch {
      try {
        val payload =
          mapOf(
            "website_on" to next.websiteOn,
            "download_button_on" to next.downloadButtonOn,
            "website_ads_on" to next.websiteAdsOn,
            "maintenance_message" to next.maintenanceMessage.trim().ifBlank { "Website is under maintenance" }.take(240),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        val ref = db.collection("website_controls").document("global")
        if (_ui.value.website.existsInDb) ref.update(payload).await()
        else ref.set(payload).await()
        _ui.update { it.copy(statusMessage = "Website settings saved live!") }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "Website save failed: ${e.localizedMessage}") }
      }
    }
  }

  fun saveAdControls(next: GameAdControlsState) {
    viewModelScope.launch {
      try {
        val payload =
          mapOf(
            "ads_on" to next.adsOn,
            "banner_ads_on" to next.bannerAdsOn,
            "interstitial_ads_on" to next.interstitialAdsOn,
            "rewarded_ads_on" to next.rewardedAdsOn,
            "admob_enabled" to next.admobEnabled,
            "monetag_enabled" to next.monetagEnabled,
            "adsterra_enabled" to next.adsterraEnabled,
            "banner_ad_unit_id" to next.bannerAdUnitId.take(120),
            "interstitial_ad_unit_id" to next.interstitialAdUnitId.take(120),
            "rewarded_ad_unit_id" to next.rewardedAdUnitId.take(120),
            "monetag_zone_id" to next.monetagZoneId.take(120),
            "adsterra_key" to next.adsterraKey.take(120),
            "interstitial_after_level" to next.interstitialAfterLevel.coerceIn(1, 20),
            "level_win_coins" to next.levelWinCoins.coerceIn(1, 5000),
            "daily_bonus_coins" to next.dailyBonusCoins.coerceIn(1, 5000),
            "double_coin_multiplier" to next.doubleCoinMultiplier.coerceIn(1, 10),
            "special_offer_coins" to next.specialOfferCoins.coerceIn(1, 5000),
            "free_coins_bonus" to next.freeCoinsBonus.coerceIn(1, 2000),
            "tournament_prize_pool" to next.tournamentPrizePool.coerceIn(100, 1000000),
            "store_discount_percent" to next.storeDiscountPercent.coerceIn(0, 90),
            "daily_bonus_enabled" to next.dailyBonusEnabled,
            "store_enabled" to next.storeEnabled,
            "leaderboard_enabled" to next.leaderboardEnabled,
            "special_offer_enabled" to next.specialOfferEnabled,
            "hints_enabled" to next.hintsEnabled,
            "extra_glass_enabled" to next.extraGlassEnabled,
            "skip_level_enabled" to next.skipLevelEnabled,
            "maintenance_mode" to next.maintenanceMode,
            "maintenance_message" to next.maintenanceMessage.take(240),
            "home_notice_enabled" to next.homeNoticeEnabled,
            "home_notice_banner" to next.homeNoticeBanner.take(200),
            "test_ads_enabled" to next.testAdsEnabled,
            "test_ads_device_id" to next.testAdsDeviceId.trim().take(120),
            "new_update_enabled" to next.newUpdateEnabled,
            "update_version" to next.updateVersion.trim().take(40),
            "update_message" to next.updateMessage.trim().take(400),
            "update_link" to next.updateLink.trim().take(500),
            "onesignal_app_id" to next.oneSignalAppId.trim().take(80),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        val ref = db.collection("adminControls").document("global")
        if (_ui.value.adControls.existsInDb) ref.update(payload).await()
        else ref.set(payload).await()
        _ui.update { it.copy(statusMessage = "Ad & Update controls saved live!") }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "Ad save failed: ${e.localizedMessage}") }
      }
    }
  }

  private fun isValidUuid(raw: String): Boolean =
    Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
      .matches(raw.trim())

  fun saveOneSignalConfig(appId: String, restApiKey: String, enabled: Boolean) {
    val cleanAppId = appId.trim().take(80)
    val cleanKey = restApiKey.trim().take(240)
    if (cleanAppId.isNotEmpty() && !isValidUuid(cleanAppId)) {
      _ui.update { it.copy(statusMessage = "OneSignal App ID must be a valid UUID (e.g. xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx).") }
      return
    }
    if (enabled && (cleanAppId.isEmpty() || cleanKey.isEmpty())) {
      _ui.update { it.copy(statusMessage = "Enter both OneSignal App ID and REST API Key before enabling.") }
      return
    }
    viewModelScope.launch {
      try {
        val privPayload =
          mapOf(
            "appId" to cleanAppId,
            "restApiKey" to cleanKey,
            "enabled" to enabled,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        db.collection("admin_private").document("onesignal_config").set(privPayload).await()

        val pubAppId = if (enabled) cleanAppId else ""
        val ctrlRef = db.collection("adminControls").document("global")
        if (_ui.value.adControls.existsInDb) {
          ctrlRef.update(
            mapOf(
              "onesignal_app_id" to pubAppId,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        } else {
          val cur = _ui.value.adControls.copy(oneSignalAppId = pubAppId)
          ctrlRef.set(
            mapOf(
              "ads_on" to cur.adsOn,
              "banner_ads_on" to cur.bannerAdsOn,
              "interstitial_ads_on" to cur.interstitialAdsOn,
              "rewarded_ads_on" to cur.rewardedAdsOn,
              "admob_enabled" to cur.admobEnabled,
              "monetag_enabled" to cur.monetagEnabled,
              "adsterra_enabled" to cur.adsterraEnabled,
              "banner_ad_unit_id" to cur.bannerAdUnitId.take(120),
              "interstitial_ad_unit_id" to cur.interstitialAdUnitId.take(120),
              "rewarded_ad_unit_id" to cur.rewardedAdUnitId.take(120),
              "monetag_zone_id" to cur.monetagZoneId.take(120),
              "adsterra_key" to cur.adsterraKey.take(120),
              "interstitial_after_level" to cur.interstitialAfterLevel.coerceIn(1, 20),
              "level_win_coins" to cur.levelWinCoins.coerceIn(1, 5000),
              "daily_bonus_coins" to cur.dailyBonusCoins.coerceIn(1, 5000),
              "double_coin_multiplier" to cur.doubleCoinMultiplier.coerceIn(1, 10),
              "special_offer_coins" to cur.specialOfferCoins.coerceIn(1, 5000),
              "free_coins_bonus" to cur.freeCoinsBonus.coerceIn(1, 2000),
              "tournament_prize_pool" to cur.tournamentPrizePool.coerceIn(100, 1000000),
              "store_discount_percent" to cur.storeDiscountPercent.coerceIn(0, 90),
              "daily_bonus_enabled" to cur.dailyBonusEnabled,
              "store_enabled" to cur.storeEnabled,
              "leaderboard_enabled" to cur.leaderboardEnabled,
              "special_offer_enabled" to cur.specialOfferEnabled,
              "hints_enabled" to cur.hintsEnabled,
              "extra_glass_enabled" to cur.extraGlassEnabled,
              "skip_level_enabled" to cur.skipLevelEnabled,
              "maintenance_mode" to cur.maintenanceMode,
              "maintenance_message" to cur.maintenanceMessage.take(240),
              "home_notice_enabled" to cur.homeNoticeEnabled,
              "home_notice_banner" to cur.homeNoticeBanner.take(200),
              "test_ads_enabled" to cur.testAdsEnabled,
              "test_ads_device_id" to cur.testAdsDeviceId.trim().take(120),
              "new_update_enabled" to cur.newUpdateEnabled,
              "update_version" to cur.updateVersion.trim().take(40),
              "update_message" to cur.updateMessage.trim().take(400),
              "update_link" to cur.updateLink.trim().take(500),
              "onesignal_app_id" to pubAppId,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
        _ui.update {
          it.copy(
            oneSignal = OneSignalConfigState(cleanAppId, cleanKey, enabled, true),
            adControls = it.adControls.copy(oneSignalAppId = pubAppId),
            statusMessage =
              if (enabled) "OneSignal free push saved & activated!"
              else "OneSignal push config saved (currently disabled).",
          )
        }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "OneSignal save failed: ${e.localizedMessage}") }
      }
    }
  }

  fun publishNewUpdate(enabled: Boolean, version: String, message: String, link: String) {
    val cleanLink = link.trim()
    if (cleanLink.isNotEmpty() && !cleanLink.startsWith("https://", ignoreCase = true)) {
      _ui.update { it.copy(statusMessage = "Update Link must start with https://") }
      return
    }
    val cleanVer = version.trim().take(40)
    val cleanMsg = message.trim().take(400)
    val nextCtrl =
      _ui.value.adControls.copy(
        newUpdateEnabled = enabled,
        updateVersion = cleanVer,
        updateMessage = cleanMsg,
        updateLink = cleanLink,
      )
    viewModelScope.launch {
      try {
        val payload =
          mapOf(
            "ads_on" to nextCtrl.adsOn,
            "banner_ads_on" to nextCtrl.bannerAdsOn,
            "interstitial_ads_on" to nextCtrl.interstitialAdsOn,
            "rewarded_ads_on" to nextCtrl.rewardedAdsOn,
            "admob_enabled" to nextCtrl.admobEnabled,
            "monetag_enabled" to nextCtrl.monetagEnabled,
            "adsterra_enabled" to nextCtrl.adsterraEnabled,
            "banner_ad_unit_id" to nextCtrl.bannerAdUnitId.take(120),
            "interstitial_ad_unit_id" to nextCtrl.interstitialAdUnitId.take(120),
            "rewarded_ad_unit_id" to nextCtrl.rewardedAdUnitId.take(120),
            "monetag_zone_id" to nextCtrl.monetagZoneId.take(120),
            "adsterra_key" to nextCtrl.adsterraKey.take(120),
            "interstitial_after_level" to nextCtrl.interstitialAfterLevel.coerceIn(1, 20),
            "level_win_coins" to nextCtrl.levelWinCoins.coerceIn(1, 5000),
            "daily_bonus_coins" to nextCtrl.dailyBonusCoins.coerceIn(1, 5000),
            "double_coin_multiplier" to nextCtrl.doubleCoinMultiplier.coerceIn(1, 10),
            "special_offer_coins" to nextCtrl.specialOfferCoins.coerceIn(1, 5000),
            "free_coins_bonus" to nextCtrl.freeCoinsBonus.coerceIn(1, 2000),
            "tournament_prize_pool" to nextCtrl.tournamentPrizePool.coerceIn(100, 1000000),
            "store_discount_percent" to nextCtrl.storeDiscountPercent.coerceIn(0, 90),
            "daily_bonus_enabled" to nextCtrl.dailyBonusEnabled,
            "store_enabled" to nextCtrl.storeEnabled,
            "leaderboard_enabled" to nextCtrl.leaderboardEnabled,
            "special_offer_enabled" to nextCtrl.specialOfferEnabled,
            "hints_enabled" to nextCtrl.hintsEnabled,
            "extra_glass_enabled" to nextCtrl.extraGlassEnabled,
            "skip_level_enabled" to nextCtrl.skipLevelEnabled,
            "maintenance_mode" to nextCtrl.maintenanceMode,
            "maintenance_message" to nextCtrl.maintenanceMessage.take(240),
            "home_notice_enabled" to nextCtrl.homeNoticeEnabled,
            "home_notice_banner" to nextCtrl.homeNoticeBanner.take(200),
            "test_ads_enabled" to nextCtrl.testAdsEnabled,
            "test_ads_device_id" to nextCtrl.testAdsDeviceId.trim().take(120),
            "new_update_enabled" to enabled,
            "update_version" to cleanVer,
            "update_message" to cleanMsg,
            "update_link" to cleanLink,
            "onesignal_app_id" to nextCtrl.oneSignalAppId.trim().take(80),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        val ref = db.collection("adminControls").document("global")
        if (_ui.value.adControls.existsInDb) ref.update(payload).await()
        else ref.set(payload).await()
        if (enabled) {
          val notifTitle =
            if (cleanVer.isNotEmpty()) "New Update Available (v${cleanVer.removePrefix("v").removePrefix("V")})"
            else "New Update Available"
          val notifMsg = cleanMsg.ifBlank { "A new version of LumiSort is ready to download!" }.take(240)
          val (pushStatus, pushError) = sendNotificationInternal(notifTitle, notifMsg, "all", 72)
          val summary =
            when (pushStatus) {
              "sent" -> "Update published & OneSignal push sent to closed/background phones!"
              "not_configured" -> "Update saved! In-app alert is live. Add OneSignal keys to enable closed-app push."
              else -> "Update saved, but OneSignal push failed: $pushError"
            }
          _ui.update { it.copy(statusMessage = summary) }
        } else {
          _ui.update { it.copy(statusMessage = "New Update Popup turned OFF and hidden.") }
        }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "Update publish failed: ${e.localizedMessage}") }
      }
    }
  }

  private fun buildOneSignalAuthHeader(rawKey: String): String {
    val clean = rawKey.trim()
    if (clean.startsWith("Key ", ignoreCase = true) || clean.startsWith("Basic ", ignoreCase = true)) {
      return clean
    }
    return if (clean.startsWith("os_v2_", ignoreCase = true)) "Key $clean" else "Basic $clean"
  }

  private suspend fun sendOneSignalPush(
    appId: String,
    restApiKey: String,
    notifId: String,
    title: String,
    message: String,
    expiryHours: Int = 24,
  ): Triple<String, String, String> {
    if (!isValidUuid(appId) || restApiKey.isBlank()) {
      return Triple("none", "not_configured", "OneSignal App ID or REST API Key not configured.")
    }
    val ttlSeconds =
      if (expiryHours > 0) (expiryHours.toLong() * 3600L).coerceIn(60L, 2_419_200L)
      else 86_400L
    return withContext(Dispatchers.IO) {
      var conn: HttpURLConnection? = null
      try {
        val bodyObj =
          JSONObject()
            .put("app_id", appId.trim())
            .put("target_channel", "push")
            .put("included_segments", JSONArray().put("Subscribed Users"))
            .put("headings", JSONObject().put("en", title))
            .put("contents", JSONObject().put("en", message))
            .put("priority", 10)
            .put("android_visibility", 1)
            .put("ttl", ttlSeconds)
            .put("existing_android_channel_id", "lumisort_push_channel")
            .put("data", JSONObject().put("notifId", notifId).put("action", "notify"))
        val bytes = bodyObj.toString().toByteArray(Charsets.UTF_8)

        conn = (URL("https://api.onesignal.com/notifications").openConnection() as HttpURLConnection).apply {
          requestMethod = "POST"
          connectTimeout = 10_000
          readTimeout = 12_000
          doOutput = true
          setRequestProperty("Content-Type", "application/json; charset=utf-8")
          setRequestProperty("Accept", "application/json")
          setRequestProperty("Authorization", buildOneSignalAuthHeader(restApiKey))
        }
        conn.outputStream.use { it.write(bytes) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val respText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

        if (code in 200..299) {
          val json = runCatching { JSONObject(respText) }.getOrNull()
          val pushId = json?.optString("id").orEmpty()
          val errors = json?.opt("errors")
          val recipients = if (json != null && json.has("recipients") && !json.isNull("recipients")) json.optInt("recipients", 0) else -1
          when {
            pushId.isBlank() && errors != null ->
              Triple("onesignal", "failed", "Recipients: ${if (recipients >= 0) recipients else 0} • $errors".take(240))
            recipients == 0 ->
              Triple(
                "onesignal",
                "failed",
                "Recipients: 0 • ${errors?.toString() ?: "0 subscribed users matched segment 'Subscribed Users'."}".take(240),
              )
            pushId.isBlank() ->
              Triple(
                "onesignal",
                "failed",
                "OneSignal returned no notification id (recipients: ${if (recipients >= 0) recipients else "unknown"}).",
              )
            else ->
              Triple(
                "onesignal",
                "sent",
                if (recipients >= 0) "Recipients: $recipients (Subscribed Users)" else "Accepted by OneSignal (recipients pending)",
              )
          }
        } else {
          Triple("onesignal", "failed", "HTTP $code: ${respText.take(180)}")
        }
      } catch (e: Exception) {
        Triple("onesignal", "failed", (e.message ?: "Network error").take(240))
      } finally {
        runCatching { conn?.disconnect() }
      }
    }
  }

  private suspend fun sendNotificationInternal(
    title: String,
    message: String,
    target: String,
    expiryHours: Int,
  ): Pair<String, String> {
    val cleanTitle = title.trim().take(80)
    val cleanMsg = message.trim().take(240)
    if (cleanTitle.isEmpty() || cleanMsg.isEmpty()) return "failed" to "Empty title or message."

    var osCfg = _ui.value.oneSignal
    if (!osCfg.existsInDb) {
      runCatching {
        val snap = db.collection("admin_private").document("onesignal_config").get(Source.SERVER).await()
        if (snap.exists()) {
          osCfg =
            OneSignalConfigState(
              appId = snap.getString("appId").orEmpty().trim(),
              restApiKey = snap.getString("restApiKey").orEmpty().trim(),
              enabled = snap.getBoolean("enabled") ?: false,
              existsInDb = true,
            )
          _ui.update { it.copy(oneSignal = osCfg) }
        }
      }
    }

    val payload =
      mutableMapOf<String, Any>(
        "title" to cleanTitle,
        "message" to cleanMsg,
        "target" to target.trim().ifBlank { "all" }.take(40),
        "active" to true,
        "autoSent" to false,
        "fcmStatus" to "queued",
        "pushProvider" to if (osCfg.enabled) "onesignal" else "none",
        "pushStatus" to if (osCfg.enabled) "queued" else "not_configured",
        "pushError" to "",
        "createdAt" to FieldValue.serverTimestamp(),
      )
    if (expiryHours > 0) {
      payload["expiresAt"] = Timestamp(Date(System.currentTimeMillis() + expiryHours * 3600_000L))
    }
    val docRef = db.collection("notifications").add(payload).await()
    db.collection("app_broadcasts").document("latest")
      .set(
        mapOf(
          "notifId" to docRef.id,
          "title" to cleanTitle,
          "message" to cleanMsg,
          "active" to true,
          "sentAt" to FieldValue.serverTimestamp(),
        )
      )
      .await()

    val (provider, status, error) =
      if (osCfg.enabled) {
        sendOneSignalPush(osCfg.appId, osCfg.restApiKey, docRef.id, cleanTitle, cleanMsg, expiryHours)
      } else {
        Triple("none", "not_configured", "Configure OneSignal below for closed-app push.")
      }

    runCatching {
      docRef.update(
        mapOf(
          "pushProvider" to provider,
          "pushStatus" to status,
          "pushError" to error.take(240),
        )
      ).await()
    }
    return status to error
  }

  fun sendPushNotification(title: String, message: String, target: String, expiryHours: Int) {
    if (title.isBlank() || message.isBlank()) {
      _ui.update { it.copy(statusMessage = "Enter notification title and message.") }
      return
    }
    viewModelScope.launch {
      try {
        val (status, error) = sendNotificationInternal(title, message, target, expiryHours)
        val msg =
          when (status) {
            "sent" -> "Notification sent via OneSignal (reaches closed/background phones)!"
            "not_configured" -> "Saved for in-app banner & active phones. Set up OneSignal below for closed-app push."
            else -> "Saved in Firestore, but OneSignal push failed: $error"
          }
        _ui.update { it.copy(statusMessage = msg) }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "Send failed: ${e.localizedMessage}") }
      }
    }
  }

  fun deleteNotification(notifId: String) {
    viewModelScope.launch {
      try {
        db.collection("notifications").document(notifId).delete().await()
        val latestRef = db.collection("app_broadcasts").document("latest")
        val latestSnap = latestRef.get().await()
        if (latestSnap.exists() && latestSnap.getString("notifId") == notifId) {
          latestRef.delete().await()
        }
        _ui.update { it.copy(statusMessage = "Notification deleted!") }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "Delete failed: ${e.localizedMessage}") }
      }
    }
  }

  fun setAdminTargetLevel(targetLevel: Int) {
    val cleanLevel = targetLevel.coerceIn(1, 100)
    viewModelScope.launch {
      try {
        val ref = db.collection("admin_private").document("level_override")
        val snap = ref.get().await()
        val prevSync = if (snap.exists()) safeLong(snap, "syncId", 0L).toInt() else adminLevelSyncCounter - 1
        adminLevelSyncCounter = prevSync + 1
        ref.set(
          mapOf(
            "targetLevel" to cleanLevel,
            "syncId" to adminLevelSyncCounter,
            "active" to true,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
        _ui.update {
          it.copy(
            adminTargetLevel = cleanLevel,
            adminLevelPinnedActive = true,
            statusMessage = "Level $cleanLevel sent to your game only! It stays until you tap Cancel / Remove.",
          )
        }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "Level update failed: ${e.localizedMessage}") }
      }
    }
  }

  fun removeAdminTargetLevel() {
    viewModelScope.launch {
      try {
        val ref = db.collection("admin_private").document("level_override")
        val snap = ref.get().await()
        val prevSync = if (snap.exists()) safeLong(snap, "syncId", 0L).toInt() else adminLevelSyncCounter - 1
        val curLvl = if (snap.exists()) safeLong(snap, "targetLevel", 1L).toInt().coerceIn(1, 100) else _ui.value.adminTargetLevel
        adminLevelSyncCounter = prevSync + 1
        ref.set(
          mapOf(
            "targetLevel" to curLvl,
            "syncId" to adminLevelSyncCounter,
            "active" to false,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
        _ui.update {
          it.copy(
            adminLevelPinnedActive = false,
            statusMessage = "Pinned level removed from your game.",
          )
        }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "Remove failed: ${e.localizedMessage}") }
      }
    }
  }

  fun updatePlayerCoins(player: PlayerRow, nextCoins: Long) {
    val clean = nextCoins.coerceIn(0L, 10_000_000L)
    val nextSyncId = (player.adminCoinSyncId + 1L).coerceIn(1L, 10_000_000L)
    viewModelScope.launch {
      try {
        db.collection("players").document(player.uid)
          .update(mapOf("coins" to clean, "adminCoinBalance" to clean, "adminCoinSyncId" to nextSyncId))
          .await()
        _ui.update { it.copy(statusMessage = "${player.playerName} coins set to $clean") }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "Coin update failed: ${e.localizedMessage}") }
      }
    }
  }

  fun togglePlayerBan(player: PlayerRow) {
    val banNext = !player.banned
    viewModelScope.launch {
      try {
        db.collection("players").document(player.uid)
          .update(
            mapOf(
              "banned" to banNext,
              "banReason" to if (banNext) "Suspended by Admin" else "",
            )
          )
          .await()
        _ui.update {
          it.copy(statusMessage = if (banNext) "${player.playerName} banned" else "${player.playerName} unbanned")
        }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "Action failed: ${e.localizedMessage}") }
      }
    }
  }

  fun convertEarningsToInr() {
    val totalUsd = _ui.value.adEarnings.totalUsd
    var rate = _ui.value.adEarnings.usdToInrRate.coerceIn(1.0, 1000.0)
    viewModelScope.launch {
      var label = "fallback rate"
      withContext(Dispatchers.IO) {
        runCatching {
          val conn = URL("https://open.er-api.com/v6/latest/USD").openConnection() as HttpURLConnection
          conn.connectTimeout = 5000
          conn.readTimeout = 5000
          if (conn.responseCode == 200) {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val live = JSONObject(body).optJSONObject("rates")?.optDouble("INR") ?: Double.NaN
            if (live.isFinite() && live in 1.0..1000.0) {
              rate = live
              label = "live rate"
            }
          }
          conn.disconnect()
        }
      }
      val inr = totalUsd * rate
      _ui.update { s ->
        s.copy(
          adEarnings =
            s.adEarnings.copy(
              usdToInrRate = rate,
              convertedInrText =
                "Total \$${String.format(Locale.US, "%.2f", totalUsd)} = ₹${String.format(Locale.US, "%.2f", inr)} ($label)",
            )
        )
      }
    }
  }

  fun saveEarnings(rewarded: Double, interstitial: Double, banner: Double, rate: Double) {
    viewModelScope.launch {
      try {
        val e = _ui.value.adEarnings
        val payload =
          mapOf(
            "rewardedRevenueUsd" to rewarded.coerceIn(0.0, 10_000_000.0),
            "interstitialRevenueUsd" to interstitial.coerceIn(0.0, 10_000_000.0),
            "bannerRevenueUsd" to banner.coerceIn(0.0, 10_000_000.0),
            "admobRevenueUsd" to e.admobRevenueUsd,
            "admobImpressions" to e.admobImpressions,
            "monetagRevenueUsd" to e.monetagRevenueUsd,
            "monetagImpressions" to e.monetagImpressions,
            "adsterraRevenueUsd" to e.adsterraRevenueUsd,
            "adsterraImpressions" to e.adsterraImpressions,
            "usdToInrRate" to rate.coerceIn(1.0, 1000.0),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        val ref = db.collection("ad_earnings").document("summary")
        if (e.existsInDb) ref.update(payload).await() else ref.set(payload).await()
        _ui.update { it.copy(statusMessage = "Earnings saved!") }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "Save failed: ${e.localizedMessage}") }
      }
    }
  }

  fun updateAdminPasswordOnly(newAdminPw: String) {
    val cleanAdmin = AdminFirebase.normalizePasswordUnicode(newAdminPw)
    if (cleanAdmin.length < 4) {
      _ui.update { it.copy(statusMessage = "Admin Password must be at least 4 characters.") }
      return
    }
    viewModelScope.launch {
      try {
        val nextAdminHash = AdminFirebase.hashAdminPassword(cleanAdmin)
        val payload =
          mutableMapOf<String, Any>(
            "passwordHash" to nextAdminHash,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (storedHint.isNotEmpty()) payload["hint"] = storedHint
        db.collection("admin_private").document("security").set(payload).await()
        syncCloudSetupStatusFlag()
        storedAdminHash = nextAdminHash
        cacheSecurity(nextAdminHash, storedHint)
        _ui.update { it.copy(statusMessage = "Admin password updated!") }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "Password update failed: ${e.localizedMessage}") }
      }
    }
  }

  fun updateAdminHintOnly(newHint: String) {
    val cleanHint = AdminFirebase.normalizePasswordUnicode(newHint).take(60)
    if (cleanHint.isEmpty()) {
      _ui.update { it.copy(statusMessage = "Enter a Hint Password to save.") }
      return
    }
    val existingHash = storedAdminHash
    if (existingHash.isNullOrBlank() || existingHash.length != 64) {
      _ui.update { it.copy(statusMessage = "Set your Admin Password first.") }
      return
    }
    viewModelScope.launch {
      try {
        db.collection("admin_private").document("security")
          .set(
            mapOf(
              "passwordHash" to existingHash,
              "hint" to cleanHint,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
        storedHint = cleanHint
        cacheSecurity(existingHash, cleanHint)
        _ui.update { it.copy(securityHint = cleanHint, statusMessage = "Hint password updated!") }
      } catch (e: Exception) {
        _ui.update { it.copy(statusMessage = "Hint update failed: ${e.localizedMessage}") }
      }
    }
  }

  private fun dayKeyFromCalendar(c: Calendar): String =
    "${c.get(Calendar.YEAR)}-${c.get(Calendar.MONTH) + 1}-${c.get(Calendar.DAY_OF_MONTH)}"

  private fun normalizeDayKey(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val parts = raw.trim().split("-")
    if (parts.size != 3) return raw.trim()
    val y = parts[0].toIntOrNull() ?: return raw.trim()
    val m = parts[1].toIntOrNull() ?: return raw.trim()
    val d = parts[2].toIntOrNull() ?: return raw.trim()
    return "$y-$m-$d"
  }

  private fun prettyScreenName(raw: String): String =
    when (raw) {
      "home" -> "Home Screen"
      "store" -> "Store"
      "leaderboard" -> "Leaderboard"
      "gameplay" -> "Gameplay"
      "levels" -> "Levels"
      "daily_bonus" -> "Daily Bonus"
      "special_offer" -> "Special Offer"
      "settings" -> "Settings"
      else -> raw.replaceFirstChar { it.uppercase() }
    }

  override fun onCleared() {
    stopListeners()
    stopSecurityListener()
    super.onCleared()
  }
}
