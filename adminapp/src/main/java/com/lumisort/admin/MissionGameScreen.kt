package com.lumisort.admin

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun MissionGameScreen(
  onLock: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onLock() }
  val context = LocalContext.current
  val prefs = remember { context.getSharedPreferences("mission_game_prefs", Context.MODE_PRIVATE) }

  var playing by remember { mutableStateOf(false) }
  var finished by remember { mutableStateOf(false) }
  var level by remember { mutableIntStateOf(1) }
  var score by remember { mutableIntStateOf(0) }
  var combo by remember { mutableIntStateOf(0) }
  var highScore by remember { mutableIntStateOf(prefs.getInt("high_score", 0)) }
  var timeLeft by remember { mutableIntStateOf(25) }
  var targetX by remember { mutableFloatStateOf(0.45f) }
  var targetY by remember { mutableFloatStateOf(0.45f) }
  var isBonus by remember { mutableStateOf(false) }

  fun randomizeTarget() {
    targetX = 0.08f + Random.nextFloat() * 0.72f
    targetY = 0.08f + Random.nextFloat() * 0.72f
    isBonus = Random.nextFloat() > 0.78f
  }

  LaunchedEffect(playing) {
    if (!playing) return@LaunchedEffect
    while (playing && timeLeft > 0) {
      delay(1000)
      timeLeft -= 1
      if (timeLeft <= 0) {
        playing = false
        finished = true
        if (score > highScore) {
          highScore = score
          prefs.edit().putInt("high_score", highScore).apply()
        }
      }
    }
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF2E1065), Color(0xFF0F172A)))
        )
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          "My Mission Game",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.ExtraBold,
          color = Color.White,
        )
        Text(
          "Tap glowing stars before time runs out!",
          style = MaterialTheme.typography.bodySmall,
          color = Color(0xFFC4B5FD),
        )
      }
      IconButton(
        onClick = onLock,
        modifier = Modifier.testTag("mission_lock_button"),
      ) {
        Icon(Icons.Default.Lock, contentDescription = "Lock and return", tint = Color.White)
      }
    }

    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = Color(0x33FFFFFF)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        MissionStat("LEVEL", "$level", Color(0xFFFDE047))
        MissionStat("SCORE", "$score", Color(0xFF6EE7B7))
        MissionStat("BEST", "$highScore", Color(0xFF93C5FD))
        MissionStat("TIME", "${timeLeft}s", if (timeLeft <= 5) Color(0xFFFCA5A5) else Color.White)
      }
    }

    BoxWithConstraints(
      modifier =
        Modifier.fillMaxWidth()
          .weight(1f)
          .clip(RoundedCornerShape(24.dp))
          .background(
            Brush.radialGradient(listOf(Color(0xFF3B0764), Color(0xFF0B1120)))
          )
    ) {
      val boardW = constraints.maxWidth.toFloat()
      val boardH = constraints.maxHeight.toFloat()

      if (playing) {
        val orbSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 64.dp.toPx() }
        val px = ((boardW - orbSizePx) * targetX).coerceAtLeast(0f).roundToInt()
        val py = ((boardH - orbSizePx) * targetY).coerceAtLeast(0f).roundToInt()

        Surface(
          shape = CircleShape,
          color = if (isBonus) Color(0xFF38BDF8) else Color(0xFFFACC15),
          shadowElevation = 12.dp,
          modifier =
            Modifier.offset { IntOffset(px, py) }
              .size(64.dp)
              .clip(CircleShape)
              .clickable {
                combo += 1
                val gain = (if (isBonus) 25 else 10) * (1 + (combo / 5))
                score += gain
                level = 1 + (score / 100)
                if (isBonus) timeLeft = (timeLeft + 1).coerceAtMost(45)
                randomizeTarget()
              }
              .testTag("mission_star_target"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.Star,
              contentDescription = "Mission star target",
              tint = Color(0xFF1E1B4B),
              modifier = Modifier.size(34.dp),
            )
          }
        }
      } else {
        Column(
          modifier = Modifier.align(Alignment.Center).padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            Icons.Default.Star,
            contentDescription = null,
            tint = Color(0xFFFACC15),
            modifier = Modifier.size(56.dp),
          )
          Text(
            text = if (finished) "Mission Complete!" else "Ready for Mission?",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
          )
          Text(
            text =
              if (finished) "Final Score: $score  •  Level $level"
              else "Gold star = +10 pts • Blue star = +25 pts + 1s",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFE2E8F0),
          )
        }
      }
    }

    Button(
      onClick = {
        score = 0
        level = 1
        combo = 0
        timeLeft = 25
        finished = false
        randomizeTarget()
        playing = true
      },
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("mission_start_button"),
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
    ) {
      Text(
        text = if (playing) "Restart Mission" else if (finished) "Play Again" else "Start Mission",
        fontWeight = FontWeight.ExtraBold,
      )
    }
    Spacer(Modifier.height(4.dp))
  }
}

@Composable
private fun MissionStat(label: String, value: String, color: Color) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1), fontWeight = FontWeight.Bold)
    Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.ExtraBold)
  }
}
