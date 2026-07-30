package com.androiddata.collector.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.androiddata.collector.data.dao.CollectorDao
import com.androiddata.collector.data.entity.DeviceSnapshotEntity
import com.androiddata.collector.data.entity.GestureEventEntity
import com.androiddata.collector.data.entity.SensorSampleEntity
import com.androiddata.collector.data.entity.SessionEntity
import com.androiddata.collector.data.entity.TouchEventEntity

@Database(
    entities = [
        TouchEventEntity::class,
        SensorSampleEntity::class,
        SessionEntity::class,
        DeviceSnapshotEntity::class,
        GestureEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CollectorDatabase : RoomDatabase() {
    abstract fun collectorDao(): CollectorDao

    companion object {
        @Volatile
        private var instance: CollectorDatabase? = null

        fun get(context: Context): CollectorDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CollectorDatabase::class.java,
                    "touchlab_collector.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
        }
    }
}
