import {
  getMonthIndex,
  getMonthRawSessions,
  getDisplayedMonthRange,
  getSessionDate,
  getSessionSundayDate,
  getSessionId,
  getBibleReadingsForOrder,
  getReadingDate,
  getWeeklyBibleReadings,
  getJwSearchUrl
} from './programEngine.js';

export const AGENDA_PREFS_KEY = 'culte_etude_agenda_prefs_v1';

export const DEFAULT_AGENDA_PREFS = {
  familyDayOffset: 4, // 0=Lundi .. 4=Vendredi .. 6=Dimanche
  familyTime: '19:30',
  personalDayOffset: 6, // Dimanche
  personalTime: '18:00'
};

export const WEEKDAY_OPTIONS = [
  { value: 0, label: 'Lundi', short: 'Lun' },
  { value: 1, label: 'Mardi', short: 'Mar' },
  { value: 2, label: 'Mercredi', short: 'Mer' },
  { value: 3, label: 'Jeudi', short: 'Jeu' },
  { value: 4, label: 'Vendredi', short: 'Ven' },
  { value: 5, label: 'Samedi', short: 'Sam' },
  { value: 6, label: 'Dimanche', short: 'Dim' }
];

export function loadAgendaPrefs() {
  try {
    if (typeof localStorage === 'undefined') return { ...DEFAULT_AGENDA_PREFS };
    const raw = localStorage.getItem(AGENDA_PREFS_KEY);
    if (!raw) return { ...DEFAULT_AGENDA_PREFS };
    const parsed = JSON.parse(raw);
    return {
      familyDayOffset: clampInt(parsed.familyDayOffset, 0, 6, DEFAULT_AGENDA_PREFS.familyDayOffset),
      familyTime: isValidTime(parsed.familyTime) ? parsed.familyTime : DEFAULT_AGENDA_PREFS.familyTime,
      personalDayOffset: clampInt(parsed.personalDayOffset, 0, 6, DEFAULT_AGENDA_PREFS.personalDayOffset),
      personalTime: isValidTime(parsed.personalTime) ? parsed.personalTime : DEFAULT_AGENDA_PREFS.personalTime
    };
  } catch (_) {
    return { ...DEFAULT_AGENDA_PREFS };
  }
}

export function saveAgendaPrefs(prefs) {
  try {
    if (typeof localStorage === 'undefined') return;
    localStorage.setItem(AGENDA_PREFS_KEY, JSON.stringify(prefs));
  } catch (_) {}
}

function clampInt(val, min, max, fallback) {
  const n = Number(val);
  if (!Number.isInteger(n) || n < min || n > max) return fallback;
  return n;
}

function isValidTime(str) {
  return typeof str === 'string' && /^([01]\d|2[0-3]):[0-5]\d$/.test(str);
}

/**
 * Ajoute N jours à une date ISO YYYY-MM-DD (en UTC pour éviter les décalages DST).
 */
export function addDaysIso(isoDate, days) {
  const [y, m, d] = String(isoDate).split('-').map((n) => parseInt(n, 10));
  const dt = new Date(Date.UTC(y, m - 1, d + days));
  return dt.toISOString().split('T')[0];
}

/**
 * Calcule date/heure de fin (YYYY-MM-DD, HH:mm) à partir de la date/heure de début et durée en minutes.
 */
export function computeEndDateTime(dateIso, timeStr, durationMin = 60) {
  const [y, m, d] = String(dateIso).split('-').map((n) => parseInt(n, 10));
  const [hh, mm] = String(timeStr || '19:30').split(':').map((n) => parseInt(n, 10));
  const start = new Date(Date.UTC(y, m - 1, d, hh, mm, 0));
  const end = new Date(start.getTime() + Math.max(15, Number(durationMin) || 60) * 60000);
  return {
    endDateIso: end.toISOString().split('T')[0],
    endTime: `${String(end.getUTCHours()).padStart(2, '0')}:${String(end.getUTCMinutes()).padStart(2, '0')}`
  };
}

/**
 * Format Google Calendar / ICS "floating" local datetime: YYYYMMDDTHHmmss
 */
export function toCompactDateTime(dateIso, timeStr) {
  const d = String(dateIso).replace(/-/g, '');
  const t = String(timeStr || '19:30').replace(/:/g, '');
  return `${d}T${t}00`;
}

/**
 * Construit les lectures bibliques datées pour un profil.
 */
function buildBibleReadingsForProfile(profileState) {
  const b = profileState?.b || {};
  const order = b.o ?? 0;
  const duration = b.d ?? 364;
  const start = b.s || new Date().toISOString().split('T')[0];
  const ranks = b.rank || [1, 2, 3, 4, 5, 6, 7, 8, 9, 10];
  return getBibleReadingsForOrder(order, ranks).map((g, k) => ({
    ...g,
    date: getReadingDate(start, k, duration)
  }));
}

/**
 * Génère la liste unifiée et triée des séances (culte familial + étude individuelle)
 * sur une plage d'indices de mois [startMonthIndex, endMonthIndex].
 */
export function buildAgendaSessions({
  familyProfile,
  personalProfile,
  situationProfile = {},
  prefs = DEFAULT_AGENDA_PREFS,
  startMonthIndex,
  endMonthIndex,
  includeFamily = true,
  includePersonal = true
}) {
  const now = new Date();
  const range = getDisplayedMonthRange(now, true);
  const startM = Number.isInteger(startMonthIndex) ? Math.max(0, startMonthIndex) : Math.max(0, getMonthIndex(now.getUTCFullYear(), now.getUTCMonth()));
  const endM = Number.isInteger(endMonthIndex) ? Math.max(startM, endMonthIndex) : range.maxMonthIndex;

  const familyBible = includeFamily ? buildBibleReadingsForProfile(familyProfile) : [];
  const personalBible = includePersonal ? buildBibleReadingsForProfile(personalProfile) : [];

  const events = [];

  for (let mIdx = startM; mIdx <= endM; mIdx++) {
    if (includeFamily) {
      const rawMonth = getMonthRawSessions(mIdx, 'family');
      rawMonth.sessions.forEach((rawSess) => {
        const sId = getSessionId(mIdx, rawSess.week);
        const mondayDate = getSessionDate(rawMonth.year, rawMonth.month, rawSess.week);
        const sundayDate = getSessionSundayDate(rawMonth.year, rawMonth.month, rawSess.week);
        const eventDate = addDaysIso(mondayDate, clampInt(prefs.familyDayOffset, 0, 6, 4));
        const override = familyProfile?.ov?.[sId];
        const theme = override ? override.t : rawSess.theme;
        const references = override ? override.r : rawSess.references;
        const durationMin = Number(situationProfile?.familyDurationMin) || 60;
        const { endDateIso, endTime } = computeEndDateTime(eventDate, prefs.familyTime, durationMin);

        events.push({
          key: `family:${sId}`,
          profile: 'family',
          profileLabel: 'Culte familial',
          sessionId: sId,
          monthIndex: mIdx,
          year: rawMonth.year,
          month: rawMonth.month,
          week: rawSess.week,
          mondayDate,
          sundayDate,
          dateIso: eventDate,
          startTime: prefs.familyTime,
          endDateIso,
          endTime,
          durationMin,
          title: `Culte familial : ${theme}`,
          theme,
          references: references || '',
          objective: rawSess.objective || '',
          note: familyProfile?.notes?.[sId] || '',
          resource: familyProfile?.res?.[sId] || '',
          weeklyBible: getWeeklyBibleReadings(familyBible, mondayDate, sundayDate) || '',
          isDone: Boolean(familyProfile?.done?.[sId]),
          isCustom: Boolean(override),
          jwUrl: getJwSearchUrl(theme),
          wolUrl: `https://wol.jw.org/fr/wol/s/r30/lp-f?q=${encodeURIComponent(theme || '')}`
        });
      });
    }

    if (includePersonal) {
      const rawMonth = getMonthRawSessions(mIdx, 'personal');
      rawMonth.sessions.forEach((rawSess) => {
        const sId = getSessionId(mIdx, rawSess.week);
        const mondayDate = getSessionDate(rawMonth.year, rawMonth.month, rawSess.week);
        const sundayDate = getSessionSundayDate(rawMonth.year, rawMonth.month, rawSess.week);
        const eventDate = addDaysIso(mondayDate, clampInt(prefs.personalDayOffset, 0, 6, 6));
        const override = personalProfile?.ov?.[sId];
        const theme = override ? override.t : rawSess.theme;
        const references = override ? override.r : rawSess.references;
        const durationMin = Number(situationProfile?.personalDurationMin) || 45;
        const { endDateIso, endTime } = computeEndDateTime(eventDate, prefs.personalTime, durationMin);

        events.push({
          key: `personal:${sId}`,
          profile: 'personal',
          profileLabel: 'Étude individuelle',
          sessionId: sId,
          monthIndex: mIdx,
          year: rawMonth.year,
          month: rawMonth.month,
          week: rawSess.week,
          mondayDate,
          sundayDate,
          dateIso: eventDate,
          startTime: prefs.personalTime,
          endDateIso,
          endTime,
          durationMin,
          title: `Étude perso : ${theme}`,
          theme,
          references: references || '',
          objective: rawSess.objective || '',
          note: personalProfile?.notes?.[sId] || '',
          resource: personalProfile?.res?.[sId] || '',
          weeklyBible: getWeeklyBibleReadings(personalBible, mondayDate, sundayDate) || '',
          isDone: Boolean(personalProfile?.done?.[sId]),
          isCustom: Boolean(override),
          jwUrl: getJwSearchUrl(theme),
          wolUrl: `https://wol.jw.org/fr/wol/s/r30/lp-f?q=${encodeURIComponent(theme || '')}`
        });
      });
    }
  }

  events.sort((a, b) => {
    const keyA = `${a.dateIso}T${a.startTime}`;
    const keyB = `${b.dateIso}T${b.startTime}`;
    if (keyA !== keyB) return keyA.localeCompare(keyB);
    return a.profile.localeCompare(b.profile);
  });

  return events;
}

/**
 * Construit le texte descriptif enrichi pour Google Agenda / .ics.
 */
export function buildEventDescription(event) {
  const lines = [];
  if (event.objective) lines.push(`Objectif : ${event.objective}`);
  if (event.references) lines.push(`Références : ${event.references}`);
  if (event.weeklyBible) lines.push(`Lecture biblique de la semaine : ${event.weeklyBible}`);
  if (event.resource) lines.push(`Article choisi : ${event.resource}`);
  if (event.note) lines.push(`Notes :\n${event.note}`);
  lines.push('');
  lines.push(`Recherche jw.org : ${event.jwUrl}`);
  lines.push(`Recherche wol.jw.org : ${event.wolUrl}`);
  lines.push('Bible : La Bible. Traduction du monde nouveau (édition d’étude)');
  return lines.join('\n').trim();
}

/**
 * Génère un lien direct officiel "Ajouter à Google Agenda" (sans OAuth requis).
 */
export function buildGoogleCalendarUrl(event) {
  const start = toCompactDateTime(event.dateIso, event.startTime);
  const end = toCompactDateTime(event.endDateIso, event.endTime);
  const params = new URLSearchParams({
    action: 'TEMPLATE',
    text: event.title || event.theme,
    dates: `${start}/${end}`,
    details: buildEventDescription(event),
    location: event.profile === 'family' ? 'À la maison (Culte familial)' : 'Étude individuelle'
  });
  return `https://calendar.google.com/calendar/render?${params.toString()}`;
}

/**
 * Échappe un texte selon la spécification RFC 5545 (.ics).
 */
export function escapeIcsText(value) {
  return String(value || '')
    .replace(/\\/g, '\\\\')
    .replace(/\r\n|\r|\n/g, '\\n')
    .replace(/;/g, '\\;')
    .replace(/,/g, '\\,');
}

/**
 * Génère le contenu RFC 5545 (.ics) complet pour une ou plusieurs séances.
 */
export function buildIcsContent(events, calendarName = 'Culte et Étude') {
  const nowUtc = new Date().toISOString().replace(/[-:]/g, '').replace(/\.\d+Z$/, 'Z');
  const lines = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//Culte et Etude//Agenda//FR',
    'CALSCALE:GREGORIAN',
    'METHOD:PUBLISH',
    `X-WR-CALNAME:${escapeIcsText(calendarName)}`
  ];

  (events || []).forEach((ev) => {
    const uid = `${ev.key.replace(/[^a-zA-Z0-9_-]/g, '-')}@culte-et-etude.app`;
    const dtStart = toCompactDateTime(ev.dateIso, ev.startTime);
    const dtEnd = toCompactDateTime(ev.endDateIso, ev.endTime);
    const location = ev.profile === 'family' ? 'À la maison (Culte familial)' : 'Étude individuelle';

    lines.push('BEGIN:VEVENT');
    lines.push(`UID:${uid}`);
    lines.push(`DTSTAMP:${nowUtc}`);
    lines.push(`DTSTART:${dtStart}`);
    lines.push(`DTEND:${dtEnd}`);
    lines.push(`SUMMARY:${escapeIcsText(ev.title || ev.theme)}`);
    lines.push(`DESCRIPTION:${escapeIcsText(buildEventDescription(ev))}`);
    lines.push(`LOCATION:${escapeIcsText(location)}`);
    lines.push(`STATUS:${ev.isDone ? 'COMPLETED' : 'CONFIRMED'}`);
    lines.push(`CATEGORIES:${escapeIcsText(ev.profileLabel)}`);
    lines.push('END:VEVENT');
  });

  lines.push('END:VCALENDAR');
  return lines.join('\r\n') + '\r\n';
}

/**
 * Déclenche le téléchargement d'un fichier .ics dans le navigateur.
 */
export function downloadIcsFile(icsContent, filename = 'culte-et-etude-agenda.ics') {
  if (typeof document === 'undefined' || typeof Blob === 'undefined') return false;
  const blob = new Blob([icsContent], { type: 'text/calendar;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1000);
  return true;
}

/**
 * Construit les cases du calendrier mensuel (semaine commençant le lundi).
 * Renvoie un tableau de 35 ou 42 objets { dateIso, day, isCurrentMonth }.
 */
export function buildMonthGridCells(year, monthZeroIndexed) {
  const firstOfMonth = new Date(Date.UTC(year, monthZeroIndexed, 1));
  const firstWeekday = (firstOfMonth.getUTCDay() + 6) % 7; // 0=Lundi .. 6=Dimanche
  const daysInMonth = new Date(Date.UTC(year, monthZeroIndexed + 1, 0)).getUTCDate();
  const totalCells = Math.ceil((firstWeekday + daysInMonth) / 7) * 7;

  const cells = [];
  for (let i = 0; i < totalCells; i++) {
    const dayNum = i - firstWeekday + 1;
    const dt = new Date(Date.UTC(year, monthZeroIndexed, dayNum));
    cells.push({
      dateIso: dt.toISOString().split('T')[0],
      day: dt.getUTCDate(),
      isCurrentMonth: dt.getUTCMonth() === monthZeroIndexed && dt.getUTCFullYear() === year
    });
  }
  return cells;
}
