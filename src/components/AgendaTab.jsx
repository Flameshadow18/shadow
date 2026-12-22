import React, { useMemo } from 'react';
import {
  BarChart3,
  BookMarked,
  Clock,
  CalendarDays,
  CheckCircle2,
  Sparkles
} from 'lucide-react';
import { BIBLE_SECTIONS, BIBLE_GROUPS_BROCHURE } from '../data/bibleReadingData.js';
import { getDisplayedMonthRange, getSessionId } from '../utils/programEngine.js';

export function AgendaTab({
  familyProfile,
  personalProfile,
  serviceReports = {},
  situationProfile,
  onNavigateTab
}) {
  const calcProgramStats = (prof) => {
    const { maxMonthIndex } = getDisplayedMonthRange(new Date(), true);
    let done = 0;
    let total = 0;
    for (let m = 0; m <= maxMonthIndex; m++) {
      for (let w = 1; w <= 4; w++) {
        total++;
        if (prof?.done?.[getSessionId(m, w)]) done++;
      }
    }
    return { done, total, percent: total > 0 ? Math.round((done / total) * 100) : 0 };
  };

  const familyStats = useMemo(() => calcProgramStats(familyProfile), [familyProfile?.done]);
  const personalStats = useMemo(() => calcProgramStats(personalProfile), [personalProfile?.done]);

  const statsBySection = useMemo(() => {
    const bitstring = familyProfile?.b?.r || '0'.repeat(364);
    const secMap = {};
    BIBLE_SECTIONS.forEach((s) => {
      secMap[s.id] = { id: s.id, name: s.name, color: s.color, done: 0, total: 0 };
    });
    BIBLE_GROUPS_BROCHURE.forEach((g, k) => {
      if (secMap[g.sectionId]) {
        secMap[g.sectionId].total++;
        if (bitstring.charAt(k) === '1') secMap[g.sectionId].done++;
      }
    });
    return Object.values(secMap).map((s) => ({
      ...s,
      percent: s.total > 0 ? Math.round((s.done / s.total) * 100) : 0
    }));
  }, [familyProfile?.b?.r]);

  const totalBibleDone = statsBySection.reduce((acc, s) => acc + s.done, 0);

  const curMonthKey = useMemo(() => {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
  }, []);

  const curServiceMinutes = useMemo(() => {
    const mins = serviceReports[curMonthKey]?.minutesByCat || {};
    return Object.values(mins).reduce((a, b) => a + b, 0);
  }, [serviceReports, curMonthKey]);

  const goalHours = Number(situationProfile?.serviceGoalHours || 0);

  return (
    <div className="page-content">
      <div className="hero-banner">
        <span className="badge badge-primary" style={{ marginBottom: '6px' }}>
          <CalendarDays size={12} />
          <span>Tableau de bord</span>
        </span>
        <h2 style={{ fontSize: '1.3rem', fontWeight: 900 }}>Agenda & Statistiques</h2>
        <p style={{ fontSize: '0.84rem', color: 'var(--text-muted)', marginTop: '2px' }}>
          Vue d’ensemble de votre culte familial, étude individuelle, lecture biblique et service.
        </p>

        <div className="grid-4" style={{ marginTop: '14px' }}>
          <button type="button" className="stat-tile" style={{ textAlign: 'left' }} onClick={() => onNavigateTab('family')}>
            <div className="stat-tile-value">{familyStats.percent}%</div>
            <div className="stat-tile-label">Culte familial ({familyStats.done}/{familyStats.total})</div>
          </button>
          <button type="button" className="stat-tile" style={{ textAlign: 'left' }} onClick={() => onNavigateTab('personal')}>
            <div className="stat-tile-value">{personalStats.percent}%</div>
            <div className="stat-tile-label">Étude perso ({personalStats.done}/{personalStats.total})</div>
          </button>
          <button type="button" className="stat-tile" style={{ textAlign: 'left' }} onClick={() => onNavigateTab('bible')}>
            <div className="stat-tile-value">{totalBibleDone}/364</div>
            <div className="stat-tile-label">Lecture Bible</div>
          </button>
          <button type="button" className="stat-tile" style={{ textAlign: 'left' }} onClick={() => onNavigateTab('service')}>
            <div className="stat-tile-value">
              {Math.floor(curServiceMinutes / 60)}h{String(curServiceMinutes % 60).padStart(2, '0')}
            </div>
            <div className="stat-tile-label">
              Service{goalHours > 0 ? ` / ${goalHours}h` : ' ce mois'}
            </div>
          </button>
        </div>
      </div>

      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '12px' }}>
          <BarChart3 size={19} style={{ color: 'var(--color-primary)' }} />
          <h3 style={{ fontSize: '1.05rem', fontWeight: 800 }}>Progression des programmes</h3>
        </div>

        <div style={{ marginBottom: '12px' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.86rem', fontWeight: 700 }}>
            <span>Culte familial (commun)</span>
            <span style={{ color: 'var(--text-muted)' }}>{familyStats.done} / {familyStats.total} ({familyStats.percent}%)</span>
          </div>
          <div className="progress-bar-bg">
            <div className="progress-bar-fill" style={{ width: `${familyStats.percent}%` }} />
          </div>
        </div>

        <div>
          <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.86rem', fontWeight: 700 }}>
            <span>Étude individuelle (privée)</span>
            <span style={{ color: 'var(--text-muted)' }}>{personalStats.done} / {personalStats.total} ({personalStats.percent}%)</span>
          </div>
          <div className="progress-bar-bg">
            <div className="progress-bar-fill green" style={{ width: `${personalStats.percent}%` }} />
          </div>
        </div>
      </div>

      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '8px', marginBottom: '12px' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
            <BookMarked size={19} style={{ color: 'var(--color-primary)' }} />
            <h3 style={{ fontSize: '1.05rem', fontWeight: 800 }}>Lecture de la Bible par section</h3>
          </div>
          <span className="badge badge-primary">
            {totalBibleDone} / 364 ({Math.round((totalBibleDone / 364) * 100)}%)
          </span>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
          {statsBySection.map((sec) => (
            <div key={sec.id} style={{ fontSize: '0.83rem' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '3px' }}>
                <span style={{ display: 'inline-flex', alignItems: 'center', gap: '7px' }}>
                  <span style={{ width: '10px', height: '10px', borderRadius: '3px', backgroundColor: sec.color }} />
                  <span style={{ fontWeight: 600 }}>{sec.id}. {sec.name}</span>
                </span>
                <span style={{ color: 'var(--text-muted)' }}>
                  {sec.done} / {sec.total} ({sec.percent}%)
                </span>
              </div>
              <div className="progress-bar-bg" style={{ height: '6px', margin: 0 }}>
                <div
                  className="progress-bar-fill"
                  style={{
                    width: `${sec.percent}%`,
                    background: sec.percent === 100 ? 'var(--status-synced)' : undefined
                  }}
                />
              </div>
            </div>
          ))}
        </div>
      </div>

      <div className="card card-subtle">
        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '6px' }}>
          <Sparkles size={17} style={{ color: 'var(--color-secondary)' }} />
          <h4 style={{ fontSize: '0.94rem', fontWeight: 800 }}>Rappel de votre profil</h4>
        </div>
        <div style={{ fontSize: '0.84rem', color: 'var(--text-muted)', display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
          <span className="badge">Foyer : {situationProfile?.householdType || 'Couple'}</span>
          <span className="badge">
            <Clock size={12} />
            <span>Culte : {situationProfile?.familyDurationMin || 60} min</span>
          </span>
          <span className="badge">
            <CheckCircle2 size={12} />
            <span>Étude : {situationProfile?.personalDurationMin || 45} min</span>
          </span>
        </div>
      </div>
    </div>
  );
}
