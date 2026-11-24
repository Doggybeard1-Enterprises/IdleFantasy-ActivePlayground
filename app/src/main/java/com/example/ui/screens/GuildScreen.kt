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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.RealmType
import com.example.data.local.SkillProgressEntity
import com.example.domain.GameCatalog
import com.example.ui.IdleFantasyUiState
import com.example.ui.components.AboutPrivacyDialog
import com.example.ui.theme.AstralTeal
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.EmeraldRune
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.SlateBorder

@Composable
fun GuildScreen(
    uiState: IdleFantasyUiState,
    onUpgradeQueueMaster: () -> Unit,
    onHireInnWorker: () -> Unit,
    onSelectAutoQueue: (String) -> Unit,
    onToggleIronman: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = uiState.profile
    var showPrivacyDialog by remember { mutableStateOf(false) }
    val mainlandSkills = uiState.skills.filter { it.realm == RealmType.MAINLAND }
    val elderSkills = uiState.skills.filter { it.realm == RealmType.ELDER_ISLE }
    val queueMasterCost = (profile.queueMasterLevel + 1) * 180L
    val innWorkerCost = (profile.innWorkersCount + 1) * 240L

    if (showPrivacyDialog) {
        AboutPrivacyDialog(onDismiss = { showPrivacyDialog = false })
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
                Text(
                    text = "Guild & Town Upgrades",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ParchmentWhite
                )
            }

            // Queue Master Building (3 base -> up to 6 slots)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Layers, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Queue Master (${profile.maxQueueSlots}/6 Slots)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ParchmentWhite
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Expand queue capacity (+1 slot per tier, max 6 total).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistGrey
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = onUpgradeQueueMaster,
                            enabled = profile.queueMasterLevel < 3,
                            colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                            modifier = Modifier.testTag("upgrade_queue_master_button")
                        ) {
                            Text(if (profile.queueMasterLevel >= 3) "Maxed" else "${queueMasterCost}g")
                        }
                    }
                }
            }

            // Inn Workers Building
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = EmeraldRune, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Inn Workers (${profile.innWorkersCount}/2 Hired)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ParchmentWhite
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (profile.isIronman) {
                                        "Disabled in Ironman Mode."
                                    } else {
                                        "Automatically re-queues your chosen activity when slots finish."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (profile.isIronman) CrimsonEmber else MistGrey
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = onHireInnWorker,
                                enabled = !profile.isIronman && profile.innWorkersCount < 2,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRune, contentColor = ObsidianBg),
                                modifier = Modifier.testTag("hire_inn_worker_button")
                            ) {
                                Text(if (profile.innWorkersCount >= 2) "Maxed" else "${innWorkerCost}g")
                            }
                        }

                        if (!profile.isIronman && profile.innWorkersCount > 0) {
                            Text(
                                text = "Auto-Queue Task:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MistGrey
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GameCatalog.activities.take(4).forEach { act ->
                                    FilterChip(
                                        selected = profile.autoQueueActivityId == act.id,
                                        onClick = { onSelectAutoQueue(act.id) },
                                        label = { Text(act.name.substringBefore(" ")) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Ironman Mode Guardrail Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, if (profile.isIronman) CrimsonEmber else SlateBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = CrimsonEmber, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ironman Parity Mode", style = MaterialTheme.typography.titleMedium, color = ParchmentWhite)
                            }
                            Text(
                                text = "Disables passive yield boosts & Inn Workers. Active Assist grants speed-only mastery.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistGrey
                            )
                        }
                        Switch(
                            checked = profile.isIronman,
                            onCheckedChange = { onToggleIronman() },
                            modifier = Modifier.testTag("ironman_mode_switch")
                        )
                    }
                }
            }

            // Mainland Skills
            item {
                Text(
                    text = "Mainland Skill Mastery",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ParchmentWhite,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(mainlandSkills, key = { it.skillId }) { skill ->
                SkillProgressCard(skill = skill, isElder = false)
            }

            // Elder Isle Isolated Skills
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AstralTeal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Elder Isle Skills (Isolated XP Pool)",
                        style = MaterialTheme.typography.headlineSmall,
                        color = AstralTeal
                    )
                }
            }
            items(elderSkills, key = { it.skillId }) { skill ->
                SkillProgressCard(skill = skill, isElder = true)
            }

            // Privacy Policy, Data Safety & App Info Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.PrivacyTip,
                                    contentDescription = null,
                                    tint = EmeraldRune,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Privacy, Data Safety & Info",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ParchmentWhite
                                )
                            }
                            Text(
                                text = "Local-only storage • Zero ads or tracking • Support & GPL-3.0",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistGrey
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        OutlinedButton(
                            onClick = { showPrivacyDialog = true },
                            border = BorderStroke(1.dp, EmeraldRune.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("open_privacy_dialog_button")
                        ) {
                            Text("View", color = EmeraldRune)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillProgressCard(skill: SkillProgressEntity, isElder: Boolean) {
    val accent = if (isElder) AstralTeal else BurnishedGold
    val progress = (skill.xp.toFloat() / skill.nextLevelXp.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, if (isElder) AstralTeal.copy(alpha = 0.4f) else SlateBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = skill.displayName, style = MaterialTheme.typography.titleSmall, color = ParchmentWhite)
                Text(
                    text = "Lv.${skill.level}  •  ${skill.xp}/${skill.nextLevelXp} XP",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accent,
                trackColor = ObsidianBg
            )
        }
    }
}
