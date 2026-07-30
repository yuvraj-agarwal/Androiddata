package com.pulselab.collector

import android.app.Application
import androidx.room.Room
import com.pulselab.collector.data.db.PulseDatabase
import com.pulselab.collector.data.prefs.ConsentStore
import com.pulselab.collector.data.repo.ResearchRepository
import com.pulselab.collector.export.DataExporter
import com.pulselab.collector.sensors.DeviceProfiler
import com.pulselab.collector.sensors.SensorCollector

class PulseLabApp : Application() {

    lateinit var database: PulseDatabase
        private set
    lateinit var repository: ResearchRepository
        private set
    lateinit var consentStore: ConsentStore
        private set
    lateinit var sensorCollector: SensorCollector
        private set
    lateinit var deviceProfiler: DeviceProfiler
        private set
    lateinit var dataExporter: DataExporter
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            this,
            PulseDatabase::class.java,
            "pulselab.db"
        ).fallbackToDestructiveMigration().build()
        repository = ResearchRepository(database)
        consentStore = ConsentStore(this)
        sensorCollector = SensorCollector(this)
        deviceProfiler = DeviceProfiler(this)
        dataExporter = DataExporter(this, repository)
    }
}
