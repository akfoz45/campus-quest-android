package com.campusquest.app.domain

import com.campusquest.app.domain.model.AnswerType
import com.campusquest.app.domain.model.Hint
import com.campusquest.app.domain.model.TaskDefinition
import com.campusquest.app.domain.pattern.builder.ScenarioBuilder
import com.campusquest.app.domain.pattern.builder.ScenarioValidationException
import com.campusquest.app.domain.pattern.observer.GameActivityLogObserver
import com.campusquest.app.domain.pattern.observer.GameEvent
import com.campusquest.app.domain.pattern.observer.GameEventManager
import com.campusquest.app.domain.pattern.strategy.MultipleChoiceValidationStrategy
import com.campusquest.app.domain.pattern.strategy.NumericValidationStrategy
import com.campusquest.app.domain.pattern.strategy.ShortTextValidationStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class DomainHardeningTest {

    @Test
    fun shortTextStrategy_handlesTurkishDottedIAndWhitespaceSafely() {
        val strategy = ShortTextValidationStrategy(expectedAnswer = "ARSIV", ignoreCase = true)
        assertTrue(strategy.validate("ARSIV"))
        assertTrue(strategy.validate("  arsiv  "))
        assertTrue(strategy.validate("ARSİV"))
        assertTrue(strategy.validate("arsıv"))
        assertFalse(strategy.validate("   "))
        assertFalse(strategy.validate("ARŞİV"))
    }

    @Test
    fun multipleChoiceStrategy_normalizesTurkishCase() {
        val strategy = MultipleChoiceValidationStrategy("Kütüphane ve Laboratuvar", ignoreCase = true)
        assertTrue(strategy.validate("  kütüphane ve laboratuvar "))
        assertTrue(strategy.validate("KÜTÜPHANE VE LABORATUVAR"))
        assertFalse(strategy.validate("Kütüphane"))
    }

    @Test
    fun numericStrategy_rejectsNonFiniteInputsAndAcceptsCommaDecimals() {
        val strategy = NumericValidationStrategy(expectedValue = 404.0, tolerance = 0.01)
        assertTrue(strategy.validate("404"))
        assertTrue(strategy.validate(" 404,005 "))
        assertTrue(strategy.validate("403.995"))
        assertFalse(strategy.validate("NaN"))
        assertFalse(strategy.validate("Infinity"))
        assertFalse(strategy.validate("-Infinity"))
        assertFalse(strategy.validate("404.05"))
    }

    @Test
    fun scenarioBuilder_rejectsGroupHierarchyCycleAndDuplicateHintIndices() {
        try {
            ScenarioBuilder()
                .setMetadata("SC_CYCLIC", "Döngülü Grup", "Test")
                .addGroup(id = "G1", title = "Grup 1", parentGroupId = "G2")
                .addGroup(id = "G2", title = "Grup 2", parentGroupId = "G1")
                .addTask(sampleTask("T1", "SC_CYCLIC", "G1", listOf(Hint(1, "İpucu"))))
                .build()
            fail("Döngüsel grup hiyerarşisi reddedilmeliydi.")
        } catch (expected: ScenarioValidationException) {
            assertTrue(expected.message!!.contains("Döngüsel görev grubu"))
        }

        try {
            ScenarioBuilder()
                .setMetadata("SC_DUP_HINT", "Yinelenen İpucu", "Test")
                .addGroup(id = "G1", title = "Grup 1")
                .addTask(sampleTask("T1", "SC_DUP_HINT", "G1", listOf(Hint(1, "A"), Hint(1, "B"))))
                .build()
            fail("Yinelenen ipucu numarası reddedilmeliydi.")
        } catch (expected: ScenarioValidationException) {
            assertTrue(expected.message!!.contains("yinelenen ipucu"))
        }
    }

    @Test
    fun gameEventManager_unsubscribeStopsFurtherNotifications() {
        val manager = GameEventManager()
        val observer = GameActivityLogObserver()
        manager.subscribe(observer)

        manager.publish(GameEvent.TaskStarted("s1", "T1", "Ofis", 100L))
        assertEquals(1, observer.events.size)

        manager.unsubscribe(observer)
        manager.publish(GameEvent.TaskStarted("s1", "T2", "Kütüphane", 200L))
        assertEquals(1, observer.events.size)
    }

    private fun sampleTask(
        id: String,
        scenarioId: String,
        groupId: String,
        hints: List<Hint>
    ): TaskDefinition = TaskDefinition(
        id = id,
        scenarioId = scenarioId,
        groupId = groupId,
        title = "Görev $id",
        stationName = "İstasyon $id",
        storyPrompt = "Not",
        question = "Soru?",
        answerType = AnswerType.SHORT_TEXT,
        validationStrategy = ShortTextValidationStrategy("OK"),
        hints = hints,
        clueTitle = "İpucu",
        clueContent = "İçerik",
        stationCode = "CQ|$scenarioId|$id"
    )
}
