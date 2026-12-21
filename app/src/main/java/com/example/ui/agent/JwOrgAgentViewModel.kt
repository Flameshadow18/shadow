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
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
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
import java.util.concurrent.ConcurrentHashMap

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
    val savedCustomThemes: List<CustomStudyThemeEntity> = emptyList(),
    val language: AppLanguage = LanguagePreferences.currentLanguage
)

class JwOrgAgentViewModel(
    private val studyRepository: StudyProgramRepository,
    private val searchService: JwOrgAgentSearchService = JwOrgAgentSearchService()
) : ViewModel() {

    private val primaryModels = ConcurrentHashMap<AppLanguage, GenerativeModel>()
    private val fastFallbackModels = ConcurrentHashMap<AppLanguage, GenerativeModel>()

    private fun systemInstructionFor(lang: AppLanguage): Content = content {
        val textContent = when (lang) {
            AppLanguage.FRENCH -> """
                Tu es l'assistant biblique de « Culte & Étude », basé STRICTEMENT sur jw.org et https://wol.jw.org/fr/wol/h/r30/lp-f (wol.jw.org).
                RÈGLES ABSOLUES :
                - Réponds TOUJOURS en français clair et chaleureux.
                - Appuie-toi uniquement sur les sources jw.org et wol.jw.org vérifiées fournies dans le contexte (ou les tours précédents). Ne cite aucun autre site.
                - N'invente jamais d'URL, de titre, de revue ni de verset absent des sources fournies.
                - IMPÉRATIF DE DURÉE : CHAQUE thème d'étude proposé (trouvé sur jw.org ou sur wol.jw.org) DOIT permettre de faire AU MOINS 1 HEURE d'étude (60 minutes minimum, ex. 1 h 00, 1 h 15 ou 1 h 30), jamais moins de 60 minutes.
                - Structure chaque thème en étapes minutées totalisant au moins 60 minutes (lecture biblique approfondie, étude de la ressource jw.org/wol.jw.org, recherches croisées sur wol.jw.org dans Étude perspicace / Index, discussion ou atelier pratique, synthèse et prière).
                - Si aucune source jw.org / wol.jw.org ne correspond, dis-le honnêtement sans inventer et propose 2 à 3 mots-clés `site:jw.org` et `site:wol.jw.org`.

                FORMAT CONCIS (utilise `### N. Titre exact` pour chaque thème ; 1 ligne courte par élément sans répéter l'URL dans chaque étape) :
                - Culte en famille : 3 thèmes (2 si mode « Culte & Étude »), chacun avec : Lien jw.org/wol.jw.org vérifié, Rubrique, Durée (minimum 1 h 00 / 60 min), Plan minuté (5 étapes concises ≥ 60 min incluant recherche sur wol.jw.org), Activité en famille, Tranche d'âge.
                - Étude individuelle : 3 thèmes (2 si mode « Culte & Étude »), chacun avec : Lien jw.org/wol.jw.org vérifié, Durée (minimum 1 h 00 / 60 min), Objectif, Versets vérifiés, Plan minuté (5 étapes concises ≥ 60 min avec Étude perspicace / Index WOL), 3 questions de réflexion.
                - Question de suivi : réponds directement et de manière concise d'après les sources jw.org et wol.jw.org vérifiées.
            """.trimIndent()
            AppLanguage.ENGLISH -> """
                You are the Bible study assistant for "Worship & Study", strictly grounded on jw.org and ${lang.wolHomeUrl} (wol.jw.org).
                STRICT RULES:
                - ALWAYS respond in clear, warm English.
                - Rely solely on verified jw.org and wol.jw.org sources provided in context (or prior turns). Never cite any external website.
                - Never invent URLs, titles, magazines, or scriptures not supported by the provided sources.
                - DURATION REQUIREMENT: EVERY suggested study theme (from jw.org or wol.jw.org) MUST support AT LEAST 1 HOUR of study (60 minutes minimum, e.g., 1 hr 00 min / 60 min, 1 hr 15 min, or 1 hr 30 min), never under 60 minutes.
                - Structure every theme into timed steps totaling at least 60 minutes (Bible reading, main jw.org/wol.jw.org resource study, cross-reference research on wol.jw.org using Insight / Index, family discussion or workshop, summary & prayer).
                - If no jw.org / wol.jw.org source matches, say so honestly without inventing and suggest 2–3 `site:jw.org` and `site:wol.jw.org` keywords.

                CONCISE FORMAT (use `### N. Exact Title` for each theme; 1 short line per item without repeating the URL in every step):
                - Family Worship: 3 themes (2 if mode is "Worship & Study"), each with: Verified jw.org/wol.jw.org Link, Section, Duration (minimum 60 min / 1 hr), Timed Plan (5 concise steps ≥ 60 min including wol.jw.org research), Family Activity, Age Group.
                - Personal Study: 3 themes (2 if mode is "Worship & Study"), each with: Verified jw.org/wol.jw.org Link, Duration (minimum 60 min / 1 hr), Objective, Verified Scriptures, Timed Plan (5 concise steps ≥ 60 min with Insight / WOL Index), 3 reflection questions.
                - Follow-up questions: answer directly and concisely from the verified jw.org and wol.jw.org sources.
            """.trimIndent()
            AppLanguage.SPANISH -> """
                Eres el asistente bíblico de «Adoración y Estudio», basado ESTRICTAMENTE en jw.org y ${lang.wolHomeUrl} (wol.jw.org).
                REGLAS ABSOLUTAS:
                - Responde SIEMPRE en español claro y cordial.
                - Apóyate únicamente en las fuentes verificadas de jw.org y wol.jw.org incluidas en el contexto (o turnos anteriores). No cites ningún otro sitio web.
                - Nunca inventes URL, títulos, revistas ni textos bíblicos ausentes en las fuentes proporcionadas.
                - REQUISITO DE DURACIÓN: CADA tema de estudio propuesto (de jw.org o wol.jw.org) DEBE permitir AL MENOS 1 HORA de estudio (60 minutos mínimo, p. ej., 1 h 00, 1 h 15 o 1 h 30), nunca menos de 60 minutos.
                - Estructura cada tema en pasos cronometrados que sumen al menos 60 minutos (lectura bíblica profunda, estudio del recurso en jw.org/wol.jw.org, investigación en wol.jw.org con Perspicacia / Índice, diálogo o taller práctico, resumen y oración).
                - Si ninguna fuente de jw.org / wol.jw.org coincide, dilo con honestidad sin inventar y sugiere 2 o 3 palabras clave con `site:jw.org` y `site:wol.jw.org`.

                FORMATO CONCISO (usa `### N. Título exacto` para cada tema; 1 línea corta por elemento sin repetir la URL en cada paso):
                - Adoración en familia: 3 temas (2 si el modo es «Adoración y Estudio»), cada uno con: Enlace verificado jw.org/wol.jw.org, Sección, Duración (mínimo 1 h 00 / 60 min), Plan cronometrado (5 pasos concisos ≥ 60 min incluyendo búsqueda en wol.jw.org), Actividad en familia, Edad recomendada.
                - Estudio personal: 3 temas (2 si el modo es «Adoración y Estudio»), cada uno con: Enlace verificado jw.org/wol.jw.org, Duración (mínimo 1 h 00 / 60 min), Objetivo, Textos bíblicos verificados, Plan cronometrado (5 pasos concisos ≥ 60 min con Perspicacia / Índice WOL), 3 preguntas de reflexión.
                - Preguntas de seguimiento: responde directamente y de forma concisa según las fuentes verificadas de jw.org y wol.jw.org.
            """.trimIndent()
        }
        text(textContent)
    }

    private fun primaryModelFor(lang: AppLanguage): GenerativeModel =
        primaryModels.getOrPut(lang) {
            Firebase.ai.generativeModel(
                modelName = "gemini-4-hydrogen",
                generationConfig = generationConfig {
                    maxOutputTokens = 8192
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = ThinkingLevel.LOW
                    }
                },
                systemInstruction = systemInstructionFor(lang),
                requestOptions = RequestOptions(timeoutInMillis = 25_000L)
            )
        }

    private fun fastFallbackModelFor(lang: AppLanguage): GenerativeModel =
        fastFallbackModels.getOrPut(lang) {
            Firebase.ai.generativeModel(
                modelName = "gemini-3.5-flash-lite",
                generationConfig = generationConfig {
                    maxOutputTokens = 8192
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = ThinkingLevel.MINIMAL
                    }
                },
                systemInstruction = systemInstructionFor(lang),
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
        viewModelScope.launch {
            LanguagePreferences.languageFlow.collect { lang ->
                _uiState.update { it.copy(language = lang) }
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
            val activeLang = _uiState.value.language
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
                    isOnline = _uiState.value.isOnline,
                    lang = activeLang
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
                    isOnline = _uiState.value.isOnline,
                    lang = activeLang
                )

                val accumulated = StringBuilder()
                var primaryFailure: Throwable? = null

                try {
                    val chat = primaryModelFor(activeLang).startChat(history = historyForTurn)
                    withTimeout(25_000L) {
                        chat.sendMessageStream(groundedPrompt).collect { chunk ->
                            val chunkText = chunk.text.orEmpty()
                            if (chunkText.isNotEmpty()) {
                                accumulated.append(chunkText)
                                val sanitizedPartial = sanitizeOnlyJwOrgUrls(accumulated.toString(), activeLang)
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
                        "Primary gemini-4-hydrogen stream stalled/failed (${primaryFailure.javaClass.simpleName}); falling back to unary gemini-3.5-flash-lite",
                        primaryFailure
                    )
                    accumulated.clear()
                    val fallbackChat = fastFallbackModelFor(activeLang).startChat(history = historyForTurn)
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

                val sanitizedRaw = sanitizeOnlyJwOrgUrls(accumulated.toString(), activeLang).trim()
                if (sanitizedRaw.isBlank()) {
                    throw IllegalStateException(
                        txt(
                            "Le modèle Gemini n'a renvoyé aucune réponse exploitable.",
                            "The model did not return a usable response.",
                            "El modelo no devolvió ninguna respuesta utilizable.",
                            activeLang
                        )
                    )
                }
                val finalText = enforceMinimumOneHourInMarkdown(
                    markdown = sanitizedRaw,
                    sources = report.sources,
                    mode = effectiveMode,
                    lang = activeLang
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
                        markdown = sanitizeOnlyJwOrgUrls(recovered, activeLang).trim(),
                        sources = readyReport.sources,
                        mode = effectiveMode,
                        lang = activeLang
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
                        txt(
                            "La réponse a atteint la limite de longueur. Essayez une question plus ciblée.",
                            "The response reached the length limit. Try a more specific question.",
                            "La respuesta alcanzó el límite de longitud. Pruebe una pregunta más específica.",
                            activeLang
                        )
                    } else {
                        txt(
                            "La génération a été interrompue (${reason?.name ?: "sécurité"}). Reformulez votre demande.",
                            "Generation was stopped (${reason?.name ?: "safety"}). Please rephrase your request.",
                            "La generación se interrumpió (${reason?.name ?: "seguridad"}). Reformule su consulta.",
                            activeLang
                        )
                    }
                    markAssistantError(assistantMsgId, errMsg, searchReport)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Firebase AI generation timed out", e)
                val errMsg = txt(
                    "La génération a expiré (réseau lent ou service momentanément saturé). Appuyez sur Réessayer.",
                    "Generation timed out (slow network or service temporarily busy). Tap Retry.",
                    "Se agotó el tiempo de generación (red lenta o servicio saturado). Pulse Reintentar.",
                    activeLang
                )
                markAssistantError(assistantMsgId, errMsg, searchReport)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI / jw.org agent failed", e)
                val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: txt(
                        "Erreur lors de l'appel à Gemini via Firebase AI Logic.",
                        "Error calling Firebase AI Logic.",
                        "Error al llamar a Firebase AI Logic.",
                        activeLang
                    )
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
            lower.contains("family") || lower.contains("familia") ||
            lower.contains("worship") || lower.contains("adoracion") ||
            lower.contains("enfant") || lower.contains("child") || lower.contains("nino") ||
            lower.contains("ado") || lower.contains("teen") || lower.contains("joven") ||
            lower.contains("couple") || lower.contains("pareja")
        val mentionsPersonal = lower.contains("individuel") || lower.contains("personnelle") ||
            lower.contains("personnel") || lower.contains("personal") || lower.contains("individual")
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
        isOnline: Boolean,
        lang: AppLanguage
    ): String {
        val agesInfo = if (childrenAges.isNotEmpty()) {
            childrenAges.joinToString(", ") {
                txt("$it ans", "$it yrs", "$it años", lang)
            }
        } else {
            txt("Aucun enfant", "No children", "Sin hijos", lang)
        }

        val selectedSources = report.sources.take(5)
        val sourcesBlock = if (selectedSources.isEmpty()) {
            txt(
                """
                AUCUNE SOURCE CORRESPONDANTE TROUVÉE SUR JW.ORG OU WOL.JW.ORG POUR CETTE REQUÊTE.
                N'invente aucun thème, titre, URL ni texte biblique : indique les requêtes `site:jw.org` et `site:wol.jw.org/fr/wol/h/r30/lp-f` tentées et propose 2 à 3 mots-clés alternatifs.
                """.trimIndent(),
                """
                NO MATCHING SOURCE FOUND ON JW.ORG OR WOL.JW.ORG FOR THIS QUERY.
                Do not invent any theme, title, URL, or Bible verse: show the `site:jw.org` and `site:wol.jw.org` queries tried and suggest 2–3 alternative keywords.
                """.trimIndent(),
                """
                NO SE ENCONTRÓ NINGUNA FUENTE COINCIDENTE EN JW.ORG O WOL.JW.ORG PARA ESTA CONSULTA.
                No inventes ningún tema, título, URL ni texto bíblico: indica las consultas `site:jw.org` y `site:wol.jw.org` probadas y sugiere 2 o 3 palabras clave alternativas.
                """.trimIndent(),
                lang
            )
        } else {
            selectedSources.mapIndexed { idx, src ->
                val versesStr = if (src.citedVerses.isNotEmpty()) {
                    src.citedVerses.joinToString(", ")
                } else {
                    txt("Aucun verset extrait", "No extracted verses", "Sin textos extraídos", lang)
                }
                val isWol = JwOrgAgentSearchService.isWolJwOrgUrl(src.url)
                val origin = when {
                    isWol && src.isLiveVerified -> txt("wol.jw.org en ligne", "wol.jw.org online", "wol.jw.org en línea", lang)
                    isWol -> txt("wol.jw.org bibliothèque", "wol.jw.org library", "wol.jw.org biblioteca", lang)
                    src.isLiveVerified -> txt("jw.org en ligne", "jw.org online", "jw.org en línea", lang)
                    else -> txt("bibliothèque jw.org", "jw.org library", "biblioteca jw.org", lang)
                }
                val durationMin = src.estimatedDurationMinutes.coerceAtLeast(MINIMUM_STUDY_DURATION_MINUTES)
                val defaultPlanFallback = txt(
                    "Programme structuré ≥ 60 min avec recherches croisées sur ${lang.wolHomeUrl}",
                    "Structured plan ≥ 60 min with cross-references on ${lang.wolHomeUrl}",
                    "Plan estructurado ≥ 60 min con investigación en ${lang.wolHomeUrl}",
                    lang
                )
                """
                [${idx + 1}] ${src.title}
                URL : ${src.url}
                ${txt("Rubrique", "Section", "Sección", lang)} : ${src.sectionLabel} ($origin)
                ${txt("Durée d'étude minimale prévue", "Minimum planned study duration", "Duración mínima prevista", lang)} : ${formatDurationLabel(durationMin, lang)}
                ${txt("Résumé", "Summary", "Resumen", lang)} : ${src.snippet.take(220)}
                Plan : ${src.studyPlanHint.take(180).ifBlank { defaultPlanFallback }}
                ${txt("Versets", "Scriptures", "Textos", lang)} : $versesStr
                """.trimIndent()
            }.joinToString("\n\n")
        }

        val countInstruction = if (mode == JwAgentStudyMode.BOTH) {
            txt(
                "Propose 2 thèmes Culte en famille + 2 thèmes Étude individuelle",
                "Suggest 2 Family Worship themes + 2 Personal Study themes",
                "Propón 2 temas de Adoración en familia + 2 temas de Estudio personal",
                lang
            )
        } else {
            txt("Propose 3 thèmes", "Suggest 3 themes", "Propón 3 temas", lang)
        }

        return when (lang) {
            AppLanguage.FRENCH -> """
                DEMANDE : "$userPrompt"
                MODE : ${mode.localizedLabel(lang)} | FOYER : $familySummary ($agesInfo) | CONNEXION : ${if (isOnline) "En ligne" else "Hors-ligne"}
                REQUÊTES : ${report.queriesExecuted.joinToString(" | ")}

                SOURCES VÉRIFIÉES JW.ORG & WOL.JW.ORG :
                $sourcesBlock

                CONSIGNE : $countInstruction, uniquement d'après les sources jw.org et wol.jw.org ci-dessus, en restant clair et structuré (`### 1. Titre`). CHAQUE thème doit obligatoirement permettre AU MOINS 1 HEURE (60 minutes minimum) d'étude avec un découpage minuté des étapes.
            """.trimIndent()
            AppLanguage.ENGLISH -> """
                REQUEST: "$userPrompt"
                MODE: ${mode.localizedLabel(lang)} | HOUSEHOLD: $familySummary ($agesInfo) | CONNECTION: ${if (isOnline) "Online" else "Offline"}
                QUERIES: ${report.queriesExecuted.joinToString(" | ")}

                VERIFIED JW.ORG & WOL.JW.ORG SOURCES:
                $sourcesBlock

                INSTRUCTION: $countInstruction, strictly from the verified jw.org and wol.jw.org sources above, structured clearly (`### 1. Title`). EVERY theme MUST provide AT LEAST 1 HOUR (60 minutes minimum) of study with timed steps. Respond in English.
            """.trimIndent()
            AppLanguage.SPANISH -> """
                CONSULTA: "$userPrompt"
                MODO: ${mode.localizedLabel(lang)} | HOGAR: $familySummary ($agesInfo) | CONEXIÓN: ${if (isOnline) "En línea" else "Sin conexión"}
                BÚSQUEDAS: ${report.queriesExecuted.joinToString(" | ")}

                FUENTES VERIFICADAS DE JW.ORG Y WOL.JW.ORG:
                $sourcesBlock

                INSTRUCCIÓN: $countInstruction, únicamente a partir de las fuentes verificadas de jw.org y wol.jw.org de arriba, con estructura clara (`### 1. Título`). CADA tema debe permitir AL MENOS 1 HORA (60 minutos mínimo) de estudio con pasos cronometrados. Responde en español.
            """.trimIndent()
        }
    }

    companion object {
        const val MINIMUM_STUDY_DURATION_MINUTES = 60
        const val WOL_FR_HOME_URL = JwOrgAgentSearchService.WOL_FR_HOME_URL

        private val ANY_URL_REGEX = Regex("""https?://[^\s)\]>]+""", RegexOption.IGNORE_CASE)
        private val HOUR_MIN_REGEX = Regex("""(\d+)\s*(?:h(?:eures?|oras?)?|hrs?)(?:\s*(\d{1,2}))?""", RegexOption.IGNORE_CASE)
        private val MINUTES_ONLY_REGEX = Regex("""(\d{1,3})\s*(?:min(?:ut(?:es?|os?))?|mn|m)\b""", RegexOption.IGNORE_CASE)
        private val DURATION_LINE_REGEX = Regex(
            """^([\-•*]?\s*(?:\*\*)?(?:Durée(?:\s*d['’]étude)?|Duration(?:\s*of\s*study)?|Duración(?:\s*del\s*estudio)?)(?:\s*\*\*)?\s*:\s*)(.+)$""",
            RegexOption.IGNORE_CASE
        )

        fun sanitizeOnlyJwOrgUrls(
            text: String,
            lang: AppLanguage = LanguagePreferences.currentLanguage
        ): String {
            return ANY_URL_REGEX.replace(text) { match ->
                val url = match.value
                if (JwOrgAgentSearchService.isStrictlyJwOrgUrl(url)) {
                    url
                } else {
                    txt(
                        "[lien externe retiré — jw.org uniquement]",
                        "[external link removed — jw.org only]",
                        "[enlace externo eliminado — solo jw.org]",
                        lang
                    )
                }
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

            // Look for explicit declared total line first
            val explicitTotalLine = text.lineSequence().firstOrNull { line ->
                line.contains("Durée", ignoreCase = true) ||
                    line.contains("Duration", ignoreCase = true) ||
                    line.contains("Duración", ignoreCase = true) ||
                    line.contains("Total", ignoreCase = true)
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

        fun formatDurationLabel(
            minutes: Int,
            lang: AppLanguage = LanguagePreferences.currentLanguage
        ): String {
            val safeMinutes = ensureAtLeastOneHourMinutes(minutes)
            val hours = safeMinutes / 60
            val rem = safeMinutes % 60
            return when (lang) {
                AppLanguage.FRENCH -> String.format(Locale.FRENCH, "%d h %02d (%d min)", hours, rem, safeMinutes)
                AppLanguage.ENGLISH -> String.format(Locale.ENGLISH, "%d hr %02d min (%d min)", hours, rem, safeMinutes)
                AppLanguage.SPANISH -> String.format(lang.locale, "%d h %02d (%d min)", hours, rem, safeMinutes)
            }
        }

        fun formatDurationLabelFr(minutes: Int): String = formatDurationLabel(minutes, AppLanguage.FRENCH)

        fun buildMinimumOneHourStudyPlan(
            title: String,
            primaryUrl: String,
            references: String,
            existingPlan: String = "",
            mode: JwAgentStudyMode = JwAgentStudyMode.BOTH,
            lang: AppLanguage = LanguagePreferences.currentLanguage
        ): Pair<String, Int> {
            val cleanExisting = existingPlan.trim()
            val parsedDuration = parseDurationMinutes(cleanExisting)
            val hasMultiStepPlan = cleanExisting.contains("①") ||
                cleanExisting.contains("Étape", ignoreCase = true) ||
                cleanExisting.contains("Step", ignoreCase = true) ||
                cleanExisting.contains("Paso", ignoreCase = true) ||
                MINUTES_ONLY_REGEX.findAll(cleanExisting).count() >= 3

            val wolSearch = com.example.data.local.JwReferenceBooksCatalog.wolSearchUrl(title, lang)
            val wolHome = lang.wolHomeUrl
            val wolDisplayLink = if (JwOrgAgentSearchService.isWolJwOrgUrl(primaryUrl)) primaryUrl else wolHome
            val isFamily = mode == JwAgentStudyMode.FAMILY_WORSHIP || mode == JwAgentStudyMode.BOTH

            if (cleanExisting.isNotBlank() && parsedDuration != null && parsedDuration >= MINIMUM_STUDY_DURATION_MINUTES && hasMultiStepPlan) {
                val safeDuration = ensureAtLeastOneHourMinutes(parsedDuration)
                val enrichedExisting = if (!cleanExisting.contains("wol.jw.org", ignoreCase = true)) {
                    val label = txt("Recherche complémentaire WOL", "Additional WOL research", "Investigación adicional WOL", lang)
                    "$cleanExisting\n• $label : $wolDisplayLink"
                } else {
                    cleanExisting
                }
                return enrichedExisting to safeDuration
            }

            val safeRefs = references.ifBlank {
                txt(
                    "passages bibliques cités dans la ressource",
                    "Bible passages cited in the resource",
                    "pasajes bíblicos citados en el recurso",
                    lang
                )
            }
            val sourceLabel = if (JwOrgAgentSearchService.isWolJwOrgUrl(primaryUrl)) "wol.jw.org" else "jw.org"
            val activityStep = if (isFamily) {
                txt(
                    "Discussion guidée en famille, mise en situation concrète et recherche complémentaire dans Étude perspicace / Index sur $wolHome (recherche rapide : $wolSearch)",
                    "Guided family discussion, practical role-play, and deeper research in Insight / Index on $wolHome (quick search: $wolSearch)",
                    "Diálogo guiado en familia, práctica y búsqueda adicional en Perspicacia / Índice en $wolHome (búsqueda rápida: $wolSearch)",
                    lang
                )
            } else {
                txt(
                    "Approfondissement personnel dans Étude perspicace et Index des publications sur $wolHome (recherche directe : $wolSearch) avec prise de notes",
                    "Personal research in Insight on the Scriptures and Publications Index on $wolHome (direct search: $wolSearch) with note-taking",
                    "Profundización personal en Perspicacia e Índice de publicaciones en $wolHome (búsqueda directa: $wolSearch) tomando notas",
                    lang
                )
            }

            val fullPlan = buildString {
                if (cleanExisting.isNotBlank()) {
                    appendLine(cleanExisting)
                    appendLine()
                }
                when (lang) {
                    AppLanguage.FRENCH -> {
                        appendLine("Programme complet d'au moins 1 heure (${formatDurationLabel(MINIMUM_STUDY_DURATION_MINUTES, lang)}) :")
                        appendLine("① Préparation & prière (5 min) — Présenter le thème « $title » et définir l'objectif spirituel de la séance.")
                        appendLine("② Lecture biblique commentée (15 min) — Lire et analyser dans leur contexte : $safeRefs.")
                        appendLine("③ Étude de la ressource $sourceLabel (15 min) — Examiner l'article principal${if (primaryUrl.isNotBlank()) " ($primaryUrl)" else ""} et relever 3 idées clés.")
                        appendLine("④ Recherche & échanges sur wol.jw.org (15 min) — $activityStep.")
                        append("⑤ Mise en pratique & synthèse (10 min) — Choisir 1 application concrète pour la semaine et conclure par la prière (Total : 1 h 00).")
                    }
                    AppLanguage.ENGLISH -> {
                        appendLine("Complete study schedule of at least 1 hour (${formatDurationLabel(MINIMUM_STUDY_DURATION_MINUTES, lang)}):")
                        appendLine("① Preparation & Prayer (5 min) — Introduce \"$title\" and set the spiritual goal for the session.")
                        appendLine("② Guided Bible Reading (15 min) — Read and discuss in context: $safeRefs.")
                        appendLine("③ Study of $sourceLabel Resource (15 min) — Examine the main article${if (primaryUrl.isNotBlank()) " ($primaryUrl)" else ""} and highlight 3 key takeaways.")
                        appendLine("④ Research & Discussion on wol.jw.org (15 min) — $activityStep.")
                        append("⑤ Practical Application & Summary (10 min) — Choose 1 concrete goal for the week and conclude in prayer (Total: 1 hr 00 min).")
                    }
                    AppLanguage.SPANISH -> {
                        appendLine("Programa completo de al menos 1 hora (${formatDurationLabel(MINIMUM_STUDY_DURATION_MINUTES, lang)}):")
                        appendLine("① Preparación y oración (5 min) — Presentar el tema «$title» y definir el objetivo espiritual de la sesión.")
                        appendLine("② Lectura bíblica comentada (15 min) — Leer y analizar en contexto: $safeRefs.")
                        appendLine("③ Estudio del recurso $sourceLabel (15 min) — Examinar el artículo principal${if (primaryUrl.isNotBlank()) " ($primaryUrl)" else ""} y destacar 3 ideas clave.")
                        appendLine("④ Búsqueda y diálogo en wol.jw.org (15 min) — $activityStep.")
                        append("⑤ Aplicación práctica y resumen (10 min) — Elegir 1 meta concreta para la semana y concluir con oración (Total: 1 h 00).")
                    }
                }
            }.trim()

            return fullPlan to MINIMUM_STUDY_DURATION_MINUTES
        }

        fun enforceMinimumOneHourInMarkdown(
            markdown: String,
            sources: List<JwOrgVerifiedSource>,
            mode: JwAgentStudyMode,
            lang: AppLanguage = LanguagePreferences.currentLanguage
        ): String {
            if (markdown.isBlank()) return markdown
            val sections = splitThemeSections(markdown)
            if (sections.isEmpty()) {
                val parsed = parseDurationMinutes(markdown)
                return if (parsed != null && parsed < MINIMUM_STUDY_DURATION_MINUTES) {
                    val notice = txt(
                        "Durée minimum garantie : 1 h 00 (60 min) avec approfondissement sur ${lang.wolHomeUrl}",
                        "Guaranteed minimum duration: 1 hr 00 min (60 min) with deeper study on ${lang.wolHomeUrl}",
                        "Duración mínima garantizada: 1 h 00 (60 min) con profundización en ${lang.wolHomeUrl}",
                        lang
                    )
                    "$markdown\n\n- $notice"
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

                val minStr = txt("1 h 00 (60 min minimum)", "1 hr 00 min (60 min minimum)", "1 h 00 (60 min mínimo)", lang)
                val processedLines = body.lines().map { line ->
                    val durMatch = DURATION_LINE_REGEX.matchEntire(line.trim())
                    if (durMatch != null) {
                        val prefix = durMatch.groupValues[1].trimEnd()
                        val valText = durMatch.groupValues[2]
                        val parsedMin = parseDurationMinutes(valText)
                        if (parsedMin == null || parsedMin < MINIMUM_STUDY_DURATION_MINUTES) {
                            "$prefix $minStr"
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
                        mode = mode,
                        lang = lang
                    )
                    val hasDurationLine = rebuiltBody.lines().any { DURATION_LINE_REGEX.matches(it.trim()) }
                    val durHeader = txt("Durée", "Duration", "Duración", lang)
                    rebuiltBody = buildString {
                        if (rebuiltBody.isNotBlank()) appendLine(rebuiltBody)
                        if (!hasDurationLine) {
                            appendLine("- $durHeader : ${formatDurationLabel(enforcedMin, lang)}")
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
            mode: JwAgentStudyMode = JwAgentStudyMode.BOTH,
            lang: AppLanguage = LanguagePreferences.currentLanguage
        ): StudyThemeIdea {
            val verses = source.citedVerses.joinToString(", ").ifBlank {
                txt(
                    "Voir références sur jw.org et wol.jw.org",
                    "See scripture references on jw.org and wol.jw.org",
                    "Ver referencias bíblicas en jw.org y wol.jw.org",
                    lang
                )
            }
            val (guaranteedPlan, durationMinutes) = buildMinimumOneHourStudyPlan(
                title = source.title,
                primaryUrl = source.url,
                references = verses,
                existingPlan = source.studyPlanHint,
                mode = mode,
                lang = lang
            )
            val wolLookupUrl = com.example.data.local.JwReferenceBooksCatalog.wolSearchUrl(source.title, lang)
            val wolHome = lang.wolHomeUrl
            val links = buildList {
                add(com.example.data.local.StudyResourceLink(source.title, source.url))
                if (!JwOrgAgentSearchService.isWolJwOrgUrl(source.url)) {
                    add(
                        com.example.data.local.StudyResourceLink(
                            txt(
                                "Rechercher « ${source.title.take(40)} » sur wol.jw.org",
                                "Search \"${source.title.take(40)}\" on wol.jw.org",
                                "Buscar «${source.title.take(40)}» en wol.jw.org",
                                lang
                            ),
                            wolLookupUrl
                        )
                    )
                } else if (!source.url.equals(wolHome, ignoreCase = true)) {
                    add(
                        com.example.data.local.StudyResourceLink(
                            txt(
                                "Bibliothèque en ligne (wol.jw.org)",
                                "Watchtower Online Library (wol.jw.org)",
                                "Biblioteca en Línea (wol.jw.org)",
                                lang
                            ),
                            wolHome
                        )
                    )
                }
            }.distinctBy { it.url }

            return StudyThemeIdea(
                title = source.title,
                references = verses,
                category = source.sectionLabel,
                materials = "${source.sectionLabel} — ${source.url} (≥ ${formatDurationLabel(durationMinutes, lang)})",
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

        fun extractThemesForPlanning(
            message: JwAgentChatMessage,
            lang: AppLanguage = LanguagePreferences.currentLanguage
        ): List<JwAgentProposedTheme> {
            val result = mutableListOf<JwAgentProposedTheme>()
            val usedUrls = mutableSetOf<String>()
            val usedTitles = mutableSetOf<String>()

            if (!message.isError && message.text.isNotBlank()) {
                val sections = splitThemeSections(message.text)
                sections.forEachIndexed { idx, (rawTitle, body) ->
                    val cleanTitle = cleanMarkdownText(rawTitle)
                        .replace(Regex("""^(?:Thème|Theme|Tema|Sujet|Topic)\s*\d*\s*[:.\-–]?\s*""", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("""^\d+[.)\-–]\s+"""), "")
                        .replace(Regex("""^(?:Thème|Theme|Tema|Sujet|Topic)\s*\d*\s*[:.\-–]?\s*""", RegexOption.IGNORE_CASE), "")
                        .trim()
                    val isPartBanner = cleanTitle.startsWith("Volet", ignoreCase = true) ||
                        cleanTitle.startsWith("Part ", ignoreCase = true) ||
                        cleanTitle.startsWith("Parte ", ignoreCase = true)
                    if (cleanTitle.length >= 4 && !isPartBanner) {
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
                            else -> txt(
                                "Voir références sur jw.org et wol.jw.org",
                                "See scripture references on jw.org and wol.jw.org",
                                "Ver referencias bíblicas en jw.org y wol.jw.org",
                                lang
                            )
                        }
                        val cleanBody = cleanMarkdownText(body).trim()
                        val fallbackCat = message.mode.localizedShortLabel(lang)
                        val category = matchedSource?.sectionLabel?.ifBlank { fallbackCat } ?: fallbackCat

                        val rawCandidatePlan = cleanBody.ifBlank { matchedSource?.studyPlanHint.orEmpty() }
                        val (guaranteedPlan, enforcedDurationMin) = buildMinimumOneHourStudyPlan(
                            title = cleanTitle,
                            primaryUrl = resolvedUrl,
                            references = refs,
                            existingPlan = rawCandidatePlan,
                            mode = message.mode,
                            lang = lang
                        )
                        val finalDurationMinutes = maxOf(
                            enforcedDurationMin,
                            matchedSource?.estimatedDurationMinutes ?: MINIMUM_STUDY_DURATION_MINUTES,
                            MINIMUM_STUDY_DURATION_MINUTES
                        )

                        val materials = if (resolvedUrl.isNotBlank()) {
                            "$category — $resolvedUrl (≥ ${formatDurationLabel(finalDurationMinutes, lang)})"
                        } else {
                            "$category (≥ ${formatDurationLabel(finalDurationMinutes, lang)})"
                        }

                        val wolLookupUrl = com.example.data.local.JwReferenceBooksCatalog.wolSearchUrl(cleanTitle, lang)
                        val wolHome = lang.wolHomeUrl
                        val links = buildList {
                            if (resolvedUrl.isNotBlank()) {
                                add(com.example.data.local.StudyResourceLink(cleanTitle, resolvedUrl))
                            }
                            if (resolvedUrl.isBlank() || !JwOrgAgentSearchService.isWolJwOrgUrl(resolvedUrl)) {
                                add(
                                    com.example.data.local.StudyResourceLink(
                                        txt(
                                            "Approfondir sur wol.jw.org",
                                            "Research deeper on wol.jw.org",
                                            "Profundizar en wol.jw.org",
                                            lang
                                        ),
                                        wolLookupUrl
                                    )
                                )
                            } else {
                                add(
                                    com.example.data.local.StudyResourceLink(
                                        txt(
                                            "Bibliothèque en ligne (wol.jw.org)",
                                            "Watchtower Online Library (wol.jw.org)",
                                            "Biblioteca en Línea (wol.jw.org)",
                                            lang
                                        ),
                                        wolHome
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
                            idea = toStudyThemeIdea(src, message.mode, lang),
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
                        candidate.startsWith("Link", ignoreCase = true) ||
                        candidate.startsWith("Enlace", ignoreCase = true) ||
                        candidate.startsWith("Durée", ignoreCase = true) ||
                        candidate.startsWith("Duration", ignoreCase = true) ||
                        candidate.startsWith("Duración", ignoreCase = true) ||
                        candidate.startsWith("Tranche", ignoreCase = true) ||
                        candidate.startsWith("Age", ignoreCase = true) ||
                        candidate.startsWith("Edad", ignoreCase = true) ||
                        candidate.startsWith("Objectif", ignoreCase = true) ||
                        candidate.startsWith("Objective", ignoreCase = true) ||
                        candidate.startsWith("Objetivo", ignoreCase = true) ||
                        candidate.startsWith("Sources", ignoreCase = true) ||
                        candidate.startsWith("Fuentes", ignoreCase = true) ||
                        candidate.startsWith("Versets", ignoreCase = true) ||
                        candidate.startsWith("Scriptures", ignoreCase = true) ||
                        candidate.startsWith("Textos", ignoreCase = true) ||
                        candidate.startsWith("Activité", ignoreCase = true) ||
                        candidate.startsWith("Activity", ignoreCase = true) ||
                        candidate.startsWith("Actividad", ignoreCase = true) ||
                        candidate.startsWith("Question", ignoreCase = true) ||
                        candidate.startsWith("Pregunta", ignoreCase = true) ||
                        candidate.startsWith("Piste", ignoreCase = true) ||
                        candidate.startsWith("Synthèse", ignoreCase = true) ||
                        candidate.startsWith("Summary", ignoreCase = true) ||
                        candidate.startsWith("Resumen", ignoreCase = true) ||
                        candidate.startsWith("Rubrique", ignoreCase = true) ||
                        candidate.startsWith("Section", ignoreCase = true) ||
                        candidate.startsWith("Sección", ignoreCase = true) ||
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
