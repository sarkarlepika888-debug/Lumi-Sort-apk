package com.lumisort.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
 * A.N Lumi Sort Login Gate:
 * - First time ever (no cloud setup in Firestore): Google Sign-In with sarkarlepika888@gmail.com ONLY,
 *   then Create Admin Password + Hint Password.
 * - After setup (including after delete & reinstall): ONLY the single password box + Submit button.
 *   No Google button, no email field shown on screen.
 * - Forgot Password: Google Sign-In verification ONLY -> resets Admin Password + Hint.
 */
@Composable
fun PasswordDoorScreen(
  state: AdminUiState,
  onGoogleSignIn: () -> Unit,
  onForgotPasswordGoogleVerify: () -> Unit,
  onUnlock: (String) -> Unit,
  onHintUnlock: (String) -> Unit,
  onSetupAdmin: (adminPw: String, confirmPw: String, hint: String) -> Unit,
  onResetForgottenPassword: (adminPw: String, confirmPw: String, hint: String) -> Unit,
  onCancelForgotReset: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var password by remember { mutableStateOf("") }
  var confirmAdmin by remember { mutableStateOf("") }
  var hint by remember { mutableStateOf("") }
  var hintUnlockText by remember { mutableStateOf("") }
  var showHintBox by remember { mutableStateOf(false) }
  var showPw by remember { mutableStateOf(false) }

  val isAuthGate = state.door == AdminDoor.AUTH_GATE
  val isForgotReset = state.door == AdminDoor.FORGOT_RESET_GATE
  val isFirstTimeSetup = state.door == AdminDoor.PASSWORD_GATE && !state.isSecurityConfigured

  LaunchedEffect(state.door, isFirstTimeSetup) {
    password = ""
    confirmAdmin = ""
    hint = ""
    hintUnlockText = ""
    showHintBox = false
    showPw = false
  }

  fun submitCurrent() {
    if (state.isLoading) return
    when {
      isFirstTimeSetup -> onSetupAdmin(password, confirmAdmin, hint)
      isForgotReset -> onResetForgottenPassword(password, confirmAdmin, hint)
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
      when {
        isAuthGate -> {
          Text(
            text = "A.N Lumi Sort",
            color = Color(0xFF111827),
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = "First-time setup: verify your owner Google account (${AdminFirebase.OWNER_EMAIL}) to create your password.",
            color = Color(0xFF64748B),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(22.dp))
          Button(
            onClick = onGoogleSignIn,
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("google_signin_button"),
            shape = RoundedCornerShape(10.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = Color(0xFF2563EB),
                contentColor = Color.White,
              ),
          ) {
            if (state.isLoading) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
              Text("Sign in with Google", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
          }
          if (!state.authError.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
              text = state.authError,
              color = Color(0xFFDC2626),
              style = MaterialTheme.typography.bodySmall,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("auth_error_text"),
            )
          }
        }

        isFirstTimeSetup || isForgotReset -> {
          Text(
            text = if (isForgotReset) "Reset Password" else "Create Password",
            color = Color(0xFF111827),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text =
              if (isForgotReset) "Google verified! Set a new Admin Password and Hint Password."
              else "Google verified! Set your Admin Password and Hint Password. Next time, only the password box will appear.",
            color = Color(0xFF64748B),
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(18.dp))
          OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Admin Password") },
            placeholder = { Text("At least 4 characters", color = Color(0xFF94A3B8)) },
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
                imeAction = ImeAction.Next,
              ),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("door_password_input"),
          )
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = confirmAdmin,
            onValueChange = { confirmAdmin = it },
            label = { Text("Confirm Password") },
            visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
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
            label = { Text("Hint Password") },
            placeholder = { Text("Backup hint password", color = Color(0xFF94A3B8)) },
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
            modifier = Modifier.fillMaxWidth().testTag("optional_hint_input"),
          )
          Spacer(Modifier.height(16.dp))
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
              Text("Save & Enter", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
          }
          if (isForgotReset) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
              onClick = onCancelForgotReset,
              modifier = Modifier.fillMaxWidth().height(48.dp),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text("Cancel")
            }
          }
          if (!state.passwordError.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
              text = state.passwordError,
              color = Color(0xFFDC2626),
              style = MaterialTheme.typography.bodySmall,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("password_error_text"),
            )
          }
        }

        else -> {
          // Returning user (including after delete & reinstall when cloud setup exists):
          // ONLY the password box + Submit button. No Google button, no email field.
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
              Text("Submit", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
          }

          val errMsg = state.passwordError ?: state.authError
          if (!errMsg.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
              text = errMsg,
              color = Color(0xFFDC2626),
              style = MaterialTheme.typography.bodySmall,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("password_error_text"),
            )
          }

          if (state.hasWrongAttempt) {
            Spacer(Modifier.height(6.dp))
            TextButton(
              onClick = { showHintBox = !showHintBox },
              modifier = Modifier.testTag("open_hint_button"),
            ) {
              Text("Open Hint", color = Color(0xFF64748B), fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
                Text("Submit Hint", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
              }
            }
          }
        }
      }
    }

    // Hidden recovery dot in the bottom-right corner (no visible "Forgot password" text)
    if (!isAuthGate && !isFirstTimeSetup && !isForgotReset) {
      val interactionSource = remember { MutableInteractionSource() }
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(end = 6.dp, bottom = 6.dp)
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clickable(
              enabled = !state.isLoading,
              role = Role.Button,
              interactionSource = interactionSource,
              indication = null,
              onClick = onForgotPasswordGoogleVerify,
            )
            .semantics { contentDescription = "Recovery" }
            .testTag("hidden_recovery_dot"),
      ) {
        Box(
          modifier =
            Modifier.size(6.dp)
              .clip(CircleShape)
              .background(Color(0xFFE5E7EB))
        )
      }
    }
  }
}
