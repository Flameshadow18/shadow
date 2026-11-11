package com.example.data.repository

import com.example.data.local.BibleReadingDao
import com.example.data.local.BibleReadingEntity
import com.example.data.local.BibleReadingSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class BibleReadingRepository(private val dao: BibleReadingDao) {

    val allReadings: Flow<List<BibleReadingEntity>> = dao.getAllReadings()
    val completedCount: Flow<Int> = dao.getCompletedCount()
    val readingsWithNotes: Flow<List<BibleReadingEntity>> = dao.getReadingsWithNotes()
    val notesCount: Flow<Int> = dao.getNotesCount()

    fun getReadingsBySection(sectionId: Int): Flow<List<BibleReadingEntity>> {
        return dao.getReadingsBySection(sectionId)
    }

    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.getReadingCount() == 0) {
            dao.insertAll(BibleReadingSeedData.initialReadings)
        }
    }

    suspend fun toggleCompleted(reading: BibleReadingEntity) = withContext(Dispatchers.IO) {
        val nextStatus = !reading.isCompleted
        val timestamp = if (nextStatus) System.currentTimeMillis() else null
        dao.setCompleted(reading.id, nextStatus, timestamp)
    }

    suspend fun updateReading(reading: BibleReadingEntity) = withContext(Dispatchers.IO) {
        dao.updateReading(reading)
    }

    suspend fun updateNotes(id: Int, notes: String?) = withContext(Dispatchers.IO) {
        val cleanNotes = notes?.trim()?.ifEmpty { null }
        val updatedAt = if (cleanNotes != null) System.currentTimeMillis() else null
        dao.updateNotes(id, cleanNotes, updatedAt)
    }
}
