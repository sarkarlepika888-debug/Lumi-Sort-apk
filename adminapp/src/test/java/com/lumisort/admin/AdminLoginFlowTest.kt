package com.lumisort.admin

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminLoginFlowTest {
  @get:Rule val composeRule = createComposeRule()

  private fun renderedFieldText(testTag: String): String {
    val node = composeRule.onNodeWithTag(testTag).fetchSemanticsNode()
    val getTextLayout = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action
    val results = mutableListOf<TextLayoutResult>()
    if (getTextLayout != null && getTextLayout.invoke(results) && results.isNotEmpty()) {
      return results.first().layoutInput.text.text
    }
    return node.config.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()
  }

  private fun contentDescriptionOf(testTag: String): String {
    val node = composeRule.onNodeWithTag(testTag).fetchSemanticsNode()
    return node.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull().orEmpty()
  }

  @Test
  fun firebaseConfig_matchesWebAdminPanelExactly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("AIzaSyAvxRy-Yun56TFnqDXXjdVjbYxhCojFAYU", context.getString(R.string.firebase_api_key))
    assertEquals("gen-lang-client-0743512933.firebaseapp.com", context.getString(R.string.firebase_auth_domain))
    assertEquals("gen-lang-client-0743512933", context.getString(R.string.firebase_project_id))
    assertEquals("gen-lang-client-0743512933.firebasestorage.app", context.getString(R.string.firebase_storage_bucket))
    assertEquals("186386684966", context.getString(R.string.firebase_messaging_sender_id))
    assertEquals("1:186386684966:android:2355a2af7d82b562fc1ae7", context.getString(R.string.firebase_app_id))
    assertEquals(
      "ai-studio-android-lumisort-4101078d-7e60-4a86-8ca4-8057160ea376",
      context.getString(R.string.firestore_database_id),
    )
    assertEquals("Please enter your Admin Password", context.getString(R.string.please_enter_password))
    assertEquals("Wrong Password", context.getString(R.string.wrong_password))
    assertEquals("Wrong Hint", context.getString(R.string.wrong_hint))

    val app = AdminFirebase.ensureApp(context)
    assertEquals("AIzaSyAvxRy-Yun56TFnqDXXjdVjbYxhCojFAYU", app.options.apiKey)
    assertEquals("gen-lang-client-0743512933", app.options.projectId)
    assertEquals("gen-lang-client-0743512933.firebasestorage.app", app.options.storageBucket)
    assertEquals("186386684966", app.options.gcmSenderId)
    assertEquals("1:186386684966:android:2355a2af7d82b562fc1ae7", app.options.applicationId)
  }

  @Test
  fun webPasswordHash_matchesKotlinHashAndVerify() {
    val expectedHash = "2105497c1860d16ab8533364842b1ccfb45e7006bfccb40be1cd98b37b4c5df9"
    assertEquals(expectedHash, AdminFirebase.hashAdminPassword("TestPass123"))
    assertEquals(expectedHash, AdminFirebase.hashAdminPassword("  TestPass123  "))
    assertTrue(AdminFirebase.verifyAdminSecret("TestPass123", expectedHash, "my blue sky", isHintOnly = false))
    assertFalse(AdminFirebase.verifyAdminSecret("WrongPass", expectedHash, "my blue sky", isHintOnly = false))
    assertTrue(AdminFirebase.verifyAdminSecret("my  BLUE  sky", expectedHash, "my blue sky", isHintOnly = true))
    assertFalse(AdminFirebase.verifyAdminSecret("TestPass123", expectedHash, "my blue sky", isHintOnly = true))
  }

  @Test
  fun oauthBridgeUri_andCallbackParsing_roundTripsFragmentAndQuery() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val state = AdminFirebase.generateOAuthState()
    assertTrue(AdminFirebase.isValidOAuthState(state))

    val bridgeUri = AdminFirebase.buildWebOAuthBridgeUri(context, state)
    assertEquals("https", bridgeUri.scheme)
    assertEquals("sarkarlepika888-debug.github.io", bridgeUri.host)
    assertEquals("/Lumi-Sort-apk/admin/app-auth.html", bridgeUri.path)
    assertEquals(state, bridgeUri.getQueryParameter("state"))

    val fragmentCallback =
      Uri.parse("anlumisort://auth#idToken=id_abc_123&accessToken=acc_xyz_789&state=$state")
    val parsedFragment = AdminFirebase.parseOAuthCallbackUri(fragmentCallback)
    assertNotNull(parsedFragment)
    assertEquals("id_abc_123", parsedFragment?.idToken)
    assertEquals("acc_xyz_789", parsedFragment?.accessToken)
    assertEquals(state, parsedFragment?.state)
    assertEquals("", parsedFragment?.error)

    val queryCallback =
      Uri.parse("anlumisort://auth?error=Access%20denied&state=$state")
    val parsedQuery = AdminFirebase.parseOAuthCallbackUri(queryCallback)
    assertNotNull(parsedQuery)
    assertEquals("Access denied", parsedQuery?.error)
    assertEquals(state, parsedQuery?.state)

    assertNull(AdminFirebase.parseOAuthCallbackUri(Uri.parse("https://evil.example/auth#idToken=bad")))
    assertNull(AdminFirebase.parseOAuthCallbackUri(Uri.parse("anlumisort://other#idToken=bad")))
  }

  @Test
  fun passwordDoor_showsDotsByDefaultWithCrossedEye_andTogglesToPlainTextWithOpenEye() {
    var uiState by
      mutableStateOf(
        AdminUiState(
          door = AdminDoor.PASSWORD_GATE,
          isSecurityConfigured = true,
          cloudSetupKnown = true,
          hasWrongAttempt = true,
          passwordError = "Wrong Password",
        )
      )

    composeRule.setContent {
      PasswordDoorScreen(
        state = uiState,
        onGoogleSignIn = {},
        onForgotPasswordGoogleVerify = {},
        onUnlock = {},
        onHintUnlock = {},
        onSetupAdmin = { _, _, _ -> },
        onResetForgottenPassword = { _, _, _ -> },
        onCancelForgotReset = {},
      )
    }

    composeRule.onNodeWithTag("door_password_input").performTextInput("Secret9")
    composeRule.waitForIdle()
    // Hidden by default: crossed eye ("Show password") and dots ••••••• rendered
    assertEquals("Show password", contentDescriptionOf("toggle_password_visibility"))
    assertEquals("\u2022\u2022\u2022\u2022\u2022\u2022\u2022", renderedFieldText("door_password_input"))

    // Tap eye -> open eye ("Hide password") and plain text shown
    composeRule.onNodeWithTag("toggle_password_visibility").performClick()
    composeRule.waitForIdle()
    assertEquals("Hide password", contentDescriptionOf("toggle_password_visibility"))
    assertEquals("Secret9", renderedFieldText("door_password_input"))

    // Tap eye again -> back to crossed eye and dots •••••••
    composeRule.onNodeWithTag("toggle_password_visibility").performClick()
    composeRule.waitForIdle()
    assertEquals("Show password", contentDescriptionOf("toggle_password_visibility"))
    assertEquals("\u2022\u2022\u2022\u2022\u2022\u2022\u2022", renderedFieldText("door_password_input"))

    // Hint box also defaults to dots with crossed eye and toggles to plain text
    composeRule.onNodeWithTag("open_hint_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hint_unlock_input").performTextInput("sky")
    composeRule.waitForIdle()
    assertEquals("Show hint", contentDescriptionOf("toggle_hint_visibility"))
    assertEquals("\u2022\u2022\u2022", renderedFieldText("hint_unlock_input"))

    composeRule.onNodeWithTag("toggle_hint_visibility").performClick()
    composeRule.waitForIdle()
    assertEquals("Hide hint", contentDescriptionOf("toggle_hint_visibility"))
    assertEquals("sky", renderedFieldText("hint_unlock_input"))
  }

  @Test
  fun fullLoginFlow_freshOpen_setup_reopen_empty_wrongPassword_hint_correctPassword_recoveryModal() {
    var cloudConfigured = false
    var savedHash: String? = null
    var savedHint = ""
    var forgotTriggeredCount = 0

    var uiState by
      mutableStateOf(
        AdminUiState(
          door = AdminDoor.AUTH_GATE,
          isSecurityConfigured = false,
          cloudSetupKnown = false,
        )
      )

    composeRule.setContent {
      when (uiState.door) {
        AdminDoor.AUTH_GATE, AdminDoor.PASSWORD_GATE, AdminDoor.FORGOT_RESET_GATE -> {
          PasswordDoorScreen(
            state = uiState,
            onGoogleSignIn = {
              uiState =
                uiState.copy(
                  signedInEmail = AdminFirebase.OWNER_EMAIL,
                  isAuthorizedOwner = true,
                  door = AdminDoor.PASSWORD_GATE,
                  isSecurityConfigured = cloudConfigured,
                  cloudSetupKnown = cloudConfigured,
                  authError = null,
                  passwordError = null,
                )
            },
            onForgotPasswordGoogleVerify = {
              forgotTriggeredCount++
              uiState =
                uiState.copy(
                  signedInEmail = AdminFirebase.OWNER_EMAIL,
                  isAuthorizedOwner = true,
                  door = AdminDoor.FORGOT_RESET_GATE,
                  passwordError = null,
                  hasWrongAttempt = false,
                )
            },
            onUnlock = { entered ->
              val clean = AdminFirebase.normalizePasswordUnicode(entered)
              if (clean.isEmpty()) {
                uiState = uiState.copy(passwordError = "Please enter your Admin Password")
              } else if (AdminFirebase.verifyAdminSecret(entered, savedHash, savedHint, isHintOnly = false)) {
                uiState =
                  uiState.copy(
                    door = AdminDoor.ADMIN_PANEL,
                    passwordError = null,
                    hasWrongAttempt = false,
                  )
              } else {
                uiState =
                  uiState.copy(
                    passwordError = "Wrong Password",
                    hasWrongAttempt = true,
                  )
              }
            },
            onHintUnlock = { enteredHint ->
              if (AdminFirebase.verifyAdminSecret(enteredHint, savedHash, savedHint, isHintOnly = true)) {
                uiState =
                  uiState.copy(
                    door = AdminDoor.ADMIN_PANEL,
                    passwordError = null,
                    hasWrongAttempt = false,
                  )
              } else {
                uiState =
                  uiState.copy(
                    passwordError = "Wrong Hint",
                    hasWrongAttempt = true,
                  )
              }
            },
            onSetupAdmin = { adminPw, confirmPw, hint ->
              val clean = AdminFirebase.normalizePasswordUnicode(adminPw)
              val confirm = AdminFirebase.normalizePasswordUnicode(confirmPw)
              when {
                clean.length < 4 -> uiState = uiState.copy(passwordError = "Password must be at least 4 characters.")
                clean != confirm -> uiState = uiState.copy(passwordError = "Passwords do not match.")
                else -> {
                  savedHash = AdminFirebase.hashAdminPassword(clean)
                  savedHint = AdminFirebase.normalizePasswordUnicode(hint)
                  cloudConfigured = true
                  uiState =
                    uiState.copy(
                      isSecurityConfigured = true,
                      cloudSetupKnown = true,
                      securityHint = savedHint,
                      passwordError = null,
                      hasWrongAttempt = false,
                      door = AdminDoor.ADMIN_PANEL,
                    )
                }
              }
            },
            onResetForgottenPassword = { adminPw, confirmPw, hint ->
              val clean = AdminFirebase.normalizePasswordUnicode(adminPw)
              val confirm = AdminFirebase.normalizePasswordUnicode(confirmPw)
              when {
                clean.length < 4 -> uiState = uiState.copy(passwordError = "Password must be at least 4 characters.")
                clean != confirm -> uiState = uiState.copy(passwordError = "Passwords do not match.")
                else -> {
                  savedHash = AdminFirebase.hashAdminPassword(clean)
                  savedHint = AdminFirebase.normalizePasswordUnicode(hint).ifEmpty { savedHint }
                  uiState =
                    uiState.copy(
                      isSecurityConfigured = true,
                      cloudSetupKnown = true,
                      securityHint = savedHint,
                      passwordError = null,
                      hasWrongAttempt = false,
                      door = AdminDoor.ADMIN_PANEL,
                    )
                }
              }
            },
            onCancelForgotReset = {
              uiState = uiState.copy(door = AdminDoor.PASSWORD_GATE, passwordError = null)
            },
          )
        }

        AdminDoor.ADMIN_PANEL -> {
          MergedAdminScreen(
            state =
              uiState.copy(
                players =
                  listOf(
                    PlayerRow(
                      uid = "",
                      playerName = "Edge A",
                      level = 2,
                      unlockedLevel = 2,
                      coins = 100L,
                      online = true,
                      countryName = "India",
                      city = "Kolkata",
                      region = "Asia/Kolkata",
                      banned = false,
                      adminCoinSyncId = 0L,
                    ),
                    PlayerRow(
                      uid = "",
                      playerName = "Edge B",
                      level = 3,
                      unlockedLevel = 3,
                      coins = 200L,
                      online = false,
                      countryName = "India",
                      city = "Delhi",
                      region = "Asia/Kolkata",
                      banned = false,
                      adminCoinSyncId = 0L,
                    ),
                  ),
                referralStats =
                  ReferralStatsState(
                    referralsToday = 1,
                    referralsTotal = 2,
                    records =
                      listOf(
                        ReferralAdminRow(inviteeUid = "dup", inviteeName = "Invitee 1", inviterUid = "a", inviterName = "Owner", referralCode = "REF1"),
                        ReferralAdminRow(inviteeUid = "dup", inviteeName = "Invitee 2", inviterUid = "a", inviterName = "Owner", referralCode = "REF1"),
                      ),
                  ),
              ),
            onSaveWebsite = {},
            onSaveAdControls = {},
            onPublishNewUpdate = { _, _, _, _ -> },
            onSendNotification = { _, _, _, _ -> },
            onDeleteNotification = {},
            onSaveOneSignalConfig = { _, _, _ -> },
            onSetAdminLevel = {},
            onRemoveAdminLevel = {},
            onUpdateCoins = { _, _ -> },
            onToggleBan = {},
            onConvertToRupees = {},
            onSaveEarnings = { _, _, _, _ -> },
            onUpdatePassword = {},
            onUpdateHint = {},
            onLock = {
              uiState =
                uiState.copy(
                  door = AdminDoor.PASSWORD_GATE,
                  isSecurityConfigured = cloudConfigured,
                  cloudSetupKnown = cloudConfigured,
                  passwordError = null,
                  hasWrongAttempt = false,
                )
            },
            onSignOut = {},
          )
        }
      }
    }

    // 1. Fresh open -> Google Sign-In gate, NO visible Forgot Password text
    composeRule.onNodeWithTag("google_signin_button").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithText("Forgot", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())

    // 2. Google Sign-In -> Create Admin Password + Hint Password
    composeRule.onNodeWithTag("google_signin_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Create Password").assertIsDisplayed()
    composeRule.onNodeWithTag("door_password_input").performTextInput("Lumi1234")
    composeRule.onNodeWithTag("confirm_admin_password_input").performTextInput("Lumi1234")
    composeRule.onNodeWithTag("optional_hint_input").performTextInput("blue sky")
    composeRule.onNodeWithTag("unlock_button").performClick()
    composeRule.waitForIdle()

    // 3. Entered Admin Panel cleanly (version v1.4.1) across all 4 tabs
    composeRule.onNodeWithText("Website + App Panel (v1.4.1)").assertIsDisplayed()
    composeRule.onNodeWithTag("tab_app_admin").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tab_downloads").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tab_referral_system").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tab_website_admin").performClick()
    composeRule.waitForIdle()

    // 4. Reopen -> ONLY password box + Submit, NO visible Forgot Password text
    composeRule.onNodeWithTag("admin_lock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("google_signin_button").assertDoesNotExist()
    composeRule.onNodeWithTag("door_password_input").assertIsDisplayed()
    composeRule.onNodeWithTag("unlock_button").assertIsDisplayed()
    composeRule.onNodeWithTag("hidden_recovery_dot").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithText("Forgot", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())

    // 5. Empty submit -> exact Web prompt
    composeRule.onNodeWithTag("unlock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Please enter your Admin Password").assertIsDisplayed()

    // 6. Wrong password -> stays on screen, shows Wrong Password + Open Hint, NO visible Forgot Password
    composeRule.onNodeWithTag("door_password_input").performTextInput("wrongpw")
    composeRule.onNodeWithTag("unlock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("password_error_text").assertIsDisplayed()
    composeRule.onNodeWithText("Wrong Password").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithText("Forgot", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("open_hint_button").assertIsDisplayed()

    // 7. Correct password -> enters Admin Panel
    composeRule.onNodeWithTag("door_password_input").performTextClearance()
    composeRule.onNodeWithTag("door_password_input").performTextInput("Lumi1234")
    composeRule.onNodeWithTag("unlock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Website + App Panel (v1.4.1)").assertIsDisplayed()

    // 8. Re-lock and unlock via Hint ("Submit" button matching Web)
    composeRule.onNodeWithTag("admin_lock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("door_password_input").performTextInput("wrongagain")
    composeRule.onNodeWithTag("unlock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("open_hint_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hint_unlock_input").performTextInput("blue sky")
    composeRule.onNodeWithTag("hint_unlock_submit").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Website + App Panel (v1.4.1)").assertIsDisplayed()

    // 9. Re-lock and tap tiny hidden bottom-right dot -> Recovery modal -> Verify Owner Account -> Reset Password
    composeRule.onNodeWithTag("admin_lock_button").performClick()
    composeRule.waitForIdle()
    assertFalse(forgotTriggeredCount > 0)
    composeRule.onNodeWithTag("hidden_recovery_dot").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Recovery").assertIsDisplayed()
    composeRule.onNodeWithText("Owner recovery email: ${AdminFirebase.OWNER_EMAIL}").assertIsDisplayed()
    composeRule.onNodeWithTag("recovery_verify_button").performClick()
    composeRule.waitForIdle()
    assertEquals(1, forgotTriggeredCount)
    composeRule.onNodeWithText("Reset Password").assertIsDisplayed()
    composeRule.onNodeWithTag("door_password_input").performTextInput("NewPass99")
    composeRule.onNodeWithTag("confirm_admin_password_input").performTextInput("NewPass99")
    composeRule.onNodeWithTag("optional_hint_input").performTextInput("green tree")
    composeRule.onNodeWithTag("unlock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Website + App Panel (v1.4.1)").assertIsDisplayed()

    // 10. Verify new password works on next reopen
    composeRule.onNodeWithTag("admin_lock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("door_password_input").performTextInput("NewPass99")
    composeRule.onNodeWithTag("unlock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Website + App Panel (v1.4.1)").assertIsDisplayed()
  }
}
