package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "theme_material_progress",
    indices = [Index(value = ["themeId"])]
)
data class ThemeMaterialProgressEntity(
    @PrimaryKey val materialKey: String,
    val themeId: String,
    val materialIndex: Int,
    val materialLabel: String,
    val isRead: Boolean,
    val readAt: Long
)
