package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ThemeMaterialProgressDao {
    @Query("SELECT materialKey FROM theme_material_progress WHERE isRead = 1")
    fun observeReadMaterialKeys(): Flow<List<String>>

    @Query("SELECT * FROM theme_material_progress WHERE isRead = 1 ORDER BY readAt DESC")
    fun observeReadMaterials(): Flow<List<ThemeMaterialProgressEntity>>

    @Query("SELECT * FROM theme_material_progress")
    suspend fun getAllOnce(): List<ThemeMaterialProgressEntity>

    @Query("SELECT * FROM theme_material_progress WHERE themeId = :themeId")
    suspend fun getForTheme(themeId: String): List<ThemeMaterialProgressEntity>

    @Query("SELECT * FROM theme_material_progress WHERE materialKey = :materialKey LIMIT 1")
    suspend fun getByKey(materialKey: String): ThemeMaterialProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ThemeMaterialProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ThemeMaterialProgressEntity>)

    @Query("DELETE FROM theme_material_progress")
    suspend fun clearAll()
}
