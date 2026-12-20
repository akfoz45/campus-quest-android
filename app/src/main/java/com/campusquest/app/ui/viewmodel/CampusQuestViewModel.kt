package com.campusquest.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.campusquest.app.data.local.CampusQuestDatabase
import com.campusquest.app.data.repository.RoomGameRepository
import com.campusquest.app.data.seed.DefaultScenarioProvider
import com.campusquest.app.domain.engine.EngineOutcome
import com.campusquest.app.domain.engine.GameEngine
import com.campusquest.app.domain.model.GameSession
import com.campusquest.app.domain.model.Scenario
import com.campusquest.app.domain.pattern.adapter.ManualStationCodeAdapter
import com.campusquest.app.domain.pattern.adapter.StationCodeAdapter
import com.campusquest.app.domain.pattern.adapter.StationCodePayload
import com.campusquest.app.domain.pattern.observer.GameEvent
import com.campusquest.app.domain.pattern.observer.GameEventObserver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BannerType {
    INFO,
    SUCCESS,
    ERROR
}

data class UiBanner(
    val message: String,
    val type: BannerType
)

data class ActivityLogItem(
    val message: String,
    val timestampMillis: Long
)

data class CampusQuestUiState(
    val isLoading: Boolean = true,
    val isActionInProgress: Boolean = false,
    val errorMessage: String? = null,
    val availableScenarios: List<Scenario>,
    val selectedScenario: Scenario,
    val activeSession: GameSession? = null,
    val resumableSession: GameSession? = null,
    val viewedHistorySession: GameSession? = null,
    val sessionHistory: List<GameSession> = emptyList(),
    val activityLog: List<ActivityLogItem> = emptyList(),
    val banner: UiBanner? = null,
    val pendingTaskNavigationId: String? = null,
    val pendingResultsNavigation: Boolean = false
)

private const val MAX_ACTIVITY_LOG_SIZE = 100

/**
 * MVVM Deseni (ViewModel): Jetpack Compose ekranları ile GameEngine/Repository
 * katmanları arasında tek yönlü veri akışı (UDF) sağlar.
 */
class CampusQuestViewModel(
    private val engine: GameEngine,
    scenarios: List<Scenario> = listOf(DefaultScenarioProvider.buildMissingResearchFileScenario()),
    private val manualAdapter: StationCodeAdapter<String> = ManualStationCodeAdapter()
) : ViewModel() {

    private val scenarioList: List<Scenario> = scenarios.also {
        require(it.isNotEmpty()) { "En az bir senaryo sağlanmalıdır." }
    }

    private val _uiState = MutableStateFlow(
        CampusQuestUiState(
            availableScenarios = scenarioList,
            selectedScenario = scenarioList.first()
        )
    )
    val uiState: StateFlow<CampusQuestUiState> = _uiState.asStateFlow()

    /**
     * Observer Deseni abonesi: Yalnızca oyun olaylarını UI etkinlik günlüğüne ekler.
     * Puan hesaplama veya kalıcı veri yazma sorumluluğu yoktur.
     */
    private val eventObserver = GameEventObserver { event ->
        val item = formatEvent(event)
        _uiState.update { state ->
            state.copy(
                activityLog = (listOf(item) + state.activityLog).take(MAX_ACTIVITY_LOG_SIZE)
            )
        }
    }

    init {
        engine.eventManager.subscribe(eventObserver)
        loadInitialData()
    }

    override fun onCleared() {
        engine.eventManager.unsubscribe(eventObserver)
        super.onCleared()
    }

    fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val scenarioId = _uiState.value.selectedScenario.id
                val resumable = engine.getActiveSession(scenarioId)
                val history = engine.getSessionHistory()
                resumable to history
            }.onSuccess { (resumable, history) ->
                _uiState.update { state ->
                    val refreshedActive = state.activeSession?.let { active ->
                        history.firstOrNull { it.sessionId == active.sessionId }
                    }
                    state.copy(
                        isLoading = false,
                        resumableSession = resumable,
                        sessionHistory = history,
                        activeSession = refreshedActive,
                        viewedHistorySession = state.viewedHistorySession ?: resumable ?: history.firstOrNull()
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = throwable.message ?: "Veriler yüklenirken bir hata oluştu."
                    )
                }
            }
        }
    }

    fun refreshData() {
        loadInitialData()
    }

    fun selectScenario(scenarioId: String) {
        val target = _uiState.value.availableScenarios.firstOrNull { it.id == scenarioId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(selectedScenario = target, errorMessage = null) }
            runCatching {
                val resumable = engine.getActiveSession(target.id)
                val history = engine.getSessionHistory()
                resumable to history
            }.onSuccess { (resumable, history) ->
                _uiState.update {
                    it.copy(
                        resumableSession = resumable,
                        sessionHistory = history
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(errorMessage = throwable.message ?: "Senaryo bilgileri yüklenemedi.")
                }
            }
        }
    }

    fun startNewGame() {
        if (_uiState.value.isActionInProgress) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, errorMessage = null) }
            runCatching {
                val scenario = _uiState.value.selectedScenario
                val session = engine.startNewSession(scenario)
                val history = engine.getSessionHistory()
                session to history
            }.onSuccess { (session, history) ->
                _uiState.update {
                    it.copy(
                        isActionInProgress = false,
                        activeSession = session,
                        resumableSession = session,
                        viewedHistorySession = session,
                        sessionHistory = history,
                        activityLog = emptyList(),
                        pendingTaskNavigationId = null,
                        pendingResultsNavigation = false,
                        banner = UiBanner(
                            message = "Yeni oyun oturumu başlatıldı. İlk istasyon: Araştırma Ofisi (T1).",
                            type = BannerType.INFO
                        )
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isActionInProgress = false,
                        errorMessage = throwable.message ?: "Yeni oyun başlatılamadı."
                    )
                }
            }
        }
    }

    fun resumeGame() {
        val resumable = _uiState.value.resumableSession ?: return
        resumeSession(resumable.sessionId)
    }

    fun resumeSession(sessionId: String) {
        viewModelScope.launch {
            runCatching {
                engine.getSession(sessionId)
            }.onSuccess { latest ->
                if (latest != null) {
                    _uiState.update {
                        it.copy(
                            activeSession = latest,
                            resumableSession = if (!latest.isCompleted) latest else it.resumableSession,
                            viewedHistorySession = latest,
                            banner = UiBanner(
                                message = "Önceki oturuma devam ediliyor (${latest.totalScore} puan).",
                                type = BannerType.INFO
                            )
                        )
                    }
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(errorMessage = throwable.message ?: "Oturum yüklenemedi.")
                }
            }
        }
    }

    fun viewSessionInResults(sessionId: String) {
        viewModelScope.launch {
            runCatching {
                engine.getSession(sessionId)
            }.onSuccess { loaded ->
                if (loaded != null) {
                    _uiState.update { it.copy(viewedHistorySession = loaded) }
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(errorMessage = throwable.message ?: "Oturum ayrıntıları yüklenemedi.")
                }
            }
        }
    }

    fun submitManualStationCode(rawInput: String) {
        val payload = manualAdapter.adapt(rawInput)
        if (payload == null) {
            _uiState.update {
                it.copy(
                    banner = UiBanner(
                        message = "Lütfen geçerli bir istasyon kodu girin (örn. CQ|SC01|T1).",
                        type = BannerType.ERROR
                    )
                )
            }
            return
        }
        handleStationPayload(payload)
    }

    fun handleStationPayload(payload: StationCodePayload) {
        val stateSnapshot = _uiState.value
        if (stateSnapshot.isActionInProgress) return
        val activeSession = stateSnapshot.activeSession
        if (activeSession == null) {
            _uiState.update {
                it.copy(
                    banner = UiBanner(
                        message = "İstasyon kodu taramadan önce bir oyun oturumu başlatmalısınız.",
                        type = BannerType.ERROR
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            runCatching {
                val outcome = engine.handleStationCode(
                    sessionId = activeSession.sessionId,
                    scenario = stateSnapshot.selectedScenario,
                    rawCode = payload.rawCode
                )
                // Yalnızca durum gerçekten değiştiğinde (yeni başlatma) veritabanını yeniden oku
                val refreshed = if (outcome is EngineOutcome.TaskActivated && !outcome.alreadyActive) {
                    engine.getSession(activeSession.sessionId)
                } else {
                    null
                }
                outcome to refreshed
            }.onSuccess { (outcome, refreshed) ->
                val (banner, taskNavId) = when (outcome) {
                    is EngineOutcome.TaskActivated -> UiBanner(
                        message = "[${payload.sourceLabel}] ${outcome.message}",
                        type = if (outcome.alreadyActive) BannerType.INFO else BannerType.SUCCESS
                    ) to outcome.taskId

                    is EngineOutcome.AlreadyCompletedInfo -> UiBanner(
                        message = "[${payload.sourceLabel}] ${outcome.message} (${outcome.earnedScore} puan)",
                        type = BannerType.INFO
                    ) to outcome.taskId

                    is EngineOutcome.Error -> {
                        val unmetSuffix = if (outcome.unmetPrerequisiteIds.isNotEmpty()) {
                            " Eksik önkoşullar: ${outcome.unmetPrerequisiteIds.sorted().joinToString(", ")}"
                        } else {
                            ""
                        }
                        UiBanner(
                            message = "${outcome.message}$unmetSuffix",
                            type = BannerType.ERROR
                        ) to null
                    }

                    else -> UiBanner(
                        message = "İstasyon kodu işlendi.",
                        type = BannerType.INFO
                    ) to null
                }

                _uiState.update { state ->
                    val updatedSession = refreshed ?: state.activeSession
                    val updatedHistory = if (refreshed != null) {
                        state.sessionHistory.map {
                            if (it.sessionId == refreshed.sessionId) refreshed else it
                        }
                    } else {
                        state.sessionHistory
                    }
                    state.copy(
                        isActionInProgress = false,
                        activeSession = updatedSession,
                        resumableSession = if (refreshed != null && !refreshed.isCompleted) {
                            refreshed
                        } else {
                            state.resumableSession
                        },
                        sessionHistory = updatedHistory,
                        banner = banner,
                        pendingTaskNavigationId = taskNavId
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isActionInProgress = false,
                        banner = UiBanner(
                            message = throwable.message ?: "İstasyon kodu doğrulanırken hata oluştu.",
                            type = BannerType.ERROR
                        )
                    )
                }
            }
        }
    }

    fun submitAnswer(taskId: String, answer: String) {
        val stateSnapshot = _uiState.value
        if (stateSnapshot.isActionInProgress) return
        val activeSession = stateSnapshot.activeSession ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            runCatching {
                val outcome = engine.submitAnswer(
                    sessionId = activeSession.sessionId,
                    scenario = stateSnapshot.selectedScenario,
                    taskId = taskId,
                    answer = answer
                )
                val refreshed = when (outcome) {
                    is EngineOutcome.AnswerAccepted,
                    is EngineOutcome.AnswerRejected -> engine.getSession(activeSession.sessionId)
                    else -> null
                }
                val resumable = if (outcome is EngineOutcome.AnswerAccepted) {
                    engine.getActiveSession(stateSnapshot.selectedScenario.id)
                } else {
                    stateSnapshot.resumableSession
                }
                val history = if (outcome is EngineOutcome.AnswerAccepted) {
                    engine.getSessionHistory()
                } else {
                    null
                }
                Triple(outcome, refreshed, resumable to history)
            }.onSuccess { (outcome, refreshed, resumableAndHistory) ->
                val (resumable, history) = resumableAndHistory
                var navigateResults = false
                val banner = when (outcome) {
                    is EngineOutcome.AnswerAccepted -> {
                        navigateResults = outcome.scenarioCompleted
                        val unlockInfo = if (outcome.newlyUnlockedTaskIds.isNotEmpty()) {
                            " Açılan görevler: ${outcome.newlyUnlockedTaskIds.joinToString(", ")}."
                        } else {
                            ""
                        }
                        val completionInfo = if (outcome.scenarioCompleted) {
                            " Tüm senaryo tamamlandı! Toplam: ${outcome.totalSessionScore} puan."
                        } else {
                            ""
                        }
                        UiBanner(
                            message = "${outcome.message} (+${outcome.earnedScore} puan).$unlockInfo$completionInfo",
                            type = BannerType.SUCCESS
                        )
                    }

                    is EngineOutcome.AnswerRejected -> UiBanner(
                        message = "${outcome.message} (Toplam yanlış deneme: ${outcome.wrongAttempts})",
                        type = BannerType.ERROR
                    )

                    is EngineOutcome.AlreadyCompletedInfo -> UiBanner(
                        message = "${outcome.message} (${outcome.earnedScore} puan)",
                        type = BannerType.INFO
                    )

                    is EngineOutcome.Error -> UiBanner(
                        message = outcome.message,
                        type = BannerType.ERROR
                    )

                    else -> UiBanner(
                        message = "Cevap işlendi.",
                        type = BannerType.INFO
                    )
                }

                _uiState.update { state ->
                    state.copy(
                        isActionInProgress = false,
                        activeSession = refreshed ?: state.activeSession,
                        resumableSession = resumable,
                        sessionHistory = history ?: state.sessionHistory,
                        viewedHistorySession = if (navigateResults) refreshed else state.viewedHistorySession,
                        banner = banner,
                        pendingResultsNavigation = navigateResults
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isActionInProgress = false,
                        banner = UiBanner(
                            message = throwable.message ?: "Cevap kaydedilirken hata oluştu.",
                            type = BannerType.ERROR
                        )
                    )
                }
            }
        }
    }

    fun requestHint(taskId: String, hintIndex: Int) {
        val stateSnapshot = _uiState.value
        if (stateSnapshot.isActionInProgress) return
        val activeSession = stateSnapshot.activeSession ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            runCatching {
                val outcome = engine.requestHint(
                    sessionId = activeSession.sessionId,
                    scenario = stateSnapshot.selectedScenario,
                    taskId = taskId,
                    hintIndex = hintIndex
                )
                val refreshed = if (outcome is EngineOutcome.HintDelivered && !outcome.wasAlreadyUnlocked) {
                    engine.getSession(activeSession.sessionId)
                } else {
                    null
                }
                outcome to refreshed
            }.onSuccess { (outcome, refreshed) ->
                val banner = when (outcome) {
                    is EngineOutcome.HintDelivered -> {
                        val penaltyNote = if (outcome.wasAlreadyUnlocked) {
                            "Bu ipucu daha önce açılmıştı; ek ceza uygulanmadı."
                        } else {
                            "İpucu ${outcome.hint.index} açıldı (-10 puan ceza kaydedildi)."
                        }
                        UiBanner(message = penaltyNote, type = BannerType.INFO)
                    }

                    is EngineOutcome.Error -> UiBanner(
                        message = outcome.message,
                        type = BannerType.ERROR
                    )

                    else -> UiBanner(
                        message = "İpucu isteği işlendi.",
                        type = BannerType.INFO
                    )
                }

                _uiState.update {
                    it.copy(
                        isActionInProgress = false,
                        activeSession = refreshed ?: it.activeSession,
                        banner = banner
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isActionInProgress = false,
                        banner = UiBanner(
                            message = throwable.message ?: "İpucu alınırken hata oluştu.",
                            type = BannerType.ERROR
                        )
                    )
                }
            }
        }
    }

    fun consumeTaskNavigation() {
        _uiState.update { it.copy(pendingTaskNavigationId = null) }
    }

    fun consumeResultsNavigation() {
        _uiState.update { it.copy(pendingResultsNavigation = false) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(banner = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun formatEvent(event: GameEvent): ActivityLogItem {
        val text = when (event) {
            is GameEvent.TaskStarted ->
                "${event.taskId} (${event.stationName}) istasyonunda başlatıldı."
            is GameEvent.WrongAnswerRecorded ->
                "${event.taskId} için yanlış deneme kaydedildi (Toplam: ${event.wrongAttempts})."
            is GameEvent.HintUnlocked ->
                "${event.taskId} görevinde ${event.hintIndex}. ipucu açıldı."
            is GameEvent.TaskCompleted ->
                "${event.taskId} (${event.taskTitle}) tamamlandı: +${event.earnedScore} puan (Oturum: ${event.totalSessionScore})."
            is GameEvent.ClueDiscovered ->
                "Yeni ipucu günlüğe eklendi: ${event.clue.title} (${event.clue.stationName})."
            is GameEvent.TaskUnlocked ->
                "Yeni görev açıldı: ${event.taskId} (${event.taskTitle})."
            is GameEvent.ScenarioCompleted ->
                "Senaryo (${event.scenarioId}) tamamlandı! Nihai puan: ${event.finalScore}."
        }
        return ActivityLogItem(message = text, timestampMillis = event.timestampMillis)
    }
}

class CampusQuestViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CampusQuestViewModel::class.java)) {
            val database = CampusQuestDatabase.getInstance(context.applicationContext)
            val repository = RoomGameRepository(database.gameDao())
            val engine = GameEngine(repository = repository)
            return CampusQuestViewModel(engine = engine) as T
        }
        throw IllegalArgumentException("Bilinmeyen ViewModel sınıfı: ${modelClass.name}")
    }
}
