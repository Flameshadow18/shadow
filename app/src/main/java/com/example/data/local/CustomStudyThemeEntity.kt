package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import kotlinx.coroutines.flow.Flow
import java.text.Normalizer
import kotlin.math.abs

@Entity(
    tableName = "custom_study_themes",
    indices = [
        Index(value = ["themeCategoryName"]),
        Index(value = ["targetAudience"]),
        Index(value = ["createdAt"])
    ]
)
data class CustomStudyThemeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val themeCategoryName: String,
    val sectionLabel: String,
    val groupLabel: String,
    val materials: String,
    val referencesText: String,
    val studyPlan: String,
    val targetAudience: String = "all",
    val sourceUrl: String = "",
    val extraLinksRaw: String = "",
    val estimatedDurationMinutes: Int = 60,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun resolveCategory(): StudyThemeCategory {
        return StudyThemeCategory.entries.firstOrNull { it.name == themeCategoryName }
            ?: StudyThemeCategory.ETUDE_DE_DIEU
    }

    fun resolveLinks(): List<StudyResourceLink> {
        val parsed = extraLinksRaw.lineSequence()
            .mapNotNull { line ->
                val idx = line.indexOf("|||")
                if (idx <= 0) return@mapNotNull null
                val label = line.substring(0, idx).trim()
                val url = line.substring(idx + 3).trim()
                if (label.isNotBlank() && url.startsWith("http")) {
                    StudyResourceLink(label = label, url = url)
                } else {
                    null
                }
            }
            .toList()
        if (parsed.isNotEmpty()) return parsed
        return buildList {
            if (sourceUrl.startsWith("http")) {
                add(StudyResourceLink(title, sourceUrl))
            }
            add(
                StudyResourceLink(
                    label = txt(
                        "Approfondir sur wol.jw.org",
                        "Dig deeper on wol.jw.org",
                        "Profundizar en wol.jw.org"
                    ),
                    url = JwReferenceBooksCatalog.wolSearchUrl(title)
                )
            )
        }.distinctBy { it.url }
    }

    fun toStudyMaterialEntry(): StudyMaterialEntry {
        val mappedSection = when (targetAudience) {
            "couple" -> StudyCatalogSection.COUPLE
            "couple_with_children", "kids_under_6", "kids_6_11" -> StudyCatalogSection.CHILDREN
            "teens_12_plus" -> StudyCatalogSection.TEENS
            else -> StudyCatalogSection.PERSONAL
        }
        val category = resolveCategory()
        val links = resolveLinks()
        val sourceDomainTag = if (sourceUrl.contains("wol.jw.org", ignoreCase = true)) {
            "wol.jw.org"
        } else {
            "jw.org"
        }
        val lang = LanguagePreferences.currentLanguage
        val durationLabel = if (estimatedDurationMinutes >= 60) {
            val h = estimatedDurationMinutes / 60
            val m = estimatedDurationMinutes % 60
            String.format(lang.locale, "≥ %dh%02d", h, m)
        } else {
            "≥ 1h00"
        }
        return StudyMaterialEntry(
            id = id,
            section = mappedSection,
            groupLabel = groupLabel.ifBlank { txt("Ajouté par l'agent", "Added by Agent", "Añadido por el agente", lang) },
            bookTags = listOf(sourceDomainTag, durationLabel),
            title = title,
            materials = materials.ifBlank { referencesText },
            studyPlan = studyPlan,
            targetAudience = targetAudience.ifBlank { "all" },
            sourceUrl = sourceUrl.ifBlank { links.firstOrNull()?.url.orEmpty() },
            extraLinks = links,
            explicitCategory = category,
            isUserAdded = true
        )
    }

    fun toStudyThemeIdea(): StudyThemeIdea {
        return StudyThemeIdea(
            title = title,
            references = referencesText.ifBlank { materials },
            category = resolveCategory().labelFr,
            materials = materials,
            studyPlan = studyPlan,
            bookSource = sectionLabel.ifBlank { "Agent jw.org & WOL" },
            targetAudience = targetAudience.ifBlank { "all" },
            sourceUrl = sourceUrl,
            extraLinks = resolveLinks(),
            estimatedDurationMinutes = estimatedDurationMinutes.coerceAtLeast(60)
        )
    }

    companion object {
        private fun normalize(raw: String): String {
            val nfd = Normalizer.normalize(raw, Normalizer.Form.NFD)
            return buildString(nfd.length) {
                for (ch in nfd) {
                    if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                        append(ch.lowercaseChar())
                    }
                }
            }.trim()
        }

        fun deterministicId(title: String, sourceUrl: String): String {
            val key = "${normalize(title)}|${sourceUrl.trim().lowercase()}"
            return "agent_theme_${abs(key.hashCode())}"
        }

        fun serializeLinks(links: List<StudyResourceLink>): String {
            return links.filter { it.label.isNotBlank() && it.url.startsWith("http") }
                .distinctBy { it.url }
                .joinToString("\n") { "${it.label.replace("|||", "-")}|||${it.url}" }
        }

        fun inferCategory(idea: StudyThemeIdea): StudyThemeCategory {
            val haystack = normalize("${idea.title} ${idea.category} ${idea.materials} ${idea.references}")
            return when {
                listOf("prophet", "isaie", "daniel", "royaume", "promesse", "revelation", "apocalypse")
                    .any { haystack.contains(it) } -> StudyThemeCategory.PROPHETIES
                listOf("famille", "couple", "mariage", "enfant", "ado", "parent", "foyer", "culte familial")
                    .any { haystack.contains(it) } -> StudyThemeCategory.VIE_DE_FAMILLE
                listOf("perspicace", "index", "religion", "creation", "archeologie", "verite", "wol.jw.org")
                    .any { haystack.contains(it) && !haystack.contains("jehovah") } -> StudyThemeCategory.RECHERCHE_DE_VERITE
                listOf("epreuve", "courage", "crainte", "peur", "decouragement", "persecution", "deuil", "doute", "pardon", "patience", "inquietude", "conduite")
                    .any { haystack.contains(it) } -> StudyThemeCategory.VIE_CHRETIENNE_ET_EPREUVES
                else -> StudyThemeCategory.ETUDE_DE_DIEU
            }
        }

        fun fromStudyThemeIdea(
            idea: StudyThemeIdea,
            category: StudyThemeCategory = inferCategory(idea),
            targetAudience: String = idea.targetAudience.ifBlank { "all" },
            nowMillis: Long = System.currentTimeMillis()
        ): CustomStudyThemeEntity {
            val cleanTitle = idea.title.trim()
            val links = idea.extraLinks.ifEmpty {
                buildList {
                    if (idea.sourceUrl.startsWith("http")) {
                        add(StudyResourceLink(cleanTitle, idea.sourceUrl))
                    }
                    add(
                        StudyResourceLink(
                            "Approfondir sur wol.jw.org",
                            JwReferenceBooksCatalog.wolSearchUrl(cleanTitle)
                        )
                    )
                }
            }
            return CustomStudyThemeEntity(
                id = deterministicId(cleanTitle, idea.sourceUrl),
                title = cleanTitle,
                themeCategoryName = category.name,
                sectionLabel = idea.bookSource.ifBlank { "Agent jw.org & WOL" },
                groupLabel = "Ajouté · Agent jw.org",
                materials = idea.materials.ifBlank { idea.references },
                referencesText = idea.references,
                studyPlan = idea.studyPlan,
                targetAudience = targetAudience.ifBlank { "all" },
                sourceUrl = idea.sourceUrl.ifBlank { links.firstOrNull()?.url.orEmpty() },
                extraLinksRaw = serializeLinks(links),
                estimatedDurationMinutes = idea.estimatedDurationMinutes.coerceAtLeast(60),
                createdAt = nowMillis
            )
        }
    }
}

@Dao
interface CustomStudyThemeDao {
    @Query("SELECT * FROM custom_study_themes ORDER BY createdAt DESC")
    fun observeAllCustomThemes(): Flow<List<CustomStudyThemeEntity>>

    @Query("SELECT * FROM custom_study_themes ORDER BY createdAt DESC")
    suspend fun getAllCustomThemesOnce(): List<CustomStudyThemeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomTheme(theme: CustomStudyThemeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(themes: List<CustomStudyThemeEntity>)

    @Query("DELETE FROM custom_study_themes")
    suspend fun clearAll()

    @Query("DELETE FROM custom_study_themes WHERE id = :id")
    suspend fun deleteCustomTheme(id: String)
}
