import React, { useState } from 'react';
import {
  X,
  Settings,
  Users,
  User,
  Clock,
  KeyRound,
  Copy,
  Shield,
  Sun,
  Moon,
  Globe,
  Plus,
  LogOut,
  LogIn,
  Sparkles,
  Eye,
  EyeOff,
  Trash2,
  Check
} from 'lucide-react';
import { formatFamilyCodeDisplay } from '../services/firebaseService.js';
import {
  getStoredGeminiKey,
  hasUserLocalKey,
  saveGeminiKey
} from '../services/aiService.js';

export function SettingsModal({
  isOpen,
  onClose,
  currentUser,
  familyId,
  situationProfile,
  onUpdateSituation,
  language,
  onChangeLanguage,
  isDark,
  onToggleTheme,
  onCreateFamily,
  onJoinFamily,
  onOpenAuth,
  onLogout,
  onOpenPrivacyPolicy
}) {
  const [joinCodeInput, setJoinCodeInput] = useState('');
  const [joinMsg, setJoinMsg] = useState({ type: '', text: '' });
  const [copied, setCopied] = useState(false);
  const [childAgeInput, setChildAgeInput] = useState('');
  const [aiKeyInput, setAiKeyInput] = useState(() => getStoredGeminiKey());
  const [showAiKey, setShowAiKey] = useState(false);
  const [aiKeyStatus, setAiKeyStatus] = useState('');
  const [aiConfigured, setAiConfigured] = useState(() => Boolean(getStoredGeminiKey()));

  if (!isOpen) return null;

  const ages = situationProfile?.childrenAges || [];

  const addChildAge = () => {
    const num = parseInt(childAgeInput, 10);
    if (Number.isNaN(num) || num < 0 || num > 25) return;
    onUpdateSituation({ childrenAges: [...ages, num].sort((a, b) => a - b) });
    setChildAgeInput('');
  };

  const removeChildAge = (idx) => {
    onUpdateSituation({ childrenAges: ages.filter((_, i) => i !== idx) });
  };

  const handleJoin = async (e) => {
    e.preventDefault();
    setJoinMsg({ type: '', text: '' });
    try {
      await onJoinFamily(joinCodeInput);
      setJoinMsg({ type: 'ok', text: 'Profil familial rejoint avec succès !' });
      setJoinCodeInput('');
    } catch (err) {
      setJoinMsg({ type: 'err', text: err.message || 'Code invalide' });
    }
  };

  const handleCopy = async () => {
    if (!familyId) return;
    try {
      await navigator.clipboard.writeText(familyId);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch (_) {}
  };

  return (
    <div className="modal-overlay" onClick={onClose} role="dialog" aria-modal="true" aria-label="Paramètres">
      <div className="modal-content" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
            <div className="brand-icon" style={{ width: '36px', height: '36px' }}>
              <Settings size={19} />
            </div>
            <div>
              <h3 style={{ fontSize: '1.15rem', fontWeight: 900 }}>Paramètres & Profils</h3>
              <p style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                Configurez votre foyer pour chaque situation
              </p>
            </div>
          </div>
          <button type="button" className="touch-target btn-icon" onClick={onClose} aria-label="Fermer">
            <X size={20} />
          </button>
        </div>

        {/* Apparence & Langue */}
        <div className="card card-subtle">
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '10px', justifyContent: 'space-between', alignItems: 'center' }}>
            <button type="button" className="btn btn-secondary btn-sm" onClick={onToggleTheme}>
              {isDark ? <Sun size={15} /> : <Moon size={15} />}
              <span>{isDark ? 'Passer en mode clair' : 'Passer en mode sombre'}</span>
            </button>

            <div style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
              <Globe size={15} style={{ color: 'var(--color-primary)' }} />
              {['fr', 'en', 'es'].map((code) => (
                <button
                  key={code}
                  type="button"
                  className={`chip ${language === code ? 'active' : ''}`}
                  style={{ minHeight: '34px', padding: '4px 10px' }}
                  onClick={() => onChangeLanguage(code)}
                >
                  {code.toUpperCase()}
                </button>
              ))}
            </div>
          </div>
        </div>

        {/* 1. Culte familial */}
        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '10px' }}>
            <Users size={18} style={{ color: 'var(--color-primary)' }} />
            <h4 style={{ fontSize: '0.96rem', fontWeight: 800 }}>Culte familial</h4>
          </div>
          <div className="grid-2">
            <div className="form-group">
              <label className="form-label" htmlFor="cfg-household">Composition du foyer</label>
              <select
                id="cfg-household"
                className="form-select"
                value={situationProfile?.householdType || 'Couple'}
                onChange={(e) => onUpdateSituation({ householdType: e.target.value })}
              >
                <option value="Célibataire">Célibataire</option>
                <option value="Couple">Couple</option>
                <option value="Famille avec enfants">Famille avec enfants</option>
              </select>
            </div>
            <div className="form-group">
              <label className="form-label" htmlFor="cfg-fam-dur">Durée habituelle (min)</label>
              <input
                id="cfg-fam-dur"
                type="number"
                min={15}
                max={180}
                className="form-input"
                value={situationProfile?.familyDurationMin || 60}
                onChange={(e) => onUpdateSituation({ familyDurationMin: Number(e.target.value) || 60 })}
              />
            </div>
          </div>

          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label">Âges des enfants (adaptation histoires & activités)</label>
            <div style={{ display: 'flex', gap: '8px', marginBottom: '8px' }}>
              <input
                type="number"
                min={0}
                max={25}
                className="form-input"
                style={{ width: '110px' }}
                placeholder="Ex. 6"
                value={childAgeInput}
                onChange={(e) => setChildAgeInput(e.target.value)}
              />
              <button type="button" className="btn btn-tonal btn-sm" onClick={addChildAge}>
                <Plus size={15} />
                <span>Ajouter</span>
              </button>
            </div>
            {ages.length > 0 && (
              <div className="chip-row">
                {ages.map((age, idx) => (
                  <button
                    key={`${age}-${idx}`}
                    type="button"
                    className="chip active"
                    onClick={() => removeChildAge(idx)}
                    title="Cliquer pour retirer"
                  >
                    {age} ans ×
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* 2. Étude individuelle & Service */}
        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '10px' }}>
            <User size={18} style={{ color: 'var(--color-primary)' }} />
            <h4 style={{ fontSize: '0.96rem', fontWeight: 800 }}>Étude individuelle & Service</h4>
          </div>
          <div className="grid-2">
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label" htmlFor="cfg-pers-dur">Étude perso (min / sem.)</label>
              <input
                id="cfg-pers-dur"
                type="number"
                min={15}
                max={240}
                className="form-input"
                value={situationProfile?.personalDurationMin || 45}
                onChange={(e) => onUpdateSituation({ personalDurationMin: Number(e.target.value) || 45 })}
              />
            </div>
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label" htmlFor="cfg-svc-goal">
                <span style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                  <Clock size={13} /> Objectif service (h / mois)
                </span>
              </label>
              <input
                id="cfg-svc-goal"
                type="number"
                min={0}
                max={150}
                className="form-input"
                value={situationProfile?.serviceGoalHours ?? 0}
                onChange={(e) => onUpdateSituation({ serviceGoalHours: Math.max(0, Number(e.target.value) || 0) })}
              />
            </div>
          </div>
        </div>

        {/* 3. Code de famille */}
        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '10px' }}>
            <KeyRound size={18} style={{ color: 'var(--color-primary)' }} />
            <h4 style={{ fontSize: '0.96rem', fontWeight: 800 }}>Code de famille (Profil partagé)</h4>
          </div>
          {familyId ? (
            <div style={{ display: 'flex', alignItems: 'center', gap: '10px', background: 'var(--bg-card-subtle)', padding: '10px 14px', borderRadius: 'var(--radius-sm)', marginBottom: '12px' }}>
              <strong style={{ fontSize: '1.1rem', letterSpacing: '1px', color: 'var(--color-primary)' }}>
                {formatFamilyCodeDisplay(familyId)}
              </strong>
              <button type="button" onClick={handleCopy} className="btn btn-secondary btn-sm" style={{ marginLeft: 'auto' }}>
                <Copy size={14} />
                <span>{copied ? 'Copié !' : 'Copier'}</span>
              </button>
            </div>
          ) : (
            <button type="button" onClick={onCreateFamily} className="btn btn-primary btn-sm" style={{ marginBottom: '12px' }}>
              Générer mon code de famille
            </button>
          )}
          <form onSubmit={handleJoin} style={{ display: 'flex', gap: '8px' }}>
            <input
              type="text"
              className="form-input"
              placeholder="Rejoindre : CE-XXXX-XXXX"
              value={joinCodeInput}
              onChange={(e) => setJoinCodeInput(e.target.value)}
            />
            <button type="submit" className="btn btn-secondary btn-sm">Rejoindre</button>
          </form>
          {joinMsg.text && (
            <p style={{ fontSize: '0.8rem', marginTop: '6px', color: joinMsg.type === 'err' ? 'var(--error-accent)' : 'var(--status-synced)' }}>
              {joinMsg.text}
            </p>
          )}
        </div>

        {/* 4. Intelligence Artificielle (Gemini — Web) */}
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px', flexWrap: 'wrap', marginBottom: '8px' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
              <Sparkles size={18} style={{ color: 'var(--color-primary)' }} />
              <h4 style={{ fontSize: '0.96rem', fontWeight: 800 }}>Intelligence Artificielle (Gemini — Web)</h4>
            </div>
            <span className={`badge ${aiConfigured ? 'badge-green' : 'badge-amber'}`}>
              {aiConfigured ? 'Configurée' : 'Non configurée'}
            </span>
          </div>
          <p style={{ fontSize: '0.8rem', color: 'var(--text-muted)', marginBottom: '10px', lineHeight: 1.45 }}>
            Active le générateur de programme, les activités ludiques et les histoires bibliques adaptées sur la version web. Votre clé reste stockée uniquement dans ce navigateur et n’est jamais envoyée à nos fichiers. (Sur Android, Firebase AI Logic est utilisé automatiquement.)
          </p>
          <div style={{ display: 'flex', gap: '8px', alignItems: 'center', flexWrap: 'wrap' }}>
            <div style={{ position: 'relative', flex: '1 1 200px', display: 'flex', alignItems: 'center' }}>
              <input
                type={showAiKey ? 'text' : 'password'}
                className="form-input"
                style={{ paddingRight: '40px' }}
                placeholder="AIza..."
                value={aiKeyInput}
                onChange={(e) => {
                  setAiKeyInput(e.target.value);
                  setAiKeyStatus('');
                }}
                aria-label="Clé API Gemini"
              />
              <button
                type="button"
                className="touch-target btn-icon"
                onClick={() => setShowAiKey((v) => !v)}
                aria-label={showAiKey ? 'Masquer la clé' : 'Afficher la clé'}
                style={{ position: 'absolute', right: '2px', width: '36px', height: '36px' }}
              >
                {showAiKey ? <EyeOff size={16} /> : <Eye size={16} />}
              </button>
            </div>
            <button
              type="button"
              className="btn btn-primary btn-sm"
              onClick={() => {
                saveGeminiKey(aiKeyInput);
                const nextConfigured = Boolean(getStoredGeminiKey());
                setAiConfigured(nextConfigured);
                setAiKeyStatus(nextConfigured ? 'Clé enregistrée localement.' : 'Clé effacée.');
              }}
            >
              <Check size={14} />
              <span>Enregistrer</span>
            </button>
            {(hasUserLocalKey() || aiKeyInput) && (
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => {
                  saveGeminiKey('');
                  setAiKeyInput('');
                  setAiConfigured(Boolean(getStoredGeminiKey()));
                  setAiKeyStatus('Clé locale supprimée.');
                }}
              >
                <Trash2 size={14} />
                <span>Effacer</span>
              </button>
            )}
          </div>
          {aiKeyStatus && (
            <p style={{ fontSize: '0.78rem', marginTop: '6px', color: 'var(--color-primary)', fontWeight: 700 }}>
              {aiKeyStatus}
            </p>
          )}
        </div>

        {/* 5. Compte & Confidentialité */}
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px', justifyContent: 'space-between', alignItems: 'center', marginTop: '6px' }}>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
            {currentUser && currentUser.uid !== 'local_user' ? (
              <button type="button" className="btn btn-danger btn-sm" onClick={onLogout}>
                <LogOut size={15} />
                <span>Déconnexion ({currentUser.email})</span>
              </button>
            ) : (
              <button type="button" className="btn btn-tonal btn-sm" onClick={() => { onClose(); onOpenAuth(); }}>
                <LogIn size={15} />
                <span>Se connecter / Synchroniser</span>
              </button>
            )}
          </div>

          <button type="button" className="btn btn-secondary btn-sm" onClick={onOpenPrivacyPolicy}>
            <Shield size={15} />
            <span>Confidentialité</span>
          </button>
        </div>
      </div>
    </div>
  );
}
