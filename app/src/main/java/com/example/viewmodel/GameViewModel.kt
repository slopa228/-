package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioEngine
import com.example.data.GameRepository
import com.example.data.SettingsStore
import com.example.engine3d.GameEngineState
import com.example.engine3d.HudSnapshot
import com.example.engine3d.RenderMode
import com.example.model.AppRoute
import com.example.model.GameCatalog
import com.example.model.GameRoom
import com.example.model.GraphicsQuality
import com.example.model.LeaderboardEntry
import com.example.model.LocalSettings
import com.example.model.MapId
import com.example.model.RoomPlayer
import com.example.model.RoundResultSummary
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GameViewModel(
    private val repository: GameRepository,
    private val settingsStore: SettingsStore,
    val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    val audioEngine = AudioEngine()
    val engineState = GameEngineState(audioEngine)

    private val _route = MutableStateFlow(AppRoute.MAIN_MENU)
    val route: StateFlow<AppRoute> = _route.asStateFlow()

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _leaderboard = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val leaderboard: StateFlow<List<LeaderboardEntry>> = _leaderboard.asStateFlow()

    private val _currentRoom = MutableStateFlow<GameRoom?>(null)
    val currentRoom: StateFlow<GameRoom?> = _currentRoom.asStateFlow()

    private val _roomPlayers = MutableStateFlow<List<RoomPlayer>>(emptyList())
    val roomPlayers: StateFlow<List<RoomPlayer>> = _roomPlayers.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _roundResult = MutableStateFlow<RoundResultSummary?>(null)
    val roundResult: StateFlow<RoundResultSummary?> = _roundResult.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _showDailyDialog = MutableStateFlow(false)
    val showDailyDialog: StateFlow<Boolean> = _showDailyDialog.asStateFlow()

    private val _showLeaderboardDialog = MutableStateFlow(false)
    val showLeaderboardDialog: StateFlow<Boolean> = _showLeaderboardDialog.asStateFlow()

    private val _lobbyTargetPlayers = MutableStateFlow(6)
    val lobbyTargetPlayers: StateFlow<Int> = _lobbyTargetPlayers.asStateFlow()

    val isAdmin: Boolean = repository.isCurrentUserAdmin()

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _adminRooms = MutableStateFlow<List<GameRoom>>(emptyList())
    val adminRooms: StateFlow<List<GameRoom>> = _adminRooms.asStateFlow()

    private val _adminLoading = MutableStateFlow(false)
    val adminLoading: StateFlow<Boolean> = _adminLoading.asStateFlow()

    private val _adminError = MutableStateFlow<String?>(null)
    val adminError: StateFlow<String?> = _adminError.asStateFlow()

    val settings: StateFlow<LocalSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalSettings())

    private var roomObserveJob: Job? = null
    private var playersObserveJob: Job? = null
    private var positionSyncJob: Job? = null
    private var hudPollJob: Job? = null
    private var lastObservedMembersKey = ""
    private var activeRoundStartedForNumber = -1
    private var lastFinishedRoundNumber = -1
    private var lastRecordedRoundNumber = -1

    init {
        engineState.onLocalTagPlayer = { targetUid, isBot ->
            val room = _currentRoom.value
            if (!isBot && room != null) {
                viewModelScope.launch {
                    var tagged = false
                    for (attempt in 1..3) {
                        val curRoom = _currentRoom.value
                        if (curRoom != null && curRoom.status == "HIDING") {
                            repository.advanceRoomPhase(curRoom.roomCode, "SEEKING", engineState.phaseEndsAtMs)
                        }
                        val res = repository.tagRemotePlayerFound(room.roomCode, targetUid)
                        if (res.isSuccess) {
                            tagged = true
                            break
                        }
                        delay(420L * attempt)
                    }
                    if (!tagged) {
                        Log.w("GameVM", "Failed to persist tag for $targetUid in ${room.roomCode}")
                        showToast("Не удалось засчитать поимку, проверь интернет")
                    }
                }
            }
        }
        engineState.onPhaseChangedToSeeking = {
            val room = _currentRoom.value
            if (room != null && room.status == "HIDING") {
                viewModelScope.launch {
                    repository.advanceRoomPhase(room.roomCode, "SEEKING", engineState.phaseEndsAtMs)
                }
            }
        }
        engineState.onRoundFinished = { winner, foundCount, totalHiders ->
            handleRoundFinished(winner, foundCount, totalHiders)
        }

        // Observe settings & push into GL engine / AudioEngine
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { s ->
                engineState.cameraSensitivity = s.cameraSensitivity
                engineState.graphicsQuality = s.graphicsQuality
                engineState.equippedGadgetId = s.equippedGadgetId
                if (_route.value != AppRoute.GAMEPLAY) {
                    engineState.setMap(s.selectedMap)
                }
                audioEngine.sfxEnabled = s.sfxEnabled
                audioEngine.updateMusicState(s.musicEnabled)
            }
        }

        // Ensure & observe Firestore profile
        viewModelScope.launch {
            val ensureRes = repository.ensureUserProfile(initialDisplayName)
            ensureRes.onSuccess { p ->
                _profile.value = p
                syncPreviewToProfile(p)
            }.onFailure { e ->
                showToast(e.localizedMessage ?: "Не удалось загрузить профиль")
            }

            repository.observeUserProfile(currentUserId)
                .catch { error -> unwrapOrThrow(error, "observeProfile") }
                .collect { p ->
                    if (p != null) {
                        _profile.value = p
                        syncPreviewToProfile(p)
                    }
                }
        }

        // Observe Leaderboard
        viewModelScope.launch {
            repository.observeLeaderboard()
                .catch { error -> unwrapOrThrow(error, "observeLeaderboard") }
                .collect { list ->
                    _leaderboard.value = list
                }
        }

        // HUD polling loop (16 Hz lightweight snapshot copy for Compose)
        hudPollJob = viewModelScope.launch {
            while (isActive) {
                if (_route.value == AppRoute.GAMEPLAY) {
                    _hud.value = engineState.hudSnapshot
                }
                delay(65)
            }
        }
    }

    private fun unwrapOrThrow(error: Throwable, tag: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w("GameVM", "Stream error in $tag", fsError ?: error)
    }

    private fun syncPreviewToProfile(p: UserProfile) {
        engineState.previewCharId = p.selectedCharId
        engineState.previewShirtHex = p.shirtColorHex
        engineState.previewAccessoryId = if (GameCatalog.isGadgetId(p.accessoryId)) "none" else p.accessoryId
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
        viewModelScope.launch {
            delay(2800)
            if (_toastMessage.value == msg) _toastMessage.value = null
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun navigate(target: AppRoute) {
        if (target == AppRoute.ADMIN && !isAdmin) {
            showToast("Доступ только для администратора")
            return
        }
        audioEngine.playClick()
        _route.value = target
        engineState.renderMode = when (target) {
            AppRoute.CHARACTER, AppRoute.SHOP -> RenderMode.CHARACTER_PREVIEW
            AppRoute.GAMEPLAY -> RenderMode.GAMEPLAY
            else -> RenderMode.MENU
        }
        if (target == AppRoute.ADMIN && isAdmin) {
            refreshAdminData()
        }
    }

    fun refreshAdminData() {
        if (!isAdmin) return
        viewModelScope.launch {
            _adminLoading.value = true
            _adminError.value = null
            val usersRes = repository.fetchAllUsersForAdmin()
            val roomsRes = repository.fetchAllRoomsForAdmin()
            usersRes.onSuccess { _adminUsers.value = it }
                .onFailure { _adminError.value = it.localizedMessage ?: "Нет доступа к списку игроков. Обновите правила Firestore." }
            roomsRes.onSuccess { _adminRooms.value = it }
                .onFailure {
                    if (_adminError.value == null) {
                        _adminError.value = it.localizedMessage ?: "Нет доступа к списку комнат."
                    }
                }
            _adminLoading.value = false
        }
    }

    fun adminAdjustCoins(targetUserId: String, targetName: String, delta: Long) {
        if (!isAdmin) return
        viewModelScope.launch {
            _adminLoading.value = true
            repository.adminAdjustCoins(targetUserId, delta)
                .onSuccess { newCoins ->
                    showToast("$targetName: баланс $newCoins 🪙")
                    _adminUsers.value = _adminUsers.value.map {
                        if (it.userId == targetUserId) it.copy(coins = newCoins) else it
                    }
                }
                .onFailure { e ->
                    _adminError.value = e.localizedMessage
                    showToast(e.localizedMessage ?: "Ошибка выдачи монет")
                }
            _adminLoading.value = false
        }
    }

    fun adminSetCoins(targetUserId: String, targetName: String, exactCoins: Long) {
        if (!isAdmin) return
        viewModelScope.launch {
            _adminLoading.value = true
            repository.adminSetCoins(targetUserId, exactCoins)
                .onSuccess { newCoins ->
                    showToast("$targetName: баланс установлен $newCoins 🪙")
                    _adminUsers.value = _adminUsers.value.map {
                        if (it.userId == targetUserId) it.copy(coins = newCoins) else it
                    }
                }
                .onFailure { e ->
                    _adminError.value = e.localizedMessage
                    showToast(e.localizedMessage ?: "Ошибка изменения баланса")
                }
            _adminLoading.value = false
        }
    }

    fun adminUnlockAllForUser(targetUserId: String, targetName: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            _adminLoading.value = true
            repository.adminUnlockAllItems(targetUserId)
                .onSuccess {
                    showToast("Открыты все скины и предметы для $targetName!")
                    refreshAdminData()
                }
                .onFailure { e ->
                    _adminError.value = e.localizedMessage
                    showToast(e.localizedMessage ?: "Ошибка разблокировки")
                }
            _adminLoading.value = false
        }
    }

    fun adminDeleteRoom(roomCode: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            _adminLoading.value = true
            repository.adminDeleteRoom(roomCode)
                .onSuccess {
                    showToast("Комната $roomCode закрыта")
                    _adminRooms.value = _adminRooms.value.filterNot { it.roomCode == roomCode }
                }
                .onFailure { e ->
                    _adminError.value = e.localizedMessage
                    showToast(e.localizedMessage ?: "Не удалось закрыть комнату")
                }
            _adminLoading.value = false
        }
    }

    fun setDailyDialogVisible(show: Boolean) {
        audioEngine.playClick()
        _showDailyDialog.value = show
    }

    fun setLeaderboardDialogVisible(show: Boolean) {
        audioEngine.playClick()
        _showLeaderboardDialog.value = show
    }

    fun selectMap(mapId: MapId) {
        audioEngine.playClick()
        engineState.setMap(mapId)
        viewModelScope.launch {
            settingsStore.setSelectedMap(mapId)
            val room = _currentRoom.value
            if (room != null && room.hostId == currentUserId && room.status == "WAITING") {
                repository.updateRoomMap(room.roomCode, mapId)
            }
        }
    }

    fun setCameraSensitivity(value: Float) {
        viewModelScope.launch { settingsStore.setCameraSensitivity(value) }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        audioEngine.playClick()
        viewModelScope.launch { settingsStore.setGraphicsQuality(quality) }
    }

    fun setSfxEnabled(enabled: Boolean) {
        audioEngine.sfxEnabled = enabled
        viewModelScope.launch { settingsStore.setSfxEnabled(enabled) }
    }

    fun setMusicEnabled(enabled: Boolean) {
        audioEngine.updateMusicState(enabled)
        viewModelScope.launch { settingsStore.setMusicEnabled(enabled) }
    }

    fun setFillWithBots(fill: Boolean) {
        audioEngine.playClick()
        viewModelScope.launch { settingsStore.setFillWithBots(fill) }
    }

    fun setLobbyTargetPlayers(count: Int) {
        audioEngine.playClick()
        _lobbyTargetPlayers.value = count.coerceIn(4, 12)
    }

    fun updateNickname(name: String) {
        if (name.isBlank()) {
            showToast("Введите имя игрока")
            return
        }
        viewModelScope.launch {
            val res = repository.updateProfileCosmetics(displayName = name)
            res.onSuccess { showToast("Имя обновлено!") }
                .onFailure { showToast(it.localizedMessage ?: "Ошибка сохранения имени") }
        }
    }

    fun equipCharacter(charId: String) {
        val p = _profile.value ?: return
        if (!p.unlockedChars.contains(charId)) {
            showToast("Сначала откройте героя в магазине")
            return
        }
        audioEngine.playClick()
        engineState.previewCharId = charId
        viewModelScope.launch {
            repository.updateProfileCosmetics(selectedCharId = charId)
        }
    }

    fun equipShirtColor(hex: String) {
        audioEngine.playClick()
        engineState.previewShirtHex = hex
        viewModelScope.launch {
            repository.updateProfileCosmetics(shirtColorHex = hex)
        }
    }

    fun equipAccessory(accessoryId: String) {
        val p = _profile.value ?: return
        if (!p.unlockedAccessories.contains(accessoryId)) {
            showToast("Сначала откройте аксессуар в магазине")
            return
        }
        audioEngine.playClick()
        engineState.previewAccessoryId = accessoryId
        viewModelScope.launch {
            repository.updateProfileCosmetics(accessoryId = accessoryId)
        }
    }

    fun buyCharacter(charId: String) {
        val p = _profile.value ?: return
        val ch = GameCatalog.characterById(charId)
        if (p.coins < ch.price) {
            showToast("Не хватает монет (${ch.price})")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.purchaseCharacter(p, ch.id, ch.price)
            _isBusy.value = false
            res.onSuccess {
                audioEngine.playCoin()
                engineState.previewCharId = ch.id
                showToast("Куплен: ${ch.nameRu}!")
            }.onFailure {
                showToast(it.localizedMessage ?: "Ошибка покупки")
            }
        }
    }

    fun buyAccessory(accessoryId: String) {
        val p = _profile.value ?: return
        val acc = GameCatalog.accessoryById(accessoryId)
        if (p.coins < acc.price) {
            showToast("Не хватает монет (${acc.price})")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.purchaseAccessory(p, acc.id, acc.price)
            _isBusy.value = false
            res.onSuccess {
                audioEngine.playCoin()
                engineState.previewAccessoryId = acc.id
                showToast("Куплен: ${acc.nameRu}!")
            }.onFailure {
                showToast(it.localizedMessage ?: "Ошибка покупки")
            }
        }
    }

    fun buyGadget(gadgetId: String) {
        val p = _profile.value ?: return
        val gadget = GameCatalog.specialItemById(gadgetId) ?: return
        if (p.unlockedAccessories.contains(gadgetId)) {
            equipGadget(gadgetId)
            return
        }
        if (p.coins < gadget.price) {
            showToast("Не хватает монет (${gadget.price})")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.purchaseGadget(p, gadget.id, gadget.price)
            _isBusy.value = false
            res.onSuccess {
                audioEngine.playCoin()
                settingsStore.setEquippedGadgetId(gadget.id)
                engineState.equippedGadgetId = gadget.id
                showToast("Куплен: ${gadget.emoji} ${gadget.nameRu}!")
            }.onFailure {
                showToast(it.localizedMessage ?: "Ошибка покупки")
            }
        }
    }

    fun equipGadget(gadgetId: String) {
        val p = _profile.value ?: return
        if (gadgetId.isNotEmpty() && !p.unlockedAccessories.contains(gadgetId)) {
            showToast("Сначала купите предмет в магазине")
            return
        }
        audioEngine.playClick()
        engineState.equippedGadgetId = gadgetId
        engineState.resetGadgetForNewRound()
        viewModelScope.launch {
            settingsStore.setEquippedGadgetId(gadgetId)
        }
        val def = GameCatalog.specialItemById(gadgetId)
        if (def != null) showToast("Экипирован: ${def.emoji} ${def.nameRu}")
        else showToast("Предмет снят")
    }

    fun activateGadget() {
        val ok = engineState.activateGadget()
        if (!ok) {
            val def = GameCatalog.specialItemById(engineState.equippedGadgetId)
            if (def == null) {
                showToast("Купите спецпредмет в магазине")
            } else if (def.maxUsesPerRound > 0 && engineState.gadgetUsesLeft <= 0) {
                showToast("Заряд на этот раунд израсходован")
            } else if (engineState.gadgetCooldownSec > 0f) {
                showToast("Перезарядка: ${kotlin.math.ceil(engineState.gadgetCooldownSec.toDouble()).toInt()} сек.")
            }
        }
    }

    fun toggleSprint() {
        engineState.sprintHeld = !engineState.sprintHeld
        audioEngine.playClick()
    }

    fun claimDailyReward() {
        val p = _profile.value ?: return
        val today = System.currentTimeMillis() / 86_400_000L
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.claimDailyReward(p, today)
            _isBusy.value = false
            res.onSuccess { coins ->
                audioEngine.playCoin()
                showToast("Получено +$coins монет!")
            }.onFailure {
                showToast(it.localizedMessage ?: "Уже получено сегодня")
            }
        }
    }

    // ---- Multiplayer Lobby & Match Flow ----

    fun startQuickMatch() {
        val p = _profile.value ?: return
        audioEngine.playClick()
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.findOrCreateQuickMatch(p, settings.value.selectedMap)
            _isBusy.value = false
            res.onSuccess { room ->
                attachRoom(room)
                navigate(AppRoute.FRIENDS_LOBBY)
            }.onFailure {
                showToast(it.localizedMessage ?: "Ошибка подключения к матчу")
            }
        }
    }

    fun createFriendRoom(openMatch: Boolean = false) {
        val p = _profile.value ?: return
        audioEngine.playClick()
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createRoom(p, settings.value.selectedMap, openMatch, _lobbyTargetPlayers.value)
            _isBusy.value = false
            res.onSuccess { room ->
                attachRoom(room)
                showToast("Комната создана: ${room.roomCode}")
            }.onFailure {
                showToast(it.localizedMessage ?: "Не удалось создать комнату")
            }
        }
    }

    fun joinFriendRoom(code: String) {
        val p = _profile.value ?: return
        audioEngine.playClick()
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.joinRoomByCode(code, p)
            _isBusy.value = false
            res.onSuccess { room ->
                attachRoom(room)
                showToast("Вы вошли в комнату ${room.roomCode}!")
            }.onFailure {
                showToast(it.localizedMessage ?: "Комната не найдена")
            }
        }
    }

    private fun attachRoom(room: GameRoom) {
        _currentRoom.value = room
        activeRoundStartedForNumber = -1
        lastObservedMembersKey = ""
        roomObserveJob?.cancel()
        roomObserveJob = viewModelScope.launch {
            repository.observeRoom(room.roomCode)
                .catch { error ->
                    unwrapOrThrow(error, "observeRoom")
                    showToast("Потеряна связь с комнатой")
                }
                .collect { updated ->
                    if (updated == null) {
                        _currentRoom.value = null
                        if (_route.value == AppRoute.GAMEPLAY || _route.value == AppRoute.FRIENDS_LOBBY) {
                            showToast("Комната закрыта")
                            navigate(AppRoute.MAIN_MENU)
                        }
                        return@collect
                    }
                    _currentRoom.value = updated
                    engineState.setMap(updated.mapEnum())

                    val membersKey = updated.memberUids.sorted().joinToString(",")
                    if (membersKey != lastObservedMembersKey) {
                        lastObservedMembersKey = membersKey
                        observePlayersInRoom(updated.roomCode, updated.memberUids)
                    }

                    // Sync round transitions from Firestore!
                    if (updated.status == "HIDING" && activeRoundStartedForNumber != updated.roundNumber.toInt()) {
                        activeRoundStartedForNumber = updated.roundNumber.toInt()
                        beginLocalMatchSimulation(updated)
                    } else if (updated.status == "SEEKING" && engineState.phase == "HIDING") {
                        engineState.phase = "SEEKING"
                        val now = System.currentTimeMillis()
                        engineState.phaseEndsAtMs = if (updated.phaseEndsAtMs > now + 5_000L) {
                            updated.phaseEndsAtMs
                        } else {
                            now + 300_000L
                        }
                        audioEngine.playHorn()
                        engineState.showBanner("ПОИСКИ НАЧАЛИСЬ!")
                    } else if (updated.status == "FINISHED" && lastFinishedRoundNumber != updated.roundNumber.toInt()) {
                        onRemoteRoundFinished(updated)
                    }
                }
        }
    }

    private fun observePlayersInRoom(roomCode: String, memberUids: List<String>) {
        playersObserveJob?.cancel()
        playersObserveJob = viewModelScope.launch {
            repository.observeRoomPlayers(roomCode, memberUids)
                .catch { error -> unwrapOrThrow(error, "observeRoomPlayers") }
                .collect { list ->
                    _roomPlayers.value = list
                    if (_route.value == AppRoute.GAMEPLAY) {
                        engineState.applyRemoteSnapshots(list)
                    }
                }
        }
    }

    fun startMatchAsHost() {
        val room = _currentRoom.value ?: return
        val p = _profile.value ?: return
        if (room.hostId != currentUserId) {
            showToast("Только создатель комнаты может начать раунд")
            return
        }
        audioEngine.playHorn()
        val nextRound = if (room.status == "WAITING") 1 else room.roundNumber.toInt() + 1

        // Rotate seeker role between all participants (human + bots)!
        val candidates = if (settings.value.fillWithBots) {
            val bots = (0 until (_lobbyTargetPlayers.value - room.memberUids.size).coerceAtLeast(0)).map { "bot_$it" }
            room.memberUids + bots
        } else {
            room.memberUids
        }
        val nextSeeker = candidates[(nextRound - 1) % candidates.size.coerceAtLeast(1)]
        val hidingEndsMs = System.currentTimeMillis() + 20_000L

        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.startOrRestartRound(room.roomCode, nextRound, nextSeeker, hidingEndsMs, room.memberUids)
            _isBusy.value = false
            res.onFailure { showToast(it.localizedMessage ?: "Ошибка старта матча") }
        }
        // Fallback immediate local launch if offline momentarily
        if (p.userId.isNotEmpty() && room.status == "FINISHED") {
            _roundResult.value = null
        }
    }

    private fun beginLocalMatchSimulation(room: GameRoom) {
        val p = _profile.value ?: return
        _roundResult.value = null
        lastFinishedRoundNumber = -1
        lastRecordedRoundNumber = -1
        engineState.equippedGadgetId = settings.value.equippedGadgetId
        engineState.setMap(room.mapEnum())
        engineState.roundNumber = room.roundNumber.toInt()
        engineState.phase = "HIDING"
        engineState.phaseEndsAtMs = if (room.phaseEndsAtMs > System.currentTimeMillis()) {
            room.phaseEndsAtMs
        } else {
            System.currentTimeMillis() + 20_000L
        }
        engineState.winnerSide = ""
        engineState.setupMatchPlayers(
            localUserUid = currentUserId,
            localName = p.displayName,
            localCharId = p.selectedCharId,
            localShirtHex = p.shirtColorHex,
            localAccessoryId = p.accessoryId,
            remotePlayers = _roomPlayers.value,
            assignedSeekerUid = room.seekerId.ifBlank { currentUserId },
            includeBots = settings.value.fillWithBots || room.memberUids.size < 4,
            targetPlayerCount = _lobbyTargetPlayers.value.coerceAtLeast(4)
        )
        navigate(AppRoute.GAMEPLAY)
        startPositionSyncLoop(room.roomCode)
    }

    private fun startPositionSyncLoop(roomCode: String) {
        positionSyncJob?.cancel()
        positionSyncJob = viewModelScope.launch {
            while (isActive && _route.value == AppRoute.GAMEPLAY) {
                val lp = engineState.localPlayer()
                val p = _profile.value
                if (lp != null && p != null) {
                    repository.syncMyRoomPlayerState(
                        roomCode = roomCode,
                        profile = p,
                        role = lp.role,
                        found = lp.found,
                        hiddenInSpot = lp.hiddenInSpot || engineState.isLocalCloaked(),
                        crouching = lp.crouching,
                        moving = lp.moving,
                        running = lp.running,
                        posX = lp.x,
                        posY = lp.y,
                        posZ = lp.z,
                        yaw = lp.yaw,
                        includeRole = engineState.phase == "HIDING"
                    )
                }
                delay(240L) // ~4.2 Hz smooth cloud sync without hitting write limits
            }
        }
    }

    private fun resolveSeekerName(room: GameRoom?): String {
        val seekerId = room?.seekerId?.ifBlank { engineState.seekerUid } ?: engineState.seekerUid
        return _roomPlayers.value.firstOrNull { it.userId == seekerId }?.displayName
            ?: engineState.players.firstOrNull { it.uid == seekerId || it.role == "SEEKER" }?.displayName
            ?: "Искатель"
    }

    private fun onRemoteRoundFinished(room: GameRoom) {
        val roundNum = room.roundNumber.toInt()
        if (lastFinishedRoundNumber == roundNum && _roundResult.value != null) return
        val winner = room.winnerSide.ifBlank { "HIDERS" }
        engineState.applyRemoteRoundFinished(winner)
        val hiders = engineState.players.filter { it.role == "HIDER" }
        val foundCount = hiders.count { it.found }
        val totalHiders = hiders.size.coerceAtLeast(1)
        emitRoundResult(
            winnerSide = winner,
            foundCount = foundCount,
            totalHiders = totalHiders,
            roundNum = roundNum,
            room = room,
            playAudio = true,
            writePhaseToRoom = false
        )
    }

    private fun handleRoundFinished(winnerSide: String, foundCount: Int, totalHiders: Int) {
        val room = _currentRoom.value
        val roundNum = room?.roundNumber?.toInt() ?: engineState.roundNumber
        emitRoundResult(
            winnerSide = winnerSide,
            foundCount = foundCount,
            totalHiders = totalHiders,
            roundNum = roundNum,
            room = room,
            playAudio = false, // engineState.finishRound already played win/lose audio locally
            writePhaseToRoom = true
        )
    }

    private fun emitRoundResult(
        winnerSide: String,
        foundCount: Int,
        totalHiders: Int,
        roundNum: Int,
        room: GameRoom?,
        playAudio: Boolean,
        writePhaseToRoom: Boolean
    ) {
        if (lastFinishedRoundNumber == roundNum && _roundResult.value != null) return
        lastFinishedRoundNumber = roundNum

        val lp = engineState.localPlayer()
        val myRole = if (room?.seekerId == currentUserId) "SEEKER" else (lp?.role ?: "HIDER")
        val localWon = (winnerSide == "SEEKER" && myRole == "SEEKER") || (winnerSide == "HIDERS" && myRole == "HIDER")
        val seekerName = resolveSeekerName(room)
        val survivingNames = engineState.players
            .filter { it.role == "HIDER" && !it.found }
            .map { it.displayName }
            .distinct()
            .take(5)
        val winnerLabel = if (winnerSide == "SEEKER") {
            "Победил искатель: $seekerName!"
        } else if (survivingNames.isNotEmpty()) {
            "Победили прячущиеся: ${survivingNames.joinToString(", ")}"
        } else {
            "Победили прячущиеся!"
        }

        if (playAudio) {
            if (localWon) audioEngine.playWin() else audioEngine.playLose()
        }

        val myFoundBonus = if (myRole == "SEEKER") foundCount * 20 else 0
        val coinsEarned = 20 + (if (localWon) 65 else 0) + myFoundBonus

        _roundResult.value = RoundResultSummary(
            winnerSide = winnerSide,
            localWon = localWon,
            coinsEarned = coinsEarned,
            foundCount = foundCount,
            totalHiders = totalHiders,
            roundNumber = roundNum,
            seekerName = seekerName,
            durationSeconds = (300 - engineState.hudSnapshot.remainingSec).coerceIn(1, 300),
            winnerLabel = winnerLabel,
            winnerNames = if (winnerSide == "SEEKER") listOf(seekerName) else survivingNames
        )
        engineState.showBanner(winnerLabel)
        showToast(winnerLabel)

        val shouldRecord = lastRecordedRoundNumber != roundNum
        if (shouldRecord) lastRecordedRoundNumber = roundNum

        viewModelScope.launch {
            val p = _profile.value
            if (shouldRecord && p != null) {
                repository.recordMatchResult(
                    profile = p,
                    won = localWon,
                    coinsEarned = coinsEarned,
                    foundCount = if (myRole == "SEEKER") foundCount else 0
                )
            }
            if (writePhaseToRoom && room != null && room.status != "FINISHED") {
                repository.advanceRoomPhase(room.roomCode, "FINISHED", 0L, winnerSide)
            }
        }
    }

    fun playNextRoundFromResult() {
        _roundResult.value = null
        val room = _currentRoom.value
        if (room != null && room.hostId == currentUserId) {
            startMatchAsHost()
        } else {
            navigate(AppRoute.FRIENDS_LOBBY)
        }
    }

    fun leaveCurrentRoom() {
        val room = _currentRoom.value
        roomObserveJob?.cancel()
        playersObserveJob?.cancel()
        positionSyncJob?.cancel()
        _currentRoom.value = null
        _roomPlayers.value = emptyList()
        _roundResult.value = null
        activeRoundStartedForNumber = -1
        lastFinishedRoundNumber = -1
        lastRecordedRoundNumber = -1
        if (room != null) {
            viewModelScope.launch {
                repository.leaveRoom(room.roomCode)
            }
        }
        navigate(AppRoute.MAIN_MENU)
    }

    fun detachListenersBeforeSignOut() {
        roomObserveJob?.cancel()
        playersObserveJob?.cancel()
        positionSyncJob?.cancel()
        hudPollJob?.cancel()
        audioEngine.stopMusic()
    }

    override fun onCleared() {
        super.onCleared()
        detachListenersBeforeSignOut()
        audioEngine.release()
    }
}
