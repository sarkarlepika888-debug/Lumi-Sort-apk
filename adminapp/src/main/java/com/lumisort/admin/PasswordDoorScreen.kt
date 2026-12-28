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
 * 100% private stealth login screen:
 * Plain white full screen with ONLY:
 * 1. One password input box ("Enter Password")
 * 2. One "Submit" button
 * Plus a tiny hidden "." dot in the bottom-right corner for private owner recovery / sign-in.
 */
@Composable
fun PasswordDoorScreen(
  state: AdminUiState,
  onGoogleSignIn: () -> Unit,
  onSignOut: () -> Unit,
  onUnlock: (String) -> Unit,
  onHintUnlock: (String) -> Unit,
  onSetupAdmin: (adminPw: String, confirmPw: String, hint: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var password by remember { mutableStateOf("") }
  var confirmAdmin by remember { mutableStateOf("") }
  var hint by remember { mutableStateOf("") }
  var hintUnlockText by remember { mutableStateOf("") }
  var showHintBox by remember { mutableStateOf(false) }
  var showPw by remember { mutableStateOf(false) }
  var showRecoveryDialog by remember { mutableStateOf(false) }
  var showSetupMode by remember { mutableStateOf(false) }

  val isFirstTimeSetup = state.door == AdminDoor.PASSWORD_GATE && !state.isSecurityConfigured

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
      OutlinedTextField(
        value = password,
        onValueChange = { password = it },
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
        keyboardActions =
          KeyboardActions(
            onDone = {
              if (!isFirstTimeSetup || showSetupMode) {
                if (isFirstTimeSetup) {
                  onSetupAdmin(password, confirmAdmin, hint)
                } else {
                  onUnlock(password)
                }
              }
            }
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
        onClick = {
          if (state.door == AdminDoor.AUTH_GATE) {
            onUnlock(password)
          } else if (isFirstTimeSetup && showSetupMode) {
            onSetupAdmin(password, confirmAdmin, hint)
          } else if (isFirstTimeSetup) {
            showSetupMode = true
          } else {
            onUnlock(password)
          }
        },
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
          Text("Submit", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
      }

      val errMsg = state.passwordError
      val authErrMsg = state.authError
      if (!authErrMsg.isNullOrBlank() && state.door == AdminDoor.AUTH_GATE) {
        Spacer(Modifier.height(12.dp))
        Text(
          text = authErrMsg,
          color = Color(0xFFB45309),
          style = MaterialTheme.typography.bodySmall,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("auth_error_text"),
        )
        Spacer(Modifier.height(8.dp))
        TextButton(
          onClick = onGoogleSignIn,
          enabled = !state.isLoading,
          modifier = Modifier.testTag("retry_google_signin_button"),
        ) {
          Text(
            text = "Verify Google Account",
            color = Color(0xFF111827),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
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

      // Hint option appears ONLY after at least 1 wrong password attempt
      if (!isFirstTimeSetup && state.hasWrongAttempt) {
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
            keyboardActions =
              KeyboardActions(onDone = { onHintUnlock(hintUnlockText) }),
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

    // Tiny hidden dot in bottom-right corner — opens private owner recovery / sign-in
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
      title = { Text("Recovery") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (state.door == AdminDoor.AUTH_GATE) {
            Text(
              state.authError ?: "Verify account to continue.",
              style = MaterialTheme.typography.bodySmall,
              color = if (state.authError != null) Color(0xFFDC2626) else Color(0xFF475569),
            )
          } else {
            Text(
              "Verified: ${state.signedInEmail.orEmpty()}",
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
                "Reset link: sarkarlepika888@gmail.com",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B),
              )
            }
          }
        }
      },
      confirmButton = {
        if (state.door == AdminDoor.AUTH_GATE) {
          Button(onClick = {
            showRecoveryDialog = false
            onGoogleSignIn()
          }) {
            Text("Verify")
          }
        } else {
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
