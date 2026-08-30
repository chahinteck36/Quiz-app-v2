package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.data.QuestionBank
import com.example.data.model.GameCategory
import com.example.data.model.GameDifficulty
import com.example.data.model.PlayerRank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("من أنا؟", appName)
    }

    @Test
    fun `verify question bank contains rich questions for all categories`() {
        val questions = QuestionBank.getAllInitialQuestions()
        assertTrue("Question bank should have more than 20 questions", questions.size >= 25)

        val algeriaQuestions = questions.filter { it.categoryId == GameCategory.ALGERIA.id }
        assertTrue("Algeria category should have questions", algeriaQuestions.isNotEmpty())

        val footballQuestions = questions.filter { it.categoryId == GameCategory.FOOTBALL.id }
        assertTrue("Football category should have questions", footballQuestions.isNotEmpty())
    }

    @Test
    fun `verify player rank calculation thresholds`() {
        assertEquals("مبتدئ واعد", PlayerRank.getRank(0).title)
        assertEquals("مستكشف ذكي", PlayerRank.getRank(600).title)
        assertEquals("لاعب محترف", PlayerRank.getRank(1600).title)
        assertEquals("خبير وعبقري", PlayerRank.getRank(3200).title)
        assertEquals("أسطورة المعرفة", PlayerRank.getRank(5500).title)
    }
}
