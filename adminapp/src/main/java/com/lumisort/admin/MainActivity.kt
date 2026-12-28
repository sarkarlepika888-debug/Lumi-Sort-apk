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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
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
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val credentialManager = remember(context) { CredentialManager.create(context) }

        LaunchedEffect(Unit) {
          if (AdminFirebase.auth(context).currentUser == null) {
            attemptSilentAdminSignIn(
              context = context,
              credentialManager = credentialManager,
              scope = scope,
              onRestored = { vm.refreshAuthState() },
            )
          }
        }

        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
          when (state.door) {
            AdminDoor.AUTH_GATE, AdminDoor.PASSWORD_GATE -> {
              PasswordDoorScreen(
                state = state,
                onGoogleSignIn = {
                  vm.clearMessages()
                  launchGoogleSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    onSuccess = { vm.refreshAuthState() },
                    onError = { msg -> vm.setAuthError(msg) },
                  )
                },
                onSignOut = {
                  signOutAdmin(context, credentialManager, scope) {
                    vm.refreshAuthState()
                  }
                },
                onUnlock = { entered ->
                  if (state.door == AdminDoor.AUTH_GATE) {
                    if (state.authError != null) {
                      vm.setAuthError(state.authError ?: "Tap Verify Google Account first.")
                    } else if (entered.isBlank()) {
                      vm.setAuthError("Please enter your password, or tap Verify Google Account.")
                    } else {
                      vm.queueUnlockBeforeSignIn(entered, isHint = false)
                      launchGoogleSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onSuccess = { vm.refreshAuthState() },
                        onError = { msg -> vm.setAuthError(msg) },
                      )
                    }
                  } else {
                    vm.submitUnlockPassword(entered)
                  }
                },
                onHintUnlock = { enteredHint ->
                  if (state.door == AdminDoor.AUTH_GATE) {
                    if (state.authError != null) {
                      vm.setAuthError(state.authError ?: "Tap Verify Google Account first.")
                    } else {
                      vm.queueUnlockBeforeSignIn(enteredHint, isHint = true)
                      launchGoogleSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onSuccess = { vm.refreshAuthState() },
                        onError = { msg -> vm.setAuthError(msg) },
                      )
                    }
                  } else {
                    vm.submitHintUnlock(enteredHint)
                  }
                },
                onSetupAdmin = { adminPw, confirmPw, hint ->
                  vm.setupAdminPassword(adminPw, confirmPw, hint)
                },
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
                onUpdateCoins = { p, c -> vm.updatePlayerCoins(p, c) },
                onToggleBan = { vm.togglePlayerBan(it) },
                onConvertToRupees = { vm.convertEarningsToInr() },
                onSaveEarnings = { r, i, b, rate -> vm.saveEarnings(r, i, b, rate) },
                onUpdatePassword = { a, h -> vm.updateAdminPassword(a, h) },
                onLock = { vm.lockBackToPasswordGate() },
                onSignOut = {
                  signOutAdmin(context, credentialManager, scope) {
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
