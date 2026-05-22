package com.example.data.local

import androidx.room.*
import com.example.data.model.Event
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY startYear ASC, startMonth ASC, startDay ASC, startHour ASC, startMinute ASC")
    fun getAllEvents(): Flow<List<Event>>

    @Query("SELECT * FROM events WHERE startYear = :year AND startMonth = :month ORDER BY startDay ASC, startHour ASC, startMinute ASC")
    fun getEventsByMonth(year: Int, month: Int): Flow<List<Event>>

    @Query("SELECT * FROM events WHERE startYear = :year AND startMonth = :month AND startDay = :day ORDER BY startHour ASC, startMinute ASC")
    fun getEventsByDay(year: Int, month: Int, day: Int): Flow<List<Event>>

    @Query("SELECT * FROM events WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY startYear DESC, startMonth DESC, startDay DESC, startHour ASC")
    fun searchEvents(query: String): Flow<List<Event>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: Event)

    @Update
    suspend fun updateEvent(event: Event)

    @Delete
    suspend fun deleteEvent(event: Event)

    @Query("DELETE FROM events WHERE id = :eventId")
    suspend fun deleteEventById(eventId: Int)
}
