package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    // --- Sessions & Queue ---
    @Query(
        "SELECT * FROM queued_sessions WHERE status IN ('RUNNING', 'QUEUED') ORDER BY slotIndex ASC, createdAtMs ASC"
    )
    fun observeActiveAndQueuedSessions(): Flow<List<QueuedSessionEntity>>

    @Query(
        "SELECT * FROM queued_sessions WHERE status = 'COMPLETED_PENDING_CLAIM' ORDER BY createdAtMs ASC"
    )
    fun observePendingClaimSessions(): Flow<List<QueuedSessionEntity>>

    @Query(
        "SELECT * FROM queued_sessions WHERE status IN ('RUNNING', 'QUEUED') ORDER BY slotIndex ASC, createdAtMs ASC"
    )
    suspend fun getActiveAndQueuedSessionsOnce(): List<QueuedSessionEntity>

    @Query("SELECT * FROM queued_sessions WHERE id = :sessionId")
    suspend fun getSessionById(sessionId: Long): QueuedSessionEntity?

    @Query("SELECT * FROM queued_sessions WHERE status = 'RUNNING' ORDER BY slotIndex ASC LIMIT 1")
    suspend fun getRunningSession(): QueuedSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: QueuedSessionEntity): Long

    @Update
    suspend fun updateSession(session: QueuedSessionEntity)

    @Update
    suspend fun updateSessions(sessions: List<QueuedSessionEntity>)

    @Query("DELETE FROM queued_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    // --- Player Profile ---
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    // --- Skills ---
    @Query("SELECT * FROM skill_progress ORDER BY realm DESC, displayName ASC")
    fun observeSkills(): Flow<List<SkillProgressEntity>>

    @Query("SELECT * FROM skill_progress WHERE skillId = :skillId")
    suspend fun getSkill(skillId: String): SkillProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkills(skills: List<SkillProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkill(skill: SkillProgressEntity)

    // --- Inventory ---
    @Query("SELECT * FROM inventory_items WHERE quantity > 0 ORDER BY category ASC, name ASC")
    fun observeInventory(): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM inventory_items WHERE itemId = :itemId")
    suspend fun getItem(itemId: String): InventoryItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: InventoryItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<InventoryItemEntity>)

    @Transaction
    suspend fun adjustItemQuantity(
        itemId: String,
        name: String,
        category: String,
        delta: Int,
        sellValueGold: Int,
        healAmount: Int = 0
    ): Int {
        val existing = getItem(itemId)
        val currentQty = existing?.quantity ?: 0
        val nextQty = (currentQty + delta).coerceAtLeast(0)
        upsertItem(
            InventoryItemEntity(
                itemId = itemId,
                name = existing?.name ?: name,
                category = existing?.category ?: category,
                quantity = nextQty,
                sellValueGold = existing?.sellValueGold ?: sellValueGold,
                healAmount = existing?.healAmount ?: healAmount
            )
        )
        return nextQty
    }
}
