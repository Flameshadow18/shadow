package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bible_readings",
    indices = [
        Index(value = ["dayIndex"]),
        Index(value = ["sectionId"]),
        Index(value = ["isCompleted"])
    ]
)
data class BibleReadingEntity(
    @PrimaryKey val id: Int,
    val dayIndex: Int,
    val sectionId: Int,
    val sectionName: String,
    val sectionColor: String,
    val book: String,
    val chapters: String,
    val marker: String? = null,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val notes: String? = null,
    val notesUpdatedAt: Long? = null
)
