const VOWELS = new Set([
  'a', 'e', 'i', 'o', 'u', 'y',
  'à', 'â', 'ä', 'é', 'è', 'ê', 'ë',
  'î', 'ï', 'ô', 'ö', 'ù', 'û', 'ü', 'ÿ',
  'œ', 'æ', 'á', 'í', 'ó', 'ú'
]);

const INSEPARABLE_CLUSTERS = new Set([
  'bl', 'br', 'cl', 'cr', 'dr', 'fl', 'fr', 'gl', 'gr',
  'pl', 'pr', 'tr', 'vr', 'ch', 'ph', 'th', 'gn', 'gu', 'qu'
]);

function isVowel(ch) {
  return VOWELS.has((ch || '').toLowerCase());
}

/**
 * Découpe un mot (FR / EN / ES) en syllabes visuelles adaptées à la lecture dyslexie.
 */
export function splitWordIntoSyllables(word) {
  if (!word || word.length <= 2) return [word];

  const chars = Array.from(word);
  const lower = chars.map((c) => c.toLowerCase());
  const vowelIndices = [];
  for (let i = 0; i < lower.length; i++) {
    if (isVowel(lower[i])) vowelIndices.push(i);
  }
  if (vowelIndices.length === 0) return [word];

  // Regrouper les voyelles consécutives en noyaux vocaliques
  const nuclei = [];
  let start = vowelIndices[0];
  let prev = vowelIndices[0];
  for (let idx = 1; idx < vowelIndices.length; idx++) {
    const cur = vowelIndices[idx];
    const prevCh = lower[prev];
    const curCh = lower[cur];
    const isHiatus =
      cur === prev + 1 &&
      ((prevCh === 'é' || prevCh === 'è' || prevCh === 'ê') ||
        (curCh === 'é' || curCh === 'è' || curCh === 'ê') ||
        (prevCh === 'o' && curCh === 'é') ||
        (prevCh === 'a' && curCh === 'ï') ||
        (prevCh === 'o' && curCh === 'ï'));

    if (cur === prev + 1 && !isHiatus) {
      prev = cur;
    } else {
      nuclei.push([start, prev]);
      start = cur;
      prev = cur;
    }
  }
  nuclei.push([start, prev]);

  if (nuclei.length <= 1) return [word];

  const cuts = [0];
  for (let n = 0; n < nuclei.length - 1; n++) {
    const leftEnd = nuclei[n][1];
    const rightStart = nuclei[n + 1][0];
    const consonantCount = rightStart - leftEnd - 1;

    if (consonantCount <= 0) {
      cuts.push(rightStart);
    } else if (consonantCount === 1) {
      cuts.push(leftEnd + 1);
    } else {
      const pair = lower[rightStart - 2] + lower[rightStart - 1];
      if (INSEPARABLE_CLUSTERS.has(pair)) {
        cuts.push(rightStart - 2);
      } else {
        cuts.push(leftEnd + 2);
      }
    }
  }
  cuts.push(chars.length);

  const raw = [];
  for (let i = 0; i < cuts.length - 1; i++) {
    const part = chars.slice(cuts[i], cuts[i + 1]).join('');
    if (part) raw.push(part);
  }
  return raw.length > 0 ? raw : [word];
}

/**
 * Tokenise un texte en segments { text, isSyllable, isBlue } en alternant bleu/rouge.
 */
export function colorizeSegments(text) {
  if (!text) return [];
  const tokens = text.match(/[\p{L}]+|[^\p{L}]+/gu) || [text];
  const segments = [];
  let toggleBlue = true;

  for (const token of tokens) {
    if (/^[\p{L}]+$/u.test(token)) {
      const syllables = splitWordIntoSyllables(token);
      for (const syl of syllables) {
        segments.push({ text: syl, isSyllable: true, isBlue: toggleBlue });
        toggleBlue = !toggleBlue;
      }
    } else {
      segments.push({ text: token, isSyllable: false, isBlue: false });
    }
  }
  return segments;
}
