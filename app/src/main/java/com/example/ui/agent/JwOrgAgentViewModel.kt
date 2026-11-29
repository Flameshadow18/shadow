package com.example.ui.agent

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CustomStudyThemeEntity
import com.example.data.local.JwArticleCacheEntity
import com.example.data.local.StudyThemeCategory
import com.example.data.local.StudyThemeIdea
import com.example.data.remote.JwAgentStudyMode
import com.example.data.remote.JwOrgAgentSearchService
import com.example.data.remote.JwOrgSearchReport
import com.example.data.remote.JwOrgVerifiedSource
import com.example.data.repository.StudyProgramRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FinishReason
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.Locale
import java.util.UUID

private const val TAG = "JwOrgAgentViewModel"

data class JwAgentChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val mode: JwAgentStudyMode = JwAgentStudyMode.BOTH,
    val queriesExecuted: List<String> = emptyList(),
    val verifiedSources: List<JwOrgVerifiedSource> = emptyList(),
    val usedLiveJwOrg: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class JwOrgAgentUiState(
    val messages: List<JwAgentChatMessage> = emptyList(),
    val selectedMode: JwAgentStudyMode = JwAgentStudyMode.BOTH,
    val familySummaryLabel: String = "Couple seul",
    val childrenAges: List<Int> = emptyList(),
    val isSearchingJwOrg: Boolean = false,
    val isGenerating: Boolean = false,
    val lastError: String? = null,
    val lastPromptForRetry: String? = null,
    val isOnline: Boolean = true,
    val savedCustomThemes: List<CustomStudyThemeEntity> = emptyList()
)

class JwOrgAgentViewModel(
    private val studyRepository: StudyProgramRepository,
    private val searchService: JwOrgAgentSearchService = JwOrgAgentSearchService()
) : ViewModel() {

    private val agentSystemInstruction: Content by lazy {
        content {
            text(
                """
                Tu es l'assistant biblique de « Culte & Étude », basé STRICTEMENT sur jw.org et https://wol.jw.org/fr/wol/h/r30/lp-f (wol.jw.org).
                RÈGLES ABSOLUES :
                - Appuie-toi uniquement sur les sources jw.org et wol.jw.org vérifiées fournies dans le contexte (ou les tours précédents). Ne cite aucun autre site.
                - N'invente jamais d'URL, de titre, de revue ni de verset absent des sources fournies.
                - IMPÉRATIF DE DURÉE : CHAQUE thème d'étude proposé (trouvé sur jw.org ou sur wol.jw.org/fr/wol/h/r30/lp-f) DOIT permettre de faire AU MOINS 1 HEURE d'étude (60 minutes minimum, ex. 1 h 00, 1 h 15 ou 1 h 30), jamais moins de 60 minutes.
                - Structure chaque thème en étapes minutées totalisant au moins 60 minutes (lecture biblique approfondie, étude de la ressource jw.org/wol.jw.org, recherches croisées sur https://wol.jw.org/fr/wol/h/r30/lp-f dans Étude perspicace / Index, discussion ou atelier pratique, synthèse et prière).
                - Paraphrase brièvement en français clair et chaleureux.
                - Si aucune source jw.org / wol.jw.org ne correspond, dis-le honnêtement sans inventer et propose 2 à 3 mots-clés `site:jw.org` et `site:wol.jw.org`.

                FORMAT CONCIS (utilise `### N. Titre exact` pour chaque thème ; 1 ligne courte par élément sans répéter l'URL dans chaque étape) :
                - Culte en famille : 3 thèmes (2 si mode « Culte & Étude »), chacun avec : Lien jw.org/wol.jw.org vérifié, Rubrique, Durée (minimum 1 h 00 / 60 min), Plan minuté (5 étapes concises ≥ 60 min incluant recherche sur wol.jw.org), Activité en famille, Tranche d'âge.
                - Étude individuelle : 3 thèmes (2 si mode « Culte & Étude »), chacun avec : Lien jw.org/wol.jw.org vérifié, Durée (minimum 1 h 00 / 60 min), Objectif, Versets vérifiés, Plan minuté (5 étapes concises ≥ 60 min avec Étude perspicace / Index WOL), 3 questions de réflexion.
                - Question de suivi : réponds directement et de manière concise d'après les sources jw.org et wol.jw.org vérifiées.
                """.trimIndent()
            )
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = agentSystemInstruction,
            requestOptions = RequestOptions(timeoutInMillis = 45_000L)
        )
    }

    private val fastFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = agentSystemInstruction,
            requestOptions = RequestOptions(timeoutInMillis = 35_000L)
        )
    }

    private val _uiState = MutableStateFlow(JwOrgAgentUiState())
    val uiState: StateFlow<JwOrgAgentUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            studyRepository.getCustomStudyThemes().collect { saved ->
                _uiState.update { it.copy(savedCustomThemes = saved) }
            }
        }
    }

    fun setMode(mode: JwAgentStudyMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun addThemeToExistingLibrary(
        idea: StudyThemeIdea,
        category: StudyThemeCategory = CustomStudyThemeEntity.inferCategory(idea),
        targetAudience: String = idea.targetAudience,
        onSaved: (CustomStudyThemeEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            val saved = studyRepository.saveCustomStudyTheme(
                idea = idea,
                category = category,
                targetAudience = targetAudience
            )
            if (saved != null) {
                onSaved(saved)
            }
        }
    }

    fun updateFamilyContext(summaryLabel: String, childrenAges: List<Int>) {
        _uiState.update {
            it.copy(
                familySummaryLabel = summaryLabel.ifBlank { "Couple seul" },
                childrenAges = childrenAges
            )
        }
    }

    fun setNetworkOnline(online: Boolean) {
        _uiState.update { it.copy(isOnline = online) }
    }

    internal fun seedMessagesForTesting(messages: List<JwAgentChatMessage>) {
        _uiState.update { it.copy(messages = messages) }
    }

    fun resetConversation() {
        _uiState.update {
            it.copy(
                messages = emptyList(),
                isSearchingJwOrg = false,
                isGenerating = false,
                lastError = null,
                lastPromptForRetry = null
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(lastError = null) }
    }

    fun retryLastMessage() {
        val lastPrompt = _uiState.value.lastPromptForRetry ?: return
        sendMessage(lastPrompt, appendUserMessage = false)
    }

    fun sendMessage(rawPrompt: String, appendUserMessage: Boolean = true) {
        val trimmed = rawPrompt.trim()
        if (trimmed.isEmpty() || _uiState.value.isSearchingJwOrg || _uiState.value.isGenerating) return

        val effectiveMode = inferEffectiveMode(trimmed, _uiState.value.selectedMode)
        val userMsgId = UUID.randomUUID().toString()
        val assistantMsgId = UUID.randomUUID().toString()
        val priorMessagesSnapshot = _uiState.value.messages
        val historyForTurn = buildConversationHistory(
            messages = priorMessagesSnapshot,
            currentPrompt = trimmed,
            excludeTrailingUserMatch = !appendUserMessage
        )

        _uiState.update { state ->
            val updatedMessages = if (appendUserMessage) {
                state.messages + JwAgentChatMessage(
                    id = userMsgId,
                    isUser = true,
                    text = trimmed,
                    mode = effectiveMode
                )
            } else {
                state.messages.filterNot { it.isError }
            }
            state.copy(
                messages = updatedMessages + JwAgentChatMessage(
                    id = assistantMsgId,
                    isUser = false,
                    text = "",
                    isStreaming = true,
                    mode = effectiveMode
                ),
                selectedMode = effectiveMode,
                isSearchingJwOrg = true,
                isGenerating = true,
                lastError = null,
                lastPromptForRetry = trimmed
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            var searchReport: JwOrgSearchReport? = null
            try {
                // 1. Strict jw.org-only search & page inspection (Room cache + live jw.org + catalog)
                val cachedArticles: List<JwArticleCacheEntity> = runCatching {
                    studyRepository.getCachedJwArticles().first()
                }.getOrDefault(emptyList())

                val report = searchService.searchJwOrgOnly(
                    userQuery = trimmed,
                    mode = effectiveMode,
                    familySummary = _uiState.value.familySummaryLabel,
                    childrenAges = _uiState.value.childrenAges,
                    cachedArticles = cachedArticles,
                    isOnline = _uiState.value.isOnline
                )
                searchReport = report

                _uiState.update { state ->
                    state.copy(
                        isSearchingJwOrg = false,
                        messages = state.messages.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(
                                    queriesExecuted = report.queriesExecuted,
                                    verifiedSources = report.sources,
                                    usedLiveJwOrg = report.liveFetchSucceeded
                                )
                            } else msg
                        }
                    )
                }

                // 2. Build strictly grounded prompt for Firebase AI Logic
                val groundedPrompt = buildGroundedPrompt(
                    userPrompt = trimmed,
                    mode = effectiveMode,
                    familySummary = _uiState.value.familySummaryLabel,
                    childrenAges = _uiState.value.childrenAges,
                    report = report,
                    isOnline = _uiState.value.isOnline
                )

                val accumulated = StringBuilder()
                var primaryFailure: Throwable? = null

                try {
                    val chat = primaryModel.startChat(history = historyForTurn)
                    withTimeout(45_000L) {
                        chat.sendMessageStream(groundedPrompt).collect { chunk ->
                            val chunkText = chunk.text.orEmpty()
                            if (chunkText.isNotEmpty()) {
                                accumulated.append(chunkText)
                                val sanitizedPartial = sanitizeOnlyJwOrgUrls(accumulated.toString())
                                _uiState.update { state ->
                                    state.copy(
                                        messages = state.messages.map { msg ->
                                            if (msg.id == assistantMsgId) {
                                                msg.copy(text = sanitizedPartial, isStreaming = true)
                                            } else msg
                                        }
                                    )
                                }
                            }
                        }
                    }
                } catch (e: ResponseStoppedException) {
                    val recovered = extractRecoverableMaxTokensText(e, accumulated.toString())
                    if (recovered != null && recovered.length >= 80) {
                        accumulated.clear()
                        accumulated.append(recovered)
                        primaryFailure = null
                        Log.w(TAG, "Primary stream hit MAX_TOKENS; recovered ${recovered.length} chars", e)
                    } else {
                        primaryFailure = e
                    }
                } catch (e: TimeoutCancellationException) {
                    primaryFailure = e
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    primaryFailure = e
                }

                // If primary stream stalled or failed without substantial output, fall back once to unary Gemini 3.5 Flash-Lite
                if (primaryFailure != null && accumulated.length < 120) {
                    Log.w(
                        TAG,
                        "Primary gemini-3.8-flash stream stalled/failed (${primaryFailure.javaClass.simpleName}); falling back to unary gemini-3.5-flash-lite",
                        primaryFailure
                    )
                    accumulated.clear()
                    val fallbackChat = fastFallbackModel.startChat(history = historyForTurn)
                    try {
                        val response = withTimeout(35_000L) {
                            fallbackChat.sendMessage(groundedPrompt)
                        }
                        val fallbackText = response.text.orEmpty()
                        if (fallbackText.isNotBlank()) {
                            accumulated.append(fallbackText)
                        }
                    } catch (e: ResponseStoppedException) {
                        val recovered = extractRecoverableMaxTokensText(e)
                        if (recovered != null) {
                            accumulated.append(recovered)
                            Log.w(TAG, "Fallback unary hit MAX_TOKENS; recovered ${recovered.length} chars", e)
                        } else {
                            throw e
                        }
                    }
                } else if (primaryFailure != null) {
                    Log.w(TAG, "Primary stream ended early after receiving partial content (${accumulated.length} chars)", primaryFailure)
                }

                val sanitizedRaw = sanitizeOnlyJwOrgUrls(accumulated.toString()).trim()
                if (sanitizedRaw.isBlank()) {
                    throw IllegalStateException("Le modèle Gemini n'a renvoyé aucune réponse exploitable.")
                }
                val finalText = enforceMinimumOneHourInMarkdown(
                    markdown = sanitizedRaw,
                    sources = report.sources,
                    mode = effectiveMode
                )

                _uiState.update { state ->
                    state.copy(
                        isSearchingJwOrg = false,
                        isGenerating = false,
                        lastPromptForRetry = null,
                        messages = state.messages.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(
                                    text = finalText,
                                    isStreaming = false,
                                    isError = false,
                                    queriesExecuted = report.queriesExecuted,
                                    verifiedSources = report.sources,
                                    usedLiveJwOrg = report.liveFetchSucceeded
                                )
                            } else msg
                        }
                    )
                }
            } catch (e: ResponseStoppedException) {
                val recovered = extractRecoverableMaxTokensText(e)
                val readyReport = searchReport
                if (recovered != null && readyReport != null) {
                    Log.w(TAG, "Recovered partial Gemini output after MAX_TOKENS (${recovered.length} chars)", e)
                    val finalText = enforceMinimumOneHourInMarkdown(
                        markdown = sanitizeOnlyJwOrgUrls(recovered).trim(),
                        sources = readyReport.sources,
                        mode = effectiveMode
                    )
                    _uiState.update { state ->
                        state.copy(
                            isSearchingJwOrg = false,
                            isGenerating = false,
                            lastPromptForRetry = null,
                            messages = state.messages.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(
                                        text = finalText,
                                        isStreaming = false,
                                        isError = false,
                                        queriesExecuted = readyReport.queriesExecuted,
                                        verifiedSources = readyReport.sources,
                                        usedLiveJwOrg = readyReport.liveFetchSucceeded
                                    )
                                } else msg
                            }
                        )
                    }
                } else {
                    Log.e(TAG, "Firebase AI generation stopped", e)
                    val reason = e.response.candidates.firstOrNull()?.finishReason
                    val errMsg = if (reason == FinishReason.MAX_TOKENS) {
                        "La réponse a atteint la limite de longueur. Essayez une question plus ciblée."
                    } else {
                        "La génération a été interrompue (${reason?.name ?: "sécurité"}). Reformulez votre demande."
                    }
                    markAssistantError(assistantMsgId, errMsg, searchReport)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Firebase AI generation timed out", e)
                val errMsg = "La génération a expiré (réseau lent ou service momentanément saturé). Appuyez sur Réessayer."
                markAssistantError(assistantMsgId, errMsg, searchReport)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI / jw.org agent failed", e)
                val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Erreur lors de l'appel à Gemini via Firebase AI Logic."
                markAssistantError(assistantMsgId, detail, searchReport)
            }
        }
    }

    private fun buildConversationHistory(
        messages: List<JwAgentChatMessage>,
        currentPrompt: String,
        excludeTrailingUserMatch: Boolean
    ): List<Content> {
        val valid = messages.filter { !it.isError && !it.isStreaming && it.text.isNotBlank() }
        val trimmedList = if (excludeTrailingUserMatch && valid.lastOrNull()?.isUser == true && valid.lastOrNull()?.text == currentPrompt) {
            valid.dropLast(1)
        } else {
            valid
        }
        val recent = trimmedList.takeLast(4).dropWhile { !it.isUser }
        val normalized = mutableListOf<JwAgentChatMessage>()
        for (msg in recent) {
            val expectedUser = normalized.isEmpty() || !normalized.last().isUser
            if (msg.isUser == expectedUser) {
                normalized += msg
            }
        }
        if (normalized.lastOrNull()?.isUser == true) {
            normalized.removeAt(normalized.lastIndex)
        }
        return normalized.map { msg ->
            content(role = if (msg.isUser) "user" else "model") {
                text(msg.text.take(500))
            }
        }
    }

    private fun markAssistantError(
        assistantMsgId: String,
        errorMessage: String,
        report: JwOrgSearchReport?
    ) {
        _uiState.update { state ->
            state.copy(
                isSearchingJwOrg = false,
                isGenerating = false,
                lastError = errorMessage,
                messages = state.messages.map { msg ->
                    if (msg.id == assistantMsgId) {
                        msg.copy(
                            text = errorMessage,
                            isStreaming = false,
                            isError = true,
                            queriesExecuted = report?.queriesExecuted ?: msg.queriesExecuted,
                            verifiedSources = report?.sources ?: msg.verifiedSources,
                            usedLiveJwOrg = report?.liveFetchSucceeded ?: msg.usedLiveJwOrg
                        )
                    } else msg
                }
            )
        }
    }

    private fun inferEffectiveMode(prompt: String, current: JwAgentStudyMode): JwAgentStudyMode {
        val lower = JwOrgAgentSearchService.normalizeText(prompt)
        val mentionsFamily = lower.contains("culte") || lower.contains("famille") ||
            lower.contains("enfant") || lower.contains("ado") || lower.contains("couple")
        val mentionsPersonal = lower.contains("individuel") || lower.contains("personnelle") ||
            lower.contains("personnel")
        return when {
            mentionsFamily && mentionsPersonal -> JwAgentStudyMode.BOTH
            mentionsFamily -> JwAgentStudyMode.FAMILY_WORSHIP
            mentionsPersonal -> JwAgentStudyMode.PERSONAL_STUDY
            else -> current
        }
    }

    private fun buildGroundedPrompt(
        userPrompt: String,
        mode: JwAgentStudyMode,
        familySummary: String,
        childrenAges: List<Int>,
        report: JwOrgSearchReport,
        isOnline: Boolean
    ): String {
        val agesInfo = if (childrenAges.isNotEmpty()) {
            childrenAges.joinToString(", ") { "$it ans" }
        } else {
            "Aucun enfant"
        }

        val selectedSources = report.sources.take(5)
        val sourcesBlock = if (selectedSources.isEmpty()) {
            """
            AUCUNE SOURCE CORRESPONDANTE TROUVÉE SUR JW.ORG OU WOL.JW.ORG POUR CETTE REQUÊTE.
            N'invente aucun thème, titre, URL ni texte biblique : indique les requêtes `site:jw.org` et `site:wol.jw.org/fr/wol/h/r30/lp-f` tentées et propose 2 à 3 mots-clés alternatifs.
            """.trimIndent()
        } else {
            selectedSources.mapIndexed { idx, src ->
                val versesStr = if (src.citedVerses.isNotEmpty()) src.citedVerses.joinToString(", ") else "Aucun verset extrait"
                val isWol = JwOrgAgentSearchService.isWolJwOrgUrl(src.url)
                val origin = when {
                    isWol && src.isLiveVerified -> "wol.jw.org en ligne"
                    isWol -> "wol.jw.org bibliothèque"
                    src.isLiveVerified -> "jw.org en ligne"
                    else -> "bibliothèque jw.org"
                }
                val durationMin = src.estimatedDurationMinutes.coerceAtLeast(MINIMUM_STUDY_DURATION_MINUTES)
                """
                [${idx + 1}] ${src.title}
                URL : ${src.url}
                Rubrique : ${src.sectionLabel} ($origin)
                Durée d'étude minimale prévue : ${formatDurationLabelFr(durationMin)}
                Résumé : ${src.snippet.take(220)}
                Plan : ${src.studyPlanHint.take(180).ifBlank { "Programme structuré ≥ 60 min avec recherches croisées sur https://wol.jw.org/fr/wol/h/r30/lp-f" }}
                Versets : $versesStr
                """.trimIndent()
            }.joinToString("\n\n")
        }

        val countInstruction = if (mode == JwAgentStudyMode.BOTH) {
            "Propose 2 thèmes Culte en famille + 2 thèmes Étude individuelle"
        } else {
            "Propose 3 thèmes"
        }

        return """
            DEMANDE : "$userPrompt"
            MODE : ${mode.labelFr} | FOYER : $familySummary ($agesInfo) | CONNEXION : ${if (isOnline) "En ligne" else "Hors-ligne"}
            REQUÊTES : ${report.queriesExecuted.joinToString(" | ")}

            SOURCES VÉRIFIÉES JW.ORG & WOL.JW.ORG :
            $sourcesBlock

            CONSIGNE : $countInstruction, uniquement d'après les sources jw.org et wol.jw.org ci-dessus, en restant clair et structuré (`### 1. Titre`). CHAQUE thème doit obligatoirement permettre AU MOINS 1 HEURE (60 minutes minimum) d'étude avec un découpage minuté des étapes.
        """.trimIndent()
    }

    companion object {
        const val MINIMUM_STUDY_DURATION_MINUTES = 60
        const val WOL_FR_HOME_URL = JwOrgAgentSearchService.WOL_FR_HOME_URL

        private val ANY_URL_REGEX = Regex("""https?://[^\s)\]>]+""", RegexOption.IGNORE_CASE)
        private val HOUR_MIN_REGEX = Regex("""(\d+)\s*h(?:eures?)?(?:\s*(\d{1,2}))?""", RegexOption.IGNORE_CASE)
        private val MINUTES_ONLY_REGEX = Regex("""(\d{1,3})\s*(?:min(?:utes?)?|mn)\b""", RegexOption.IGNORE_CASE)
        private val DURATION_LINE_REGEX = Regex(
            """^([\-•*]?\s*(?:\*\*)?Durée(?:\s*d['’]étude)?(?:\s*\*\*)?\s*:\s*)(.+)$""",
            RegexOption.IGNORE_CASE
        )

        fun sanitizeOnlyJwOrgUrls(text: String): String {
            return ANY_URL_REGEX.replace(text) { match ->
                val url = match.value
                if (JwOrgAgentSearchService.isStrictlyJwOrgUrl(url)) url else "[lien externe retiré — jw.org uniquement]"
            }
        }

        fun isThemeSavedInLibrary(
            idea: StudyThemeIdea,
            savedThemes: List<CustomStudyThemeEntity>
        ): Boolean {
            val normTitle = JwOrgAgentSearchService.normalizeText(idea.title)
            if (normTitle.isBlank()) return false
            return savedThemes.any { saved ->
                JwOrgAgentSearchService.normalizeText(saved.title) == normTitle ||
                    (idea.sourceUrl.isNotBlank() && saved.sourceUrl.equals(idea.sourceUrl, ignoreCase = true))
            }
        }

        internal fun extractRecoverableMaxTokensText(
            exception: ResponseStoppedException,
            streamedSoFar: String = ""
        ): String? {
            val finishReasons = exception.response.candidates.map { it.finishReason }
            val responseText = runCatching { exception.response.text.orEmpty() }.getOrDefault("")
            return extractRecoverableMaxTokensText(
                finishReasons = finishReasons,
                responseText = responseText,
                exceptionMessage = exception.message,
                streamedSoFar = streamedSoFar
            )
        }

        internal fun extractRecoverableMaxTokensText(
            finishReasons: List<FinishReason?>,
            responseText: String,
            exceptionMessage: String?,
            streamedSoFar: String = ""
        ): String? {
            val hasBlockingReason = finishReasons.any { reason ->
                reason == FinishReason.SAFETY ||
                    reason == FinishReason.PROHIBITED_CONTENT ||
                    reason == FinishReason.BLOCKLIST ||
                    reason == FinishReason.SPII ||
                    reason == FinishReason.RECITATION
            }
            val hasMaxTokensReason = finishReasons.any { it == FinishReason.MAX_TOKENS } ||
                (finishReasons.isEmpty() && exceptionMessage?.contains("MAX_TOKENS", ignoreCase = true) == true)
            if (hasBlockingReason || !hasMaxTokensReason) return null

            val bestRaw = if (streamedSoFar.trim().length >= responseText.trim().length) {
                streamedSoFar
            } else {
                responseText
            }.trim()
            if (bestRaw.length < 40) return null
            return cleanTruncatedTail(bestRaw)
        }

        private fun cleanTruncatedTail(rawText: String): String {
            val lines = rawText.lines().toMutableList()
            while (lines.isNotEmpty() && lines.last().isBlank()) {
                lines.removeAt(lines.lastIndex)
            }
            if (lines.size > 1) {
                val last = lines.last().trim()
                val isEmptyHeading = HEADING_THEME_REGEX.matchEntire(last) != null
                val hasBrokenTrailingUrl = Regex("""https?://\S*$""").find(last)?.value?.let { trailingUrl ->
                    !JwOrgAgentSearchService.isStrictlyJwOrgUrl(trailingUrl) || trailingUrl.length < 18
                } == true
                if (isEmptyHeading || hasBrokenTrailingUrl) {
                    lines.removeAt(lines.lastIndex)
                }
            }
            return lines.joinToString("\n").trim()
        }

        fun parseDurationMinutes(text: String): Int? {
            if (text.isBlank()) return null
            val durationFromHours = HOUR_MIN_REGEX.findAll(text)
                .mapNotNull { m ->
                    val hours = m.groupValues[1].toIntOrNull() ?: return@mapNotNull null
                    val mins = m.groupValues[2].toIntOrNull() ?: 0
                    (hours * 60) + mins
                }
                .maxOrNull()

            // Look for explicit declared total line first (e.g. "Durée : 75 min" or "Total : 60 min")
            val explicitTotalLine = text.lineSequence().firstOrNull { line ->
                line.contains("Durée", ignoreCase = true) || line.contains("Total", ignoreCase = true)
            }
            val explicitFromLine = explicitTotalLine?.let { line ->
                val hMin = HOUR_MIN_REGEX.find(line)?.let { m ->
                    val h = m.groupValues[1].toIntOrNull() ?: 0
                    val mins = m.groupValues[2].toIntOrNull() ?: 0
                    h * 60 + mins
                }
                hMin ?: MINUTES_ONLY_REGEX.find(line)?.groupValues?.getOrNull(1)?.toIntOrNull()
            }

            if (explicitFromLine != null) {
                return maxOf(explicitFromLine, durationFromHours ?: 0)
            }
            if (durationFromHours != null && durationFromHours >= MINIMUM_STUDY_DURATION_MINUTES) {
                return durationFromHours
            }

            // Sum step durations (e.g. "5 min", "15 min", "15 min", "15 min", "10 min" -> 60)
            val allMinuteTokens = MINUTES_ONLY_REGEX.findAll(text)
                .mapNotNull { it.groupValues[1].toIntOrNull() }
                .filter { it in 1..240 }
                .toList()

            return when {
                allMinuteTokens.size >= 2 -> allMinuteTokens.sum()
                allMinuteTokens.size == 1 -> maxOf(allMinuteTokens.first(), durationFromHours ?: 0)
                else -> durationFromHours
            }
        }

        fun ensureAtLeastOneHourMinutes(parsedMinutes: Int?): Int {
            return (parsedMinutes ?: MINIMUM_STUDY_DURATION_MINUTES).coerceAtLeast(MINIMUM_STUDY_DURATION_MINUTES)
        }

        fun formatDurationLabelFr(minutes: Int): String {
            val safeMinutes = ensureAtLeastOneHourMinutes(minutes)
            val hours = safeMinutes / 60
            val rem = safeMinutes % 60
            return String.format(Locale.FRENCH, "%d h %02d (%d min)", hours, rem, safeMinutes)
        }

        fun buildMinimumOneHourStudyPlan(
            title: String,
            primaryUrl: String,
            references: String,
            existingPlan: String = "",
            mode: JwAgentStudyMode = JwAgentStudyMode.BOTH
        ): Pair<String, Int> {
            val cleanExisting = existingPlan.trim()
            val parsedDuration = parseDurationMinutes(cleanExisting)
            val hasMultiStepPlan = cleanExisting.contains("①") ||
                cleanExisting.contains("Étape", ignoreCase = true) ||
                MINUTES_ONLY_REGEX.findAll(cleanExisting).count() >= 3

            val wolSearch = com.example.data.local.JwReferenceBooksCatalog.wolSearchUrl(title)
            val wolDisplayLink = if (JwOrgAgentSearchService.isWolJwOrgUrl(primaryUrl)) primaryUrl else WOL_FR_HOME_URL
            val isFamily = mode == JwAgentStudyMode.FAMILY_WORSHIP || mode == JwAgentStudyMode.BOTH

            if (cleanExisting.isNotBlank() && parsedDuration != null && parsedDuration >= MINIMUM_STUDY_DURATION_MINUTES && hasMultiStepPlan) {
                val safeDuration = ensureAtLeastOneHourMinutes(parsedDuration)
                val enrichedExisting = if (!cleanExisting.contains("wol.jw.org", ignoreCase = true)) {
                    "$cleanExisting\n• Recherche complémentaire WOL : $wolDisplayLink"
                } else {
                    cleanExisting
                }
                return enrichedExisting to safeDuration
            }

            val safeRefs = references.ifBlank { "passages bibliques cités dans la ressource" }
            val sourceLabel = if (JwOrgAgentSearchService.isWolJwOrgUrl(primaryUrl)) "wol.jw.org" else "jw.org"
            val activityStep = if (isFamily) {
                "Discussion guidée en famille, mise en situation concrète et recherche complémentaire dans Étude perspicace / Index sur $WOL_FR_HOME_URL (recherche rapide : $wolSearch)"
            } else {
                "Approfondissement personnel dans Étude perspicace et Index des publications sur $WOL_FR_HOME_URL (recherche directe : $wolSearch) avec prise de notes"
            }

            val fullPlan = buildString {
                if (cleanExisting.isNotBlank()) {
                    appendLine(cleanExisting)
                    appendLine()
                }
                appendLine("Programme complet d'au moins 1 heure (${formatDurationLabelFr(MINIMUM_STUDY_DURATION_MINUTES)}) :")
                appendLine("① Préparation & prière (5 min) — Présenter le thème « $title » et définir l'objectif spirituel de la séance.")
                appendLine("② Lecture biblique commentée (15 min) — Lire et analyser dans leur contexte : $safeRefs.")
                appendLine("③ Étude de la ressource $sourceLabel (15 min) — Examiner l'article principal${if (primaryUrl.isNotBlank()) " ($primaryUrl)" else ""} et relever 3 idées clés.")
                appendLine("④ Recherche & échanges sur wol.jw.org (15 min) — $activityStep.")
                append("⑤ Mise en pratique & synthèse (10 min) — Choisir 1 application concrète pour la semaine et conclure par la prière (Total : 1 h 00).")
            }.trim()

            return fullPlan to MINIMUM_STUDY_DURATION_MINUTES
        }

        fun enforceMinimumOneHourInMarkdown(
            markdown: String,
            sources: List<JwOrgVerifiedSource>,
            mode: JwAgentStudyMode
        ): String {
            if (markdown.isBlank()) return markdown
            val sections = splitThemeSections(markdown)
            if (sections.isEmpty()) {
                val parsed = parseDurationMinutes(markdown)
                return if (parsed != null && parsed < MINIMUM_STUDY_DURATION_MINUTES) {
                    "$markdown\n\n- Durée minimum garantie : 1 h 00 (60 min) avec approfondissement sur $WOL_FR_HOME_URL"
                } else {
                    markdown
                }
            }

            val updatedText = StringBuilder()
            val lines = markdown.lines()
            val sectionBodies = mutableListOf<String>()
            sections.forEachIndexed { idx, (rawTitle, body) ->
                val urlsInBody = ANY_URL_REGEX.findAll("$rawTitle\n$body")
                    .map { it.value.trimEnd('.', ',', ';', ')', ']') }
                    .filter { JwOrgAgentSearchService.isStrictlyJwOrgUrl(it) }
                    .toList()
                val matchedSource = sources.firstOrNull { src ->
                    urlsInBody.any { it.equals(src.url, ignoreCase = true) } ||
                        JwOrgAgentSearchService.normalizeText(rawTitle)
                            .contains(JwOrgAgentSearchService.normalizeText(src.title).take(18))
                } ?: sources.getOrNull(idx)
                val resolvedUrl = urlsInBody.firstOrNull() ?: matchedSource?.url.orEmpty()
                val refs = JwOrgAgentSearchService.extractBibleReferences(body)
                    .joinToString(", ")
                    .ifBlank { matchedSource?.citedVerses?.joinToString(", ").orEmpty() }

                val originalBodyMinutes = parseDurationMinutes(body)
                val hasTimedBreakdown = MINUTES_ONLY_REGEX.findAll(body).count() >= 3 || body.contains("①")

                val processedLines = body.lines().map { line ->
                    val durMatch = DURATION_LINE_REGEX.matchEntire(line.trim())
                    if (durMatch != null) {
                        val prefix = durMatch.groupValues[1].trimEnd()
                        val valText = durMatch.groupValues[2]
                        val parsedMin = parseDurationMinutes(valText)
                        if (parsedMin == null || parsedMin < MINIMUM_STUDY_DURATION_MINUTES) {
                            "$prefix 1 h 00 (60 min minimum)"
                        } else {
                            line
                        }
                    } else {
                        line
                    }
                }
                var rebuiltBody = processedLines.joinToString("\n").trim()
                val needsExpandedPlan = originalBodyMinutes == null ||
                    originalBodyMinutes < MINIMUM_STUDY_DURATION_MINUTES ||
                    !hasTimedBreakdown
                if (needsExpandedPlan) {
                    val (expandedPlan, enforcedMin) = buildMinimumOneHourStudyPlan(
                        title = cleanMarkdownText(rawTitle),
                        primaryUrl = resolvedUrl,
                        references = refs,
                        existingPlan = "",
                        mode = mode
                    )
                    val hasDurationLine = rebuiltBody.lines().any { DURATION_LINE_REGEX.matches(it.trim()) }
                    rebuiltBody = buildString {
                        if (rebuiltBody.isNotBlank()) appendLine(rebuiltBody)
                        if (!hasDurationLine) {
                            appendLine("- Durée : ${formatDurationLabelFr(enforcedMin)}")
                        }
                        append(expandedPlan)
                    }.trim()
                }
                sectionBodies += "### ${cleanMarkdownText(rawTitle)}\n$rebuiltBody"
            }

            // Preserve any leading preamble before first heading
            val firstHeadingIdx = lines.indexOfFirst { HEADING_THEME_REGEX.matchEntire(it.trim()) != null }
            if (firstHeadingIdx > 0) {
                val preamble = lines.take(firstHeadingIdx).joinToString("\n").trim()
                if (preamble.isNotBlank()) {
                    updatedText.appendLine(preamble).appendLine()
                }
            }
            updatedText.append(sectionBodies.joinToString("\n\n"))
            return updatedText.toString().trim()
        }

        fun toStudyThemeIdea(
            source: JwOrgVerifiedSource,
            mode: JwAgentStudyMode = JwAgentStudyMode.BOTH
        ): StudyThemeIdea {
            val verses = source.citedVerses.joinToString(", ").ifBlank { "Voir références sur jw.org et wol.jw.org" }
            val (guaranteedPlan, durationMinutes) = buildMinimumOneHourStudyPlan(
                title = source.title,
                primaryUrl = source.url,
                references = verses,
                existingPlan = source.studyPlanHint,
                mode = mode
            )
            val wolLookupUrl = com.example.data.local.JwReferenceBooksCatalog.wolSearchUrl(source.title)
            val links = buildList {
                add(com.example.data.local.StudyResourceLink(source.title, source.url))
                if (!JwOrgAgentSearchService.isWolJwOrgUrl(source.url)) {
                    add(
                        com.example.data.local.StudyResourceLink(
                            "Rechercher « ${source.title.take(40)} » sur wol.jw.org",
                            wolLookupUrl
                        )
                    )
                } else if (!source.url.equals(WOL_FR_HOME_URL, ignoreCase = true)) {
                    add(
                        com.example.data.local.StudyResourceLink(
                            "Bibliothèque en ligne (wol.jw.org)",
                            WOL_FR_HOME_URL
                        )
                    )
                }
            }.distinctBy { it.url }

            return StudyThemeIdea(
                title = source.title,
                references = verses,
                category = source.sectionLabel,
                materials = "${source.sectionLabel} — ${source.url} (≥ ${formatDurationLabelFr(durationMinutes)})",
                studyPlan = guaranteedPlan,
                targetAudience = source.audienceHint.ifBlank { "all" },
                sourceUrl = source.url,
                extraLinks = links,
                estimatedDurationMinutes = maxOf(durationMinutes, source.estimatedDurationMinutes, MINIMUM_STUDY_DURATION_MINUTES)
            )
        }

        private val HEADING_THEME_REGEX = Regex(
            """^(?:#{2,3}\s+|(?:\*\*)?\d+[.)]\s+|\-\s+\*\*)(.+)$"""
        )

        fun extractThemesForPlanning(message: JwAgentChatMessage): List<JwAgentProposedTheme> {
            val result = mutableListOf<JwAgentProposedTheme>()
            val usedUrls = mutableSetOf<String>()
            val usedTitles = mutableSetOf<String>()

            if (!message.isError && message.text.isNotBlank()) {
                val sections = splitThemeSections(message.text)
                sections.forEachIndexed { idx, (rawTitle, body) ->
                    val cleanTitle = cleanMarkdownText(rawTitle)
                        .replace(Regex("""^(?:Thème|Sujet)\s*\d*\s*[:.\-–]?\s*""", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("""^\d+[.)\-–]\s+"""), "")
                        .replace(Regex("""^(?:Thème|Sujet)\s*\d*\s*[:.\-–]?\s*""", RegexOption.IGNORE_CASE), "")
                        .trim()
                    if (cleanTitle.length >= 4 && !cleanTitle.startsWith("Volet", ignoreCase = true)) {
                        val urlsInBody = ANY_URL_REGEX.findAll("$rawTitle\n$body")
                            .map { it.value.trimEnd('.', ',', ';', ')', ']') }
                            .filter { JwOrgAgentSearchService.isStrictlyJwOrgUrl(it) }
                            .toList()
                        val matchedSource = message.verifiedSources.firstOrNull { src ->
                            urlsInBody.any { it.equals(src.url, ignoreCase = true) } ||
                                JwOrgAgentSearchService.normalizeText(cleanTitle)
                                    .contains(JwOrgAgentSearchService.normalizeText(src.title).take(18))
                        } ?: message.verifiedSources.getOrNull(idx)

                        val resolvedUrl = urlsInBody.firstOrNull() ?: matchedSource?.url.orEmpty()
                        val extractedRefs = JwOrgAgentSearchService.extractBibleReferences(body)
                        val refs = when {
                            extractedRefs.isNotEmpty() -> extractedRefs.joinToString(", ")
                            matchedSource != null && matchedSource.citedVerses.isNotEmpty() ->
                                matchedSource.citedVerses.joinToString(", ")
                            else -> "Voir références sur jw.org et wol.jw.org"
                        }
                        val cleanBody = cleanMarkdownText(body).trim()
                        val category = matchedSource?.sectionLabel?.ifBlank { message.mode.shortLabelFr }
                            ?: message.mode.shortLabelFr

                        val rawCandidatePlan = cleanBody.ifBlank { matchedSource?.studyPlanHint.orEmpty() }
                        val (guaranteedPlan, enforcedDurationMin) = buildMinimumOneHourStudyPlan(
                            title = cleanTitle,
                            primaryUrl = resolvedUrl,
                            references = refs,
                            existingPlan = rawCandidatePlan,
                            mode = message.mode
                        )
                        val finalDurationMinutes = maxOf(
                            enforcedDurationMin,
                            matchedSource?.estimatedDurationMinutes ?: MINIMUM_STUDY_DURATION_MINUTES,
                            MINIMUM_STUDY_DURATION_MINUTES
                        )

                        val materials = if (resolvedUrl.isNotBlank()) {
                            "$category — $resolvedUrl (≥ ${formatDurationLabelFr(finalDurationMinutes)})"
                        } else {
                            "$category (≥ ${formatDurationLabelFr(finalDurationMinutes)})"
                        }

                        val wolLookupUrl = com.example.data.local.JwReferenceBooksCatalog.wolSearchUrl(cleanTitle)
                        val links = buildList {
                            if (resolvedUrl.isNotBlank()) {
                                add(com.example.data.local.StudyResourceLink(cleanTitle, resolvedUrl))
                            }
                            if (resolvedUrl.isBlank() || !JwOrgAgentSearchService.isWolJwOrgUrl(resolvedUrl)) {
                                add(
                                    com.example.data.local.StudyResourceLink(
                                        "Approfondir sur wol.jw.org",
                                        wolLookupUrl
                                    )
                                )
                            } else {
                                add(
                                    com.example.data.local.StudyResourceLink(
                                        "Bibliothèque en ligne (wol.jw.org)",
                                        WOL_FR_HOME_URL
                                    )
                                )
                            }
                        }.distinctBy { it.url }

                        val normTitle = JwOrgAgentSearchService.normalizeText(cleanTitle)
                        if (normTitle !in usedTitles && (resolvedUrl.isNotBlank() || matchedSource != null)) {
                            usedTitles.add(normTitle)
                            if (resolvedUrl.isNotBlank()) usedUrls.add(resolvedUrl)
                            val idea = StudyThemeIdea(
                                title = cleanTitle,
                                references = refs,
                                category = category,
                                materials = materials,
                                studyPlan = guaranteedPlan,
                                targetAudience = matchedSource?.audienceHint?.ifBlank { "all" } ?: "all",
                                sourceUrl = resolvedUrl,
                                extraLinks = links,
                                estimatedDurationMinutes = finalDurationMinutes
                            )
                            result.add(
                                JwAgentProposedTheme(
                                    id = "${message.id}_parsed_$idx",
                                    idea = idea,
                                    summaryPreview = cleanBody.lineSequence()
                                        .filter { it.isNotBlank() && !it.contains("http") }
                                        .take(2)
                                        .joinToString(" • ")
                                        .take(150),
                                    isFromVerifiedSource = matchedSource != null
                                )
                            )
                        }
                    }
                }
            }

            // Compléter avec toutes les sources vérifiées jw.org / wol.jw.org non encore listées
            message.verifiedSources.forEachIndexed { idx, src ->
                val normTitle = JwOrgAgentSearchService.normalizeText(src.title)
                if (src.url !in usedUrls && normTitle !in usedTitles) {
                    usedUrls.add(src.url)
                    usedTitles.add(normTitle)
                    result.add(
                        JwAgentProposedTheme(
                            id = "${message.id}_src_$idx",
                            idea = toStudyThemeIdea(src, message.mode),
                            summaryPreview = src.snippet.take(150),
                            isFromVerifiedSource = true
                        )
                    )
                }
            }

            return result
        }

        private fun splitThemeSections(markdown: String): List<Pair<String, String>> {
            val sections = mutableListOf<Pair<String, String>>()
            var currentTitle: String? = null
            val currentBody = StringBuilder()

            markdown.lines().forEach { line ->
                val trimmed = line.trim()
                val match = HEADING_THEME_REGEX.matchEntire(trimmed)
                if (match != null) {
                    val candidate = match.groupValues[1].trim()
                    val isSubField = candidate.startsWith("Lien", ignoreCase = true) ||
                        candidate.startsWith("Durée", ignoreCase = true) ||
                        candidate.startsWith("Tranche", ignoreCase = true) ||
                        candidate.startsWith("Objectif", ignoreCase = true) ||
                        candidate.startsWith("Sources", ignoreCase = true) ||
                        candidate.startsWith("Versets", ignoreCase = true) ||
                        candidate.startsWith("Activité", ignoreCase = true) ||
                        candidate.startsWith("Question", ignoreCase = true) ||
                        candidate.startsWith("Piste", ignoreCase = true) ||
                        candidate.startsWith("Synthèse", ignoreCase = true) ||
                        candidate.startsWith("Rubrique", ignoreCase = true) ||
                        candidate.startsWith("Plan", ignoreCase = true)
                    if (!isSubField) {
                        if (currentTitle != null) {
                            sections.add(currentTitle!! to currentBody.toString().trim())
                            currentBody.clear()
                        }
                        currentTitle = candidate
                    } else if (currentTitle != null) {
                        currentBody.appendLine(trimmed)
                    }
                } else if (currentTitle != null) {
                    currentBody.appendLine(trimmed)
                }
            }
            if (currentTitle != null) {
                sections.add(currentTitle!! to currentBody.toString().trim())
            }
            return sections
        }

        private fun cleanMarkdownText(raw: String): String {
            return raw
                .replace("**", "")
                .replace("##", "")
                .replace("###", "")
                .replace(Regex("""\[([^\]]+)\]\((https?://[^)]+)\)"""), "$1 ($2)")
                .trim()
        }
    }
}

data class JwAgentProposedTheme(
    val id: String,
    val idea: StudyThemeIdea,
    val summaryPreview: String = "",
    val isFromVerifiedSource: Boolean = true
)

class JwOrgAgentViewModelFactory(
    private val studyRepository: StudyProgramRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(JwOrgAgentViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return JwOrgAgentViewModel(studyRepository = studyRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
