package com.example.cloud

import android.content.Context
import android.util.Log
import com.example.R
import com.example.game.AdminConfig
import com.example.game.CloudLeaderboardPlayer
import com.example.game.GameConstants
import com.example.game.PlayerAvatar
import com.example.game.SavedProgress
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

fun handleFirestoreError(
  exception: Throwable,
  operationType: OperationType,
  path: String?,
): String {
  val causes = generateSequence(exception) { it.cause }
  val rootError =
    causes.firstOrNull { it is FirebaseFirestoreException }
      ?: causes.firstOrNull { it !is CancellationException }
      ?: exception

  val currentUser: FirebaseUser? = runCatching { Firebase.auth.currentUser }.getOrNull()
  val providerInfoList =
    currentUser?.providerData?.map { provider ->
      JSONObject().apply {
        put("providerId", provider.providerId)
        put("email", provider.email)
      }
    } ?: emptyList()

  val authInfoJson =
    JSONObject().apply {
      put("userId", currentUser?.uid)
      put("email", currentUser?.email)
      put("emailVerified", currentUser?.isEmailVerified)
      put("tenantId", currentUser?.tenantId)
      put("providerInfo", JSONArray(providerInfoList))
    }

  val errorInfoJson =
    JSONObject().apply {
      put("error", rootError.message ?: rootError.toString())
      put("operationType", operationType.value)
      put("path", path)
      put("authInfo", authInfoJson)
    }

  val jsonString = errorInfoJson.toString()
  Log.e("FirestoreError", "Firestore Error: $jsonString")
  return jsonString
}

class CloudFirebaseRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  fun observeAppConfig(): Flow<AdminConfig?> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    val docRef = db.collection("app_config").document("global")
    val path = docRef.path
    emitAll(
      docRef
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot
              .toObject(
                CloudAppConfigDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
              ?.toDomain()
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeLeaderboard(todayKey: String): Flow<List<CloudLeaderboardPlayer>> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    val query =
      db.collection("leaderboard_entries").whereEqualTo("dayKey", todayKey).limit(100)
    val path = "leaderboard_entries"
    emitAll(
      query
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              CloudLeaderboardEntryDoc::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .filter { it.dailyCoinsEarned > 0L }
            .sortedByDescending { it.dailyCoinsEarned }
            .take(GameConstants.LEADERBOARD_MAX_PLAYERS)
            .map { doc ->
              CloudLeaderboardPlayer(
                userId = doc.userId,
                playerName = doc.playerName.ifBlank { "Player" },
                avatar = PlayerAvatar.fromId(doc.avatarId),
                currentLevel = doc.currentLevel.toInt().coerceIn(1, GameConstants.TOTAL_LEVELS),
                dailyCoinsEarned = doc.dailyCoinsEarned.toInt().coerceAtLeast(0),
                isCurrentUser = doc.userId == uid,
              )
            }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun upsertPlayerAnalytics(
    progress: SavedProgress,
    dayKey: String,
    appVersion: String,
  ): Result<Unit> {
    val uidFallback = auth.currentUser?.uid ?: "unauthenticated"
    var path = "players/$uidFallback"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("players").document(uid)
      path = docRef.path
      val locale = Locale.getDefault()
      val rawCountryCode = locale.country.trim().uppercase(Locale.US)
      val countryCode = if (rawCountryCode.length in 2..8) rawCountryCode else "ZZ"
      val countryName =
        locale.displayCountry.trim().ifBlank { "Global" }.take(80)
      val timeZoneRegion =
        TimeZone.getDefault().id.trim().ifBlank { "UTC" }.take(64)
      val cleanVersion = appVersion.trim().ifBlank { "1.0" }.take(24)
      val cleanDay = dayKey.trim().ifBlank { "2026-12-17" }.take(20)

      val exists = docRef.get().await().exists()
      if (!exists) {
        val createPayload =
          mapOf(
            "userId" to uid,
            "countryCode" to countryCode,
            "countryName" to countryName,
            "timeZoneRegion" to timeZoneRegion,
            "appVersion" to cleanVersion,
            "unlockedLevel" to progress.unlockedLevel.coerceIn(1, GameConstants.TOTAL_LEVELS),
            "coins" to progress.coins.coerceIn(0, 10_000_000),
            "activeDayKey" to cleanDay,
            "createdAt" to FieldValue.serverTimestamp(),
            "lastSeenAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(createPayload).await()
      } else {
        val updatePayload =
          mapOf(
            "countryCode" to countryCode,
            "countryName" to countryName,
            "timeZoneRegion" to timeZoneRegion,
            "appVersion" to cleanVersion,
            "unlockedLevel" to progress.unlockedLevel.coerceIn(1, GameConstants.TOTAL_LEVELS),
            "coins" to progress.coins.coerceIn(0, 10_000_000),
            "activeDayKey" to cleanDay,
            "lastSeenAt" to FieldValue.serverTimestamp(),
          )
        docRef.update(updatePayload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun upsertLeaderboardEntry(progress: SavedProgress, dayKey: String): Result<Unit> {
    val uidFallback = auth.currentUser?.uid ?: "unauthenticated"
    var path = "leaderboard_entries/$uidFallback"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("leaderboard_entries").document(uid)
      path = docRef.path
      val cleanName = progress.playerName.trim().ifBlank { "Player" }.take(32)
      val cleanDay = dayKey.trim().ifBlank { "2026-12-17" }.take(20)
      val exists = docRef.get().await().exists()
      if (!exists) {
        val createPayload =
          mapOf(
            "userId" to uid,
            "playerName" to cleanName,
            "avatarId" to progress.playerAvatar.id,
            "currentLevel" to progress.currentLevel.coerceIn(1, GameConstants.TOTAL_LEVELS),
            "dailyCoinsEarned" to progress.dailyCoinsEarned.coerceIn(0, 1_000_000),
            "dayKey" to cleanDay,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(createPayload).await()
      } else {
        val updatePayload =
          mapOf(
            "playerName" to cleanName,
            "avatarId" to progress.playerAvatar.id,
            "currentLevel" to progress.currentLevel.coerceIn(1, GameConstants.TOTAL_LEVELS),
            "dailyCoinsEarned" to progress.dailyCoinsEarned.coerceIn(0, 1_000_000),
            "dayKey" to cleanDay,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.update(updatePayload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }
}
