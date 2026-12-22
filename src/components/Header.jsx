import React from 'react';
import {
  BookOpen,
  Cloud,
  CloudOff,
  RefreshCw,
  Sun,
  Moon,
  Settings,
  Globe,
  Home
} from 'lucide-react';

export function Header({
  syncStatus,
  language = 'fr',
  isDark = false,
  onToggleTheme,
  onChangeLanguage,
  onOpenSettings,
  onOpenWelcome,
  sectionSubtitle
}) {
  const isOffline = syncStatus === 'offline';

  return (
    <header className="app-header">
      <div className="header-inner">
        <button
          type="button"
          className="brand-mark"
          onClick={onOpenWelcome}
          title="Afficher l'écran d'accueil"
          style={{ textAlign: 'left' }}
        >
          <div className="brand-icon">
            <BookOpen size={20} />
          </div>
          <div style={{ minWidth: 0 }}>
            <div className="brand-title">
              {language === 'en' ? 'Worship & Study' : language === 'es' ? 'Adoración y Estudio' : 'Culte & Étude'}
            </div>
            <div className="brand-subtitle">
              {sectionSubtitle || 'jw.org · wol.jw.org · TMN étude'}
            </div>
          </div>
        </button>

        <div className="header-actions">
          <div
            className={`status-pill ${isOffline ? 'offline' : 'online'}`}
            title={isOffline ? 'Hors ligne (cache local actif)' : 'Synchronisation prête'}
          >
            {syncStatus === 'saving' ? (
              <RefreshCw size={14} className="spin-icon" />
            ) : isOffline ? (
              <CloudOff size={14} />
            ) : (
              <Cloud size={14} />
            )}
            <span className="status-pill-label">
              {syncStatus === 'saving'
                ? (language === 'en' ? 'Saving' : 'Sauvegarde')
                : isOffline
                  ? (language === 'en' ? 'Offline' : 'Hors ligne')
                  : (language === 'en' ? 'Synced' : 'En ligne')}
            </span>
          </div>

          <button
            type="button"
            className="icon-chip-btn"
            onClick={() => {
              const order = ['fr', 'en', 'es'];
              const next = order[(order.indexOf(language) + 1) % order.length];
              onChangeLanguage(next);
            }}
            aria-label="Changer la langue"
            title="Changer la langue (FR / EN / ES)"
          >
            <Globe size={15} style={{ color: 'var(--color-primary)' }} />
            <span>{language.toUpperCase()}</span>
          </button>

          <button
            type="button"
            className="icon-chip-btn"
            onClick={onToggleTheme}
            aria-label={isDark ? 'Passer en mode clair' : 'Passer en mode sombre'}
            title={isDark ? 'Mode clair' : 'Mode sombre'}
          >
            {isDark ? (
              <Sun size={17} style={{ color: 'var(--color-primary)' }} />
            ) : (
              <Moon size={17} style={{ color: 'var(--color-primary)' }} />
            )}
          </button>

          <button
            type="button"
            className="icon-chip-btn"
            onClick={onOpenWelcome}
            aria-label="Écran d'accueil"
            title="Écran d'accueil"
          >
            <Home size={17} style={{ color: 'var(--text-muted)' }} />
          </button>

          <button
            type="button"
            className="icon-chip-btn primary-tint"
            onClick={onOpenSettings}
            aria-label="Paramètres et profils par situation"
            title="Paramètres (roue dentée)"
          >
            <Settings size={18} />
          </button>
        </div>
      </div>
    </header>
  );
}
