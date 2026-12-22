import React, { useState } from 'react';
import {
  X,
  Sparkles,
  Loader2,
  Clock,
  Users,
  BookmarkPlus,
  Check,
  AlertCircle,
  Settings,
  RefreshCw
} from 'lucide-react';
import {
  AiNotConfiguredError,
  bibleEditionName,
  formatActivitiesForNotes,
  isAiConfigured,
  suggestFunActivities
} from '../services/aiService.js';

const AUDIENCES = ['Auto', '2-4 ans', '5-7 ans', '8-11 ans', 'Ados', 'Famille', 'Adultes'];

export function AiActivitiesModal({
  isOpen,
  onClose,
  theme,
  references = '',
  contextNotes = '',
  isFamily = true,
  childrenAges = [],
  language = 'fr',
  onSaveToNotes,
  onOpenSettings
}) {
  const [audience, setAudience] = useState(childrenAges?.length ? 'Auto' : isFamily ? 'Famille' : 'Adultes');
  const [extraPreference, setExtraPreference] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [needsConfig, setNeedsConfig] = useState(false);
  const [activities, setActivities] = useState([]);
  const [savedToast, setSavedToast] = useState(false);

  if (!isOpen) return null;

  const configured = isAiConfigured();

  const handleGenerate = async () => {
    setError(null);
    setNeedsConfig(false);
    setLoading(true);
    setSavedToast(false);

    try {
      const result = await suggestFunActivities({
        theme,
        references,
        contextNotes,
        audience,
        childrenAges,
        isFamily,
        extraPreference,
        language
      });
      setActivities(result);
    } catch (err) {
      if (err instanceof AiNotConfiguredError) {
        setNeedsConfig(true);
      }
      setError(err?.message || 'Impossible de générer les activités.');
    } finally {
      setLoading(false);
    }
  };

  const handleSave = () => {
    if (activities.length === 0 || !onSaveToNotes) return;
    onSaveToNotes(formatActivitiesForNotes(theme, activities));
    setSavedToast(true);
    setTimeout(() => setSavedToast(false), 2500);
  };

  return (
    <div className="modal-overlay" onClick={onClose} role="dialog" aria-modal="true" aria-label="Activités pratiques ludiques IA">
      <div className="modal-content" onClick={(e) => e.stopPropagation()} style={{ maxWidth: '640px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '14px' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
            <div className="brand-icon" style={{ width: '38px', height: '38px' }}>
              <Sparkles size={19} />
            </div>
            <div>
              <h3 style={{ fontSize: '1.12rem', fontWeight: 900 }}>
                Apprendre en s’amusant (IA)
              </h3>
              <p style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                {theme} · {bibleEditionName(language)}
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
                Configurez votre clé API Gemini dans les paramètres pour proposer des activités adaptées. Elle reste uniquement sur votre navigateur.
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
          <label className="form-label">Public cible</label>
          <div className="chip-row">
            {AUDIENCES.map((aud) => (
              <button
                key={aud}
                type="button"
                className={`chip ${audience === aud ? 'active' : ''}`}
                disabled={loading}
                onClick={() => setAudience(aud)}
              >
                {aud}
              </button>
            ))}
          </div>
        </div>

        <div className="form-group">
          <label className="form-label" htmlFor="ai-act-pref">
            Préférence (facultatif)
          </label>
          <input
            id="ai-act-pref"
            type="text"
            className="form-input"
            disabled={loading}
            value={extraPreference}
            onChange={(e) => setExtraPreference(e.target.value)}
            placeholder="Ex. : jeu sans matériel, dessin, mise en scène rapide..."
          />
        </div>

        {error && !needsConfig && (
          <div className="card" style={{ borderColor: 'var(--error-accent)', color: 'var(--error-accent)', fontSize: '0.84rem' }}>
            {error}
          </div>
        )}

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px', marginBottom: activities.length ? '14px' : 0 }}>
          <button
            type="button"
            className="btn btn-primary"
            onClick={handleGenerate}
            disabled={loading || !configured}
          >
            {loading ? (
              <Loader2 size={16} className="spin-icon" />
            ) : activities.length > 0 ? (
              <RefreshCw size={15} />
            ) : (
              <Sparkles size={16} />
            )}
            <span>
              {loading ? 'Création des idées…' : activities.length > 0 ? 'Autres idées' : 'Proposer 4 activités'}
            </span>
          </button>

          {activities.length > 0 && onSaveToNotes && (
            <button type="button" className="btn btn-tonal" onClick={handleSave}>
              {savedToast ? <Check size={16} /> : <BookmarkPlus size={16} />}
              <span>{savedToast ? 'Ajouté aux notes !' : 'Ajouter aux notes'}</span>
            </button>
          )}
        </div>

        {activities.length > 0 && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '10px', marginTop: '12px', maxHeight: '360px', overflowY: 'auto', paddingRight: '4px' }}>
            {activities.map((act, idx) => (
              <div key={idx} className="card card-subtle" style={{ marginBottom: 0, padding: '13px' }}>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px', marginBottom: '6px' }}>
                  <span className="badge badge-primary">{act.type}</span>
                  <span className="badge">
                    <Clock size={12} /> {act.durationMinutes} min
                  </span>
                  <span className="badge badge-amber">
                    <Users size={12} /> {act.ageGroup}
                  </span>
                </div>
                <div style={{ fontWeight: 800, fontSize: '0.96rem', marginBottom: '4px' }}>
                  {act.title}
                </div>
                {act.materials && (
                  <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)', marginBottom: '6px' }}>
                    <strong>Matériel :</strong> {act.materials}
                  </div>
                )}
                {act.steps?.length > 0 && (
                  <ol style={{ paddingLeft: '18px', fontSize: '0.83rem', lineHeight: 1.5, marginBottom: '8px' }}>
                    {act.steps.map((step, si) => (
                      <li key={si}>{step}</li>
                    ))}
                  </ol>
                )}
                {act.spiritualTakeaway && (
                  <div style={{ fontSize: '0.8rem', fontWeight: 700, color: 'var(--color-primary)' }}>
                    À retenir : {act.spiritualTakeaway}
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
