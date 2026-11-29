package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bible_calendar_notes",
    indices = [
        Index(value = ["dateIso"]),
        Index(value = ["targetType"])
    ]
)
data class BibleCalendarNoteEntity(
    @PrimaryKey val noteKey: String,
    val targetType: String,
    val dateIso: String,
    val chapterLabel: String = "",
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_DATE = "DATE"
        const val TYPE_CHAPTER = "CHAPTER"

        fun dateKey(dateIso: String): String = "date:${dateIso.trim()}"

        fun chapterKey(chapterFullLabel: String): String = "chapter:${chapterFullLabel.trim()}"
    }
}
