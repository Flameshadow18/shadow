import { buildEventDescription } from '../utils/calendarUtils.js';

const CLIENT_ID_STORAGE_KEY = 'culte_etude_google_client_id';
const SYNC_PREFS_STORAGE_KEY = 'culte_etude_gcal_sync_prefs_v1';
const EVENT_MAP_STORAGE_KEY = 'culte_etude_gcal_event_map_v1';
const TOKEN_STORAGE_KEY = 'culte_etude_gcal_token_v1';
const CALENDAR_EVENTS_SCOPE = 'https://www.googleapis.com/auth/calendar.events';
const GCAL_API_BASE = 'https://www.googleapis.com/calendar/v3/calendars/primary/events';
const GIS_SCRIPT_URL = 'https://accounts.google.com/gsi/client';

let gisLoadPromise = null;

export function getGoogleClientId() {
  try {
    if (typeof localStorage !== 'undefined') {
      const saved = (localStorage.getItem(CLIENT_ID_STORAGE_KEY) || '').trim();
      if (saved) return saved;
    }
  } catch (_) {}

  try {
    return typeof import.meta !== 'undefined' && import.meta.env
      ? String(import.meta.env.VITE_GOOGLE_CLIENT_ID || '').trim()
      : '';
  } catch (_) {
    return '';
  }
}

export function saveGoogleClientId(clientId) {
  try {
    if (typeof localStorage === 'undefined') return;
    const cleaned = String(clientId || '').trim();
    if (cleaned) {
      localStorage.setItem(CLIENT_ID_STORAGE_KEY, cleaned);
    } else {
      localStorage.removeItem(CLIENT_ID_STORAGE_KEY);
    }
  } catch (_) {}
}

export function isGoogleCalendarConfigured() {
  return Boolean(getGoogleClientId());
}

export function getCalendarSyncPrefs() {
  const defaults = { autoSync: false, lastSyncedAt: '', includeFamily: true, includePersonal: true };
  try {
    if (typeof localStorage === 'undefined') return defaults;
    const raw = localStorage.getItem(SYNC_PREFS_STORAGE_KEY);
    return raw ? { ...defaults, ...JSON.parse(raw) } : defaults;
  } catch (_) {
    return defaults;
  }
}

export function saveCalendarSyncPrefs(patch) {
  const next = { ...getCalendarSyncPrefs(), ...patch };
  try {
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem(SYNC_PREFS_STORAGE_KEY, JSON.stringify(next));
    }
  } catch (_) {}
  return next;
}

export function getEventMap() {
  try {
    if (typeof localStorage === 'undefined') return {};
    const raw = localStorage.getItem(EVENT_MAP_STORAGE_KEY);
    return raw ? JSON.parse(raw) : {};
  } catch (_) {
    return {};
  }
}

function saveEventMap(map) {
  try {
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem(EVENT_MAP_STORAGE_KEY, JSON.stringify(map));
    }
  } catch (_) {}
}

export function getStoredGoogleToken() {
  try {
    if (typeof sessionStorage === 'undefined') return null;
    const raw = sessionStorage.getItem(TOKEN_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (!parsed?.accessToken || !parsed?.expiresAt) return null;
    if (Date.now() >= parsed.expiresAt - 30000) return null;
    return parsed;
  } catch (_) {
    return null;
  }
}

function saveStoredGoogleToken(accessToken, expiresInSec = 3500) {
  const tokenObj = {
    accessToken,
    expiresAt: Date.now() + Math.max(60, Number(expiresInSec) || 3500) * 1000
  };
  try {
    if (typeof sessionStorage !== 'undefined') {
      sessionStorage.setItem(TOKEN_STORAGE_KEY, JSON.stringify(tokenObj));
    }
  } catch (_) {}
  return tokenObj;
}

export function isGoogleCalendarConnected() {
  return Boolean(getStoredGoogleToken()?.accessToken);
}

export function disconnectGoogleCalendar() {
  const token = getStoredGoogleToken()?.accessToken;
  try {
    if (typeof sessionStorage !== 'undefined') {
      sessionStorage.removeItem(TOKEN_STORAGE_KEY);
    }
  } catch (_) {}
  saveCalendarSyncPrefs({ autoSync: false });
  if (token && typeof window !== 'undefined' && window.google?.accounts?.oauth2?.revoke) {
    try {
      window.google.accounts.oauth2.revoke(token, () => {});
    } catch (_) {}
  }
}

export function loadGisScript() {
  if (typeof window === 'undefined' || typeof document === 'undefined') {
    return Promise.reject(new Error('Google Identity Services nécessite un navigateur.'));
  }
  if (window.google?.accounts?.oauth2) {
    return Promise.resolve();
  }
  if (gisLoadPromise) return gisLoadPromise;

  gisLoadPromise = new Promise((resolve, reject) => {
    const existing = document.querySelector(`script[src="${GIS_SCRIPT_URL}"]`);
    if (existing) {
      existing.addEventListener('load', () => resolve(), { once: true });
      existing.addEventListener('error', () => reject(new Error('Impossible de charger Google Identity Services.')), { once: true });
      return;
    }

    const script = document.createElement('script');
    script.src = GIS_SCRIPT_URL;
    script.async = true;
    script.defer = true;
    script.onload = () => resolve();
    script.onerror = () => {
      gisLoadPromise = null;
      reject(new Error('Impossible de charger Google Identity Services (vérifiez votre connexion).'));
    };
    document.head.appendChild(script);
  });

  return gisLoadPromise;
}

/**
 * Demande un jeton d'accès OAuth2 Google Calendar (scope minimal calendar.events).
 */
export async function connectGoogleCalendar({ prompt = 'consent' } = {}) {
  const clientId = getGoogleClientId();
  if (!clientId) {
    throw new Error('Aucun Client ID OAuth Google configuré.');
  }

  await loadGisScript();

  return new Promise((resolve, reject) => {
    const client = window.google.accounts.oauth2.initTokenClient({
      client_id: clientId,
      scope: CALENDAR_EVENTS_SCOPE,
      callback: (resp) => {
        if (resp?.error) {
          reject(new Error(resp.error_description || `Autorisation Google refusée (${resp.error}).`));
          return;
        }
        if (!resp?.access_token) {
          reject(new Error('Aucun jeton d’accès Google reçu.'));
          return;
        }
        const saved = saveStoredGoogleToken(resp.access_token, resp.expires_in);
        resolve(saved);
      },
      error_callback: (err) => {
        reject(new Error(err?.message || 'Fenêtre d’autorisation Google fermée ou bloquée.'));
      }
    });

    client.requestAccessToken({ prompt });
  });
}

function getBrowserTimeZone() {
  try {
    return Intl.DateTimeFormat().resolvedOptions().timeZone || 'Europe/Paris';
  } catch (_) {
    return 'Europe/Paris';
  }
}

/**
 * Convertit une séance de l'application au format événement Google Calendar API v3.
 */
export function buildGoogleCalendarPayload(event, timeZone = getBrowserTimeZone()) {
  const startDateTime = `${event.dateIso}T${event.startTime}:00`;
  const endDateTime = `${event.endDateIso}T${event.endTime}:00`;
  return {
    summary: event.title || event.theme,
    description: buildEventDescription(event),
    location: event.profile === 'family' ? 'À la maison (Culte familial)' : 'Étude individuelle',
    colorId: event.profile === 'family' ? '6' : '2', // Tangerine / Sage
    start: { dateTime: startDateTime, timeZone },
    end: { dateTime: endDateTime, timeZone },
    extendedProperties: {
      private: {
        culteEtudeKey: event.key
      }
    }
  };
}

/**
 * Crée ou met à jour une séance dans Google Calendar (idempotent grâce à eventMap).
 */
export async function upsertGoogleCalendarEvent(event, accessToken, eventMap = getEventMap()) {
  const payload = buildGoogleCalendarPayload(event);
  const existingId = eventMap[event.key];

  if (existingId) {
    const patchRes = await fetch(`${GCAL_API_BASE}/${encodeURIComponent(existingId)}`, {
      method: 'PATCH',
      headers: {
        Authorization: `Bearer ${accessToken}`,
        'Content-Type': 'application/json'
      },
      body: JSON.stringify(payload)
    });

    if (patchRes.ok) {
      const updated = await patchRes.json();
      return { action: 'updated', eventId: updated.id || existingId, htmlLink: updated.htmlLink || '' };
    }

    if (patchRes.status === 401) {
      disconnectGoogleCalendar();
      throw new Error('Session Google Agenda expirée. Reconnectez-vous.');
    }

    // Si l'événement a été supprimé côté Google Calendar (404/410), on le recrée
    if (patchRes.status !== 404 && patchRes.status !== 410) {
      let detail = '';
      try {
        const errData = await patchRes.json();
        detail = errData?.error?.message || '';
      } catch (_) {}
      throw new Error(`Erreur Google Agenda (${patchRes.status}).${detail ? ` ${detail}` : ''}`);
    }
  }

  const createRes = await fetch(GCAL_API_BASE, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${accessToken}`,
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(payload)
  });

  if (createRes.status === 401) {
    disconnectGoogleCalendar();
    throw new Error('Session Google Agenda expirée. Reconnectez-vous.');
  }

  if (!createRes.ok) {
    let detail = '';
    try {
      const errData = await createRes.json();
      detail = errData?.error?.message || '';
    } catch (_) {}
    throw new Error(`Erreur Google Agenda (${createRes.status}).${detail ? ` ${detail}` : ''}`);
  }

  const created = await createRes.json();
  return { action: 'created', eventId: created.id, htmlLink: created.htmlLink || '' };
}

/**
 * Synchronise un ensemble de séances vers Google Agenda.
 */
export async function syncEventsToGoogleCalendar(events, { onProgress } = {}) {
  const tokenObj = getStoredGoogleToken();
  if (!tokenObj?.accessToken) {
    throw new Error('Connectez-vous d’abord à Google Agenda.');
  }

  const eventMap = getEventMap();
  const total = events.length;
  let created = 0;
  let updated = 0;

  for (let i = 0; i < total; i++) {
    const ev = events[i];
    onProgress?.({ current: i, total, label: `Synchronisation ${i + 1} / ${total}…` });
    const res = await upsertGoogleCalendarEvent(ev, tokenObj.accessToken, eventMap);
    if (res.eventId) {
      eventMap[ev.key] = res.eventId;
    }
    if (res.action === 'created') created++;
    else updated++;
  }

  saveEventMap(eventMap);
  const lastSyncedAt = new Date().toISOString();
  saveCalendarSyncPrefs({ lastSyncedAt });
  onProgress?.({ current: total, total, label: `Synchronisé (${created} créé(s), ${updated} mis à jour).` });

  return { created, updated, total, lastSyncedAt };
}
