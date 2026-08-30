package com.example

import com.example.data.data.QuestionBank
import com.example.data.model.GameCategory
import com.example.data.model.GameDifficulty
import com.example.data.model.HintType
import com.example.data.model.PlayerRank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `verify difficulty levels with time limits`() {
        assertEquals(5, GameDifficulty.entries.size)
        assertEquals(32, GameDifficulty.EASY.timeLimitSeconds)
        assertEquals(26, GameDifficulty.MEDIUM.timeLimitSeconds)
        assertEquals(20, GameDifficulty.HARD.timeLimitSeconds)
        assertEquals(16, GameDifficulty.EXPERT.timeLimitSeconds)
        assertEquals(13, GameDifficulty.LEGENDARY.timeLimitSeconds)
    }

    @Test
    fun `verify freeze timer hint is defined`() {
        val freezeHint = HintType.FREEZE_TIMER
        assertNotNull(freezeHint)
        assertEquals("تجميد المؤقت", freezeHint.title)
    }

    @Test
    fun `verify question bank has level 5 legendary questions`() {
        val questions = QuestionBank.getAllInitialQuestions()
        val legendaryQuestions = questions.filter { it.difficultyLevel == 5 }
        assertTrue("Should have level 5 legendary questions", legendaryQuestions.isNotEmpty())
    }

    @Test
    fun `verify all categories have questions`() {
        val questions = QuestionBank.getAllInitialQuestions()
        val specificCategories = GameCategory.entries.filter { it != GameCategory.ALL }
        specificCategories.forEach { category ->
            val count = questions.count { it.categoryId == category.id }
            assertTrue("Category ${category.name} should have questions", count > 0)
        }
    }
}
