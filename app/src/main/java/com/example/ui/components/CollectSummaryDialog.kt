package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.RealmType
import com.example.data.repository.CollectSummary
import com.example.ui.theme.AstralTeal
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldRune
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.SlateBorder

/**
 * Session Collect Summary Dialog explicitly breaking down Base Idle Loot vs Active Assist Bonus.
 */
@Composable
fun CollectSummaryDialog(
    summary: CollectSummary,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = ParchmentWhite,
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Stars,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Session Collected",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = summary.activityName +
                        if (summary.realm == RealmType.ELDER_ISLE) " • Elder Isle (Isolated)" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (summary.realm == RealmType.ELDER_ISLE) AstralTeal else MistGrey
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Base Idle Loot Section
                Surface(
                    color = ObsidianSurfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = MistGrey,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Base Idle Loot",
                                style = MaterialTheme.typography.titleSmall,
                                color = ParchmentWhite
                            )
                        }
                        SummaryRow("Actions Completed", "${summary.baseActions}")
                        SummaryRow("Primary Reward", "${summary.baseItemQuantity}x ${summary.baseItemName}")
                        SummaryRow("Base XP & Gold", "+${summary.baseXp} XP  •  +${summary.baseGold}g")
                    }
                }

                // Active Assist Bonus Section
                Surface(
                    color = EmeraldRune.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldRune.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = EmeraldRune,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Active Assist Bonus",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldRune
                            )
                        }
                        SummaryRow(
                            "Time Shaved",
                            "-${String.format("%.1f", summary.assistTimeShavedMs / 1000.0)}s"
                        )
                        SummaryRow("Peak Assist Combo", "x${String.format("%.1f", 1.0f + summary.maxCombo * 0.1f)}")
                        SummaryRow("Instant Extra Actions", "+${summary.assistBonusActions}")
                        if (!summary.wasIronman) {
                            SummaryRow("Bonus Drop Rolls", "+${summary.assistBonusDropRolls}")
                            summary.assistBonusItems.forEach { (itemName, qty) ->
                                SummaryRow("Bonus Drop", "+${qty}x $itemName")
                            }
                        } else {
                            SummaryRow("Ironman Parity", "Speed-only mastery")
                        }
                        if (summary.preservedIngredientsCount > 0) {
                            SummaryRow("Ingredients Preserved", "${summary.preservedIngredientsCount} saved")
                        }
                        if (summary.foodSavedCount > 0) {
                            SummaryRow("Combat Food Parried", "${summary.foodSavedCount} Trout saved")
                        }
                        HorizontalDivider(
                            color = EmeraldRune.copy(alpha = 0.25f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        SummaryRow(
                            "Assist XP & Gold",
                            "+${summary.assistBonusXp} XP  •  +${summary.assistBonusGold}g"
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BurnishedGold,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("collect_summary_confirm")
            ) {
                Text("Claim & Continue")
            }
        }
    )
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MistGrey)
        Text(text = value, style = MaterialTheme.typography.labelMedium, color = ParchmentWhite)
    }
}
