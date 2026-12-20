package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Игрок",
    val coins: Long = 100L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val foundTotal: Long = 0L,
    val selectedCharId: String = "fox",
    val shirtColorHex: String = "#FF6B35",
    val accessoryId: String = "none",
    val unlockedChars: List<String> = GameCatalog.starterCharIds,
    val unlockedAccessories: List<String> = listOf("none"),
    val dailyStreak: Long = 0L,
    val lastDailyClaimDay: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Игрок",
    val wins: Long = 0L,
    val losses: Long = 0L,
    val coins: Long = 0L,
    val selectedCharId: String = "fox",
    val publicEntry: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostId: String = "",
    val mapId: String = "SCHOOL",
    val status: String = "WAITING",
    val openMatch: Boolean = true,
    val maxPlayers: Long = 8L,
    val roundNumber: Long = 1L,
    val seekerId: String = "",
    val phaseEndsAtMs: Long = 0L,
    val winnerSide: String = "",
    val playerCount: Long = 1L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun mapEnum(): MapId = MapId.fromId(mapId)
}

@Keep
@IgnoreExtraProperties
data class RoomPlayer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Игрок",
    val charId: String = "fox",
    val shirtColorHex: String = "#FF6B35",
    val accessoryId: String = "none",
    val role: String = "HIDER",
    val found: Boolean = false,
    val hiddenInSpot: Boolean = false,
    val crouching: Boolean = false,
    val moving: Boolean = false,
    val running: Boolean = false,
    val posX: Double = 0.0,
    val posY: Double = 0.0,
    val posZ: Double = 0.0,
    val yaw: Double = 0.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PlayerRenderState(
    val uid: String,
    val displayName: String,
    val charId: String,
    val shirtColorHex: String,
    val accessoryId: String,
    val role: String,
    val isBot: Boolean,
    val isLocal: Boolean,
    val found: Boolean,
    val hiddenInSpot: Boolean,
    val crouching: Boolean,
    val moving: Boolean,
    val running: Boolean,
    var x: Float,
    var y: Float,
    var z: Float,
    var vy: Float = 0f,
    var yaw: Float = 0f,
    var targetX: Float = x,
    var targetY: Float = y,
    var targetZ: Float = z,
    var targetYaw: Float = yaw,
    var animPhase: Float = 0f,
    var onGround: Boolean = true,
    var hideSpotId: Int = -1
)

enum class AppRoute {
    MAIN_MENU,
    MAP_SELECT,
    FRIENDS_LOBBY,
    SHOP,
    CHARACTER,
    SETTINGS,
    ADMIN,
    GAMEPLAY
}

data class RoundResultSummary(
    val winnerSide: String, // "SEEKER" or "HIDERS"
    val localWon: Boolean,
    val coinsEarned: Int,
    val foundCount: Int,
    val totalHiders: Int,
    val roundNumber: Int,
    val seekerName: String,
    val durationSeconds: Int,
    val winnerLabel: String = "",
    val winnerNames: List<String> = emptyList()
)

data class LocalSettings(
    val cameraSensitivity: Float = 1.0f,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val selectedMap: MapId = MapId.SCHOOL,
    val fillWithBots: Boolean = true,
    val equippedGadgetId: String = ""
)
