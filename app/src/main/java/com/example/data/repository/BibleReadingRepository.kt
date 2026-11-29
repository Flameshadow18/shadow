package com.example.data.repository

import com.example.data.local.BibleCalendarNoteDao
import com.example.data.local.BibleCalendarNoteEntity
import com.example.data.local.BibleReadingDao
import com.example.data.local.BibleReadingEntity
import com.example.data.local.BibleReadingSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class BibleReadingRepository(
    private val dao: BibleReadingDao,
    private val calendarNoteDao: BibleCalendarNoteDao? = null
) {
    private val seedMutex = Mutex()
    @Volatile
    private var seededChecked = false

    private val inMemoryCalendarNotes = MutableStateFlow<List<BibleCalendarNoteEntity>>(emptyList())

    val allReadings: Flow<List<BibleReadingEntity>> = dao.getAllReadings()
    val completedCount: Flow<Int> = dao.getCompletedCount()
    val readingsWithNotes: Flow<List<BibleReadingEntity>> = dao.getReadingsWithNotes()
    val notesCount: Flow<Int> = dao.getNotesCount()
    val allCalendarNotes: Flow<List<BibleCalendarNoteEntity>> =
        calendarNoteDao?.getAllNotes() ?: inMemoryCalendarNotes

    fun getReadingsBySection(sectionId: Int): Flow<List<BibleReadingEntity>> {
        return dao.getReadingsBySection(sectionId)
    }

    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        if (seededChecked) return@withContext
        seedMutex.withLock {
            if (!seededChecked) {
                if (dao.getReadingCount() == 0) {
                    dao.insertAll(BibleReadingSeedData.initialReadings)
                }
                seededChecked = true
            }
        }
    }

    suspend fun toggleCompleted(reading: BibleReadingEntity) = withContext(Dispatchers.IO) {
        val nextStatus = !reading.isCompleted
        val timestamp = if (nextStatus) System.currentTimeMillis() else null
        dao.setCompleted(reading.id, nextStatus, timestamp)
    }

    suspend fun setCompleted(id: Int, isCompleted: Boolean) = withContext(Dispatchers.IO) {
        val timestamp = if (isCompleted) System.currentTimeMillis() else null
        dao.setCompleted(id, isCompleted, timestamp)
    }

    suspend fun updateReading(reading: BibleReadingEntity) = withContext(Dispatchers.IO) {
        dao.updateReading(reading)
    }

    suspend fun updateNotes(id: Int, notes: String?) = withContext(Dispatchers.IO) {
        val cleanNotes = notes?.trim()?.ifEmpty { null }
        val updatedAt = if (cleanNotes != null) System.currentTimeMillis() else null
        dao.updateNotes(id, cleanNotes, updatedAt)
    }

    suspend fun saveCalendarDateNote(dateIso: String, content: String?) = withContext(Dispatchers.IO) {
        val noteKey = BibleCalendarNoteEntity.dateKey(dateIso)
        val clean = content?.trim().orEmpty()
        if (clean.isEmpty()) {
            deleteCalendarNoteByKey(noteKey)
        } else {
            upsertCalendarNote(
                BibleCalendarNoteEntity(
                    noteKey = noteKey,
                    targetType = BibleCalendarNoteEntity.TYPE_DATE,
                    dateIso = dateIso.trim(),
                    chapterLabel = "",
                    content = clean,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun saveChapterNote(
        dateIso: String,
        chapterFullLabel: String,
        content: String?
    ) = withContext(Dispatchers.IO) {
        val cleanLabel = chapterFullLabel.trim()
        val noteKey = BibleCalendarNoteEntity.chapterKey(cleanLabel)
        val clean = content?.trim().orEmpty()
        if (clean.isEmpty()) {
            deleteCalendarNoteByKey(noteKey)
        } else {
            upsertCalendarNote(
                BibleCalendarNoteEntity(
                    noteKey = noteKey,
                    targetType = BibleCalendarNoteEntity.TYPE_CHAPTER,
                    dateIso = dateIso.trim(),
                    chapterLabel = cleanLabel,
                    content = clean,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun upsertCalendarNote(note: BibleCalendarNoteEntity) {
        if (calendarNoteDao != null) {
            calendarNoteDao.upsertNote(note)
        } else {
            val updated = inMemoryCalendarNotes.value
                .filterNot { it.noteKey == note.noteKey }
                .toMutableList()
            updated.add(0, note)
            inMemoryCalendarNotes.value = updated
        }
    }

    private suspend fun deleteCalendarNoteByKey(noteKey: String) {
        if (calendarNoteDao != null) {
            calendarNoteDao.deleteNoteByKey(noteKey)
        } else {
            inMemoryCalendarNotes.value = inMemoryCalendarNotes.value
                .filterNot { it.noteKey == noteKey }
        }
    }
}
