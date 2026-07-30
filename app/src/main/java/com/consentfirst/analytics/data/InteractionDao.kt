package com.consentfirst.analytics.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InteractionDao {

    @Insert
    suspend fun insert(event: InteractionEvent)

    @Query("SELECT * FROM interaction_events ORDER BY timestampMinute DESC")
    suspend fun getAll(): List<InteractionEvent>

    @Query("SELECT COUNT(*) FROM interaction_events")
    fun countFlow(): Flow<Int>

    @Query("SELECT gestureType, COUNT(*) as count FROM interaction_events GROUP BY gestureType")
    suspend fun countByGesture(): List<GestureCount>

    /** Full deletion. Used when the user revokes consent or taps "Delete my data". */
    @Query("DELETE FROM interaction_events")
    suspend fun deleteAll()
}

data class GestureCount(
    val gestureType: String,
    val count: Int
)
