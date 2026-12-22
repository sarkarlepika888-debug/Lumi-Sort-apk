package com.lumisort.admin

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun PasswordDoorScreen(
  state: AdminUiState,
  onGoogleSignIn: () -> Unit,
  onSignOut: () -> Unit,
  onUnlock: (String) -> Unit,
  onSetupBoth: (adminPw: String, confirmPw: String, gamePw: String, hint: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var password by remember { mutableStateOf("") }
  var confirmAdmin by remember { mutableStateOf("") }
  var gamePassword by remember { mutableStateOf("") }
  var hint by remember { mutableStateOf("") }
  var showPw by remember { mutableStateOf(false) }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF0F172A))
          )
        )
        .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = Color.White),
      elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
    ) {
      Column(
        modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Image(
          painter = painterResource(R.drawable.ic_lumisort_foreground),
          contentDescription = "LumiSort Admin logo",
          modifier =
            Modifier.size(72.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(Color(0xFF1E1B4B)),
        )

        Text(
          text =
            when {
              state.door == AdminDoor.AUTH_GATE -> "LumiSort Admin"
              !state.isSecurityConfigured -> "Set 2 Different Passwords"
              else -> "Enter Password"
            },
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.ExtraBold,
          color = Color(0xFF0F172A),
          textAlign = TextAlign.Center,
        )

        Text(
          text =
            when {
              state.door == AdminDoor.AUTH_GATE ->
                "Sign in with your owner Google account to continue."
              !state.isSecurityConfigured ->
                "Create Password 1 for Admin Panel and a DIFFERENT Password 2 for My Mission Game."
              else ->
                "Password 1 opens Admin Panel. Password 2 opens My Mission Game."
            },
          style = MaterialTheme.typography.bodyMedium,
          color = Color(0xFF64748B),
          textAlign = TextAlign.Center,
        )

        val err = if (state.door == AdminDoor.AUTH_GATE) state.authError else state.passwordError
        if (!err.isNullOrBlank()) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFFEE2E2))
                .padding(12.dp)
          ) {
            Text(
              text = err,
              color = Color(0xFFB91C1C),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        if (state.door == AdminDoor.AUTH_GATE) {
          Button(
            onClick = onGoogleSignIn,
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("google_signin_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
          ) {
            if (state.isLoading) {
              CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
            } else {
              Text("Sign in with Google", fontWeight = FontWeight.Bold)
            }
          }
          if (!state.signedInEmail.isNullOrBlank()) {
            TextButton(onClick = onSignOut, modifier = Modifier.testTag("signout_auth_button")) {
              Text("Switch Account (${state.signedInEmail})")
            }
          }
        } else {
          if (state.isSecurityConfigured && state.securityHint.isNotBlank()) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color(0xFFEFF6FF))
                  .padding(10.dp)
            ) {
              Text(
                text = "Hint: ${state.securityHint}",
                color = Color(0xFF1E40AF),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
              )
            }
          }

          OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = {
              Text(
                if (!state.isSecurityConfigured) "Password 1 — Secret Admin Password"
                else "Password"
              )
            },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            trailingIcon = {
              IconButton(onClick = { showPw = !showPw }) {
                Icon(
                  imageVector = if (showPw) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (showPw) "Hide password" else "Show password",
                )
              }
            },
            visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("door_password_input"),
          )

          if (!state.isSecurityConfigured) {
            OutlinedTextField(
              value = confirmAdmin,
              onValueChange = { confirmAdmin = it },
              label = { Text("Confirm Admin Password") },
              visualTransformation = PasswordVisualTransformation(),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("confirm_admin_password_input"),
            )
            OutlinedTextField(
              value = gamePassword,
              onValueChange = { gamePassword = it },
              label = { Text("Password 2 — Game Password (Different)") },
              visualTransformation = PasswordVisualTransformation(),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("game_password_input"),
            )
            OutlinedTextField(
              value = hint,
              onValueChange = { hint = it },
              label = { Text("Optional Hint") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Spacer(Modifier.height(4.dp))

          Button(
            onClick = {
              if (!state.isSecurityConfigured) {
                onSetupBoth(password, confirmAdmin, gamePassword, hint)
              } else {
                onUnlock(password)
              }
            },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("unlock_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
          ) {
            if (state.isLoading) {
              CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
            } else {
              Text(
                if (!state.isSecurityConfigured) "Save Passwords & Open" else "Unlock",
                fontWeight = FontWeight.Bold,
              )
            }
          }

          TextButton(onClick = onSignOut, modifier = Modifier.testTag("signout_pw_button")) {
            Text("Sign Out", color = Color(0xFF64748B))
          }
        }
      }
    }
  }
}
