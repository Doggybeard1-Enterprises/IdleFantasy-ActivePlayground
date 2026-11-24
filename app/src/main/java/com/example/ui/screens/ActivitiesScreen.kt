package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ActivityCategory
import com.example.data.local.RealmType
import com.example.domain.ActivityDefinition
import com.example.domain.GameCatalog
import com.example.ui.IdleFantasyUiState
import com.example.ui.theme.AstralTeal
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.EmeraldRune
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.SlateBorder

@Composable
fun ActivitiesScreen(
    uiState: IdleFantasyUiState,
    onEnqueueActivity: (ActivityDefinition) -> Unit,
    onGoToArena: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    val filtered = remember(selectedFilter) {
        when (selectedFilter) {
            "ALL" -> GameCatalog.activities
            "ELDER" -> GameCatalog.activities.filter { it.realm == RealmType.ELDER_ISLE }
            else -> GameCatalog.activities.filter {
                it.category == selectedFilter && it.realm == RealmType.MAINLAND
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Guild Activities",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ParchmentWhite
                    )
                    Text(
                        text = "Queue up to ${uiState.profile.maxQueueSlots} sessions (${uiState.activeQueue.size}/${uiState.profile.maxQueueSlots} occupied). Even when full, tap Arena to Assist live!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistGrey
                    )
                }
            }

            if (uiState.isQueueFull) {
                item {
                    Surface(
                        color = BurnishedGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BurnishedGold)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Queue is full — Assist Active Slot in Arena!",
                                style = MaterialTheme.typography.titleSmall,
                                color = BurnishedGold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = onGoToArena,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BurnishedGold,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier.testTag("queue_full_assist_button")
                            ) {
                                Text("Assist")
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        "ALL" to "All",
                        ActivityCategory.GATHERING to "Gathering",
                        ActivityCategory.CRAFTING to "Crafting",
                        ActivityCategory.COMBAT to "Combat",
                        "ELDER" to "Elder Isle"
                    )
                    filters.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BurnishedGold.copy(alpha = 0.22f),
                                selectedLabelColor = BurnishedGold
                            ),
                            modifier = Modifier.testTag("filter_$key")
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { activity ->
                val skillLevel = uiState.skills.firstOrNull { it.skillId == activity.skillId }?.level ?: 1
                val ownedIngredientQty = activity.ingredientCost?.let { (item, _) ->
                    uiState.inventory.firstOrNull { it.itemId == item.itemId }?.quantity ?: 0
                }
                ActivityCard(
                    activity = activity,
                    playerSkillLevel = skillLevel,
                    ownedIngredientQty = ownedIngredientQty,
                    isQueueFull = uiState.isQueueFull,
                    onQueue = { onEnqueueActivity(activity) }
                )
            }
        }
    }
}

@Composable
private fun ActivityCard(
    activity: ActivityDefinition,
    playerSkillLevel: Int,
    ownedIngredientQty: Int?,
    isQueueFull: Boolean,
    onQueue: () -> Unit
) {
    val isElder = activity.realm == RealmType.ELDER_ISLE
    val accent = when {
        isElder -> AstralTeal
        activity.category == ActivityCategory.COMBAT -> CrimsonEmber
        activity.category == ActivityCategory.CRAFTING -> BurnishedGold
        else -> EmeraldRune
    }
    val icon = when {
        isElder -> Icons.Default.AutoAwesome
        activity.category == ActivityCategory.COMBAT -> Icons.Default.Shield
        activity.category == ActivityCategory.CRAFTING -> Icons.Default.Hardware
        else -> Icons.Default.Park
    }
    val levelMet = playerSkillLevel >= activity.requiredLevel
    val ingredientMet = activity.ingredientCost == null || (ownedIngredientQty ?: 0) >= activity.ingredientCost.second
    val canQueue = !isQueueFull && levelMet && ingredientMet

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, if (isElder) AstralTeal.copy(alpha = 0.45f) else SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(imageVector = icon, contentDescription = null, tint = accent)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = activity.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentWhite
                        )
                        Text(
                            text = activity.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MistGrey
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${formatDurationMs(activity.durationMs)} • +${activity.xpPerAction} XP/act • Drop: ${activity.primaryDrop.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistGrey
                    )
                    if (activity.ingredientCost != null) {
                        val (item, req) = activity.ingredientCost
                        Text(
                            text = "Requires $req ${item.name} / craft (Owned: ${ownedIngredientQty ?: 0})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ingredientMet) EmeraldRune else CrimsonEmber
                        )
                    }
                    if (!levelMet) {
                        Text(
                            text = "Requires Lv.${activity.requiredLevel} (Current: Lv.$playerSkillLevel)",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonEmber
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Button(
                    onClick = onQueue,
                    enabled = canQueue,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = ObsidianBg,
                        disabledContainerColor = ObsidianSurfaceVariant,
                        disabledContentColor = MistGrey
                    ),
                    modifier = Modifier.testTag("queue_${activity.id}")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isQueueFull) "Full" else "Queue")
                }
            }
        }
    }
}
