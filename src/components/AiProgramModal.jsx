import React, { useState } from 'react';
import {
  X,
  Sparkles,
  Loader2,
  ExternalLink,
  Check,
  AlertCircle,
  Settings,
  Calendar
} from 'lucide-react';
import {
  PROGRAM_SCOPES,
  AiNotConfiguredError,
  bibleEditionName,
  generateStudyProgram,
  isAiConfigured
} from '../services/aiService.js';

const SCOPE_LIST = [
  PROGRAM_SCOPES['1w'],
  PROGRAM_SCOPES['1m'],
  PROGRAM_SCOPES['3m'],
  PROGRAM_SCOPES['6m'],
  PROGRAM_SCOPES['1y']
];

export function AiProgramModal({
  isOpen,
  onClose,
  activeProfile,
  situationProfile,
  language = 'fr',
  onApplySessions,
  onOpenSettings
}) {
  const [scope, setScope] = useState('1m');
  const [specificNeeds, setSpecificNeeds] = useState('');
  const [loading, setLoading] = useState(false);
  const [progress, setProgress] = useState(null);
  const [error, setError] = useState(null);
  const [needsConfig, setNeedsConfig] = useState(false);
  const [sessions, setSessions] = useState([]);

  if (!isOpen) return null;

  const isFamily = activeProfile === 'family';
  const configured = isAiConfigured();

  const handleGenerate = async () => {
    setError(null);
    setNeedsConfig(false);
    setLoading(true);
    setProgress({ current: 0, total: PROGRAM_SCOPES[scope]?.sessionCount || 1, label: 'Préparation de la génération…' });

    try {
      const result = await generateStudyProgram({
        profileType: activeProfile,
        scope,
        specificNeeds,
        situationProfile,
        language,
        onProgress: (p) => setProgress(p)
      });
      setSessions(result);
    } catch (err) {
      if (err instanceof AiNotConfiguredError) {
        setNeedsConfig(true);
      }
      setError(err?.message || 'Impossible de générer le programme.');
    } finally {
      setLoading(false);
    }
  };

  const handleApply = () => {
    if (sessions.length === 0) return;
    onApplySessions?.(sessions);
    onClose();
  };

  return (
    <div className="modal-overlay" onClick={onClose} role="dialog" aria-modal="true" aria-label="Générateur de programme IA">
      <div className="modal-content" onClick={(e) => e.stopPropagation()} style={{ maxWidth: '680px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '14px' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
            <div className="brand-icon" style={{ width: '38px', height: '38px' }}>
              <Sparkles size={19} />
            </div>
            <div>
              <h3 style={{ fontSize: '1.15rem', fontWeight: 900 }}>
                Générateur de programme (IA)
              </h3>
              <p style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                {isFamily ? 'Culte familial' : 'Étude individuelle'} · jw.org, wol.jw.org &amp; {bibleEditionName(language)}
              </p>
            </div>
          </div>
          <button type="button" className="touch-target btn-icon" onClick={onClose} aria-label="Fermer">
            <X size={20} />
          </button>
        </div>

        {(!configured || needsConfig) && (
          <div
            className="card"
            style={{
              backgroundColor: 'var(--color-secondary-container)',
              borderColor: 'color-mix(in srgb, var(--color-secondary) 30%, transparent)',
              color: 'var(--color-on-secondary-container)',
              display: 'flex',
              flexDirection: 'column',
              gap: '10px'
            }}
          >
            <div style={{ display: 'flex', alignItems: 'flex-start', gap: '8px' }}>
              <AlertCircle size={18} style={{ flexShrink: 0, marginTop: '2px' }} />
              <div style={{ fontSize: '0.84rem', lineHeight: 1.45 }}>
                Pour utiliser l’IA dans la version web statique, ajoutez votre clé API Gemini dans les paramètres. Elle reste stockée uniquement dans votre navigateur.
              </div>
            </div>
            <div>
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={() => {
                  onClose();
                  onOpenSettings?.();
                }}
              >
                <Settings size={15} />
                <span>Configurer ma clé Gemini</span>
              </button>
            </div>
          </div>
        )}

        <div className="form-group">
          <label className="form-label">Durée du programme à générer</label>
          <div className="chip-row">
            {SCOPE_LIST.map((opt) => (
              <button
                key={opt.id}
                type="button"
                className={`chip ${scope === opt.id ? 'active' : ''}`}
                disabled={loading}
                onClick={() => setScope(opt.id)}
              >
                <Calendar size={14} />
                <span>{opt.label} ({opt.sessionCount} sem.)</span>
              </button>
            ))}
          </div>
        </div>

        <div className="form-group">
          <label className="form-label" htmlFor="ai-program-needs">
            Besoins spécifiques, thèmes souhaités ou priorités (facultatif)
          </label>
          <textarea
            id="ai-program-needs"
            className="form-textarea"
            rows={3}
            disabled={loading}
            value={specificNeeds}
            onChange={(e) => setSpecificNeeds(e.target.value)}
            placeholder="Ex. : renforcer le courage à l’école, mieux préparer la prédication, approfondir les qualités de Jéhovah, activités pour enfants..."
          />
        </div>

        {progress && loading && (
          <div className="card card-subtle" style={{ padding: '12px 14px' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px', fontSize: '0.84rem', fontWeight: 700, marginBottom: '8px' }}>
              <Loader2 size={16} className="spin-icon" style={{ color: 'var(--color-primary)' }} />
              <span>{progress.label}</span>
            </div>
            <div className="progress-bar-bg">
              <div
                className="progress-bar-fill"
                style={{ width: `${progress.total ? Math.min(100, Math.round((progress.current / progress.total) * 100)) : 0}%` }}
              />
            </div>
          </div>
        )}

        {error && !needsConfig && (
          <div className="card" style={{ borderColor: 'var(--error-accent)', color: 'var(--error-accent)', fontSize: '0.84rem' }}>
            {error}
          </div>
        )}

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px', marginBottom: sessions.length ? '14px' : 0 }}>
          <button
            type="button"
            className="btn btn-primary"
            onClick={handleGenerate}
            disabled={loading || !configured}
          >
            {loading ? <Loader2 size={16} className="spin-icon" /> : <Sparkles size={16} />}
            <span>{loading ? 'Génération en cours…' : `Générer (${PROGRAM_SCOPES[scope].label})`}</span>
          </button>

          {sessions.length > 0 && !loading && (
            <button type="button" className="btn btn-tonal" onClick={handleApply}>
              <Check size={16} />
              <span>Appliquer au programme ({sessions.length} sem.)</span>
            </button>
          )}
        </div>

        {sessions.length > 0 && (
          <div style={{ marginTop: '14px', borderTop: '1px solid var(--border-subtle)', paddingTop: '14px' }}>
            <div style={{ fontSize: '0.88rem', fontWeight: 800, marginBottom: '10px' }}>
              Aperçu des {sessions.length} séance(s) proposée(s)
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: '10px', maxHeight: '340px', overflowY: 'auto', paddingRight: '4px' }}>
              {sessions.map((s, idx) => (
                <div key={`${s.weekOffset}-${idx}`} className="card card-subtle" style={{ marginBottom: 0, padding: '12px' }}>
                  <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', gap: '6px', marginBottom: '4px' }}>
                    <span className="badge badge-primary">Semaine +{s.weekOffset + 1}</span>
                    <span className="badge">{s.category}</span>
                  </div>
                  <div style={{ fontWeight: 800, fontSize: '0.96rem', marginBottom: '2px' }}>{s.theme}</div>
                  {s.references && (
                    <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)', marginBottom: '4px' }}>
                      {s.references}
                    </div>
                  )}
                  {s.materials && (
                    <div style={{ fontSize: '0.8rem', color: 'var(--text-main)', marginBottom: '4px' }}>
                      <strong>Supports :</strong> {s.materials}
                    </div>
                  )}
                  {s.studyPlan && (
                    <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)', marginBottom: '8px', lineHeight: 1.45 }}>
                      {s.studyPlan}
                    </div>
                  )}
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px' }}>
                    <a href={s.primaryUrl} target="_blank" rel="noopener noreferrer" className="btn btn-secondary btn-sm">
                      <ExternalLink size={13} />
                      <span>Ouvrir sur jw.org</span>
                    </a>
                    {(s.extraUrls || []).map((u, ui) => (
                      <a key={ui} href={u} target="_blank" rel="noopener noreferrer" className="btn btn-secondary btn-sm">
                        <ExternalLink size={13} />
                        <span>Ressource {ui + 2}</span>
                      </a>
                    ))}
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
