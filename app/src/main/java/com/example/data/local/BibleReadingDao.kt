package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BibleReadingDao {
    @Query("SELECT * FROM bible_readings ORDER BY dayIndex ASC")
    fun getAllReadings(): Flow<List<BibleReadingEntity>>

    @Query("SELECT * FROM bible_readings WHERE sectionId = :sectionId ORDER BY dayIndex ASC")
    fun getReadingsBySection(sectionId: Int): Flow<List<BibleReadingEntity>>

    @Query("SELECT * FROM bible_readings WHERE notes IS NOT NULL AND TRIM(notes) != '' ORDER BY notesUpdatedAt DESC, dayIndex ASC")
    fun getReadingsWithNotes(): Flow<List<BibleReadingEntity>>

    @Query("SELECT * FROM bible_readings WHERE id = :id LIMIT 1")
    fun getReadingById(id: Int): Flow<BibleReadingEntity?>

    @Query("SELECT COUNT(*) FROM bible_readings")
    suspend fun getReadingCount(): Int

    @Query("SELECT COUNT(*) FROM bible_readings WHERE isCompleted = 1")
    fun getCompletedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM bible_readings WHERE notes IS NOT NULL AND TRIM(notes) != ''")
    fun getNotesCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(readings: List<BibleReadingEntity>)

    @Update
    suspend fun updateReading(reading: BibleReadingEntity)

    @Query("UPDATE bible_readings SET isCompleted = :isCompleted, completedAt = :completedAt WHERE id = :id")
    suspend fun setCompleted(id: Int, isCompleted: Boolean, completedAt: Long?)

    @Query("SELECT * FROM bible_readings ORDER BY dayIndex ASC")
    suspend fun getAllReadingsOnce(): List<BibleReadingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(readings: List<BibleReadingEntity>)

    @Query("DELETE FROM bible_readings")
    suspend fun clearAll()

    @Query("UPDATE bible_readings SET notes = :notes, notesUpdatedAt = :updatedAt WHERE id = :id")
    suspend fun updateNotes(id: Int, notes: String?, updatedAt: Long?)
}
