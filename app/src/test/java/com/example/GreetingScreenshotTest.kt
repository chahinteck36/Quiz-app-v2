package com.example

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.example.data.model.GameCategory
import com.example.data.model.GameDifficulty
import com.example.ui.components.ClueCard
import com.example.ui.theme.WhoAmITheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

    @get:Rule val composeTestRule = createComposeRule()

    @Test
    fun clue_card_screenshot() {
        composeTestRule.setContent {
            WhoAmITheme {
                ClueCard(
                    category = GameCategory.ALGERIA,
                    difficulty = GameDifficulty.EASY,
                    clues = listOf(
                        "أنا موجود في شمال إفريقيا.",
                        "لدي 58 ولاية وتاريخ عريق.",
                        "عاصمتي مدينة تحمل نفس اسم الدولة."
                    ),
                    extraClue = "أكبر بلد في إفريقيا والعالم العربي من حيث المساحة.",
                    isExtraClueRevealed = true,
                    firstLetterHint = "ا",
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
    }
}
