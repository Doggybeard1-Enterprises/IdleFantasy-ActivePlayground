package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ActivityCategory
import com.example.domain.GameCatalog
import com.example.ui.theme.AstralTeal
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.EmeraldRune
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.ParchmentWhite
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 60fps Canvas timing minigame for Gathering (Sweet-Spot Node Tap) and Crafting (Rhythm Forge / Heat Control).
 */
@Composable
fun AssistTimingBar(
    category: String,
    isElderIsle: Boolean,
    combo: Int,
    speedSurgeActive: Boolean,
    onAttemptHit: (accuracy: Float) -> Unit,
    onBonusNodeTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCrafting = category == ActivityCategory.CRAFTING
    var cursor by remember { mutableFloatStateOf(0.1f) }
    val targetCenter = remember { mutableFloatStateOf(0.55f) }
    var nodePosition by remember { mutableStateOf(Offset(0.75f, 0.5f)) }
    var nodeVisible by remember { mutableStateOf(true) }
    val targetHalfWidth = if (isCrafting) 0.12f else 0.15f
    val haptic = LocalHapticFeedback.current

    val accentColor = when {
        isElderIsle -> AstralTeal
        isCrafting -> BurnishedGold
        else -> EmeraldRune
    }

    LaunchedEffect(category) {
        var direction = 1f
        var lastNanos = withFrameNanos { it }
        var nodeTimer = 0f
        while (isActive) {
            withFrameNanos { now ->
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                lastNanos = now
                val speed = if (isCrafting) 1.45f else 1.25f
                cursor += direction * dt * speed
                if (cursor >= 1f) {
                    cursor = 1f
                    direction = -1f
                }
                if (cursor <= 0f) {
                    cursor = 0f
                    direction = 1f
                }

                nodeTimer += dt
                if (nodeTimer >= 2.8f) {
                    nodeTimer = 0f
                    nodeVisible = true
                    nodePosition = Offset(
                        x = 0.15f + Random.nextFloat() * 0.7f,
                        y = 0.25f + Random.nextFloat() * 0.5f
                    )
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isCrafting) Icons.Default.LocalFireDepartment else Icons.Default.TouchApp,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isCrafting) "Rhythm Forge • Keep in Band" else "Sweet-Spot Node Assist",
                    style = MaterialTheme.typography.titleSmall,
                    color = ParchmentWhite
                )
            }
            Surface(
                color = accentColor.copy(alpha = 0.18f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Combo x${String.format("%.1f", 1.0f + combo * 0.1f)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (speedSurgeActive) {
            Spacer(Modifier.height(6.dp))
            Surface(
                color = BurnishedGold.copy(alpha = 0.18f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "SPEED SURGE ACTIVE (2.5x Craft Pace + Preservation Chance)",
                        style = MaterialTheme.typography.labelSmall,
                        color = BurnishedGold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Interactive 60fps Timing Bar
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .testTag("assist_timing_bar")
                .pointerInput(Unit) {
                    detectTapGestures {
                        val distance = abs(cursor - targetCenter.floatValue)
                        val accuracy = (1f - (distance / targetHalfWidth)).coerceIn(0f, 1f)
                        if (accuracy >= 0.72f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onAttemptHit(accuracy)
                        targetCenter.floatValue = 0.2f + Random.nextFloat() * 0.6f
                    }
                }
        ) {
            val barH = size.height
            drawRoundRect(
                color = ObsidianBg,
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
            val zoneStart = (targetCenter.floatValue - targetHalfWidth) * size.width
            val zoneWidth = (targetHalfWidth * 2f) * size.width
            drawRoundRect(
                color = accentColor.copy(alpha = 0.35f),
                topLeft = Offset(zoneStart, 0f),
                size = Size(zoneWidth, barH),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
            // Sweet-spot inner core
            val coreWidth = zoneWidth * 0.45f
            val coreStart = zoneStart + (zoneWidth - coreWidth) / 2f
            drawRoundRect(
                color = accentColor.copy(alpha = 0.85f),
                topLeft = Offset(coreStart, 4.dp.toPx()),
                size = Size(coreWidth, barH - 8.dp.toPx()),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            // Moving cursor
            val cursorX = cursor * size.width
            drawLine(
                color = ParchmentWhite,
                start = Offset(cursorX, 4.dp.toPx()),
                end = Offset(cursorX, barH - 4.dp.toPx()),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        Spacer(Modifier.height(10.dp))

        // Glowing Node / Bobber / Anvil Ember Tap Arena
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ObsidianBg.copy(alpha = 0.9f),
                            accentColor.copy(alpha = 0.12f),
                            ObsidianBg.copy(alpha = 0.9f)
                        )
                    )
                )
        ) {
            val maxW = constraints.maxWidth
            val maxH = constraints.maxHeight

            Text(
                text = if (isCrafting) "Tap glowing forge sparks for instant progress" else "Tap glowing resource nodes for instant ticks",
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentWhite.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
            )

            if (nodeVisible) {
                val targetSizePx = 120
                val xPx = ((maxW - targetSizePx) * nodePosition.x).roundToInt().coerceAtLeast(0)
                val yPx = ((maxH - targetSizePx) * nodePosition.y).roundToInt().coerceAtLeast(0)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx, yPx) }
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.22f))
                        .testTag("assist_bonus_node")
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            nodeVisible = false
                            onBonusNodeTap()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Tap bonus node",
                            tint = ObsidianBg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Combat Assist Arena with Telegraphed Parry Ring, Weak-Point Strike reticle,
 * and 3 manual combat abilities on short cooldowns.
 */
@Composable
fun CombatAssistArena(
    activityId: String,
    sessionProgressRatio: Float,
    combo: Int,
    nowMs: Long,
    powerBuffActive: Boolean,
    powerStrikeReadyAtMs: Long,
    arcaneSurgeReadyAtMs: Long,
    guildRallyReadyAtMs: Long,
    arcaneRunesOwned: Int,
    onParryTap: (insideWindow: Boolean) -> Unit,
    onWeakPointTap: () -> Unit,
    onAbilityClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activity = remember(activityId) { GameCatalog.findActivity(activityId) }
    val haptic = LocalHapticFeedback.current

    // Telegraph ring shrinks from 1.0f -> 0.0f over 1.7s; golden parry window is 0.16f..0.44f
    var telegraphProgress by remember { mutableFloatStateOf(1f) }
    var weakPointNormalized by remember { mutableStateOf(Offset(0.72f, 0.42f)) }
    var weakPointActive by remember { mutableStateOf(true) }

    LaunchedEffect(activityId) {
        var lastNanos = withFrameNanos { it }
        var wpClock = 0f
        while (isActive) {
            withFrameNanos { now ->
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                lastNanos = now
                telegraphProgress -= dt / 1.7f
                if (telegraphProgress <= 0f) {
                    telegraphProgress = 1f
                }
                wpClock += dt
                if (wpClock >= 2.4f) {
                    wpClock = 0f
                    weakPointActive = true
                    weakPointNormalized = Offset(
                        x = 0.18f + Random.nextFloat() * 0.64f,
                        y = 0.22f + Random.nextFloat() * 0.56f
                    )
                }
            }
        }
    }

    val insideParryWindow = telegraphProgress in 0.14f..0.46f
    val enemyHpRemaining = ((1f - sessionProgressRatio) * activity.enemyMaxHp)
        .roundToInt()
        .coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        // Enemy Header & HP
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = activity.enemyName ?: "Dungeon Guardian",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ParchmentWhite
                )
                Text(
                    text = "HP $enemyHpRemaining / ${activity.enemyMaxHp}" +
                        if (powerBuffActive) " • ARCANE SURGE 2.5x" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (powerBuffActive) AstralTeal else CrimsonEmber
                )
            }
            Surface(
                color = CrimsonEmber.copy(alpha = 0.18f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CrimsonEmber.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Combo x${String.format("%.1f", 1.0f + combo * 0.1f)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CrimsonEmber,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (1f - sessionProgressRatio).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = CrimsonEmber,
            trackColor = ObsidianBg
        )

        Spacer(Modifier.height(10.dp))

        // Interactive Combat Arena Canvas with Telegraphed Parry Ring + Weak-Point Reticle
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_combat_arena),
                contentDescription = "Dungeon combat arena",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.45f))
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.32f, size.height * 0.5f)
                val maxR = size.minDimension * 0.42f
                // Target golden parry ring band
                drawCircle(
                    color = BurnishedGold.copy(alpha = 0.25f),
                    radius = maxR * 0.34f,
                    center = center,
                    style = Stroke(width = 14.dp.toPx())
                )
                // Shrinking telegraph ring
                val currentR = (maxR * telegraphProgress).coerceAtLeast(8f)
                drawCircle(
                    color = if (insideParryWindow) EmeraldRune else CrimsonEmber,
                    radius = currentR,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
            }

            // Parry Action Button anchored on the telegraph center
            Surface(
                onClick = {
                    if (insideParryWindow) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onParryTap(insideParryWindow)
                    telegraphProgress = 1f
                },
                shape = CircleShape,
                color = if (insideParryWindow) EmeraldRune else ObsidianSurfaceVariant.copy(alpha = 0.9f),
                border = BorderStroke(2.dp, if (insideParryWindow) ParchmentWhite else CrimsonEmber),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 42.dp)
                    .size(56.dp)
                    .testTag("combat_parry_button")
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Parry enemy strike",
                        tint = if (insideParryWindow) ObsidianBg else ParchmentWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (insideParryWindow) "PARRY!" else "WAIT",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (insideParryWindow) ObsidianBg else ParchmentWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Weak-Point Reticle target
            if (weakPointActive) {
                val maxW = constraints.maxWidth
                val maxH = constraints.maxHeight
                val reticleSizePx = 128
                val rx = ((maxW - reticleSizePx) * weakPointNormalized.x).roundToInt().coerceAtLeast(maxW / 3)
                val ry = ((maxH - reticleSizePx) * weakPointNormalized.y).roundToInt().coerceAtLeast(0)

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        weakPointActive = false
                        onWeakPointTap()
                    },
                    shape = CircleShape,
                    color = BurnishedGold.copy(alpha = 0.92f),
                    border = BorderStroke(2.dp, ParchmentWhite),
                    modifier = Modifier
                        .offset { IntOffset(rx, ry) }
                        .size(48.dp)
                        .testTag("combat_weakpoint_target")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Strike enemy weak point",
                            tint = ObsidianBg,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 3 Manual Spell / Ability Weaving Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AbilityButton(
                label = "Power Strike",
                cooldownSec = ((powerStrikeReadyAtMs - nowMs) / 1000L).coerceAtLeast(0L),
                icon = Icons.Default.Bolt,
                accent = BurnishedGold,
                testTag = "ability_power_strike",
                onClick = { onAbilityClick("POWER_STRIKE") },
                modifier = Modifier.weight(1f)
            )
            AbilityButton(
                label = "Surge ($arcaneRunesOwned)",
                cooldownSec = ((arcaneSurgeReadyAtMs - nowMs) / 1000L).coerceAtLeast(0L),
                icon = Icons.Default.AutoFixHigh,
                accent = AstralTeal,
                testTag = "ability_arcane_surge",
                onClick = { onAbilityClick("ARCANE_SURGE") },
                modifier = Modifier.weight(1f)
            )
            AbilityButton(
                label = "Rally",
                cooldownSec = ((guildRallyReadyAtMs - nowMs) / 1000L).coerceAtLeast(0L),
                icon = Icons.Default.Favorite,
                accent = EmeraldRune,
                testTag = "ability_guild_rally",
                onClick = { onAbilityClick("GUILD_RALLY") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AbilityButton(
    label: String,
    cooldownSec: Long,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ready = cooldownSec <= 0L
    if (ready) {
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianSurfaceVariant,
                contentColor = accent
            ),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 8.dp),
            modifier = modifier
                .height(48.dp)
                .testTag(testTag)
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            border = BorderStroke(1.dp, ObsidianSurfaceVariant),
            shape = RoundedCornerShape(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 8.dp),
            modifier = modifier
                .height(48.dp)
                .testTag(testTag)
        ) {
            Text(
                text = "${cooldownSec}s",
                style = MaterialTheme.typography.labelMedium,
                color = ParchmentWhite.copy(alpha = 0.55f)
            )
        }
    }
}
