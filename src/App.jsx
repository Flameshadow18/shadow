import React, { useState, useEffect } from 'react';
import {
  CalendarDays,
  Sparkles,
  BookOpen,
  Settings2
} from 'lucide-react';

import { appState } from './services/appStateService.js';
import { Header } from './components/Header.jsx';
import { ProgramTab } from './components/ProgramTab.jsx';
import { ThemesTab } from './components/ThemesTab.jsx';
import { BibleTab } from './components/BibleTab.jsx';
import { SettingsTab } from './components/SettingsTab.jsx';
import { AuthModal } from './components/AuthModal.jsx';
import { FamilyOnboardingModal } from './components/FamilyOnboardingModal.jsx';
import { PrivacyPolicyModal } from './components/PrivacyPolicyModal.jsx';

export function App() {
  const [state, setState] = useState(() => appState.getState());
  const [activeTab, setActiveTab] = useState('program'); // 'program' | 'themes' | 'bible' | 'settings'

  const [showAuthModal, setShowAuthModal] = useState(false);
  const [showOnboardingModal, setShowOnboardingModal] = useState(false);
  const [showPrivacyModal, setShowPrivacyModal] = useState(false);

  useEffect(() => {
    const unsub = appState.subscribe((nextState) => {
      setState(nextState);
    });

    // Écouteur pour basculer de profil via l'application native Android
    const handleSwitchProfile = (e) => {
      if (e?.detail?.profile) {
        appState.setActiveProfile(e.detail.profile);
      }
    };
    window.addEventListener('switch-profile', handleSwitchProfile);

    // Vérifier également les paramètres d'URL au chargement
    try {
      const params = new URLSearchParams(window.location.search);
      const urlProfile = params.get('profile');
      if (urlProfile === 'family' || urlProfile === 'personal') {
        appState.setActiveProfile(urlProfile);
      }
    } catch (_) {}

    return () => {
      unsub();
      window.removeEventListener('switch-profile', handleSwitchProfile);
    };
  }, []);

  // Détection du besoin d'onboarding famille si l'utilisateur en fait la demande explicite
  useEffect(() => {
    // Si l'utilisateur n'est pas connecté et qu'il n'a pas encore de profil local
    // On conserve le mode local par défaut pour une consultation immédiate sans écran bloquant
  }, [state.currentUser, state.activeProfile, state.familyId]);

  const currentProfileState = state.activeProfile === 'family' ? state.familyProfile : state.personalProfile;

  return (
    <div className="app-container">
      {/* En-tête avec sélecteur de profil et ligne d'état */}
      <Header
        activeProfile={state.activeProfile}
        setActiveProfile={(prof) => appState.setActiveProfile(prof)}
        syncStatus={state.syncStatus}
        familyId={state.familyId}
        onOpenFamilyCode={() => setActiveTab('settings')}
      />

      {/* Vue active parmi les 4 onglets */}
      <main style={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
        {activeTab === 'program' && (
          <ProgramTab
            activeProfile={state.activeProfile}
            profileState={currentProfileState}
            familyId={state.familyId}
            onToggleDone={(sId) => appState.toggleSessionDone(sId)}
            onUpdateNotes={(sId, text) => appState.updateSessionNotes(sId, text)}
            onUpdateResource={(sId, text) => appState.updateSessionResource(sId, text)}
            onSetOverride={(sId, t, r) => appState.setSessionOverride(sId, t, r)}
            onResetOverride={(sId) => appState.resetSessionOverride(sId)}
            onCopyToPersonal={(t, r) => appState.copyThemeToPersonalStudy(t, r)}
          />
        )}

        {activeTab === 'themes' && (
          <ThemesTab
            activeProfile={state.activeProfile}
            themes={currentProfileState?.bank || []}
            onAddTheme={(t, r) => appState.addBankTheme(t, r)}
            onUpdateTheme={(idx, t, r) => appState.updateBankTheme(idx, t, r)}
            onDeleteTheme={(idx) => appState.deleteBankTheme(idx)}
            onResetThemes={() => appState.resetBankThemesToDefault()}
            onCopyToPersonal={(t, r) => appState.copyThemeToPersonalStudy(t, r)}
          />
        )}

        {activeTab === 'bible' && (
          <BibleTab
            profileState={currentProfileState}
            onToggleBibleReading={(k) => appState.toggleBibleReading(k)}
            onUpdateBibleSettings={(settings) => appState.updateBibleSettings(settings)}
          />
        )}

        {activeTab === 'settings' && (
          <SettingsTab
            currentUser={state.currentUser}
            familyId={state.familyId}
            activeProfile={state.activeProfile}
            familyProfile={state.familyProfile}
            personalProfile={state.personalProfile}
            onLogout={() => appState.logoutUser()}
            onResetPassword={(email) => appState.resetPassword(email)}
            onCreateFamily={() => appState.createFamilyProfile()}
            onJoinFamily={(code) => appState.joinFamilyProfile(code)}
            onOpenPrivacyPolicy={() => setShowPrivacyModal(true)}
          />
        )}
      </main>

      {/* Barre de navigation basse à 4 onglets */}
      <nav className="bottom-nav" aria-label="Navigation principale">
        <button
          type="button"
          onClick={() => setActiveTab('program')}
          className={`nav-item ${activeTab === 'program' ? 'active' : ''}`}
          aria-label="Onglet Programme"
        >
          <CalendarDays />
          <span>Programme</span>
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('themes')}
          className={`nav-item ${activeTab === 'themes' ? 'active' : ''}`}
          aria-label="Onglet Mes thèmes"
        >
          <Sparkles />
          <span>Mes thèmes</span>
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('bible')}
          className={`nav-item ${activeTab === 'bible' ? 'active' : ''}`}
          aria-label="Onglet Lecture de la Bible"
        >
          <BookOpen />
          <span>Lecture Bible</span>
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('settings')}
          className={`nav-item ${activeTab === 'settings' ? 'active' : ''}`}
          aria-label="Onglet Suivi et réglages"
        >
          <Settings2 />
          <span>Suivi & Réglages</span>
        </button>
      </nav>

      {/* Modale d'authentification */}
      <AuthModal
        isOpen={showAuthModal && !state.currentUser}
        onClose={() => setShowAuthModal(false)}
        onLogin={(em, pw) => appState.loginUser(em, pw)}
        onRegister={(em, pw) => appState.registerUser(em, pw)}
        onResetPassword={(em) => appState.resetPassword(em)}
        onContinueGuest={() => {
          appState.loginUser('invite@local.app', 'demo123');
          setShowAuthModal(false);
        }}
      />

      {/* Modale d'onboarding profil commun */}
      <FamilyOnboardingModal
        isOpen={showOnboardingModal && Boolean(state.currentUser && state.activeProfile === 'family' && !state.familyId)}
        onClose={() => setShowOnboardingModal(false)}
        onCreate={() => appState.createFamilyProfile()}
        onJoin={(code) => appState.joinFamilyProfile(code)}
      />

      {/* Modale de politique de confidentialité */}
      <PrivacyPolicyModal
        isOpen={showPrivacyModal}
        onClose={() => setShowPrivacyModal(false)}
      />
    </div>
  );
}
