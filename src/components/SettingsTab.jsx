import React, { useState, useMemo } from 'react';
import {
  BarChart3,
  KeyRound,
  Copy,
  LogOut,
  Mail,
  Shield,
  HelpCircle,
  CheckCircle,
  ExternalLink,
  BookMarked,
  Layers,
  CalendarDays
} from 'lucide-react';

import { BIBLE_SECTIONS, BIBLE_GROUPS_BROCHURE } from '../data/bibleReadingData.js';
import { formatFamilyCodeDisplay } from '../services/firebaseService.js';
import { getDisplayedMonthRange, getMonthRawSessions, getSessionId } from '../utils/programEngine.js';

export function SettingsTab({
  currentUser,
  familyId,
  activeProfile,
  familyProfile,
  personalProfile,
  onLogout,
  onResetPassword,
  onCreateFamily,
  onJoinFamily,
  onOpenPrivacyPolicy
}) {
  const [joinCodeInput, setJoinCodeInput] = useState('');
  const [joinError, setJoinError] = useState('');
  const [joinSuccess, setJoinSuccess] = useState('');
  const [copiedCode, setCopiedCode] = useState(false);
  const [resetSent, setResetSent] = useState(false);

  const currentProf = activeProfile === 'family' ? familyProfile : personalProfile;

  // Calculs d'avancement par objectif (4 lignes) pour le profil actif
  const statsByObjective = useMemo(() => {
    const { maxMonthIndex } = getDisplayedMonthRange(new Date(), true);
    // Objectifs: S1, S2, S3, S4
    const objMap = {
      1: { name: activeProfile === 'family' ? '1. Connaître Jéhovah' : '1. Mieux connaître Jéhovah', done: 0, total: 0 },
      2: { name: '2. Qualité chrétienne', done: 0, total: 0 },
      3: { name: activeProfile === 'family' ? '3. Vie de couple' : '3. Approfondir un sujet', done: 0, total: 0 },
      4: { name: activeProfile === 'family' ? '4. Connaissances' : '4. Méditer et appliquer', done: 0, total: 0 }
    };

    for (let m = 0; m <= maxMonthIndex; m++) {
      for (let w = 1; w <= 4; w++) {
        const sId = getSessionId(m, w);
        objMap[w].total++;
        if (currentProf?.done?.[sId]) {
          objMap[w].done++;
        }
      }
    }

    return Object.values(objMap).map(o => ({
      ...o,
      percent: o.total > 0 ? Math.round((o.done / o.total) * 100) : 0
    }));
  }, [activeProfile, currentProf?.done]);

  // Calculs d'avancement de la lecture biblique par section (10 lignes)
  const statsBySection = useMemo(() => {
    const bitstring = currentProf?.b?.r || '0'.repeat(364);
    // Dans l'ordre de la brochure d'origine, chaque index k correspond à un sectionId
    const secMap = {};
    BIBLE_SECTIONS.forEach(s => {
      secMap[s.id] = { id: s.id, name: s.name, color: s.color, done: 0, total: 0 };
    });

    BIBLE_GROUPS_BROCHURE.forEach((g, k) => {
      if (secMap[g.sectionId]) {
        secMap[g.sectionId].total++;
        if (bitstring.charAt(k) === '1') {
          secMap[g.sectionId].done++;
        }
      }
    });

    return Object.values(secMap).map(s => ({
      ...s,
      percent: s.total > 0 ? Math.round((s.done / s.total) * 100) : 0
    }));
  }, [currentProf?.b?.r]);

  const totalBibleDone = useMemo(() => {
    const bitstring = currentProf?.b?.r || '0'.repeat(364);
    let c = 0;
    for (let i = 0; i < bitstring.length; i++) {
      if (bitstring.charAt(i) === '1') c++;
    }
    return c;
  }, [currentProf?.b?.r]);

  const handleCopyCode = async () => {
    if (!familyId) return;
    try {
      await navigator.clipboard.writeText(familyId);
      setCopiedCode(true);
      setTimeout(() => setCopiedCode(false), 2000);
    } catch (e) {
      console.warn(e);
    }
  };

  const handleJoin = async (e) => {
    e.preventDefault();
    setJoinError('');
    setJoinSuccess('');
    try {
      await onJoinFamily(joinCodeInput);
      setJoinSuccess('Profil de famille rejoint avec succès !');
      setJoinCodeInput('');
    } catch (err) {
      setJoinError(err.message || "Erreur lors de la jonction du profil");
    }
  };

  const handlePasswordReset = async () => {
    if (!currentUser?.email) return;
    try {
      await onResetPassword(currentUser.email);
      setResetSent(true);
      setTimeout(() => setResetSent(false), 4000);
    } catch (e) {
      console.warn(e);
    }
  };

  return (
    <div className="page-content">
      {/* 1. Statistiques d'avancement du programme */}
      <div className="card" style={{ marginBottom: '16px' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '12px' }}>
          <BarChart3 size={20} style={{ color: 'var(--color-primary)' }} />
          <h2 style={{ fontSize: '1.15rem', fontWeight: 800 }}>
            Avancement du programme — {activeProfile === 'family' ? 'Culte familial' : 'Étude personnelle'}
          </h2>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
          {statsByObjective.map((obj, i) => (
            <div key={i}>
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.85rem', fontWeight: 600 }}>
                <span>{obj.name}</span>
                <span style={{ color: 'var(--text-muted)' }}>{obj.done} / {obj.total} ({obj.percent}%)</span>
              </div>
              <div className="progress-bar-bg" style={{ height: '6px', margin: '4px 0 0 0' }}>
                <div className="progress-bar-fill" style={{ width: `${obj.percent}%` }} />
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* 2. Avancement de la lecture biblique par section (10 lignes) */}
      <div className="card" style={{ marginBottom: '16px' }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '12px' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
            <BookMarked size={20} style={{ color: 'var(--color-primary)' }} />
            <h2 style={{ fontSize: '1.15rem', fontWeight: 800 }}>
              Lecture de la Bible par section
            </h2>
          </div>
          <span className="badge" style={{ fontWeight: 700 }}>
            Total : {totalBibleDone} / 364 ({Math.round((totalBibleDone / 364) * 100)}%)
          </span>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
          {statsBySection.map((sec) => (
            <div key={sec.id} style={{ fontSize: '0.825rem' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '3px' }}>
                <span style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                  <span style={{ width: '10px', height: '10px', borderRadius: '3px', backgroundColor: sec.color, display: 'inline-block' }} />
                  <span style={{ fontWeight: 600 }}>{sec.id}. {sec.name}</span>
                </span>
                <span style={{ color: 'var(--text-muted)' }}>
                  {sec.done} / {sec.total} ({sec.percent}%)
                </span>
              </div>
              <div className="progress-bar-bg" style={{ height: '5px', margin: 0 }}>
                <div
                  className="progress-bar-fill"
                  style={{ width: `${sec.percent}%`, backgroundColor: sec.percent === 100 ? 'var(--status-synced)' : 'var(--color-primary)' }}
                />
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* 3. Code de famille et Partage */}
      <div className="card" style={{ marginBottom: '16px' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '12px' }}>
          <KeyRound size={20} style={{ color: 'var(--color-primary)' }} />
          <h2 style={{ fontSize: '1.15rem', fontWeight: 800 }}>Code de famille (Profil commun)</h2>
        </div>

        {familyId ? (
          <div>
            <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginBottom: '10px' }}>
              Partagez ce code avec votre conjoint(e) pour synchroniser le culte familial sur son téléphone :
            </p>
            <div style={{ display: 'flex', alignItems: 'center', gap: '10px', background: 'var(--bg-card-subtle)', padding: '12px 14px', borderRadius: 'var(--radius-sm)', marginBottom: '14px' }}>
              <div style={{ fontSize: '1.25rem', fontWeight: 800, letterSpacing: '1px', color: 'var(--color-primary)' }}>
                {formatFamilyCodeDisplay(familyId)}
              </div>
              <button
                type="button"
                onClick={handleCopyCode}
                className="btn btn-secondary btn-sm"
                style={{ marginLeft: 'auto' }}
              >
                <Copy size={14} />
                <span>{copiedCode ? 'Copié !' : 'Copier'}</span>
              </button>
            </div>
          </div>
        ) : (
          <div style={{ marginBottom: '16px' }}>
            <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginBottom: '10px' }}>
              Vous n'avez pas encore configuré de profil commun pour votre couple.
            </p>
            <button
              type="button"
              onClick={onCreateFamily}
              className="btn btn-primary btn-sm"
            >
              Générer mon code de famille
            </button>
          </div>
        )}

        {/* Rejoindre un autre profil commun */}
        <div style={{ borderTop: '1px solid var(--border-subtle)', paddingTop: '12px' }}>
          <div style={{ fontWeight: 600, fontSize: '0.875rem', marginBottom: '6px' }}>
            Rejoindre le code de votre conjoint(e)
          </div>
          <form onSubmit={handleJoin} style={{ display: 'flex', gap: '8px' }}>
            <input
              type="text"
              className="form-input"
              style={{ minHeight: '40px', fontSize: '0.9rem', textTransform: 'uppercase' }}
              placeholder="Ex : CE-9F2A-8K4M"
              value={joinCodeInput}
              onChange={(e) => setJoinCodeInput(e.target.value)}
              required
            />
            <button type="submit" className="btn btn-secondary btn-sm" style={{ whiteSpace: 'nowrap' }}>
              Rejoindre
            </button>
          </form>
          {joinError && <p style={{ color: '#EF4444', fontSize: '0.8rem', marginTop: '6px' }}>{joinError}</p>}
          {joinSuccess && <p style={{ color: '#10B981', fontSize: '0.8rem', marginTop: '6px' }}>{joinSuccess}</p>}
        </div>
      </div>

      {/* 4. Compte utilisateur & Sécurité */}
      <div className="card" style={{ marginBottom: '16px' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '12px' }}>
          <Shield size={20} style={{ color: 'var(--color-primary)' }} />
          <h2 style={{ fontSize: '1.15rem', fontWeight: 800 }}>Compte & Sécurité</h2>
        </div>

        {currentUser ? (
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '12px', fontSize: '0.9rem' }}>
              <Mail size={16} style={{ color: 'var(--text-muted)' }} />
              <span style={{ fontWeight: 600 }}>{currentUser.email}</span>
            </div>

            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
              <button
                type="button"
                onClick={handlePasswordReset}
                className="btn btn-secondary btn-sm"
              >
                <span>Mot de passe oublié</span>
              </button>
              <button
                type="button"
                onClick={onLogout}
                className="btn btn-secondary btn-sm"
                style={{ color: '#EF4444' }}
              >
                <LogOut size={14} />
                <span>Déconnexion</span>
              </button>
            </div>
            {resetSent && (
              <p style={{ color: '#10B981', fontSize: '0.8rem', marginTop: '8px' }}>
                Un e-mail de réinitialisation de mot de passe a été envoyé.
              </p>
            )}
          </div>
        ) : (
          <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
            Session locale active. Connectez-vous pour synchroniser vos données dans le cloud.
          </p>
        )}
      </div>

      {/* 5. Politique de confidentialité & À propos */}
      <div className="card" style={{ marginBottom: '16px' }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
          <div>
            <h3 style={{ fontSize: '0.95rem', fontWeight: 700 }}>Politique de confidentialité</h3>
            <p style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
              Stockage Firebase, protection des données personnelles et suppression sur demande.
            </p>
          </div>
          <button
            type="button"
            onClick={onOpenPrivacyPolicy}
            className="btn btn-secondary btn-sm"
          >
            Consulter
          </button>
        </div>
      </div>
    </div>
  );
}
