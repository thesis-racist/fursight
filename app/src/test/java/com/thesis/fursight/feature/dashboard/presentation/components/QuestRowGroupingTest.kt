package com.thesis.fursight.feature.dashboard.presentation.components

import com.thesis.fursight.feature.dashboard.presentation.state.CareQuest
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuestKind
import com.thesis.fursight.feature.dashboard.presentation.state.CareQuestStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestRowGroupingTest {
    private fun quest(id: String, kind: CareQuestKind, weakest: Boolean = false) = CareQuest(
        id = id, petId = id, petName = id, title = "t", detail = "d",
        stage = if (kind == CareQuestKind.DAILY_CHECKS) CareQuestStage.CHECK_IN else CareQuestStage.REVIEW,
        kind = kind, priority = 0, isWeakestPet = weakest
    )

    @Test
    fun `several daily check rows collapse into one group at the first one's rank`() {
        val concern = quest("cardo", CareQuestKind.CONCERN)
        val weakest = quest("cassie", CareQuestKind.DAILY_CHECKS, weakest = true)
        val checks = listOf("kobe", "leo", "milo").map { quest(it, CareQuestKind.DAILY_CHECKS) }

        val rows = groupQuestRows(listOf(concern, weakest) + checks)

        assertEquals(3, rows.size)
        assertEquals(QuestListRow.Single(concern), rows[0])
        assertEquals("The weakest pet keeps its own row", QuestListRow.Single(weakest), rows[1])
        assertEquals(QuestListRow.Checks(checks), rows[2])
    }

    @Test
    fun `a single daily check row is not grouped`() {
        val rows = groupQuestRows(listOf(quest("milo", CareQuestKind.DAILY_CHECKS)))

        assertTrue(rows.single() is QuestListRow.Single)
    }
}
