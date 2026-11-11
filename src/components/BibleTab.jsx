import React, { useState, useMemo } from 'react';
import {
  BookOpen,
  Calendar,
  Settings2,
  CheckCircle2,
  Circle,
  AlertCircle,
  Filter,
  Sliders,
  ChevronDown,
  ChevronUp,
  FileText
} from 'lucide-react';

import {
  BIBLE_SECTIONS,
  getBibleGroupsByThemeOrder
} from '../data/bibleReadingData.js';

import {
  getBibleReadingsForOrder,
  getReadingDate,
  formatDateFr
} from '../utils/programEngine.js';

export function BibleTab({
  profileState,
  onToggleBibleReading,
  onUpdateBibleSettings
}) {
  const [showSettingsModal, setShowSettingsModal] = useState(false);
  const [showAllReadings, setShowAllReadings] = useState(false);
  const [selectedSectionFilter, setSelectedSectionFilter] = useState('all');

  const b = profileState?.b || {};
  const currentOrder = b.o ?? 0;
  const currentDuration = b.d ?? 364;
  const currentStartDate = b.s || '2026-11-11';
  const currentRanks = b.rank || [1, 2, 3, 4, 5, 6, 7, 8, 9, 10];
  const bitstring = b.r || '0'.repeat(364);

  // Groupes ordonnés selon l'ordre choisi
  const orderedGroups = useMemo(() => {
    return getBibleReadingsForOrder(currentOrder, currentRanks);
  }, [currentOrder, currentRanks]);

  // Tous les 364 groupes enrichis de leur statut, date et index
  const enrichedReadings = useMemo(() => {
    return orderedGroups.map((g, k) => {
      const isRead = bitstring.charAt(k) === '1';
      const scheduledDate = getReadingDate(currentStartDate, k, currentDuration);
      return {
        ...g,
        k, // index de 0 à 363
        readNumber: k + 1,
        isRead,
        scheduledDate
      };
    });
  }, [orderedGroups, bitstring, currentStartDate, currentDuration]);

  // Statistiques d'avancement
  const totalReadCount = useMemo(() => {
    let count = 0;
    for (let i = 0; i < bitstring.length; i++) {
      if (bitstring.charAt(i) === '1') count++;
    }
    return count;
  }, [bitstring]);

  const percent = Math.round((totalReadCount / 364) * 100);

  // 10 prochaines lectures NON cochées
  const nextTenUnread = useMemo(() => {
    return enrichedReadings.filter((r) => !r.isRead).slice(0, 10);
  }, [enrichedReadings]);

  // Dernière lecture prévue à ce jour
  const latestScheduledToday = useMemo(() => {
    const todayStr = new Date().toISOString().split('T')[0];
    const pastOrToday = enrichedReadings.filter((r) => r.scheduledDate <= todayStr);
    if (pastOrToday.length === 0) return null;
    return pastOrToday[pastOrToday.length - 1];
  }, [enrichedReadings]);

  // Lectures filtrées pour l'affichage complet
  const filteredAllReadings = useMemo(() => {
    if (selectedSectionFilter === 'all') return enrichedReadings;
    const secId = parseInt(selectedSectionFilter, 10);
    return enrichedReadings.filter((r) => r.sectionId === secId);
  }, [enrichedReadings, selectedSectionFilter]);

  // Nom de l'ordre
  const getOrderLabel = (o) => {
    switch (o) {
      case 0: return 'Ordre de la brochure';
      case 1: return 'Ordre des livres (Genèse → Révélation)';
      case 2: return 'Chronologique (événements - approximatif)';
      case 3: return 'Par thème (mon classement des sections)';
      default: return 'Ordre de la brochure';
    }
  };

  const getDurationLabel = (d) => {
    switch (d) {
      case 182: return '6 mois (182 jours - 2 lectures/j)';
      case 364: return '1 an (364 jours - 1 lecture/j)';
      case 546: return '18 mois (546 jours)';
      case 728: return '2 ans (728 jours - 1 lecture tous les 2 j)';
      case 1092: return '3 ans (1092 jours)';
      default: return `${d} jours`;
    }
  };

  return (
    <div className="page-content">
      {/* Barre d'avancement globale */}
      <div className="card" style={{ marginBottom: '16px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <div>
            <span style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-muted)' }}>
              Progression de la lecture
            </span>
            <div style={{ fontSize: '1.35rem', fontWeight: 800, color: 'var(--text-main)' }}>
              {totalReadCount} / 364 lectures ({percent}%)
            </div>
          </div>
          <button
            type="button"
            onClick={() => setShowSettingsModal(true)}
            className="btn btn-secondary btn-sm"
          >
            <Settings2 size={16} />
            <span>Réglages</span>
          </button>
        </div>

        <div className="progress-bar-bg">
          <div
            className="progress-bar-fill"
            style={{ width: `${Math.min(100, Math.max(0, percent))}%` }}
          />
        </div>

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px', marginTop: '10px', fontSize: '0.775rem', color: 'var(--text-muted)' }}>
          <span className="badge">
            Ordre : {getOrderLabel(currentOrder)}
          </span>
          <span className="badge">
            Durée : {getDurationLabel(currentDuration)}
          </span>
          <span className="badge">
            Début : {formatDateFr(currentStartDate)}
          </span>
        </div>
      </div>

      {/* Avertissement visible officiel */}
      <div
        className="card"
        style={{
          backgroundColor: '#FFFBEB',
          borderColor: '#FDE68A',
          color: '#92400E',
          padding: '12px 14px',
          display: 'flex',
          gap: '10px',
          alignItems: 'flex-start',
          marginBottom: '16px'
        }}
      >
        <AlertCircle size={20} style={{ flexShrink: 0, marginTop: '2px', color: '#D97706' }} />
        <div style={{ fontSize: '0.825rem', lineHeight: 1.5 }}>
          <strong>Avertissement :</strong> Choisissez l'ordre et la durée avant de commencer : les cases cochées suivent le numéro de la lecture, pas le texte.
        </div>
      </div>

      {/* Indicateur : Dernière lecture prévue à ce jour */}
      {latestScheduledToday && (
        <div
          className="card"
          style={{
            backgroundColor: 'var(--bg-card-subtle)',
            padding: '12px 14px',
            marginBottom: '16px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: '8px'
          }}
        >
          <div>
            <div style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--text-muted)' }}>
              Dernière lecture prévue à ce jour
            </div>
            <div style={{ fontSize: '0.95rem', fontWeight: 700, color: 'var(--text-main)' }}>
              Lecture #{latestScheduledToday.readNumber} : {latestScheduledToday.book} {latestScheduledToday.chapters}
            </div>
          </div>
          <span className="badge" style={{ backgroundColor: latestScheduledToday.color, color: '#1E293B', fontWeight: 700 }}>
            {formatDateFr(latestScheduledToday.scheduledDate)}
          </span>
        </div>
      )}

      {/* Section : 10 prochaines lectures non cochées */}
      <div style={{ marginBottom: '20px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px' }}>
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
            <div style={{ fontWeight: 700 }}>Félicitations ! Toutes les lectures sont terminées.</div>
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
            {nextTenUnread.map((r) => (
              <ReadingItemCard
                key={r.k}
                reading={r}
                onToggle={() => onToggleBibleReading(r.k)}
              />
            ))}
          </div>
        )}
      </div>

      {/* Section étendue : Tout afficher (364 lignes filtrables par section) */}
      {showAllReadings && (
        <div className="card" style={{ marginTop: '20px' }}>
          <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', gap: '10px', marginBottom: '14px' }}>
            <h3 style={{ fontSize: '1.05rem', fontWeight: 800 }}>
              Programme complet ({filteredAllReadings.length} / 364)
            </h3>

            {/* Filtre par section */}
            <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
              <Filter size={16} style={{ color: 'var(--text-muted)' }} />
              <select
                className="form-select"
                style={{ minHeight: '36px', padding: '4px 8px', fontSize: '0.8rem' }}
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
              <ReadingItemCard
                key={r.k}
                reading={r}
                onToggle={() => onToggleBibleReading(r.k)}
                compact
              />
            ))}
          </div>
        </div>
      )}

      {/* Modal de réglages du plan de lecture */}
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
    </div>
  );
}

function ReadingItemCard({ reading, onToggle, compact = false }) {
  return (
    <div
      style={{
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'space-between',
        padding: compact ? '8px 12px' : '12px 14px',
        borderRadius: 'var(--radius-sm)',
        backgroundColor: reading.isRead ? 'var(--bg-card-subtle)' : 'var(--bg-card)',
        border: '1px solid var(--border-subtle)',
        borderLeft: `5px solid ${reading.color}`,
        transition: 'all 0.15s ease'
      }}
    >
      <div style={{ display: 'flex', alignItems: 'center', gap: '10px', flex: 1 }}>
        <button
          type="button"
          onClick={onToggle}
          className="touch-target btn-icon"
          style={{ width: '36px', height: '36px', flexShrink: 0 }}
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
            <span style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--text-muted)' }}>
              #{reading.readNumber}
            </span>

            {/* Repères couleur : ♦ Rouge ou ● Bleu */}
            {reading.marker === 'red_diamond' && (
              <span className="marker-diamond" title="♦ Aperçu historique des manières d'agir de Dieu avec les Israélites">
                ♦
              </span>
            )}
            {reading.marker === 'blue_circle' && (
              <span className="marker-circle" title="● Aperçu chronologique du développement de l'assemblée chrétienne">
                ●
              </span>
            )}

            <span
              style={{
                fontWeight: 700,
                fontSize: compact ? '0.9rem' : '1rem',
                textDecoration: reading.isRead ? 'line-through' : 'none',
                color: reading.isRead ? 'var(--text-muted)' : 'var(--text-main)'
              }}
            >
              {reading.book} {reading.chapters}
            </span>
          </div>

          <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)', marginTop: '2px' }}>
            {formatDateFr(reading.scheduledDate)} — <span style={{ opacity: 0.85 }}>{reading.sectionName}</span>
          </div>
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

  const handleRankChange = (sectionIdx, val) => {
    const next = [...ranks];
    next[sectionIdx] = parseInt(val, 10);
    setRanks(next);
  };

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
        <p style={{ fontSize: '0.8rem', color: 'var(--text-muted)', marginBottom: '16px' }}>
          Ces réglages sont propres au profil actif (culte familial ou personnel).
        </p>

        <form onSubmit={handleSubmit}>
          {/* Date de début */}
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

          {/* Ordre de lecture */}
          <div className="form-group">
            <label className="form-label" htmlFor="bible-order">Ordre de lecture</label>
            <select
              id="bible-order"
              className="form-select"
              value={order}
              onChange={(e) => setOrder(parseInt(e.target.value, 10))}
            >
              <option value={0}>1. Ordre de la brochure</option>
              <option value={1}>2. Ordre des livres de la Bible (Genèse → Révélation)</option>
              <option value={2}>3. Chronologique (événements - ordre approximatif)</option>
              <option value={3}>4. Par thème (mon classement des 10 sections)</option>
            </select>
          </div>

          {/* Classement des 10 sections si Ordre par thème */}
          {order === 3 && (
            <div className="card" style={{ backgroundColor: 'var(--bg-card-subtle)', marginBottom: '14px' }}>
              <div style={{ fontWeight: 700, fontSize: '0.85rem', marginBottom: '8px' }}>
                Classez les 10 sections de 1 à 10 (rang 1 lu en premier) :
              </div>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
                {BIBLE_SECTIONS.map((sec, idx) => (
                  <div key={sec.id} style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px', fontSize: '0.8rem' }}>
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                      <span style={{ width: '12px', height: '12px', borderRadius: '3px', backgroundColor: sec.color, display: 'inline-block' }} />
                      <span>{sec.name}</span>
                    </span>
                    <select
                      className="form-select"
                      style={{ width: '80px', minHeight: '32px', padding: '2px 6px', fontSize: '0.8rem' }}
                      value={ranks[idx]}
                      onChange={(e) => handleRankChange(idx, e.target.value)}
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

          {/* Durée */}
          <div className="form-group">
            <label className="form-label" htmlFor="bible-duration">Durée du plan</label>
            <select
              id="bible-duration"
              className="form-select"
              value={duration}
              onChange={(e) => setDuration(parseInt(e.target.value, 10))}
            >
              <option value={182}>6 mois (182 jours - 2 lectures par jour)</option>
              <option value={364}>1 an (364 jours - 1 lecture par jour)</option>
              <option value={546}>18 mois (546 jours)</option>
              <option value={728}>2 ans (728 jours - 1 lecture tous les 2 jours)</option>
              <option value={1092}>3 ans (1092 jours)</option>
            </select>
          </div>

          <div style={{ display: 'flex', gap: '10px', marginTop: '20px' }}>
            <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>
              Enregistrer les réglages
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
