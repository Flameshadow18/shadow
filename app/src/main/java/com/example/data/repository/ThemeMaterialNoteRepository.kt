package com.example.data.repository

import com.example.data.local.StudyMaterialEntry
import com.example.data.local.StudyMaterialsCatalog
import com.example.data.local.StudyResourceLink
import com.example.data.local.ThemeMaterialNoteDao
import com.example.data.local.ThemeMaterialNoteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ThemeMaterialNoteRepository(
    private val dao: ThemeMaterialNoteDao
) {
    val notesByMaterialKey: Flow<Map<String, ThemeMaterialNoteEntity>> =
        dao.observeAllNotes().map { notes -> notes.associateBy { it.materialKey } }

    suspend fun saveNote(
        entry: StudyMaterialEntry,
        materialIndex: Int,
        link: StudyResourceLink,
        rawContent: String
    ) {
        val key = StudyMaterialsCatalog.materialProgressKey(entry.id, materialIndex)
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) {
            dao.deleteByKey(key)
        } else {
            dao.upsert(
                ThemeMaterialNoteEntity(
                    materialKey = key,
                    themeId = entry.id,
                    themeTitle = entry.title,
                    materialIndex = materialIndex,
                    materialLabel = link.label,
                    noteContent = trimmed,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteNote(materialKey: String) {
        dao.deleteByKey(materialKey)
    }
}
