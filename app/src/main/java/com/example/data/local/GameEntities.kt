package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object SessionStatus {
    const val RUNNING = "RUNNING"
    const val QUEUED = "QUEUED"
    const val COMPLETED_PENDING_CLAIM = "COMPLETED_PENDING_CLAIM"
}

object ActivityCategory {
    const val GATHERING = "GATHERING"
    const val CRAFTING = "CRAFTING"
    const val COMBAT = "COMBAT"
}

object RealmType {
    const val MAINLAND = "MAINLAND"
    const val ELDER_ISLE = "ELDER_ISLE"
}

/**
 * Represents a queued or running idle session in the Queue Master pipeline.
 * Effective elapsed progress is decoupled from wall-clock time via [bonusProgressMs].
 */
@Entity(tableName = "queued_sessions")
data class QueuedSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val activityId: String,
    val activityName: String,
    val category: String,
    val realm: String,
    val slotIndex: Int,
    val status: String,
    val startTimeMs: Long,
    val totalDurationMs: Long,
    val actionIntervalMs: Long,
    val bonusProgressMs: Long = 0L,
    val bonusActionsCompleted: Int = 0,
    val bonusDropRolls: Int = 0,
    val assistCombo: Int = 0,
    val preservedIngredientsCount: Int = 0,
    val foodSavedCount: Int = 0,
    val speedSurgeUntilMs: Long = 0L,
    val powerBuffUntilMs: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val isElderIsleSession: Boolean
        get() = realm == RealmType.ELDER_ISLE

    fun effectiveElapsedMs(nowMs: Long): Long {
        if (status != SessionStatus.RUNNING || startTimeMs <= 0L) return 0L
        return ((nowMs - startTimeMs).coerceAtLeast(0L) + bonusProgressMs)
            .coerceAtMost(totalDurationMs)
    }

    fun projectedEndTimeMs(nowMs: Long): Long {
        if (status != SessionStatus.RUNNING || startTimeMs <= 0L) {
            return nowMs + totalDurationMs
        }
        return (startTimeMs + totalDurationMs - bonusProgressMs).coerceAtLeast(nowMs)
    }

    fun remainingMs(nowMs: Long): Long {
        if (status == SessionStatus.COMPLETED_PENDING_CLAIM) return 0L
        if (status == SessionStatus.QUEUED) return totalDurationMs
        return (totalDurationMs - effectiveElapsedMs(nowMs)).coerceAtLeast(0L)
    }
}

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val gold: Long = 250L,
    val maxHp: Int = 120,
    val currentHp: Int = 120,
    val queueMasterLevel: Int = 0, // 0..3 => 3 base slots + up to 3 = 6 total slots
    val innWorkersCount: Int = 0,  // 0..2 => auto-queues favorite skill when queue drops low
    val isIronman: Boolean = false,
    val autoQueueActivityId: String? = "copper_mining",
    val focusPoints: Float = 100f,
    val feverUntilMs: Long = 0L,
    val totalAssistHits: Int = 0,
    val totalSessionsCompleted: Int = 0
) {
    val maxQueueSlots: Int
        get() = 3 + queueMasterLevel.coerceIn(0, 3)

    fun isFeverActive(nowMs: Long): Boolean = feverUntilMs > nowMs
}

@Entity(tableName = "skill_progress")
data class SkillProgressEntity(
    @PrimaryKey val skillId: String,
    val displayName: String,
    val realm: String,
    val level: Int,
    val xp: Long,
    val nextLevelXp: Long
)

@Entity(tableName = "inventory_items")
data class InventoryItemEntity(
    @PrimaryKey val itemId: String,
    val name: String,
    val category: String,
    val quantity: Int,
    val sellValueGold: Int,
    val healAmount: Int = 0
)
