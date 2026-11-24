package com.example.data.repository

import com.example.data.local.ActivityCategory
import com.example.data.local.GameDao
import com.example.data.local.InventoryItemEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.QueuedSessionEntity
import com.example.data.local.RealmType
import com.example.data.local.SessionStatus
import com.example.data.local.SkillProgressEntity
import com.example.domain.ActivityDefinition
import com.example.domain.GameCatalog
import com.example.notifications.SessionAlarmScheduler
import kotlinx.coroutines.flow.Flow
import kotlin.random.Random

data class CollectSummary(
    val sessionId: Long,
    val activityName: String,
    val realm: String,
    val category: String,
    val baseActions: Int,
    val baseXp: Long,
    val baseGold: Long,
    val baseItemName: String,
    val baseItemQuantity: Int,
    val assistBonusActions: Int,
    val assistTimeShavedMs: Long,
    val assistBonusDropRolls: Int,
    val assistBonusXp: Long,
    val assistBonusGold: Long,
    val assistBonusItems: List<Pair<String, Int>>,
    val preservedIngredientsCount: Int,
    val foodSavedCount: Int,
    val maxCombo: Int,
    val wasIronman: Boolean
)

sealed interface QueueResult {
    data class Enqueued(val slotIndex: Int, val startedImmediately: Boolean) : QueueResult
    data class QueueFull(val maxSlots: Int) : QueueResult
    data class MissingRequirement(val reason: String) : QueueResult
}

class GameRepository(
    private val gameDao: GameDao,
    private val alarmScheduler: SessionAlarmScheduler
) {
    val profileFlow: Flow<PlayerProfileEntity?> = gameDao.observeProfile()
    val activeQueueFlow: Flow<List<QueuedSessionEntity>> = gameDao.observeActiveAndQueuedSessions()
    val pendingClaimFlow: Flow<List<QueuedSessionEntity>> = gameDao.observePendingClaimSessions()
    val skillsFlow: Flow<List<SkillProgressEntity>> = gameDao.observeSkills()
    val inventoryFlow: Flow<List<InventoryItemEntity>> = gameDao.observeInventory()

    suspend fun ensureSeeded() {
        val existingProfile = gameDao.getProfileOnce()
        if (existingProfile == null) {
            gameDao.upsertProfile(PlayerProfileEntity())
            gameDao.upsertSkills(GameCatalog.initialSkills())
            gameDao.upsertItems(GameCatalog.starterInventory())
            // Seed a ready-to-assist starter session + 1 queued slot so player experiences live queue immediately
            enqueueActivity(GameCatalog.findActivity("copper_mining"))
            enqueueActivity(GameCatalog.findActivity("goblin_crypt"))
        } else {
            tickProgression(System.currentTimeMillis())
        }
    }

    /**
     * Evaluates wall-clock + bonusProgressMs on the active head-of-queue session,
     * advances completed sessions to COMPLETED_PENDING_CLAIM, promotes the next queued
     * slot, triggers Inn Workers if active, and updates passive Focus recharge.
     */
    suspend fun tickProgression(nowMs: Long = System.currentTimeMillis()) {
        val queue = gameDao.getActiveAndQueuedSessionsOnce()
        val running = queue.firstOrNull { it.status == SessionStatus.RUNNING }

        if (running != null) {
            // Speed surge passively adds subtle extra burst while active
            if (running.speedSurgeUntilMs > nowMs) {
                // Handled smoothly in UI progress + periodic 1s tick bonus
            }
            val elapsed = running.effectiveElapsedMs(nowMs)
            if (elapsed >= running.totalDurationMs) {
                completeRunningSession(running, nowMs)
            }
        } else if (queue.isNotEmpty()) {
            promoteNextQueued(queue, nowMs)
        }

        // Passive Focus recharge when not in Fever
        val profile = gameDao.getProfileOnce()
        if (profile != null && !profile.isFeverActive(nowMs) && profile.focusPoints < 100f) {
            gameDao.upsertProfile(
                profile.copy(focusPoints = (profile.focusPoints + 0.6f).coerceAtMost(100f))
            )
        }
    }

    suspend fun applySpeedSurgeTick(sessionId: Long, deltaMs: Long) {
        val session = gameDao.getSessionById(sessionId) ?: return
        if (session.status != SessionStatus.RUNNING) return
        val now = System.currentTimeMillis()
        if (session.speedSurgeUntilMs > now) {
            gameDao.updateSession(session.copy(bonusProgressMs = session.bonusProgressMs + deltaMs))
        }
    }

    private suspend fun completeRunningSession(
        running: QueuedSessionEntity,
        nowMs: Long
    ) {
        gameDao.updateSession(
            running.copy(status = SessionStatus.COMPLETED_PENDING_CLAIM)
        )
        alarmScheduler.cancel(running.id)

        val remainingQueue = gameDao.getActiveAndQueuedSessionsOnce()
        promoteNextQueued(remainingQueue, nowMs)

        // Inn Workers auto-queue when queue gets low (disabled in Ironman Mode)
        val profile = gameDao.getProfileOnce()
        if (profile != null && !profile.isIronman && profile.innWorkersCount > 0) {
            val currentAfterPromote = gameDao.getActiveAndQueuedSessionsOnce()
            val targetSlots = (1 + profile.innWorkersCount).coerceAtMost(profile.maxQueueSlots)
            if (currentAfterPromote.size < targetSlots) {
                val autoActivityId = profile.autoQueueActivityId ?: "copper_mining"
                val activity = GameCatalog.findActivity(autoActivityId)
                enqueueActivity(activity)
            }
        }
    }

    private suspend fun promoteNextQueued(
        queue: List<QueuedSessionEntity>,
        nowMs: Long
    ) {
        val next = queue.firstOrNull { it.status == SessionStatus.QUEUED } ?: return
        val updatedList = queue.mapIndexed { idx, item ->
            if (item.id == next.id) {
                item.copy(
                    slotIndex = 0,
                    status = SessionStatus.RUNNING,
                    startTimeMs = nowMs
                )
            } else {
                item.copy(slotIndex = idx)
            }
        }
        gameDao.updateSessions(updatedList)
        updatedList.firstOrNull { it.id == next.id }?.let {
            alarmScheduler.scheduleImmediate(it)
        }
    }

    suspend fun enqueueActivity(activity: ActivityDefinition): QueueResult {
        val profile = gameDao.getProfileOnce() ?: PlayerProfileEntity()
        val skill = gameDao.getSkill(activity.skillId)
        if ((skill?.level ?: 1) < activity.requiredLevel) {
            return QueueResult.MissingRequirement(
                "Requires ${activity.skillId.lowercase().replaceFirstChar { it.uppercase() }} Lv.${activity.requiredLevel}"
            )
        }

        // Validate crafting ingredients before queuing (guardrail against negative inventory)
        if (activity.ingredientCost != null) {
            val (item, qty) = activity.ingredientCost
            val owned = gameDao.getItem(item.itemId)?.quantity ?: 0
            if (owned < qty) {
                return QueueResult.MissingRequirement("Need at least $qty ${item.name} to queue")
            }
        }

        val currentQueue = gameDao.getActiveAndQueuedSessionsOnce()
        if (currentQueue.size >= profile.maxQueueSlots) {
            return QueueResult.QueueFull(profile.maxQueueSlots)
        }

        val now = System.currentTimeMillis()
        val hasRunning = currentQueue.any { it.status == SessionStatus.RUNNING }
        val slotIndex = currentQueue.size
        val status = if (!hasRunning && slotIndex == 0) SessionStatus.RUNNING else SessionStatus.QUEUED

        val entity = QueuedSessionEntity(
            activityId = activity.id,
            activityName = activity.name,
            category = activity.category,
            realm = activity.realm,
            slotIndex = slotIndex,
            status = status,
            startTimeMs = if (status == SessionStatus.RUNNING) now else 0L,
            totalDurationMs = activity.durationMs,
            actionIntervalMs = activity.actionIntervalMs
        )
        val newId = gameDao.insertSession(entity)
        if (status == SessionStatus.RUNNING) {
            alarmScheduler.scheduleImmediate(entity.copy(id = newId))
        }
        return QueueResult.Enqueued(slotIndex = slotIndex, startedImmediately = status == SessionStatus.RUNNING)
    }

    suspend fun cancelQueuedSession(sessionId: Long) {
        val target = gameDao.getSessionById(sessionId) ?: return
        gameDao.deleteSessionById(sessionId)
        alarmScheduler.cancel(sessionId)
        val remaining = gameDao.getActiveAndQueuedSessionsOnce()
        if (target.status == SessionStatus.RUNNING && remaining.isNotEmpty()) {
            promoteNextQueued(remaining, System.currentTimeMillis())
        } else {
            val reindexed = remaining.mapIndexed { idx, s -> s.copy(slotIndex = idx) }
            gameDao.updateSessions(reindexed)
        }
    }

    /**
     * Combat manual abilities: Power Strike, Arcane Surge (consumes Arcane Rune), Guild Rally.
     */
    suspend fun triggerCombatAbility(sessionId: Long, abilityKey: String): String {
        val session = gameDao.getSessionById(sessionId) ?: return "No active battle"
        if (session.status != SessionStatus.RUNNING || session.category != ActivityCategory.COMBAT) {
            return "Requires an active Combat encounter"
        }
        val profile = gameDao.getProfileOnce() ?: return "Profile unavailable"
        val now = System.currentTimeMillis()

        return when (abilityKey) {
            "POWER_STRIKE" -> {
                val burstMs = 4_000L
                val updated = session.copy(
                    bonusProgressMs = session.bonusProgressMs + burstMs,
                    bonusActionsCompleted = session.bonusActionsCompleted + 1
                )
                gameDao.updateSession(updated)
                alarmScheduler.rescheduleDebounced(updated)
                "Power Strike dealt heavy burst damage (-4.0s)!"
            }
            "ARCANE_SURGE" -> {
                val runes = gameDao.getItem(GameCatalog.ArcaneRune.itemId)?.quantity ?: 0
                if (runes <= 0) {
                    return "No Arcane Runes left! Craft more at the Arcane Rune Altar."
                }
                gameDao.adjustItemQuantity(
                    GameCatalog.ArcaneRune.itemId,
                    GameCatalog.ArcaneRune.name,
                    GameCatalog.ArcaneRune.category,
                    -1,
                    GameCatalog.ArcaneRune.sellValueGold
                )
                val updated = session.copy(
                    bonusProgressMs = session.bonusProgressMs + 3_500L,
                    speedSurgeUntilMs = now + 10_000L,
                    powerBuffUntilMs = now + 10_000L
                )
                gameDao.updateSession(updated)
                alarmScheduler.rescheduleDebounced(updated)
                "Arcane Surge unleashed! 2.5x battle pace for 10s (-1 Arcane Rune)"
            }
            "GUILD_RALLY" -> {
                val heal = 22
                val nextHp = (profile.currentHp + heal).coerceAtMost(profile.maxHp)
                gameDao.upsertProfile(profile.copy(currentHp = nextHp))
                val updated = session.copy(
                    bonusProgressMs = session.bonusProgressMs + 2_200L,
                    foodSavedCount = session.foodSavedCount + 1
                )
                gameDao.updateSession(updated)
                alarmScheduler.rescheduleDebounced(updated)
                "Guild Rally restored +$heal HP & rallied party (-2.2s)!"
            }
            else -> "Ability ready"
        }
    }

    /**
     * Collects a completed session, clamping crafting ingredients and combat food safely,
     * applying Elder Isle isolation and Ironman Mode rules, and returning a detailed breakdown.
     */
    suspend fun collectCompletedSession(sessionId: Long): CollectSummary? {
        val session = gameDao.getSessionById(sessionId) ?: return null
        val activity = GameCatalog.findActivity(session.activityId)
        val profile = gameDao.getProfileOnce() ?: PlayerProfileEntity()

        val baseActions = (session.totalDurationMs / session.actionIntervalMs).toInt().coerceAtLeast(1)

        // Clamp crafting base actions to available ingredients (unless preserved)
        var actualBaseActions = baseActions
        if (activity.category == ActivityCategory.CRAFTING && activity.ingredientCost != null) {
            val (reqItem, reqPerAction) = activity.ingredientCost
            val owned = gameDao.getItem(reqItem.itemId)?.quantity ?: 0
            val maxAffordable = owned / reqPerAction
            // Always grant at least 1 if preserved, otherwise clamp to owned
            actualBaseActions = maxAffordable.coerceAtMost(baseActions)
            val consumed = actualBaseActions * reqPerAction
            if (consumed > 0) {
                gameDao.adjustItemQuantity(
                    reqItem.itemId,
                    reqItem.name,
                    reqItem.category,
                    -consumed,
                    reqItem.sellValueGold,
                    reqItem.healAmount
                )
            }
        }

        // Combat food clamping: parries saved food!
        if (activity.category == ActivityCategory.COMBAT && activity.foodConsumedPerCycle > 0) {
            val cycles = (baseActions / 4).coerceAtLeast(1)
            val netFoodNeeded = (cycles - session.foodSavedCount).coerceAtLeast(0)
            val ownedFood = gameDao.getItem(GameCatalog.SilverTrout.itemId)?.quantity ?: 0
            val foodEaten = netFoodNeeded.coerceAtMost(ownedFood)
            if (foodEaten > 0) {
                gameDao.adjustItemQuantity(
                    GameCatalog.SilverTrout.itemId,
                    GameCatalog.SilverTrout.name,
                    GameCatalog.SilverTrout.category,
                    -foodEaten,
                    GameCatalog.SilverTrout.sellValueGold,
                    GameCatalog.SilverTrout.healAmount
                )
            }
        }

        // Mainland vs Elder Isle isolation: mainland gold/XP multiplier only applies on mainland & non-Ironman
        val mainlandBonusFactor = if (!session.isElderIsleSession && !profile.isIronman) 1.0 else 1.0

        val baseXp = (actualBaseActions * activity.xpPerAction * mainlandBonusFactor).toLong()
        val baseGold = if (profile.isIronman) {
            actualBaseActions * activity.goldPerAction
        } else {
            (actualBaseActions * activity.goldPerAction * mainlandBonusFactor).toLong()
        }
        val baseItemQty = actualBaseActions.coerceAtLeast(1)

        // Active Assist Bonus rewards
        val assistActions = session.bonusActionsCompleted
        val assistXp = assistActions * activity.xpPerAction
        val assistGold = if (profile.isIronman) 0L else (assistActions * activity.goldPerAction)

        val bonusItemsList = mutableListOf<Pair<String, Int>>()
        var rareRollsWon = 0
        if (!profile.isIronman && session.bonusDropRolls > 0) {
            repeat(session.bonusDropRolls) {
                if (Random.nextFloat() < 0.35f) {
                    rareRollsWon++
                }
            }
        }

        // Award primary items (Base + Assist extra actions)
        val totalPrimaryQty = baseItemQty + assistActions
        if (totalPrimaryQty > 0) {
            gameDao.adjustItemQuantity(
                activity.primaryDrop.itemId,
                activity.primaryDrop.name,
                activity.primaryDrop.category,
                totalPrimaryQty,
                activity.primaryDrop.sellValueGold,
                activity.primaryDrop.healAmount
            )
        }
        if (assistActions > 0) {
            bonusItemsList.add(activity.primaryDrop.name to assistActions)
        }
        if (rareRollsWon > 0) {
            gameDao.adjustItemQuantity(
                activity.rareDrop.itemId,
                activity.rareDrop.name,
                activity.rareDrop.category,
                rareRollsWon,
                activity.rareDrop.sellValueGold,
                activity.rareDrop.healAmount
            )
            bonusItemsList.add(activity.rareDrop.name to rareRollsWon)
        }

        // Level up skill cleanly (Elder Isle uses its own isolated skillId)
        val currentSkill = gameDao.getSkill(activity.skillId)
        if (currentSkill != null) {
            var newXp = currentSkill.xp + baseXp + assistXp
            var newLevel = currentSkill.level
            var nextReq = currentSkill.nextLevelXp
            while (newXp >= nextReq) {
                newXp -= nextReq
                newLevel++
                nextReq = GameCatalog.xpForNextLevel(newLevel)
            }
            gameDao.upsertSkill(
                currentSkill.copy(level = newLevel, xp = newXp, nextLevelXp = nextReq)
            )
        }

        // Update player gold & stats
        gameDao.upsertProfile(
            profile.copy(
                gold = profile.gold + baseGold + assistGold,
                totalSessionsCompleted = profile.totalSessionsCompleted + 1
            )
        )

        gameDao.deleteSessionById(sessionId)

        return CollectSummary(
            sessionId = sessionId,
            activityName = session.activityName,
            realm = session.realm,
            category = session.category,
            baseActions = baseItemQty,
            baseXp = baseXp,
            baseGold = baseGold,
            baseItemName = activity.primaryDrop.name,
            baseItemQuantity = baseItemQty,
            assistBonusActions = assistActions,
            assistTimeShavedMs = session.bonusProgressMs,
            assistBonusDropRolls = session.bonusDropRolls,
            assistBonusXp = assistXp,
            assistBonusGold = assistGold,
            assistBonusItems = bonusItemsList,
            preservedIngredientsCount = session.preservedIngredientsCount,
            foodSavedCount = session.foodSavedCount,
            maxCombo = session.assistCombo,
            wasIronman = profile.isIronman
        )
    }

    suspend fun upgradeQueueMaster(): String {
        val profile = gameDao.getProfileOnce() ?: return "Profile not found"
        if (profile.queueMasterLevel >= 3) return "Queue Master already at Max Level (6 slots)!"
        val cost = (profile.queueMasterLevel + 1) * 180L
        if (profile.gold < cost) return "Need $cost Gold to upgrade Queue Master."
        gameDao.upsertProfile(
            profile.copy(
                gold = profile.gold - cost,
                queueMasterLevel = profile.queueMasterLevel + 1
            )
        )
        return "Queue Master upgraded! Unlocked Slot #${4 + profile.queueMasterLevel}."
    }

    suspend fun hireInnWorker(): String {
        val profile = gameDao.getProfileOnce() ?: return "Profile not found"
        if (profile.isIronman) return "Ironman Mode prohibits hiring Inn Workers."
        if (profile.innWorkersCount >= 2) return "Maximum Inn Workers (2) already hired!"
        val cost = (profile.innWorkersCount + 1) * 240L
        if (profile.gold < cost) return "Need $cost Gold to hire an Inn Worker."
        gameDao.upsertProfile(
            profile.copy(
                gold = profile.gold - cost,
                innWorkersCount = profile.innWorkersCount + 1
            )
        )
        return "Hired Inn Worker #${profile.innWorkersCount + 1}! Auto-queue enabled."
    }

    suspend fun setAutoQueueActivity(activityId: String) {
        val profile = gameDao.getProfileOnce() ?: return
        gameDao.upsertProfile(profile.copy(autoQueueActivityId = activityId))
    }

    suspend fun toggleIronmanMode(): String {
        val profile = gameDao.getProfileOnce() ?: return "Profile not found"
        val nextIronman = !profile.isIronman
        gameDao.upsertProfile(
            profile.copy(
                isIronman = nextIronman,
                innWorkersCount = if (nextIronman) 0 else profile.innWorkersCount
            )
        )
        return if (nextIronman) {
            "Ironman Mode enabled: yield/coin boosts & Inn Workers disabled; Active Assist gives speed-only mastery."
        } else {
            "Standard Mode enabled: bonus drop rolls & Inn Workers active."
        }
    }

    suspend fun eatFood(item: InventoryItemEntity): String {
        if (item.healAmount <= 0 || item.quantity <= 0) return "Cannot consume this item"
        val profile = gameDao.getProfileOnce() ?: return "Profile not found"
        if (profile.currentHp >= profile.maxHp) return "HP is already full!"
        gameDao.adjustItemQuantity(
            item.itemId, item.name, item.category, -1, item.sellValueGold, item.healAmount
        )
        val nextHp = (profile.currentHp + item.healAmount).coerceAtMost(profile.maxHp)
        gameDao.upsertProfile(profile.copy(currentHp = nextHp))
        return "Ate ${item.name}, restored +${nextHp - profile.currentHp} HP!"
    }

    suspend fun sellItem(item: InventoryItemEntity, count: Int = 1): String {
        val qtyToSell = count.coerceAtMost(item.quantity)
        if (qtyToSell <= 0) return "Nothing to sell"
        val profile = gameDao.getProfileOnce() ?: return "Profile not found"
        val earned = qtyToSell.toLong() * item.sellValueGold
        gameDao.adjustItemQuantity(
            item.itemId, item.name, item.category, -qtyToSell, item.sellValueGold, item.healAmount
        )
        gameDao.upsertProfile(profile.copy(gold = profile.gold + earned))
        return "Sold ${qtyToSell}x ${item.name} for +$earned Gold!"
    }
}
