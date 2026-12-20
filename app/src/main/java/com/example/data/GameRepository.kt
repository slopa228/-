package com.example.data

import com.example.model.GameCatalog
import com.example.model.GameRoom
import com.example.model.LeaderboardEntry
import com.example.model.MapId
import com.example.model.RoomPlayer
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Требуется вход через Google.")

    private fun sanitizeName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        return if (cleaned.isEmpty()) "Игрок" else cleaned.take(24)
    }

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { alphabet[Random.nextInt(alphabet.length)] }.joinToString("")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.GET, "users/$userId")
                throw error
            }

    suspend fun ensureUserProfile(defaultName: String): Result<UserProfile> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    syncLeaderboardInternal(existing)
                    return Result.success(existing)
                }
            }
            val safeName = sanitizeName(defaultName)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "coins" to 150L,
                "wins" to 0L,
                "losses" to 0L,
                "foundTotal" to 0L,
                "selectedCharId" to "fox",
                "shirtColorHex" to "#FF6B35",
                "accessoryId" to "none",
                "unlockedChars" to GameCatalog.starterCharIds,
                "unlockedAccessories" to listOf("none"),
                "dailyStreak" to 0L,
                "lastDailyClaimDay" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val profile = UserProfile(
                id = uid,
                userId = uid,
                displayName = safeName,
                coins = 150L,
                selectedCharId = "fox",
                shirtColorHex = "#FF6B35",
                accessoryId = "none",
                unlockedChars = GameCatalog.starterCharIds,
                unlockedAccessories = listOf("none")
            )
            syncLeaderboardInternal(profile)
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncLeaderboardInternal(profile: UserProfile) {
        val uid = auth.currentUser?.uid ?: return
        if (uid != profile.userId) return
        val lbPayload = mapOf(
            "userId" to uid,
            "displayName" to sanitizeName(profile.displayName),
            "wins" to profile.wins.coerceIn(0L, 100000L),
            "losses" to profile.losses.coerceIn(0L, 100000L),
            "coins" to profile.coins.coerceIn(0L, 10000000L),
            "selectedCharId" to profile.selectedCharId.ifBlank { "fox" }.take(32),
            "publicEntry" to true,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            db.collection("leaderboard").document(uid).set(lbPayload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "leaderboard/$uid")
        }
    }

    suspend fun updateProfileCosmetics(
        displayName: String? = null,
        selectedCharId: String? = null,
        shirtColorHex: String? = null,
        accessoryId: String? = null
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (displayName != null) updates["displayName"] = sanitizeName(displayName)
            if (selectedCharId != null) updates["selectedCharId"] = selectedCharId.take(32)
            if (shirtColorHex != null && Regex("^#[0-9A-Fa-f]{6}$").matches(shirtColorHex)) {
                updates["shirtColorHex"] = shirtColorHex.uppercase()
            }
            if (accessoryId != null) updates["accessoryId"] = accessoryId.take(32)
            db.collection("users").document(uid).update(updates).await()
            val updated = db.collection("users").document(uid).get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (updated != null) syncLeaderboardInternal(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseCharacter(profile: UserProfile, charId: String, price: Int): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            if (profile.unlockedChars.contains(charId)) return Result.success(Unit)
            if (profile.coins < price) return Result.failure(IllegalStateException("Недостаточно монет"))
            val newChars = (profile.unlockedChars + charId).distinct().take(30)
            val newCoins = (profile.coins - price).coerceAtLeast(0L)
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "unlockedChars" to newChars,
                    "selectedCharId" to charId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardInternal(profile.copy(coins = newCoins, selectedCharId = charId, unlockedChars = newChars))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseAccessory(profile: UserProfile, accessoryId: String, price: Int): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            if (profile.unlockedAccessories.contains(accessoryId)) return Result.success(Unit)
            if (profile.coins < price) return Result.failure(IllegalStateException("Недостаточно монет"))
            val newList = (profile.unlockedAccessories + accessoryId).distinct().take(30)
            val newCoins = (profile.coins - price).coerceAtLeast(0L)
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "unlockedAccessories" to newList,
                    "accessoryId" to accessoryId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardInternal(profile.copy(coins = newCoins, unlockedAccessories = newList, accessoryId = accessoryId))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseGadget(profile: UserProfile, gadgetId: String, price: Int): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            if (profile.unlockedAccessories.contains(gadgetId)) return Result.success(Unit)
            if (profile.coins < price) return Result.failure(IllegalStateException("Недостаточно монет"))
            val newList = (profile.unlockedAccessories + gadgetId).distinct().take(30)
            val newCoins = (profile.coins - price).coerceAtLeast(0L)
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "unlockedAccessories" to newList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardInternal(profile.copy(coins = newCoins, unlockedAccessories = newList))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyReward(profile: UserProfile, todayEpochDay: Long): Result<Int> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            if (profile.lastDailyClaimDay >= todayEpochDay) {
                return Result.failure(IllegalStateException("Награда за сегодня уже получена"))
            }
            val nextStreak = if (profile.lastDailyClaimDay == todayEpochDay - 1) {
                ((profile.dailyStreak % 7L) + 1L)
            } else 1L
            val reward = GameCatalog.dailyRewards.firstOrNull { it.day == nextStreak.toInt() }?.coins ?: 50
            val newCoins = (profile.coins + reward).coerceAtMost(10000000L)
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "dailyStreak" to nextStreak,
                    "lastDailyClaimDay" to todayEpochDay,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardInternal(profile.copy(coins = newCoins))
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        profile: UserProfile,
        won: Boolean,
        coinsEarned: Int,
        foundCount: Int
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val newCoins = (profile.coins + coinsEarned).coerceIn(0L, 10000000L)
            val newWins = (profile.wins + if (won) 1L else 0L).coerceIn(0L, 100000L)
            val newLosses = (profile.losses + if (won) 0L else 1L).coerceIn(0L, 100000L)
            val newFound = (profile.foundTotal + foundCount).coerceIn(0L, 1000000L)
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "wins" to newWins,
                    "losses" to newLosses,
                    "foundTotal" to newFound,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncLeaderboardInternal(profile.copy(coins = newCoins, wins = newWins, losses = newLosses, foundTotal = newFound))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .whereEqualTo("publicEntry", true)
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<LeaderboardEntry> { it.wins }.thenByDescending { it.coins })
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "leaderboard")
                throw error
            }

    // ---- Multiplayer Rooms ----

    suspend fun createRoom(
        profile: UserProfile,
        mapId: MapId,
        openMatch: Boolean,
        maxPlayers: Int = 8
    ): Result<GameRoom> {
        var path = "rooms"
        return try {
            val uid = requireUserId()
            val code = generateRoomCode()
            path = "rooms/$code"
            val roomRef = db.collection("rooms").document(code)
            val payload = mapOf(
                "roomCode" to code,
                "hostId" to uid,
                "mapId" to mapId.name,
                "status" to "WAITING",
                "openMatch" to openMatch,
                "maxPlayers" to maxPlayers.coerceIn(4, 12).toLong(),
                "roundNumber" to 1L,
                "seekerId" to "",
                "phaseEndsAtMs" to 0L,
                "winnerSide" to "",
                "playerCount" to 1L,
                "memberUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.set(payload).await()
            upsertMyRoomPlayer(code, profile, "HIDER", false, false, false, false, false, 0f, 0f, 0f, 0f)
            Result.success(
                GameRoom(
                    id = code,
                    roomCode = code,
                    hostId = uid,
                    mapId = mapId.name,
                    status = "WAITING",
                    openMatch = openMatch,
                    maxPlayers = maxPlayers.coerceIn(4, 12).toLong(),
                    roundNumber = 1L,
                    playerCount = 1L,
                    memberUids = listOf(uid)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(codeRaw: String, profile: UserProfile): Result<GameRoom> {
        val code = codeRaw.trim().uppercase()
        if (!Regex("^[A-Z0-9]{6}$").matches(code)) {
            return Result.failure(IllegalArgumentException("Код комнаты должен состоять из 6 букв или цифр"))
        }
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(code)
            val snap = roomRef.get().await()
            if (!snap.exists()) return Result.failure(IllegalStateException("Комната $code не найдена"))
            val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Не удалось прочитать комнату"))
            if (room.status != "WAITING" && !room.memberUids.contains(uid)) {
                return Result.failure(IllegalStateException("Матч уже идёт"))
            }
            if (!room.memberUids.contains(uid)) {
                if (room.memberUids.size >= room.maxPlayers) {
                    return Result.failure(IllegalStateException("Комната заполнена"))
                }
                val newMembers = room.memberUids + uid
                roomRef.update(
                    mapOf(
                        "memberUids" to newMembers,
                        "playerCount" to newMembers.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                upsertMyRoomPlayer(code, profile, "HIDER", false, false, false, false, false, 0f, 0f, 0f, 0f)
                Result.success(room.copy(memberUids = newMembers, playerCount = newMembers.size.toLong()))
            } else {
                Result.success(room)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun findOrCreateQuickMatch(profile: UserProfile, preferredMap: MapId): Result<GameRoom> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val openRoomsSnap = db.collection("rooms")
                .whereEqualTo("openMatch", true)
                .whereEqualTo("status", "WAITING")
                .limit(10)
                .get()
                .await()
            val candidate = openRoomsSnap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .firstOrNull { it.memberUids.size < it.maxPlayers && (it.memberUids.contains(uid) || it.roomCode.length == 6) }
            if (candidate != null) {
                joinRoomByCode(candidate.roomCode, profile)
            } else {
                createRoom(profile, preferredMap, openMatch = true, maxPlayers = 8)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "rooms")
            createRoom(profile, preferredMap, openMatch = true, maxPlayers = 8)
        }
    }

    fun observeRoom(roomCode: String): Flow<GameRoom?> =
        db.collection("rooms").document(roomCode)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.GET, "rooms/$roomCode")
                throw error
            }

    fun observeRoomPlayers(roomCode: String, memberUids: List<String>): Flow<List<RoomPlayer>> {
        if (memberUids.isEmpty()) return flowOf(emptyList())
        val flows = memberUids.distinct().take(12).map { memberUid ->
            db.collection("rooms").document(roomCode).collection("players").document(memberUid)
                .snapshots()
                .map { snap ->
                    snap.toObject(RoomPlayer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logIfFirestoreError(error, OperationType.GET, "rooms/$roomCode/players/$memberUid")
                    emit(null)
                }
        }
        return combine(flows) { array -> array.filterNotNull() }
    }

    suspend fun updateRoomMap(roomCode: String, mapId: MapId): Result<Unit> = try {
        requireUserId()
        db.collection("rooms").document(roomCode).update(
            mapOf("mapId" to mapId.name, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
        Result.failure(e)
    }

    suspend fun startOrRestartRound(
        roomCode: String,
        roundNumber: Int,
        seekerId: String,
        phaseEndsAtMs: Long,
        memberUids: List<String>
    ): Result<Unit> = try {
        requireUserId()
        db.collection("rooms").document(roomCode).update(
            mapOf(
                "status" to "HIDING",
                "roundNumber" to roundNumber.toLong(),
                "seekerId" to seekerId,
                "phaseEndsAtMs" to phaseEndsAtMs,
                "winnerSide" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        // Host updates roles on human players
        memberUids.forEach { memberUid ->
            val role = if (memberUid == seekerId) "SEEKER" else "HIDER"
            try {
                db.collection("rooms").document(roomCode).collection("players").document(memberUid)
                    .update(
                        mapOf(
                            "role" to role,
                            "found" to false,
                            "hiddenInSpot" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            } catch (_: Exception) {
                // Player may not have written doc yet or disconnected
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
        Result.failure(e)
    }

    suspend fun advanceRoomPhase(roomCode: String, status: String, phaseEndsAtMs: Long, winnerSide: String = ""): Result<Unit> = try {
        requireUserId()
        db.collection("rooms").document(roomCode).update(
            mapOf(
                "status" to status,
                "phaseEndsAtMs" to phaseEndsAtMs,
                "winnerSide" to winnerSide,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
        Result.failure(e)
    }

    suspend fun upsertMyRoomPlayer(
        roomCode: String,
        profile: UserProfile,
        role: String,
        found: Boolean,
        hiddenInSpot: Boolean,
        crouching: Boolean,
        moving: Boolean,
        running: Boolean,
        posX: Float,
        posY: Float,
        posZ: Float,
        yaw: Float
    ): Result<Unit> = try {
        val uid = requireUserId()
        val payload = mapOf(
            "userId" to uid,
            "displayName" to sanitizeName(profile.displayName),
            "charId" to profile.selectedCharId.ifBlank { "fox" }.take(32),
            "shirtColorHex" to if (Regex("^#[0-9A-Fa-f]{6}$").matches(profile.shirtColorHex)) profile.shirtColorHex.uppercase() else "#FF6B35",
            "accessoryId" to profile.accessoryId.ifBlank { "none" }.take(32),
            "role" to if (role == "SEEKER") "SEEKER" else "HIDER",
            "found" to found,
            "hiddenInSpot" to hiddenInSpot,
            "crouching" to crouching,
            "moving" to moving,
            "running" to running,
            "posX" to posX.toDouble().coerceIn(-190.0, 190.0),
            "posY" to posY.toDouble().coerceIn(-15.0, 55.0),
            "posZ" to posZ.toDouble().coerceIn(-190.0, 190.0),
            "yaw" to (((yaw % 360f) + 360f) % 360f).toDouble(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("rooms").document(roomCode).collection("players").document(uid).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "rooms/$roomCode/players")
        Result.failure(e)
    }

    /**
     * Syncs live position/animation during gameplay WITHOUT ever writing `found = false`.
     * Prevents a stale client snapshot from overwriting a seeker's `found = true` tag.
     */
    suspend fun syncMyRoomPlayerState(
        roomCode: String,
        profile: UserProfile,
        role: String,
        found: Boolean,
        hiddenInSpot: Boolean,
        crouching: Boolean,
        moving: Boolean,
        running: Boolean,
        posX: Float,
        posY: Float,
        posZ: Float,
        yaw: Float,
        includeRole: Boolean
    ): Result<Unit> = try {
        val uid = requireUserId()
        val docRef = db.collection("rooms").document(roomCode).collection("players").document(uid)
        val updates = mutableMapOf<String, Any>(
            "displayName" to sanitizeName(profile.displayName),
            "charId" to profile.selectedCharId.ifBlank { "fox" }.take(32),
            "shirtColorHex" to if (Regex("^#[0-9A-Fa-f]{6}$").matches(profile.shirtColorHex)) profile.shirtColorHex.uppercase() else "#FF6B35",
            "accessoryId" to profile.accessoryId.ifBlank { "none" }.take(32),
            "hiddenInSpot" to (if (found) false else hiddenInSpot),
            "crouching" to (if (found) false else crouching),
            "moving" to (if (found) false else moving),
            "running" to (if (found) false else running),
            "posX" to posX.toDouble().coerceIn(-190.0, 190.0),
            "posY" to posY.toDouble().coerceIn(-15.0, 55.0),
            "posZ" to posZ.toDouble().coerceIn(-190.0, 190.0),
            "yaw" to (((yaw % 360f) + 360f) % 360f).toDouble(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeRole) {
            updates["role"] = if (role == "SEEKER") "SEEKER" else "HIDER"
        }
        if (found) {
            updates["found"] = true
        }
        try {
            docRef.update(updates).await()
        } catch (ex: FirebaseFirestoreException) {
            if (ex.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                return upsertMyRoomPlayer(roomCode, profile, role, found, hiddenInSpot, crouching, moving, running, posX, posY, posZ, yaw)
            }
            throw ex
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode/players")
        Result.failure(e)
    }

    suspend fun tagRemotePlayerFound(roomCode: String, targetUid: String): Result<Unit> = try {
        requireUserId()
        db.collection("rooms").document(roomCode).collection("players").document(targetUid).update(
            mapOf(
                "found" to true,
                "hiddenInSpot" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode/players/$targetUid")
        Result.failure(e)
    }

    suspend fun leaveRoom(roomCode: String): Result<Unit> = try {
        val uid = requireUserId()
        val roomRef = db.collection("rooms").document(roomCode)
        val snap = roomRef.get().await()
        val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        if (room != null) {
            try {
                roomRef.collection("players").document(uid).delete().await()
            } catch (_: Exception) {}
            val remaining = room.memberUids.filter { it != uid }
            if (remaining.isEmpty()) {
                if (room.hostId == uid) {
                    roomRef.delete().await()
                }
            } else {
                val nextHost = if (room.hostId == uid) remaining.first() else room.hostId
                roomRef.update(
                    mapOf(
                        "memberUids" to remaining,
                        "playerCount" to remaining.size.toLong(),
                        "hostId" to nextHost,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomCode")
        Result.failure(e)
    }

    // ---- Owner Admin Panel Helpers (verified server-side by Firestore isAdmin() rules) ----

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    suspend fun fetchAllUsersForAdmin(): Result<List<UserProfile>> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Доступ только для администратора."))
        }
        return try {
            val snap = db.collection("users").limit(100).get().await()
            val users = snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareByDescending<UserProfile> { it.coins }.thenByDescending { it.wins })
            Result.success(users)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(e)
        }
    }

    suspend fun fetchAllRoomsForAdmin(): Result<List<GameRoom>> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Доступ только для администратора."))
        }
        return try {
            val snap = db.collection("rooms").limit(60).get().await()
            val rooms = snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            Result.success(rooms)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "rooms")
            Result.failure(e)
        }
    }

    suspend fun adminAdjustCoins(targetUserId: String, delta: Long): Result<Long> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Доступ только для администратора."))
        }
        if (targetUserId.isBlank() || !Regex("^[a-zA-Z0-9_\\-]+$").matches(targetUserId)) {
            return Result.failure(IllegalArgumentException("Некорректный ID игрока."))
        }
        val path = "users/$targetUserId"
        return try {
            val userRef = db.collection("users").document(targetUserId)
            val lbRef = db.collection("leaderboard").document(targetUserId)
            val newCoins = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) throw IllegalStateException("Профиль игрока не найден.")
                val lbSnap = tx.get(lbRef)
                val current = userSnap.getLong("coins") ?: 0L
                val updated = (current + delta).coerceIn(0L, 10_000_000L)
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (lbSnap.exists()) {
                    tx.update(
                        lbRef,
                        mapOf(
                            "coins" to updated,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                updated
            }.await()
            Result.success(newCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetCoins(targetUserId: String, exactCoins: Long): Result<Long> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Доступ только для администратора."))
        }
        if (targetUserId.isBlank() || !Regex("^[a-zA-Z0-9_\\-]+$").matches(targetUserId)) {
            return Result.failure(IllegalArgumentException("Некорректный ID игрока."))
        }
        val clamped = exactCoins.coerceIn(0L, 10_000_000L)
        val path = "users/$targetUserId"
        return try {
            val userRef = db.collection("users").document(targetUserId)
            val lbRef = db.collection("leaderboard").document(targetUserId)
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) throw IllegalStateException("Профиль игрока не найден.")
                val lbSnap = tx.get(lbRef)
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to clamped,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (lbSnap.exists()) {
                    tx.update(
                        lbRef,
                        mapOf(
                            "coins" to clamped,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(clamped)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUnlockAllItems(targetUserId: String): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Доступ только для администратора."))
        }
        if (targetUserId.isBlank() || !Regex("^[a-zA-Z0-9_\\-]+$").matches(targetUserId)) {
            return Result.failure(IllegalArgumentException("Некорректный ID игрока."))
        }
        val path = "users/$targetUserId"
        return try {
            val allChars = GameCatalog.characters.map { it.id }.distinct().take(30)
            val allAccAndGadgets = (GameCatalog.accessories.map { it.id } + GameCatalog.specialItems.map { it.id }).distinct().take(30)
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "unlockedChars" to allChars,
                    "unlockedAccessories" to allAccAndGadgets,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteRoom(roomCode: String): Result<Unit> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Доступ только для администратора."))
        }
        val code = roomCode.trim().uppercase()
        if (!Regex("^[A-Z0-9]{6}$").matches(code)) {
            return Result.failure(IllegalArgumentException("Некорректный код комнаты."))
        }
        return try {
            db.collection("rooms").document(code).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "rooms/$code")
            Result.failure(e)
        }
    }

    companion object {
        const val ADMIN_EMAIL = "ognenuidrakon@gmail.com"
    }

    private fun logIfFirestoreError(error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError != null && auth.currentUser != null) {
            handleFirestoreError(firestoreError, op, path)
        }
    }
}
