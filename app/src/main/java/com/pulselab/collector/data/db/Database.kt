package com.pulselab.collector.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import com.pulselab.collector.data.model.DeviceSnapshot
import com.pulselab.collector.data.model.ResearchSession
import com.pulselab.collector.data.model.SensorSample
import com.pulselab.collector.data.model.TouchPoint
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: ResearchSession)

    @Update
    suspend fun update(session: ResearchSession)

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<ResearchSession>>

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun getById(id: String): ResearchSession?

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM sessions")
    suspend fun deleteAll()

    @Query("UPDATE sessions SET touchCount = touchCount + 1 WHERE id = :id")
    suspend fun incrementTouch(id: String)

    @Query("UPDATE sessions SET sensorSampleCount = sensorSampleCount + :n WHERE id = :id")
    suspend fun addSensorCount(id: String, n: Int)
}

@Dao
interface TouchDao {
    @Insert
    suspend fun insert(point: TouchPoint): Long

    @Insert
    suspend fun insertAll(points: List<TouchPoint>)

    @Query("SELECT * FROM touch_points WHERE sessionId = :sessionId ORDER BY timestampMs ASC")
    suspend fun forSession(sessionId: String): List<TouchPoint>

    @Query("SELECT COUNT(*) FROM touch_points WHERE sessionId = :sessionId")
    suspend fun countForSession(sessionId: String): Int

    @Query("SELECT COUNT(*) FROM touch_points")
    fun observeTotalCount(): Flow<Int>

    @Query("DELETE FROM touch_points")
    suspend fun deleteAll()
}

@Dao
interface SensorDao {
    @Insert
    suspend fun insert(sample: SensorSample): Long

    @Insert
    suspend fun insertAll(samples: List<SensorSample>)

    @Query("SELECT * FROM sensor_samples WHERE sessionId = :sessionId ORDER BY timestampMs ASC")
    suspend fun forSession(sessionId: String): List<SensorSample>

    @Query("SELECT COUNT(*) FROM sensor_samples WHERE sessionId = :sessionId")
    suspend fun countForSession(sessionId: String): Int

    @Query("SELECT COUNT(*) FROM sensor_samples")
    fun observeTotalCount(): Flow<Int>

    @Query("DELETE FROM sensor_samples")
    suspend fun deleteAll()
}

@Dao
interface DeviceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: DeviceSnapshot)

    @Query("SELECT * FROM device_snapshots WHERE sessionId = :sessionId")
    suspend fun forSession(sessionId: String): DeviceSnapshot?

    @Query("SELECT * FROM device_snapshots")
    suspend fun all(): List<DeviceSnapshot>

    @Query("DELETE FROM device_snapshots")
    suspend fun deleteAll()
}

@Database(
    entities = [
        ResearchSession::class,
        TouchPoint::class,
        SensorSample::class,
        DeviceSnapshot::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PulseDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun touchDao(): TouchDao
    abstract fun sensorDao(): SensorDao
    abstract fun deviceDao(): DeviceDao
}
