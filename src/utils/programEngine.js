import {
  FAMILY_MONTHS_DATA,
  PERSONAL_MONTHS_DATA,
  FIXED_SEPTEMBER_S4
} from '../data/programsData.js';
import {
  BIBLE_GROUPS_BROCHURE,
  BIBLE_GROUPS_CANONICAL,
  BIBLE_GROUPS_CHRONO,
  getBibleGroupsByThemeOrder
} from '../data/bibleReadingData.js';

export const BASE_YEAR = 2026;
export const BASE_MONTH = 10; // 0-indexed (10 = Novembre)

const MONTH_NAMES_FR = [
  "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
  "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
];

/**
 * Calcule l'indice de mois m à partir de l'année et du mois (0..11)
 * m = (année − 2026) × 12 + (mois − 10)
 */
export function getMonthIndex(year, month) {
  return (year - BASE_YEAR) * 12 + (month - BASE_MONTH);
}

/**
 * Calcule l'année et le mois (0..11) à partir de l'indice de mois m
 */
export function getYearMonthFromIndex(m) {
  const totalMonths = BASE_YEAR * 12 + BASE_MONTH + m;
  const year = Math.floor(totalMonths / 12);
  const month = totalMonths % 12;
  return { year, month };
}

/**
 * Nom complet du mois formaté en français (ex: "Novembre 2026")
 */
export function getMonthLabel(year, month) {
  return `${MONTH_NAMES_FR[month]} ${year}`;
}

/**
 * Premier lundi du mois (si le 1er est lundi, c'est lui ; sinon le prochain lundi)
 */
export function getFirstMonday(year, month) {
  const d = new Date(Date.UTC(year, month, 1));
  const dayOfWeek = d.getUTCDay(); // 0 = Dimanche, 1 = Lundi, ...
  const offset = (dayOfWeek === 1) ? 0 : ((8 - dayOfWeek) % 7);
  d.setUTCDate(1 + offset);
  return d;
}

/**
 * Date d'une séance (format YYYY-MM-DD)
 * Date = premier lundi du mois + 7 * (semaine - 1)
 * semaine: 1, 2, 3, 4
 */
export function getSessionDate(year, month, week) {
  const monday = getFirstMonday(year, month);
  monday.setUTCDate(monday.getUTCDate() + 7 * (week - 1));
  return monday.toISOString().split("T")[0];
}

/**
 * Date du dimanche de la même semaine
 */
export function getSessionSundayDate(year, month, week) {
  const monday = getFirstMonday(year, month);
  monday.setUTCDate(monday.getUTCDate() + 7 * (week - 1) + 6);
  return monday.toISOString().split("T")[0];
}

/**
 * Formatage d'une date ISO "YYYY-MM-DD" en français lisible (ex: "Lundi 2 nov. 2026")
 */
export function formatDateFr(isoDateStr) {
  if (!isoDateStr) return "";
  const parts = isoDateStr.split("-");
  const year = parseInt(parts[0], 10);
  const month = parseInt(parts[1], 10) - 1;
  const day = parseInt(parts[2], 10);
  const d = new Date(Date.UTC(year, month, day));
  return d.toLocaleDateString("fr-FR", {
    weekday: "short",
    day: "numeric",
    month: "short",
    year: "numeric",
    timeZone: "UTC"
  });
}

/**
 * Identifiant unique d'une séance
 * clé = m * 4 + week (week de 1 à 4)
 */
export function getSessionId(monthIndex, week) {
  return `${monthIndex * 4 + week}`;
}

/**
 * Renvoie le contenu brut des 4 séances pour un mois et un profil donné
 */
export function getMonthRawSessions(monthIndex, profileType = "family") {
  const { year, month } = getYearMonthFromIndex(monthIndex);
  const isFamily = profileType === "family";
  const sourceDataset = isFamily ? FAMILY_MONTHS_DATA : PERSONAL_MONTHS_DATA;

  let sourceIndex;
  if (monthIndex < 14) {
    sourceIndex = monthIndex;
  } else {
    // Règle section 6: Au-delà, même mois calendaire de 2027:
    // indice source = 2 + ((m − 2) mod 12)
    sourceIndex = 2 + (((monthIndex - 2) % 12 + 12) % 12);
  }

  const monthTemplate = sourceDataset[sourceIndex] || sourceDataset[2];
  const sessions = monthTemplate.sessions.map((sess, idx) => {
    const week = sess.week || (idx + 1);
    let objective = sess.objective;
    let theme = sess.theme;
    let references = sess.references;

    // Règle section 6 & 8.1 : Rentrée de Septembre
    // Chaque année, la séance 4 de septembre (month === 8) dans les deux profils
    // est remplacée par le thème fixe Catastrophes
    if (month === 8 && week === 4) {
      theme = FIXED_SEPTEMBER_S4.theme;
      references = FIXED_SEPTEMBER_S4.references;
      objective = isFamily ? "Connaissances" : "Méditer et appliquer";
    }

    return {
      week,
      objective,
      theme,
      references
    };
  });

  return {
    monthIndex,
    year,
    month,
    name: getMonthLabel(year, month),
    sessions
  };
}

/**
 * Calcule l'horizon affiché :
 * "Horizon affiché : toujours jusqu'à décembre de l'année civile suivante (le programme « se met à jour chaque année »)."
 * "Début d'affichage : mois courant − 1 (ou tout si « Afficher les mois passés »)."
 */
export function getDisplayedMonthRange(currentDate = new Date(), showPast = false) {
  const curYear = currentDate.getUTCFullYear();
  const curMonth = currentDate.getUTCMonth();
  const curMonthIndex = getMonthIndex(curYear, curMonth);

  // Décembre de l'année civile suivante
  const nextYear = curYear + 1;
  const maxMonthIndex = getMonthIndex(nextYear, 11);

  // Début:
  // Si showPast = true: commence à 0 (Novembre 2026)
  // Sinon: commence à mois courant - 1 (au minimum 0)
  const minMonthIndex = showPast ? 0 : Math.max(0, curMonthIndex - 1);

  return {
    curMonthIndex,
    minMonthIndex,
    maxMonthIndex
  };
}

/**
 * Obtient la liste ordonnée des 364 groupes selon l'ordre choisi (0..3)
 * 0: Ordre de la brochure
 * 1: Ordre des livres de la Bible (Genèse → Révélation)
 * 2: Ordre chronologique approximatif
 * 3: Par thème (classement 1..10)
 */
export function getBibleReadingsForOrder(order = 0, ranks = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10]) {
  switch (order) {
    case 1:
      return BIBLE_GROUPS_CANONICAL;
    case 2:
      return BIBLE_GROUPS_CHRONO;
    case 3:
      return getBibleGroupsByThemeOrder(ranks);
    case 0:
    default:
      return BIBLE_GROUPS_BROCHURE;
  }
}

/**
 * Calcule la date prévue d'une lecture k (0..363)
 * Date de la lecture k = début + floor(k × jours / 364)
 */
export function getReadingDate(startDateStr, k, durationDays = 364) {
  if (!startDateStr) return "";
  const d = new Date(startDateStr + "T00:00:00Z");
  const offsetDays = Math.floor((k * durationDays) / 364);
  d.setUTCDate(d.getUTCDate() + offsetDays);
  return d.toISOString().split("T")[0];
}

/**
 * Trouve les lectures bibliques de la semaine pour une séance donnée
 * (première → dernière lecture dont la date tombe entre le lundi et le dimanche de la séance)
 */
export function getWeeklyBibleReadings(readingsWithDates, mondayDateStr, sundayDateStr) {
  if (!readingsWithDates || readingsWithDates.length === 0) return null;
  const matches = readingsWithDates.filter(
    r => r.date >= mondayDateStr && r.date <= sundayDateStr
  );
  if (matches.length === 0) return null;

  const first = matches[0];
  const last = matches[matches.length - 1];

  if (matches.length === 1) {
    return `${first.book} ${first.chapters}`;
  }
  return `${first.book} ${first.chapters} → ${last.book} ${last.chapters}`;
}

/**
 * Lien de recherche jw.org conforme
 * Format : https://www.jw.org/fr/recherche/?q=<thème encodé>
 */
export function getJwSearchUrl(theme) {
  return `https://www.jw.org/fr/recherche/?q=${encodeURIComponent(theme || "").replace(/'/g, "%27")}`;
}
