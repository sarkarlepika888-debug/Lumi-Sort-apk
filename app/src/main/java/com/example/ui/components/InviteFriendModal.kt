package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.ReferralConstants
import com.example.game.ReferralHelpers
import com.example.game.ReferralHistoryItem
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.ModalBgBottom
import com.example.ui.theme.ModalBgTop
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TextMuted

@Composable
fun InviteFriendModal(
  referralCode: String,
  referredByCode: String,
  inviteHistory: List<ReferralHistoryItem>,
  totalPointsEarned: Int,
  isLoadingHistory: Boolean,
  isSignedIn: Boolean,
  onApplyReferralCode: (String) -> Unit,
  onGoogleSignIn: () -> Unit,
  onToast: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scrollState = rememberScrollState()
  val personalLink = remember(referralCode) { ReferralHelpers.buildReferralLink(referralCode) }
  val shareMessage = remember(referralCode) { ReferralHelpers.buildShareMessage(referralCode) }
  var friendCodeInput by remember { mutableStateOf("") }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.fillMaxSize()
          .background(Color(0xE0040711))
          .safeDrawingPadding()
          .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 420.dp)
            .shadow(24.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(ModalBgTop, ModalBgBottom)))
            .border(1.dp, PanelBorder, RoundedCornerShape(24.dp))
            .padding(18.dp),
      ) {
        // Header Row
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF0EA5E9)))
                  ),
            ) {
              Icon(
                imageVector = Icons.Filled.Group,
                contentDescription = "Invite Friend",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text = "Invite Friend",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
              )
              Text(
                text = "Earn +${ReferralConstants.REWARD_POINTS} points per friend",
                color = GoldAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.testTag("invite_modal_close_button")
                .minimumInteractiveComponentSize()
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.09f))
                .border(1.dp, PanelBorder, CircleShape)
                .clickable(onClick = onDismiss),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close Invite Friend",
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(scrollState),
        ) {
          // Offer Text Banner
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF10B981).copy(alpha = 0.14f))
                .border(1.dp, EmeraldAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .padding(12.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CardGiftcard,
              contentDescription = "Offer reward",
              tint = GoldAccent,
              modifier = Modifier.size(28.dp),
            )
            Text(
              text = "Invite your friend. If your friend downloads the game from your link and completes Level 5, you will get 100 points.",
              color = Color.White,
              style = MaterialTheme.typography.bodySmall,
              fontSize = 13.sp,
              lineHeight = 18.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }

          if (!isSignedIn) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(Color(0xFF38BDF8).copy(alpha = 0.12f))
                  .border(1.dp, SkyAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                  .padding(12.dp),
            ) {
              Text(
                text = "Sign in with Google to activate automatic tracking & earn +100 points when friends reach Level 5.",
                color = Color.White,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
              )
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.testTag("invite_google_signin_button")
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF2563EB))))
                    .clickable(onClick = onGoogleSignIn)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
              ) {
                Text(
                  text = "Sign in with Google",
                  color = Color.White,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 13.sp,
                )
              }
            }
          }

          // Personal Invite Link + Copy Button
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, PanelBorder, RoundedCornerShape(16.dp))
                .padding(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Link,
                  contentDescription = null,
                  tint = SkyAccent,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "Your Personal Invite Link",
                  color = SkyAccent,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
              Text(
                text = "Code: $referralCode",
                color = GoldAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
              )
            }
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(Color(0xFF070C1A))
                  .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                  .padding(horizontal = 10.dp, vertical = 9.dp),
            ) {
              Text(
                text = personalLink,
                color = Color(0xFFE2E8F0),
                fontSize = 11.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
              modifier =
                Modifier.testTag("invite_copy_link_button")
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(Brush.horizontalGradient(listOf(EmeraldAccent, Color(0xFF059669))))
                  .clickable {
                    copyToClipboard(context, "LumiSort Invite Link", personalLink)
                    onToast("Invite link copied!")
                  }
                  .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Copy Link",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Copy Link",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
              )
            }
          }

          // Share Buttons: WhatsApp, Telegram, Instagram, Facebook
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = "Share with friends",
                color = TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
            }
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              InviteShareButton(
                label = "WhatsApp",
                bgColor = Color(0xFF16A34A),
                testTag = "invite_share_whatsapp",
                modifier = Modifier.weight(1f),
                onClick = { shareToApp(context, "com.whatsapp", shareMessage, "WhatsApp", onToast) },
              )
              InviteShareButton(
                label = "Telegram",
                bgColor = Color(0xFF0284C7),
                testTag = "invite_share_telegram",
                modifier = Modifier.weight(1f),
                onClick = {
                  shareToApp(
                    context = context,
                    targetPackage = "org.telegram.messenger",
                    message = shareMessage,
                    appName = "Telegram",
                    onToast = onToast,
                    fallbackWebUrl = "https://t.me/share/url?url=${Uri.encode(personalLink)}&text=${Uri.encode("Play LumiSort with me!")}",
                  )
                },
              )
            }
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              InviteShareButton(
                label = "Instagram",
                bgColor = Color(0xFFC026D3),
                testTag = "invite_share_instagram",
                modifier = Modifier.weight(1f),
                onClick = {
                  copyToClipboard(context, "LumiSort Invite Link", shareMessage)
                  shareToApp(
                    context = context,
                    targetPackage = "com.instagram.android",
                    message = shareMessage,
                    appName = "Instagram",
                    onToast = onToast,
                  )
                },
              )
              InviteShareButton(
                label = "Facebook",
                bgColor = Color(0xFF1D4ED8),
                testTag = "invite_share_facebook",
                modifier = Modifier.weight(1f),
                onClick = {
                  shareToApp(
                    context = context,
                    targetPackage = "com.facebook.katana",
                    message = shareMessage,
                    appName = "Facebook",
                    onToast = onToast,
                    fallbackWebUrl = "https://www.facebook.com/sharer/sharer.php?u=${Uri.encode(personalLink)}",
                  )
                },
              )
            }
          }

          // How It Works
          Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .border(1.dp, PanelBorder, RoundedCornerShape(16.dp))
                .padding(12.dp),
          ) {
            Text(
              text = "How it works",
              color = GoldAccent,
              fontSize = 13.sp,
              fontWeight = FontWeight.Black,
            )
            HowItWorksStep("Step 1: Share your invite link with your friend.")
            HowItWorksStep("Step 2: Your friend must open that link and download/install the game.")
            HowItWorksStep("Step 3: Your friend must complete Level 5 in the game.")
            HowItWorksStep("Step 4: After that, you will automatically receive 100 points.")
          }

          // Optional Apply Friend Code box (for APK installs without deep link)
          if (referredByCode.isNotBlank()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(EmeraldAccent.copy(alpha = 0.14f))
                  .border(1.dp, EmeraldAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                  .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = null,
                tint = EmeraldAccent,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Friend invite applied: $referredByCode",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
          } else {
            Column(
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(Color.White.copy(alpha = 0.04f))
                  .border(1.dp, PanelBorder, RoundedCornerShape(16.dp))
                  .padding(12.dp),
            ) {
              Text(
                text = "Have a friend's invite code or link?",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                OutlinedTextField(
                  value = friendCodeInput,
                  onValueChange = { friendCodeInput = it.take(120) },
                  singleLine = true,
                  placeholder = { Text("Paste code or link", fontSize = 12.sp) },
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedTextColor = Color.White,
                      unfocusedTextColor = Color.White,
                      focusedBorderColor = SkyAccent,
                      unfocusedBorderColor = PanelBorder,
                      focusedContainerColor = Color(0xFF070C1A),
                      unfocusedContainerColor = Color(0xFF070C1A),
                      focusedPlaceholderColor = TextMuted,
                      unfocusedPlaceholderColor = TextMuted,
                    ),
                  modifier = Modifier.testTag("invite_apply_code_input").weight(1f),
                )
                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier.testTag("invite_apply_code_button")
                      .heightIn(min = 50.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFEA580C))))
                      .clickable {
                        onApplyReferralCode(friendCodeInput)
                        friendCodeInput = ""
                      }
                      .padding(horizontal = 16.dp),
                ) {
                  Text(
                    text = "Apply",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                  )
                }
              }
            }
          }

          // Invite History Section
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, PanelBorder, RoundedCornerShape(16.dp))
                .padding(12.dp),
          ) {
            Text(
              text = "Invite History",
              color = Color.White,
              fontSize = 14.sp,
              fontWeight = FontWeight.Black,
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              InviteStatTile(
                label = "Friends Joined",
                value = "${inviteHistory.size}",
                valueColor = SkyAccent,
                modifier = Modifier.weight(1f),
              )
              InviteStatTile(
                label = "Points Earned",
                value = "$totalPointsEarned",
                valueColor = GoldAccent,
                modifier = Modifier.weight(1f),
              )
            }

            if (isLoadingHistory) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
              ) {
                CircularProgressIndicator(
                  color = SkyAccent,
                  strokeWidth = 2.5.dp,
                  modifier = Modifier.size(24.dp),
                )
              }
            } else if (inviteHistory.isEmpty()) {
              Text(
                text = "No friends joined from your link yet. Share your link to start earning 100 points per friend!",
                color = TextMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                inviteHistory.forEach { friend ->
                  InviteHistoryRow(item = friend)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HowItWorksStep(text: String) {
  Text(
    text = text,
    color = Color(0xFFE2E8F0),
    fontSize = 12.sp,
    lineHeight = 17.sp,
  )
}

@Composable
private fun InviteShareButton(
  label: String,
  bgColor: Color,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier.testTag(testTag)
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(bgColor)
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 10.dp),
  ) {
    Text(
      text = label,
      color = Color.White,
      fontSize = 13.sp,
      fontWeight = FontWeight.ExtraBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun InviteStatTile(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier.clip(RoundedCornerShape(12.dp))
        .background(Color(0xFF070C1A))
        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
        .padding(vertical = 10.dp, horizontal = 8.dp),
  ) {
    Text(text = label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    Spacer(modifier = Modifier.height(2.dp))
    Text(text = value, color = valueColor, fontSize = 20.sp, fontWeight = FontWeight.Black)
  }
}

@Composable
private fun InviteHistoryRow(item: ReferralHistoryItem) {
  val statusColor =
    when {
      item.rewardClaimed -> EmeraldAccent
      item.level5Completed -> GoldAccent
      else -> SkyAccent
    }
  val displayName =
    item.inviteeName.trim().ifBlank { ReferralHelpers.fallbackFriendName(item.inviteeUid) }
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(Color(0xFF0B1224))
        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
        .padding(horizontal = 10.dp, vertical = 9.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.weight(1f),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(32.dp)
            .clip(CircleShape)
            .background(statusColor.copy(alpha = 0.16f)),
      ) {
        Icon(
          imageVector = Icons.Filled.Person,
          contentDescription = null,
          tint = statusColor,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(
        text = displayName,
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Spacer(modifier = Modifier.width(8.dp))
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      modifier =
        Modifier.clip(RoundedCornerShape(999.dp))
          .background(statusColor.copy(alpha = 0.16f))
          .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
          .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
      Icon(
        imageVector =
          if (item.rewardClaimed || item.level5Completed) Icons.Filled.CheckCircle
          else Icons.Filled.HourglassTop,
        contentDescription = null,
        tint = statusColor,
        modifier = Modifier.size(12.dp),
      )
      Text(
        text = item.statusLabel,
        color = statusColor,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.ExtraBold,
      )
    }
  }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
  runCatching {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
  }
}

private fun shareToApp(
  context: Context,
  targetPackage: String,
  message: String,
  appName: String,
  onToast: (String) -> Unit,
  fallbackWebUrl: String? = null,
) {
  val directIntent =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, message)
      setPackage(targetPackage)
    }
  val launchedDirect =
    runCatching {
      context.startActivity(directIntent)
      true
    }.getOrDefault(false)
  if (launchedDirect) return

  if (!fallbackWebUrl.isNullOrBlank()) {
    val webLaunched =
      runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackWebUrl)))
        true
      }.getOrDefault(false)
    if (webLaunched) return
  }

  val chooserIntent =
    Intent.createChooser(
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
      },
      "Share via $appName",
    )
  runCatching { context.startActivity(chooserIntent) }
    .onFailure { onToast("Could not open $appName") }
}
