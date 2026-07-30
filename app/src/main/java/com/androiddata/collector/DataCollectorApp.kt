package com.androiddata.collector

import android.app.Application
import com.androiddata.collector.collection.CollectionRepository

class DataCollectorApp : Application() {
    lateinit var repository: CollectionRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = CollectionRepository(this)
    }
}
