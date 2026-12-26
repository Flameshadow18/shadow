import React, { useEffect, useMemo, useState } from 'react';
import {
  BookOpen,
  ExternalLink,
  ChevronLeft,
  ChevronRight,
  Edit3,
  Check,
  CheckCircle2,
  Circle,
  Sparkles,
  Loader2,
  AlertCircle,
  Settings,
  Lightbulb,
  Sun,
  Sunset,
  Moon,
  Volume2,
  Square,
  Accessibility,
  RefreshCw,
  ClipboardPaste
} from 'lucide-react';
import {
  SCRIPTURE_MASK_MODES,
  DAILY_TEXT_AUDIENCES,
  buildDailyTextProfileContext,
  todayIso,
  shiftDateIso,
  buildWolDailyTextUrl,
  splitScriptureAndReference,
  parsePastedDailyText,
  fetchDailyTextWeb,
  maskScriptureText,
  loadDailyTextEntry,
  saveDailyTextEntry,
  loadDailyTextReflection,
  saveDailyTextReflection,
  loadDailyTextCheckIns,
  saveDailyTextCheckIns,
  loadDailyTextNote,
  saveDailyTextNote
} from '../services/dailyTextService.js';
import {
  AiNotConfiguredError,
  JW_BASE_URLS,
  bibleEditionName,
  generateDailyTextReflections,
  isAiConfigured
} from '../services/aiService.js';
import { formatDateFr } from '../utils/programEngine.js';
import { colorizeSegments } from '../utils/syllableColorizer.js';

export function DailyTextMode({ language = 'fr', situationProfile = null, onOpenSettings }) {
  const urls = JW_BASE_URLS[language] || JW_BASE_URLS.fr;
  const configured = isAiConfigured();
  const today = useMemo(() => todayIso(), []);

  const [selectedDate, setSelectedDate] = useState(today);
  const [audience, setAudience] = useState('auto');
  const profileContext = useMemo(
    () => buildDailyTextProfileContext({ situationProfile, audience, language }),
    [situationProfile, audience, language]
  );
  const profileSignature = profileContext.cacheSignature;

  const [entry, setEntry] = useState(() => loadDailyTextEntry(today, language));
  const [reflection, setReflection] = useState(() => loadDailyTextReflection(today, language, profileSignature));
  const [checkIns, setCheckIns] = useState(() => loadDailyTextCheckIns(today));
  const [note, setNote] = useState(() => loadDailyTextNote(today));

  const [editing, setEditing] = useState(false);
  const [loadingEntry, setLoadingEntry] = useState(false);
  const [entryError, setEntryError] = useState('');
  const [quickPaste, setQuickPaste] = useState('');
  const [draftScripture, setDraftScripture] = useState('');
  const [draftRef, setDraftRef] = useState('');
  const [draftComment, setDraftComment] = useState('');

  const [maskMode, setMaskMode] = useState('full');
  const [dyslexiaMode, setDyslexiaMode] = useState(false);
  const [isSpeaking, setIsSpeaking] = useState(false);
  const [aiLoading, setAiLoading] = useState(false);
  const [aiError, setAiError] = useState('');
  const [needsConfig, setNeedsConfig] = useState(false);
  const [savedToast, setSavedToast] = useState(false);

  const loadEntryFromWeb = async (dateIso, isCancelled = () => false) => {
    setLoadingEntry(true);
    setEntryError('');
    try {
      const result = await fetchDailyTextWeb(dateIso, language);
      if (isCancelled()) return;
      if (result.ok && result.entry) {
        setEntry(result.entry);
        saveDailyTextEntry(result.entry, language);
        setDraftScripture(result.entry.scripture || '');
        setDraftRef(result.entry.reference || '');
        setDraftComment(result.entry.comment || '');
        setEditing(false);
        setEntryError('');
      } else {
        setEntryError(result.error || 'Impossible de récupérer le texte du jour automatiquement.');
      }
    } catch (_) {
      if (!isCancelled()) {
        setEntryError('Impossible de récupérer le texte du jour automatiquement.');
      }
    } finally {
      if (!isCancelled()) {
        setLoadingEntry(false);
      }
    }
  };

  useEffect(() => {
    let cancelled = false;
    if (typeof window !== 'undefined' && window.speechSynthesis) {
      window.speechSynthesis.cancel();
    }
    setIsSpeaking(false);
    setAiError('');
    setEntryError('');
    setQuickPaste('');
    setSavedToast(false);

    const loaded = loadDailyTextEntry(selectedDate, language);
    setEntry(loaded);
    setDraftScripture(loaded?.scripture || '');
    setDraftRef(loaded?.reference || '');
    setDraftComment(loaded?.comment || '');
    setEditing(false);

    setCheckIns(loadDailyTextCheckIns(selectedDate));
    setNote(loadDailyTextNote(selectedDate));

    if (!loaded) {
      loadEntryFromWeb(selectedDate, () => cancelled);
    } else {
      setLoadingEntry(false);
    }

    return () => {
      cancelled = true;
    };
  }, [selectedDate, language]);

  useEffect(() => {
    setReflection(loadDailyTextReflection(selectedDate, language, profileSignature));
    setAiError('');
  }, [selectedDate, language, profileSignature]);

  useEffect(() => {
    return () => {
      if (typeof window !== 'undefined' && window.speechSynthesis) {
        window.speechSynthesis.cancel();
      }
    };
  }, []);

  const wolUrl = buildWolDailyTextUrl(selectedDate, language);
  const completedCount = (checkIns.morning ? 1 : 0) + (checkIns.midday ? 1 : 0) + (checkIns.evening ? 1 : 0);

  const displayedScripture = useMemo(
    () => maskScriptureText(entry?.scripture || '', maskMode),
    [entry?.scripture, maskMode]
  );

  const applyPastedText = (rawText) => {
    const parsed = parsePastedDailyText(rawText, selectedDate, language);
    if (!parsed || !parsed.scripture) {
      setEntryError('Aucun verset détecté dans le texte collé.');
      return false;
    }
    setEntry(parsed);
    saveDailyTextEntry(parsed, language);
    setDraftScripture(parsed.scripture);
    setDraftRef(parsed.reference);
    setDraftComment(parsed.comment);
    setQuickPaste('');
    setEntryError('');
    setEditing(false);
    return true;
  };

  const handlePasteFromClipboard = async () => {
    setEntryError('');
    if (typeof navigator === 'undefined' || !navigator.clipboard?.readText) {
      setEditing(true);
      setEntryError('Collage automatique non disponible : collez le texte dans le champ ci-dessous.');
      return;
    }
    try {
      const text = await navigator.clipboard.readText();
      if (!text || !text.trim()) {
        setEditing(true);
        setEntryError('Le presse-papiers est vide. Copiez le texte du jour sur wol.jw.org puis réessayez.');
        return;
      }
      applyPastedText(text);
    } catch (_) {
      setEditing(true);
      setEntryError('Autorisez le presse-papiers ou collez directement le texte dans la zone ci-dessous.');
    }
  };

  const handleSaveEntry = (e) => {
    e.preventDefault();
    const rawVerse = draftScripture.trim();
    if (!rawVerse && quickPaste.trim()) {
      applyPastedText(quickPaste);
      return;
    }
    if (!rawVerse) return;
    let finalScripture = rawVerse;
    let finalRef = draftRef.trim();
    if (!finalRef) {
      const split = splitScriptureAndReference(rawVerse);
      if (split.reference) {
        finalScripture = split.scripture;
        finalRef = split.reference;
      }
    }
    const saved = {
      dateIso: selectedDate,
      dateLabel: formatDateFr(selectedDate),
      scripture: finalScripture,
      reference: finalRef,
      comment: draftComment.trim(),
      sourceUrl: wolUrl
    };
    setEntry(saved);
    saveDailyTextEntry(saved, language);
    setEntryError('');
    setEditing(false);
  };

  const toggleCheck = (key) => {
    const next = { ...checkIns, [key]: !checkIns[key] };
    setCheckIns(next);
    saveDailyTextCheckIns(selectedDate, next);
  };

  const handleGenerateAi = async () => {
    if (!entry?.scripture) return;
    setAiError('');
    setNeedsConfig(false);
    setAiLoading(true);
    try {
      const result = await generateDailyTextReflections({
        dateLabel: entry.dateLabel || formatDateFr(selectedDate),
        scripture: entry.scripture,
        reference: entry.reference,
        comment: entry.comment,
        profileContext,
        language
      });
      setReflection(result);
      saveDailyTextReflection(selectedDate, language, result, profileSignature);
    } catch (err) {
      if (err instanceof AiNotConfiguredError) {
        setNeedsConfig(true);
      }
      setAiError(err?.message || 'Impossible de générer les questions de réflexion.');
    } finally {
      setAiLoading(false);
    }
  };

  const toggleSpeak = () => {
    if (typeof window === 'undefined' || !window.speechSynthesis || !entry?.scripture) return;
    if (isSpeaking) {
      window.speechSynthesis.cancel();
      setIsSpeaking(false);
      return;
    }
    const text = [
      entry.scripture,
      entry.reference,
      reflection?.keyPhrase ? `À retenir : ${reflection.keyPhrase}` : ''
    ].filter(Boolean).join('. ');
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = language === 'en' ? 'en-US' : language === 'es' ? 'es-ES' : 'fr-FR';
    utter.rate = 0.94;
    utter.onend = () => setIsSpeaking(false);
    utter.onerror = () => setIsSpeaking(false);
    setIsSpeaking(true);
    window.speechSynthesis.speak(utter);
  };

  const handleSaveNote = () => {
    saveDailyTextNote(selectedDate, note);
    setSavedToast(true);
    setTimeout(() => setSavedToast(false), 2200);
  };

  return (
    <div>
      {/* Bandeau Date & Progression */}
      <div className="hero-banner">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
          <button
            type="button"
            className="btn btn-secondary btn-icon"
            onClick={() => setSelectedDate((d) => shiftDateIso(d, -1))}
            aria-label="Jour précédent"
          >
            <ChevronLeft size={19} />
          </button>

          <div style={{ textAlign: 'center', flex: 1 }}>
            <span className="badge badge-primary" style={{ marginBottom: '4px' }}>
              {selectedDate === today ? 'Texte du jour' : 'Archive'} · {completedCount}/3 médités
            </span>
            <h3 style={{ fontSize: '1.18rem', fontWeight: 900 }}>
              {formatDateFr(selectedDate)}
            </h3>
            <p style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
              Source officielle : wol.jw.org · {bibleEditionName(language)}
            </p>
          </div>

          <div style={{ display: 'flex', gap: '6px' }}>
            {selectedDate !== today && (
              <button type="button" className="btn btn-tonal btn-sm" onClick={() => setSelectedDate(today)}>
                Auj.
              </button>
            )}
            <button
              type="button"
              className="btn btn-secondary btn-icon"
              onClick={() => setSelectedDate((d) => shiftDateIso(d, 1))}
              aria-label="Jour suivant"
            >
              <ChevronRight size={19} />
            </button>
          </div>
        </div>
      </div>

      {/* Carte verset du jour + rappel actif (masquer des mots) */}
      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '8px', marginBottom: '12px' }}>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px' }}>
            <a href={wolUrl} target="_blank" rel="noopener noreferrer" className="btn btn-tonal btn-sm">
              <ExternalLink size={14} />
              <span>Ouvrir sur wol.jw.org</span>
            </a>
            <a href={urls.bible} target="_blank" rel="noopener noreferrer" className="btn btn-secondary btn-sm">
              <BookOpen size={14} />
              <span>TMN étude</span>
            </a>
          </div>

          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px' }}>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              disabled={loadingEntry}
              onClick={() => loadEntryFromWeb(selectedDate)}
              title="Recharger depuis wol.jw.org"
            >
              {loadingEntry ? <Loader2 size={14} className="spin-icon" /> : <RefreshCw size={14} />}
              <span>Actualiser</span>
            </button>

            <button type="button" className="btn btn-secondary btn-sm" onClick={() => setEditing((v) => !v)}>
              <Edit3 size={14} />
              <span>{entry ? (editing ? 'Fermer' : 'Modifier') : 'Saisir / Coller'}</span>
            </button>
          </div>
        </div>

        {loadingEntry && !entry && (
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '10px', padding: '22px 12px', color: 'var(--text-muted)' }}>
            <Loader2 size={18} className="spin-icon" />
            <span style={{ fontSize: '0.9rem', fontWeight: 600 }}>Chargement du texte du jour depuis wol.jw.org…</span>
          </div>
        )}

        {!loadingEntry && !entry && !editing && (
          <div className="card card-subtle" style={{ marginBottom: 0 }}>
            {entryError && (
              <p style={{ fontSize: '0.84rem', color: 'var(--text-main)', marginBottom: '12px', lineHeight: 1.5 }}>
                {entryError}
              </p>
            )}
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
              <button type="button" className="btn btn-primary btn-sm" onClick={handlePasteFromClipboard}>
                <ClipboardPaste size={15} />
                <span>Coller en 1 clic</span>
              </button>
              <a href={wolUrl} target="_blank" rel="noopener noreferrer" className="btn btn-tonal btn-sm">
                <ExternalLink size={14} />
                <span>Ouvrir wol.jw.org</span>
              </a>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => setEditing(true)}>
                <Edit3 size={14} />
                <span>Saisie manuelle</span>
              </button>
            </div>
          </div>
        )}

        {entry && !editing && (
          <>
            <div
              className={`story-reader-box ${dyslexiaMode ? 'dyslexia-active' : ''}`}
              style={{
                padding: '16px 18px',
                cursor: maskMode !== 'full' ? 'pointer' : 'default',
                marginBottom: '12px'
              }}
              onClick={() => {
                if (maskMode !== 'full') setMaskMode('full');
              }}
            >
              <p style={{ fontSize: '1.08rem', fontWeight: 700, fontStyle: maskMode === 'full' ? 'italic' : 'normal', lineHeight: 1.65 }}>
                « {dyslexiaMode && maskMode === 'full' ? <ColorizedText text={displayedScripture} /> : displayedScripture} »
              </p>
              {entry.reference && (
                <div style={{ fontSize: '0.82rem', fontWeight: 800, color: 'var(--color-primary)', marginTop: '8px' }}>
                  {entry.reference} · {bibleEditionName(language)}
                </div>
              )}
              {maskMode !== 'full' && (
                <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)', marginTop: '6px' }}>
                  Cliquez sur le verset pour tout révéler.
                </div>
              )}
            </div>

            <div className="chip-row" style={{ marginBottom: '12px' }}>
              {SCRIPTURE_MASK_MODES.map((m) => (
                <button
                  key={m.id}
                  type="button"
                  className={`chip ${maskMode === m.id ? 'active' : ''}`}
                  onClick={() => setMaskMode(m.id)}
                >
                  {m.label}
                </button>
              ))}
              <button
                type="button"
                className={`chip ${dyslexiaMode ? 'active' : ''}`}
                onClick={() => {
                  setDyslexiaMode((v) => !v);
                  setMaskMode('full');
                }}
              >
                <Accessibility size={14} />
                <span>Syllabes</span>
              </button>
              <button type="button" className="btn btn-secondary btn-sm" onClick={toggleSpeak}>
                {isSpeaking ? <Square size={14} /> : <Volume2 size={14} />}
                <span>{isSpeaking ? 'Arrêter' : 'Écouter'}</span>
              </button>
            </div>

            {entry.comment && (
              <p style={{ fontSize: '0.88rem', color: 'var(--text-muted)', lineHeight: 1.6, whiteSpace: 'pre-line', borderTop: '1px solid var(--border-subtle)', paddingTop: '12px' }}>
                {entry.comment}
              </p>
            )}
          </>
        )}

        {editing && (
          <form onSubmit={handleSaveEntry}>
            {entryError && (
              <p style={{ fontSize: '0.82rem', color: 'var(--error-accent)', marginBottom: '10px', lineHeight: 1.45 }}>
                {entryError}
              </p>
            )}

            <div className="form-group">
              <label className="form-label" htmlFor="dt-quick-paste">
                Collage rapide (tout le bloc copié depuis wol.jw.org)
              </label>
              <textarea
                id="dt-quick-paste"
                className="form-textarea"
                rows={3}
                value={quickPaste}
                onChange={(e) => setQuickPaste(e.target.value)}
                onPaste={(e) => {
                  const text = e.clipboardData?.getData('text') || '';
                  if (text.trim().length > 15) {
                    e.preventDefault();
                    applyPastedText(text);
                  }
                }}
                placeholder="Collez ici la date, le verset, la référence et le commentaire d’un seul coup…"
              />
              {quickPaste.trim() && (
                <button
                  type="button"
                  className="btn btn-tonal btn-sm"
                  style={{ marginTop: '6px' }}
                  onClick={() => applyPastedText(quickPaste)}
                >
                  <ClipboardPaste size={14} />
                  <span>Analyser et afficher le texte du jour</span>
                </button>
              )}
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="dt-scripture">Ou verset du jour (TMN édition d’étude) *</label>
              <textarea
                id="dt-scripture"
                className="form-textarea"
                rows={2}
                required={!quickPaste.trim()}
                value={draftScripture}
                onChange={(e) => setDraftScripture(e.target.value)}
                placeholder="Ex. : Cherchez d’abord le Royaume (Mat. 6:33)."
              />
            </div>
            <div className="form-group">
              <label className="form-label" htmlFor="dt-ref">Référence biblique (auto-détectée si entre parenthèses)</label>
              <input
                id="dt-ref"
                type="text"
                className="form-input"
                value={draftRef}
                onChange={(e) => setDraftRef(e.target.value)}
                placeholder="Ex. : Mat. 6:33"
              />
            </div>
            <div className="form-group">
              <label className="form-label" htmlFor="dt-comment">Commentaire du jour (facultatif)</label>
              <textarea
                id="dt-comment"
                className="form-textarea"
                rows={3}
                value={draftComment}
                onChange={(e) => setDraftComment(e.target.value)}
                placeholder="Collez le commentaire officiel de wol.jw.org…"
              />
            </div>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
              <button type="submit" className="btn btn-primary btn-sm">
                <Check size={15} />
                <span>Enregistrer le texte du jour</span>
              </button>
              <button type="button" className="btn btn-secondary btn-sm" onClick={handlePasteFromClipboard}>
                <ClipboardPaste size={14} />
                <span>Coller depuis le presse-papiers</span>
              </button>
            </div>
          </form>
        )}
      </div>

      {/* Questions de réflexion & mémorisation (IA) */}
      {entry && (
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '8px', marginBottom: '12px' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
              <Sparkles size={18} style={{ color: 'var(--color-primary)' }} />
              <h4 style={{ fontSize: '1rem', fontWeight: 800 }}>Mémoriser &amp; réfléchir toute la journée</h4>
            </div>

            <button
              type="button"
              className="btn btn-primary btn-sm"
              disabled={aiLoading || !configured}
              onClick={handleGenerateAi}
            >
              {aiLoading ? <Loader2 size={14} className="spin-icon" /> : <Sparkles size={14} />}
              <span>{reflection ? 'Régénérer' : 'Générer les questions (IA)'}</span>
            </button>
          </div>

          {/* Sélecteur de profil pour adapter les questions */}
          <div className="chip-row" style={{ marginBottom: '8px' }}>
            {DAILY_TEXT_AUDIENCES.map((aud) => (
              <button
                key={aud.id}
                type="button"
                className={`chip ${audience === aud.id ? 'active' : ''}`}
                onClick={() => setAudience(aud.id)}
              >
                {aud.label}
              </button>
            ))}
          </div>

          <div
            className="badge"
            style={{
              display: 'inline-block',
              marginBottom: '12px',
              fontSize: '0.76rem',
              padding: '6px 10px',
              borderRadius: 'var(--radius-sm)'
            }}
          >
            Profil actif : <strong>{profileContext.summaryLabel}</strong>
          </div>

          {(!configured || needsConfig) && (
            <div
              className="card"
              style={{
                backgroundColor: 'var(--color-secondary-container)',
                borderColor: 'color-mix(in srgb, var(--color-secondary) 30%, transparent)',
                color: 'var(--color-on-secondary-container)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                flexWrap: 'wrap',
                gap: '8px'
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: '8px', fontSize: '0.82rem' }}>
                <AlertCircle size={16} />
                <span>Ajoutez votre clé Gemini dans Paramètres pour générer les questions IA.</span>
              </div>
              <button type="button" className="btn btn-primary btn-sm" onClick={() => onOpenSettings?.()}>
                <Settings size={14} />
                <span>Configurer l’IA</span>
              </button>
            </div>
          )}

          {aiError && !needsConfig && (
            <p style={{ color: 'var(--error-accent)', fontSize: '0.83rem', marginBottom: '10px' }}>
              {aiError}
            </p>
          )}

          {reflection && (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
              {reflection.adaptedForProfile && (
                <div className="badge badge-primary" style={{ alignSelf: 'flex-start', fontSize: '0.74rem' }}>
                  Adapté à : {reflection.adaptedForProfile}
                </div>
              )}
              {reflection.keyPhrase && (
                <div className="card card-warm" style={{ marginBottom: 0, padding: '12px 14px' }}>
                  <div style={{ fontSize: '0.7rem', fontWeight: 800, color: 'var(--color-primary)', textTransform: 'uppercase', letterSpacing: '0.04em' }}>
                    Phrase d’ancrage à garder en tête
                  </div>
                  <div style={{ fontSize: '1.05rem', fontWeight: 900, marginTop: '3px' }}>
                    « {reflection.keyPhrase} »
                  </div>
                </div>
              )}

              {reflection.memoryTip && (
                <div className="card card-subtle" style={{ marginBottom: 0, padding: '12px', display: 'flex', gap: '8px', alignItems: 'flex-start' }}>
                  <Lightbulb size={17} style={{ color: 'var(--color-secondary)', flexShrink: 0, marginTop: '2px' }} />
                  <div style={{ fontSize: '0.84rem', lineHeight: 1.45 }}>
                    <strong>Astuce de mémorisation : </strong>{reflection.memoryTip}
                  </div>
                </div>
              )}

              <MomentCheckCard
                icon={Sun}
                title="Matin — Bien commencer la journée"
                question={reflection.morningQuestion}
                checked={checkIns.morning}
                onToggle={() => toggleCheck('morning')}
              />
              <MomentCheckCard
                icon={Sunset}
                title="Midi — Pause de rappel"
                question={reflection.middayQuestion}
                checked={checkIns.midday}
                onToggle={() => toggleCheck('midday')}
              />
              <MomentCheckCard
                icon={Moon}
                title="Soir — Bilan avec Jéhovah"
                question={reflection.eveningQuestion}
                checked={checkIns.evening}
                onToggle={() => toggleCheck('evening')}
              />

              {reflection.reflectionQuestions?.length > 0 && (
                <div style={{ paddingTop: '8px', borderTop: '1px solid var(--border-subtle)' }}>
                  <div style={{ fontWeight: 800, fontSize: '0.9rem', marginBottom: '6px' }}>
                    Questions de réflexion
                  </div>
                  <ol style={{ paddingLeft: '18px', fontSize: '0.87rem', lineHeight: 1.6 }}>
                    {reflection.reflectionQuestions.map((q, i) => (
                      <li key={i}>{q}</li>
                    ))}
                  </ol>
                </div>
              )}

              {reflection.practicalAction && (
                <div className="badge badge-green" style={{ padding: '10px 12px', borderRadius: 'var(--radius-sm)', fontSize: '0.84rem', lineHeight: 1.45, display: 'block' }}>
                  <strong>Action concrète du jour :</strong> {reflection.practicalAction}
                </div>
              )}

              {reflection.sourceNote && (
                <div style={{ fontSize: '0.74rem', color: 'var(--text-muted)' }}>
                  {reflection.sourceNote}
                </div>
              )}
            </div>
          )}
        </div>
      )}

      {/* Journal personnel du jour */}
      <div className="card">
        <h4 style={{ fontSize: '0.98rem', fontWeight: 800, marginBottom: '8px' }}>
          Mes pensées &amp; réponses du jour
        </h4>
        <textarea
          className="form-textarea"
          rows={3}
          value={note}
          onChange={(e) => {
            setNote(e.target.value);
            setSavedToast(false);
          }}
          placeholder="Notez ce que ce texte vous rappelle aujourd’hui…"
        />
        <div style={{ marginTop: '8px', display: 'flex', alignItems: 'center', gap: '10px' }}>
          <button type="button" className="btn btn-secondary btn-sm" onClick={handleSaveNote}>
            <Check size={14} />
            <span>Enregistrer la note</span>
          </button>
          {savedToast && (
            <span style={{ fontSize: '0.8rem', fontWeight: 700, color: 'var(--status-synced)' }}>
              Enregistré !
            </span>
          )}
        </div>
      </div>
    </div>
  );
}

function MomentCheckCard({ icon: Icon, title, question, checked, onToggle }) {
  if (!question) return null;
  return (
    <button
      type="button"
      onClick={onToggle}
      style={{
        width: '100%',
        textAlign: 'left',
        padding: '12px',
        borderRadius: 'var(--radius-md)',
        border: checked ? '1.5px solid var(--color-tertiary)' : '1px solid var(--border-subtle)',
        backgroundColor: checked ? 'var(--color-tertiary-container)' : 'var(--bg-card-warm)',
        display: 'flex',
        gap: '10px',
        alignItems: 'flex-start'
      }}
    >
      {checked ? (
        <CheckCircle2 size={20} style={{ color: 'var(--color-tertiary)', flexShrink: 0, marginTop: '2px' }} />
      ) : (
        <Circle size={20} style={{ color: 'var(--text-muted)', flexShrink: 0, marginTop: '2px' }} />
      )}
      <div>
        <div style={{ display: 'flex', alignItems: 'center', gap: '6px', fontSize: '0.78rem', fontWeight: 800, color: 'var(--color-primary)' }}>
          <Icon size={14} />
          <span>{title}</span>
        </div>
        <div style={{ fontSize: '0.87rem', lineHeight: 1.45, marginTop: '2px', color: 'var(--text-main)' }}>
          {question}
        </div>
      </div>
    </button>
  );
}

function ColorizedText({ text }) {
  const segments = useMemo(() => colorizeSegments(text), [text]);
  return (
    <>
      {segments.map((seg, idx) =>
        seg.isSyllable ? (
          <span key={idx} className={seg.isBlue ? 'syl-blue' : 'syl-red'}>
            {seg.text}
          </span>
        ) : (
          <React.Fragment key={idx}>{seg.text}</React.Fragment>
        )
      )}
    </>
  );
}
