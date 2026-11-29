package com.example.data.repository

import com.example.data.local.StudyMaterialEntry
import com.example.data.local.StudyMaterialsCatalog
import com.example.data.local.StudyResourceLink
import com.example.data.local.ThemeMaterialProgressDao
import com.example.data.local.ThemeMaterialProgressEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ThemeMaterialProgressRepository(
    private val dao: ThemeMaterialProgressDao
) {
    val readMaterialKeys: Flow<Set<String>> =
        dao.observeReadMaterialKeys().map { it.toSet() }

    val readMaterials: Flow<List<ThemeMaterialProgressEntity>> =
        dao.observeReadMaterials()

    suspend fun toggleMaterialRead(
        entry: StudyMaterialEntry,
        materialIndex: Int,
        link: StudyResourceLink
    ) {
        val key = StudyMaterialsCatalog.materialProgressKey(entry.id, materialIndex)
        val existing = dao.getByKey(key)
        val nextRead = !(existing?.isRead ?: false)
        dao.upsert(
            ThemeMaterialProgressEntity(
                materialKey = key,
                themeId = entry.id,
                materialIndex = materialIndex,
                materialLabel = link.label,
                isRead = nextRead,
                readAt = if (nextRead) System.currentTimeMillis() else 0L
            )
        )
    }

    suspend fun setThemeAllMaterialsRead(
        entry: StudyMaterialEntry,
        isRead: Boolean
    ) {
        val now = if (isRead) System.currentTimeMillis() else 0L
        val links = entry.resolveClickableMaterials()
        val entities = links.mapIndexed { idx, link ->
            ThemeMaterialProgressEntity(
                materialKey = StudyMaterialsCatalog.materialProgressKey(entry.id, idx),
                themeId = entry.id,
                materialIndex = idx,
                materialLabel = link.label,
                isRead = isRead,
                readAt = now
            )
        }
        dao.upsertAll(entities)
    }
}
