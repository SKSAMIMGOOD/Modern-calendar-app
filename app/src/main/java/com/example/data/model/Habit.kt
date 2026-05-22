package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val icon: String, // String representation of the icon type
    val streak: Int = 0,
    val completedDates: String = "", // Semicolon-separated completed dates (e.g., "2026-05-20;2026-05-21")
    val colorHex: String
)
