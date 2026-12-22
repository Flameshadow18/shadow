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
  Check
} from 'lucide-react';
import { colorizeSegments } from '../utils/syllableColorizer.js';

const JW_URLS = {
  fr: {
    base: 'https://www.jw.org/fr/',
    search: (q) => `https://www.jw.org/fr/recherche/?q=${encodeURIComponent(q)}`,
    wol: (q) => `https://wol.jw.org/fr/wol/s/r30/lp-f?q=${encodeURIComponent(q)}`,
    wolHome: 'https://wol.jw.org/fr/wol/h/r30/lp-f',
    bible: 'https://www.jw.org/fr/bibliotheque/bible/nwt/livres/',
    lsf: 'https://www.jw.org/fsl/'
  },
  en: {
    base: 'https://www.jw.org/en/',
    search: (q) => `https://www.jw.org/en/search/?q=${encodeURIComponent(q)}`,
    wol: (q) => `https://wol.jw.org/en/wol/s/r1/lp-e?q=${encodeURIComponent(q)}`,
    wolHome: 'https://wol.jw.org/en/wol/h/r1/lp-e',
    bible: 'https://www.jw.org/en/library/bible/nwt/books/',
    lsf: 'https://www.jw.org/en/search/?q=sign+language+bible+stories'
  },
  es: {
    base: 'https://www.jw.org/es/',
    search: (q) => `https://www.jw.org/es/busqueda/?q=${encodeURIComponent(q)}`,
    wol: (q) => `https://wol.jw.org/es/wol/s/r4/lp-s?q=${encodeURIComponent(q)}`,
    wolHome: 'https://wol.jw.org/es/wol/h/r4/lp-s',
    bible: 'https://www.jw.org/es/biblioteca/biblia/nwt/libros/',
    lsf: 'https://www.jw.org/es/busqueda/?q=lengua+de+se%C3%B1as+historias+b%C3%ADblicas'
  }
};

const QUICK_TOPICS = [
  { title: 'David et Goliath', ref: '1 Samuel 17' },
  { title: "L'arche de Noé", ref: 'Genèse 6-8' },
  { title: 'Daniel et les lions', ref: 'Daniel 6' },
  { title: 'Le bon Samaritain', ref: 'Luc 10:25-37' },
  { title: 'La fidélité de Ruth', ref: 'Ruth 1-4' },
  { title: 'Jésus calme la tempête', ref: 'Marc 4:35-41' }
];

export function BibleStoryMode({ language = 'fr', onSaveStoryNote }) {
  const urls = JW_URLS[language] || JW_URLS.fr;
  const [searchQuery, setSearchQuery] = useState('L’arche de Noé');
  const [readerTitle, setReaderTitle] = useState('');
  const [readerRef, setReaderRef] = useState('');
  const [readerText, setReaderText] = useState('');
  const [dyslexiaMode, setDyslexiaMode] = useState(true);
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

  const paragraphs = useMemo(() => {
    return readerText
      .split(/\n+/)
      .map((p) => p.trim())
      .filter(Boolean);
  }, [readerText]);

  const toggleSpeak = () => {
    if (typeof window === 'undefined' || !window.speechSynthesis) return;
    if (isSpeaking) {
      window.speechSynthesis.cancel();
      setIsSpeaking(false);
      return;
    }
    const content = [readerTitle, readerRef, ...paragraphs].filter(Boolean).join('. ');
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
    if (!readerTitle && !readerText) return;
    onSaveStoryNote?.({
      title: readerTitle || searchQuery,
      ref: readerRef,
      text: readerText
    });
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
              Toutes les histoires et recherches renvoient exclusivement vers les publications officielles des Témoins de Jéhovah.
            </p>
            <div style={{ marginTop: '8px', display: 'flex', flexWrap: 'wrap', gap: '6px' }}>
              <span className="badge badge-primary">
                Sources : jw.org · wol.jw.org
              </span>
              <span className="badge badge-amber">
                La Bible. Traduction du monde nouveau (édition d’étude)
              </span>
            </div>
          </div>
        </div>
      </div>

      {/* Recherche officielle & accès rapides */}
      <div className="card">
        <div className="form-group">
          <label className="form-label" htmlFor="story-search-input">
            Rechercher une histoire ou un récit biblique officiel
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

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
          <a
            href={urls.search(searchQuery || 'histoires bibliques')}
            target="_blank"
            rel="noopener noreferrer"
            className="btn btn-primary btn-sm"
          >
            <ExternalLink size={15} />
            <span>Ouvrir sur jw.org</span>
          </a>
          <a
            href={urls.wol(searchQuery || 'histoires bibliques')}
            target="_blank"
            rel="noopener noreferrer"
            className="btn btn-tonal btn-sm"
          >
            <ExternalLink size={15} />
            <span>Ouvrir sur wol.jw.org</span>
          </a>
          <a
            href={urls.bible}
            target="_blank"
            rel="noopener noreferrer"
            className="btn btn-secondary btn-sm"
          >
            <BookOpen size={15} />
            <span>Bible (TMN édition d’étude)</span>
          </a>
        </div>
      </div>

      {/* Lecteur accessible avec syllabes bleu/rouge (dyslexie) & lecture vocale */}
      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '8px', marginBottom: '12px' }}>
          <h4 style={{ fontSize: '1rem', fontWeight: 800 }}>
            Lecteur accessible (Dyslexie & lecture à voix haute)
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
              disabled={!readerTitle && paragraphs.length === 0}
            >
              {isSpeaking ? <Square size={14} /> : <Volume2 size={15} />}
              <span>{isSpeaking ? 'Arrêter' : 'Écouter'}</span>
            </button>
          </div>
        </div>

        <div className="grid-2">
          <div className="form-group">
            <label className="form-label" htmlFor="story-reader-title">Titre du récit</label>
            <input
              id="story-reader-title"
              type="text"
              className="form-input"
              value={readerTitle}
              onChange={(e) => setReaderTitle(e.target.value)}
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
              onChange={(e) => setReaderRef(e.target.value)}
              placeholder="Ex. : Genèse 6-8"
            />
          </div>
        </div>

        <div className="form-group">
          <label className="form-label" htmlFor="story-reader-text">
            Collez ici un récit depuis jw.org ou wol.jw.org pour activer la coloration syllabique bleu/rouge
          </label>
          <textarea
            id="story-reader-text"
            className="form-textarea"
            rows={4}
            value={readerText}
            onChange={(e) => setReaderText(e.target.value)}
            placeholder="Collez le texte issu de jw.org ou wol.jw.org…"
          />
        </div>

        {(readerTitle || paragraphs.length > 0) && (
          <div
            className={`story-reader-box ${dyslexiaMode ? 'dyslexia-active' : ''}`}
            style={{ marginTop: '10px', fontSize: `${fontSize}px` }}
          >
            {readerTitle && (
              <div style={{ fontSize: `${Math.min(34, fontSize + 5)}px`, fontWeight: 900, marginBottom: '6px' }}>
                {dyslexiaMode ? <ColorizedText text={readerTitle} /> : readerTitle}
              </div>
            )}
            {readerRef && (
              <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)', marginBottom: '14px' }}>
                {readerRef} · La Bible. Traduction du monde nouveau (édition d’étude)
              </div>
            )}
            {paragraphs.map((p, idx) => (
              <p key={idx} style={{ marginBottom: idx === paragraphs.length - 1 ? 0 : '16px' }}>
                {dyslexiaMode ? <ColorizedText text={p} /> : p}
              </p>
            ))}

            <div style={{ marginTop: '16px', paddingTop: '12px', borderTop: '1px solid var(--border-subtle)', display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
              <button type="button" className="btn btn-primary btn-sm" onClick={handleSaveNote}>
                {savedToast ? <Check size={15} /> : <BookmarkPlus size={15} />}
                <span>{savedToast ? 'Enregistré en note' : 'Enregistrer en note'}</span>
              </button>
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
