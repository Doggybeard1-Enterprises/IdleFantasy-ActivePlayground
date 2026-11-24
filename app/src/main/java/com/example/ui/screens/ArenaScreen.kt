package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ActivityCategory
import com.example.data.local.QueuedSessionEntity
import com.example.data.local.RealmType
import com.example.domain.GameCatalog
import com.example.ui.IdleFantasyUiState
import com.example.ui.components.AssistTimingBar
import com.example.ui.components.CombatAssistArena
import com.example.ui.theme.AstralTeal
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.EmeraldRune
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.SlateBorder
import java.util.Locale

@Composable
fun ArenaScreen(
    uiState: IdleFantasyUiState,
    onTimingBarAttempt: (Float) -> Unit,
    onBonusNodeTap: () -> Unit,
    onParryAttempt: (Boolean) -> Unit,
    onWeakPointTap: () -> Unit,
    onCombatAbility: (String) -> Unit,
    onCollectSession: (Long) -> Unit,
    onCancelSession: (Long) -> Unit,
    onBrowseActivities: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = uiState.profile
    val running = uiState.runningSession
    val nowMs = uiState.nowMs
    val isFever = profile.isFeverActive(nowMs)
    val arcaneRunesOwned = uiState.inventory
        .firstOrNull { it.itemId == GameCatalog.ArcaneRune.itemId }?.quantity ?: 0

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Hero Guildhall / Arena Status Banner
            item {
                HeroBannerCard(
                    running = running,
                    gold = profile.gold,
                    currentHp = profile.currentHp,
                    maxHp = profile.maxHp,
                    isIronman = profile.isIronman,
                    isQueueFull = uiState.isQueueFull,
                    queueCount = uiState.activeQueue.size,
                    maxQueueSlots = profile.maxQueueSlots
                )
            }

            // 2. Focus Gauge & Assist Fever Bar (prevents clicker burnout, rewards burst windows)
            item {
                FocusFeverCard(
                    focusPoints = profile.focusPoints,
                    isFever = isFever,
                    feverRemainingSec = ((profile.feverUntilMs - nowMs) / 1000L).coerceAtLeast(0L)
                )
            }

            // 3. Ready-to-Collect Chests (completed idle or burst-finished sessions)
            if (uiState.pendingClaims.isNotEmpty()) {
                items(uiState.pendingClaims, key = { "claim_${it.id}" }) { claim ->
                    PendingClaimCard(
                        session = claim,
                        onCollect = { onCollectSession(claim.id) }
                    )
                }
            }

            // 4. Interactive Active "Assist" Arena (Playable even when ALL queue slots are full!)
            item {
                if (running != null) {
                    ActiveAssistCard(
                        session = running,
                        nowMs = nowMs,
                        lastFeedbackMessage = uiState.lastFeedback?.message,
                        lastFeedbackIsMiss = uiState.lastFeedback?.isMiss == true,
                        powerStrikeReadyAtMs = uiState.powerStrikeReadyAtMs,
                        arcaneSurgeReadyAtMs = uiState.arcaneSurgeReadyAtMs,
                        guildRallyReadyAtMs = uiState.guildRallyReadyAtMs,
                        arcaneRunesOwned = arcaneRunesOwned,
                        isIronman = profile.isIronman,
                        onTimingBarAttempt = onTimingBarAttempt,
                        onBonusNodeTap = onBonusNodeTap,
                        onParryAttempt = onParryAttempt,
                        onWeakPointTap = onWeakPointTap,
                        onCombatAbility = onCombatAbility
                    )
                } else {
                    EmptyArenaCard(onBrowseActivities = onBrowseActivities)
                }
            }

            // 5. Queue Master Cascading Pipeline (shows active + waiting slots with live projected ETAs)
            item {
                Text(
                    text = "Queue Master Pipeline (${uiState.activeQueue.size}/${profile.maxQueueSlots} Slots)",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ParchmentWhite,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (uiState.activeQueue.isEmpty()) {
                item {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Text(
                            text = "No sessions queued. Pick a Gathering, Crafting, Combat, or Elder Isle task in Activities.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistGrey,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                // Compute cascading ETA across queue slots as bonusProgressMs accelerates slot 0
                var cumulativeRemainingMs = 0L
                val projectedRows = uiState.activeQueue.map { item ->
                    val ownRemaining = item.remainingMs(nowMs)
                    val startOffsetMs = cumulativeRemainingMs
                    cumulativeRemainingMs += ownRemaining
                    Triple(item, startOffsetMs, cumulativeRemainingMs)
                }

                items(projectedRows, key = { "q_${it.first.id}" }) { (session, startOffset, finishOffset) ->
                    QueueSlotRow(
                        session = session,
                        slotNumber = session.slotIndex + 1,
                        startsInMs = startOffset,
                        finishesInMs = finishOffset,
                        onCancel = { onCancelSession(session.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    running: QueuedSessionEntity?,
    gold: Long,
    currentHp: Int,
    maxHp: Int,
    isIronman: Boolean,
    isQueueFull: Boolean,
    queueCount: Int,
    maxQueueSlots: Int
) {
    val bannerDrawable = when {
        running?.realm == RealmType.ELDER_ISLE -> R.drawable.img_elder_isle
        running?.category == ActivityCategory.COMBAT -> R.drawable.img_combat_arena
        else -> R.drawable.img_banner_castle
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
        ) {
            Image(
                painter = painterResource(id = bannerDrawable),
                contentDescription = "Guildhall realm backdrop",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ObsidianBg.copy(alpha = 0.35f),
                                ObsidianBg.copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "IDLEFANTASY",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BurnishedGold
                        )
                        Text(
                            text = if (isQueueFull) {
                                "Queue Full ($queueCount/$maxQueueSlots) • Assist Active Slot Live!"
                            } else {
                                "Active Assist Engine • $queueCount/$maxQueueSlots Slots"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isQueueFull) EmeraldRune else MistGrey
                        )
                    }
                    if (isIronman) {
                        Surface(
                            color = CrimsonEmber.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CrimsonEmber)
                        ) {
                            Text(
                                text = "IRONMAN",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonEmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatBadge(
                        icon = Icons.Default.MonetizationOn,
                        text = "$gold Gold",
                        tint = BurnishedGold
                    )
                    StatBadge(
                        icon = Icons.Default.Favorite,
                        text = "$currentHp/$maxHp HP",
                        tint = CrimsonEmber
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color
) {
    Surface(
        color = ObsidianSurfaceVariant.copy(alpha = 0.9f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text = text, style = MaterialTheme.typography.labelMedium, color = ParchmentWhite)
        }
    }
}

@Composable
private fun FocusFeverCard(
    focusPoints: Float,
    isFever: Boolean,
    feverRemainingSec: Long
) {
    Surface(
        color = if (isFever) AstralTeal.copy(alpha = 0.14f) else ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isFever) AstralTeal else SlateBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Whatshot,
                        contentDescription = null,
                        tint = if (isFever) AstralTeal else BurnishedGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isFever) "ASSIST FEVER ACTIVE (1.5x Burst & 2x Drops!)" else "Focus Gauge",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isFever) AstralTeal else ParchmentWhite
                    )
                }
                Text(
                    text = if (isFever) "${feverRemainingSec}s" else "${focusPoints.toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isFever) AstralTeal else BurnishedGold
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { if (isFever) (feverRemainingSec / 25f).coerceIn(0f, 1f) else (focusPoints / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isFever) AstralTeal else BurnishedGold,
                trackColor = ObsidianBg
            )
        }
    }
}

@Composable
private fun PendingClaimCard(
    session: QueuedSessionEntity,
    onCollect: () -> Unit
) {
    Surface(
        color = EmeraldRune.copy(alpha = 0.12f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, EmeraldRune),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Stars,
                        contentDescription = null,
                        tint = EmeraldRune,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Loot Ready: ${session.activityName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = ParchmentWhite
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Shaved -${formatDurationMs(session.bonusProgressMs)} • +${session.bonusActionsCompleted} Extra Actions",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldRune
                )
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onCollect,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldRune,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("collect_session_${session.id}")
            ) {
                Icon(imageVector = Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Collect")
            }
        }
    }
}

@Composable
private fun ActiveAssistCard(
    session: QueuedSessionEntity,
    nowMs: Long,
    lastFeedbackMessage: String?,
    lastFeedbackIsMiss: Boolean,
    powerStrikeReadyAtMs: Long,
    arcaneSurgeReadyAtMs: Long,
    guildRallyReadyAtMs: Long,
    arcaneRunesOwned: Int,
    isIronman: Boolean,
    onTimingBarAttempt: (Float) -> Unit,
    onBonusNodeTap: () -> Unit,
    onParryAttempt: (Boolean) -> Unit,
    onWeakPointTap: () -> Unit,
    onCombatAbility: (String) -> Unit
) {
    val elapsed = session.effectiveElapsedMs(nowMs)
    val remaining = session.remainingMs(nowMs)
    val progress = (elapsed.toFloat() / session.totalDurationMs.toFloat()).coerceIn(0f, 1f)
    val isElder = session.isElderIsleSession

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(
            1.5.dp,
            if (isElder) AstralTeal.copy(alpha = 0.7f) else BurnishedGold.copy(alpha = 0.6f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isElder) "ELDER ISLE • ACTIVE SLOT" else "ASSIST ACTIVE SLOT",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isElder) AstralTeal else BurnishedGold
                    )
                    Text(
                        text = session.activityName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = ParchmentWhite
                    )
                }
                Surface(
                    color = ObsidianSurfaceHigh,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = formatDurationMs(remaining),
                            style = MaterialTheme.typography.labelMedium,
                            color = ParchmentWhite
                        )
                    }
                }
            }

            // Effective Progress Bar (Wall-Clock + Bonus Progress)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = if (isElder) AstralTeal else EmeraldRune,
                trackColor = ObsidianBg
            )

            // Live Assist Telemetry Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniStatChip("Shaved", "-${formatDurationMs(session.bonusProgressMs)}", EmeraldRune, Modifier.weight(1f))
                MiniStatChip("Extra Acts", "+${session.bonusActionsCompleted}", BurnishedGold, Modifier.weight(1f))
                MiniStatChip(
                    label = if (isIronman) "Parity" else "Drop Rolls",
                    value = if (isIronman) "Speed" else "+${session.bonusDropRolls}",
                    accent = AstralTeal,
                    modifier = Modifier.weight(1f)
                )
            }

            // Feedback Banner
            AnimatedVisibility(visible = lastFeedbackMessage != null) {
                Surface(
                    color = if (lastFeedbackIsMiss) CrimsonEmber.copy(alpha = 0.16f) else EmeraldRune.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = lastFeedbackMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (lastFeedbackIsMiss) CrimsonEmber else EmeraldRune,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Interactive Minigame Engine by Category
            if (session.category == ActivityCategory.COMBAT) {
                CombatAssistArena(
                    activityId = session.activityId,
                    sessionProgressRatio = progress,
                    combo = session.assistCombo,
                    nowMs = nowMs,
                    powerBuffActive = session.powerBuffUntilMs > nowMs,
                    powerStrikeReadyAtMs = powerStrikeReadyAtMs,
                    arcaneSurgeReadyAtMs = arcaneSurgeReadyAtMs,
                    guildRallyReadyAtMs = guildRallyReadyAtMs,
                    arcaneRunesOwned = arcaneRunesOwned,
                    onParryTap = onParryAttempt,
                    onWeakPointTap = onWeakPointTap,
                    onAbilityClick = onCombatAbility
                )
            } else {
                AssistTimingBar(
                    category = session.category,
                    isElderIsle = isElder,
                    combo = session.assistCombo,
                    speedSurgeActive = session.speedSurgeUntilMs > nowMs,
                    onAttemptHit = onTimingBarAttempt,
                    onBonusNodeTap = onBonusNodeTap
                )
            }
        }
    }
}

@Composable
private fun MiniStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MistGrey)
            Text(text = value, style = MaterialTheme.typography.labelMedium, color = accent)
        }
    }
}

@Composable
private fun QueueSlotRow(
    session: QueuedSessionEntity,
    slotNumber: Int,
    startsInMs: Long,
    finishesInMs: Long,
    onCancel: () -> Unit
) {
    val isRunning = slotNumber == 1 && session.status == com.example.data.local.SessionStatus.RUNNING
    Surface(
        color = if (isRunning) ObsidianSurfaceHigh else ObsidianSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (isRunning) BurnishedGold.copy(alpha = 0.5f) else SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    color = if (isRunning) BurnishedGold else ObsidianSurfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "#$slotNumber",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isRunning) ObsidianBg else ParchmentWhite,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = session.activityName,
                        style = MaterialTheme.typography.titleSmall,
                        color = ParchmentWhite
                    )
                    Text(
                        text = if (isRunning) {
                            "Running now • Finishes in ${formatDurationMs(finishesInMs)}"
                        } else {
                            "Starts in ${formatDurationMs(startsInMs)} • ETA ${formatDurationMs(finishesInMs)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MistGrey
                    )
                }
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier.testTag("cancel_slot_${session.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel queued session",
                    tint = MistGrey
                )
            }
        }
    }
}

@Composable
private fun EmptyArenaCard(onBrowseActivities: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = BurnishedGold,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "Your Queue Is Idle",
                style = MaterialTheme.typography.headlineSmall,
                color = ParchmentWhite
            )
            Text(
                text = "Queue a Gathering, Crafting, Dungeon, or Elder Isle session to engage the Active Assist Engine.",
                style = MaterialTheme.typography.bodyMedium,
                color = MistGrey
            )
            Button(
                onClick = onBrowseActivities,
                colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianBg),
                modifier = Modifier.testTag("empty_queue_browse_cta")
            ) {
                Icon(imageVector = Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Browse Activities")
            }
        }
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
