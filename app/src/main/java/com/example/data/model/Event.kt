package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "events")
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String = "",
    val startYear: Int,
    val startMonth: Int, // 1 to 12
    val startDay: Int,
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val durationMinutes: Int = 60,
    val category: String, // "Work", "Personal", "Health", "Social", "Finance"
    val colorHex: String,
    val remindMinutesBefore: Int = 0,
    val isCompleted: Boolean = false
)
