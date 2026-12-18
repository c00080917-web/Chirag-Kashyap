package com.example.game

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SantosSoundEngine
import com.example.data.CareerProfile
import com.example.data.CareerRepository
import com.example.data.GameSettings
import com.example.data.HeistLog
import com.example.data.SettingsRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

class GameViewModel(
    private val careerRepository: CareerRepository,
    private val settingsRepository: SettingsRepository,
    private val currentUserId: String,
    private val displayName: String
) : ViewModel() {

    val soundEngine = SantosSoundEngine()

    private val _inputControls = MutableStateFlow(InputControls())
    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private var hasHydratedFromCloud = false

    val engine = GameEngine(
        soundEngine = soundEngine,
        onCareerDirty = { snapshot -> saveCareerToCloud(snapshot) },
        onMissionCompleted = { mission, character, payout ->
            viewModelScope.launch {
                careerRepository.recordHeistCompletion(
                    userId = currentUserId,
                    missionId = mission.id,
                    missionTitle = mission.title,
                    characterId = character.name,
                    payout = payout,
                    rating = "GOLD"
                )
            }
        }
    )

    private val _worldState = MutableStateFlow(engine.snapshot())
    val worldState: StateFlow<WorldRenderSnapshot> = _worldState.asStateFlow()

    val settings: StateFlow<GameSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameSettings())

    val heistLogsState: StateFlow<CloudUiState<List<HeistLog>>> =
        careerRepository.observeHeistLogs(currentUserId)
            .map<List<HeistLog>, CloudUiState<List<HeistLog>>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("GameVM", "Error observing heist logs", root)
                emit(CloudUiState.Error(root.message ?: "Failed to load heist logs"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudUiState.Loading)

    private val _cloudSyncStatus = MutableStateFlow<String?>(null)
    val cloudSyncStatus: StateFlow<String?> = _cloudSyncStatus.asStateFlow()

    init {
        viewModelScope.launch {
            careerRepository.ensureProfileExists(currentUserId, displayName)
            careerRepository.observeProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w("GameVM", "Profile sync warning", firestoreError ?: error)
                }
                .collect { profile: CareerProfile? ->
                    if (profile != null && !hasHydratedFromCloud) {
                        hasHydratedFromCloud = true
                        engine.applyCloudProfile(profile)
                        _worldState.value = engine.snapshot()
                    }
                }
        }

        viewModelScope.launch {
            settings.collect { s ->
                soundEngine.isEnabled = s.soundEnabled
                _inputControls.value = _inputControls.value.copy(autoAimEnabled = s.autoAimEnabled)
            }
        }

        // Fixed 60fps simulation loop
        viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (true) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastTimeNs = nowNs
                if (!_isPaused.value) {
                    _worldState.value = engine.step(dt, _inputControls.value)
                }
                delay(16L)
            }
        }
    }

    fun updateMoveVector(x: Float, y: Float) {
        _inputControls.value = _inputControls.value.copy(moveX = x, moveY = y)
    }

    fun setSprinting(sprinting: Boolean) {
        _inputControls.value = _inputControls.value.copy(sprinting = sprinting)
    }

    fun setFiring(firing: Boolean) {
        _inputControls.value = _inputControls.value.copy(firing = firing)
    }

    fun setGas(gas: Boolean) {
        _inputControls.value = _inputControls.value.copy(gas = gas)
    }

    fun setBrake(brake: Boolean) {
        _inputControls.value = _inputControls.value.copy(brake = brake)
    }

    fun setSteer(steer: Float) {
        _inputControls.value = _inputControls.value.copy(steer = steer)
    }

    fun setHandbrake(handbrake: Boolean) {
        _inputControls.value = _inputControls.value.copy(handbrake = handbrake)
    }

    fun setPaused(paused: Boolean) {
        _isPaused.value = paused
    }

    fun toggleSound() {
        viewModelScope.launch {
            settingsRepository.setSoundEnabled(!settings.value.soundEnabled)
        }
    }

    fun toggleAutoAim() {
        viewModelScope.launch {
            settingsRepository.setAutoAimEnabled(!settings.value.autoAimEnabled)
        }
    }

    fun deleteHeistLog(logId: String) {
        viewModelScope.launch {
            careerRepository.deleteHeistLog(currentUserId, logId)
        }
    }

    private fun saveCareerToCloud(snapshot: WorldRenderSnapshot) {
        viewModelScope.launch {
            val result = careerRepository.saveProgress(
                userId = currentUserId,
                activeCharacter = snapshot.activeCharacter.name,
                cash = snapshot.cash,
                completedMissions = snapshot.completedMissions.toList(),
                unlockedWeapons = snapshot.unlockedWeapons.map { it.name },
                ownedVehicleColor = snapshot.ownedVehicleColor.name,
                totalArrests = snapshot.totalArrests,
                totalEliminations = snapshot.totalEliminations,
                highestWantedLevel = snapshot.highestWantedLevel
            )
            _cloudSyncStatus.value = if (result.isSuccess) "Cloud Saved" else "Offline Mode"
        }
    }
}
