import React, { useState, useEffect, useCallback } from 'react';
import {
  Users,
  BookOpen,
  Clock,
  CalendarDays,
  BookMarked,
  Settings,
  Home
} from 'lucide-react';

import { appState } from './services/appStateService.js';
import {
  getMonthIndex,
  getSessionDate,
  getSessionSundayDate,
  getSessionId
} from './utils/programEngine.js';
import {
  loadAgendaPrefs,
  buildAgendaSessions
} from './utils/calendarUtils.js';
import {
  isGoogleCalendarConnected,
  getCalendarSyncPrefs,
  syncEventsToGoogleCalendar
} from './services/googleCalendarService.js';
import { WelcomeScreen } from './components/WelcomeScreen.jsx';
import { Header } from './components/Header.jsx';
import { ProgramTab } from './components/ProgramTab.jsx';
import { ServiceTab, loadServiceReports } from './components/ServiceTab.jsx';
import { BibleTab } from './components/BibleTab.jsx';
import { AgendaTab } from './components/AgendaTab.jsx';
import { SettingsModal } from './components/SettingsModal.jsx';
import { AuthModal } from './components/AuthModal.jsx';
import { FamilyOnboardingModal } from './components/FamilyOnboardingModal.jsx';
import { PrivacyPolicyModal } from './components/PrivacyPolicyModal.jsx';

const THEME_KEY = 'culte_etude_theme';
const LANG_KEY = 'culte_etude_lang';
const SITUATION_KEY = 'culte_etude_situation_v1';
const WELCOME_SEEN_KEY = 'culte_etude_welcome_seen_v1';

const DEFAULT_SITUATION = {
  householdType: 'Couple',
  childrenAges: [],
  familyDurationMin: 60,
  personalDurationMin: 45,
  serviceGoalHours: 0
};

function loadSituation() {
  try {
    const raw = localStorage.getItem(SITUATION_KEY);
    return raw ? { ...DEFAULT_SITUATION, ...JSON.parse(raw) } : DEFAULT_SITUATION;
  } catch (_) {
    return DEFAULT_SITUATION;
  }
}

export function App() {
  const [state, setState] = useState(() => appState.getState());
  const [activeTab, setActiveTab] = useState('family'); // 'family' | 'personal' | 'service' | 'bible' | 'agenda'
  const [showWelcome, setShowWelcome] = useState(() => {
    try {
      return localStorage.getItem(WELCOME_SEEN_KEY) !== '1';
    } catch (_) {
      return true;
    }
  });

  const [theme, setTheme] = useState(() => {
    try {
      const saved = localStorage.getItem(THEME_KEY);
      if (saved === 'dark' || saved === 'light') return saved;
      return window.matchMedia?.('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
    } catch (_) {
      return 'light';
    }
  });

  const [language, setLanguage] = useState(() => {
    try {
      const saved = localStorage.getItem(LANG_KEY);
      return ['fr', 'en', 'es'].includes(saved) ? saved : 'fr';
    } catch (_) {
      return 'fr';
    }
  });

  const [situationProfile, setSituationProfile] = useState(loadSituation);
  const [serviceReports, setServiceReports] = useState(() => loadServiceReports());

  const [showSettingsModal, setShowSettingsModal] = useState(false);
  const [showAuthModal, setShowAuthModal] = useState(false);
  const [showOnboardingModal, setShowOnboardingModal] = useState(false);
  const [showPrivacyModal, setShowPrivacyModal] = useState(false);

  const isDark = theme === 'dark';

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
    try {
      localStorage.setItem(THEME_KEY, theme);
    } catch (_) {}
  }, [theme]);

  useEffect(() => {
    document.documentElement.setAttribute('lang', language);
    try {
      localStorage.setItem(LANG_KEY, language);
    } catch (_) {}
  }, [language]);

  // Synchronisation automatique Google Agenda (si activée et connectée)
  useEffect(() => {
    const syncPrefs = getCalendarSyncPrefs();
    if (!syncPrefs.autoSync || !isGoogleCalendarConnected()) return;

    const timer = setTimeout(() => {
      const now = new Date();
      const curM = Math.max(0, getMonthIndex(now.getUTCFullYear(), now.getUTCMonth()));
      const events = buildAgendaSessions({
        familyProfile: state.familyProfile,
        personalProfile: state.personalProfile,
        situationProfile,
        prefs: loadAgendaPrefs(),
        startMonthIndex: curM,
        endMonthIndex: curM + 1,
        includeFamily: true,
        includePersonal: true
      });
      if (events.length > 0) {
        syncEventsToGoogleCalendar(events).catch(() => {});
      }
    }, 3000);

    return () => clearTimeout(timer);
  }, [state.familyProfile, state.personalProfile, situationProfile]);

  useEffect(() => {
    const unsub = appState.subscribe((nextState) => {
      setState(nextState);
    });

    const handleSwitchProfile = (e) => {
      const prof = e?.detail?.profile;
      if (prof === 'family' || prof === 'personal') {
        appState.setActiveProfile(prof);
        setActiveTab(prof);
        setShowWelcome(false);
      }
    };
    window.addEventListener('switch-profile', handleSwitchProfile);

    try {
      const params = new URLSearchParams(window.location.search);
      const urlProfile = params.get('profile');
      if (urlProfile === 'family' || urlProfile === 'personal') {
        appState.setActiveProfile(urlProfile);
        setActiveTab(urlProfile);
        setShowWelcome(false);
      }
    } catch (_) {}

    return () => {
      unsub();
      window.removeEventListener('switch-profile', handleSwitchProfile);
    };
  }, []);

  const enterApp = useCallback(() => {
    try {
      localStorage.setItem(WELCOME_SEEN_KEY, '1');
    } catch (_) {}
    setShowWelcome(false);
  }, []);

  const navigateTab = useCallback((tab) => {
    setActiveTab(tab);
    if (tab === 'family' || tab === 'personal') {
      appState.setActiveProfile(tab);
    }
  }, []);

  const updateSituation = useCallback((patch) => {
    setSituationProfile((prev) => {
      const next = { ...prev, ...patch };
      try {
        localStorage.setItem(SITUATION_KEY, JSON.stringify(next));
      } catch (_) {}
      return next;
    });
  }, []);

  const handleSaveStoryNote = useCallback((story) => {
    const noteText = story.text?.includes('📖 Histoire biblique')
      ? story.text
      : `📖 Histoire biblique : ${story.title}${story.ref ? ` (${story.ref})` : ''}\nSource : jw.org / wol.jw.org · Traduction du monde nouveau (édition d’étude)\n\n${story.text}`;
    appState.addBankTheme(
      `Histoire : ${story.title}`,
      `${story.ref || 'Bible'} · jw.org / wol.jw.org · TMN étude`
    );
    appState.updateSessionNotes('0', noteText);
  }, []);

  const handleApplyGeneratedSessions = useCallback((sessions) => {
    if (!Array.isArray(sessions) || sessions.length === 0) return;

    const now = new Date();
    const todayIso = now.toISOString().split('T')[0];
    const startMonthIdx = Math.max(0, getMonthIndex(now.getUTCFullYear(), now.getUTCMonth()));
    const startYear = now.getUTCFullYear();
    const startMonth = now.getUTCMonth();

    // Trouver la semaine en cours (1..4) comme point de départ
    let startWeek = 1;
    for (let w = 1; w <= 4; w++) {
      const mon = getSessionDate(startYear, startMonth, w);
      const sun = getSessionSundayDate(startYear, startMonth, w);
      if (todayIso >= mon && todayIso <= sun) {
        startWeek = w;
        break;
      }
      if (mon > todayIso) {
        startWeek = w;
        break;
      }
    }

    const baseLinearIdx = startMonthIdx * 4 + (startWeek - 1);

    sessions.forEach((sess, idx) => {
      const offset = Number.isInteger(sess.weekOffset) ? sess.weekOffset : idx;
      const linearIdx = baseLinearIdx + Math.max(0, offset);
      const mIdx = Math.floor(linearIdx / 4);
      const week = (linearIdx % 4) + 1;
      const sId = getSessionId(mIdx, week);

      const refsParts = [sess.references, sess.materials].filter(Boolean);
      appState.setSessionOverride(sId, sess.theme, refsParts.join(' · '));
      if (sess.primaryUrl) {
        appState.updateSessionResource(sId, sess.primaryUrl);
      }
      if (sess.studyPlan) {
        appState.updateSessionNotes(
          sId,
          `[${sess.category || 'IA'}] ${sess.studyPlan}`
        );
      }
    });
  }, []);

  const navItems = [
    {
      id: 'family',
      shortLabel: language === 'en' ? 'Worship' : language === 'es' ? 'Adoración' : 'Culte',
      fullLabel: language === 'en' ? 'Family Worship' : language === 'es' ? 'Adoración en familia' : 'Culte familial',
      icon: Users
    },
    {
      id: 'personal',
      shortLabel: language === 'en' ? 'Study' : language === 'es' ? 'Estudio' : 'Étude',
      fullLabel: language === 'en' ? 'Personal Study' : language === 'es' ? 'Estudio personal' : 'Étude individuelle',
      icon: BookMarked
    },
    {
      id: 'service',
      shortLabel: language === 'en' ? 'Ministry' : language === 'es' ? 'Servicio' : 'Service',
      fullLabel: language === 'en' ? 'Ministry Report' : language === 'es' ? 'Informe de servicio' : 'Rapport de service',
      icon: Clock
    },
    {
      id: 'bible',
      shortLabel: language === 'en' ? 'Bible' : language === 'es' ? 'Biblia' : 'Bible',
      fullLabel: language === 'en' ? 'Bible & Stories' : language === 'es' ? 'Biblia e Historias' : 'Bible & Histoires',
      icon: BookOpen
    },
    {
      id: 'agenda',
      shortLabel: 'Agenda',
      fullLabel: language === 'en' ? 'Agenda & Stats' : language === 'es' ? 'Agenda y Estad.' : 'Agenda & Stats',
      icon: CalendarDays
    }
  ];

  const activeNavMeta = navItems.find((n) => n.id === activeTab) || navItems[0];

  if (showWelcome) {
    return (
      <>
        <WelcomeScreen
          language={language}
          onChangeLanguage={setLanguage}
          isDark={isDark}
          onToggleTheme={() => setTheme((t) => (t === 'dark' ? 'light' : 'dark'))}
          onEnterApp={enterApp}
          onOpenSignIn={() => setShowAuthModal(true)}
        />
        <AuthModal
          isOpen={showAuthModal}
          onClose={() => {
            setShowAuthModal(false);
            enterApp();
          }}
          onLogin={(em, pw) => appState.loginUser(em, pw)}
          onRegister={(em, pw) => appState.registerUser(em, pw)}
          onResetPassword={(em) => appState.resetPassword(em)}
          onContinueGuest={() => {
            setShowAuthModal(false);
            enterApp();
          }}
        />
      </>
    );
  }

  return (
    <div className="app-shell">
      <Header
        syncStatus={state.syncStatus}
        language={language}
        isDark={isDark}
        sectionSubtitle={activeNavMeta.fullLabel}
        onToggleTheme={() => setTheme((t) => (t === 'dark' ? 'light' : 'dark'))}
        onChangeLanguage={setLanguage}
        onOpenSettings={() => setShowSettingsModal(true)}
        onOpenWelcome={() => setShowWelcome(true)}
      />

      <div className="app-body">
        {/* Rail de navigation latéral (Desktop / Tablette large) */}
        <aside className="nav-rail" aria-label="Navigation latérale">
          <div className="rail-section-label">Espaces</div>
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                className={`rail-item ${active ? 'active' : ''}`}
                onClick={() => navigateTab(item.id)}
              >
                <Icon size={20} />
                <span>{item.fullLabel}</span>
              </button>
            );
          })}

          <div className="rail-section-label" style={{ marginTop: '14px' }}>Outils</div>
          <button type="button" className="rail-item" onClick={() => setShowWelcome(true)}>
            <Home size={19} />
            <span>Écran d’accueil</span>
          </button>
          <button type="button" className="rail-item" onClick={() => setShowSettingsModal(true)}>
            <Settings size={19} />
            <span>Paramètres</span>
          </button>
        </aside>

        {/* Contenu principal */}
        <main className="app-main">
          {activeTab === 'family' && (
            <ProgramTab
              activeProfile="family"
              profileState={state.familyProfile}
              familyId={state.familyId}
              situationProfile={situationProfile}
              onToggleDone={(sId) => appState.toggleSessionDone(sId)}
              onUpdateNotes={(sId, text) => appState.updateSessionNotes(sId, text)}
              onUpdateResource={(sId, text) => appState.updateSessionResource(sId, text)}
              onSetOverride={(sId, t, r) => appState.setSessionOverride(sId, t, r)}
              onResetOverride={(sId) => appState.resetSessionOverride(sId)}
              onCopyToPersonal={(t, r) => appState.copyThemeToPersonalStudy(t, r)}
              onAddTheme={(t, r) => appState.addBankTheme(t, r)}
              onUpdateTheme={(idx, t, r) => appState.updateBankTheme(idx, t, r)}
              onDeleteTheme={(idx) => appState.deleteBankTheme(idx)}
              onResetThemes={() => appState.resetBankThemesToDefault()}
              language={language}
              onApplyGeneratedSessions={handleApplyGeneratedSessions}
              onOpenSettings={() => setShowSettingsModal(true)}
            />
          )}

          {activeTab === 'personal' && (
            <ProgramTab
              activeProfile="personal"
              profileState={state.personalProfile}
              familyId={state.familyId}
              situationProfile={situationProfile}
              onToggleDone={(sId) => appState.toggleSessionDone(sId)}
              onUpdateNotes={(sId, text) => appState.updateSessionNotes(sId, text)}
              onUpdateResource={(sId, text) => appState.updateSessionResource(sId, text)}
              onSetOverride={(sId, t, r) => appState.setSessionOverride(sId, t, r)}
              onResetOverride={(sId) => appState.resetSessionOverride(sId)}
              onCopyToPersonal={(t, r) => appState.copyThemeToPersonalStudy(t, r)}
              onAddTheme={(t, r) => appState.addBankTheme(t, r)}
              onUpdateTheme={(idx, t, r) => appState.updateBankTheme(idx, t, r)}
              onDeleteTheme={(idx) => appState.deleteBankTheme(idx)}
              onResetThemes={() => appState.resetBankThemesToDefault()}
              language={language}
              onApplyGeneratedSessions={handleApplyGeneratedSessions}
              onOpenSettings={() => setShowSettingsModal(true)}
            />
          )}

          {activeTab === 'service' && (
            <ServiceTab
              situationProfile={situationProfile}
              onReportsChange={setServiceReports}
            />
          )}

          {activeTab === 'bible' && (
            <BibleTab
              profileState={state.activeProfile === 'personal' ? state.personalProfile : state.familyProfile}
              language={language}
              childrenAges={situationProfile?.childrenAges || []}
              situationProfile={situationProfile}
              onToggleBibleReading={(k) => appState.toggleBibleReading(k)}
              onUpdateBibleSettings={(settings) => appState.updateBibleSettings(settings)}
              onSaveStoryNote={handleSaveStoryNote}
              onOpenSettings={() => setShowSettingsModal(true)}
            />
          )}

          {activeTab === 'agenda' && (
            <AgendaTab
              familyProfile={state.familyProfile}
              personalProfile={state.personalProfile}
              serviceReports={serviceReports}
              situationProfile={situationProfile}
              onNavigateTab={navigateTab}
            />
          )}
        </main>
      </div>

      {/* Barre de navigation basse mobile (5 onglets alignés sur Android) */}
      <nav className="bottom-nav" aria-label="Navigation principale">
        {navItems.map((item) => {
          const Icon = item.icon;
          const active = activeTab === item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => navigateTab(item.id)}
              className={`nav-item ${active ? 'active' : ''}`}
              aria-label={item.fullLabel}
            >
              <span className="nav-item-pill">
                <Icon size={21} />
              </span>
              <span>{item.shortLabel}</span>
            </button>
          );
        })}
      </nav>

      {/* Modale Paramètres (roue dentée) */}
      <SettingsModal
        isOpen={showSettingsModal}
        onClose={() => setShowSettingsModal(false)}
        currentUser={state.currentUser}
        familyId={state.familyId}
        situationProfile={situationProfile}
        onUpdateSituation={updateSituation}
        language={language}
        onChangeLanguage={setLanguage}
        isDark={isDark}
        onToggleTheme={() => setTheme((t) => (t === 'dark' ? 'light' : 'dark'))}
        onCreateFamily={() => appState.createFamilyProfile()}
        onJoinFamily={(code) => appState.joinFamilyProfile(code)}
        onOpenAuth={() => setShowAuthModal(true)}
        onLogout={() => appState.logoutUser()}
        onOpenPrivacyPolicy={() => {
          setShowSettingsModal(false);
          setShowPrivacyModal(true);
        }}
      />

      <AuthModal
        isOpen={showAuthModal}
        onClose={() => setShowAuthModal(false)}
        onLogin={(em, pw) => appState.loginUser(em, pw)}
        onRegister={(em, pw) => appState.registerUser(em, pw)}
        onResetPassword={(em) => appState.resetPassword(em)}
        onContinueGuest={() => setShowAuthModal(false)}
      />

      <FamilyOnboardingModal
        isOpen={showOnboardingModal && Boolean(state.currentUser && state.activeProfile === 'family' && !state.familyId)}
        onClose={() => setShowOnboardingModal(false)}
        onCreate={() => appState.createFamilyProfile()}
        onJoin={(code) => appState.joinFamilyProfile(code)}
      />

      <PrivacyPolicyModal
        isOpen={showPrivacyModal}
        onClose={() => setShowPrivacyModal(false)}
      />
    </div>
  );
}
