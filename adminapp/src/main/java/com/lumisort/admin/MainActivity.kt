package com.lumisort.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.lightColorScheme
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

        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
          when (state.door) {
            AdminDoor.AUTH_GATE, AdminDoor.PASSWORD_GATE -> {
              PasswordDoorScreen(
                state = state,
                onGoogleSignIn = {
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
                onUnlock = { vm.submitUnlockPassword(it) },
                onHintUnlock = { vm.submitHintUnlock(it) },
                onSetupBoth = { adminPw, confirmPw, gamePw, hint ->
                  vm.setupBothPasswords(adminPw, confirmPw, gamePw, hint)
                },
                modifier = Modifier.padding(innerPadding),
              )
            }

            AdminDoor.ADMIN_PANEL -> {
              MergedAdminScreen(
                state = state,
                onSaveWebsite = { vm.saveWebsiteControls(it) },
                onSaveAdControls = { vm.saveAdControls(it) },
                onUpdateCoins = { p, c -> vm.updatePlayerCoins(p, c) },
                onToggleBan = { vm.togglePlayerBan(it) },
                onConvertToRupees = { vm.convertEarningsToInr() },
                onSaveEarnings = { r, i, b, rate -> vm.saveEarnings(r, i, b, rate) },
                onUpdatePasswords = { a, g, h -> vm.updatePasswords(a, g, h) },
                onLock = { vm.lockBackToPasswordGate() },
                onSignOut = {
                  signOutAdmin(context, credentialManager, scope) {
                    vm.refreshAuthState()
                  }
                },
                modifier = Modifier.padding(innerPadding),
              )
            }

            AdminDoor.MISSION_GAME -> {
              MissionGameScreen(
                onLock = { vm.lockBackToPasswordGate() },
                modifier = Modifier.padding(innerPadding),
              )
            }
          }
        }
      }
    }
  }
}
