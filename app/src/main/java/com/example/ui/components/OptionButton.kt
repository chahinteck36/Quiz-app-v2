package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldGreen

@Composable
fun OptionButton(
    optionText: String,
    optionIndex: Int,
    isSelected: Boolean,
    isCorrectAnswer: Boolean,
    isRevealed: Boolean,
    isEliminated: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val optionLetters = listOf("أ", "ب", "ج", "د")
    val optionLetter = optionLetters.getOrElse(optionIndex) { "${optionIndex + 1}" }

    // Color states
    val targetBgColor = when {
        isEliminated -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
        !isRevealed && isSelected -> MaterialTheme.colorScheme.primaryContainer
        isRevealed && isCorrectAnswer -> EmeraldGreen.copy(alpha = 0.25f)
        isRevealed && isSelected && !isCorrectAnswer -> CrimsonRed.copy(alpha = 0.25f)
        else -> MaterialTheme.colorScheme.surface
    }

    val targetBorderColor = when {
        isEliminated -> Color.Transparent
        !isRevealed && isSelected -> MaterialTheme.colorScheme.primary
        isRevealed && isCorrectAnswer -> EmeraldGreen
        isRevealed && isSelected && !isCorrectAnswer -> CrimsonRed
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }

    val animatedBg by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = tween(durationMillis = 250),
        label = "bgColor"
    )

    val animatedBorder by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 250),
        label = "borderColor"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isEliminated) 0.35f else 1f)
            .testTag("option_button_$optionIndex")
            .clickable(enabled = !isRevealed && !isEliminated, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (isRevealed && (isCorrectAnswer || isSelected)) 2.dp else 1.dp, animatedBorder),
        colors = CardDefaults.cardColors(containerColor = animatedBg),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isRevealed || isEliminated) 0.dp else 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Option Letter Badge
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isRevealed && isCorrectAnswer -> EmeraldGreen
                                isRevealed && isSelected && !isCorrectAnswer -> CrimsonRed
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = optionLetter,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isRevealed && (isCorrectAnswer || (isSelected && !isCorrectAnswer)) -> Color.White
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Option Content
                Text(
                    text = optionText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isRevealed && (isCorrectAnswer || isSelected)) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Status Icon on Reveal
            if (isRevealed) {
                if (isCorrectAnswer) {
                    Surface(
                        shape = CircleShape,
                        color = EmeraldGreen,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "إجابة صحيحة",
                            tint = Color.White,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                } else if (isSelected && !isCorrectAnswer) {
                    Surface(
                        shape = CircleShape,
                        color = CrimsonRed,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إجابة خاطئة",
                            tint = Color.White,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                }
            }
        }
    }
}
