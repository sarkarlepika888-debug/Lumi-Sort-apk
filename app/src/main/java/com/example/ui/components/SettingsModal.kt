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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextOverflow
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
  signedInEmail: String? = null,
  isLoadingAuth: Boolean = false,
  onGoogleSignIn: () -> Unit = {},
  onGoogleSignOut: () -> Unit = {},
  onSaveProfile: (name: String, avatar: PlayerAvatar) -> Unit,
  onToggleSound: () -> Unit,
  onDismiss: () -> Unit,
) {
  var nameInput by remember(currentName) { mutableStateOf(currentName) }
  var selectedAvatar by remember(currentAvatar) { mutableStateOf(currentAvatar) }
  var isEditingName by remember { mutableStateOf(false) }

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
      // Decorative sparkles & soft pastel hearts matching Screenshot 2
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
        // Subtle Top-Right Close Button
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

        // Top White Pill Profile Card (matches Screenshot 2)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier =
            Modifier.fillMaxWidth()
              .shadow(10.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x339333EA))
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
                text = "Tap to customize your profile",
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

        // Heading: "Choose Your Avatar"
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

        Spacer(modifier = Modifier.height(14.dp))

        // 3 + 2 Cute Avatar Grid (Panda, Cat, Rabbit / Bear, Fox)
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
              .shadow(4.dp, RoundedCornerShape(16.dp))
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

        Spacer(modifier = Modifier.height(10.dp))

        // Cloud Google Account Row
        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.fillMaxWidth()
              .shadow(4.dp, RoundedCornerShape(16.dp))
              .clip(RoundedCornerShape(16.dp))
              .background(Color.White)
              .border(1.dp, Color(0xFFE9E2FC), RoundedCornerShape(16.dp))
              .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Filled.CloudDone,
              contentDescription = "Cloud Sync",
              tint = if (signedInEmail != null) Color(0xFF10B981) else Color(0xFF6366F1),
              modifier = Modifier.size(22.dp),
            )
            Column {
              Text(
                text = if (signedInEmail != null) "Cloud Synced" else "Google Cloud Sync",
                color = Color(0xFF3B1947),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = signedInEmail ?: "Sign in to sync leaderboard & rewards",
                color = Color(0xFF7E7196),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.testTag("settings_google_auth_button")
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                  if (signedInEmail != null) Color(0xFFFEE2E2) else Color(0xFFEDE9FE)
                )
                .clickable(enabled = !isLoadingAuth) {
                  if (signedInEmail != null) onGoogleSignOut() else onGoogleSignIn()
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            if (isLoadingAuth) {
              CircularProgressIndicator(
                color = Color(0xFF6D28D9),
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
              )
            } else {
              Text(
                text = if (signedInEmail != null) "Sign Out" else "Sign In",
                color = if (signedInEmail != null) Color(0xFFB91C1C) else Color(0xFF6D28D9),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Confirm Gradient Pill Button ("Confirm ❤" matching Screenshot 2)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
          modifier =
            Modifier.testTag("settings_save_button")
              .widthIn(min = 210.dp)
              .heightIn(min = 50.dp)
              .shadow(10.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x4D6366F1))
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
        .shadow(
          elevation = if (selected) 8.dp else 4.dp,
          shape = RoundedCornerShape(18.dp),
          ambientColor = if (selected) Color(0x4D3B82F6) else Color(0x1F6366F1),
        )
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
