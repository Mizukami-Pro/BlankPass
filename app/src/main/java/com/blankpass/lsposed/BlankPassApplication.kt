package com.blankpass.lsposed

import android.app.Application
import com.blankpass.lsposed.data.ConfigRepository
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class BlankPassApplication : Application() {
    private val serviceState = MutableStateFlow<XposedService?>(null)
    val serviceFlow = serviceState.asStateFlow()

    lateinit var repository: ConfigRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = ConfigRepository(this, serviceFlow)

        XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
            override fun onServiceBind(service: XposedService) {
                serviceState.value = service
            }

            override fun onServiceDied(service: XposedService) {
                if (serviceState.value === service) {
                    serviceState.value = null
                }
            }
        })
    }
}