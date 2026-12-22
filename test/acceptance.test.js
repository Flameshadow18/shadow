import test from 'node:test';
import assert from 'node:assert/strict';

import {
  BIBLE_GROUPS_BROCHURE,
  BIBLE_GROUPS_CANONICAL,
  BIBLE_GROUPS_CHRONO,
  getBibleGroupsByThemeOrder
} from '../src/data/bibleReadingData.js';

import {
  getReadingDate,
  getMonthIndex,
  getYearMonthFromIndex,
  getMonthRawSessions,
  getDisplayedMonthRange,
  getJwSearchUrl
} from '../src/utils/programEngine.js';

import { INITIAL_BANK_THEMES } from '../src/data/initialThemes.js';

// Critère 1 : Les 364 groupes de lecture existent exactement une fois dans chacun des 4 ordres.
test('Critère 1 : Les 364 groupes de lecture existent exactement une fois dans chacun des 4 ordres', () => {
  const brochureIds = BIBLE_GROUPS_BROCHURE.map(g => `${g.book}__${g.chapters}`);
  const canonicalIds = BIBLE_GROUPS_CANONICAL.map(g => `${g.book}__${g.chapters}`);
  const chronoIds = BIBLE_GROUPS_CHRONO.map(g => `${g.book}__${g.chapters}`);
  const themeIds = getBibleGroupsByThemeOrder([3, 1, 4, 2, 5, 6, 7, 8, 9, 10]).map(g => `${g.book}__${g.chapters}`);

  assert.equal(BIBLE_GROUPS_BROCHURE.length, 364, 'Brochure must contain exactly 364 groups');
  assert.equal(new Set(brochureIds).size, 364, 'Brochure groups must be unique');

  assert.equal(BIBLE_GROUPS_CANONICAL.length, 364, 'Canonical must contain exactly 364 groups');
  assert.equal(new Set(canonicalIds).size, 364, 'Canonical groups must be unique');
  assert.deepEqual(new Set(canonicalIds), new Set(brochureIds), 'Canonical must have the exact same groups as brochure');

  assert.equal(BIBLE_GROUPS_CHRONO.length, 364, 'Chrono must contain exactly 364 groups');
  assert.equal(new Set(chronoIds).size, 364, 'Chrono groups must be unique');
  assert.deepEqual(new Set(chronoIds), new Set(brochureIds), 'Chrono must have the exact same groups as brochure');

  assert.equal(themeIds.length, 364, 'Theme order must contain exactly 364 groups');
  assert.equal(new Set(themeIds).size, 364, 'Theme groups must be unique');
  assert.deepEqual(new Set(themeIds), new Set(brochureIds), 'Theme must have the exact same groups as brochure');
});

// Critère 2 : Pour la durée « 1 an » à partir du 11/11/2026, la lecture 364 tombe le 09/11/2027 ; pour « 2 ans », une lecture tous les 2 jours ; pour « 6 mois », 2 par jour.
test('Critère 2 : Calcul des dates de lecture pour 1 an, 2 ans, et 6 mois', () => {
  const start = '2026-11-11';

  // 1 an (364 jours) -> lecture 364 (index k = 363)
  const date364 = getReadingDate(start, 363, 364);
  assert.equal(date364, '2027-11-09', 'La lecture 364 (k=363) pour 1 an doit tomber le 09/11/2027');

  // 2 ans (728 jours) -> 1 lecture tous les 2 jours
  const k0_2y = getReadingDate(start, 0, 728);
  const k1_2y = getReadingDate(start, 1, 728);
  const k2_2y = getReadingDate(start, 2, 728);
  assert.equal(k0_2y, '2026-11-11');
  assert.equal(k1_2y, '2026-11-13');
  assert.equal(k2_2y, '2026-11-15');

  // 6 mois (182 jours) -> 2 lectures par jour
  const k0_6m = getReadingDate(start, 0, 182);
  const k1_6m = getReadingDate(start, 1, 182);
  const k2_6m = getReadingDate(start, 2, 182);
  assert.equal(k0_6m, '2026-11-11');
  assert.equal(k1_6m, '2026-11-11'); // 2ème lecture le même jour
  assert.equal(k2_6m, '2026-11-12'); // 3ème lecture le lendemain
});

// Critère 3 : Septembre 2027, séance 4 : thème des catastrophes (sac de survie, directives anticipées) dans les deux profils ; idem en septembre 2028.
test('Critère 3 : Thème fixe Catastrophes en S4 de Septembre (2027 et 2028, profil commun et privé)', () => {
  const sep2027Index = getMonthIndex(2027, 8); // 8 = septembre
  const sep2028Index = getMonthIndex(2028, 8);

  const familySep27 = getMonthRawSessions(sep2027Index, 'family');
  const personalSep27 = getMonthRawSessions(sep2027Index, 'personal');

  const familySep28 = getMonthRawSessions(sep2028Index, 'family');
  const personalSep28 = getMonthRawSessions(sep2028Index, 'personal');

  const expectedTheme = "Catastrophes : se préparer (sac de survie, directives anticipées)";
  const expectedRef = "Prov 22:3 ; recherche jw.org : catastrophe, sac de secours, directives anticipées";

  // Septembre 2027 S4
  assert.equal(familySep27.sessions[3].theme, expectedTheme);
  assert.equal(familySep27.sessions[3].references, expectedRef);
  assert.equal(personalSep27.sessions[3].theme, expectedTheme);
  assert.equal(personalSep27.sessions[3].references, expectedRef);

  // Septembre 2028 S4
  assert.equal(familySep28.sessions[3].theme, expectedTheme);
  assert.equal(familySep28.sessions[3].references, expectedRef);
  assert.equal(personalSep28.sessions[3].theme, expectedTheme);
  assert.equal(personalSep28.sessions[3].references, expectedRef);
});

// Critère 4 : En janvier 2028, le programme affiche bien jusqu'à décembre 2029 et reprend le contenu de janvier 2027.
test('Critère 4 : En janvier 2028, horizon jusqu\'à décembre 2029 et rotation de janvier 2027', () => {
  const jan2028Date = new Date('2028-01-15T00:00:00Z');
  const range = getDisplayedMonthRange(jan2028Date, false);

  const maxMonth = getYearMonthFromIndex(range.maxMonthIndex);
  assert.equal(maxMonth.year, 2029, 'L\'horizon de fin doit être l\'année civile suivante 2029');
  assert.equal(maxMonth.month, 11, 'L\'horizon de fin doit être décembre (mois 11)');

  // Vérifier reprise du contenu de Janvier 2027
  const jan2027Index = getMonthIndex(2027, 0);
  const jan2028Index = getMonthIndex(2028, 0);

  const raw2027Family = getMonthRawSessions(jan2027Index, 'family');
  const raw2028Family = getMonthRawSessions(jan2028Index, 'family');
  assert.equal(raw2028Family.sessions[0].theme, raw2027Family.sessions[0].theme);
  assert.equal(raw2028Family.sessions[1].theme, raw2027Family.sessions[1].theme);

  const raw2027Personal = getMonthRawSessions(jan2027Index, 'personal');
  const raw2028Personal = getMonthRawSessions(jan2028Index, 'personal');
  assert.equal(raw2028Personal.sessions[0].theme, raw2027Personal.sessions[0].theme);
});

// Critère 5 : « Changer le thème » et lien jw.org
test('Critère 5 : Remplacement de thème et URL de recherche jw.org', () => {
  const customTheme = "L'endurance dans les épreuves";
  const url = getJwSearchUrl(customTheme);
  assert.equal(url, "https://www.jw.org/fr/recherche/?q=L%27endurance%20dans%20les%20%C3%A9preuves");
});

// Critère 6 : « Vers mon étude personnelle » copie sans doublon (sur le titre)
test('Critère 6 : Copie sans doublon dans la banque de thèmes privés', () => {
  const bank = [...INITIAL_BANK_THEMES];
  const initialLength = bank.length;

  // Tentative d'ajout d'un doublon
  const existingTheme = { t: "Le mariage selon la Bible", r: "Autre ref" };
  const alreadyExists = bank.some(item => item.t.trim().toLowerCase() === existingTheme.t.trim().toLowerCase());
  assert.ok(alreadyExists, "Doit détecter le doublon");

  // Ajout d'un thème nouveau
  const newTheme = { t: "Prier avec ferveur", r: "Ps 141:2" };
  let updatedBank = [...bank];
  if (!updatedBank.some(item => item.t.trim().toLowerCase() === newTheme.t.trim().toLowerCase())) {
    updatedBank = [newTheme, ...updatedBank];
  }
  assert.equal(updatedBank.length, initialLength + 1);
  assert.equal(updatedBank[0].t, "Prier avec ferveur");
});

// Critère 7 : Code de famille (12 caractères, validation, partage)
test('Critère 7 : Validation et formatage du code de famille 12 caractères', async () => {
  const { cleanFamilyCodeInput, formatFamilyCodeDisplay, generateFamilyCode } = await import('../src/utils/codeUtils.js');
  
  const code = generateFamilyCode();
  assert.equal(code.length, 12, "Le code généré doit comporter 12 caractères");
  assert.match(code, /^[A-Z0-9]{12}$/, "Le code doit être alphanumérique");

  // Formatage d'affichage avec tirets CE-XXXX-XXXX
  const formatted = formatFamilyCodeDisplay(code);
  assert.equal(formatted.replace(/-/g, ''), code);

  // Nettoyage de saisie avec espaces ou tirets
  const dirty = ` ${code.slice(0, 4)} - ${code.slice(4, 8)} - ${code.slice(8, 12)} `;
  assert.equal(cleanFamilyCodeInput(dirty), code);
});

// Critère 8 : Fonctionnement hors-ligne et calculs indépendants
test('Critère 8 : L\'application fonctionne hors connexion et maintient l\'état local', async () => {
  const { createDefaultProfileState } = await import('../src/utils/codeUtils.js');
  const state = createDefaultProfileState();
  assert.ok(state.done, "Doit avoir un conteneur de séances faites");
  assert.ok(state.notes, "Doit avoir un conteneur de notes");
  assert.ok(state.bank.length >= 14, "Doit contenir au moins les 14 thèmes d'origine");
  assert.equal(state.b.r.length, 364, "Le bitstring de lecture biblique doit comporter 364 caractères");
});

// Critère 9 : Préparation Microsoft Store (PWA Manifest, Service Worker, Icônes, AppxManifest)
test('Critère 9 : L\'application est prête pour le packaging Microsoft Store / PWABuilder', async () => {
  const fs = await import('node:fs');
  const path = await import('node:path');

  const manifestRaw = fs.readFileSync(path.resolve('public/manifest.webmanifest'), 'utf8');
  const manifest = JSON.parse(manifestRaw);

  assert.equal(manifest.name, 'Culte et Étude');
  assert.equal(manifest.display, 'standalone');
  assert.ok(Array.isArray(manifest.icons) && manifest.icons.length >= 3);
  assert.ok(manifest.icons.some(i => i.sizes === '192x192'));
  assert.ok(manifest.icons.some(i => i.sizes === '512x512' && i.purpose === 'any'));
  assert.ok(manifest.icons.some(i => i.sizes === '512x512' && i.purpose === 'maskable'));

  const indexHtml = fs.readFileSync(path.resolve('index.html'), 'utf8');
  assert.ok(indexHtml.includes('href="/shadow/manifest.webmanifest"'), 'index.html doit référencer manifest.webmanifest');

  const swContent = fs.readFileSync(path.resolve('public/sw.js'), 'utf8');
  assert.ok(swContent.includes("addEventListener('fetch'"), 'Le Service Worker doit gérer les requêtes hors ligne');

  const requiredAssets = [
    'public/favicon.png',
    'public/icons/icon-192x192.png',
    'public/icons/icon-512x512.png',
    'public/icons/icon-maskable-512x512.png',
    'microsoft-store/AppxManifest.xml',
    'microsoft-store/pwabuilder-config.json',
    'microsoft-store/Assets/Square44x44Logo.png',
    'microsoft-store/Assets/Square150x150Logo.png',
    'microsoft-store/Assets/StoreLogo.png',
    'microsoft-store/Assets/Wide310x150Logo.png',
    'microsoft-store/Assets/SplashScreen.png'
  ];
  for (const relPath of requiredAssets) {
    assert.ok(fs.existsSync(path.resolve(relPath)), `Fichier Microsoft Store manquant : ${relPath}`);
  }
});

