package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BibleCalendarNoteDao {

    @Query("SELECT * FROM bible_calendar_notes ORDER BY updatedAt DESC")
    fun getAllNotes(): Flow<List<BibleCalendarNoteEntity>>

    @Query("SELECT * FROM bible_calendar_notes WHERE noteKey = :noteKey LIMIT 1")
    suspend fun getNoteByKey(noteKey: String): BibleCalendarNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: BibleCalendarNoteEntity)

    @Query("SELECT * FROM bible_calendar_notes ORDER BY updatedAt DESC")
    suspend fun getAllNotesOnce(): List<BibleCalendarNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<BibleCalendarNoteEntity>)

    @Query("DELETE FROM bible_calendar_notes")
    suspend fun clearAll()

    @Query("DELETE FROM bible_calendar_notes WHERE noteKey = :noteKey")
    suspend fun deleteNoteByKey(noteKey: String)
}
