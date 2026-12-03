package com.example.evchargermanager.app

import android.app.Application
import com.example.evchargermanager.app.di.AppContainer

/** Pornita prima de orice ecran (declarata in manifest). Creeaza containerul de dependente. */
class EvChargeApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer()
    }
}
