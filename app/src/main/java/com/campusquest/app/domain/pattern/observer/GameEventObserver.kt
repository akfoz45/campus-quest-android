package com.campusquest.app.domain.pattern.observer

import com.campusquest.app.domain.model.ClueEntry
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CopyOnWriteArraySet

sealed interface GameEvent {
    val sessionId: String
    val timestampMillis: Long

    data class TaskStarted(
        override val sessionId: String,
        val taskId: String,
        val stationName: String,
        override val timestampMillis: Long
    ) : GameEvent

    data class WrongAnswerRecorded(
        override val sessionId: String,
        val taskId: String,
        val wrongAttempts: Int,
        override val timestampMillis: Long
    ) : GameEvent

    data class HintUnlocked(
        override val sessionId: String,
        val taskId: String,
        val hintIndex: Int,
        override val timestampMillis: Long
    ) : GameEvent

    data class TaskCompleted(
        override val sessionId: String,
        val taskId: String,
        val taskTitle: String,
        val earnedScore: Int,
        val totalSessionScore: Int,
        override val timestampMillis: Long
    ) : GameEvent

    data class ClueDiscovered(
        override val sessionId: String,
        val clue: ClueEntry,
        override val timestampMillis: Long
    ) : GameEvent

    data class TaskUnlocked(
        override val sessionId: String,
        val taskId: String,
        val taskTitle: String,
        override val timestampMillis: Long
    ) : GameEvent

    data class ScenarioCompleted(
        override val sessionId: String,
        val scenarioId: String,
        val finalScore: Int,
        override val timestampMillis: Long
    ) : GameEvent
}

/**
 * Observer Deseni (Observer): Oyun olaylarını dinleyen arayüz.
 * Aboneler yalnızca görünümleri, bildirimleri veya günlükleri günceller; puan vermez.
 */
fun interface GameEventObserver {
    fun onEvent(event: GameEvent)
}

/**
 * Observer Deseni (Subject): Aboneleri iş parçacığı güvenli (thread-safe) biçimde
 * yönetir ve olayları yayımlar.
 */
class GameEventManager {
    private val observers = CopyOnWriteArraySet<GameEventObserver>()

    fun subscribe(observer: GameEventObserver) {
        observers.add(observer)
    }

    fun unsubscribe(observer: GameEventObserver) {
        observers.remove(observer)
    }

    fun publish(event: GameEvent) {
        observers.forEach { it.onEvent(event) }
    }
}

/**
 * Somut Observer örneği: Oyun içi bildirim/etkinlik akışını bellekte tutar.
 * UI katmanındaki toast/banner bileşenleri ve testler bu geçmişi okuyabilir.
 */
class GameActivityLogObserver : GameEventObserver {
    private val _events = CopyOnWriteArrayList<GameEvent>()
    val events: List<GameEvent> get() = _events.toList()

    override fun onEvent(event: GameEvent) {
        _events.add(event)
    }

    fun clear() {
        _events.clear()
    }
}