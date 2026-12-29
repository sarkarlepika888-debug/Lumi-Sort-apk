package com.lumisort.admin

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
  private val adminVm: AdminViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    AdminFirebase.ensureApp(this)
    enableEdgeToEdge()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }
    consumeOAuthIntent(intent)

    setContent {
      val colorScheme =
        lightColorScheme(
          primary = Color(0xFF2563EB),
          secondary = Color(0xFF10B981),
          background = Color(0xFFF5F7FB),
          surface = Color.White,
        )
      MaterialTheme(colorScheme = colorScheme) {
        val state by adminVm.ui.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()

        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
          when (state.door) {
            AdminDoor.AUTH_GATE, AdminDoor.PASSWORD_GATE, AdminDoor.FORGOT_RESET_GATE -> {
              PasswordDoorScreen(
                state = state,
                onGoogleSignIn = { adminVm.startGoogleSignIn(this@MainActivity, forForgotReset = false) },
                onForgotPasswordGoogleVerify = {
                  adminVm.startGoogleSignIn(this@MainActivity, forForgotReset = true)
                },
                onUnlock = { entered -> adminVm.submitUnlockPassword(entered, this@MainActivity) },
                onHintUnlock = { enteredHint -> adminVm.submitHintUnlock(enteredHint, this@MainActivity) },
                onSetupAdmin = { adminPw, confirmPw, hint ->
                  adminVm.setupAdminPassword(adminPw, confirmPw, hint)
                },
                onResetForgottenPassword = { adminPw, confirmPw, hint ->
                  adminVm.resetForgottenPassword(adminPw, confirmPw, hint)
                },
                onCancelForgotReset = { adminVm.lockBackToPasswordGate() },
                modifier = Modifier.padding(innerPadding),
              )
            }

            AdminDoor.ADMIN_PANEL -> {
              MergedAdminScreen(
                state = state,
                onSaveWebsite = { adminVm.saveWebsiteControls(it) },
                onSaveAdControls = { adminVm.saveAdControls(it) },
                onPublishNewUpdate = { en, ver, msg, link -> adminVm.publishNewUpdate(en, ver, msg, link) },
                onSendNotification = { t, m, tgt, exp -> adminVm.sendPushNotification(t, m, tgt, exp) },
                onDeleteNotification = { adminVm.deleteNotification(it) },
                onSaveOneSignalConfig = { appId, key, enabled -> adminVm.saveOneSignalConfig(appId, key, enabled) },
                onSetAdminLevel = { adminVm.setAdminTargetLevel(it) },
                onRemoveAdminLevel = { adminVm.removeAdminTargetLevel() },
                onUpdateCoins = { p, c -> adminVm.updatePlayerCoins(p, c) },
                onToggleBan = { adminVm.togglePlayerBan(it) },
                onConvertToRupees = { adminVm.convertEarningsToInr() },
                onSaveEarnings = { r, i, b, rate -> adminVm.saveEarnings(r, i, b, rate) },
                onUpdatePassword = { a -> adminVm.updateAdminPasswordOnly(a) },
                onUpdateHint = { h -> adminVm.updateAdminHintOnly(h) },
                onLock = { adminVm.lockBackToPasswordGate() },
                onSignOut = {
                  signOutAdmin(this@MainActivity, scope) {
                    adminVm.refreshAuthState()
                  }
                },
                modifier = Modifier.padding(innerPadding),
              )
            }
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    consumeOAuthIntent(intent)
  }

  private fun consumeOAuthIntent(incoming: Intent?) {
    val payload = AdminFirebase.parseOAuthCallbackUri(incoming?.data) ?: return
    incoming?.data = null
    adminVm.handleOAuthCallback(payload)
  }
}
