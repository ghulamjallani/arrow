package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.GameRepository
import com.example.media.HapticsEngine
import com.example.media.SoundEngine
import com.example.monetization.AdsController
import com.example.network.WifiMonitor
import com.example.rankings.RankingRepository

class AppContainer(application: Application) {
    val database: AppDatabase = AppDatabase.getInstance(application)
    val repository: GameRepository = GameRepository(database.gameDao())
    val soundEngine: SoundEngine = SoundEngine()
    val hapticsEngine: HapticsEngine = HapticsEngine(application)
    val adsController: AdsController = AdsController()
    val wifiMonitor: WifiMonitor = WifiMonitor(application)
    val rankingRepository: RankingRepository by lazy { RankingRepository(application) }
}

class ArrowEscapeApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTerminate() {
        super.onTerminate()
        container.soundEngine.release()
        container.wifiMonitor.unregister()
    }
}
