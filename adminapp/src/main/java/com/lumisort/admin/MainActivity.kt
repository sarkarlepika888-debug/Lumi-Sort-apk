package com.lumisort.admin

import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    AdminFirebase.ensureApp(this)
    enableEdgeToEdge()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }

    setContent {
      val colorScheme =
        lightColorScheme(
          primary = Color(0xFF2563EB),
          secondary = Color(0xFF10B981),
          background = Color(0xFFF5F7FB),
          surface = Color.White,
        )
      MaterialTheme(colorScheme = colorScheme) {
        val vm: AdminViewModel = viewModel()
        val state by vm.ui.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()

        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
          when (state.door) {
            AdminDoor.AUTH_GATE, AdminDoor.PASSWORD_GATE, AdminDoor.FORGOT_RESET_GATE -> {
              PasswordDoorScreen(
                state = state,
                onGoogleSignIn = { vm.startGoogleSignIn(this@MainActivity, forForgotReset = false) },
                onForgotPasswordGoogleVerify = {
                  vm.startGoogleSignIn(this@MainActivity, forForgotReset = true)
                },
                onUnlock = { entered -> vm.submitUnlockPassword(entered, this@MainActivity) },
                onHintUnlock = { enteredHint -> vm.submitHintUnlock(enteredHint, this@MainActivity) },
                onSetupAdmin = { adminPw, confirmPw, hint ->
                  vm.setupAdminPassword(adminPw, confirmPw, hint)
                },
                onResetForgottenPassword = { adminPw, confirmPw, hint ->
                  vm.resetForgottenPassword(adminPw, confirmPw, hint)
                },
                onCancelForgotReset = { vm.lockBackToPasswordGate() },
                modifier = Modifier.padding(innerPadding),
              )
            }

            AdminDoor.ADMIN_PANEL -> {
              MergedAdminScreen(
                state = state,
                onSaveWebsite = { vm.saveWebsiteControls(it) },
                onSaveAdControls = { vm.saveAdControls(it) },
                onPublishNewUpdate = { en, ver, msg, link -> vm.publishNewUpdate(en, ver, msg, link) },
                onSendNotification = { t, m, tgt, exp -> vm.sendPushNotification(t, m, tgt, exp) },
                onDeleteNotification = { vm.deleteNotification(it) },
                onSaveOneSignalConfig = { appId, key, enabled -> vm.saveOneSignalConfig(appId, key, enabled) },
                onSetAdminLevel = { vm.setAdminTargetLevel(it) },
                onRemoveAdminLevel = { vm.removeAdminTargetLevel() },
                onUpdateCoins = { p, c -> vm.updatePlayerCoins(p, c) },
                onToggleBan = { vm.togglePlayerBan(it) },
                onConvertToRupees = { vm.convertEarningsToInr() },
                onSaveEarnings = { r, i, b, rate -> vm.saveEarnings(r, i, b, rate) },
                onUpdatePassword = { a -> vm.updateAdminPasswordOnly(a) },
                onUpdateHint = { h -> vm.updateAdminHintOnly(h) },
                onLock = { vm.lockBackToPasswordGate() },
                onSignOut = {
                  signOutAdmin(this@MainActivity, scope) {
                    vm.refreshAuthState()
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
}
