const PREFIX = 'culte_etude_daily_text_v1_';

export const SCRIPTURE_MASK_MODES = [
  { id: 'full', label: 'Complet' },
  { id: 'alternate', label: '1 mot / 2' },
  { id: 'initials', label: 'Initiales' },
  { id: 'hidden', label: 'Caché' }
];

export const DAILY_TEXT_AUDIENCES = [
  { id: 'auto', label: 'Mon profil' },
  { id: 'personal', label: 'Personnel' },
  { id: 'couple', label: 'Couple' },
  { id: 'children', label: 'Avec enfants' }
];

const TOKEN_REGEX = /([\p{L}\p{N}’'\-]+)|([^\p{L}\p{N}’'\-]+)/gu;

function inferServiceLabel(goalHours = 0, lang = 'fr') {
  const h = Number(goalHours) || 0;
  if (h >= 90) {
    return lang === 'en' ? `Special/full-time pioneer (${h}h)` : lang === 'es' ? `Precursor especial (${h} h)` : `Pionnier spécial (${h}h)`;
  }
  if (h >= 50) {
    return lang === 'en' ? `Regular pioneer (${h}h)` : lang === 'es' ? `Precursor regular (${h} h)` : `Pionnier permanent (${h}h)`;
  }
  if (h >= 15) {
    return lang === 'en' ? `Auxiliary pioneer (${h}h)` : lang === 'es' ? `Precursor auxiliar (${h} h)` : `Pionnier auxiliaire (${h}h)`;
  }
  return lang === 'en' ? 'Publisher' : lang === 'es' ? 'Publicador' : 'Proclamateur';
}

function normalizeHouseholdType(raw = 'Couple') {
  const s = String(raw || '').toLowerCase();
  if (s.includes('célib') || s.includes('celib') || s.includes('single')) {
    return s.includes('parent') || s.includes('enfant') ? 'single_parent' : 'single';
  }
  if (s.includes('famille') || s.includes('enfant') || s.includes('child') || s.includes('family')) {
    return 'couple_with_children';
  }
  return 'couple';
}

export function buildDailyTextProfileContext({
  situationProfile = null,
  audience = 'auto',
  language = 'fr'
} = {}) {
  const savedHousehold = normalizeHouseholdType(situationProfile?.householdType || 'Couple');
  const rawAges = Array.isArray(situationProfile?.childrenAges)
    ? situationProfile.childrenAges.map((n) => parseInt(n, 10)).filter((n) => Number.isFinite(n) && n >= 0 && n <= 25).sort((a, b) => a - b)
    : [];
  const serviceGoalHours = Number(situationProfile?.serviceGoalHours) || 0;
  const serviceLabel = inferServiceLabel(serviceGoalHours, language);

  let effectiveHousehold = savedHousehold;
  if (audience === 'personal') effectiveHousehold = 'single';
  else if (audience === 'couple') effectiveHousehold = 'couple';
  else if (audience === 'children') {
    effectiveHousehold = savedHousehold === 'single_parent' ? 'single_parent' : 'couple_with_children';
  }

  const effectiveAges =
    audience === 'children' || (audience === 'auto' && (effectiveHousehold === 'couple_with_children' || effectiveHousehold === 'single_parent'))
      ? rawAges
      : [];

  const householdLabels = {
    single: language === 'en' ? 'Single' : language === 'es' ? 'Soltero/a' : 'Célibataire',
    couple: language === 'en' ? 'Couple' : language === 'es' ? 'Pareja' : 'Couple',
    couple_with_children: language === 'en' ? 'Family with children' : language === 'es' ? 'Familia con hijos' : 'Famille avec enfant(s)',
    single_parent: language === 'en' ? 'Single parent' : language === 'es' ? 'Padre/madre solo' : 'Parent seul avec enfant(s)'
  };
  const baseLabel = audience === 'personal'
    ? (language === 'en' ? 'Personal / adult' : language === 'es' ? 'Personal / adulto' : 'Personnel / adulte')
    : householdLabels[effectiveHousehold] || householdLabels.couple;

  const agesUnit = language === 'en' ? 'yrs' : language === 'es' ? 'años' : 'ans';
  const agesLabel = effectiveAges.length > 0 ? ` (${effectiveAges.join(', ')} ${agesUnit})` : '';
  const servicePart = audience === 'children' ? '' : ` · ${serviceLabel}`;
  const summaryLabel = `${baseLabel}${agesLabel}${servicePart}`;
  const cacheSignature = `${audience}_${effectiveHousehold}_${serviceGoalHours}_${effectiveAges.length ? effectiveAges.join('-') : 'none'}`;

  let householdGuidance;
  if (effectiveHousehold === 'single') {
    householdGuidance = 'Single adult: focus on personal spiritual growth, work/study daily life, faithful friendships, congregation support, and personal peace.';
  } else if (effectiveHousehold === 'couple') {
    householdGuidance = 'Married couple without children: focus on marital unity, tender communication, mutual encouragement, shared worship, and supporting each other in daily decisions.';
  } else if (effectiveHousehold === 'single_parent') {
    householdGuidance = effectiveAges.length > 0
      ? `Single parent raising children aged ${effectiveAges.join(', ')} years old: be especially warm, realistic, and encouraging (balancing responsibilities while relying on Jehovah) with age-appropriate ideas for children aged ${effectiveAges.join(', ')}.`
      : 'Single parent with children: keep questions warm, encouraging, realistic for busy family life, and applicable to both parent and children.';
  } else {
    householdGuidance = effectiveAges.length > 0
      ? `Family with children aged ${effectiveAges.join(', ')} years old: tailor tone, examples, and questions to these exact ages (toddlers <6: simple visual feelings; kids 6-11: school, kindness, family habits; teens 12+: courage, peers, personal faith) while also encouraging parents.`
      : 'Couple with children: include warm, practical family moments (parents and children together at home or school) alongside adult application.';
  }

  let serviceGuidance = 'Ministry profile: Publisher (balanced pace; natural opportunities to show Christian qualities and share hope in everyday life).';
  if (serviceGoalHours >= 90) {
    serviceGuidance = `Ministry profile: Full-time special service (${serviceGoalHours}h/month; deep reliance on Jehovah, adaptability, encouraging others, and perseverance).`;
  } else if (serviceGoalHours >= 50) {
    serviceGuidance = `Ministry profile: Regular pioneer (${serviceGoalHours}h/month; enduring joy, prayerful preparation, shepherding interest, balancing rest and full-time service).`;
  } else if (serviceGoalHours >= 15) {
    serviceGuidance = `Ministry profile: Auxiliary pioneer (${serviceGoalHours}h/month; joyful zeal, time balance, trusting Jehovah in extra ministry).`;
  }

  const promptInstructions = [
    `- Household / audience: ${householdGuidance}`,
    audience !== 'children' ? `- ${serviceGuidance}` : '',
    '- Adapt the anchor phrase, memorization tip, Morning/Midday/Evening questions, reflection questions, and practical action concretely to this exact profile (do NOT stay generic).'
  ].filter(Boolean).join('\n');

  return {
    audience,
    effectiveHousehold,
    effectiveAges,
    serviceGoalHours,
    serviceLabel,
    summaryLabel,
    cacheSignature,
    promptInstructions
  };
}

export function todayIso() {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function shiftDateIso(dateIso, deltaDays) {
  const parts = String(dateIso || todayIso()).split('-').map((n) => parseInt(n, 10));
  const dt = new Date(Date.UTC(parts[0], (parts[1] || 1) - 1, (parts[2] || 1) + deltaDays));
  return dt.toISOString().split('T')[0];
}

export function buildWolDailyTextPath(dateIso = todayIso(), lang = 'fr') {
  const parts = String(dateIso || '').trim().split('-');
  const y = parseInt(parts[0], 10);
  const m = parseInt(parts[1], 10);
  const d = parseInt(parts[2], 10);
  if (!Number.isFinite(y) || !Number.isFinite(m) || !Number.isFinite(d)) {
    if (lang === 'en') return '/en/wol/h/r1/lp-e';
    if (lang === 'es') return '/es/wol/h/r4/lp-s';
    return '/fr/wol/h/r30/lp-f';
  }
  if (lang === 'en') return `/en/wol/dt/r1/lp-e/${y}/${m}/${d}`;
  if (lang === 'es') return `/es/wol/dt/r4/lp-s/${y}/${m}/${d}`;
  return `/fr/wol/dt/r30/lp-f/${y}/${m}/${d}`;
}

export function buildWolDailyTextUrl(dateIso = todayIso(), lang = 'fr') {
  return `https://wol.jw.org${buildWolDailyTextPath(dateIso, lang)}`;
}

export function splitScriptureAndReference(rawLine) {
  const trimmed = String(rawLine || '').trim();
  const match = trimmed.match(/^(.*)\(([^()]{2,45})\)[.,;:\s]*$/);
  if (!match) return { scripture: trimmed, reference: '' };
  const verse = match[1].trim().replace(/\.+$/, '').trim();
  return {
    scripture: verse || trimmed,
    reference: match[2].trim()
  };
}

function cleanHtmlText(raw) {
  return String(raw || '')
    .replace(/<script[^>]*>[\s\S]*?<\/script>/gi, ' ')
    .replace(/<style[^>]*>[\s\S]*?<\/style>/gi, ' ')
    .replace(/<br\s*\/?>/gi, '\n')
    .replace(/<[^>]+>/g, ' ')
    .replace(/&amp;/g, '&')
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'")
    .replace(/&#x27;/gi, "'")
    .replace(/&rsquo;/g, '’')
    .replace(/&lsquo;/g, '‘')
    .replace(/&ldquo;/g, '“')
    .replace(/&rdquo;/g, '”')
    .replace(/&laquo;/g, '«')
    .replace(/&raquo;/g, '»')
    .replace(/&nbsp;/g, ' ')
    .replace(/&#160;/g, ' ')
    .replace(/&#(\d+);/g, (_, code) => {
      const n = parseInt(code, 10);
      return Number.isFinite(n) ? String.fromCharCode(n) : '';
    })
    .replace(/[ \t]+/g, ' ')
    .replace(/\s+([.,;:!?])/g, '$1')
    .replace(/\n{3,}/g, '\n\n')
    .trim();
}

/**
 * Parse le HTML officiel de wol.jw.org (page texte du jour) pour extraire la date,
 * le verset thème, la référence biblique et le commentaire.
 */
export function parseDailyTextHtml(html, dateIso = todayIso(), sourceUrl = '') {
  const source = String(html || '');
  if (!source.trim()) return null;

  const themeMatch = source.match(/<p[^>]*class=["'][^"']*themeScrp[^"']*["'][^>]*>([\s\S]*?)<\/p>/i);
  if (!themeMatch) return null;

  const cleanTheme = cleanHtmlText(themeMatch[1]);
  if (cleanTheme.length < 8) return null;

  const { scripture, reference } = splitScriptureAndReference(cleanTheme);

  const headerDateMatch =
    source.match(/<header[^>]*>[\s\S]*?<h2[^>]*>([\s\S]*?)<\/h2>[\s\S]*?<\/header>/i) ||
    source.match(/<h2[^>]*>([\s\S]*?)<\/h2>/i);
  const dateLabel = headerDateMatch ? cleanHtmlText(headerDateMatch[1]) || dateIso : dateIso;

  const bodyMatch = source.match(/<div[^>]*class=["'][^"']*bodyTxt[^"']*["'][^>]*>([\s\S]*?)<\/div>/i);
  let comment = '';
  if (bodyMatch) {
    const paragraphs = [];
    const pRegex = /<p[^>]*>([\s\S]*?)<\/p>/gi;
    let m;
    while ((m = pRegex.exec(bodyMatch[1])) !== null) {
      const text = cleanHtmlText(m[1]);
      if (text && text !== cleanTheme) paragraphs.push(text);
    }
    comment = paragraphs.join('\n\n').trim();
  }

  return {
    dateIso,
    dateLabel,
    scripture: scripture || cleanTheme,
    reference,
    comment,
    sourceUrl: sourceUrl || buildWolDailyTextUrl(dateIso),
    isFromOfficialWol: true
  };
}

/**
 * Extrait intelligemment le verset, la référence et le commentaire depuis un
 * copier-coller brut provenant de wol.jw.org.
 */
export function parsePastedDailyText(rawText, dateIso = todayIso(), lang = 'fr') {
  const lines = String(rawText || '')
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter(Boolean);
  if (lines.length === 0) return null;

  let startIdx = 0;
  // Ignorer la ligne d'en-tête de date si la ligne suivante contient le verset entre parenthèses
  const firstLooksLikeDate =
    lines.length >= 2 &&
    lines[0].length <= 45 &&
    !/\(.*\)/.test(lines[0]) &&
    /(lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche|monday|tuesday|wednesday|thursday|friday|saturday|sunday|lunes|martes|miércoles|jueves|viernes|sábado|domingo|\d{1,2}\s+[a-zéûîà]+)/i.test(lines[0]);
  if (firstLooksLikeDate) startIdx = 1;

  const firstContentLine = lines[startIdx] || lines[0];
  const { scripture, reference } = splitScriptureAndReference(firstContentLine);
  const commentLines = lines.slice(startIdx + 1);
  return {
    dateIso,
    dateLabel: firstLooksLikeDate ? lines[0] : dateIso,
    scripture: scripture || firstContentLine,
    reference,
    comment: commentLines.join('\n\n').trim(),
    sourceUrl: buildWolDailyTextUrl(dateIso, lang),
    isFromOfficialWol: false
  };
}

async function fetchWithTimeout(url, timeoutMs = 6000) {
  const controller = typeof AbortController !== 'undefined' ? new AbortController() : null;
  const timer = controller ? setTimeout(() => controller.abort(), timeoutMs) : null;
  try {
    const res = await fetch(url, {
      method: 'GET',
      signal: controller?.signal,
      headers: { Accept: 'text/html,application/xhtml+xml;q=0.9,*/*;q=0.8' }
    });
    if (!res.ok) return null;
    return await res.text();
  } catch (_) {
    return null;
  } finally {
    if (timer) clearTimeout(timer);
  }
}

/**
 * Tente de récupérer le texte du jour officiel depuis wol.jw.org :
 * 1. Via /wol-proxy (Vite dev/preview ou reverse proxy local, sans CORS)
 * 2. Directement depuis wol.jw.org (si le conteneur/WebView autorise le cross-origin)
 * 3. Via allorigins.win en dernier recours (hébergement statique type GitHub Pages)
 */
export async function fetchDailyTextWeb(dateIso = todayIso(), lang = 'fr') {
  const dtPath = buildWolDailyTextPath(dateIso, lang);
  const officialUrl = `https://wol.jw.org${dtPath}`;
  const candidates = [
    { fetchUrl: `/wol-proxy${dtPath}`, sourceUrl: officialUrl, timeout: 6000 },
    { fetchUrl: officialUrl, sourceUrl: officialUrl, timeout: 5000 },
    { fetchUrl: `https://api.allorigins.win/raw?url=${encodeURIComponent(officialUrl)}`, sourceUrl: officialUrl, timeout: 5500 }
  ];

  for (const cand of candidates) {
    const html = await fetchWithTimeout(cand.fetchUrl, cand.timeout);
    if (!html) continue;
    const parsed = parseDailyTextHtml(html, dateIso, cand.sourceUrl);
    if (parsed) {
      return { ok: true, entry: parsed };
    }
  }

  return {
    ok: false,
    error: 'Chargement automatique impossible sur ce navigateur (restriction CORS de wol.jw.org). Ouvrez wol.jw.org puis utilisez « Coller en 1 clic ».'
  };
}

/**
 * Masque tout ou partie du verset pour s'entraîner à le mémoriser (rappel actif).
 */
export function maskScriptureText(text, mode = 'full') {
  const str = String(text || '');
  if (!str || mode === 'full') return str;
  if (mode === 'hidden') {
    return str.replace(/[\p{L}\p{N}]/gu, '•');
  }
  let wordIndex = 0;
  return str.replace(TOKEN_REGEX, (full, word) => {
    if (!word) return full;
    const isAlt = mode === 'alternate';
    const shouldMask = isAlt ? wordIndex % 2 === 1 : true;
    wordIndex++;
    if (!shouldMask) return word;
    if (mode === 'initials') {
      if (word.length <= 1) return word;
      return word[0] + '_'.repeat(Math.min(5, word.length - 1));
    }
    return '_'.repeat(Math.max(2, Math.min(7, word.length)));
  });
}

function readJson(key, fallback) {
  try {
    if (typeof localStorage === 'undefined') return fallback;
    const raw = localStorage.getItem(PREFIX + key);
    return raw ? JSON.parse(raw) : fallback;
  } catch (_) {
    return fallback;
  }
}

function writeJson(key, value) {
  try {
    if (typeof localStorage === 'undefined') return;
    localStorage.setItem(PREFIX + key, JSON.stringify(value));
  } catch (_) {}
}

export function loadDailyTextEntry(dateIso, lang = 'fr') {
  return readJson(`entry_${lang}_${dateIso}`, null);
}

export function saveDailyTextEntry(entry, lang = 'fr') {
  if (!entry?.dateIso) return;
  writeJson(`entry_${lang}_${entry.dateIso}`, entry);
}

export function loadDailyTextReflection(dateIso, lang = 'fr', profileSignature = 'default') {
  const scoped = readJson(`refl_${lang}_${dateIso}_${profileSignature}`, null);
  if (scoped) return scoped;
  if (profileSignature === 'default') {
    return readJson(`refl_${lang}_${dateIso}`, null);
  }
  return null;
}

export function saveDailyTextReflection(dateIso, lang = 'fr', reflection, profileSignature = 'default') {
  if (!dateIso || !reflection) return;
  writeJson(`refl_${lang}_${dateIso}_${profileSignature}`, reflection);
}

export function loadDailyTextCheckIns(dateIso) {
  return readJson(`check_${dateIso}`, { morning: false, midday: false, evening: false });
}

export function saveDailyTextCheckIns(dateIso, checkIns) {
  if (!dateIso) return;
  writeJson(`check_${dateIso}`, checkIns);
}

export function loadDailyTextNote(dateIso) {
  try {
    if (typeof localStorage === 'undefined') return '';
    return localStorage.getItem(`${PREFIX}note_${dateIso}`) || '';
  } catch (_) {
    return '';
  }
}

export function saveDailyTextNote(dateIso, note) {
  try {
    if (typeof localStorage === 'undefined') return;
    localStorage.setItem(`${PREFIX}note_${dateIso}`, String(note || ''));
  } catch (_) {}
}
