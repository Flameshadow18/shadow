package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "theme_material_notes",
    indices = [Index(value = ["themeId"])]
)
data class ThemeMaterialNoteEntity(
    @PrimaryKey val materialKey: String,
    val themeId: String,
    val themeTitle: String,
    val materialIndex: Int,
    val materialLabel: String,
    val noteContent: String,
    val updatedAt: Long = System.currentTimeMillis()
)
