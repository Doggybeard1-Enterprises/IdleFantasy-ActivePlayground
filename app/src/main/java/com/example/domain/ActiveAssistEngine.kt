package com.example.domain

import com.example.data.local.ActivityCategory
import com.example.data.local.GameDao
import com.example.data.local.QueuedSessionEntity
import com.example.data.local.SessionStatus
import com.example.notifications.SessionAlarmScheduler
import kotlin.random.Random

sealed interface AssistHitResult {
    data class Perfect(
        val progressGainMs: Long,
        val bonusRoll: Boolean = true,
        val triggersSpeedSurge: Boolean = false,
        val preservesIngredient: Boolean = false,
        val savesFood: Boolean = false
    ) : AssistHitResult

    data class Good(
        val progressGainMs: Long
    ) : AssistHitResult

    data object Miss : AssistHitResult
}

data class AssistFeedback(
    val message: String,
    val isPerfect: Boolean,
    val isMiss: Boolean,
    val progressShavedMs: Long,
    val newCombo: Int,
    val bonusRollsAdded: Int,
    val feverTriggered: Boolean = false
)

/**
 * Active "Assist" Engine layered on top of IdleFantasy's running session queue.
 * Decouples progress via [QueuedSessionEntity.bonusProgressMs], respects Elder Isle
 * isolation and Ironman speed-only parity, and applies Focus Gauge anti-burnout pacing.
 */
class ActiveAssistEngine(
    private val gameDao: GameDao,
    private val alarmScheduler: SessionAlarmScheduler
) {
    suspend fun applyAssistHit(
        sessionId: Long,
        hit: AssistHitResult,
        nowMs: Long = System.currentTimeMillis()
    ): AssistFeedback? {
        val session = gameDao.getSessionById(sessionId) ?: return null
        if (session.status != SessionStatus.RUNNING) return null
        val profile = gameDao.getProfileOnce() ?: return null
        val activity = GameCatalog.findActivity(session.activityId)

        val nextCombo = when (hit) {
            is AssistHitResult.Perfect -> (session.assistCombo + 1).coerceAtMost(10)
            is AssistHitResult.Good -> session.assistCombo
            is AssistHitResult.Miss -> 0
        }

        // Combo multiplier (1.0x .. 2.0x)
        val comboMultiplier = 1.0f + (nextCombo * 0.1f)
        // Assist Fever (30s burst window) amplifies progress gain by 1.5x
        val isFever = profile.isFeverActive(nowMs)
        val feverMultiplier = if (isFever) 1.5f else 1.0f
        // Anti-macro / Focus Gauge balance: soft diminishing returns if focus is depleted
        val focusFactor = if (profile.focusPoints <= 5f && !isFever) 0.55f else 1.0f
        // Elder Isle isolation: mainland meta boosts do not apply on Elder Isle
        val realmFactor = if (session.isElderIsleSession) 1.0f else 1.0f

        val rawGainMs = when (hit) {
            is AssistHitResult.Perfect -> hit.progressGainMs
            is AssistHitResult.Good -> hit.progressGainMs
            is AssistHitResult.Miss -> 0L
        }

        val gainMs = (rawGainMs * comboMultiplier * feverMultiplier * focusFactor * realmFactor).toLong()

        // Ironman Mode parity: Active Assist grants speed-only mastery without inflating drop rolls
        val allowYieldRolls = !profile.isIronman
        val extraRolls = if (allowYieldRolls && hit is AssistHitResult.Perfect && hit.bonusRoll) {
            if (isFever) 2 else 1
        } else {
            0
        }

        // Crafting ingredient preservation check (clamped so inventory never goes negative)
        val preservedDelta = if (
            hit is AssistHitResult.Perfect &&
            hit.preservesIngredient &&
            activity.category == ActivityCategory.CRAFTING &&
            activity.ingredientCost != null
        ) {
            1
        } else {
            0
        }

        // Combat parry food saving
        val foodSavedDelta = if (
            hit is AssistHitResult.Perfect &&
            hit.savesFood &&
            activity.category == ActivityCategory.COMBAT
        ) {
            1
        } else {
            0
        }

        // Instant extra action only if crafting ingredients (or free preservation proc) allow it
        var extraActionDelta = if (hit is AssistHitResult.Perfect) 1 else 0
        if (extraActionDelta > 0 && activity.category == ActivityCategory.CRAFTING && activity.ingredientCost != null) {
            val (reqItem, reqCount) = activity.ingredientCost
            if (preservedDelta == 0) {
                val owned = gameDao.getItem(reqItem.itemId)?.quantity ?: 0
                if (owned >= reqCount) {
                    gameDao.adjustItemQuantity(
                        itemId = reqItem.itemId,
                        name = reqItem.name,
                        category = reqItem.category,
                        delta = -reqCount,
                        sellValueGold = reqItem.sellValueGold,
                        healAmount = reqItem.healAmount
                    )
                } else {
                    // Guardrail: clamp bonus crafting actions when ingredients hit zero
                    extraActionDelta = 0
                }
            }
        }

        val nextSurgeUntil = if (hit is AssistHitResult.Perfect && hit.triggersSpeedSurge) {
            nowMs + 10_000L
        } else {
            session.speedSurgeUntilMs
        }

        // Focus gauge update: Perfect builds Fever charge (or drains slightly if below), Fever stays hot
        var nextFocus = profile.focusPoints
        var nextFeverUntil = profile.feverUntilMs
        var feverTriggered = false
        if (!isFever) {
            nextFocus = when (hit) {
                is AssistHitResult.Perfect -> (nextFocus + 14f).coerceAtMost(100f)
                is AssistHitResult.Good -> (nextFocus + 5f).coerceAtMost(100f)
                is AssistHitResult.Miss -> (nextFocus - 12f).coerceAtLeast(0f)
            }
            if (nextFocus >= 100f) {
                nextFeverUntil = nowMs + 25_000L
                nextFocus = 0f
                feverTriggered = true
            }
        }

        val updatedSession = session.copy(
            bonusProgressMs = session.bonusProgressMs + gainMs,
            bonusActionsCompleted = session.bonusActionsCompleted + extraActionDelta,
            bonusDropRolls = session.bonusDropRolls + extraRolls,
            assistCombo = nextCombo,
            preservedIngredientsCount = session.preservedIngredientsCount + preservedDelta,
            foodSavedCount = session.foodSavedCount + foodSavedDelta,
            speedSurgeUntilMs = nextSurgeUntil
        )

        gameDao.updateSession(updatedSession)
        gameDao.upsertProfile(
            profile.copy(
                focusPoints = nextFocus,
                feverUntilMs = nextFeverUntil,
                totalAssistHits = profile.totalAssistHits + if (hit !is AssistHitResult.Miss) 1 else 0
            )
        )

        if (gainMs > 0L || extraRolls > 0) {
            alarmScheduler.rescheduleDebounced(updatedSession)
        }

        val message = when (hit) {
            is AssistHitResult.Perfect -> buildString {
                append("PERFECT! -${gainMs / 1000.0}s")
                if (extraRolls > 0) append(" • +$extraRolls Drop Roll")
                if (preservedDelta > 0) append(" • Ore Saved!")
                if (foodSavedDelta > 0) append(" • Food Parried!")
                if (hit.triggersSpeedSurge) append(" • 2.5x Surge!")
            }
            is AssistHitResult.Good -> "Good Strike • -${gainMs / 1000.0}s"
            is AssistHitResult.Miss -> "Missed Timing • Combo Reset"
        }

        return AssistFeedback(
            message = message,
            isPerfect = hit is AssistHitResult.Perfect,
            isMiss = hit is AssistHitResult.Miss,
            progressShavedMs = gainMs,
            newCombo = nextCombo,
            bonusRollsAdded = extraRolls,
            feverTriggered = feverTriggered
        )
    }

    suspend fun triggerWeakPointStrike(sessionId: Long, nowMs: Long = System.currentTimeMillis()): AssistFeedback? {
        return applyAssistHit(
            sessionId = sessionId,
            hit = AssistHitResult.Perfect(
                progressGainMs = 2_800L,
                bonusRoll = true
            ),
            nowMs = nowMs
        )
    }

    suspend fun triggerParryResult(
        sessionId: Long,
        insideWindow: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): AssistFeedback? {
        val hit = if (insideWindow) {
            AssistHitResult.Perfect(
                progressGainMs = 2_600L,
                bonusRoll = true,
                savesFood = true
            )
        } else {
            AssistHitResult.Miss
        }
        return applyAssistHit(sessionId = sessionId, hit = hit, nowMs = nowMs)
    }
}
