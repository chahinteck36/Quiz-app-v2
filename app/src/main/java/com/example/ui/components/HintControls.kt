package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HintType
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.GoldYellow

@Composable
fun HintControls(
    hintBalance: Int,
    isFiftyFiftyUsed: Boolean,
    isFirstLetterUsed: Boolean,
    isExtraClueUsed: Boolean,
    isTimerFrozen: Boolean = false,
    onHintClick: (HintType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hint Tokens Banner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "⭐ التلميحات المساعدة:",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = GoldYellow.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, GoldYellow.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "🪙", fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$hintBalance نقطة",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Black,
                            color = GoldYellow
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 4 Hint Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HintButton(
                hintType = HintType.FIFTY_FIFTY,
                isUsed = isFiftyFiftyUsed,
                canAfford = hintBalance >= HintType.FIFTY_FIFTY.cost,
                onClick = { onHintClick(HintType.FIFTY_FIFTY) },
                modifier = Modifier.weight(1f)
            )

            HintButton(
                hintType = HintType.FIRST_LETTER,
                isUsed = isFirstLetterUsed,
                canAfford = hintBalance >= HintType.FIRST_LETTER.cost,
                onClick = { onHintClick(HintType.FIRST_LETTER) },
                modifier = Modifier.weight(1f)
            )

            HintButton(
                hintType = HintType.EXTRA_CLUE,
                isUsed = isExtraClueUsed,
                canAfford = hintBalance >= HintType.EXTRA_CLUE.cost,
                onClick = { onHintClick(HintType.EXTRA_CLUE) },
                modifier = Modifier.weight(1f)
            )

            HintButton(
                hintType = HintType.FREEZE_TIMER,
                isUsed = isTimerFrozen,
                canAfford = hintBalance >= HintType.FREEZE_TIMER.cost,
                onClick = { onHintClick(HintType.FREEZE_TIMER) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HintButton(
    hintType: HintType,
    isUsed: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enabled = !isUsed && canAfford

    Card(
        modifier = modifier
            .testTag("hint_btn_${hintType.name}")
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isUsed -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                !canAfford -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            1.dp,
            if (enabled) MaterialTheme.colorScheme.outlineVariant else Color.Transparent
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = hintType.emoji, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = hintType.title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isUsed) "مستخدم ✓" else "${hintType.cost}- نقطة",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isUsed) GoldYellow else if (canAfford) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
fun HintConfirmationDialog(
    hintType: HintType,
    hintBalance: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = hintType.emoji, fontSize = 24.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تأكيد استخدام التلميح",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column {
                Text(
                    text = hintType.description,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "تكلفة التلميح:", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${hintType.cost} نقطة 🪙",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                modifier = Modifier.testTag("confirm_hint_button")
            ) {
                Text("استخدام التلميح")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
