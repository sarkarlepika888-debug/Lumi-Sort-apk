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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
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
 * Exact 1:1 parity with the working Web Admin Panel (admin/index.html):
 * - Same "LS" gradient logo (#2563EB -> #7C3AED), colors (#FFFFFF, #111827, #D1D5DB, #DC2626, #334155, #64748B).
 * - Password boxes ALWAYS show dots (••••) by default with a CROSSED eye icon (VisibilityOff).
 *   Tapping the eye opens it (Visibility) and shows plain text.
 * - NO visible "Forgot password?" text anywhere.
 * - Recovery ONLY via the tiny faint '.' dot in the bottom-right corner -> Recovery modal.
 * - Wrong password shows "Wrong Password" + "Open Hint" button.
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
  var showConfirmPw by remember { mutableStateOf(false) }
  var showHintPw by remember { mutableStateOf(false) }
  var showRecoveryModal by remember { mutableStateOf(false) }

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
    showConfirmPw = false
    showHintPw = false
    showRecoveryModal = false
  }

  fun submitCurrent() {
    if (state.isLoading) return
    when {
      isFirstTimeSetup -> onSetupAdmin(password, confirmAdmin, hint)
      isForgotReset -> onResetForgottenPassword(password, confirmAdmin, hint)
      else -> onUnlock(password)
    }
  }

  val pwFieldColors =
    OutlinedTextFieldDefaults.colors(
      focusedContainerColor = Color.White,
      unfocusedContainerColor = Color.White,
      focusedBorderColor = Color(0xFF2563EB),
      unfocusedBorderColor = Color(0xFFD1D5DB),
      focusedTextColor = Color(0xFF111827),
      unfocusedTextColor = Color(0xFF111827),
      cursorColor = Color(0xFF111827),
    )

  Box(
    modifier = modifier.fillMaxSize().background(Color.White),
  ) {
    Column(
      modifier =
        Modifier.align(Alignment.Center)
          .fillMaxWidth()
          .widthIn(max = 360.dp)
          .padding(horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      when {
        isAuthGate -> {
          Surface(
            color = Color.White,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 4.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              LumiSortBadgeLogo()
              Spacer(Modifier.height(14.dp))
              Text(
                text = "First-Time Setup",
                color = Color(0xFF0F172A),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = "Sign in once with your Gmail account. Next time onwards, only your password will be asked.",
                color = Color(0xFF64748B),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
              )
              if (!state.authError.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .background(Color(0xFFFEF2F2))
                      .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                  Text(
                    text = state.authError,
                    color = Color(0xFFB91C1C),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("auth_error_text"),
                  )
                }
              }
              Spacer(Modifier.height(18.dp))
              Button(
                onClick = onGoogleSignIn,
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("google_signin_button"),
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
                  Text("Continue with Gmail", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
              }
            }
          }
        }

        isFirstTimeSetup || isForgotReset -> {
          LumiSortBadgeLogo()
          Spacer(Modifier.height(12.dp))
          Text(
            text = if (isForgotReset) "Reset Password" else "Create Password",
            color = Color(0xFF0F172A),
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text =
              if (isForgotReset) "Owner Gmail verified. Set a new Admin Password and Hint Password."
              else "Owner Gmail verified. Set your Admin Password and Hint. Next time, only the password box will appear.",
            color = Color(0xFF64748B),
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(16.dp))
          OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Admin Password") },
            placeholder = { Text("Enter Password", color = Color(0xFF94A3B8)) },
            visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation('\u2022'),
            trailingIcon = {
              IconButton(
                onClick = { showPw = !showPw },
                modifier = Modifier.testTag("toggle_password_visibility"),
              ) {
                Icon(
                  imageVector = if (showPw) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                  contentDescription = if (showPw) "Hide password" else "Show password",
                  tint = Color(0xFF64748B),
                )
              }
            },
            keyboardOptions =
              KeyboardOptions(
                keyboardType = KeyboardType.Password,
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next,
              ),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = pwFieldColors,
            modifier = Modifier.fillMaxWidth().testTag("door_password_input"),
          )
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = confirmAdmin,
            onValueChange = { confirmAdmin = it },
            label = { Text("Confirm Password") },
            placeholder = { Text("Confirm Password", color = Color(0xFF94A3B8)) },
            visualTransformation = if (showConfirmPw) VisualTransformation.None else PasswordVisualTransformation('\u2022'),
            trailingIcon = {
              IconButton(
                onClick = { showConfirmPw = !showConfirmPw },
                modifier = Modifier.testTag("toggle_confirm_visibility"),
              ) {
                Icon(
                  imageVector = if (showConfirmPw) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                  contentDescription = if (showConfirmPw) "Hide password" else "Show password",
                  tint = Color(0xFF64748B),
                )
              }
            },
            keyboardOptions =
              KeyboardOptions(
                keyboardType = KeyboardType.Password,
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next,
              ),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = pwFieldColors,
            modifier = Modifier.fillMaxWidth().testTag("confirm_admin_password_input"),
          )
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = hint,
            onValueChange = { hint = it },
            label = { Text("Hint (optional)") },
            placeholder = { Text("Hint (optional)", color = Color(0xFF94A3B8)) },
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
            colors = pwFieldColors,
            modifier = Modifier.fillMaxWidth().testTag("optional_hint_input"),
          )
          Spacer(Modifier.height(14.dp))
          Button(
            onClick = { submitCurrent() },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("unlock_button"),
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
              Text("Save & Enter", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("password_error_text"),
            )
          }
        }

        else -> {
          // Exact Web Admin Panel Password Door:
          // LS logo + Admin Password box (dots ••••, crossed eye when hidden) + Submit button (#111827).
          // Open Hint appears ONLY after a wrong attempt. NO visible "Forgot password?" text.
          LumiSortBadgeLogo()
          Spacer(Modifier.height(12.dp))
          Text(
            text = "A.N Lumi Sort",
            color = Color(0xFF0F172A),
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
          )
          Spacer(Modifier.height(16.dp))
          OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Admin Password") },
            placeholder = { Text("Enter Password", color = Color(0xFF94A3B8)) },
            visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation('\u2022'),
            trailingIcon = {
              IconButton(
                onClick = { showPw = !showPw },
                modifier = Modifier.testTag("toggle_password_visibility"),
              ) {
                Icon(
                  imageVector = if (showPw) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                  contentDescription = if (showPw) "Hide password" else "Show password",
                  tint = Color(0xFF64748B),
                )
              }
            },
            keyboardOptions =
              KeyboardOptions(
                keyboardType = KeyboardType.Password,
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
              ),
            keyboardActions = KeyboardActions(onDone = { submitCurrent() }),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = pwFieldColors,
            modifier = Modifier.fillMaxWidth().testTag("door_password_input"),
          )
          Spacer(Modifier.height(12.dp))
          Button(
            onClick = { submitCurrent() },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("unlock_button"),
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
              Text("Submit", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
          }

          val errMsg = state.passwordError ?: state.authError
          if (!errMsg.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
              text = errMsg,
              color = Color(0xFFDC2626),
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("password_error_text"),
            )
          }

          if (state.hasWrongAttempt) {
            Spacer(Modifier.height(8.dp))
            TextButton(
              onClick = { showHintBox = !showHintBox },
              modifier = Modifier.testTag("open_hint_button"),
            ) {
              Text(
                "Open Hint",
                color = Color(0xFF64748B),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
            if (showHintBox) {
              Spacer(Modifier.height(4.dp))
              OutlinedTextField(
                value = hintUnlockText,
                onValueChange = { hintUnlockText = it },
                placeholder = { Text("Enter Hint", color = Color(0xFF94A3B8)) },
                visualTransformation = if (showHintPw) VisualTransformation.None else PasswordVisualTransformation('\u2022'),
                trailingIcon = {
                  IconButton(
                    onClick = { showHintPw = !showHintPw },
                    modifier = Modifier.testTag("toggle_hint_visibility"),
                  ) {
                    Icon(
                      imageVector = if (showHintPw) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                      contentDescription = if (showHintPw) "Hide hint" else "Show hint",
                      tint = Color(0xFF64748B),
                    )
                  }
                },
                keyboardOptions =
                  KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                  ),
                keyboardActions = KeyboardActions(onDone = { onHintUnlock(hintUnlockText) }),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = pwFieldColors,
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
      }
    }

    // Tiny hidden '.' dot in bottom-right corner — matches Web Admin Panel (#CBD5E1)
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
              onClick = { showRecoveryModal = true },
            )
            .semantics { contentDescription = "Recovery" }
            .testTag("hidden_recovery_dot"),
      ) {
        Text(
          text = ".",
          color = Color(0xFFCBD5E1),
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold,
          lineHeight = 22.sp,
        )
      }
    }
  }

  // Exact Web Recovery modal opened ONLY by the tiny '.' dot in bottom-right corner
  if (showRecoveryModal) {
    AlertDialog(
      onDismissRequest = { showRecoveryModal = false },
      containerColor = Color.White,
      title = {
        Text("Recovery", fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
      },
      text = {
        Text(
          "Owner recovery email: ${AdminFirebase.OWNER_EMAIL}",
          color = Color(0xFF64748B),
          fontSize = 13.sp,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showRecoveryModal = false
            onForgotPasswordGoogleVerify()
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
          modifier = Modifier.testTag("recovery_verify_button"),
        ) {
          Text("Verify Owner Account", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showRecoveryModal = false }) {
          Text("Close", color = Color(0xFF475569))
        }
      },
    )
  }
}

@Composable
private fun LumiSortBadgeLogo() {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.size(48.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(
          Brush.linearGradient(
            colors = listOf(Color(0xFF2563EB), Color(0xFF7C3AED))
          )
        ),
  ) {
    Text(
      text = "LS",
      color = Color.White,
      fontSize = 17.sp,
      fontWeight = FontWeight.ExtraBold,
    )
  }
}
