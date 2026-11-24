package com.example

import android.app.Application
import com.example.data.local.IdleFantasyDatabase
import com.example.data.repository.GameRepository
import com.example.domain.ActiveAssistEngine
import com.example.notifications.SessionAlarmScheduler

class AppContainer(application: Application) {
    val database: IdleFantasyDatabase by lazy {
        IdleFantasyDatabase.getInstance(application)
    }

    val alarmScheduler: SessionAlarmScheduler by lazy {
        SessionAlarmScheduler(application)
    }

    val activeAssistEngine: ActiveAssistEngine by lazy {
        ActiveAssistEngine(database.gameDao(), alarmScheduler)
    }

    val gameRepository: GameRepository by lazy {
        GameRepository(database.gameDao(), alarmScheduler)
    }
}

class IdleFantasyApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
