package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.AudioEngine
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.GameRepository
import com.example.data.SettingsStore
import com.example.engine3d.GameEngineState
import com.example.engine3d.GameRenderer
import com.example.engine3d.RenderMode
import com.example.model.AppRoute
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.CharacterScreen
import com.example.ui.screens.DailyRewardsDialog
import com.example.ui.screens.FriendsLobbyScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.LeaderboardDialog
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MapSelectScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.PryatkiTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextAlign

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PryatkiTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val firebaseReady = remember(context) {
        try {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        } catch (_: Exception) {
            false
        }
    }

    if (!firebaseReady) {
        val previewEngine = remember { GameEngineState(AudioEngine()).apply { renderMode = RenderMode.MENU } }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(IndigoDeep),
            contentAlignment = Alignment.Center
        ) {
            Game3DViewport(engineState = previewEngine, modifier = Modifier.fillMaxSize())
            Surface(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .border(1.5.dp, GlassBorder, RoundedCornerShape(28.dp)),
                shape = RoundedCornerShape(28.dp),
                color = IndigoCard.copy(alpha = 0.92f)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Прятки 3D",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextWhite,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Не найден конфиг Firebase (google-services.json).",
                        style = MaterialTheme.typography.titleMedium,
                        color = CyanElectric,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Эта сборка с GitHub была сделана без секрета GOOGLE_SERVICES_JSON. Добавьте содержимое app/google-services.json в Settings → Secrets and variables → Actions и пересоберите APK, чтобы заработали вход через Google и онлайн-игра.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        // Show a gorgeous live-rotating 3D Hide-and-Seek world behind the Sign-In card!
        val previewEngine = remember { GameEngineState(AudioEngine()).apply { renderMode = RenderMode.MENU } }
        Box(modifier = Modifier.fillMaxSize().background(IndigoDeep)) {
            Game3DViewport(engineState = previewEngine, modifier = Modifier.fillMaxSize())
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        key(user.uid) {
            AuthenticatedGameApp(
                currentUserId = user.uid,
                initialDisplayName = user.displayName ?: "Игрок"
            )
        }
    }
}

@Composable
private fun AuthenticatedGameApp(
    currentUserId: String,
    initialDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = if (dbId.isBlank() || dbId == "(default)") {
                    FirebaseFirestore.getInstance()
                } else {
                    FirebaseFirestore.getInstance(dbId)
                }
                GameViewModel(
                    repository = GameRepository(db),
                    settingsStore = SettingsStore(app),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val route by vm.route.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val leaderboard by vm.leaderboard.collectAsStateWithLifecycle()
    val room by vm.currentRoom.collectAsStateWithLifecycle()
    val roomPlayers by vm.roomPlayers.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val hud by vm.hud.collectAsStateWithLifecycle()
    val roundResult by vm.roundResult.collectAsStateWithLifecycle()
    val toast by vm.toastMessage.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val showDaily by vm.showDailyDialog.collectAsStateWithLifecycle()
    val showLeaderboard by vm.showLeaderboardDialog.collectAsStateWithLifecycle()
    val targetPlayers by vm.lobbyTargetPlayers.collectAsStateWithLifecycle()
    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val adminRooms by vm.adminRooms.collectAsStateWithLifecycle()
    val adminLoading by vm.adminLoading.collectAsStateWithLifecycle()
    val adminError by vm.adminError.collectAsStateWithLifecycle()

    val todayEpochDay = remember { System.currentTimeMillis() / 86_400_000L }
    val canClaimDaily = (profile?.lastDailyClaimDay ?: 0L) < todayEpochDay

    Box(modifier = Modifier.fillMaxSize().background(IndigoDeep)) {
        // Persistent shared OpenGL ES 2.0 3D viewport (zero context rebuild across screens!)
        Game3DViewport(
            engineState = vm.engineState,
            graphicsQuality = settings.graphicsQuality,
            modifier = Modifier.fillMaxSize()
        )

        when (route) {
            AppRoute.MAIN_MENU -> MainMenuScreen(
                profile = profile,
                selectedMap = settings.selectedMap,
                isBusy = isBusy,
                canClaimDaily = canClaimDaily,
                isAdmin = vm.isAdmin,
                onQuickPlay = { vm.startQuickMatch() },
                onNavigate = { vm.navigate(it) },
                onOpenDaily = { vm.setDailyDialogVisible(true) },
                onOpenLeaderboard = { vm.setLeaderboardDialogVisible(true) }
            )

            AppRoute.MAP_SELECT -> MapSelectScreen(
                selectedMap = settings.selectedMap,
                onSelectMap = { vm.selectMap(it) },
                onPlaySelected = { vm.startQuickMatch() },
                onBack = { vm.navigate(AppRoute.MAIN_MENU) }
            )

            AppRoute.FRIENDS_LOBBY -> FriendsLobbyScreen(
                currentUserId = currentUserId,
                room = room,
                players = roomPlayers,
                selectedMap = settings.selectedMap,
                fillWithBots = settings.fillWithBots,
                targetPlayers = targetPlayers,
                isBusy = isBusy,
                onCreateRoom = { openMatch -> vm.createFriendRoom(openMatch) },
                onJoinRoom = { code -> vm.joinFriendRoom(code) },
                onSelectMap = { vm.selectMap(it) },
                onToggleBots = { vm.setFillWithBots(it) },
                onChangeTargetPlayers = { vm.setLobbyTargetPlayers(it) },
                onStartMatch = { vm.startMatchAsHost() },
                onLeaveRoom = { vm.leaveCurrentRoom() },
                onCopiedToast = { vm.showToast("Код скопирован!") },
                onBack = { vm.navigate(AppRoute.MAIN_MENU) }
            )

            AppRoute.SHOP -> ShopScreen(
                profile = profile,
                equippedGadgetId = settings.equippedGadgetId,
                onDragRotate = { dx, dy -> vm.engineState.addCameraDrag(dx, dy) },
                onBuyChar = { vm.buyCharacter(it) },
                onEquipChar = { vm.equipCharacter(it) },
                onBuyAccessory = { vm.buyAccessory(it) },
                onEquipAccessory = { vm.equipAccessory(it) },
                onBuyGadget = { vm.buyGadget(it) },
                onEquipGadget = { vm.equipGadget(it) },
                onBack = { vm.navigate(AppRoute.MAIN_MENU) }
            )

            AppRoute.CHARACTER -> CharacterScreen(
                profile = profile,
                equippedGadgetId = settings.equippedGadgetId,
                onDragRotate = { dx, dy -> vm.engineState.addCameraDrag(dx, dy) },
                onEquipChar = { vm.equipCharacter(it) },
                onEquipColor = { vm.equipShirtColor(it) },
                onEquipAccessory = { vm.equipAccessory(it) },
                onOpenShop = { vm.navigate(AppRoute.SHOP) },
                onBack = { vm.navigate(AppRoute.MAIN_MENU) }
            )

            AppRoute.SETTINGS -> SettingsScreen(
                profile = profile,
                settings = settings,
                onChangeSensitivity = { vm.setCameraSensitivity(it) },
                onChangeQuality = { vm.setGraphicsQuality(it) },
                onToggleSfx = { vm.setSfxEnabled(it) },
                onToggleMusic = { vm.setMusicEnabled(it) },
                onSaveNickname = { vm.updateNickname(it) },
                onSignOut = {
                    vm.detachListenersBeforeSignOut()
                    signOut(credentialManager, scope)
                },
                onBack = { vm.navigate(AppRoute.MAIN_MENU) }
            )

            AppRoute.ADMIN -> AdminPanelScreen(
                currentUserId = currentUserId,
                users = adminUsers,
                rooms = adminRooms,
                isLoading = adminLoading,
                errorMessage = adminError,
                onRefresh = { vm.refreshAdminData() },
                onAdjustCoins = { uid, name, delta -> vm.adminAdjustCoins(uid, name, delta) },
                onSetCoins = { uid, name, exact -> vm.adminSetCoins(uid, name, exact) },
                onUnlockAll = { uid, name -> vm.adminUnlockAllForUser(uid, name) },
                onDeleteRoom = { code -> vm.adminDeleteRoom(code) },
                onBack = { vm.navigate(AppRoute.MAIN_MENU) }
            )

            AppRoute.GAMEPLAY -> GameplayScreen(
                hud = hud,
                roomCode = room?.roomCode,
                isHost = room?.hostId == currentUserId,
                roundResult = roundResult,
                onJoystick = { x, y ->
                    vm.engineState.joyX = x
                    vm.engineState.joyY = y
                },
                onCameraDrag = { dx, dy -> vm.engineState.addCameraDrag(dx, dy) },
                onJump = { vm.engineState.requestJump() },
                onToggleCrouch = { vm.engineState.toggleCrouch() },
                onToggleSprint = { vm.toggleSprint() },
                onActivateGadget = { vm.activateGadget() },
                onInteract = { vm.engineState.requestInteract() },
                onNextRound = { vm.playNextRoundFromResult() },
                onExitMatch = { vm.leaveCurrentRoom() }
            )
        }

        if (showDaily) {
            DailyRewardsDialog(
                profile = profile,
                canClaim = canClaimDaily,
                onClaim = { vm.claimDailyReward() },
                onDismiss = { vm.setDailyDialogVisible(false) }
            )
        }

        if (showLeaderboard) {
            LeaderboardDialog(
                entries = leaderboard,
                currentUserId = currentUserId,
                onDismiss = { vm.setLeaderboardDialogVisible(false) }
            )
        }

        // Floating toast feedback
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = IndigoDeep.copy(alpha = 0.94f),
                modifier = Modifier.border(1.5.dp, CyanElectric, RoundedCornerShape(50))
            ) {
                Text(
                    text = toast.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextWhite,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
fun Game3DViewport(
    engineState: GameEngineState,
    graphicsQuality: com.example.model.GraphicsQuality = com.example.model.GraphicsQuality.MEDIUM,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }
    val currentScale by androidx.compose.runtime.rememberUpdatedState(graphicsQuality.renderScale)

    fun applySurfaceScale(view: GLSurfaceView, w: Int, h: Int, scale: Float) {
        if (w <= 0 || h <= 0) return
        if (scale >= 0.99f) {
            view.holder.setSizeFromLayout()
        } else {
            val targetW = (w * scale).toInt().coerceAtLeast(320)
            val targetH = (h * scale).toInt().coerceAtLeast(240)
            view.holder.setFixedSize(targetW, targetH)
        }
    }

    LaunchedEffect(graphicsQuality, glViewRef) {
        val view = glViewRef ?: return@LaunchedEffect
        view.post {
            applySurfaceScale(view, view.width, view.height, graphicsQuality.renderScale)
        }
    }

    DisposableEffect(glViewRef) {
        val view = glViewRef
        val layoutListener = android.view.View.OnLayoutChangeListener { v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            val newW = right - left
            val newH = bottom - top
            val oldW = oldRight - oldLeft
            val oldH = oldBottom - oldTop
            if ((newW != oldW || newH != oldH) && v is GLSurfaceView) {
                v.post { applySurfaceScale(v, newW, newH, currentScale) }
            }
        }
        view?.addOnLayoutChangeListener(layoutListener)
        onDispose {
            view?.removeOnLayoutChangeListener(layoutListener)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewRef?.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glViewRef?.onPause()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setEGLContextClientVersion(2)
                preserveEGLContextOnPause = true
                setRenderer(GameRenderer(engineState))
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                glViewRef = this
            }
        }
    )
}
