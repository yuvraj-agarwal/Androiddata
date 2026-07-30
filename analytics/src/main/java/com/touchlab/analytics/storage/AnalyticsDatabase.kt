package com.touchlab.analytics.storage

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import com.touchlab.analytics.model.GestureType
import com.touchlab.analytics.model.ToolType
import com.touchlab.analytics.model.TouchAction

@Entity(tableName = "touch_points")
data class TouchPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val screenName: String,
    val pointerId: Int,
    val action: TouchAction,
    val x: Float,
    val y: Float,
    val rawX: Float,
    val rawY: Float,
    val pressure: Float,
    val size: Float,
    val orientation: Float,
    val toolType: ToolType,
    val timestampMs: Long,
    val durationMs: Long
)

@Entity(tableName = "gestures")
data class GestureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val screenName: String,
    val type: GestureType,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val distancePx: Float,
    val durationMs: Long,
    val timestampMs: Long
)

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val sessionId: String,
    val startedAtMs: Long,
    val endedAtMs: Long?,
    val appVersion: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val densityDpi: Int,
    val touchCount: Int,
    val gestureCount: Int
)

@Entity(tableName = "screen_visits")
data class ScreenVisitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val screenName: String,
    val enteredAtMs: Long,
    val exitedAtMs: Long?,
    val interactionCount: Int
)

class AnalyticsConverters {
    @TypeConverter fun fromTouchAction(v: TouchAction): String = v.name
    @TypeConverter fun toTouchAction(v: String): TouchAction = TouchAction.valueOf(v)
    @TypeConverter fun fromToolType(v: ToolType): String = v.name
    @TypeConverter fun toToolType(v: String): ToolType = ToolType.valueOf(v)
    @TypeConverter fun fromGestureType(v: GestureType): String = v.name
    @TypeConverter fun toGestureType(v: String): GestureType = GestureType.valueOf(v)
}

@Dao
interface AnalyticsDao {
    @Insert
    suspend fun insertTouch(point: TouchPointEntity): Long

    @Insert
    suspend fun insertTouches(points: List<TouchPointEntity>)

    @Insert
    suspend fun insertGesture(gesture: GestureEntity): Long

    @Insert
    suspend fun insertSession(session: SessionEntity)

    @Update
    suspend fun updateSession(session: SessionEntity)

    @Insert
    suspend fun insertScreenVisit(visit: ScreenVisitEntity): Long

    @Update
    suspend fun updateScreenVisit(visit: ScreenVisitEntity)

    @Query("SELECT * FROM touch_points ORDER BY timestampMs ASC")
    suspend fun allTouches(): List<TouchPointEntity>

    @Query("SELECT * FROM touch_points WHERE sessionId = :sessionId ORDER BY timestampMs ASC")
    suspend fun touchesForSession(sessionId: String): List<TouchPointEntity>

    @Query("SELECT * FROM gestures ORDER BY timestampMs ASC")
    suspend fun allGestures(): List<GestureEntity>

    @Query("SELECT * FROM gestures WHERE sessionId = :sessionId ORDER BY timestampMs ASC")
    suspend fun gesturesForSession(sessionId: String): List<GestureEntity>

    @Query("SELECT * FROM sessions ORDER BY startedAtMs DESC")
    suspend fun allSessions(): List<SessionEntity>

    @Query("SELECT * FROM sessions WHERE sessionId = :sessionId LIMIT 1")
    suspend fun session(sessionId: String): SessionEntity?

    @Query("SELECT * FROM screen_visits ORDER BY enteredAtMs ASC")
    suspend fun allScreenVisits(): List<ScreenVisitEntity>

    @Query("SELECT * FROM screen_visits WHERE id = :id LIMIT 1")
    suspend fun screenVisit(id: Long): ScreenVisitEntity?

    @Query("SELECT COUNT(DISTINCT screenName) FROM screen_visits WHERE sessionId = :sessionId")
    suspend fun uniqueScreensForSession(sessionId: String): Int

    @Query("SELECT COUNT(*) FROM touch_points")
    suspend fun touchCount(): Int

    @Query("SELECT COUNT(*) FROM gestures")
    suspend fun gestureCount(): Int

    @Query("SELECT COUNT(*) FROM sessions")
    suspend fun sessionCount(): Int

    @Query("DELETE FROM touch_points")
    suspend fun clearTouches()

    @Query("DELETE FROM gestures")
    suspend fun clearGestures()

    @Query("DELETE FROM sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM screen_visits")
    suspend fun clearScreenVisits()
}

@Database(
    entities = [
        TouchPointEntity::class,
        GestureEntity::class,
        SessionEntity::class,
        ScreenVisitEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(AnalyticsConverters::class)
abstract class AnalyticsDatabase : RoomDatabase() {
    abstract fun dao(): AnalyticsDao
}
