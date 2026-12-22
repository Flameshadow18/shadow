import React, { useState, useMemo } from 'react';
import {
  ChevronDown,
  ChevronUp,
  ExternalLink,
  Edit3,
  BookOpen,
  ArrowRight,
  Share2,
  Copy,
  Calendar,
  Eye,
  EyeOff,
  Users,
  User,
  Sparkles,
  Clock,
  Gamepad2
} from 'lucide-react';

import {
  getMonthIndex,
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
import { ThemesTab } from './ThemesTab.jsx';
import { AiProgramModal } from './AiProgramModal.jsx';
import { AiActivitiesModal } from './AiActivitiesModal.jsx';
import { formatFamilyCodeDisplay } from '../services/firebaseService.js';

const HORIZON_OPTIONS = [
  { id: '1w', label: '1 semaine', months: 1, oneWeekOnly: true },
  { id: '1m', label: '1 mois', months: 1 },
  { id: '3m', label: '3 mois', months: 3 },
  { id: '6m', label: '6 mois', months: 6 },
  { id: '1y', label: '1 an', months: 12 }
];

export function ProgramTab({
  activeProfile,
  profileState,
  familyId,
  situationProfile,
  onToggleDone,
  onUpdateNotes,
  onUpdateResource,
  onSetOverride,
  onResetOverride,
  onCopyToPersonal,
  onAddTheme,
  onUpdateTheme,
  onDeleteTheme,
  onResetThemes,
  language = 'fr',
  onApplyGeneratedSessions,
  onOpenSettings
}) {
  const [subView, setSubView] = useState('schedule'); // 'schedule' | 'themes'
  const [horizon, setHorizon] = useState('3m');
  const [showPastMonths, setShowPastMonths] = useState(false);
  const [openMonthIndices, setOpenMonthIndices] = useState(() => {
    const now = new Date();
    const curIdx = getMonthIndex(now.getUTCFullYear(), now.getUTCMonth());
    return new Set([Math.max(0, curIdx)]);
  });

  const [editingSession, setEditingSession] = useState(null);
  const [showAiProgramModal, setShowAiProgramModal] = useState(false);
  const [activitySession, setActivitySession] = useState(null);
  const [showShareHelp, setShowShareHelp] = useState(false);
  const [copiedCodeToast, setCopiedCodeToast] = useState(false);
  const [copiedSessionIds, setCopiedSessionIds] = useState({});

  const isFamily = activeProfile === 'family';
  const todayIso = useMemo(() => new Date().toISOString().split('T')[0], []);
  const selectedHorizonObj = HORIZON_OPTIONS.find((h) => h.id === horizon) || HORIZON_OPTIONS[2];

  const { curMonthIndex, maxMonthIndex } = useMemo(() => {
    return getDisplayedMonthRange(new Date(), showPastMonths);
  }, [showPastMonths]);

  const safeCurMonthIndex = Math.max(0, curMonthIndex);

  const monthIndices = useMemo(() => {
    const startIdx = showPastMonths ? 0 : safeCurMonthIndex;
    const endIdx = Math.min(maxMonthIndex, safeCurMonthIndex + selectedHorizonObj.months - 1);
    const list = [];
    for (let m = startIdx; m <= endIdx; m++) {
      list.push(m);
    }
    return list;
  }, [showPastMonths, safeCurMonthIndex, maxMonthIndex, selectedHorizonObj.months]);

  const bibleReadingsWithDates = useMemo(() => {
    const b = profileState?.b || {};
    const order = b.o ?? 0;
    const duration = b.d ?? 364;
    const start = b.s || todayIso;
    const ranks = b.rank || [1, 2, 3, 4, 5, 6, 7, 8, 9, 10];
    const groups = getBibleReadingsForOrder(order, ranks);
    return groups.map((g, k) => ({
      ...g,
      date: getReadingDate(start, k, duration)
    }));
  }, [profileState?.b, todayIso]);

  const allHorizonMonthIndices = useMemo(() => {
    const { maxMonthIndex: totalMax } = getDisplayedMonthRange(new Date(), true);
    const list = [];
    for (let m = 0; m <= totalMax; m++) list.push(m);
    return list;
  }, []);

  const totalSessionsCount = allHorizonMonthIndices.length * 4;
  const completedSessionsCount = useMemo(() => {
    return Object.values(profileState?.done || {}).filter(Boolean).length;
  }, [profileState?.done]);

  const globalPercent = totalSessionsCount > 0
    ? Math.round((completedSessionsCount / totalSessionsCount) * 100)
    : 0;

  const toggleMonth = (mIdx) => {
    setOpenMonthIndices((prev) => {
      const next = new Set(prev);
      if (next.has(mIdx)) next.delete(mIdx);
      else next.add(mIdx);
      return next;
    });
  };

  const handleCopyCode = async () => {
    if (!familyId) return;
    try {
      await navigator.clipboard.writeText(familyId);
      setCopiedCodeToast(true);
      setTimeout(() => setCopiedCodeToast(false), 2500);
    } catch (_) {}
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

  const durationMin = isFamily
    ? (situationProfile?.familyDurationMin || 60)
    : (situationProfile?.personalDurationMin || 45);

  return (
    <div className="page-content">
      {/* Bandeau de bienvenue de l'onglet */}
      <div className="hero-banner">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '12px' }}>
          <div>
            <span className={`badge ${isFamily ? 'badge-primary' : 'badge-green'}`} style={{ marginBottom: '6px' }}>
              {isFamily ? <Users size={13} /> : <User size={13} />}
              <span>{isFamily ? 'Culte familial · partagé' : 'Étude individuelle · privée'}</span>
            </span>
            <h2 style={{ fontSize: '1.35rem', fontWeight: 900, color: 'var(--text-main)' }}>
              {isFamily ? 'Programme de culte familial' : 'Programme d’étude individuelle'}
            </h2>
            <p style={{ fontSize: '0.84rem', color: 'var(--text-muted)', marginTop: '3px', display: 'flex', alignItems: 'center', gap: '10px', flexWrap: 'wrap' }}>
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                <Clock size={14} /> {durationMin} min / semaine
              </span>
              <span>· {completedSessionsCount} / {totalSessionsCount} séances ({globalPercent}%)</span>
            </p>
          </div>

          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
            <button
              type="button"
              onClick={() => setShowAiProgramModal(true)}
              className="btn btn-primary btn-sm"
            >
              <Sparkles size={14} />
              <span>Générer avec l’IA</span>
            </button>
            <button
              type="button"
              onClick={() => setShowPastMonths((prev) => !prev)}
              className="btn btn-secondary btn-sm"
            >
              {showPastMonths ? <EyeOff size={14} /> : <Eye size={14} />}
              <span>{showPastMonths ? 'Masquer passés' : 'Voir passés'}</span>
            </button>
          </div>
        </div>

        <div className="progress-bar-bg" style={{ marginTop: '12px' }}>
          <div
            className="progress-bar-fill"
            style={{ width: `${Math.min(100, Math.max(0, globalPercent))}%` }}
          />
        </div>
      </div>

      {/* Sous-onglets : Programme | Mes thèmes */}
      <div className="segmented-tabs" role="tablist">
        <button
          type="button"
          role="tab"
          aria-selected={subView === 'schedule'}
          className={`segmented-tab ${subView === 'schedule' ? 'active' : ''}`}
          onClick={() => setSubView('schedule')}
        >
          <Calendar size={16} />
          <span>Programme</span>
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={subView === 'themes'}
          className={`segmented-tab ${subView === 'themes' ? 'active' : ''}`}
          onClick={() => setSubView('themes')}
        >
          <Sparkles size={16} />
          <span>Mes thèmes ({(profileState?.bank || []).length})</span>
        </button>
      </div>

      {subView === 'themes' ? (
        <ThemesTab
          embedded
          activeProfile={activeProfile}
          themes={profileState?.bank || []}
          onAddTheme={onAddTheme}
          onUpdateTheme={onUpdateTheme}
          onDeleteTheme={onDeleteTheme}
          onResetThemes={onResetThemes}
          onCopyToPersonal={onCopyToPersonal}
          language={language}
          childrenAges={situationProfile?.childrenAges || []}
          onOpenSettings={onOpenSettings}
        />
      ) : (
        <>
          {/* Sélecteur d'horizon : 1 semaine, 1 mois, 3 mois, 6 mois, 1 an */}
          <div className="card card-subtle" style={{ padding: '12px 14px' }}>
            <div style={{ fontSize: '0.78rem', fontWeight: 700, color: 'var(--text-muted)', marginBottom: '8px' }}>
              Horizon affiché (à partir de la semaine en cours)
            </div>
            <div className="chip-row">
              {HORIZON_OPTIONS.map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  className={`chip ${horizon === opt.id ? 'active' : ''}`}
                  onClick={() => {
                    setHorizon(opt.id);
                    if (opt.months >= 1) {
                      setOpenMonthIndices((prev) => new Set([...prev, safeCurMonthIndex]));
                    }
                  }}
                >
                  {opt.label}
                </button>
              ))}
            </div>
          </div>

          {/* Partage couple */}
          {isFamily && (
            <div className="card" style={{ borderLeft: '4px solid var(--color-primary)' }}>
              <button
                type="button"
                onClick={() => setShowShareHelp((p) => !p)}
                style={{ width: '100%', display: 'flex', justifyContent: 'space-between', alignItems: 'center', textAlign: 'left' }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                  <Share2 size={18} style={{ color: 'var(--color-primary)' }} />
                  <span style={{ fontWeight: 700, fontSize: '0.92rem' }}>
                    Partager ce culte familial avec mon conjoint
                  </span>
                </div>
                {showShareHelp ? <ChevronUp size={18} /> : <ChevronDown size={18} />}
              </button>

              {showShareHelp && (
                <div style={{ marginTop: '12px', fontSize: '0.86rem', color: 'var(--text-muted)', borderTop: '1px solid var(--border-subtle)', paddingTop: '12px' }}>
                  {familyId ? (
                    <div style={{ display: 'flex', alignItems: 'center', gap: '10px', background: 'var(--bg-card-subtle)', padding: '10px 14px', borderRadius: 'var(--radius-sm)', marginBottom: '10px' }}>
                      <div>
                        <div style={{ fontSize: '0.72rem', fontWeight: 700, textTransform: 'uppercase' }}>Code de famille</div>
                        <div style={{ fontSize: '1.18rem', fontWeight: 900, letterSpacing: '1px', color: 'var(--color-primary)' }}>
                          {formatFamilyCodeDisplay(familyId)}
                        </div>
                      </div>
                      <button type="button" onClick={handleCopyCode} className="btn btn-secondary btn-sm" style={{ marginLeft: 'auto' }}>
                        <Copy size={14} />
                        <span>{copiedCodeToast ? 'Copié !' : 'Copier'}</span>
                      </button>
                    </div>
                  ) : (
                    <p style={{ color: 'var(--error-accent)', marginBottom: '8px' }}>
                      Créez un code de famille depuis l’icône Paramètres (roue dentée).
                    </p>
                  )}
                  <p>
                    Votre conjoint(e) rejoint ce foyer avec ce code ; seule la partie Culte familial est partagée.
                  </p>
                </div>
              )}
            </div>
          )}

          {/* Liste des mois */}
          {monthIndices.map((mIdx) => {
            const rawMonth = getMonthRawSessions(mIdx, activeProfile);
            const isOpen = openMonthIndices.has(mIdx) || selectedHorizonObj.oneWeekOnly;
            const isCurrentMonth = mIdx === safeCurMonthIndex;

            const monthDoneCount = rawMonth.sessions.filter((s) => {
              const sId = getSessionId(mIdx, s.week);
              return Boolean(profileState?.done?.[sId]);
            }).length;

            // Pour l'horizon "1 semaine", sélectionner uniquement la semaine en cours (ou la première à venir)
            const sessionsWithDates = rawMonth.sessions.map((rawSess) => {
              const mondayDate = getSessionDate(rawMonth.year, rawMonth.month, rawSess.week);
              const sundayDate = getSessionSundayDate(rawMonth.year, rawMonth.month, rawSess.week);
              return { rawSess, mondayDate, sundayDate };
            });

            const displayedSessions = selectedHorizonObj.oneWeekOnly && isCurrentMonth
              ? (() => {
                  const active = sessionsWithDates.find(
                    ({ mondayDate, sundayDate }) => todayIso >= mondayDate && todayIso <= sundayDate
                  ) || sessionsWithDates.find(({ mondayDate }) => mondayDate >= todayIso) || sessionsWithDates[0];
                  return active ? [active] : sessionsWithDates.slice(0, 1);
                })()
              : sessionsWithDates;

            return (
              <div key={mIdx} className="card" style={{ padding: 0, overflow: 'hidden' }}>
                <button
                  type="button"
                  onClick={() => toggleMonth(mIdx)}
                  style={{
                    width: '100%',
                    padding: '14px 18px',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    backgroundColor: isCurrentMonth ? 'var(--bg-card-warm)' : 'var(--bg-card)',
                    borderBottom: isOpen ? '1px solid var(--border-subtle)' : 'none',
                    textAlign: 'left'
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
                    <Calendar size={18} style={{ color: isCurrentMonth ? 'var(--color-primary)' : 'var(--text-muted)' }} />
                    <span style={{ fontWeight: 800, fontSize: '1rem', color: isCurrentMonth ? 'var(--color-primary)' : 'var(--text-main)' }}>
                      {rawMonth.name}
                    </span>
                    {isCurrentMonth && (
                      <span className="badge badge-primary">
                        {selectedHorizonObj.oneWeekOnly ? 'Semaine en cours' : 'Mois en cours'}
                      </span>
                    )}
                  </div>

                  <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                    <span style={{ fontSize: '0.8rem', fontWeight: 700, color: 'var(--text-muted)' }}>
                      {monthDoneCount} / 4
                    </span>
                    {isOpen ? <ChevronUp size={18} /> : <ChevronDown size={18} />}
                  </div>
                </button>

                {isOpen && (
                  <div style={{ padding: '14px 16px', display: 'flex', flexDirection: 'column', gap: '14px' }}>
                    {displayedSessions.map(({ rawSess, mondayDate, sundayDate }) => {
                      const sId = getSessionId(mIdx, rawSess.week);
                      const isDone = Boolean(profileState?.done?.[sId]);
                      const isCurrentWeek = todayIso >= mondayDate && todayIso <= sundayDate;
                      const override = profileState?.ov?.[sId];
                      const displayTheme = override ? override.t : rawSess.theme;
                      const displayRefs = override ? override.r : rawSess.references;
                      const isCustom = Boolean(override);

                      const note = profileState?.notes?.[sId] || '';
                      const chosenArticle = profileState?.res?.[sId] || '';
                      const weeklyBible = getWeeklyBibleReadings(bibleReadingsWithDates, mondayDate, sundayDate);

                      const jwSearchUrl = getJwSearchUrl(displayTheme);
                      const wolSearchUrl = `https://wol.jw.org/fr/wol/s/r30/lp-f?q=${encodeURIComponent(displayTheme)}`;
                      const copyStatus = copiedSessionIds[sId];

                      return (
                        <div
                          key={sId}
                          style={{
                            padding: '15px',
                            borderRadius: 'var(--radius-md)',
                            backgroundColor: isDone ? 'var(--bg-card-subtle)' : 'var(--bg-card-warm)',
                            border: isCurrentWeek
                              ? '1.5px solid var(--color-primary)'
                              : '1px solid var(--border-subtle)'
                          }}
                        >
                          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px', flexWrap: 'wrap', marginBottom: '6px' }}>
                            <label style={{ display: 'inline-flex', alignItems: 'center', gap: '8px', cursor: 'pointer' }}>
                              <input
                                type="checkbox"
                                checked={isDone}
                                onChange={() => onToggleDone(sId)}
                                style={{ width: '20px', height: '20px', accentColor: 'var(--color-primary)', cursor: 'pointer' }}
                              />
                              <span style={{ fontWeight: 800, fontSize: '0.92rem', color: isDone ? 'var(--color-primary)' : 'var(--text-main)' }}>
                                Semaine S{rawSess.week}
                              </span>
                            </label>

                            <div style={{ display: 'flex', alignItems: 'center', gap: '6px', flexWrap: 'wrap' }}>
                              {isCurrentWeek && <span className="badge badge-primary">Cette semaine</span>}
                              <span className="badge">{rawSess.objective}</span>
                              {isCustom && <span className="badge badge-amber">personnalisé</span>}
                            </div>
                          </div>

                          <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)', marginBottom: '8px' }}>
                            {formatDateFr(mondayDate)}
                          </div>

                          <div style={{ fontSize: '1.05rem', fontWeight: 800, color: 'var(--text-main)', marginBottom: '4px' }}>
                            {displayTheme}
                          </div>

                          {displayRefs && (
                            <div style={{ fontSize: '0.86rem', color: 'var(--text-muted)', marginBottom: '10px' }}>
                              {displayRefs}
                            </div>
                          )}

                          {weeklyBible && (
                            <div
                              className="badge badge-amber"
                              style={{ marginBottom: '10px', padding: '5px 10px', borderRadius: 'var(--radius-sm)' }}
                            >
                              <BookOpen size={14} />
                              <span>Lecture biblique : <strong>{weeklyBible}</strong></span>
                            </div>
                          )}

                          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px', marginBottom: '12px' }}>
                            <a href={jwSearchUrl} target="_blank" rel="noopener noreferrer" className="btn btn-tonal btn-sm">
                              <ExternalLink size={14} />
                              <span>jw.org</span>
                            </a>
                            <a href={wolSearchUrl} target="_blank" rel="noopener noreferrer" className="btn btn-secondary btn-sm">
                              <ExternalLink size={14} />
                              <span>wol.jw.org</span>
                            </a>
                            <button
                              type="button"
                              onClick={() => setActivitySession({
                                id: sId,
                                theme: displayTheme,
                                references: displayRefs,
                                notes: note
                              })}
                              className="btn btn-tonal btn-sm"
                            >
                              <Gamepad2 size={14} />
                              <span>Activités ludiques (IA)</span>
                            </button>
                            <button
                              type="button"
                              onClick={() => setEditingSession({ ...rawSess, id: sId, theme: displayTheme, references: displayRefs })}
                              className="btn btn-secondary btn-sm"
                            >
                              <Edit3 size={14} />
                              <span>Changer le thème</span>
                            </button>
                            {isFamily && (
                              <button
                                type="button"
                                onClick={() => handleCopyToPersonal(sId, displayTheme, displayRefs)}
                                className="btn btn-secondary btn-sm"
                              >
                                <ArrowRight size={14} />
                                <span>
                                  {copyStatus === 'added' ? 'Ajouté ✓' : copyStatus === 'already' ? 'Déjà présent' : 'Vers étude perso'}
                                </span>
                              </button>
                            )}
                          </div>

                          <div className="form-group" style={{ marginBottom: '8px' }}>
                            <label className="form-label" style={{ fontSize: '0.75rem', marginBottom: '4px' }}>
                              Article choisi (jw.org / wol.jw.org)
                            </label>
                            <input
                              type="text"
                              className="form-input"
                              style={{ minHeight: '38px', padding: '6px 10px', fontSize: '0.85rem' }}
                              value={chosenArticle}
                              onChange={(e) => onUpdateResource(sId, e.target.value)}
                              placeholder="Ex : w24.02 p. 8 ou coller le lien jw.org..."
                            />
                          </div>

                          <div className="form-group" style={{ marginBottom: 0 }}>
                            <label className="form-label" style={{ fontSize: '0.75rem', marginBottom: '4px' }}>
                              {isFamily ? 'Ce que nous avons appris (notes communes)' : 'Ce que j’ai appris (notes personnelles)'}
                            </label>
                            <textarea
                              className="form-textarea"
                              style={{ minHeight: '52px', padding: '6px 10px', fontSize: '0.85rem' }}
                              value={note}
                              onChange={(e) => onUpdateNotes(sId, e.target.value)}
                              placeholder="Points principaux, activités pratiques, applications..."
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
        </>
      )}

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

      <AiProgramModal
        isOpen={showAiProgramModal}
        onClose={() => setShowAiProgramModal(false)}
        activeProfile={activeProfile}
        situationProfile={situationProfile}
        language={language}
        onOpenSettings={onOpenSettings}
        onApplySessions={(generated) => {
          onApplyGeneratedSessions?.(generated);
          setOpenMonthIndices((prev) => new Set([...prev, safeCurMonthIndex]));
        }}
      />

      {activitySession && (
        <AiActivitiesModal
          isOpen={Boolean(activitySession)}
          onClose={() => setActivitySession(null)}
          theme={activitySession.theme}
          references={activitySession.references}
          contextNotes={activitySession.notes}
          isFamily={isFamily}
          childrenAges={situationProfile?.childrenAges || []}
          language={language}
          onOpenSettings={onOpenSettings}
          onSaveToNotes={(text) => {
            const existing = (profileState?.notes?.[activitySession.id] || '').trim();
            onUpdateNotes(
              activitySession.id,
              existing ? `${existing}\n\n${text}` : text
            );
          }}
        />
      )}
    </div>
  );
}
