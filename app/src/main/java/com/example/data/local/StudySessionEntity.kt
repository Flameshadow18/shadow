package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "study_sessions",
    indices = [
        Index(value = ["profileType", "monthIndex"]),
        Index(value = ["mondayDateIso"]),
        Index(value = ["isCompleted"])
    ]
)
data class StudySessionEntity(
    @PrimaryKey val id: String, // ex: "family_0_1" ou "personal_0_1"
    val profileType: String, // "family" | "personal"
    val monthIndex: Int, // 0 = Novembre 2026
    val year: Int,
    val month: Int, // 0..11 (Calendar.NOVEMBER = 10)
    val monthName: String,
    val week: Int, // 1..4
    val mondayDateIso: String, // yyyy-MM-dd
    val mondayDateShortFr: String, // ex: "2 nov."
    val objective: String,
    val theme: String,
    val references: String,
    val chosenArticle: String = "",
    val notes: String = "",
    val isCompleted: Boolean = false,
    val isCustomTheme: Boolean = false,
    val jwOrgSuggestedTitle: String? = null,
    val jwOrgSuggestedUrl: String? = null,
    val jwOrgSyncedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "jw_articles_cache",
    indices = [
        Index(value = ["fetchedAt"]),
        Index(value = ["category"])
    ]
)
data class JwArticleCacheEntity(
    @PrimaryKey val url: String,
    val title: String,
    val category: String,
    val summary: String,
    val publishedDate: String,
    val profileHint: String, // "family" | "personal" | "both"
    val fetchedAt: Long
)
