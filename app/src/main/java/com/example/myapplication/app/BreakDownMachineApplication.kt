package com.example.myapplication.app

import android.app.Application
import com.example.myapplication.core.storage.SessionManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class BreakDownMachineApplication : Application() {

    @Inject
    lateinit var sessionManager: SessionManager

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            sessionManager.initialize()
        }
    }
}