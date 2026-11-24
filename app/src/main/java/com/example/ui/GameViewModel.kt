package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ActivityCategory
import com.example.data.local.InventoryItemEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.QueuedSessionEntity
import com.example.data.local.SessionStatus
import com.example.data.local.SkillProgressEntity
import com.example.data.repository.CollectSummary
import com.example.data.repository.GameRepository
import com.example.data.repository.QueueResult
import com.example.domain.ActiveAssistEngine
import com.example.domain.ActivityDefinition
import com.example.domain.AssistFeedback
import com.example.domain.AssistHitResult
import com.example.domain.GameCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

data class IdleFantasyUiState(
    val profile: PlayerProfileEntity = PlayerProfileEntity(),
    val activeQueue: List<QueuedSessionEntity> = emptyList(),
    val pendingClaims: List<QueuedSessionEntity> = emptyList(),
    val skills: List<SkillProgressEntity> = emptyList(),
    val inventory: List<InventoryItemEntity> = emptyList(),
    val nowMs: Long = System.currentTimeMillis(),
    val lastFeedback: AssistFeedback? = null,
    val collectSummary: CollectSummary? = null,
    val bannerMessage: String? = null,
    val powerStrikeReadyAtMs: Long = 0L,
    val arcaneSurgeReadyAtMs: Long = 0L,
    val guildRallyReadyAtMs: Long = 0L
) {
    val runningSession: QueuedSessionEntity?
        get() = activeQueue.firstOrNull { it.status == SessionStatus.RUNNING }

    val waitingQueue: List<QueuedSessionEntity>
        get() = activeQueue.filter { it.status == SessionStatus.QUEUED }

    val isQueueFull: Boolean
        get() = activeQueue.size >= profile.maxQueueSlots
}

class GameViewModel(
    private val repository: GameRepository,
    private val assistEngine: ActiveAssistEngine
) : ViewModel() {

    private val nowMsFlow = MutableStateFlow(System.currentTimeMillis())
    private val feedbackFlow = MutableStateFlow<AssistFeedback?>(null)
    private val collectSummaryFlow = MutableStateFlow<CollectSummary?>(null)
    private val bannerMessageFlow = MutableStateFlow<String?>(null)
    private val cooldownsFlow = MutableStateFlow(Triple(0L, 0L, 0L))

    private val metaFlow = combine(
        nowMsFlow,
        feedbackFlow,
        collectSummaryFlow,
        bannerMessageFlow,
        cooldownsFlow
    ) { now, feedback, summary, msg, cooldowns ->
        MetaBundle(now, feedback, summary, msg, cooldowns)
    }

    val uiState: StateFlow<IdleFantasyUiState> = combine(
        repository.profileFlow,
        repository.activeQueueFlow,
        repository.pendingClaimFlow,
        repository.skillsFlow,
        repository.inventoryFlow,
        metaFlow
    ) { values ->
        val profile = (values[0] as? PlayerProfileEntity) ?: PlayerProfileEntity()
        @Suppress("UNCHECKED_CAST")
        val queue = values[1] as List<QueuedSessionEntity>
        @Suppress("UNCHECKED_CAST")
        val pending = values[2] as List<QueuedSessionEntity>
        @Suppress("UNCHECKED_CAST")
        val skills = values[3] as List<SkillProgressEntity>
        @Suppress("UNCHECKED_CAST")
        val inventory = values[4] as List<InventoryItemEntity>
        val meta = values[5] as MetaBundle

        IdleFantasyUiState(
            profile = profile,
            activeQueue = queue,
            pendingClaims = pending,
            skills = skills,
            inventory = inventory,
            nowMs = meta.nowMs,
            lastFeedback = meta.feedback,
            collectSummary = meta.summary,
            bannerMessage = meta.bannerMessage,
            powerStrikeReadyAtMs = meta.cooldowns.first,
            arcaneSurgeReadyAtMs = meta.cooldowns.second,
            guildRallyReadyAtMs = meta.cooldowns.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = IdleFantasyUiState()
    )

    private data class MetaBundle(
        val nowMs: Long,
        val feedback: AssistFeedback?,
        val summary: CollectSummary?,
        val bannerMessage: String?,
        val cooldowns: Triple<Long, Long, Long>
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            var tickCount = 0
            while (true) {
                val now = System.currentTimeMillis()
                nowMsFlow.value = now
                tickCount++
                if (tickCount % 4 == 0) {
                    // Every 1s: evaluate session completions, Inn Workers, and Speed Surge ticks
                    val running = uiState.value.runningSession
                    if (running != null && running.speedSurgeUntilMs > now) {
                        repository.applySpeedSurgeTick(running.id, 1_200L)
                    }
                    repository.tickProgression(now)
                }
                delay(250L)
            }
        }
    }

    fun onTimingBarAttempt(accuracy: Float) {
        val session = uiState.value.runningSession ?: return
        val now = System.currentTimeMillis()
        val isCrafting = session.category == ActivityCategory.CRAFTING
        val hit = when {
            accuracy >= 0.72f -> {
                val preserves = isCrafting && Random.nextFloat() < 0.25f
                AssistHitResult.Perfect(
                    progressGainMs = if (isCrafting) 3_200L else 3_500L,
                    bonusRoll = true,
                    triggersSpeedSurge = isCrafting,
                    preservesIngredient = preserves
                )
            }
            accuracy >= 0.30f -> AssistHitResult.Good(progressGainMs = 1_500L)
            else -> AssistHitResult.Miss
        }
        viewModelScope.launch {
            val feedback = assistEngine.applyAssistHit(session.id, hit, now)
            feedbackFlow.value = feedback
            repository.tickProgression(now)
        }
    }

    fun onBonusNodeTap() {
        val session = uiState.value.runningSession ?: return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val feedback = assistEngine.applyAssistHit(
                sessionId = session.id,
                hit = AssistHitResult.Perfect(
                    progressGainMs = 2_400L,
                    bonusRoll = true
                ),
                nowMs = now
            )
            feedbackFlow.value = feedback
            repository.tickProgression(now)
        }
    }

    fun onParryAttempt(insideWindow: Boolean) {
        val session = uiState.value.runningSession ?: return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val feedback = assistEngine.triggerParryResult(session.id, insideWindow, now)
            feedbackFlow.value = feedback
            repository.tickProgression(now)
        }
    }

    fun onWeakPointTap() {
        val session = uiState.value.runningSession ?: return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val feedback = assistEngine.triggerWeakPointStrike(session.id, now)
            feedbackFlow.value = feedback
            repository.tickProgression(now)
        }
    }

    fun onCombatAbility(abilityKey: String) {
        val session = uiState.value.runningSession ?: return
        val now = System.currentTimeMillis()
        val (pReady, aReady, gReady) = cooldownsFlow.value
        val isReady = when (abilityKey) {
            "POWER_STRIKE" -> now >= pReady
            "ARCANE_SURGE" -> now >= aReady
            "GUILD_RALLY" -> now >= gReady
            else -> false
        }
        if (!isReady) {
            bannerMessageFlow.value = "Ability still recharging!"
            return
        }

        viewModelScope.launch {
            val resultMsg = repository.triggerCombatAbility(session.id, abilityKey)
            if (!resultMsg.startsWith("No Arcane Runes")) {
                cooldownsFlow.value = when (abilityKey) {
                    "POWER_STRIKE" -> Triple(now + 6_000L, aReady, gReady)
                    "ARCANE_SURGE" -> Triple(pReady, now + 14_000L, gReady)
                    "GUILD_RALLY" -> Triple(pReady, aReady, now + 12_000L)
                    else -> cooldownsFlow.value
                }
            }
            bannerMessageFlow.value = resultMsg
            repository.tickProgression(now)
        }
    }

    fun onEnqueueActivity(activity: ActivityDefinition) {
        viewModelScope.launch {
            when (val res = repository.enqueueActivity(activity)) {
                is QueueResult.Enqueued -> {
                    bannerMessageFlow.value = if (res.startedImmediately) {
                        "Started ${activity.name} in Active Slot!"
                    } else {
                        "Queued ${activity.name} in Slot #${res.slotIndex + 1}."
                    }
                }
                is QueueResult.QueueFull -> {
                    bannerMessageFlow.value =
                        "All ${res.maxSlots} queue slots full! Head to Arena to Assist the active slot."
                }
                is QueueResult.MissingRequirement -> {
                    bannerMessageFlow.value = res.reason
                }
            }
        }
    }

    fun onCancelSession(sessionId: Long) {
        viewModelScope.launch {
            repository.cancelQueuedSession(sessionId)
            bannerMessageFlow.value = "Removed session from queue."
        }
    }

    fun onCollectSession(sessionId: Long) {
        viewModelScope.launch {
            val summary = repository.collectCompletedSession(sessionId)
            if (summary != null) {
                collectSummaryFlow.value = summary
            }
        }
    }

    fun dismissCollectSummary() {
        collectSummaryFlow.value = null
    }

    fun clearBannerMessage() {
        bannerMessageFlow.value = null
    }

    fun onUpgradeQueueMaster() {
        viewModelScope.launch {
            bannerMessageFlow.value = repository.upgradeQueueMaster()
        }
    }

    fun onHireInnWorker() {
        viewModelScope.launch {
            bannerMessageFlow.value = repository.hireInnWorker()
        }
    }

    fun onSetAutoQueueActivity(activityId: String) {
        viewModelScope.launch {
            repository.setAutoQueueActivity(activityId)
            val name = GameCatalog.findActivity(activityId).name
            bannerMessageFlow.value = "Inn Workers will auto-queue: $name"
        }
    }

    fun onToggleIronmanMode() {
        viewModelScope.launch {
            bannerMessageFlow.value = repository.toggleIronmanMode()
        }
    }

    fun onEatFood(item: InventoryItemEntity) {
        viewModelScope.launch {
            bannerMessageFlow.value = repository.eatFood(item)
        }
    }

    fun onSellItem(item: InventoryItemEntity, count: Int) {
        viewModelScope.launch {
            bannerMessageFlow.value = repository.sellItem(item, count)
        }
    }

    companion object {
        fun provideFactory(
            repository: GameRepository,
            assistEngine: ActiveAssistEngine
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GameViewModel(repository, assistEngine) as T
            }
        }
    }
}
