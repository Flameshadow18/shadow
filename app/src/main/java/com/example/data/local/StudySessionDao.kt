package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySessionDao {

    @Query("SELECT * FROM study_sessions WHERE profileType = :profileType ORDER BY monthIndex ASC, week ASC")
    fun getSessionsByProfile(profileType: String): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE profileType = :profileType AND TRIM(notes) != '' ORDER BY monthIndex ASC, week ASC")
    fun getSessionsWithNotes(profileType: String): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE mondayDateIso <= :sundayIso AND mondayDateIso >= :mondayIso")
    fun getSessionsInDateRange(mondayIso: String, sundayIso: String): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: String): StudySessionEntity?

    @Query("SELECT COUNT(*) FROM study_sessions WHERE profileType = :profileType")
    suspend fun getSessionCount(profileType: String): Int

    @Query("SELECT MAX(monthIndex) FROM study_sessions WHERE profileType = :profileType")
    suspend fun getMaxMonthIndex(profileType: String): Int?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(sessions: List<StudySessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: StudySessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSessions(sessions: List<StudySessionEntity>)

    @Query("SELECT * FROM study_sessions WHERE profileType = :profileType ORDER BY monthIndex ASC, week ASC")
    suspend fun getSessionsByProfileOnce(profileType: String): List<StudySessionEntity>

    @Query("SELECT * FROM study_sessions ORDER BY profileType ASC, monthIndex ASC, week ASC")
    suspend fun getAllSessionsOnce(): List<StudySessionEntity>

    @Query("DELETE FROM study_sessions")
    suspend fun deleteAllSessions()

    @Query("UPDATE study_sessions SET isCompleted = :isCompleted, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateCompletion(id: String, isCompleted: Boolean, updatedAt: Long)

    @Query("UPDATE study_sessions SET chosenArticle = :chosenArticle, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateChosenArticle(id: String, chosenArticle: String, updatedAt: Long)

    @Query("UPDATE study_sessions SET notes = :notes, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateNotes(id: String, notes: String, updatedAt: Long)

    @Query("UPDATE study_sessions SET theme = :theme, `references` = :references, isCustomTheme = :isCustom, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTheme(id: String, theme: String, references: String, isCustom: Boolean, updatedAt: Long)

    @Query(
        "UPDATE study_sessions SET monthIndex = :monthIndex, year = :year, month = :month, " +
            "monthName = :monthName, week = :week, mondayDateIso = :dateIso, " +
            "mondayDateShortFr = :dateShortFr, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun updateScheduledDate(
        id: String,
        monthIndex: Int,
        year: Int,
        month: Int,
        monthName: String,
        week: Int,
        dateIso: String,
        dateShortFr: String,
        updatedAt: Long
    )

    @Query("DELETE FROM study_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: String)

    @Query("UPDATE study_sessions SET jwOrgSuggestedTitle = :title, jwOrgSuggestedUrl = :url, jwOrgSyncedAt = :syncedAt WHERE id = :id")
    suspend fun updateJwSuggestion(id: String, title: String, url: String, syncedAt: Long)

    @Query("SELECT * FROM study_sessions WHERE profileType = :profileType AND isCustomTheme = 0 AND jwOrgSuggestedUrl IS NULL ORDER BY monthIndex ASC, week ASC LIMIT :limit")
    suspend fun getUpcomingUnsuggestedSessions(profileType: String, limit: Int): List<StudySessionEntity>

    // Cache articles jw.org
    @Query("SELECT * FROM jw_articles_cache ORDER BY fetchedAt DESC")
    fun getAllCachedArticles(): Flow<List<JwArticleCacheEntity>>

    @Query("SELECT * FROM jw_articles_cache ORDER BY fetchedAt DESC")
    suspend fun getAllCachedArticlesOnce(): List<JwArticleCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArticles(articles: List<JwArticleCacheEntity>)

    @Query("SELECT MAX(fetchedAt) FROM jw_articles_cache")
    suspend fun getLastArticleFetchTime(): Long?
}
