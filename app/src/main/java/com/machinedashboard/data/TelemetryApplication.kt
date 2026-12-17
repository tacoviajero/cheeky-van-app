package com.machinedashboard.data

import android.app.Application
import com.machinedashboard.domain.ConnectionTarget
import com.machinedashboard.transport.BluetoothClassicTransport
import com.machinedashboard.transport.TestObdTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TelemetryApplication : Application() {
    val technicalLog by lazy { PersistentObdTechnicalLog(this) }

    val session by lazy {
        val paired = PairedBluetoothAdapters(this)
        val connection = ObdVehicleConnection(factory = { target ->
            when (target) {
                ConnectionTarget.TestAdapter -> TestObdTransport()
                is ConnectionTarget.Bluetooth -> BluetoothClassicTransport(
                    paired.adapter,
                    target.adapter
                )
            }
        }, log = technicalLog)
        ObdSessionController(
            connection,
            CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        )
    }
}
