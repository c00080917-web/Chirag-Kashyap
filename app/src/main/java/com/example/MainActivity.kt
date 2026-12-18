package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CareerRepository
import com.example.data.SettingsRepository
import com.example.game.GameOutcome
import com.example.game.GameViewModel
import com.example.game.ShopType
import com.example.ui.AuthScreen
import com.example.ui.CharacterSwitchOverlay
import com.example.ui.GameHud
import com.example.ui.GameWorldCanvas
import com.example.ui.OutcomeOverlay
import com.example.ui.PauseMapAndCareerModal
import com.example.ui.PhoneOverlay
import com.example.ui.ShopOverlay
import com.example.ui.WeaponWheelOverlay
import com.example.ui.signOutUser
import com.example.ui.theme.LosSantosTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LosSantosTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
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
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "Los Santos Player"
        key(uid) {
            LosSantosGameScreen(currentUserId = uid, displayName = displayName)
        }
    }
}

private enum class ActiveOverlay {
    NONE,
    CHARACTER_WHEEL,
    WEAPON_WHEEL,
    PAUSE_MAP,
    PHONE,
    SHOP_AMMU,
    SHOP_CUSTOMS
}

@Composable
fun LosSantosGameScreen(currentUserId: String, displayName: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val gameViewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                GameViewModel(
                    careerRepository = CareerRepository(db),
                    settingsRepository = SettingsRepository(app),
                    currentUserId = currentUserId,
                    displayName = displayName
                )
            }
        }
    )

    val snapshot by gameViewModel.worldState.collectAsStateWithLifecycle()
    val settings by gameViewModel.settings.collectAsStateWithLifecycle()
    val heistLogsState by gameViewModel.heistLogsState.collectAsStateWithLifecycle()

    var activeOverlay by remember { mutableStateOf(ActiveOverlay.NONE) }

    fun setOverlay(target: ActiveOverlay) {
        activeOverlay = target
        gameViewModel.setPaused(target != ActiveOverlay.NONE)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GameWorldCanvas(snapshot = snapshot)

        GameHud(
            snapshot = snapshot,
            soundEnabled = settings.soundEnabled,
            onMoveVector = gameViewModel::updateMoveVector,
            onSprintChanged = gameViewModel::setSprinting,
            onFireChanged = gameViewModel::setFiring,
            onGasChanged = gameViewModel::setGas,
            onBrakeChanged = gameViewModel::setBrake,
            onHandbrakeChanged = gameViewModel::setHandbrake,
            onEnterExitVehicle = { gameViewModel.engine.toggleEnterExitVehicle() },
            onSpecialAbility = { gameViewModel.engine.toggleSpecialAbility() },
            onHornSiren = { gameViewModel.engine.triggerHornOrSiren() },
            onCycleRadio = { gameViewModel.engine.cycleRadio() },
            onOpenWeaponWheel = { setOverlay(ActiveOverlay.WEAPON_WHEEL) },
            onOpenCharacterWheel = { setOverlay(ActiveOverlay.CHARACTER_WHEEL) },
            onOpenMapModal = { setOverlay(ActiveOverlay.PAUSE_MAP) },
            onOpenPhone = { setOverlay(ActiveOverlay.PHONE) },
            onOpenShop = { shop ->
                setOverlay(if (shop == ShopType.AMMU_NATION) ActiveOverlay.SHOP_AMMU else ActiveOverlay.SHOP_CUSTOMS)
            },
            onToggleSound = gameViewModel::toggleSound
        )

        when (activeOverlay) {
            ActiveOverlay.CHARACTER_WHEEL -> CharacterSwitchOverlay(
                current = snapshot.activeCharacter,
                onSelect = { hero -> gameViewModel.engine.switchProtagonist(hero) },
                onDismiss = { setOverlay(ActiveOverlay.NONE) }
            )
            ActiveOverlay.WEAPON_WHEEL -> WeaponWheelOverlay(
                snapshot = snapshot,
                onSelectWeapon = { w -> gameViewModel.engine.selectWeapon(w) },
                onBuyOrRefill = { w -> gameViewModel.engine.buyWeaponOrAmmo(w) },
                onDismiss = { setOverlay(ActiveOverlay.NONE) }
            )
            ActiveOverlay.PAUSE_MAP -> PauseMapAndCareerModal(
                snapshot = snapshot,
                heistLogsState = heistLogsState,
                settings = settings,
                onSetWaypoint = { wx, wy -> gameViewModel.engine.setWaypoint(wx, wy) },
                onStartMission = { m -> gameViewModel.engine.startMission(m) },
                onDeleteHeistLog = { id -> gameViewModel.deleteHeistLog(id) },
                onToggleSound = gameViewModel::toggleSound,
                onToggleAutoAim = gameViewModel::toggleAutoAim,
                onSignOut = {
                    setOverlay(ActiveOverlay.NONE)
                    signOutUser(credentialManager, scope)
                },
                onDismiss = { setOverlay(ActiveOverlay.NONE) }
            )
            ActiveOverlay.PHONE -> PhoneOverlay(
                snapshot = snapshot,
                onCallMechanic = { gameViewModel.engine.callMechanicSupercar() },
                onBribeCops = { gameViewModel.engine.bribeCops() },
                onOpenShop = { shop ->
                    setOverlay(if (shop == ShopType.AMMU_NATION) ActiveOverlay.SHOP_AMMU else ActiveOverlay.SHOP_CUSTOMS)
                },
                onActivateCheat = { code -> gameViewModel.engine.activateCheat(code) },
                onDismiss = { setOverlay(ActiveOverlay.NONE) }
            )
            ActiveOverlay.SHOP_AMMU -> ShopOverlay(
                shopType = ShopType.AMMU_NATION,
                snapshot = snapshot,
                onBuyWeaponOrAmmo = { w -> gameViewModel.engine.buyWeaponOrAmmo(w) },
                onBuyArmorHealth = { gameViewModel.engine.buyArmorAndHealth() },
                onResprayCar = { c -> gameViewModel.engine.resprayAndRepair(c) },
                onDismiss = { setOverlay(ActiveOverlay.NONE) }
            )
            ActiveOverlay.SHOP_CUSTOMS -> ShopOverlay(
                shopType = ShopType.LS_CUSTOMS,
                snapshot = snapshot,
                onBuyWeaponOrAmmo = { w -> gameViewModel.engine.buyWeaponOrAmmo(w) },
                onBuyArmorHealth = { gameViewModel.engine.buyArmorAndHealth() },
                onResprayCar = { c -> gameViewModel.engine.resprayAndRepair(c) },
                onDismiss = { setOverlay(ActiveOverlay.NONE) }
            )
            ActiveOverlay.NONE -> Unit
        }

        if (snapshot.outcome != GameOutcome.NONE) {
            OutcomeOverlay(
                outcome = snapshot.outcome,
                onRespawn = { gameViewModel.engine.respawnAfterOutcome() }
            )
        }
    }
}
