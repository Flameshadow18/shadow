import React, { useState, useMemo } from 'react';
import {
  ChevronDown,
  ChevronUp,
  ExternalLink,
  Edit3,
  BookOpen,
  ArrowRight,
  Check,
  Share2,
  Copy,
  Calendar,
  Eye,
  EyeOff,
  Sparkles
} from 'lucide-react';

import {
  getMonthIndex,
  getYearMonthFromIndex,
  getMonthRawSessions,
  getDisplayedMonthRange,
  getSessionDate,
  getSessionSundayDate,
  formatDateFr,
  getSessionId,
  getBibleReadingsForOrder,
  getReadingDate,
  getWeeklyBibleReadings,
  getJwSearchUrl
} from '../utils/programEngine.js';

import { ThemeEditorModal } from './ThemeEditorModal.jsx';
import { formatFamilyCodeDisplay } from '../services/firebaseService.js';

export function ProgramTab({
  activeProfile,
  profileState,
  familyId,
  onToggleDone,
  onUpdateNotes,
  onUpdateResource,
  onSetOverride,
  onResetOverride,
  onCopyToPersonal
}) {
  const [showPastMonths, setShowPastMonths] = useState(false);
  const [openMonthIndices, setOpenMonthIndices] = useState(() => {
    const now = new Date();
    const curIdx = getMonthIndex(now.getUTCFullYear(), now.getUTCMonth());
    return new Set([Math.max(0, curIdx)]);
  });

  const [editingSession, setEditingSession] = useState(null);
  const [showShareHelp, setShowShareHelp] = useState(false);
  const [copiedCodeToast, setCopiedCodeToast] = useState(false);
  const [copiedSessionIds, setCopiedSessionIds] = useState({});

  // Mois affichés
  const { curMonthIndex, minMonthIndex, maxMonthIndex } = useMemo(() => {
    return getDisplayedMonthRange(new Date(), showPastMonths);
  }, [showPastMonths]);

  const monthIndices = useMemo(() => {
    const list = [];
    for (let m = minMonthIndex; m <= maxMonthIndex; m++) {
      list.push(m);
    }
    return list;
  }, [minMonthIndex, maxMonthIndex]);

  // Tous les mois pour le calcul de la barre globale
  const allHorizonMonthIndices = useMemo(() => {
    const { maxMonthIndex: totalMax } = getDisplayedMonthRange(new Date(), true);
    const list = [];
    for (let m = 0; m <= totalMax; m++) {
      list.push(m);
    }
    return list;
  }, []);

  // Calcul des lectures bibliques avec leurs dates pour le profil en cours
  const bibleReadingsWithDates = useMemo(() => {
    const b = profileState?.b || {};
    const order = b.o ?? 0;
    const duration = b.d ?? 364;
    const start = b.s || '2026-11-11';
    const ranks = b.rank || [1, 2, 3, 4, 5, 6, 7, 8, 9, 10];
    const groups = getBibleReadingsForOrder(order, ranks);

    return groups.map((g, k) => ({
      ...g,
      date: getReadingDate(start, k, duration)
    }));
  }, [profileState?.b]);

  // Statistiques globales de progression
  const totalSessionsCount = allHorizonMonthIndices.length * 4;
  const completedSessionsCount = useMemo(() => {
    const doneObj = profileState?.done || {};
    return Object.values(doneObj).filter(Boolean).length;
  }, [profileState?.done]);

  const globalPercent = totalSessionsCount > 0
    ? Math.round((completedSessionsCount / totalSessionsCount) * 100)
    : 0;

  const toggleMonth = (mIdx) => {
    setOpenMonthIndices((prev) => {
      const next = new Set(prev);
      if (next.has(mIdx)) {
        next.delete(mIdx);
      } else {
        next.add(mIdx);
      }
      return next;
    });
  };

  const handleCopyCode = async () => {
    if (!familyId) return;
    try {
      await navigator.clipboard.writeText(familyId);
      setCopiedCodeToast(true);
      setTimeout(() => setCopiedCodeToast(false), 2500);
    } catch (e) {
      console.warn("Clipboard access error:", e);
    }
  };

  const handleCopyToPersonal = (sessId, theme, refs) => {
    const success = onCopyToPersonal(theme, refs);
    setCopiedSessionIds((prev) => ({
      ...prev,
      [sessId]: success ? 'added' : 'already'
    }));
    setTimeout(() => {
      setCopiedSessionIds((prev) => {
        const next = { ...prev };
        delete next[sessId];
        return next;
      });
    }, 2500);
  };

  return (
    <div className="page-content">
      {/* Barre d'avancement globale */}
      <div className="card" style={{ marginBottom: '16px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <div>
            <span style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-muted)' }}>
              Avancement global du programme
            </span>
            <div style={{ fontSize: '1.25rem', fontWeight: 700, color: 'var(--text-main)' }}>
              {completedSessionsCount} / {totalSessionsCount} séances ({globalPercent}%)
            </div>
          </div>
          <button
            type="button"
            onClick={() => setShowPastMonths((prev) => !prev)}
            className="btn btn-secondary btn-sm"
            style={{ fontSize: '0.775rem' }}
          >
            {showPastMonths ? <EyeOff size={14} /> : <Eye size={14} />}
            <span>{showPastMonths ? 'Masquer mois passés' : 'Afficher mois passés'}</span>
          </button>
        </div>

        <div className="progress-bar-bg">
          <div
            className="progress-bar-fill"
            style={{ width: `${Math.min(100, Math.max(0, globalPercent))}%` }}
          />
        </div>
      </div>

      {/* Aide repliable dans le profil commun : Code de famille & Partage */}
      {activeProfile === 'family' && (
        <div className="card" style={{ borderLeft: '4px solid var(--color-primary)', marginBottom: '16px' }}>
          <button
            type="button"
            onClick={() => setShowShareHelp((p) => !p)}
            style={{ width: '100%', display: 'flex', justifyContent: 'space-between', alignItems: 'center', textAlign: 'left' }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
              <Share2 size={18} style={{ color: 'var(--color-primary)' }} />
              <span style={{ fontWeight: 600, fontSize: '0.925rem' }}>
                Comment partager ce profil avec mon conjoint ?
              </span>
            </div>
            {showShareHelp ? <ChevronUp size={18} /> : <ChevronDown size={18} />}
          </button>

          {showShareHelp && (
            <div style={{ marginTop: '12px', fontSize: '0.875rem', color: 'var(--text-muted)', borderTop: '1px solid var(--border-subtle)', paddingTop: '12px' }}>
              <p style={{ marginBottom: '10px' }}>
                Ce profil de culte familial est synchronisé en temps réel avec votre conjoint(e).
              </p>

              {familyId ? (
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px', background: 'var(--bg-card-subtle)', padding: '10px 14px', borderRadius: 'var(--radius-sm)', marginBottom: '10px' }}>
                  <div>
                    <div style={{ fontSize: '0.75rem', fontWeight: 600, textTransform: 'uppercase' }}>Votre code de famille</div>
                    <div style={{ fontSize: '1.2rem', fontWeight: 800, letterSpacing: '1px', color: 'var(--color-primary)' }}>
                      {formatFamilyCodeDisplay(familyId)}
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={handleCopyCode}
                    className="btn btn-secondary btn-sm"
                    style={{ marginLeft: 'auto' }}
                  >
                    <Copy size={14} />
                    <span>{copiedCodeToast ? 'Copié !' : 'Copier'}</span>
                  </button>
                </div>
              ) : (
                <p style={{ color: '#EF4444', marginBottom: '8px' }}>
                  Aucun code de famille associé. Veuillez en créer un dans l'onglet « Suivi et réglages ».
                </p>
              )}

              <ol style={{ paddingLeft: '20px', lineHeight: '1.6', fontSize: '0.85rem' }}>
                <li>Votre conjoint(e) installe l'application sur son appareil.</li>
                <li>Il/elle crée son propre compte e-mail + mot de passe.</li>
                <li>Lors du premier lancement (ou dans les réglages), il/elle choisit <strong>« Rejoindre un profil commun »</strong> et saisit ce code.</li>
              </ol>
            </div>
          )}
        </div>
      )}

      {/* Liste des mois repliables */}
      {monthIndices.map((mIdx) => {
        const rawMonth = getMonthRawSessions(mIdx, activeProfile);
        const isOpen = openMonthIndices.has(mIdx);
        const isCurrentMonth = mIdx === curMonthIndex;

        // Nombre de séances faites dans ce mois
        const monthDoneCount = rawMonth.sessions.filter((s) => {
          const sId = getSessionId(mIdx, s.week);
          return Boolean(profileState?.done?.[sId]);
        }).length;

        return (
          <div key={mIdx} className="card" style={{ padding: 0, overflow: 'hidden' }}>
            {/* Entête du mois repliable */}
            <button
              type="button"
              onClick={() => toggleMonth(mIdx)}
              style={{
                width: '100%',
                padding: '14px 16px',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                backgroundColor: isCurrentMonth ? 'var(--bg-card-subtle)' : 'var(--bg-card)',
                borderBottom: isOpen ? '1px solid var(--border-subtle)' : 'none',
                textAlign: 'left'
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                <Calendar size={18} style={{ color: isCurrentMonth ? 'var(--color-primary)' : 'var(--text-muted)' }} />
                <span style={{ fontWeight: 700, fontSize: '1rem', color: isCurrentMonth ? 'var(--color-primary)' : 'var(--text-main)' }}>
                  {rawMonth.name}
                </span>
                {isCurrentMonth && (
                  <span className="badge" style={{ backgroundColor: 'var(--color-primary)', color: '#FFFFFF' }}>
                    Mois en cours
                  </span>
                )}
              </div>

              <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                <span style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--text-muted)' }}>
                  {monthDoneCount} / 4 fait
                </span>
                {isOpen ? <ChevronUp size={18} /> : <ChevronDown size={18} />}
              </div>
            </button>

            {/* Contenu des 4 séances */}
            {isOpen && (
              <div style={{ padding: '14px 16px', display: 'flex', flexDirection: 'column', gap: '14px' }}>
                {rawMonth.sessions.map((rawSess) => {
                  const sId = getSessionId(mIdx, rawSess.week);
                  const isDone = Boolean(profileState?.done?.[sId]);
                  const override = profileState?.ov?.[sId];
                  const displayTheme = override ? override.t : rawSess.theme;
                  const displayRefs = override ? override.r : rawSess.references;
                  const isCustom = Boolean(override);

                  const note = profileState?.notes?.[sId] || '';
                  const chosenArticle = profileState?.res?.[sId] || '';

                  // Calcul date lundi et dimanche
                  const mondayDate = getSessionDate(rawMonth.year, rawMonth.month, rawSess.week);
                  const sundayDate = getSessionSundayDate(rawMonth.year, rawMonth.month, rawSess.week);
                  const weeklyBible = getWeeklyBibleReadings(bibleReadingsWithDates, mondayDate, sundayDate);

                  const jwSearchUrl = getJwSearchUrl(displayTheme);
                  const copyStatus = copiedSessionIds[sId];

                  return (
                    <div
                      key={sId}
                      style={{
                        padding: '14px',
                        borderRadius: 'var(--radius-sm)',
                        backgroundColor: isDone ? 'var(--bg-card-subtle)' : 'var(--bg-card)',
                        border: isDone ? '1px solid var(--border-subtle)' : '1px solid var(--border-subtle)',
                        boxShadow: 'var(--shadow-sm)'
                      }}
                    >
                      {/* Ligne 1 : Case fait, Semaine, Objectif, Badge Personnalisé */}
                      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px', marginBottom: '8px' }}>
                        <label style={{ display: 'inline-flex', alignItems: 'center', gap: '8px', cursor: 'pointer' }}>
                          <input
                            type="checkbox"
                            checked={isDone}
                            onChange={() => onToggleDone(sId)}
                            style={{ width: '20px', height: '20px', accentColor: 'var(--color-primary)', cursor: 'pointer' }}
                          />
                          <span style={{ fontWeight: 700, fontSize: '0.9rem', color: isDone ? 'var(--color-primary)' : 'var(--text-main)' }}>
                            Semaine S{rawSess.week}
                          </span>
                        </label>

                        <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                          <span className="badge" title={`Objectif ${rawSess.week}`}>
                            {rawSess.objective}
                          </span>
                          {isCustom && (
                            <span className="badge badge-custom" title="Thème modifié par vous">
                              personnalisé
                            </span>
                          )}
                        </div>
                      </div>

                      {/* Ligne 2 : Date du lundi */}
                      <div style={{ fontSize: '0.775rem', color: 'var(--text-muted)', marginBottom: '8px' }}>
                        {formatDateFr(mondayDate)}
                      </div>

                      {/* Ligne 3 : Thème en GRAS */}
                      <div style={{ fontSize: '1.05rem', fontWeight: 800, color: 'var(--text-main)', marginBottom: '4px' }}>
                        {displayTheme}
                      </div>

                      {/* Ligne 4 : Références / Matières */}
                      {displayRefs && (
                        <div style={{ fontSize: '0.875rem', color: 'var(--text-muted)', marginBottom: '10px' }}>
                          {displayRefs}
                        </div>
                      )}

                      {/* Ligne 5 : Lecture biblique de la semaine */}
                      {weeklyBible && (
                        <div
                          style={{
                            display: 'inline-flex',
                            alignItems: 'center',
                            gap: '6px',
                            padding: '4px 10px',
                            borderRadius: 'var(--radius-sm)',
                            backgroundColor: 'var(--color-accent-subtle)',
                            color: 'var(--color-accent)',
                            fontSize: '0.775rem',
                            fontWeight: 600,
                            marginBottom: '10px'
                          }}
                        >
                          <BookOpen size={14} />
                          <span>Lecture biblique de la semaine : <strong>{weeklyBible}</strong></span>
                        </div>
                      )}

                      {/* Actions : Chercher sur jw.org + Changer le thème + (profil commun) Vers mon étude personnelle */}
                      <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px', marginBottom: '12px' }}>
                        <a
                          href={jwSearchUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="btn btn-secondary btn-sm"
                          style={{ textDecoration: 'none' }}
                        >
                          <ExternalLink size={14} />
                          <span>Chercher sur jw.org</span>
                        </a>

                        <button
                          type="button"
                          onClick={() => setEditingSession({ ...rawSess, id: sId, theme: displayTheme, references: displayRefs })}
                          className="btn btn-secondary btn-sm"
                        >
                          <Edit3 size={14} />
                          <span>Changer le thème</span>
                        </button>

                        {activeProfile === 'family' && (
                          <button
                            type="button"
                            onClick={() => handleCopyToPersonal(sId, displayTheme, displayRefs)}
                            className="btn btn-secondary btn-sm"
                            title="Copier ce thème dans ma liste privée d'étude personnelle"
                          >
                            <ArrowRight size={14} />
                            <span>
                              {copyStatus === 'added' ? 'Ajouté ✓' : copyStatus === 'already' ? 'Déjà présent' : 'Vers mon étude personnelle'}
                            </span>
                          </button>
                        )}
                      </div>

                      {/* Champ : Article choisi (titre ou lien jw.org) */}
                      <div className="form-group" style={{ marginBottom: '8px' }}>
                        <label className="form-label" style={{ fontSize: '0.75rem', marginBottom: '4px' }}>
                          Article choisi (titre ou lien jw.org)
                        </label>
                        <input
                          type="text"
                          className="form-input"
                          style={{ minHeight: '36px', padding: '6px 10px', fontSize: '0.85rem' }}
                          value={chosenArticle}
                          onChange={(e) => onUpdateResource(sId, e.target.value)}
                          placeholder="Ex : w24.02 p. 8 ou coller l'URL d'un article..."
                        />
                      </div>

                      {/* Champ : Ce que nous avons appris (notes) */}
                      <div className="form-group" style={{ marginBottom: 0 }}>
                        <label className="form-label" style={{ fontSize: '0.75rem', marginBottom: '4px' }}>
                          {activeProfile === 'family' ? 'Ce que nous avons appris (notes communes)' : 'Ce que j\'ai appris (notes personnelles)'}
                        </label>
                        <textarea
                          className="form-textarea"
                          style={{ minHeight: '52px', padding: '6px 10px', fontSize: '0.85rem' }}
                          value={note}
                          onChange={(e) => onUpdateNotes(sId, e.target.value)}
                          placeholder="Points principaux, applications pratiques..."
                          rows={2}
                        />
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        );
      })}

      {/* Modal d'édition de thème */}
      {editingSession && (
        <ThemeEditorModal
          isOpen={Boolean(editingSession)}
          onClose={() => setEditingSession(null)}
          session={editingSession}
          bankThemes={profileState?.bank || []}
          currentOverride={profileState?.ov?.[editingSession.id]}
          onSave={(t, r) => onSetOverride(editingSession.id, t, r)}
          onResetOriginal={() => onResetOverride(editingSession.id)}
        />
      )}
    </div>
  );
}
