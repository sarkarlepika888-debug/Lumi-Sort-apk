package com.lumisort.admin

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.OAuthProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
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

  @Test
  fun googleOAuthProvider_usesNamedAdminAppWithoutDefaultFirebaseApp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val defaultAppExists =
      FirebaseApp.getApps(context).any { it.name == FirebaseApp.DEFAULT_APP_NAME }
    if (!defaultAppExists) {
      // Confirm the exact root cause of v1.3.7 crash: 1-arg newBuilder throws when [DEFAULT] is absent.
      assertThrows(IllegalStateException::class.java) {
        OAuthProvider.newBuilder("google.com").build()
      }
    }

    val auth = AdminFirebase.auth(context)
    val provider = AdminFirebase.buildGoogleOAuthProvider(auth)
    assertEquals("google.com", provider.providerId)
  }

  @Test
  fun fullLoginFlow_freshOpen_setup_reopen_wrongPassword_hint_correctPassword_hiddenDotReset() {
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
              if (AdminFirebase.verifyAdminSecret(entered, savedHash, savedHint, isHintOnly = false)) {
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

    // 3. Entered Admin Panel cleanly (version v1.3.8)
    composeRule.onNodeWithText("Website + App Panel (v1.3.8)").assertIsDisplayed()
    // Click across all 4 tabs including duplicate-UID edge cases
    composeRule.onNodeWithTag("tab_app_admin").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tab_downloads").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tab_referral_system").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tab_website_admin").performClick()
    composeRule.waitForIdle()

    // 4. Close / Lock & reopen -> ONLY password box + Submit, NO visible Forgot Password text, hidden bottom-right dot present
    composeRule.onNodeWithTag("admin_lock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("google_signin_button").assertDoesNotExist()
    composeRule.onNodeWithTag("door_password_input").assertIsDisplayed()
    composeRule.onNodeWithTag("unlock_button").assertIsDisplayed()
    composeRule.onNodeWithTag("hidden_recovery_dot").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithText("Forgot", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())

    // 5. Wrong password -> stays on screen, shows Wrong Password, STILL NO visible Forgot Password text
    composeRule.onNodeWithTag("door_password_input").performTextInput("wrongpw")
    composeRule.onNodeWithTag("unlock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("password_error_text").assertIsDisplayed()
    composeRule.onNodeWithText("Wrong Password").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithText("Forgot", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("open_hint_button").assertIsDisplayed()

    // 6. Correct password -> enters Admin Panel
    composeRule.onNodeWithTag("door_password_input").performTextClearance()
    composeRule.onNodeWithTag("door_password_input").performTextInput("Lumi1234")
    composeRule.onNodeWithTag("unlock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Website + App Panel (v1.3.8)").assertIsDisplayed()

    // 7. Re-lock and unlock via Hint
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
    composeRule.onNodeWithText("Website + App Panel (v1.3.8)").assertIsDisplayed()

    // 8. Re-lock and tap tiny hidden bottom-right dot -> Reset Password -> Save & Enter -> Admin Panel
    composeRule.onNodeWithTag("admin_lock_button").performClick()
    composeRule.waitForIdle()
    assertFalse(forgotTriggeredCount > 0)
    composeRule.onNodeWithTag("hidden_recovery_dot").performClick()
    composeRule.waitForIdle()
    assertEquals(1, forgotTriggeredCount)
    composeRule.onNodeWithText("Reset Password").assertIsDisplayed()
    composeRule.onNodeWithTag("door_password_input").performTextInput("NewPass99")
    composeRule.onNodeWithTag("confirm_admin_password_input").performTextInput("NewPass99")
    composeRule.onNodeWithTag("optional_hint_input").performTextInput("green tree")
    composeRule.onNodeWithTag("unlock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Website + App Panel (v1.3.8)").assertIsDisplayed()

    // 9. Verify new password works on next reopen
    composeRule.onNodeWithTag("admin_lock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("door_password_input").performTextInput("NewPass99")
    composeRule.onNodeWithTag("unlock_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Website + App Panel (v1.3.8)").assertIsDisplayed()
  }
}
