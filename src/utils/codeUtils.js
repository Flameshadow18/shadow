import { INITIAL_BANK_THEMES } from '../data/initialThemes.js';

export function createDefaultProfileState() {
  const defaultBitstring = '0'.repeat(364);
  const todayStr = new Date().toISOString().split('T')[0];

  return {
    done: {},    // { [sessionId]: true }
    notes: {},   // { [sessionId]: "Ce que nous avons appris..." }
    res: {},     // { [sessionId]: "Article choisi..." }
    ov: {},      // { [sessionId]: { t: "Thème", r: "Réf" } }
    bank: [...INITIAL_BANK_THEMES],
    b: {
      o: 0,          // 0: Brochure, 1: Canonique, 2: Chronologique, 3: Thème
      d: 364,        // 364 jours (1 an par défaut)
      s: todayStr,   // Date de début YYYY-MM-DD
      r: defaultBitstring, // 364 caractères 0 ou 1
      rank: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10]
    }
  };
}

export function generateFamilyCode() {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  let raw = '';
  for (let i = 0; i < 12; i++) {
    raw += chars.charAt(Math.floor(Math.random() * chars.length));
  }
  return raw; // 12 caractères
}

export function formatFamilyCodeDisplay(code) {
  if (!code) return '';
  const clean = code.replace(/[^A-Za-z0-9]/g, '').toUpperCase();
  if (clean.length <= 4) return clean;
  if (clean.length <= 8) return `${clean.slice(0, 4)}-${clean.slice(4)}`;
  return `${clean.slice(0, 4)}-${clean.slice(4, 8)}-${clean.slice(8, 12)}`;
}

export function cleanFamilyCodeInput(code) {
  return (code || '').replace(/[^A-Za-z0-9]/g, '').toUpperCase();
}
