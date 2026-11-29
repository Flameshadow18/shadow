package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ThemeMaterialNoteDao {
    @Query("SELECT * FROM theme_material_notes ORDER BY updatedAt DESC")
    fun observeAllNotes(): Flow<List<ThemeMaterialNoteEntity>>

    @Query("SELECT * FROM theme_material_notes WHERE themeId = :themeId ORDER BY materialIndex ASC")
    suspend fun getForTheme(themeId: String): List<ThemeMaterialNoteEntity>

    @Query("SELECT * FROM theme_material_notes WHERE materialKey = :materialKey LIMIT 1")
    suspend fun getByKey(materialKey: String): ThemeMaterialNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: ThemeMaterialNoteEntity)

    @Query("DELETE FROM theme_material_notes WHERE materialKey = :materialKey")
    suspend fun deleteByKey(materialKey: String)

    @Query("SELECT * FROM theme_material_notes ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<ThemeMaterialNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<ThemeMaterialNoteEntity>)

    @Query("DELETE FROM theme_material_notes")
    suspend fun clearAll()
}
