import React, { useMemo, useState, useEffect } from 'react';
import {
  BarChart3,
  BookMarked,
  Clock,
  CalendarDays,
  CalendarPlus,
  CheckCircle2,
  Sparkles,
  ChevronLeft,
  ChevronRight,
  Download,
  List,
  Grid3X3,
  RefreshCw,
  LogIn,
  LogOut,
  Settings,
  ExternalLink,
  BookOpen,
  Users,
  User,
  ArrowRight,
  Loader2,
  AlertCircle,
  Check
} from 'lucide-react';
import { BIBLE_SECTIONS, BIBLE_GROUPS_BROCHURE } from '../data/bibleReadingData.js';
import {
  getDisplayedMonthRange,
  getMonthIndex,
  getMonthLabel,
  getSessionId,
  formatDateFr
} from '../utils/programEngine.js';
import {
  WEEKDAY_OPTIONS,
  loadAgendaPrefs,
  saveAgendaPrefs,
  buildAgendaSessions,
  buildGoogleCalendarUrl,
  buildIcsContent,
  downloadIcsFile,
  buildMonthGridCells
} from '../utils/calendarUtils.js';
import {
  getGoogleClientId,
  saveGoogleClientId,
  isGoogleCalendarConfigured,
  isGoogleCalendarConnected,
  getCalendarSyncPrefs,
  saveCalendarSyncPrefs,
  getEventMap,
  connectGoogleCalendar,
  disconnectGoogleCalendar,
  syncEventsToGoogleCalendar
} from '../services/googleCalendarService.js';

export function AgendaTab({
  familyProfile,
  personalProfile,
  serviceReports = {},
  situationProfile,
  onNavigateTab
}) {
  const now = useMemo(() => new Date(), []);
  const todayIso = useMemo(() => now.toISOString().split('T')[0], [now]);
  const currentMonthIdx = useMemo(
    () => Math.max(0, getMonthIndex(now.getUTCFullYear(), now.getUTCMonth())),
    [now]
  );
  const { maxMonthIndex } = useMemo(() => getDisplayedMonthRange(now, true), [now]);

  const [subView, setSubView] = useState('agenda'); // 'agenda' | 'stats'
  const [viewMode, setViewMode] = useState('month'); // 'month' | 'list'
  const [profileFilter, setProfileFilter] = useState('all'); // 'all' | 'family' | 'personal'
  const [listScope, setListScope] = useState('month'); // 'month' | 'all'

  const [displayedYear, setDisplayedYear] = useState(() => now.getUTCFullYear());
  const [displayedMonth, setDisplayedMonth] = useState(() => now.getUTCMonth());
  const [selectedDateIso, setSelectedDateIso] = useState(todayIso);

  const [agendaPrefs, setAgendaPrefs] = useState(loadAgendaPrefs);
  const [showSchedulePrefs, setShowSchedulePrefs] = useState(false);

  // Google Calendar API state
  const [showGcalSetup, setShowGcalSetup] = useState(false);
  const [clientIdInput, setClientIdInput] = useState(() => getGoogleClientId());
  const [gcalConfigured, setGcalConfigured] = useState(() => isGoogleCalendarConfigured());
  const [gcalConnected, setGcalConnected] = useState(() => isGoogleCalendarConnected());
  const [syncPrefs, setSyncPrefs] = useState(getCalendarSyncPrefs);
  const [syncing, setSyncing] = useState(false);
  const [syncProgress, setSyncProgress] = useState(null);
  const [syncMsg, setSyncMsg] = useState({ type: '', text: '' });
  const [syncedKeys, setSyncedKeys] = useState(() => getEventMap());

  useEffect(() => {
    setGcalConnected(isGoogleCalendarConnected());
    setSyncedKeys(getEventMap());
  }, [subView]);

  const updateAgendaPref = (patch) => {
    setAgendaPrefs((prev) => {
      const next = { ...prev, ...patch };
      saveAgendaPrefs(next);
      return next;
    });
  };

  // All program events (from Nov 2026 to Dec next year) for ICS export, sync, and month cross-week overlap
  const allProgramEvents = useMemo(() => {
    return buildAgendaSessions({
      familyProfile,
      personalProfile,
      situationProfile,
      prefs: agendaPrefs,
      startMonthIndex: 0,
      endMonthIndex: maxMonthIndex,
      includeFamily: profileFilter !== 'personal',
      includePersonal: profileFilter !== 'family'
    });
  }, [familyProfile, personalProfile, situationProfile, agendaPrefs, maxMonthIndex, profileFilter]);

  const upcomingProgramEvents = useMemo(() => {
    return buildAgendaSessions({
      familyProfile,
      personalProfile,
      situationProfile,
      prefs: agendaPrefs,
      startMonthIndex: currentMonthIdx,
      endMonthIndex: maxMonthIndex,
      includeFamily: true,
      includePersonal: true
    });
  }, [familyProfile, personalProfile, situationProfile, agendaPrefs, currentMonthIdx, maxMonthIndex]);

  const displayedMonthKey = `${displayedYear}-${String(displayedMonth + 1).padStart(2, '0')}`;

  const displayedMonthEvents = useMemo(() => {
    return allProgramEvents.filter((ev) => ev.dateIso.startsWith(displayedMonthKey));
  }, [allProgramEvents, displayedMonthKey]);

  const eventsByDate = useMemo(() => {
    const map = {};
    allProgramEvents.forEach((ev) => {
      if (!map[ev.dateIso]) map[ev.dateIso] = [];
      map[ev.dateIso].push(ev);
    });
    return map;
  }, [allProgramEvents]);

  const calendarCells = useMemo(
    () => buildMonthGridCells(displayedYear, displayedMonth),
    [displayedYear, displayedMonth]
  );

  const selectedDayEvents = eventsByDate[selectedDateIso] || [];

  const listEvents = useMemo(() => {
    if (listScope === 'all') {
      return allProgramEvents.filter((ev) => ev.monthIndex >= currentMonthIdx);
    }
    return displayedMonthEvents;
  }, [listScope, allProgramEvents, displayedMonthEvents, currentMonthIdx]);

  // Month navigation helpers
  const goPrevMonth = () => {
    if (displayedMonth === 0) {
      setDisplayedYear((y) => y - 1);
      setDisplayedMonth(11);
    } else {
      setDisplayedMonth((m) => m - 1);
    }
  };

  const goNextMonth = () => {
    if (displayedMonth === 11) {
      setDisplayedYear((y) => y + 1);
      setDisplayedMonth(0);
    } else {
      setDisplayedMonth((m) => m + 1);
    }
  };

  const goToday = () => {
    setDisplayedYear(now.getUTCFullYear());
    setDisplayedMonth(now.getUTCMonth());
    setSelectedDateIso(todayIso);
  };

  // Exports .ics
  const handleExportMonthIcs = () => {
    const ics = buildIcsContent(
      displayedMonthEvents,
      `Culte et Étude - ${getMonthLabel(displayedYear, displayedMonth)}`
    );
    downloadIcsFile(ics, `culte-et-etude-${displayedMonthKey}.ics`);
  };

  const handleExportAllIcs = () => {
    const ics = buildIcsContent(upcomingProgramEvents, 'Culte et Étude - Programme complet');
    downloadIcsFile(ics, 'culte-et-etude-programme-complet.ics');
  };

  const handleExportSingleIcs = (ev) => {
    const ics = buildIcsContent([ev], ev.title);
    downloadIcsFile(ics, `${ev.profile}-${ev.dateIso}.ics`);
  };

  // Google Calendar API actions
  const handleSaveClientId = () => {
    saveGoogleClientId(clientIdInput);
    const configured = isGoogleCalendarConfigured();
    setGcalConfigured(configured);
    setSyncMsg({
      type: configured ? 'ok' : '',
      text: configured ? 'Client ID OAuth Google enregistré dans ce navigateur.' : 'Client ID supprimé.'
    });
  };

  const handleConnectGcal = async () => {
    setSyncMsg({ type: '', text: '' });
    try {
      await connectGoogleCalendar();
      setGcalConnected(true);
      setSyncMsg({ type: 'ok', text: 'Connecté à Google Agenda ! Vous pouvez synchroniser vos séances.' });
    } catch (err) {
      setSyncMsg({ type: 'err', text: err?.message || 'Connexion Google Agenda impossible.' });
    }
  };

  const handleDisconnectGcal = () => {
    disconnectGoogleCalendar();
    setGcalConnected(false);
    setSyncPrefs(getCalendarSyncPrefs());
    setSyncMsg({ type: '', text: 'Déconnecté de Google Agenda.' });
  };

  const handleSyncNow = async (scope = 'month') => {
    const eventsToSync = scope === 'all' ? upcomingProgramEvents : displayedMonthEvents;
    if (eventsToSync.length === 0) {
      setSyncMsg({ type: 'err', text: 'Aucune séance à synchroniser sur cette période.' });
      return;
    }

    setSyncing(true);
    setSyncMsg({ type: '', text: '' });
    setSyncProgress({ current: 0, total: eventsToSync.length, label: 'Préparation…' });

    try {
      const res = await syncEventsToGoogleCalendar(eventsToSync, {
        onProgress: (p) => setSyncProgress(p)
      });
      setSyncedKeys(getEventMap());
      setSyncPrefs(getCalendarSyncPrefs());
      setSyncMsg({
        type: 'ok',
        text: `Synchronisation réussie : ${res.created} créé(s), ${res.updated} mis à jour.`
      });
    } catch (err) {
      setGcalConnected(isGoogleCalendarConnected());
      setSyncMsg({ type: 'err', text: err?.message || 'Erreur lors de la synchronisation.' });
    } finally {
      setSyncing(false);
    }
  };

  const handleToggleAutoSync = () => {
    const next = saveCalendarSyncPrefs({ autoSync: !syncPrefs.autoSync });
    setSyncPrefs(next);
  };

  // ==================== STATS CALCULATIONS ====================
  const calcProgramStats = (prof) => {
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

  const familyStats = useMemo(() => calcProgramStats(familyProfile), [familyProfile?.done, maxMonthIndex]);
  const personalStats = useMemo(() => calcProgramStats(personalProfile), [personalProfile?.done, maxMonthIndex]);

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

  const curServiceMonthKey = useMemo(() => {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
  }, []);

  const curServiceMinutes = useMemo(() => {
    const mins = serviceReports[curServiceMonthKey]?.minutesByCat || {};
    return Object.values(mins).reduce((a, b) => a + b, 0);
  }, [serviceReports, curServiceMonthKey]);

  const goalHours = Number(situationProfile?.serviceGoalHours || 0);

  return (
    <div className="page-content">
      {/* En-tête + tuiles rapides */}
      <div className="hero-banner">
        <span className="badge badge-primary" style={{ marginBottom: '6px' }}>
          <CalendarDays size={12} />
          <span>Calendrier &amp; Tableau de bord</span>
        </span>
        <h2 style={{ fontSize: '1.3rem', fontWeight: 900 }}>Agenda &amp; Statistiques</h2>
        <p style={{ fontSize: '0.84rem', color: 'var(--text-muted)', marginTop: '2px' }}>
          Planifiez vos séances de culte familial et d’étude individuelle, exportez-les en .ics ou synchronisez-les avec Google Agenda.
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

      {/* Sous-onglets : Agenda | Statistiques */}
      <div className="segmented-tabs" role="tablist">
        <button
          type="button"
          role="tab"
          aria-selected={subView === 'agenda'}
          className={`segmented-tab ${subView === 'agenda' ? 'active' : ''}`}
          onClick={() => setSubView('agenda')}
        >
          <CalendarDays size={16} />
          <span>Agenda</span>
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={subView === 'stats'}
          className={`segmented-tab ${subView === 'stats' ? 'active' : ''}`}
          onClick={() => setSubView('stats')}
        >
          <BarChart3 size={16} />
          <span>Statistiques</span>
        </button>
      </div>

      {subView === 'agenda' ? (
        <>
          {/* Barre d'export .ics & Synchronisation Google Agenda */}
          <div className="card agenda-sync-box">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '10px' }}>
              <div>
                <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
                  <CalendarPlus size={18} style={{ color: 'var(--color-primary)' }} />
                  <h3 style={{ fontSize: '0.98rem', fontWeight: 800 }}>Google Agenda &amp; Export .ics</h3>
                  <span className={`badge ${gcalConnected ? 'badge-green' : 'badge-amber'}`}>
                    {gcalConnected ? 'API connectée' : 'Lien direct & .ics prêts'}
                  </span>
                </div>
                <p style={{ fontSize: '0.8rem', color: 'var(--text-muted)', marginTop: '3px', lineHeight: 1.45 }}>
                  Ajoutez une séance en un clic, téléchargez tout le programme en <strong>.ics</strong> (Google, Apple, Outlook) ou connectez l’API Google Agenda pour la synchronisation automatique.
                </p>
              </div>

              <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px' }}>
                <button
                  type="button"
                  className="btn btn-tonal btn-sm"
                  onClick={handleExportMonthIcs}
                  disabled={displayedMonthEvents.length === 0}
                >
                  <Download size={14} />
                  <span>Ce mois (.ics)</span>
                </button>
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={handleExportAllIcs}
                  disabled={upcomingProgramEvents.length === 0}
                >
                  <Download size={14} />
                  <span>Tout le programme (.ics)</span>
                </button>
              </div>
            </div>

            {/* Panneau API Google Calendar */}
            <div style={{ marginTop: '12px', paddingTop: '12px', borderTop: '1px solid var(--border-subtle)', display: 'flex', flexWrap: 'wrap', alignItems: 'center', gap: '8px' }}>
              {gcalConnected ? (
                <>
                  <button
                    type="button"
                    className="btn btn-primary btn-sm"
                    disabled={syncing}
                    onClick={() => handleSyncNow('month')}
                  >
                    {syncing ? <Loader2 size={14} className="spin-icon" /> : <RefreshCw size={14} />}
                    <span>Sync. ce mois</span>
                  </button>
                  <button
                    type="button"
                    className="btn btn-tonal btn-sm"
                    disabled={syncing}
                    onClick={() => handleSyncNow('all')}
                  >
                    <RefreshCw size={14} />
                    <span>Sync. tout ({upcomingProgramEvents.length})</span>
                  </button>
                  <label style={{ display: 'inline-flex', alignItems: 'center', gap: '6px', fontSize: '0.8rem', fontWeight: 700, cursor: 'pointer', padding: '4px 8px' }}>
                    <input
                      type="checkbox"
                      checked={Boolean(syncPrefs.autoSync)}
                      onChange={handleToggleAutoSync}
                      style={{ width: '17px', height: '17px', accentColor: 'var(--color-primary)' }}
                    />
                    <span>Synchronisation automatique</span>
                  </label>
                  <button
                    type="button"
                    className="btn btn-secondary btn-sm"
                    style={{ marginLeft: 'auto' }}
                    onClick={handleDisconnectGcal}
                  >
                    <LogOut size={14} />
                    <span>Déconnecter</span>
                  </button>
                </>
              ) : (
                <>
                  {gcalConfigured && (
                    <button
                      type="button"
                      className="btn btn-primary btn-sm"
                      onClick={handleConnectGcal}
                    >
                      <LogIn size={14} />
                      <span>Connecter Google Agenda (API)</span>
                    </button>
                  )}
                  <button
                    type="button"
                    className="btn btn-secondary btn-sm"
                    onClick={() => setShowGcalSetup((v) => !v)}
                  >
                    <Settings size={14} />
                    <span>{gcalConfigured ? 'Paramètres API' : 'Activer la sync. auto Google API'}</span>
                  </button>
                </>
              )}
            </div>

            {syncPrefs.lastSyncedAt && (
              <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)', marginTop: '6px' }}>
                Dernière synchro Google Agenda : {new Date(syncPrefs.lastSyncedAt).toLocaleString('fr-FR')}
              </div>
            )}

            {syncing && syncProgress && (
              <div style={{ marginTop: '10px' }}>
                <div style={{ fontSize: '0.78rem', fontWeight: 700, marginBottom: '4px' }}>{syncProgress.label}</div>
                <div className="progress-bar-bg" style={{ margin: 0 }}>
                  <div
                    className="progress-bar-fill"
                    style={{ width: `${syncProgress.total ? Math.round((syncProgress.current / syncProgress.total) * 100) : 0}%` }}
                  />
                </div>
              </div>
            )}

            {syncMsg.text && (
              <div
                style={{
                  marginTop: '8px',
                  fontSize: '0.8rem',
                  fontWeight: 700,
                  display: 'flex',
                  alignItems: 'center',
                  gap: '6px',
                  color: syncMsg.type === 'err' ? 'var(--error-accent)' : syncMsg.type === 'ok' ? 'var(--status-synced)' : 'var(--text-muted)'
                }}
              >
                {syncMsg.type === 'err' ? <AlertCircle size={14} /> : syncMsg.type === 'ok' ? <Check size={14} /> : null}
                <span>{syncMsg.text}</span>
              </div>
            )}

            {showGcalSetup && (
              <div className="card card-subtle" style={{ marginTop: '12px', marginBottom: 0, padding: '12px' }}>
                <div style={{ fontSize: '0.8rem', lineHeight: 1.45, color: 'var(--text-muted)', marginBottom: '8px' }}>
                  Pour la synchronisation directe via <strong>Google Calendar API</strong> depuis le web, indiquez votre <strong>Client ID OAuth 2.0</strong> Google Cloud (scope minimal <code>calendar.events</code>). Il reste stocké uniquement dans ce navigateur.
                </div>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
                  <input
                    type="text"
                    className="form-input"
                    style={{ flex: '1 1 240px', minHeight: '40px', fontSize: '0.84rem' }}
                    value={clientIdInput}
                    onChange={(e) => setClientIdInput(e.target.value)}
                    placeholder="123456789-xxxxx.apps.googleusercontent.com"
                    aria-label="Client ID OAuth Google"
                  />
                  <button type="button" className="btn btn-primary btn-sm" onClick={handleSaveClientId}>
                    <Check size={14} />
                    <span>Enregistrer</span>
                  </button>
                </div>
              </div>
            )}
          </div>

          {/* Contrôles de vue, filtres & horaires */}
          <div className="card card-subtle" style={{ padding: '12px 14px' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '10px' }}>
              <div className="chip-row">
                <button
                  type="button"
                  className={`chip ${viewMode === 'month' ? 'active' : ''}`}
                  onClick={() => setViewMode('month')}
                >
                  <Grid3X3 size={15} />
                  <span>Calendrier</span>
                </button>
                <button
                  type="button"
                  className={`chip ${viewMode === 'list' ? 'active' : ''}`}
                  onClick={() => setViewMode('list')}
                >
                  <List size={15} />
                  <span>Liste</span>
                </button>
              </div>

              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => setShowSchedulePrefs((v) => !v)}
              >
                <Clock size={14} />
                <span>Jours &amp; horaires</span>
              </button>
            </div>

            <div className="chip-row" style={{ marginTop: '10px' }}>
              <button
                type="button"
                className={`chip ${profileFilter === 'all' ? 'active' : ''}`}
                onClick={() => setProfileFilter('all')}
              >
                Tout ({allProgramEvents.filter((e) => e.dateIso.startsWith(displayedMonthKey)).length})
              </button>
              <button
                type="button"
                className={`chip ${profileFilter === 'family' ? 'active' : ''}`}
                onClick={() => setProfileFilter('family')}
              >
                <Users size={14} />
                <span>Culte familial</span>
              </button>
              <button
                type="button"
                className={`chip ${profileFilter === 'personal' ? 'active' : ''}`}
                onClick={() => setProfileFilter('personal')}
              >
                <User size={14} />
                <span>Étude perso</span>
              </button>
            </div>

            {showSchedulePrefs && (
              <div className="grid-2" style={{ marginTop: '12px', paddingTop: '12px', borderTop: '1px solid var(--border-subtle)' }}>
                <div>
                  <div className="form-label">Culte familial (jour &amp; heure)</div>
                  <div style={{ display: 'flex', gap: '8px' }}>
                    <select
                      className="form-select"
                      style={{ minHeight: '40px', fontSize: '0.86rem' }}
                      value={agendaPrefs.familyDayOffset}
                      onChange={(e) => updateAgendaPref({ familyDayOffset: Number(e.target.value) })}
                    >
                      {WEEKDAY_OPTIONS.map((w) => (
                        <option key={w.value} value={w.value}>{w.label}</option>
                      ))}
                    </select>
                    <input
                      type="time"
                      className="form-input"
                      style={{ width: '120px', minHeight: '40px', fontSize: '0.86rem' }}
                      value={agendaPrefs.familyTime}
                      onChange={(e) => updateAgendaPref({ familyTime: e.target.value })}
                    />
                  </div>
                </div>

                <div>
                  <div className="form-label">Étude individuelle (jour &amp; heure)</div>
                  <div style={{ display: 'flex', gap: '8px' }}>
                    <select
                      className="form-select"
                      style={{ minHeight: '40px', fontSize: '0.86rem' }}
                      value={agendaPrefs.personalDayOffset}
                      onChange={(e) => updateAgendaPref({ personalDayOffset: Number(e.target.value) })}
                    >
                      {WEEKDAY_OPTIONS.map((w) => (
                        <option key={w.value} value={w.value}>{w.label}</option>
                      ))}
                    </select>
                    <input
                      type="time"
                      className="form-input"
                      style={{ width: '120px', minHeight: '40px', fontSize: '0.86rem' }}
                      value={agendaPrefs.personalTime}
                      onChange={(e) => updateAgendaPref({ personalTime: e.target.value })}
                    />
                  </div>
                </div>
              </div>
            )}
          </div>

          {/* Navigation du mois */}
          <div className="card">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px', marginBottom: '12px' }}>
              <button
                type="button"
                className="btn btn-secondary btn-icon"
                onClick={goPrevMonth}
                aria-label="Mois précédent"
              >
                <ChevronLeft size={20} />
              </button>

              <div style={{ textAlign: 'center' }}>
                <h3 style={{ fontSize: '1.1rem', fontWeight: 900 }}>
                  {getMonthLabel(displayedYear, displayedMonth)}
                </h3>
                <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                  {displayedMonthEvents.length} séance(s) planifiée(s)
                </div>
              </div>

              <div style={{ display: 'flex', gap: '6px' }}>
                <button type="button" className="btn btn-tonal btn-sm" onClick={goToday}>
                  Aujourd’hui
                </button>
                <button
                  type="button"
                  className="btn btn-secondary btn-icon"
                  onClick={goNextMonth}
                  aria-label="Mois suivant"
                >
                  <ChevronRight size={20} />
                </button>
              </div>
            </div>

            {viewMode === 'month' ? (
              <>
                <div className="calendar-weekdays">
                  {WEEKDAY_OPTIONS.map((w) => (
                    <div key={w.value} className="calendar-weekday">{w.short}</div>
                  ))}
                </div>

                <div className="calendar-grid">
                  {calendarCells.map((cell) => {
                    const dayEvents = eventsByDate[cell.dateIso] || [];
                    const isToday = cell.dateIso === todayIso;
                    const isSelected = cell.dateIso === selectedDateIso;

                    return (
                      <button
                        key={cell.dateIso}
                        type="button"
                        onClick={() => setSelectedDateIso(cell.dateIso)}
                        className={[
                          'calendar-day',
                          !cell.isCurrentMonth ? 'outside' : '',
                          isToday ? 'today' : '',
                          isSelected ? 'selected' : ''
                        ].filter(Boolean).join(' ')}
                        aria-label={`${formatDateFr(cell.dateIso)}${dayEvents.length ? `, ${dayEvents.length} séance(s)` : ''}`}
                      >
                        <span className="calendar-day-num">{cell.day}</span>

                        {dayEvents.map((ev) => (
                          <span
                            key={ev.key}
                            className={`calendar-event-pill ${ev.profile} ${ev.isDone ? 'done' : ''}`}
                            title={ev.title}
                          >
                            {ev.startTime} · {ev.profile === 'family' ? 'Culte' : 'Étude'}
                          </span>
                        ))}

                        {dayEvents.length > 0 && (
                          <span className="calendar-dots-row">
                            {dayEvents.map((ev) => (
                              <span key={ev.key} className={`calendar-event-dot ${ev.profile}`} />
                            ))}
                          </span>
                        )}
                      </button>
                    );
                  })}
                </div>

                {/* Légende */}
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: '12px', marginTop: '12px', fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                    <span className="calendar-event-dot family" />
                    <span>Culte familial</span>
                  </span>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                    <span className="calendar-event-dot personal" />
                    <span>Étude individuelle</span>
                  </span>
                </div>
              </>
            ) : (
              <div>
                <div className="chip-row" style={{ marginBottom: '12px' }}>
                  <button
                    type="button"
                    className={`chip ${listScope === 'month' ? 'active' : ''}`}
                    onClick={() => setListScope('month')}
                  >
                    Séances du mois ({displayedMonthEvents.length})
                  </button>
                  <button
                    type="button"
                    className={`chip ${listScope === 'all' ? 'active' : ''}`}
                    onClick={() => setListScope('all')}
                  >
                    Tout à venir ({allProgramEvents.filter((e) => e.monthIndex >= currentMonthIdx).length})
                  </button>
                </div>

                {listEvents.length === 0 ? (
                  <p style={{ fontSize: '0.86rem', color: 'var(--text-muted)', textAlign: 'center', padding: '16px 0' }}>
                    Aucune séance sur cette période.
                  </p>
                ) : (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: '10px', maxHeight: '620px', overflowY: 'auto', paddingRight: '4px' }}>
                    {listEvents.map((ev) => (
                      <AgendaSessionCard
                        key={ev.key}
                        event={ev}
                        isSynced={Boolean(syncedKeys[ev.key])}
                        onExportIcs={() => handleExportSingleIcs(ev)}
                        onOpenTab={() => onNavigateTab(ev.profile)}
                      />
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>

          {/* Détail du jour sélectionné (en mode Calendrier mensuel) */}
          {viewMode === 'month' && (
            <div className="card">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '8px', marginBottom: '10px' }}>
                <h3 style={{ fontSize: '1rem', fontWeight: 800 }}>
                  {formatDateFr(selectedDateIso)}
                </h3>
                <span className="badge">
                  {selectedDayEvents.length} séance(s)
                </span>
              </div>

              {selectedDayEvents.length === 0 ? (
                <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
                  Aucune séance prévue ce jour. Sélectionnez un jour marqué d’un point coloré ou ajustez vos jours habituels ci-dessus.
                </p>
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                  {selectedDayEvents.map((ev) => (
                    <AgendaSessionCard
                      key={ev.key}
                      event={ev}
                      isSynced={Boolean(syncedKeys[ev.key])}
                      onExportIcs={() => handleExportSingleIcs(ev)}
                      onOpenTab={() => onNavigateTab(ev.profile)}
                    />
                  ))}
                </div>
              )}
            </div>
          )}
        </>
      ) : (
        /* ==================== ONGLET STATISTIQUES ==================== */
        <>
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
        </>
      )}
    </div>
  );
}

function AgendaSessionCard({ event, isSynced, onExportIcs, onOpenTab }) {
  const gcalUrl = useMemo(() => buildGoogleCalendarUrl(event), [event]);

  return (
    <div className={`agenda-session-card ${event.profile} ${event.isDone ? 'done' : ''}`}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '6px', marginBottom: '6px' }}>
        <div style={{ display: 'flex', alignItems: 'center', flexWrap: 'wrap', gap: '6px' }}>
          <span className={`badge ${event.profile === 'family' ? 'badge-primary' : 'badge-green'}`}>
            {event.profile === 'family' ? <Users size={12} /> : <User size={12} />}
            <span>{event.profileLabel}</span>
          </span>
          <span className="badge">
            <Clock size={12} />
            <span>{formatDateFr(event.dateIso)} · {event.startTime} ({event.durationMin} min)</span>
          </span>
          {event.isDone && (
            <span className="badge badge-green">
              <CheckCircle2 size={12} />
              <span>Terminée</span>
            </span>
          )}
          {event.isCustom && <span className="badge badge-amber">personnalisé</span>}
          {isSynced && (
            <span className="badge badge-green" title="Synchronisée avec Google Agenda">
              <Check size={12} />
              <span>Synchro Google</span>
            </span>
          )}
        </div>
      </div>

      <div style={{ fontWeight: 800, fontSize: '1rem', color: 'var(--text-main)', marginBottom: '3px' }}>
        {event.theme}
      </div>

      {event.references && (
        <div style={{ fontSize: '0.83rem', color: 'var(--text-muted)', marginBottom: '6px' }}>
          {event.references}
        </div>
      )}

      {event.weeklyBible && (
        <div className="badge badge-amber" style={{ marginBottom: '8px', borderRadius: 'var(--radius-sm)' }}>
          <BookOpen size={13} />
          <span>Lecture biblique : <strong>{event.weeklyBible}</strong></span>
        </div>
      )}

      {event.note && (
        <div style={{ fontSize: '0.79rem', color: 'var(--text-muted)', marginBottom: '8px', lineHeight: 1.4, whiteSpace: 'pre-line' }}>
          {event.note.length > 180 ? `${event.note.slice(0, 180)}…` : event.note}
        </div>
      )}

      <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px', marginTop: '6px' }}>
        <a
          href={gcalUrl}
          target="_blank"
          rel="noopener noreferrer"
          className="btn btn-primary btn-sm"
        >
          <CalendarPlus size={14} />
          <span>Ajouter à Google Agenda</span>
        </a>
        <button type="button" className="btn btn-secondary btn-sm" onClick={onExportIcs}>
          <Download size={14} />
          <span>.ics</span>
        </button>
        <a
          href={event.jwUrl}
          target="_blank"
          rel="noopener noreferrer"
          className="btn btn-secondary btn-sm"
        >
          <ExternalLink size={13} />
          <span>jw.org</span>
        </a>
        <button type="button" className="btn btn-tonal btn-sm" onClick={onOpenTab}>
          <ArrowRight size={14} />
          <span>Ouvrir</span>
        </button>
      </div>
    </div>
  );
}
