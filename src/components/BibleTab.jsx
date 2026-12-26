import React, { useState, useMemo } from 'react';
import {
  BookOpen,
  Settings2,
  CheckCircle2,
  Circle,
  AlertCircle,
  Filter,
  Sparkles,
  ExternalLink,
  Sun
} from 'lucide-react';

import { BIBLE_SECTIONS } from '../data/bibleReadingData.js';
import {
  getBibleReadingsForOrder,
  getReadingDate,
  formatDateFr
} from '../utils/programEngine.js';
import { BibleStoryMode } from './BibleStoryMode.jsx';
import { DailyTextMode } from './DailyTextMode.jsx';

export function BibleTab({
  profileState,
  language = 'fr',
  childrenAges = [],
  situationProfile = null,
  onToggleBibleReading,
  onUpdateBibleSettings,
  onSaveStoryNote,
  onOpenSettings
}) {
  const [subView, setSubView] = useState('plan'); // 'plan' | 'stories'
  const [showSettingsModal, setShowSettingsModal] = useState(false);
  const [showAllReadings, setShowAllReadings] = useState(false);
  const [selectedSectionFilter, setSelectedSectionFilter] = useState('all');

  const b = profileState?.b || {};
  const currentOrder = b.o ?? 0;
  const currentDuration = b.d ?? 364;
  const currentStartDate = b.s || new Date().toISOString().split('T')[0];
  const currentRanks = b.rank || [1, 2, 3, 4, 5, 6, 7, 8, 9, 10];
  const bitstring = b.r || '0'.repeat(364);

  const orderedGroups = useMemo(() => {
    return getBibleReadingsForOrder(currentOrder, currentRanks);
  }, [currentOrder, currentRanks]);

  const enrichedReadings = useMemo(() => {
    return orderedGroups.map((g, k) => ({
      ...g,
      k,
      readNumber: k + 1,
      isRead: bitstring.charAt(k) === '1',
      scheduledDate: getReadingDate(currentStartDate, k, currentDuration)
    }));
  }, [orderedGroups, bitstring, currentStartDate, currentDuration]);

  const totalReadCount = useMemo(() => {
    let count = 0;
    for (let i = 0; i < bitstring.length; i++) {
      if (bitstring.charAt(i) === '1') count++;
    }
    return count;
  }, [bitstring]);

  const percent = Math.round((totalReadCount / 364) * 100);

  const nextTenUnread = useMemo(() => {
    return enrichedReadings.filter((r) => !r.isRead).slice(0, 10);
  }, [enrichedReadings]);

  const latestScheduledToday = useMemo(() => {
    const todayStr = new Date().toISOString().split('T')[0];
    const pastOrToday = enrichedReadings.filter((r) => r.scheduledDate <= todayStr);
    return pastOrToday.length > 0 ? pastOrToday[pastOrToday.length - 1] : null;
  }, [enrichedReadings]);

  const filteredAllReadings = useMemo(() => {
    if (selectedSectionFilter === 'all') return enrichedReadings;
    const secId = parseInt(selectedSectionFilter, 10);
    return enrichedReadings.filter((r) => r.sectionId === secId);
  }, [enrichedReadings, selectedSectionFilter]);

  const getOrderLabel = (o) => {
    switch (o) {
      case 1: return 'Genèse → Révélation';
      case 2: return 'Chronologique';
      case 3: return 'Par thème (personnalisé)';
      default: return 'Ordre de la brochure';
    }
  };

  const getDurationLabel = (d) => {
    switch (d) {
      case 182: return '6 mois (2/jour)';
      case 364: return '1 an (1/jour)';
      case 546: return '18 mois';
      case 728: return '2 ans (1/2j)';
      case 1092: return '3 ans';
      default: return `${d} jours`;
    }
  };

  const studyBibleUrl =
    language === 'en'
      ? 'https://www.jw.org/en/library/bible/nwt/books/'
      : language === 'es'
        ? 'https://www.jw.org/es/biblioteca/biblia/nwt/libros/'
        : 'https://www.jw.org/fr/bibliotheque/bible/nwt/livres/';

  return (
    <div className="page-content">
      {/* Segmented switcher: Plan de lecture | Texte du jour | Histoires bibliques */}
      <div className="segmented-tabs" role="tablist">
        <button
          type="button"
          role="tab"
          aria-selected={subView === 'plan'}
          className={`segmented-tab ${subView === 'plan' ? 'active' : ''}`}
          onClick={() => setSubView('plan')}
        >
          <BookOpen size={16} />
          <span>Plan (364)</span>
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={subView === 'daily'}
          className={`segmented-tab ${subView === 'daily' ? 'active' : ''}`}
          onClick={() => setSubView('daily')}
        >
          <Sun size={16} />
          <span>Texte du jour</span>
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={subView === 'stories'}
          className={`segmented-tab ${subView === 'stories' ? 'active' : ''}`}
          onClick={() => setSubView('stories')}
        >
          <Sparkles size={16} />
          <span>Histoires</span>
        </button>
      </div>

      {subView === 'daily' ? (
        <DailyTextMode
          language={language}
          situationProfile={situationProfile}
          onOpenSettings={onOpenSettings}
        />
      ) : subView === 'stories' ? (
        <BibleStoryMode
          language={language}
          childrenAges={childrenAges}
          onSaveStoryNote={onSaveStoryNote}
          onOpenSettings={onOpenSettings}
        />
      ) : (
        <>
          {/* Hero Card */}
          <div className="hero-banner">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '12px' }}>
              <div>
                <span className="badge badge-primary" style={{ marginBottom: '6px' }}>
                  Traduction du monde nouveau (édition d’étude)
                </span>
                <h2 style={{ fontSize: '1.35rem', fontWeight: 900 }}>
                  {totalReadCount} / 364 lectures ({percent}%)
                </h2>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px', marginTop: '8px' }}>
                  <span className="badge">{getOrderLabel(currentOrder)}</span>
                  <span className="badge">{getDurationLabel(currentDuration)}</span>
                  <span className="badge">Début : {formatDateFr(currentStartDate)}</span>
                </div>
              </div>

              <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
                <a
                  href={studyBibleUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="btn btn-tonal btn-sm"
                >
                  <ExternalLink size={14} />
                  <span>Ouvrir la Bible</span>
                </a>
                <button
                  type="button"
                  onClick={() => setShowSettingsModal(true)}
                  className="btn btn-secondary btn-sm"
                >
                  <Settings2 size={15} />
                  <span>Réglages</span>
                </button>
              </div>
            </div>

            <div className="progress-bar-bg" style={{ marginTop: '12px' }}>
              <div className="progress-bar-fill" style={{ width: `${Math.min(100, Math.max(0, percent))}%` }} />
            </div>
          </div>

          {/* Avertissement officiel */}
          <div
            className="card"
            style={{
              backgroundColor: 'var(--color-secondary-container)',
              borderColor: 'color-mix(in srgb, var(--color-secondary) 28%, transparent)',
              color: 'var(--color-on-secondary-container)',
              padding: '12px 14px',
              display: 'flex',
              gap: '10px',
              alignItems: 'flex-start'
            }}
          >
            <AlertCircle size={20} style={{ flexShrink: 0, marginTop: '2px' }} />
            <div style={{ fontSize: '0.83rem', lineHeight: 1.5 }}>
              <strong>Avertissement :</strong> Choisissez l’ordre et la durée avant de commencer : les cases cochées suivent le numéro de la lecture, pas le texte.
            </div>
          </div>

          {latestScheduledToday && (
            <div className="card card-subtle" style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '8px' }}>
              <div>
                <div style={{ fontSize: '0.75rem', fontWeight: 700, color: 'var(--text-muted)' }}>
                  Dernière lecture prévue à ce jour
                </div>
                <div style={{ fontSize: '0.96rem', fontWeight: 800 }}>
                  Lecture #{latestScheduledToday.readNumber} : {latestScheduledToday.book} {latestScheduledToday.chapters}
                </div>
              </div>
              <span className="badge" style={{ backgroundColor: latestScheduledToday.color, color: '#16100B', fontWeight: 800 }}>
                {formatDateFr(latestScheduledToday.scheduledDate)}
              </span>
            </div>
          )}

          <div style={{ marginBottom: '20px' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '8px', marginBottom: '12px' }}>
              <h3 style={{ fontSize: '1.05rem', fontWeight: 800 }}>
                Prochaines lectures ({nextTenUnread.length})
              </h3>
              <button
                type="button"
                onClick={() => setShowAllReadings((p) => !p)}
                className="btn btn-secondary btn-sm"
              >
                <BookOpen size={14} />
                <span>{showAllReadings ? 'Masquer la liste complète' : 'Tout afficher (364)'}</span>
              </button>
            </div>

            {nextTenUnread.length === 0 ? (
              <div className="card" style={{ textAlign: 'center', padding: '24px', color: 'var(--status-synced)' }}>
                <CheckCircle2 size={36} style={{ margin: '0 auto 8px' }} />
                <div style={{ fontWeight: 800 }}>Félicitations ! Toutes les lectures sont terminées.</div>
              </div>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
                {nextTenUnread.map((r) => (
                  <ReadingItemCard key={r.k} reading={r} onToggle={() => onToggleBibleReading(r.k)} />
                ))}
              </div>
            )}
          </div>

          {showAllReadings && (
            <div className="card">
              <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', gap: '10px', marginBottom: '14px' }}>
                <h3 style={{ fontSize: '1.05rem', fontWeight: 800 }}>
                  Programme complet ({filteredAllReadings.length} / 364)
                </h3>
                <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                  <Filter size={16} style={{ color: 'var(--text-muted)' }} />
                  <select
                    className="form-select"
                    style={{ minHeight: '36px', padding: '4px 8px', fontSize: '0.82rem', width: 'auto' }}
                    value={selectedSectionFilter}
                    onChange={(e) => setSelectedSectionFilter(e.target.value)}
                  >
                    <option value="all">Toutes les sections (10)</option>
                    {BIBLE_SECTIONS.map((sec) => (
                      <option key={sec.id} value={sec.id}>
                        {sec.id}. {sec.name}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div style={{ display: 'flex', flexDirection: 'column', gap: '6px', maxHeight: '550px', overflowY: 'auto' }}>
                {filteredAllReadings.map((r) => (
                  <ReadingItemCard key={r.k} reading={r} onToggle={() => onToggleBibleReading(r.k)} compact />
                ))}
              </div>
            </div>
          )}

          {showSettingsModal && (
            <BibleSettingsModal
              isOpen={showSettingsModal}
              onClose={() => setShowSettingsModal(false)}
              currentOrder={currentOrder}
              currentDuration={currentDuration}
              currentStartDate={currentStartDate}
              currentRanks={currentRanks}
              onSave={onUpdateBibleSettings}
            />
          )}
        </>
      )}
    </div>
  );
}

function ReadingItemCard({ reading, onToggle, compact = false }) {
  return (
    <div
      style={{
        display: 'flex',
        alignItems: 'center',
        padding: compact ? '8px 12px' : '12px 14px',
        borderRadius: 'var(--radius-md)',
        backgroundColor: reading.isRead ? 'var(--bg-card-subtle)' : 'var(--bg-card)',
        border: '1px solid var(--border-subtle)',
        borderLeft: `5px solid ${reading.color}`,
        gap: '10px'
      }}
    >
      <button
        type="button"
        onClick={onToggle}
        className="touch-target btn-icon"
        style={{ width: '40px', height: '40px', flexShrink: 0 }}
        aria-label={`Marquer comme ${reading.isRead ? 'non lu' : 'lu'}`}
      >
        {reading.isRead ? (
          <CheckCircle2 size={22} style={{ color: 'var(--color-primary)' }} />
        ) : (
          <Circle size={22} style={{ color: 'var(--text-muted)' }} />
        )}
      </button>

      <div style={{ flex: 1 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '6px', flexWrap: 'wrap' }}>
          <span style={{ fontSize: '0.75rem', fontWeight: 700, color: 'var(--text-muted)' }}>
            #{reading.readNumber}
          </span>
          {reading.marker === 'red_diamond' && <span className="marker-diamond">♦</span>}
          {reading.marker === 'blue_circle' && <span className="marker-circle">●</span>}
          <span
            style={{
              fontWeight: 700,
              fontSize: compact ? '0.9rem' : '0.98rem',
              textDecoration: reading.isRead ? 'line-through' : 'none',
              color: reading.isRead ? 'var(--text-muted)' : 'var(--text-main)'
            }}
          >
            {reading.book} {reading.chapters}
          </span>
        </div>
        <div style={{ fontSize: '0.76rem', color: 'var(--text-muted)', marginTop: '2px' }}>
          {formatDateFr(reading.scheduledDate)} — {reading.sectionName}
        </div>
      </div>
    </div>
  );
}

function BibleSettingsModal({
  isOpen,
  onClose,
  currentOrder,
  currentDuration,
  currentStartDate,
  currentRanks,
  onSave
}) {
  const [order, setOrder] = useState(currentOrder);
  const [duration, setDuration] = useState(currentDuration);
  const [startDate, setStartDate] = useState(currentStartDate);
  const [ranks, setRanks] = useState([...currentRanks]);

  if (!isOpen) return null;

  const handleSubmit = (e) => {
    e.preventDefault();
    onSave({
      order: parseInt(order, 10),
      durationDays: parseInt(duration, 10),
      startDate,
      ranks
    });
    onClose();
  };

  return (
    <div className="modal-overlay" onClick={onClose} role="dialog" aria-modal="true">
      <div className="modal-content" onClick={(e) => e.stopPropagation()}>
        <h3 style={{ fontSize: '1.2rem', fontWeight: 800, marginBottom: '6px' }}>
          Réglages du plan de lecture
        </h3>
        <p style={{ fontSize: '0.82rem', color: 'var(--text-muted)', marginBottom: '16px' }}>
          Version : La Bible. Traduction du monde nouveau (édition d’étude).
        </p>

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label" htmlFor="bible-start-date">Date de début du plan</label>
            <input
              id="bible-start-date"
              type="date"
              className="form-input"
              value={startDate}
              onChange={(e) => setStartDate(e.target.value)}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="bible-order">Ordre de lecture</label>
            <select
              id="bible-order"
              className="form-select"
              value={order}
              onChange={(e) => setOrder(parseInt(e.target.value, 10))}
            >
              <option value={0}>1. Ordre de la brochure</option>
              <option value={1}>2. Ordre des livres (Genèse → Révélation)</option>
              <option value={2}>3. Chronologique (approximatif)</option>
              <option value={3}>4. Par thème (mon classement)</option>
            </select>
          </div>

          {order === 3 && (
            <div className="card card-subtle" style={{ marginBottom: '14px' }}>
              <div style={{ fontWeight: 700, fontSize: '0.84rem', marginBottom: '8px' }}>
                Classez les 10 sections (rang 1 lu en premier) :
              </div>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
                {BIBLE_SECTIONS.map((sec, idx) => (
                  <div key={sec.id} style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px', fontSize: '0.8rem' }}>
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                      <span style={{ width: '12px', height: '12px', borderRadius: '3px', backgroundColor: sec.color }} />
                      <span>{sec.name}</span>
                    </span>
                    <select
                      className="form-select"
                      style={{ width: '88px', minHeight: '34px', padding: '2px 6px', fontSize: '0.8rem' }}
                      value={ranks[idx]}
                      onChange={(e) => {
                        const next = [...ranks];
                        next[idx] = parseInt(e.target.value, 10);
                        setRanks(next);
                      }}
                    >
                      {[1, 2, 3, 4, 5, 6, 7, 8, 9, 10].map((r) => (
                        <option key={r} value={r}>Rang {r}</option>
                      ))}
                    </select>
                  </div>
                ))}
              </div>
            </div>
          )}

          <div className="form-group">
            <label className="form-label" htmlFor="bible-duration">Durée du plan</label>
            <select
              id="bible-duration"
              className="form-select"
              value={duration}
              onChange={(e) => setDuration(parseInt(e.target.value, 10))}
            >
              <option value={182}>6 mois (182 jours - 2 lectures/j)</option>
              <option value={364}>1 an (364 jours - 1 lecture/j)</option>
              <option value={546}>18 mois (546 jours)</option>
              <option value={728}>2 ans (728 jours - 1 tous les 2 j)</option>
              <option value={1092}>3 ans (1092 jours)</option>
            </select>
          </div>

          <div style={{ display: 'flex', gap: '10px', marginTop: '18px' }}>
            <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>
              Enregistrer
            </button>
            <button type="button" onClick={onClose} className="btn btn-secondary">
              Annuler
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
