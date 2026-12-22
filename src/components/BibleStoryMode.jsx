import React, { useMemo, useState, useEffect } from 'react';
import {
  BookOpen,
  ExternalLink,
  Volume2,
  Square,
  Video,
  Type,
  Accessibility,
  BookmarkPlus,
  Check,
  Sparkles,
  Loader2,
  AlertCircle,
  Settings,
  ChevronDown,
  ChevronUp,
  Clock,
  MessageCircle,
  Lightbulb
} from 'lucide-react';
import { colorizeSegments } from '../utils/syllableColorizer.js';
import {
  AiNotConfiguredError,
  JW_BASE_URLS,
  adaptBibleStory,
  bibleEditionName,
  formatStoryForNotes,
  isAiConfigured,
  suggestBibleStories
} from '../services/aiService.js';

const QUICK_TOPICS = [
  { title: 'David et Goliath', ref: '1 Samuel 17' },
  { title: 'L’arche de Noé', ref: 'Genèse 6-8' },
  { title: 'Daniel et les lions', ref: 'Daniel 6' },
  { title: 'Le bon Samaritain', ref: 'Luc 10:25-37' },
  { title: 'La fidélité de Ruth', ref: 'Ruth 1-4' },
  { title: 'Jésus calme la tempête', ref: 'Marc 4:35-41' }
];

const AUDIENCES = ['2-4 ans', '5-7 ans', '8-11 ans', 'Ados', 'Famille'];
const TONES = ['Chaleureux', 'Captivant', 'Calme (soir)', 'Interactif'];

export function BibleStoryMode({
  language = 'fr',
  childrenAges = [],
  onSaveStoryNote,
  onOpenSettings
}) {
  const urls = JW_BASE_URLS[language] || JW_BASE_URLS.fr;
  const configured = isAiConfigured();

  const [searchQuery, setSearchQuery] = useState('L’arche de Noé');
  const [audience, setAudience] = useState('5-7 ans');
  const [tone, setTone] = useState('Chaleureux');
  const [dyslexiaMode, setDyslexiaMode] = useState(true);
  const [extraInstruction, setExtraInstruction] = useState('');

  // AI suggestions & adapted story state
  const [suggestLoading, setSuggestLoading] = useState(false);
  const [adaptLoading, setAdaptLoading] = useState(false);
  const [aiError, setAiError] = useState(null);
  const [needsConfig, setNeedsConfig] = useState(false);
  const [suggestions, setSuggestions] = useState([]);
  const [adaptedStory, setAdaptedStory] = useState(null);
  const [isSimplifiedActive, setIsSimplifiedActive] = useState(false);

  // Manual reader fallback (accessible without API key)
  const [showManualBox, setShowManualBox] = useState(false);
  const [readerTitle, setReaderTitle] = useState('');
  const [readerRef, setReaderRef] = useState('');
  const [readerText, setReaderText] = useState('');

  const [fontSize, setFontSize] = useState(19);
  const [isSpeaking, setIsSpeaking] = useState(false);
  const [savedToast, setSavedToast] = useState(false);

  useEffect(() => {
    return () => {
      if (typeof window !== 'undefined' && window.speechSynthesis) {
        window.speechSynthesis.cancel();
      }
    };
  }, []);

  const manualParagraphs = useMemo(() => {
    return readerText
      .split(/\n+/)
      .map((p) => p.trim())
      .filter(Boolean);
  }, [readerText]);

  const activeTitle = adaptedStory ? adaptedStory.title : readerTitle;
  const activeRef = adaptedStory ? adaptedStory.bibleReference : readerRef;
  const activeParagraphs = adaptedStory ? adaptedStory.paragraphs : manualParagraphs;
  const activeSourceRef = adaptedStory?.sourceReference || '';

  const handleSuggestStories = async () => {
    setAiError(null);
    setNeedsConfig(false);
    setSuggestLoading(true);
    try {
      const list = await suggestBibleStories({
        passageOrTheme: searchQuery,
        audience,
        childrenAges,
        language
      });
      setSuggestions(list);
    } catch (err) {
      if (err instanceof AiNotConfiguredError) {
        setNeedsConfig(true);
      }
      setAiError(err?.message || 'Impossible de proposer des histoires.');
    } finally {
      setSuggestLoading(false);
    }
  };

  const handleAdaptStory = async (storyTitle, storyRef, forceSimplify = dyslexiaMode) => {
    const cleanTitle = (storyTitle || searchQuery || '').trim();
    if (!cleanTitle) return;

    setAiError(null);
    setNeedsConfig(false);
    setAdaptLoading(true);
    setSavedToast(false);

    try {
      const adapted = await adaptBibleStory({
        title: cleanTitle,
        bibleReference: storyRef || '',
        audience,
        tone,
        childrenAges,
        extraInstruction,
        simplifiedForDyslexia: forceSimplify,
        language
      });
      setAdaptedStory(adapted);
      setIsSimplifiedActive(forceSimplify);
      setReaderTitle(adapted.title);
      setReaderRef(adapted.bibleReference);
      setReaderText(adapted.paragraphs.join('\n\n'));
    } catch (err) {
      if (err instanceof AiNotConfiguredError) {
        setNeedsConfig(true);
      }
      setAiError(err?.message || 'Impossible d’adapter cette histoire.');
    } finally {
      setAdaptLoading(false);
    }
  };

  const toggleSpeak = () => {
    if (typeof window === 'undefined' || !window.speechSynthesis) return;
    if (isSpeaking) {
      window.speechSynthesis.cancel();
      setIsSpeaking(false);
      return;
    }
    const content = [activeTitle, activeRef, ...activeParagraphs].filter(Boolean).join('. ');
    if (!content) return;
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(content);
    utter.lang = language === 'en' ? 'en-US' : language === 'es' ? 'es-ES' : 'fr-FR';
    utter.rate = 0.92;
    utter.onend = () => setIsSpeaking(false);
    utter.onerror = () => setIsSpeaking(false);
    setIsSpeaking(true);
    window.speechSynthesis.speak(utter);
  };

  const handleSaveNote = () => {
    if (!activeTitle && activeParagraphs.length === 0) return;
    if (adaptedStory) {
      onSaveStoryNote?.({
        title: adaptedStory.title,
        ref: adaptedStory.bibleReference,
        text: formatStoryForNotes(adaptedStory, language)
      });
    } else {
      onSaveStoryNote?.({
        title: readerTitle || searchQuery,
        ref: readerRef,
        text: readerText
      });
    }
    setSavedToast(true);
    setTimeout(() => setSavedToast(false), 2500);
  };

  return (
    <div>
      {/* Bandeau sources officielles strictes */}
      <div className="hero-banner">
        <div style={{ display: 'flex', alignItems: 'flex-start', gap: '12px' }}>
          <div className="brand-icon" style={{ width: '44px', height: '44px' }}>
            <BookOpen size={22} />
          </div>
          <div style={{ flex: 1 }}>
            <h3 style={{ fontSize: '1.15rem', fontWeight: 900 }}>
              Mode Lecture d’histoires bibliques
            </h3>
            <p style={{ fontSize: '0.84rem', color: 'var(--text-muted)', marginTop: '3px' }}>
              Toutes les histoires et adaptations IA sont exclusivement basées sur les publications officielles des Témoins de Jéhovah.
            </p>
            <div style={{ marginTop: '8px', display: 'flex', flexWrap: 'wrap', gap: '6px' }}>
              <span className="badge badge-primary">
                Sources : jw.org · wol.jw.org
              </span>
              <span className="badge badge-amber">
                {bibleEditionName(language)}
              </span>
            </div>
          </div>
        </div>
      </div>

      {/* Bannière configuration clé Gemini si absente */}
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
            gap: '10px'
          }}
        >
          <div style={{ display: 'flex', alignItems: 'flex-start', gap: '8px', flex: '1 1 260px' }}>
            <AlertCircle size={18} style={{ flexShrink: 0, marginTop: '2px' }} />
            <span style={{ fontSize: '0.83rem', lineHeight: 1.45 }}>
              Ajoutez votre clé API Gemini dans Paramètres pour activer la suggestion et l’adaptation d’histoires par l’IA. Le lecteur dyslexie manuel reste utilisable immédiatement.
            </span>
          </div>
          <button
            type="button"
            className="btn btn-primary btn-sm"
            onClick={() => onOpenSettings?.()}
          >
            <Settings size={15} />
            <span>Configurer l’IA</span>
          </button>
        </div>
      )}

      {/* Découverte & adaptation IA */}
      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '10px' }}>
          <Sparkles size={18} style={{ color: 'var(--color-primary)' }} />
          <h4 style={{ fontSize: '1rem', fontWeight: 800 }}>
            Proposer &amp; adapter une histoire (IA)
          </h4>
        </div>

        <div className="form-group">
          <label className="form-label" htmlFor="story-search-input">
            Thème, personnage ou récit biblique
          </label>
          <input
            id="story-search-input"
            type="text"
            className="form-input"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Ex. : L’arche de Noé, David et Goliath, Genèse 6..."
          />
        </div>

        <div className="chip-row" style={{ marginBottom: '12px' }}>
          {QUICK_TOPICS.map((topic) => (
            <button
              key={topic.title}
              type="button"
              className={`chip ${searchQuery === topic.title ? 'active' : ''}`}
              onClick={() => {
                setSearchQuery(topic.title);
                setReaderTitle(topic.title);
                setReaderRef(topic.ref);
              }}
            >
              <span>{topic.title}</span>
              <span style={{ opacity: 0.7, fontSize: '0.72rem' }}>({topic.ref})</span>
            </button>
          ))}
        </div>

        <div className="grid-2" style={{ marginBottom: '10px' }}>
          <div>
            <div className="form-label" style={{ marginBottom: '6px' }}>Public / âge</div>
            <div className="chip-row">
              {AUDIENCES.map((aud) => (
                <button
                  key={aud}
                  type="button"
                  className={`chip ${audience === aud ? 'active' : ''}`}
                  onClick={() => setAudience(aud)}
                >
                  {aud}
                </button>
              ))}
            </div>
          </div>

          <div>
            <div className="form-label" style={{ marginBottom: '6px' }}>Ton de la lecture</div>
            <div className="chip-row">
              {TONES.map((t) => (
                <button
                  key={t}
                  type="button"
                  className={`chip ${tone === t ? 'active' : ''}`}
                  onClick={() => setTone(t)}
                >
                  {t}
                </button>
              ))}
            </div>
          </div>
        </div>

        <div className="form-group">
          <label className="form-label" htmlFor="story-extra-inst">
            Consigne particulière pour votre enfant (facultatif)
          </label>
          <input
            id="story-extra-inst"
            type="text"
            className="form-input"
            value={extraInstruction}
            onChange={(e) => setExtraInstruction(e.target.value)}
            placeholder="Ex. : mettre l’accent sur le courage, inclure une question de mime..."
          />
        </div>

        <div className="chip-row" style={{ marginBottom: '12px' }}>
          <button
            type="button"
            className={`chip ${dyslexiaMode ? 'active' : ''}`}
            onClick={() => setDyslexiaMode((v) => !v)}
          >
            <Accessibility size={15} />
            <span>
              Mode dyslexie (texte simplifié +{' '}
              <span className="syl-blue">syl</span>
              <span className="syl-red">la</span>
              <span className="syl-blue">bes</span>)
            </span>
          </button>
        </div>

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px', marginBottom: '12px' }}>
          <button
            type="button"
            className="btn btn-primary btn-sm"
            disabled={suggestLoading || adaptLoading || !configured}
            onClick={handleSuggestStories}
          >
            {suggestLoading ? <Loader2 size={15} className="spin-icon" /> : <Sparkles size={15} />}
            <span>{suggestLoading ? 'Recherche…' : 'Proposer des histoires (IA)'}</span>
          </button>

          <button
            type="button"
            className="btn btn-tonal btn-sm"
            disabled={adaptLoading || suggestLoading || !configured || !searchQuery.trim()}
            onClick={() => {
              const matched = QUICK_TOPICS.find((t) => t.title === searchQuery);
              handleAdaptStory(searchQuery, matched?.ref || readerRef, dyslexiaMode);
            }}
          >
            {adaptLoading ? <Loader2 size={15} className="spin-icon" /> : <BookOpen size={15} />}
            <span>{adaptLoading ? 'Adaptation…' : 'Adapter ce récit (IA)'}</span>
          </button>

          <a
            href={urls.search(searchQuery || 'histoires bibliques')}
            target="_blank"
            rel="noopener noreferrer"
            className="btn btn-secondary btn-sm"
          >
            <ExternalLink size={14} />
            <span>jw.org</span>
          </a>
          <a
            href={urls.wolSearch(searchQuery || 'histoires bibliques')}
            target="_blank"
            rel="noopener noreferrer"
            className="btn btn-secondary btn-sm"
          >
            <ExternalLink size={14} />
            <span>wol.jw.org</span>
          </a>
          <a
            href={urls.bible}
            target="_blank"
            rel="noopener noreferrer"
            className="btn btn-secondary btn-sm"
          >
            <BookOpen size={14} />
            <span>Bible (TMN étude)</span>
          </a>
        </div>

        {aiError && !needsConfig && (
          <div style={{ color: 'var(--error-accent)', fontSize: '0.84rem', marginTop: '6px' }}>
            {aiError}
          </div>
        )}

        {/* Suggestions d'histoires IA */}
        {suggestions.length > 0 && (
          <div style={{ marginTop: '14px', borderTop: '1px solid var(--border-subtle)', paddingTop: '12px' }}>
            <div style={{ fontSize: '0.85rem', fontWeight: 800, marginBottom: '8px' }}>
              Histoires proposées ({suggestions.length})
            </div>
            <div className="grid-2">
              {suggestions.map((item, idx) => (
                <div key={idx} className="card card-subtle" style={{ marginBottom: 0, padding: '12px', display: 'flex', flexDirection: 'column', gap: '6px' }}>
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px' }}>
                    <span className="badge badge-primary">{item.bibleReference || 'Bible'}</span>
                    <span className="badge">
                      <Clock size={12} /> {item.estimatedMinutes} min
                    </span>
                  </div>
                  <div style={{ fontWeight: 800, fontSize: '0.96rem' }}>{item.title}</div>
                  <p style={{ fontSize: '0.82rem', color: 'var(--text-muted)', lineHeight: 1.45 }}>
                    {item.summary}
                  </p>
                  {item.lesson && (
                    <div style={{ fontSize: '0.8rem', fontWeight: 700, color: 'var(--color-primary)' }}>
                      Leçon : {item.lesson}
                    </div>
                  )}
                  {item.sourceReference && (
                    <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                      Source : {item.sourceReference}
                    </div>
                  )}
                  <div style={{ marginTop: 'auto', paddingTop: '6px' }}>
                    <button
                      type="button"
                      className="btn btn-primary btn-sm"
                      disabled={adaptLoading}
                      onClick={() => handleAdaptStory(item.title, item.bibleReference, dyslexiaMode)}
                    >
                      <BookOpen size={14} />
                      <span>Lire à mon enfant</span>
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>

      {/* Lecteur accessible (AI adaptée ou texte collé manuellement) */}
      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '8px', marginBottom: '12px' }}>
          <h4 style={{ fontSize: '1rem', fontWeight: 800 }}>
            Lecteur accessible (Dyslexie &amp; lecture à voix haute)
          </h4>

          <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', gap: '6px' }}>
            <button
              type="button"
              className={`chip ${dyslexiaMode ? 'active' : ''}`}
              onClick={() => setDyslexiaMode((v) => !v)}
            >
              <Accessibility size={15} />
              <span>
                {dyslexiaMode ? (
                  <>
                    <span className="syl-blue">Syl</span>
                    <span className="syl-red">la</span>
                    <span className="syl-blue">bes</span>
                  </>
                ) : (
                  'Syllabes bleu/rouge'
                )}
              </span>
            </button>

            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => setFontSize((s) => Math.max(15, s - 2))}
              aria-label="Réduire la taille du texte"
            >
              A-
            </button>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => setFontSize((s) => Math.min(30, s + 2))}
              aria-label="Agrandir la taille du texte"
            >
              <Type size={14} />
              <span>A+</span>
            </button>

            <button
              type="button"
              className="btn btn-tonal btn-sm"
              onClick={toggleSpeak}
              disabled={!activeTitle && activeParagraphs.length === 0}
            >
              {isSpeaking ? <Square size={14} /> : <Volume2 size={15} />}
              <span>{isSpeaking ? 'Arrêter' : 'Écouter'}</span>
            </button>
          </div>
        </div>

        {(activeTitle || activeParagraphs.length > 0) && (
          <div
            className={`story-reader-box ${dyslexiaMode ? 'dyslexia-active' : ''}`}
            style={{ marginBottom: '12px', fontSize: `${fontSize}px` }}
          >
            {activeTitle && (
              <div style={{ fontSize: `${Math.min(34, fontSize + 5)}px`, fontWeight: 900, marginBottom: '6px' }}>
                {dyslexiaMode ? <ColorizedText text={activeTitle} /> : activeTitle}
              </div>
            )}

            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px', marginBottom: '12px' }}>
              {activeRef && (
                <span className="badge badge-primary">{activeRef}</span>
              )}
              <span className="badge badge-amber">{bibleEditionName(language)}</span>
              {adaptedStory?.ageLabel && (
                <span className="badge">{adaptedStory.ageLabel}</span>
              )}
              {adaptedStory?.readAloudMinutes && (
                <span className="badge">
                  <Clock size={12} /> {adaptedStory.readAloudMinutes} min
                </span>
              )}
              {isSimplifiedActive && (
                <span className="badge badge-green">Texte simplifié</span>
              )}
              {activeSourceRef && (
                <span className="badge">{activeSourceRef}</span>
              )}
            </div>

            {activeParagraphs.map((p, idx) => (
              <p key={idx} style={{ marginBottom: idx === activeParagraphs.length - 1 ? 0 : '16px' }}>
                {dyslexiaMode ? <ColorizedText text={p} /> : p}
              </p>
            ))}

            {adaptedStory?.parentTip && (
              <div className="card card-subtle" style={{ marginTop: '14px', marginBottom: '8px', fontSize: '0.84rem', padding: '10px 12px' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '6px', fontWeight: 800, color: 'var(--color-primary)', marginBottom: '3px' }}>
                  <Lightbulb size={15} />
                  <span>Conseil pour le parent</span>
                </div>
                {adaptedStory.parentTip}
              </div>
            )}

            {adaptedStory?.spiritualLesson && (
              <div style={{ marginTop: '10px', fontSize: '0.88rem', fontWeight: 800, color: 'var(--color-primary)' }}>
                Leçon spirituelle : {adaptedStory.spiritualLesson}
              </div>
            )}

            {adaptedStory?.discussionQuestions?.length > 0 && (
              <div style={{ marginTop: '10px', fontSize: '0.85rem' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '6px', fontWeight: 800, marginBottom: '4px' }}>
                  <MessageCircle size={15} />
                  <span>Questions pour échanger</span>
                </div>
                <ul style={{ paddingLeft: '18px', lineHeight: 1.55 }}>
                  {adaptedStory.discussionQuestions.map((q, qi) => (
                    <li key={qi}>{q}</li>
                  ))}
                </ul>
              </div>
            )}

            {adaptedStory?.closingThought && (
              <div style={{ marginTop: '10px', fontSize: '0.84rem', fontStyle: 'italic', color: 'var(--text-muted)' }}>
                {adaptedStory.closingThought}
              </div>
            )}

            <div style={{ marginTop: '16px', paddingTop: '12px', borderTop: '1px solid var(--border-subtle)', display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
              <button type="button" className="btn btn-primary btn-sm" onClick={handleSaveNote}>
                {savedToast ? <Check size={15} /> : <BookmarkPlus size={15} />}
                <span>{savedToast ? 'Enregistré en note' : 'Enregistrer en note'}</span>
              </button>

              {dyslexiaMode && adaptedStory && !isSimplifiedActive && configured && (
                <button
                  type="button"
                  className="btn btn-tonal btn-sm"
                  disabled={adaptLoading}
                  onClick={() => handleAdaptStory(adaptedStory.title, adaptedStory.bibleReference, true)}
                >
                  {adaptLoading ? <Loader2 size={14} className="spin-icon" /> : <Sparkles size={14} />}
                  <span>Simplifier le texte (IA)</span>
                </button>
              )}

              <a
                href={urls.wolSearch(activeRef || activeTitle)}
                target="_blank"
                rel="noopener noreferrer"
                className="btn btn-secondary btn-sm"
              >
                <ExternalLink size={14} />
                <span>Vérifier sur wol.jw.org</span>
              </a>

              <a
                href={urls.bible}
                target="_blank"
                rel="noopener noreferrer"
                className="btn btn-secondary btn-sm"
              >
                <BookOpen size={14} />
                <span>Lire dans la TMN étude</span>
              </a>
            </div>
          </div>
        )}

        {/* Option manuelle compacte : coller un récit sans clé API */}
        <button
          type="button"
          className="btn btn-secondary btn-sm"
          onClick={() => setShowManualBox((v) => !v)}
          style={{ width: '100%', justifyContent: 'space-between' }}
        >
          <span>Coller manuellement un récit depuis jw.org / wol.jw.org</span>
          {showManualBox ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
        </button>

        {showManualBox && (
          <div style={{ marginTop: '12px' }}>
            <div className="grid-2">
              <div className="form-group">
                <label className="form-label" htmlFor="story-reader-title">Titre du récit</label>
                <input
                  id="story-reader-title"
                  type="text"
                  className="form-input"
                  value={readerTitle}
                  onChange={(e) => {
                    setAdaptedStory(null);
                    setIsSimplifiedActive(false);
                    setReaderTitle(e.target.value);
                  }}
                  placeholder="Ex. : L’arche de Noé"
                />
              </div>
              <div className="form-group">
                <label className="form-label" htmlFor="story-reader-ref">Référence biblique (TMN étude)</label>
                <input
                  id="story-reader-ref"
                  type="text"
                  className="form-input"
                  value={readerRef}
                  onChange={(e) => {
                    setAdaptedStory(null);
                    setIsSimplifiedActive(false);
                    setReaderRef(e.target.value);
                  }}
                  placeholder="Ex. : Genèse 6-8"
                />
              </div>
            </div>

            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label" htmlFor="story-reader-text">
                Texte du récit (coloration syllabique bleu/rouge automatique)
              </label>
              <textarea
                id="story-reader-text"
                className="form-textarea"
                rows={4}
                value={readerText}
                onChange={(e) => {
                  setAdaptedStory(null);
                  setIsSimplifiedActive(false);
                  setReaderText(e.target.value);
                }}
                placeholder="Collez le texte issu de jw.org ou wol.jw.org…"
              />
            </div>
          </div>
        )}
      </div>

      {/* Accessibilité enfants sourds (LSF) */}
      <div className="card card-subtle">
        <div style={{ display: 'flex', alignItems: 'flex-start', gap: '10px' }}>
          <Video size={20} style={{ color: 'var(--color-primary)', marginTop: '2px', flexShrink: 0 }} />
          <div>
            <h4 style={{ fontSize: '0.96rem', fontWeight: 800 }}>
              Enfants sourds — Vidéos en LSF
            </h4>
            <p style={{ fontSize: '0.83rem', color: 'var(--text-muted)', marginTop: '4px', lineHeight: 1.5 }}>
              La génération automatique d’une vidéo en langue des signes (LSF) par l’IA n’est pas encore possible de manière fiable. Pour des vidéos authentiques et vérifiées en LSF, accédez directement à la bibliothèque officielle sur jw.org.
            </p>
            <a
              href={urls.lsf}
              target="_blank"
              rel="noopener noreferrer"
              className="btn btn-secondary btn-sm"
              style={{ marginTop: '10px' }}
            >
              <ExternalLink size={15} />
              <span>Ouvrir les vidéos LSF (jw.org)</span>
            </a>
          </div>
        </div>
      </div>
    </div>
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
