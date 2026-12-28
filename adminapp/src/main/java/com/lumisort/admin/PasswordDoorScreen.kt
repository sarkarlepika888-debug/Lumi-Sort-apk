package com.lumisort.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Private Admin App login screen — NO Google Sign-In popup.
 * - AUTH_GATE (signed out): Owner Email + existing Admin Password -> direct Firebase Auth login + hash check.
 * - PASSWORD_GATE (already authenticated): Stealth white single password box + Submit button.
 */
@Composable
fun PasswordDoorScreen(
  state: AdminUiState,
  onEmailPasswordSignIn: (email: String, password: String) -> Unit,
  onSignOut: () -> Unit,
  onUnlock: (String) -> Unit,
  onHintUnlock: (String) -> Unit,
  onSetupAdmin: (adminPw: String, confirmPw: String, hint: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var emailInput by remember { mutableStateOf(state.signedInEmail ?: AdminFirebase.OWNER_EMAIL) }
  var password by remember { mutableStateOf("") }
  var confirmAdmin by remember { mutableStateOf("") }
  var hint by remember { mutableStateOf("") }
  var hintUnlockText by remember { mutableStateOf("") }
  var showHintBox by remember { mutableStateOf(false) }
  var showPw by remember { mutableStateOf(false) }
  var showRecoveryDialog by remember { mutableStateOf(false) }
  var showSetupMode by remember { mutableStateOf(false) }

  val isAuthGate = state.door == AdminDoor.AUTH_GATE
  val isFirstTimeSetup = state.door == AdminDoor.PASSWORD_GATE && !state.isSecurityConfigured

  fun submitCurrent() {
    when {
      isAuthGate -> onEmailPasswordSignIn(emailInput, password)
      isFirstTimeSetup && showSetupMode -> onSetupAdmin(password, confirmAdmin, hint)
      isFirstTimeSetup -> showSetupMode = true
      else -> onUnlock(password)
    }
  }

  Box(
    modifier = modifier.fillMaxSize().background(Color.White),
  ) {
    Column(
      modifier =
        Modifier.align(Alignment.Center)
          .fillMaxWidth()
          .widthIn(max = 360.dp)
          .padding(horizontal = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      if (isAuthGate) {
        Text(
          text = "Owner Login",
          color = Color(0xFF111827),
          fontSize = 22.sp,
          fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Sign in with your owner email and admin password",
          color = Color(0xFF64748B),
          fontSize = 12.5.sp,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
          value = emailInput,
          onValueChange = { emailInput = it },
          label = { Text("Owner Email") },
          placeholder = { Text(AdminFirebase.OWNER_EMAIL, color = Color(0xFF94A3B8)) },
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Email,
              capitalization = KeyboardCapitalization.None,
              autoCorrectEnabled = false,
              imeAction = ImeAction.Next,
            ),
          singleLine = true,
          shape = RoundedCornerShape(10.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = Color(0xFF111827),
              unfocusedBorderColor = Color(0xFFD1D5DB),
              focusedTextColor = Color(0xFF111827),
              unfocusedTextColor = Color(0xFF111827),
              cursorColor = Color(0xFF111827),
            ),
          modifier = Modifier.fillMaxWidth().testTag("door_email_input"),
        )
        Spacer(Modifier.height(10.dp))
      }

      OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = if (isAuthGate) ({ Text("Admin Password") }) else null,
        placeholder = { Text("Enter Password", color = Color(0xFF94A3B8)) },
        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
          IconButton(onClick = { showPw = !showPw }) {
            Icon(
              imageVector = if (showPw) Icons.Default.VisibilityOff else Icons.Default.Visibility,
              contentDescription = if (showPw) "Hide" else "Show",
              tint = Color(0xFF94A3B8),
            )
          }
        },
        keyboardOptions =
          KeyboardOptions(
            keyboardType = KeyboardType.Text,
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done,
          ),
        keyboardActions = KeyboardActions(onDone = { submitCurrent() }),
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0xFF111827),
            unfocusedBorderColor = Color(0xFFD1D5DB),
            focusedTextColor = Color(0xFF111827),
            unfocusedTextColor = Color(0xFF111827),
            cursorColor = Color(0xFF111827),
          ),
        modifier = Modifier.fillMaxWidth().testTag("door_password_input"),
      )

      if (isFirstTimeSetup && showSetupMode) {
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = confirmAdmin,
          onValueChange = { confirmAdmin = it },
          placeholder = { Text("Confirm Password", color = Color(0xFF94A3B8)) },
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Text,
              capitalization = KeyboardCapitalization.None,
              autoCorrectEnabled = false,
              imeAction = ImeAction.Next,
            ),
          singleLine = true,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().testTag("confirm_admin_password_input"),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = hint,
          onValueChange = { hint = it },
          placeholder = { Text("Hint (optional)", color = Color(0xFF94A3B8)) },
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Text,
              capitalization = KeyboardCapitalization.None,
              autoCorrectEnabled = false,
              imeAction = ImeAction.Done,
            ),
          singleLine = true,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth().testTag("optional_hint_input"),
        )
      }

      Spacer(Modifier.height(14.dp))

      Button(
        onClick = { submitCurrent() },
        enabled = !state.isLoading,
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("unlock_button"),
        shape = RoundedCornerShape(10.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = Color(0xFF111827),
            contentColor = Color.White,
          ),
      ) {
        if (state.isLoading) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
          Text(if (isAuthGate) "Sign In" else "Submit", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
      }

      val authErrMsg = state.authError
      val errMsg = state.passwordError
      if (!authErrMsg.isNullOrBlank() && isAuthGate) {
        Spacer(Modifier.height(12.dp))
        Text(
          text = authErrMsg,
          color = Color(0xFFDC2626),
          style = MaterialTheme.typography.bodySmall,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("auth_error_text"),
        )
      } else if (!errMsg.isNullOrBlank()) {
        Spacer(Modifier.height(12.dp))
        Text(
          text = errMsg,
          color = Color(0xFFDC2626),
          style = MaterialTheme.typography.bodySmall,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("password_error_text"),
        )
      }

      // Hint option appears ONLY on PASSWORD_GATE after at least 1 wrong password attempt
      if (!isAuthGate && !isFirstTimeSetup && state.hasWrongAttempt) {
        Spacer(Modifier.height(6.dp))
        TextButton(
          onClick = { showHintBox = !showHintBox },
          modifier = Modifier.testTag("open_hint_button"),
        ) {
          Text(
            text = "Open Hint",
            color = Color(0xFF64748B),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
          )
        }
        if (showHintBox) {
          Spacer(Modifier.height(4.dp))
          OutlinedTextField(
            value = hintUnlockText,
            onValueChange = { hintUnlockText = it },
            placeholder = { Text("Enter Hint", color = Color(0xFF94A3B8)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions =
              KeyboardOptions(
                keyboardType = KeyboardType.Text,
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
              ),
            keyboardActions = KeyboardActions(onDone = { onHintUnlock(hintUnlockText) }),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF334155),
                unfocusedBorderColor = Color(0xFFD1D5DB),
                focusedTextColor = Color(0xFF111827),
                unfocusedTextColor = Color(0xFF111827),
                cursorColor = Color(0xFF111827),
              ),
            modifier = Modifier.fillMaxWidth().testTag("hint_unlock_input"),
          )
          Spacer(Modifier.height(8.dp))
          Button(
            onClick = { onHintUnlock(hintUnlockText) },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("hint_unlock_submit"),
            shape = RoundedCornerShape(10.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = Color(0xFF334155),
                contentColor = Color.White,
              ),
          ) {
            Text("Submit", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
          }
        }
      }
    }

    // Tiny hidden dot in bottom-right corner — account info / sign out / setup
    Box(
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .padding(12.dp)
          .size(48.dp)
          .clickable { showRecoveryDialog = true }
          .testTag("hidden_recovery_dot"),
      contentAlignment = Alignment.BottomEnd,
    ) {
      Text(
        text = ".",
        color = Color(0xFFCBD5E1),
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(end = 6.dp, bottom = 2.dp),
      )
    }
  }

  if (showRecoveryDialog) {
    AlertDialog(
      onDismissRequest = { showRecoveryDialog = false },
      title = { Text("Account & Setup") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (isAuthGate) {
            Text(
              "Sign in with ${AdminFirebase.OWNER_EMAIL} and your existing admin password. First time? Link your password once in Web Admin Panel → Profile after enabling Email/Password in Firebase Console.",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFF475569),
            )
          } else {
            Text(
              "Signed in: ${state.signedInEmail.orEmpty()}",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFF475569),
            )
            if (isFirstTimeSetup) {
              Text(
                "Tap Setup below to create your Admin password.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B),
              )
            } else {
              Text(
                "Owner: ${AdminFirebase.OWNER_EMAIL}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B),
              )
            }
          }
        }
      },
      confirmButton = {
        if (!isAuthGate) {
          Button(onClick = {
            showRecoveryDialog = false
            onSignOut()
          }) {
            Text("Sign Out")
          }
        }
      },
      dismissButton = {
        TextButton(onClick = {
          showRecoveryDialog = false
          if (isFirstTimeSetup) showSetupMode = true
        }) {
          Text(if (isFirstTimeSetup) "Setup" else "Close")
        }
      },
    )
  }
}
