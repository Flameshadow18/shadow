import React, { useMemo, useState } from 'react';
import {
  Clock,
  Plus,
  Minus,
  CheckCircle2,
  BookOpen,
  ChevronLeft,
  ChevronRight,
  Lock
} from 'lucide-react';

const SERVICE_CATEGORIES = [
  { id: 'preaching', label: 'Prédication', color: '#933312' },
  { id: 'hlc', label: 'CLH', color: '#8C4E04' },
  { id: 'ldc', label: 'LDC', color: '#1B533A' },
  { id: 'training', label: 'Formation', color: '#0F766E' },
  { id: 'other', label: 'Autres', color: '#6D4C41' }
];

const STORAGE_KEY = 'culte_etude_service_reports_v1';

export function loadServiceReports() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? JSON.parse(raw) : {};
  } catch (_) {
    return {};
  }
}

export function saveServiceReports(reports) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(reports));
  } catch (_) {}
}

function getMonthKey(date) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  return `${y}-${m}`;
}

function formatMonthLabel(monthKey) {
  const [y, m] = monthKey.split('-').map(Number);
  const d = new Date(Date.UTC(y, m - 1, 1));
  const txt = d.toLocaleDateString('fr-FR', { month: 'long', year: 'numeric', timeZone: 'UTC' });
  return txt.charAt(0).toUpperCase() + txt.slice(1);
}

export function ServiceTab({ situationProfile, onReportsChange }) {
  const [selectedDate, setSelectedDate] = useState(() => new Date());
  const [reports, setReports] = useState(() => loadServiceReports());

  const monthKey = getMonthKey(selectedDate);
  const goalHours = Number(situationProfile?.serviceGoalHours || 0);

  const monthData = useMemo(() => {
    const existing = reports[monthKey] || {};
    return {
      minutesByCat: {
        preaching: 0,
        hlc: 0,
        ldc: 0,
        training: 0,
        other: 0,
        ...(existing.minutesByCat || {})
      },
      bibleStudies: Number(existing.bibleStudies || 0),
      participated: Boolean(existing.participated),
      notes: existing.notes || ''
    };
  }, [reports, monthKey]);

  const updateMonth = (updater) => {
    setReports((prev) => {
      const current = {
        minutesByCat: {
          preaching: 0,
          hlc: 0,
          ldc: 0,
          training: 0,
          other: 0,
          ...(prev[monthKey]?.minutesByCat || {})
        },
        bibleStudies: Number(prev[monthKey]?.bibleStudies || 0),
        participated: Boolean(prev[monthKey]?.participated),
        notes: prev[monthKey]?.notes || ''
      };
      const next = { ...prev, [monthKey]: updater(current) };
      saveServiceReports(next);
      onReportsChange?.(next);
      return next;
    });
  };

  const adjustMinutes = (catId, delta) => {
    updateMonth((cur) => ({
      ...cur,
      minutesByCat: {
        ...cur.minutesByCat,
        [catId]: Math.max(0, (cur.minutesByCat[catId] || 0) + delta)
      },
      participated: delta > 0 ? true : cur.participated
    }));
  };

  const totalMinutes = Object.values(monthData.minutesByCat).reduce((a, b) => a + b, 0);
  const totalHours = Math.floor(totalMinutes / 60);
  const remMinutes = totalMinutes % 60;
  const goalMinutes = goalHours * 60;
  const goalPercent = goalMinutes > 0 ? Math.min(100, Math.round((totalMinutes / goalMinutes) * 100)) : 0;

  const shiftMonth = (delta) => {
    setSelectedDate((prev) => {
      const d = new Date(prev);
      d.setMonth(d.getMonth() + delta);
      return d;
    });
  };

  return (
    <div className="page-content">
      <div className="hero-banner">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '12px' }}>
          <div>
            <span className="badge badge-primary" style={{ marginBottom: '6px' }}>
              <Lock size={12} />
              <span>100 % privé</span>
            </span>
            <h2 style={{ fontSize: '1.3rem', fontWeight: 900, color: 'var(--text-main)' }}>
              Rapport de service
            </h2>
            <p style={{ fontSize: '0.84rem', color: 'var(--text-muted)', marginTop: '2px' }}>
              Suivi mensuel privé : Prédication, CLH, LDC, Formation et Autres.
            </p>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
            <button
              type="button"
              className="icon-chip-btn"
              onClick={() => shiftMonth(-1)}
              aria-label="Mois précédent"
            >
              <ChevronLeft size={18} />
            </button>
            <span style={{ fontWeight: 800, fontSize: '0.94rem', minWidth: '132px', textAlign: 'center' }}>
              {formatMonthLabel(monthKey)}
            </span>
            <button
              type="button"
              className="icon-chip-btn"
              onClick={() => shiftMonth(1)}
              aria-label="Mois suivant"
            >
              <ChevronRight size={18} />
            </button>
          </div>
        </div>

        <div className="grid-4" style={{ marginTop: '14px' }}>
          <div className="stat-tile">
            <div className="stat-tile-value">{totalHours}h{String(remMinutes).padStart(2, '0')}</div>
            <div className="stat-tile-label">Total du mois</div>
          </div>
          <div className="stat-tile">
            <div className="stat-tile-value">{monthData.bibleStudies}</div>
            <div className="stat-tile-label">Cours bibliques</div>
          </div>
          <div className="stat-tile">
            <div className="stat-tile-value">{goalHours > 0 ? `${goalHours}h` : '—'}</div>
            <div className="stat-tile-label">Objectif mensuel</div>
          </div>
          <div className="stat-tile">
            <div className="stat-tile-value">{goalHours > 0 ? `${goalPercent}%` : (monthData.participated ? 'Oui' : 'Non')}</div>
            <div className="stat-tile-label">{goalHours > 0 ? 'Atteint' : 'A participé'}</div>
          </div>
        </div>

        {goalHours > 0 && (
          <div className="progress-bar-bg" style={{ marginTop: '12px' }}>
            <div className="progress-bar-fill green" style={{ width: `${goalPercent}%` }} />
          </div>
        )}
      </div>

      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '10px', flexWrap: 'wrap' }}>
          <label style={{ display: 'inline-flex', alignItems: 'center', gap: '10px', cursor: 'pointer', fontWeight: 700 }}>
            <input
              type="checkbox"
              checked={monthData.participated}
              onChange={(e) => updateMonth((cur) => ({ ...cur, participated: e.target.checked }))}
              style={{ width: '20px', height: '20px', accentColor: 'var(--color-primary)' }}
            />
            <span>A participé au ministère ce mois-ci</span>
          </label>

          <div style={{ display: 'inline-flex', alignItems: 'center', gap: '8px' }}>
            <BookOpen size={16} style={{ color: 'var(--color-primary)' }} />
            <span style={{ fontSize: '0.86rem', fontWeight: 700 }}>Cours bibliques :</span>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              style={{ minWidth: '40px', padding: '0' }}
              onClick={() => updateMonth((cur) => ({ ...cur, bibleStudies: Math.max(0, cur.bibleStudies - 1) }))}
              aria-label="Retirer un cours biblique"
            >
              <Minus size={15} />
            </button>
            <strong style={{ minWidth: '24px', textAlign: 'center' }}>{monthData.bibleStudies}</strong>
            <button
              type="button"
              className="btn btn-tonal btn-sm"
              style={{ minWidth: '40px', padding: '0' }}
              onClick={() => updateMonth((cur) => ({ ...cur, bibleStudies: cur.bibleStudies + 1, participated: true }))}
              aria-label="Ajouter un cours biblique"
            >
              <Plus size={15} />
            </button>
          </div>
        </div>
      </div>

      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '12px' }}>
          <Clock size={18} style={{ color: 'var(--color-primary)' }} />
          <h3 style={{ fontSize: '1.02rem', fontWeight: 800 }}>Heures par activité</h3>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
          {SERVICE_CATEGORIES.map((cat) => {
            const mins = monthData.minutesByCat[cat.id] || 0;
            const h = Math.floor(mins / 60);
            const m = mins % 60;
            return (
              <div
                key={cat.id}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  flexWrap: 'wrap',
                  gap: '10px',
                  padding: '12px 14px',
                  borderRadius: 'var(--radius-md)',
                  backgroundColor: 'var(--bg-card-warm)',
                  border: '1px solid var(--border-subtle)'
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                  <span style={{ width: '10px', height: '10px', borderRadius: '50%', backgroundColor: cat.color }} />
                  <div>
                    <div style={{ fontWeight: 700, fontSize: '0.94rem' }}>{cat.label}</div>
                    <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
                      {h}h {String(m).padStart(2, '0')} min
                    </div>
                  </div>
                </div>

                <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                  <button type="button" className="btn btn-secondary btn-sm" onClick={() => adjustMinutes(cat.id, -30)}>
                    -30m
                  </button>
                  <button type="button" className="btn btn-tonal btn-sm" onClick={() => adjustMinutes(cat.id, 30)}>
                    +30m
                  </button>
                  <button type="button" className="btn btn-primary btn-sm" onClick={() => adjustMinutes(cat.id, 60)}>
                    +1h
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      </div>

      <div className="card">
        <label className="form-label" htmlFor="service-notes">
          Notes personnelles du mois (visites, encouragements, objectifs…)
        </label>
        <textarea
          id="service-notes"
          className="form-textarea"
          value={monthData.notes}
          onChange={(e) => updateMonth((cur) => ({ ...cur, notes: e.target.value }))}
          placeholder="Points à retenir pour le ministère ce mois-ci..."
          rows={3}
        />
        <div style={{ marginTop: '8px', fontSize: '0.76rem', color: 'var(--text-muted)', display: 'flex', alignItems: 'center', gap: '6px' }}>
          <CheckCircle2 size={14} style={{ color: 'var(--status-synced)' }} />
          <span>Enregistré automatiquement sur cet appareil (strictement privé).</span>
        </div>
      </div>
    </div>
  );
}
