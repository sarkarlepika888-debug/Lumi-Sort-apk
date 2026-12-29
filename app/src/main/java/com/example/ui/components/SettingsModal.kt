package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.GameConstants
import com.example.game.PlayerAvatar

@Composable
fun SettingsModal(
  currentName: String,
  currentAvatar: PlayerAvatar,
  soundOn: Boolean,
  notificationsOn: Boolean = false,
  notificationsSubscribed: Boolean = false,
  signedInEmail: String? = null,
  pendingCloudSync: Boolean = false,
  isCloudSyncing: Boolean = false,
  isAdminVerified: Boolean = false,
  currentLevel: Int = 1,
  ownerPinnedLevel: Int? = null,
  onSaveProfile: (name: String, avatar: PlayerAvatar) -> Unit,
  onToggleSound: () -> Unit,
  onTurnOnNotifications: () -> Unit = {},
  onGoogleSignIn: () -> Unit = {},
  onSignOut: () -> Unit = {},
  onSyncNow: () -> Unit = {},
  onOpenInviteFriend: () -> Unit = {},
  onApplyOwnerLevel: (Int) -> Unit = {},
  onPlayOwnerPinnedLevel: () -> Unit = {},
  onDismiss: () -> Unit,
) {
  var nameInput by remember(currentName) { mutableStateOf(currentName) }
  var selectedAvatar by remember(currentAvatar) { mutableStateOf(currentAvatar) }
  var isEditingName by remember { mutableStateOf(false) }
  var adminLevelInput by remember(currentLevel) { mutableStateOf(currentLevel.coerceIn(1, GameConstants.TOTAL_LEVELS).toString()) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(Color(0xFFF3ECFD), Color(0xFFECE2FC), Color(0xFFF6F1FE))
            )
          )
          .safeDrawingPadding(),
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val pink = Color(0xFFF9A8D4).copy(alpha = 0.55f)
        val lavender = Color(0xFFC4B5FD).copy(alpha = 0.5f)
        drawCircle(pink, radius = 9f, center = Offset(w * 0.08f, h * 0.25f))
        drawCircle(lavender, radius = 7f, center = Offset(w * 0.92f, h * 0.24f))
        drawCircle(pink, radius = 10f, center = Offset(w * 0.1f, h * 0.58f))
        drawCircle(lavender, radius = 8f, center = Offset(w * 0.91f, h * 0.62f))
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 500.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
      ) {
        Row(
          horizontalArrangement = Arrangement.End,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.testTag("settings_close_button")
                .minimumInteractiveComponentSize()
                .size(38.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onDismiss),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close Profile Settings",
              tint = Color(0xFF475569),
              modifier = Modifier.size(18.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Top Profile Card — name and preset avatar only
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier =
            Modifier.fillMaxWidth()
              .shadow(6.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x289333EA))
              .clip(RoundedCornerShape(26.dp))
              .background(Color.White)
              .border(1.dp, Color(0xFFE9E2FC), RoundedCornerShape(26.dp))
              .clickable { isEditingName = !isEditingName }
              .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            Image(
              painter = painterResource(id = selectedAvatar.drawableRes),
              contentDescription = selectedAvatar.displayName,
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.size(58.dp)
                  .clip(CircleShape)
                  .border(2.dp, Color(0xFFD8CCFA), CircleShape),
            )
            Column {
              Text(
                text = nameInput.trim().ifBlank { currentName },
                color = Color(0xFF5B234F),
                fontSize = 23.sp,
                fontWeight = FontWeight.Black,
              )
              Text(
                text = "Tap to edit name",
                color = Color(0xFF9486A8),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.testTag("settings_edit_name_toggle")
                .minimumInteractiveComponentSize()
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFFF3EEFD))
                .border(1.dp, Color(0xFFE4DAFC), CircleShape)
                .clickable { isEditingName = !isEditingName },
          ) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = "Customize Name",
              tint = Color(0xFF8B5CF6),
              modifier = Modifier.size(20.dp),
            )
          }
        }

        // Expandable Custom Name + Random Dice Bar
        AnimatedVisibility(visible = isEditingName) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
              Modifier.fillMaxWidth()
                .padding(top = 10.dp)
                .shadow(4.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .padding(horizontal = 12.dp, vertical = 10.dp),
          ) {
            OutlinedTextField(
              value = nameInput,
              onValueChange = { nameInput = it.take(18) },
              singleLine = true,
              label = { Text("Player Name", fontSize = 12.sp) },
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedTextColor = Color(0xFF3B1947),
                  unfocusedTextColor = Color(0xFF3B1947),
                  focusedBorderColor = Color(0xFF8B5CF6),
                  unfocusedBorderColor = Color(0xFFD8CCFA),
                  focusedLabelColor = Color(0xFF7C3AED),
                  unfocusedLabelColor = Color(0xFF9486A8),
                ),
              modifier = Modifier.weight(1f).testTag("settings_name_input"),
            )

            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.testTag("settings_random_name_button")
                  .minimumInteractiveComponentSize()
                  .size(48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(Color(0xFFF3EEFD))
                  .border(1.dp, Color(0xFFD8CCFA), RoundedCornerShape(14.dp))
                  .clickable { nameInput = GameConstants.generateRandomPlayerName() },
            ) {
              Icon(
                imageVector = Icons.Filled.Casino,
                contentDescription = "Generate Random Name",
                tint = Color(0xFF7C3AED),
                modifier = Modifier.size(24.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "✦ ",
            color = Color(0xFFF472B6),
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
          )
          Text(
            text = "Choose Your Avatar",
            color = Color(0xFF5B234F),
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
          )
          Text(
            text = " ✦",
            color = Color(0xFFF472B6),
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val firstRow = remember { listOf(PlayerAvatar.PANDA, PlayerAvatar.CAT, PlayerAvatar.RABBIT) }
        val secondRow = remember { listOf(PlayerAvatar.BEAR, PlayerAvatar.FOX) }

        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          firstRow.forEach { avatar ->
            AvatarOptionCard(
              avatar = avatar,
              selected = avatar == selectedAvatar,
              onClick = { selectedAvatar = avatar },
              modifier = Modifier.weight(1f),
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Spacer(modifier = Modifier.weight(0.35f))
          secondRow.forEach { avatar ->
            AvatarOptionCard(
              avatar = avatar,
              selected = avatar == selectedAvatar,
              onClick = { selectedAvatar = avatar },
              modifier = Modifier.weight(1f),
            )
          }
          Spacer(modifier = Modifier.weight(0.35f))
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Compact Game Sound Pill Toggle
        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.fillMaxWidth()
              .shadow(3.dp, RoundedCornerShape(16.dp))
              .clip(RoundedCornerShape(16.dp))
              .background(Color.White)
              .border(1.dp, Color(0xFFE9E2FC), RoundedCornerShape(16.dp))
              .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector =
                if (soundOn) Icons.AutoMirrored.Filled.VolumeUp
                else Icons.AutoMirrored.Filled.VolumeOff,
              contentDescription = "Sound Toggle",
              tint = Color(0xFF6D28D9),
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = "Game Sound",
              color = Color(0xFF3B1947),
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
            )
          }
          Switch(
            checked = soundOn,
            onCheckedChange = { onToggleSound() },
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF8B5CF6),
              ),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Push Notifications Card with Turn On button + live status
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier =
            Modifier.fillMaxWidth()
              .shadow(3.dp, RoundedCornerShape(16.dp))
              .clip(RoundedCornerShape(16.dp))
              .background(Color.White)
              .border(1.dp, Color(0xFFE9E2FC), RoundedCornerShape(16.dp))
              .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(
              imageVector =
                if (notificationsOn && notificationsSubscribed) Icons.Filled.NotificationsActive
                else Icons.Filled.NotificationsOff,
              contentDescription = "Push Notifications Status",
              tint =
                if (notificationsOn && notificationsSubscribed) Color(0xFF10B981)
                else Color(0xFFD97706),
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Push Notifications",
                color = Color(0xFF3B1947),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  "Notifications: ${if (notificationsOn) "ON" else "OFF"}, Subscribed: ${if (notificationsSubscribed) "YES" else "NO"}",
                color =
                  if (notificationsOn && notificationsSubscribed) Color(0xFF047857)
                  else Color(0xFF64748B),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("settings_notifications_status_text"),
              )
            }
          }
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.testTag("settings_turn_on_notifications_button")
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                  if (notificationsOn && notificationsSubscribed) Color(0xFFECFDF5)
                  else Color(0xFF7C3AED)
                )
                .border(
                  1.dp,
                  if (notificationsOn && notificationsSubscribed) Color(0xFFA7F3D0)
                  else Color(0xFF6D28D9),
                  RoundedCornerShape(12.dp),
                )
                .clickable(onClick = onTurnOnNotifications)
                .padding(horizontal = 14.dp, vertical = 10.dp),
          ) {
            Text(
              text = "Turn On Notifications",
              color =
                if (notificationsOn && notificationsSubscribed) Color(0xFF047857)
                else Color.White,
              fontSize = 13.sp,
              fontWeight = FontWeight.ExtraBold,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Cloud Save & Google Sign-In Card
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier =
            Modifier.fillMaxWidth()
              .shadow(3.dp, RoundedCornerShape(16.dp))
              .clip(RoundedCornerShape(16.dp))
              .background(Color.White)
              .border(1.dp, Color(0xFFE9E2FC), RoundedCornerShape(16.dp))
              .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
          val isSignedIn = !signedInEmail.isNullOrBlank()
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(
              imageVector =
                when {
                  !isSignedIn -> Icons.Filled.CloudOff
                  isCloudSyncing || pendingCloudSync -> Icons.Filled.CloudSync
                  else -> Icons.Filled.CloudDone
                },
              contentDescription = "Cloud Save Status",
              tint =
                when {
                  !isSignedIn -> Color(0xFF94A3B8)
                  isCloudSyncing || pendingCloudSync -> Color(0xFFD97706)
                  else -> Color(0xFF10B981)
                },
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isSignedIn) "Cloud Save Active" else "Cloud Save (Not Signed In)",
                color = Color(0xFF3B1947),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  when {
                    !isSignedIn -> "Sign in with Google to save & restore progress after reinstall"
                    isCloudSyncing -> "Syncing with cloud..."
                    pendingCloudSync -> "Saved locally ($signedInEmail) • waiting for sync"
                    else -> "Backed up as $signedInEmail"
                  },
                color = Color(0xFF64748B),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }
          if (!isSignedIn) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.testTag("settings_google_signin_button")
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color(0xFF4F46E5))
                  .clickable(onClick = onGoogleSignIn)
                  .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
              Text(
                text = "Sign in with Google",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          } else {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.testTag("settings_cloud_sync_button")
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFECFDF5))
                    .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(12.dp))
                    .clickable(onClick = onSyncNow),
              ) {
                Text(
                  text = "Sync Now",
                  color = Color(0xFF047857),
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.testTag("settings_signout_button")
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
                    .clickable(onClick = onSignOut),
              ) {
                Text(
                  text = "Sign Out",
                  color = Color(0xFF475569),
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Refer / Invite Friends Button inside Menu / Profile
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier =
            Modifier.fillMaxWidth()
              .testTag("settings_invite_friends_button")
              .shadow(3.dp, RoundedCornerShape(16.dp))
              .clip(RoundedCornerShape(16.dp))
              .background(
                Brush.horizontalGradient(listOf(Color(0xFFEEF2FF), Color(0xFFF5F3FF)))
              )
              .border(1.dp, Color(0xFFC7D2FE), RoundedCornerShape(16.dp))
              .clickable {
                onDismiss()
                onOpenInviteFriend()
              }
              .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF4F46E5)),
          ) {
            Icon(
              imageVector = Icons.Filled.GroupAdd,
              contentDescription = "Refer / Invite Friends",
              tint = Color.White,
              modifier = Modifier.size(22.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Refer / Invite Friends",
              color = Color(0xFF312E81),
              fontSize = 14.sp,
              fontWeight = FontWeight.ExtraBold,
            )
            Text(
              text = "Copy or share your personal referral link & earn rewards",
              color = Color(0xFF4338CA),
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
            )
          }
        }

        if (isAdminVerified) {
          Spacer(modifier = Modifier.height(12.dp))
          val pickedLevel = (adminLevelInput.toIntOrNull() ?: currentLevel).coerceIn(1, GameConstants.TOTAL_LEVELS)
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
              Modifier.fillMaxWidth()
                .testTag("owner_level_manage_card")
                .shadow(3.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFFAF5FF))
                .border(1.dp, Color(0xFFD8B4FE), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
          ) {
            Text(
              text = "Level Manage (Owner Only)",
              color = Color(0xFF581C87),
              fontSize = 14.sp,
              fontWeight = FontWeight.Black,
            )
            Text(
              text = "Choose any level (1–100) to play & test. Other players are never affected.",
              color = Color(0xFF6B21A8),
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
            )
            if (ownerPinnedLevel != null) {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.testTag("owner_pinned_level_menu_button")
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                      Brush.horizontalGradient(listOf(Color(0xFF4F46E5), Color(0xFF7C3AED)))
                    )
                    .border(1.dp, Color(0xFFC4B5FD), RoundedCornerShape(12.dp))
                    .clickable(onClick = onPlayOwnerPinnedLevel)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
              ) {
                Text(
                  text = "Play Pinned Level #$ownerPinnedLevel (Replay Anytime)",
                  color = Color.White,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.ExtraBold,
                )
              }
            }
            OutlinedTextField(
              value = adminLevelInput,
              onValueChange = { adminLevelInput = it.filter(Char::isDigit).take(3) },
              singleLine = true,
              label = { Text("Level (1–100)", fontSize = 12.sp) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedTextColor = Color(0xFF3B1947),
                  unfocusedTextColor = Color(0xFF3B1947),
                  focusedBorderColor = Color(0xFF7C3AED),
                  unfocusedBorderColor = Color(0xFFD8B4FE),
                ),
              modifier = Modifier.fillMaxWidth().testTag("owner_level_manage_input"),
            )
            Slider(
              value = pickedLevel.toFloat(),
              onValueChange = { adminLevelInput = it.toInt().coerceIn(1, GameConstants.TOTAL_LEVELS).toString() },
              valueRange = 1f..GameConstants.TOTAL_LEVELS.toFloat(),
              colors =
                SliderDefaults.colors(
                  thumbColor = Color(0xFF7C3AED),
                  activeTrackColor = Color(0xFF7C3AED),
                ),
              modifier = Modifier.fillMaxWidth().testTag("owner_level_manage_slider"),
            )
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.testTag("owner_level_manage_confirm")
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color(0xFF7C3AED))
                  .clickable {
                    onApplyOwnerLevel((adminLevelInput.toIntOrNull() ?: 1).coerceIn(1, GameConstants.TOTAL_LEVELS))
                  }
                  .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
              Text(
                text = "Confirm Level $pickedLevel",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Confirm Gradient Pill Button
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
          modifier =
            Modifier.testTag("settings_save_button")
              .widthIn(min = 210.dp)
              .heightIn(min = 50.dp)
              .shadow(6.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x406366F1))
              .clip(RoundedCornerShape(999.dp))
              .background(
                Brush.horizontalGradient(listOf(Color(0xFF60A5FA), Color(0xFF9381FF)))
              )
              .clickable {
                val clean = nameInput.trim().ifBlank { currentName }
                onSaveProfile(clean, selectedAvatar)
              }
              .padding(horizontal = 28.dp, vertical = 12.dp),
        ) {
          Text(
            text = "Confirm",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(16.dp),
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }
}

@Composable
private fun AvatarOptionCard(
  avatar: PlayerAvatar,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .aspectRatio(1f)
        .testTag("settings_avatar_${avatar.id}")
        .clip(RoundedCornerShape(18.dp))
        .background(if (selected) Color(0xFFEAF3FF) else Color.White)
        .border(
          width = if (selected) 2.5.dp else 1.dp,
          color = if (selected) Color(0xFF3B82F6) else Color(0xFFE7DFFA),
          shape = RoundedCornerShape(18.dp),
        )
        .clickable(onClick = onClick)
        .padding(8.dp),
  ) {
    Image(
      painter = painterResource(id = avatar.drawableRes),
      contentDescription = avatar.displayName,
      contentScale = ContentScale.Fit,
      modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
    )

    if (selected) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.align(Alignment.TopEnd)
            .size(22.dp)
            .clip(CircleShape)
            .background(Color(0xFF2563EB))
            .border(1.5.dp, Color.White, CircleShape),
      ) {
        Icon(
          imageVector = Icons.Filled.Check,
          contentDescription = "Selected",
          tint = Color.White,
          modifier = Modifier.size(13.dp),
        )
      }
    } else {
      Box(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .size(20.dp)
            .clip(CircleShape)
            .border(1.5.dp, Color(0xFFD6CCF7), CircleShape)
      )
    }
  }
}
