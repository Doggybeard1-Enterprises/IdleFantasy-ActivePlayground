package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.IdleFantasyDatabase
import com.example.data.repository.GameRepository
import com.example.data.repository.QueueResult
import com.example.domain.ActiveAssistEngine
import com.example.domain.AssistHitResult
import com.example.domain.GameCatalog
import com.example.notifications.SessionAlarmScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: IdleFantasyDatabase
    private lateinit var scheduler: SessionAlarmScheduler
    private lateinit var repository: GameRepository
    private lateinit var assistEngine: ActiveAssistEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, IdleFantasyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        scheduler = SessionAlarmScheduler(context)
        repository = GameRepository(db.gameDao(), scheduler)
        assistEngine = ActiveAssistEngine(db.gameDao(), scheduler)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches IdleFantasy-ActivePlayground`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("IdleFantasy-ActivePlayground", appName)
    }

    @Test
    fun `active assist adds burst progress and updates combo even when queue is full`() = runTest {
        repository.ensureSeeded()
        // Fill remaining slot (starter seeds 2 of 3 base slots)
        val thirdResult = repository.enqueueActivity(GameCatalog.findActivity("river_fishing"))
        assertTrue(thirdResult is QueueResult.Enqueued)

        val fourthResult = repository.enqueueActivity(GameCatalog.findActivity("copper_mining"))
        assertTrue(fourthResult is QueueResult.QueueFull)

        val running = db.gameDao().getRunningSession()
        assertNotNull(running)

        val feedback = assistEngine.applyAssistHit(
            sessionId = running!!.id,
            hit = AssistHitResult.Perfect(progressGainMs = 3_500L, bonusRoll = true),
            nowMs = System.currentTimeMillis()
        )
        assertNotNull(feedback)
        assertEquals(1, feedback!!.newCombo)
        assertTrue(feedback.progressShavedMs >= 3_500L)

        val updated = db.gameDao().getSessionById(running.id)!!
        assertTrue(updated.bonusProgressMs >= 3_500L)
        assertEquals(1, updated.bonusActionsCompleted)
        assertEquals(1, updated.bonusDropRolls)
    }

    @Test
    fun `ironman mode restricts bonus drop rolls and inn workers while preserving speed assist`() = runTest {
        repository.ensureSeeded()
        repository.toggleIronmanMode()
        val workerMsg = repository.hireInnWorker()
        assertTrue(workerMsg.contains("Ironman", ignoreCase = true))

        val running = db.gameDao().getRunningSession()!!
        val feedback = assistEngine.applyAssistHit(
            sessionId = running.id,
            hit = AssistHitResult.Perfect(progressGainMs = 3_000L, bonusRoll = true),
            nowMs = System.currentTimeMillis()
        )!!
        assertEquals(0, feedback.bonusRollsAdded)
        assertTrue(feedback.progressShavedMs >= 3_000L)
    }

    @Test
    fun `elder isle sessions award isolated elder skill xp and collect summary breaks down bonuses`() = runTest {
        repository.ensureSeeded()
        val elderActivity = GameCatalog.findActivity("elder_crystal_mining")
        val enq = repository.enqueueActivity(elderActivity)
        assertTrue(enq is QueueResult.Enqueued)

        val queue = db.gameDao().observeActiveAndQueuedSessions().first()
        val elderSession = queue.first { it.activityId == elderActivity.id }
        val summary = repository.collectCompletedSession(elderSession.id)
        assertNotNull(summary)
        assertEquals("ELDER_ISLE", summary!!.realm)
        val elderSkill = db.gameDao().getSkill("ELDER_HARVEST")!!
        assertTrue(elderSkill.xp > 0L || elderSkill.level > 1)
    }
}
