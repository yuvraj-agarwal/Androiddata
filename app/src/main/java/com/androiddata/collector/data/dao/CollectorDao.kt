package com.androiddata.collector.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.androiddata.collector.data.entity.DeviceSnapshotEntity
import com.androiddata.collector.data.entity.GestureEventEntity
import com.androiddata.collector.data.entity.SensorSampleEntity
import com.androiddata.collector.data.entity.SessionEntity
import com.androiddata.collector.data.entity.TouchEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectorDao {
    @Insert
    suspend fun insertTouch(event: TouchEventEntity): Long

    @Insert
    suspend fun insertTouches(events: List<TouchEventEntity>)

    @Insert
    suspend fun insertSensor(sample: SensorSampleEntity): Long

    @Insert
    suspend fun insertSensors(samples: List<SensorSampleEntity>)

    @Insert
    suspend fun insertGesture(event: GestureEventEntity): Long

    @Insert
    suspend fun insertDeviceSnapshot(snapshot: DeviceSnapshotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: SessionEntity)

    @Update
    suspend fun updateSession(session: SessionEntity)

    @Query("SELECT * FROM sessions ORDER BY startedAtMs DESC")
    fun observeSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getSession(sessionId: String): SessionEntity?

    @Query("SELECT * FROM touch_events WHERE sessionId = :sessionId ORDER BY timestampMs ASC")
    suspend fun getTouches(sessionId: String): List<TouchEventEntity>

    @Query("SELECT * FROM touch_events ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecentTouches(limit: Int): Flow<List<TouchEventEntity>>

    @Query("SELECT COUNT(*) FROM touch_events")
    fun observeTouchCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sensor_samples")
    fun observeSensorCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM gesture_events")
    fun observeGestureCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sessions")
    fun observeSessionCount(): Flow<Int>

    @Query("SELECT * FROM sensor_samples WHERE sessionId = :sessionId ORDER BY timestampMs ASC")
    suspend fun getSensors(sessionId: String): List<SensorSampleEntity>

    @Query("SELECT * FROM gesture_events WHERE sessionId = :sessionId ORDER BY timestampMs ASC")
    suspend fun getGestures(sessionId: String): List<GestureEventEntity>

    @Query("SELECT * FROM device_snapshots WHERE sessionId = :sessionId ORDER BY capturedAtMs DESC LIMIT 1")
    suspend fun getDeviceSnapshot(sessionId: String): DeviceSnapshotEntity?

    @Query("SELECT * FROM device_snapshots ORDER BY capturedAtMs DESC LIMIT 1")
    fun observeLatestDevice(): Flow<DeviceSnapshotEntity?>

    @Query("DELETE FROM touch_events")
    suspend fun clearTouches()

    @Query("DELETE FROM sensor_samples")
    suspend fun clearSensors()

    @Query("DELETE FROM gesture_events")
    suspend fun clearGestures()

    @Query("DELETE FROM device_snapshots")
    suspend fun clearDevices()

    @Query("DELETE FROM sessions")
    suspend fun clearSessions()

    @Query(
        """
        SELECT COUNT(*) FROM touch_events WHERE sessionId = :sessionId
        """
    )
    suspend fun countTouches(sessionId: String): Int

    @Query(
        """
        SELECT COUNT(*) FROM sensor_samples WHERE sessionId = :sessionId
        """
    )
    suspend fun countSensors(sessionId: String): Int
}
