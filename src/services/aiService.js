const STORAGE_KEY = 'culte_etude_web_gemini_key';
const PRIMARY_MODEL = 'gemini-3.5-flash-lite';
const FALLBACK_MODEL = 'gemini-3.5-flash-lite';
const PRIMARY_TIMEOUT_MS = 25000;
const FALLBACK_TIMEOUT_MS = 35000;

export const JW_BASE_URLS = {
  fr: {
    site: 'https://www.jw.org/fr/',
    search: (q) => `https://www.jw.org/fr/recherche/?q=${encodeURIComponent(q || '')}`,
    wolHome: 'https://wol.jw.org/fr/wol/h/r30/lp-f',
    wolSearch: (q) => `https://wol.jw.org/fr/wol/s/r30/lp-f?q=${encodeURIComponent(q || '')}`,
    bible: 'https://www.jw.org/fr/bibliotheque/bible/nwt/livres/',
    lsf: 'https://www.jw.org/fsl/'
  },
  en: {
    site: 'https://www.jw.org/en/',
    search: (q) => `https://www.jw.org/en/search/?q=${encodeURIComponent(q || '')}`,
    wolHome: 'https://wol.jw.org/en/wol/h/r1/lp-e',
    wolSearch: (q) => `https://wol.jw.org/en/wol/s/r1/lp-e?q=${encodeURIComponent(q || '')}`,
    bible: 'https://www.jw.org/en/library/bible/nwt/books/',
    lsf: 'https://www.jw.org/en/search/?q=sign+language+bible+stories'
  },
  es: {
    site: 'https://www.jw.org/es/',
    search: (q) => `https://www.jw.org/es/busqueda/?q=${encodeURIComponent(q || '')}`,
    wolHome: 'https://wol.jw.org/es/wol/h/r4/lp-s',
    wolSearch: (q) => `https://wol.jw.org/es/wol/s/r4/lp-s?q=${encodeURIComponent(q || '')}`,
    bible: 'https://www.jw.org/es/biblioteca/biblia/nwt/libros/',
    lsf: 'https://www.jw.org/es/busqueda/?q=lengua+de+se%C3%B1as+historias+b%C3%ADblicas'
  }
};

export const PROGRAM_SCOPES = {
  '1w': { id: '1w', label: '1 semaine', sessionCount: 1, batchSize: 1 },
  '1m': { id: '1m', label: '1 mois', sessionCount: 4, batchSize: 4 },
  '3m': { id: '3m', label: '3 mois', sessionCount: 12, batchSize: 6 },
  '6m': { id: '6m', label: '6 mois', sessionCount: 26, batchSize: 7 },
  '1y': { id: '1y', label: '1 an', sessionCount: 52, batchSize: 8 }
};

export class AiNotConfiguredError extends Error {
  constructor(message = 'Aucune clé API Gemini configurée. Ajoutez-la dans Paramètres → Intelligence Artificielle.') {
    super(message);
    this.name = 'AiNotConfiguredError';
  }
}

export function bibleEditionName(lang = 'fr') {
  if (lang === 'en') return 'New World Translation of the Holy Scriptures (Study Edition)';
  if (lang === 'es') return 'La Biblia. Traducción del Nuevo Mundo (edición de estudio)';
  return 'La Bible. Traduction du monde nouveau (édition d’étude)';
}

export function divineName(lang = 'fr') {
  if (lang === 'en') return 'Jehovah';
  if (lang === 'es') return 'Jehová';
  return 'Jéhovah';
}

export function languageLabel(lang = 'fr') {
  if (lang === 'en') return 'English';
  if (lang === 'es') return 'Spanish (Español)';
  return 'French (Français)';
}

export function getStoredGeminiKey() {
  try {
    if (typeof localStorage !== 'undefined') {
      const saved = (localStorage.getItem(STORAGE_KEY) || '').trim();
      if (saved) return saved;
    }
  } catch (_) {}

  try {
    const envKey = typeof import.meta !== 'undefined' && import.meta.env
      ? String(import.meta.env.VITE_GEMINI_API_KEY || '').trim()
      : '';
    return envKey;
  } catch (_) {
    return '';
  }
}

export function hasUserLocalKey() {
  try {
    if (typeof localStorage !== 'undefined') {
      return Boolean((localStorage.getItem(STORAGE_KEY) || '').trim());
    }
  } catch (_) {}
  return false;
}

export function saveGeminiKey(key) {
  try {
    if (typeof localStorage === 'undefined') return;
    const cleaned = String(key || '').trim();
    if (cleaned) {
      localStorage.setItem(STORAGE_KEY, cleaned);
    } else {
      localStorage.removeItem(STORAGE_KEY);
    }
  } catch (_) {}
}

export function isAiConfigured() {
  return Boolean(getStoredGeminiKey());
}

/**
 * Normalise et valide une URL afin de n'autoriser que les domaines officiels jw.org et wol.jw.org.
 */
export function sanitizeJwUrl(rawUrl, fallbackTheme = '', lang = 'fr') {
  const urls = JW_BASE_URLS[lang] || JW_BASE_URLS.fr;
  const candidate = String(rawUrl || '').trim();
  if (!candidate) return urls.search(fallbackTheme);

  try {
    const parsed = new URL(candidate);
    const host = parsed.hostname.toLowerCase();
    const isHttps = parsed.protocol === 'https:';
    const isJwDomain = host === 'jw.org' || host === 'www.jw.org' || host === 'wol.jw.org';
    if (isHttps && isJwDomain) {
      return parsed.toString();
    }
  } catch (_) {}

  return urls.search(fallbackTheme);
}

/**
 * Extrait un JSON propre même si le modèle l'enveloppe dans un bloc markdown ```json.
 */
function extractJsonObject(rawText) {
  const trimmed = String(rawText || '').trim();
  if (!trimmed) throw new Error('Réponse vide du modèle IA.');

  try {
    return JSON.parse(trimmed);
  } catch (_) {
    const fenced = trimmed.match(/```(?:json)?\s*([\s\S]*?)```/i);
    if (fenced && fenced[1]) {
      return JSON.parse(fenced[1].trim());
    }
    const start = trimmed.indexOf('{');
    const end = trimmed.lastIndexOf('}');
    if (start !== -1 && end > start) {
      return JSON.parse(trimmed.slice(start, end + 1));
    }
    throw new Error('Format JSON invalide retourné par l’IA.');
  }
}

async function fetchGeminiWithTimeout({ model, apiKey, prompt, systemInstruction, responseSchema, timeoutMs }) {
  const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent?key=${encodeURIComponent(apiKey)}`;
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);

  try {
    const res = await fetch(endpoint, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      signal: controller.signal,
      body: JSON.stringify({
        system_instruction: {
          parts: [{ text: systemInstruction }]
        },
        contents: [
          {
            role: 'user',
            parts: [{ text: prompt }]
          }
        ],
        generationConfig: {
          temperature: 0.6,
          responseMimeType: 'application/json',
          responseSchema
        }
      })
    });

    if (!res.ok) {
      let detail = '';
      try {
        const errJson = await res.json();
        detail = errJson?.error?.message || '';
      } catch (_) {}
      const err = new Error(
        res.status === 400 || res.status === 403
          ? `Clé API Gemini invalide ou accès refusé (${res.status}).${detail ? ` ${detail}` : ''}`
          : `Erreur du service IA (${res.status}).${detail ? ` ${detail}` : ''}`
      );
      err.status = res.status;
      throw err;
    }

    const data = await res.json();
    const text = data?.candidates?.[0]?.content?.parts
      ?.map((p) => p?.text || '')
      .join('')
      .trim();

    if (!text) {
      const reason = data?.candidates?.[0]?.finishReason || 'réponse vide';
      throw new Error(`Le modèle IA n’a retourné aucun contenu (${reason}).`);
    }

    return text;
  } finally {
    clearTimeout(timer);
  }
}

async function callGeminiStructured({ prompt, systemInstruction, responseSchema }) {
  const apiKey = getStoredGeminiKey();
  if (!apiKey) {
    throw new AiNotConfiguredError();
  }

  try {
    return await fetchGeminiWithTimeout({
      model: PRIMARY_MODEL,
      apiKey,
      prompt,
      systemInstruction,
      responseSchema,
      timeoutMs: PRIMARY_TIMEOUT_MS
    });
  } catch (err) {
    const status = err?.status;
    const isTransient = err?.name === 'AbortError' || status === 429 || status === 503 || status === 504;
    if (!isTransient) throw err;

    return await fetchGeminiWithTimeout({
      model: FALLBACK_MODEL,
      apiKey,
      prompt,
      systemInstruction,
      responseSchema,
      timeoutMs: FALLBACK_TIMEOUT_MS
    });
  }
}

function strictJwSystemInstruction(lang = 'fr') {
  const urls = JW_BASE_URLS[lang] || JW_BASE_URLS.fr;
  const bible = bibleEditionName(lang);
  const name = divineName(lang);
  return [
    `You are an assistant for Jehovah's Witnesses helping organize Family Worship and Personal Study.`,
    `Respond strictly in ${languageLabel(lang)}.`,
    `STRICT SOURCE REQUIREMENT: Base all themes, biblical facts, study materials, activities, and stories EXCLUSIVELY on official Jehovah's Witnesses publications available on ${urls.site} and ${urls.wolHome}.`,
    `Never reference third-party commentaries, non-JW websites, apocrypha, or secular religious sources.`,
    `STRICT BIBLE EDITION: Use exclusively "${bible}" and always use God's personal name "${name}".`,
    `Every suggested URL MUST start with https://www.jw.org/ or https://wol.jw.org/. If unsure of a deep link, provide a valid search URL on ${urls.site} or ${urls.wolHome}.`,
    `Always return valid JSON matching the requested schema.`
  ].join('\n');
}

// =====================================================================
// 1. PARSEURS PURS (testables dans Node sans réseau)
// =====================================================================

export function parseProgramSessionsJson(rawText, lang = 'fr', startOffset = 0) {
  const parsed = typeof rawText === 'string' ? extractJsonObject(rawText) : rawText;
  const list = Array.isArray(parsed?.sessions) ? parsed.sessions : [];
  if (list.length === 0) {
    throw new Error('Aucune séance générée dans la réponse IA.');
  }

  return list.map((item, idx) => {
    const theme = String(item?.theme || '').trim() || `Thème d’étude ${startOffset + idx + 1}`;
    const rawWeek = Number.isInteger(item?.weekOffset) ? item.weekOffset : startOffset + idx;
    const extraUrls = Array.isArray(item?.extraUrls)
      ? item.extraUrls
          .map((u) => sanitizeJwUrl(u, theme, lang))
          .filter((u, i, arr) => arr.indexOf(u) === i)
      : [];

    return {
      weekOffset: rawWeek >= startOffset ? rawWeek : startOffset + idx,
      category: String(item?.category || 'Étude biblique').trim(),
      theme,
      references: String(item?.references || '').trim(),
      materials: String(item?.materials || '').trim(),
      studyPlan: String(item?.studyPlan || '').trim(),
      primaryUrl: sanitizeJwUrl(item?.primaryUrl, theme, lang),
      extraUrls
    };
  });
}

export function parseFunActivitiesJson(rawText) {
  const parsed = typeof rawText === 'string' ? extractJsonObject(rawText) : rawText;
  const list = Array.isArray(parsed?.activities) ? parsed.activities : [];
  if (list.length === 0) {
    throw new Error('Aucune activité pratique générée.');
  }

  return list.slice(0, 6).map((item, idx) => ({
    title: String(item?.title || `Activité ${idx + 1}`).trim(),
    type: String(item?.type || 'Jeu').trim(),
    durationMinutes: Math.max(5, Math.min(90, Number(item?.durationMinutes) || 15)),
    ageGroup: String(item?.ageGroup || 'Toute la famille').trim(),
    materials: String(item?.materials || '').trim(),
    steps: Array.isArray(item?.steps)
      ? item.steps.map((s) => String(s || '').trim()).filter(Boolean)
      : [],
    spiritualTakeaway: String(item?.spiritualTakeaway || '').trim()
  }));
}

export function parseStorySuggestionsJson(rawText) {
  const parsed = typeof rawText === 'string' ? extractJsonObject(rawText) : rawText;
  const list = Array.isArray(parsed?.stories) ? parsed.stories : [];
  if (list.length === 0) {
    throw new Error('Aucune histoire biblique proposée.');
  }

  return list.slice(0, 6).map((item, idx) => ({
    title: String(item?.title || `Histoire ${idx + 1}`).trim(),
    bibleReference: String(item?.bibleReference || '').trim(),
    summary: String(item?.summary || '').trim(),
    lesson: String(item?.lesson || '').trim(),
    estimatedMinutes: Math.max(2, Math.min(30, Number(item?.estimatedMinutes) || 5)),
    sourceReference: String(item?.sourceReference || '').trim()
  }));
}

export function parseAdaptedStoryJson(rawText) {
  const parsed = typeof rawText === 'string' ? extractJsonObject(rawText) : rawText;
  const paragraphs = Array.isArray(parsed?.paragraphs)
    ? parsed.paragraphs.map((p) => String(p || '').trim()).filter(Boolean)
    : [];

  if (paragraphs.length === 0) {
    throw new Error('Le récit adapté est vide.');
  }

  return {
    title: String(parsed?.title || 'Histoire biblique').trim(),
    bibleReference: String(parsed?.bibleReference || '').trim(),
    ageLabel: String(parsed?.ageLabel || '').trim(),
    readAloudMinutes: Math.max(2, Math.min(30, Number(parsed?.readAloudMinutes) || 5)),
    paragraphs,
    parentTip: String(parsed?.parentTip || '').trim(),
    discussionQuestions: Array.isArray(parsed?.discussionQuestions)
      ? parsed.discussionQuestions.map((q) => String(q || '').trim()).filter(Boolean)
      : [],
    spiritualLesson: String(parsed?.spiritualLesson || '').trim(),
    closingThought: String(parsed?.closingThought || '').trim(),
    sourceReference: String(parsed?.sourceReference || '').trim()
  };
}

// =====================================================================
// 2. SCHÉMAS JSON GEMINI
// =====================================================================

const PROGRAM_SCHEMA = {
  type: 'object',
  properties: {
    sessions: {
      type: 'array',
      items: {
        type: 'object',
        properties: {
          weekOffset: { type: 'integer' },
          category: { type: 'string' },
          theme: { type: 'string' },
          references: { type: 'string' },
          materials: { type: 'string' },
          studyPlan: { type: 'string' },
          primaryUrl: { type: 'string' },
          extraUrls: { type: 'array', items: { type: 'string' } }
        },
        required: ['weekOffset', 'category', 'theme', 'references', 'materials', 'studyPlan', 'primaryUrl']
      }
    }
  },
  required: ['sessions']
};

const ACTIVITIES_SCHEMA = {
  type: 'object',
  properties: {
    activities: {
      type: 'array',
      items: {
        type: 'object',
        properties: {
          title: { type: 'string' },
          type: { type: 'string' },
          durationMinutes: { type: 'integer' },
          ageGroup: { type: 'string' },
          materials: { type: 'string' },
          steps: { type: 'array', items: { type: 'string' } },
          spiritualTakeaway: { type: 'string' }
        },
        required: ['title', 'type', 'durationMinutes', 'ageGroup', 'steps', 'spiritualTakeaway']
      }
    }
  },
  required: ['activities']
};

const STORY_SUGGESTIONS_SCHEMA = {
  type: 'object',
  properties: {
    stories: {
      type: 'array',
      items: {
        type: 'object',
        properties: {
          title: { type: 'string' },
          bibleReference: { type: 'string' },
          summary: { type: 'string' },
          lesson: { type: 'string' },
          estimatedMinutes: { type: 'integer' },
          sourceReference: { type: 'string' }
        },
        required: ['title', 'bibleReference', 'summary', 'lesson', 'estimatedMinutes']
      }
    }
  },
  required: ['stories']
};

const ADAPTED_STORY_SCHEMA = {
  type: 'object',
  properties: {
    title: { type: 'string' },
    bibleReference: { type: 'string' },
    ageLabel: { type: 'string' },
    readAloudMinutes: { type: 'integer' },
    paragraphs: { type: 'array', items: { type: 'string' } },
    parentTip: { type: 'string' },
    discussionQuestions: { type: 'array', items: { type: 'string' } },
    spiritualLesson: { type: 'string' },
    closingThought: { type: 'string' },
    sourceReference: { type: 'string' }
  },
  required: ['title', 'bibleReference', 'ageLabel', 'readAloudMinutes', 'paragraphs', 'discussionQuestions', 'spiritualLesson']
};

// =====================================================================
// 3. APPELS MÉTIER GEMINI
// =====================================================================

function buildSituationSummary(situationProfile, isFamily) {
  const household = situationProfile?.householdType || (isFamily ? 'Couple' : 'Individuel');
  const ages = Array.isArray(situationProfile?.childrenAges) ? situationProfile.childrenAges : [];
  const duration = isFamily
    ? (situationProfile?.familyDurationMin || 60)
    : (situationProfile?.personalDurationMin || 45);
  const agesText = ages.length > 0 ? `Children ages: ${ages.join(', ')} years old.` : 'No children ages specified.';
  return `Household: ${household}. Session duration: ${duration} min/week. ${agesText}`;
}

export async function generateStudyProgram({
  profileType = 'family',
  scope = '1m',
  specificNeeds = '',
  situationProfile = {},
  language = 'fr',
  onProgress
}) {
  const isFamily = profileType === 'family';
  const cfg = PROGRAM_SCOPES[scope] || PROGRAM_SCOPES['1m'];
  const urls = JW_BASE_URLS[language] || JW_BASE_URLS.fr;
  const totalSessions = cfg.sessionCount;
  const batchSize = cfg.batchSize;
  const results = [];
  const priorThemes = [];

  for (let start = 0; start < totalSessions; start += batchSize) {
    const count = Math.min(batchSize, totalSessions - start);
    const end = start + count - 1;
    onProgress?.({ current: start, total: totalSessions, label: `Génération des semaines ${start + 1} à ${end + 1} sur ${totalSessions}…` });

    const avoidNote = priorThemes.length > 0
      ? `Avoid repeating these already planned themes: ${priorThemes.slice(-18).join('; ')}.`
      : '';

    const prompt = [
      `Create exactly ${count} weekly study sessions (weekOffset from ${start} to ${end} inclusive) for ${isFamily ? 'Family Worship (Culte familial)' : 'Personal Study (Étude individuelle)'}.`,
      `Overall program horizon: ${cfg.label} (${totalSessions} weeks total).`,
      buildSituationSummary(situationProfile, isFamily),
      specificNeeds.trim() ? `Specific family/personal needs and requested themes: ${specificNeeds.trim()}` : '',
      avoidNote,
      `For each session include:`,
      `- weekOffset: integer from ${start} to ${end}`,
      `- category: short category (e.g., "Connaissances", "Famille", "Qualités chrétiennes", "Ministère", "Histoire biblique", "Méditer et appliquer")`,
      `- theme: clear engaging title`,
      `- references: Bible verses strictly from "${bibleEditionName(language)}"`,
      `- materials: official JW publications references from ${urls.site} or ${urls.wolHome} (e.g., Watchtower, Awake!, brochures, videos, lfb, w, g, cl, bt, rr, etc.)`,
      `- studyPlan: practical bullet-like steps adapted to the duration and ages`,
      `- primaryUrl: valid https://www.jw.org/... or https://wol.jw.org/... link (prefer official search URL if exact article slug is uncertain)`,
      `- extraUrls: optional array of 0-2 additional jw.org or wol.jw.org URLs.`
    ].filter(Boolean).join('\n');

    const rawText = await callGeminiStructured({
      prompt,
      systemInstruction: strictJwSystemInstruction(language),
      responseSchema: PROGRAM_SCHEMA
    });

    const batch = parseProgramSessionsJson(rawText, language, start);
    batch.forEach((s) => {
      results.push(s);
      priorThemes.push(s.theme);
    });
  }

  onProgress?.({ current: totalSessions, total: totalSessions, label: `${results.length} séance(s) prête(s).` });
  return results.slice(0, totalSessions);
}

export async function suggestFunActivities({
  theme,
  references = '',
  contextNotes = '',
  audience = 'Auto',
  childrenAges = [],
  isFamily = true,
  extraPreference = '',
  language = 'fr'
}) {
  const agesText = Array.isArray(childrenAges) && childrenAges.length > 0
    ? `Children ages in household: ${childrenAges.join(', ')} years old.`
    : '';

  const prompt = [
    `Propose exactly 4 fun, practical, hands-on learning activities ("apprendre en s'amusant") for the following study theme.`,
    `Theme: ${theme}`,
    references ? `Bible references (${bibleEditionName(language)}): ${references}` : '',
    contextNotes ? `Study context / notes: ${contextNotes}` : '',
    `Context: ${isFamily ? 'Family Worship' : 'Personal Study'}.`,
    `Target audience: ${audience}. ${agesText}`,
    extraPreference.trim() ? `Extra preference: ${extraPreference.trim()}` : '',
    `Make the activities concrete, joyful, easy to prepare at home with everyday items, respectful of Jehovah's Witnesses teachings and strictly aligned with ${JW_BASE_URLS[language]?.site || JW_BASE_URLS.fr.site} and ${JW_BASE_URLS[language]?.wolHome || JW_BASE_URLS.fr.wolHome}.`,
    `For each activity specify: title, type (Jeu, Bricolage, Mise en scène, Quiz, Défi, Observation…), durationMinutes (5-60), ageGroup, materials, steps (3-5 short actionable steps), and spiritualTakeaway.`
  ].filter(Boolean).join('\n');

  const rawText = await callGeminiStructured({
    prompt,
    systemInstruction: strictJwSystemInstruction(language),
    responseSchema: ACTIVITIES_SCHEMA
  });

  return parseFunActivitiesJson(rawText);
}

export async function suggestBibleStories({
  passageOrTheme = '',
  audience = '5-7 ans',
  childrenAges = [],
  language = 'fr'
}) {
  const urls = JW_BASE_URLS[language] || JW_BASE_URLS.fr;
  const agesText = Array.isArray(childrenAges) && childrenAges.length > 0
    ? `Children ages in household: ${childrenAges.join(', ')} years old.`
    : '';

  const prompt = [
    `Suggest exactly 4 authentic Bible stories from "${bibleEditionName(language)}" suitable for read-aloud family reading.`,
    passageOrTheme.trim() ? `Focus on topic/passage: "${passageOrTheme.trim()}"` : 'Offer a varied selection of uplifting Bible accounts.',
    `Target audience: ${audience}. ${agesText}`,
    `Strictly ground every story in official Jehovah's Witnesses publications on ${urls.site} and ${urls.wolHome} (for example: "Écoute le grand Enseignant" / "Les leçons de la Bible" / "Histoires bibliques" / lfb, my, lr, ia, jy).`,
    `For each story return: title, bibleReference, summary (2 clear sentences), lesson (1 spiritual takeaway honoring ${divineName(language)}), estimatedMinutes (3-12), and sourceReference (official JW publication reference where to read more on jw.org/wol.jw.org).`
  ].filter(Boolean).join('\n');

  const rawText = await callGeminiStructured({
    prompt,
    systemInstruction: strictJwSystemInstruction(language),
    responseSchema: STORY_SUGGESTIONS_SCHEMA
  });

  return parseStorySuggestionsJson(rawText);
}

export async function adaptBibleStory({
  title,
  bibleReference = '',
  audience = '5-7 ans',
  tone = 'Chaleureux',
  childrenAges = [],
  extraInstruction = '',
  simplifiedForDyslexia = false,
  language = 'fr'
}) {
  const urls = JW_BASE_URLS[language] || JW_BASE_URLS.fr;
  const agesText = Array.isArray(childrenAges) && childrenAges.length > 0
    ? `Children ages in household: ${childrenAges.join(', ')} years old.`
    : '';

  const dyslexiaInstruction = simplifiedForDyslexia
    ? [
        `DYSLEXIA-FRIENDLY SIMPLIFIED MODE IS ENABLED:`,
        `- Use very short, clear sentences (max 10-12 words per sentence).`,
        `- Use simple, everyday vocabulary and avoid complex subordinate clauses or rare words.`,
        `- Break the story into 5-7 short, well-spaced paragraphs (2-3 sentences each) ideal for alternating blue/red syllable reading.`,
        `- Keep every biblical detail faithful to "${bibleEditionName(language)}".`
      ].join('\n')
    : `Break the story into 4-6 engaging paragraphs suitable for reading aloud to the target audience.`;

  const prompt = [
    `Adapt the following authentic Bible account for read-aloud storytelling.`,
    `Title: ${title}`,
    bibleReference ? `Bible reference: ${bibleReference}` : '',
    `Target audience: ${audience}. ${agesText}`,
    `Reading tone: ${tone}.`,
    extraInstruction.trim() ? `Extra parent instruction: ${extraInstruction.trim()}` : '',
    dyslexiaInstruction,
    `Strictly adhere to official Jehovah's Witnesses understanding from ${urls.site} and ${urls.wolHome}, and quote/reference "${bibleEditionName(language)}" using God's name "${divineName(language)}".`,
    `Also include: parentTip (practical tip for reading aloud), discussionQuestions (2-4 gentle questions for the child), spiritualLesson (key takeaway), closingThought (short encouraging conclusion), and sourceReference (official JW publication reference).`
  ].filter(Boolean).join('\n');

  const rawText = await callGeminiStructured({
    prompt,
    systemInstruction: strictJwSystemInstruction(language),
    responseSchema: ADAPTED_STORY_SCHEMA
  });

  return parseAdaptedStoryJson(rawText);
}

export function formatStoryForNotes(story, lang = 'fr') {
  const lines = [
    `📖 Histoire biblique : ${story.title}${story.bibleReference ? ` (${story.bibleReference})` : ''}`,
    `Source : jw.org / wol.jw.org · ${bibleEditionName(lang)}`
  ];
  if (story.sourceReference) lines.push(`Référence : ${story.sourceReference}`);
  lines.push('');
  if (Array.isArray(story.paragraphs)) {
    lines.push(...story.paragraphs.map((p) => `${p}\n`));
  }
  if (story.spiritualLesson) lines.push(`Leçon spirituelle : ${story.spiritualLesson}`);
  if (Array.isArray(story.discussionQuestions) && story.discussionQuestions.length > 0) {
    lines.push('', 'Questions de discussion :');
    story.discussionQuestions.forEach((q) => lines.push(`- ${q}`));
  }
  return lines.join('\n').trim();
}

export function formatActivitiesForNotes(theme, activities) {
  const lines = [`🎲 Activités pratiques : ${theme}`, ''];
  activities.forEach((act, idx) => {
    lines.push(`${idx + 1}. ${act.title} (${act.type} · ${act.durationMinutes} min · ${act.ageGroup})`);
    if (act.materials) lines.push(`   Matériel : ${act.materials}`);
    if (act.steps?.length) {
      act.steps.forEach((s, si) => lines.push(`   ${si + 1}) ${s}`));
    }
    if (act.spiritualTakeaway) lines.push(`   À retenir : ${act.spiritualTakeaway}`);
    lines.push('');
  });
  return lines.join('\n').trim();
}

const DAILY_TEXT_REFLECTION_SCHEMA = {
  type: 'object',
  properties: {
    keyPhrase: { type: 'string' },
    memoryTip: { type: 'string' },
    morningQuestion: { type: 'string' },
    middayQuestion: { type: 'string' },
    eveningQuestion: { type: 'string' },
    reflectionQuestions: { type: 'array', items: { type: 'string' } },
    practicalAction: { type: 'string' },
    adaptedForProfile: { type: 'string' },
    sourceNote: { type: 'string' }
  },
  required: [
    'keyPhrase',
    'memoryTip',
    'morningQuestion',
    'middayQuestion',
    'eveningQuestion',
    'reflectionQuestions',
    'practicalAction'
  ]
};

export function parseDailyTextReflectionsJson(rawText, lang = 'fr', fallbackProfileLabel = '') {
  const parsed = typeof rawText === 'string' ? extractJsonObject(rawText) : rawText;
  const questions = Array.isArray(parsed?.reflectionQuestions)
    ? parsed.reflectionQuestions.map((q) => String(q || '').trim()).filter(Boolean)
    : [];
  const keyPhrase = String(parsed?.keyPhrase || '').trim();
  const morningQuestion = String(parsed?.morningQuestion || '').trim();
  if (!keyPhrase && questions.length === 0 && !morningQuestion) {
    throw new Error('Aucune question de réflexion générée.');
  }

  return {
    keyPhrase,
    memoryTip: String(parsed?.memoryTip || '').trim(),
    morningQuestion,
    middayQuestion: String(parsed?.middayQuestion || '').trim(),
    eveningQuestion: String(parsed?.eveningQuestion || '').trim(),
    reflectionQuestions: questions.slice(0, 5),
    practicalAction: String(parsed?.practicalAction || '').trim(),
    adaptedForProfile: String(parsed?.adaptedForProfile || fallbackProfileLabel || '').trim(),
    sourceNote: String(parsed?.sourceNote || `jw.org / wol.jw.org · ${bibleEditionName(lang)}`).trim()
  };
}

export async function generateDailyTextReflections({
  dateLabel = '',
  scripture,
  reference = '',
  comment = '',
  profileContext = null,
  language = 'fr'
}) {
  const cleanScripture = String(scripture || '').trim();
  if (!cleanScripture) {
    throw new Error('Saisissez d’abord le verset du jour.');
  }
  const urls = JW_BASE_URLS[language] || JW_BASE_URLS.fr;
  const profileSummary = profileContext?.summaryLabel || '';
  const profileBlock = profileContext?.promptInstructions
    ? [
        'USER PROFILE ADAPTATION (MANDATORY):',
        profileSummary ? `Profile label: ${profileSummary}` : '',
        profileContext.promptInstructions
      ].filter(Boolean).join('\n')
    : '';

  const prompt = [
    `Help a Jehovah's Witness memorize and meditate on the Daily Text throughout the day.`,
    dateLabel ? `Date: ${dateLabel}` : '',
    `Scripture: "${cleanScripture}"`,
    reference ? `Reference: ${reference}` : '',
    comment ? `Commentary:\n${comment.slice(0, 1800)}` : '',
    profileBlock,
    `Strictly ground all reflection ideas in official Jehovah's Witnesses publications on ${urls.site} and ${urls.wolHome}.`,
    `Use exclusively "${bibleEditionName(language)}" and God's personal name "${divineName(language)}".`,
    `Provide: keyPhrase (max 10 words anchor phrase tailored to this profile), memoryTip (practical memorization tip tailored to this profile), morningQuestion, middayQuestion, eveningQuestion, reflectionQuestions (3-4 open-ended questions tailored to this profile), practicalAction (1 concrete step for today tailored to this profile), adaptedForProfile ("${profileSummary}"), and sourceNote.`
  ].filter(Boolean).join('\n\n');

  const rawText = await callGeminiStructured({
    prompt,
    systemInstruction: strictJwSystemInstruction(language),
    responseSchema: DAILY_TEXT_REFLECTION_SCHEMA
  });

  return parseDailyTextReflectionsJson(rawText, language, profileSummary);
}

