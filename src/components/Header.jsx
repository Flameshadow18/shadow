import React from 'react';
import { Users, User, Wifi, WifiOff, RefreshCw, KeyRound } from 'lucide-react';
import { formatFamilyCodeDisplay } from '../services/firebaseService.js';

export function Header({
  activeProfile,
  setActiveProfile,
  syncStatus,
  familyId,
  onOpenFamilyCode
}) {
  return (
    <header className="app-header">
      <div className="profile-switch-container">
        <button
          type="button"
          onClick={() => setActiveProfile('family')}
          className={`profile-tab-btn ${activeProfile === 'family' ? 'active' : ''}`}
          aria-label="Profil culte familial"
        >
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
            <Users size={16} />
            <span>Culte familial (commun)</span>
          </span>
        </button>

        <button
          type="button"
          onClick={() => setActiveProfile('personal')}
          className={`profile-tab-btn ${activeProfile === 'personal' ? 'active' : ''}`}
          aria-label="Profil étude personnelle"
        >
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
            <User size={16} />
            <span>Étude personnelle (privé)</span>
          </span>
        </button>
      </div>

      <div className="status-bar">
        <div className="status-indicator">
          {syncStatus === 'synced' && (
            <>
              <span className="status-dot synced" />
              <span>Synchronisé</span>
            </>
          )}
          {syncStatus === 'saving' && (
            <>
              <RefreshCw size={12} className="animate-spin" style={{ color: 'var(--status-saving)' }} />
              <span>Enregistrement…</span>
            </>
          )}
          {syncStatus === 'offline' && (
            <>
              <span className="status-dot offline" />
              <span>Hors ligne (cache persistant)</span>
            </>
          )}
        </div>

        {activeProfile === 'family' && familyId && (
          <button
            type="button"
            onClick={onOpenFamilyCode}
            className="badge"
            style={{ cursor: 'pointer', border: '1px solid var(--border-subtle)' }}
            title="Cliquez pour afficher le code de partage"
          >
            <KeyRound size={12} />
            <span>Code : {formatFamilyCodeDisplay(familyId)}</span>
          </button>
        )}
      </div>
    </header>
  );
}
