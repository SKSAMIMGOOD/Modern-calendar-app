package com.example.data.repository

import com.example.data.local.EventDao
import com.example.data.local.HabitDao
import com.example.data.model.Event
import com.example.data.model.Habit
import kotlinx.coroutines.flow.Flow

class CalendarRepository(
    private val eventDao: EventDao,
    private val habitDao: HabitDao
) {
    val allEvents: Flow<List<Event>> = eventDao.getAllEvents()
    val allHabits: Flow<List<Habit>> = habitDao.getAllHabits()

    fun getEventsByMonth(year: Int, month: Int): Flow<List<Event>> {
        return eventDao.getEventsByMonth(year, month)
    }

    fun getEventsByDay(year: Int, month: Int, day: Int): Flow<List<Event>> {
        return eventDao.getEventsByDay(year, month, day)
    }

    fun searchEvents(query: String): Flow<List<Event>> {
        return eventDao.searchEvents(query)
    }

    suspend fun insertEvent(event: Event) {
        eventDao.insertEvent(event)
    }

    suspend fun updateEvent(event: Event) {
        eventDao.updateEvent(event)
    }

    suspend fun deleteEvent(event: Event) {
        eventDao.deleteEvent(event)
    }

    suspend fun deleteEventById(eventId: Int) {
        eventDao.deleteEventById(eventId)
    }

    suspend fun insertHabit(habit: Habit) {
        habitDao.insertHabit(habit)
    }

    suspend fun updateHabit(habit: Habit) {
        habitDao.updateHabit(habit)
    }

    suspend fun deleteHabit(habit: Habit) {
        habitDao.deleteHabit(habit)
    }
}
