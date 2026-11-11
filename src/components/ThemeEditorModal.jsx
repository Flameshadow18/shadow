import React, { useState, useEffect } from 'react';
import { X, Check, RotateCcw, Sparkles } from 'lucide-react';

export function ThemeEditorModal({
  isOpen,
  onClose,
  session,
  bankThemes = [],
  currentOverride,
  onSave,
  onResetOriginal
}) {
  const [theme, setTheme] = useState('');
  const [references, setReferences] = useState('');

  useEffect(() => {
    if (session) {
      if (currentOverride) {
        setTheme(currentOverride.t || '');
        setReferences(currentOverride.r || '');
      } else {
        setTheme(session.theme || '');
        setReferences(session.references || '');
      }
    }
  }, [session, currentOverride, isOpen]);

  if (!isOpen || !session) return null;

  const handleSelectFromBank = (e) => {
    const selectedIdx = e.target.value;
    if (selectedIdx === '') return;
    const item = bankThemes[parseInt(selectedIdx, 10)];
    if (item) {
      setTheme(item.t);
      setReferences(item.r || '');
    }
  };

  const handleSave = (e) => {
    e.preventDefault();
    if (!theme.trim()) return;
    onSave(theme.trim(), references.trim());
    onClose();
  };

  const handleReset = () => {
    onResetOriginal();
    onClose();
  };

  return (
    <div className="modal-overlay" onClick={onClose} role="dialog" aria-modal="true">
      <div className="modal-content" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '16px' }}>
          <div>
            <h3 style={{ fontSize: '1.15rem', fontWeight: 700 }}>Changer le thème</h3>
            <p style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
              Semaine {session.week} — Objectif : {session.objective}
            </p>
          </div>
          <button
            type="button"
            className="touch-target btn-icon"
            onClick={onClose}
            aria-label="Fermer"
          >
            <X size={20} />
          </button>
        </div>

        <form onSubmit={handleSave}>
          {/* Liste déroulante alimentée par Mes Thèmes */}
          <div className="form-group">
            <label className="form-label" htmlFor="bank-selector">
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                <Sparkles size={14} style={{ color: 'var(--color-accent)' }} />
                <span>Choisir une idée de thème…</span>
              </span>
            </label>
            <select
              id="bank-selector"
              className="form-select"
              defaultValue=""
              onChange={handleSelectFromBank}
            >
              <option value="">-- Sélectionner depuis « Mes thèmes » ({bankThemes.length} idées) --</option>
              {bankThemes.map((item, idx) => (
                <option key={idx} value={idx}>
                  {item.t} {item.r ? `(${item.r})` : ''}
                </option>
              ))}
            </select>
          </div>

          {/* Champ Mon thème */}
          <div className="form-group">
            <label className="form-label" htmlFor="custom-theme-input">
              Mon thème <span style={{ color: '#EF4444' }}>*</span>
            </label>
            <input
              id="custom-theme-input"
              type="text"
              className="form-input"
              value={theme}
              onChange={(e) => setTheme(e.target.value)}
              placeholder="Ex : Jéhovah est notre refuge"
              required
            />
          </div>

          {/* Champ Matières */}
          <div className="form-group">
            <label className="form-label" htmlFor="custom-references-input">
              Matières : textes, publications, chapitres, liens…
            </label>
            <textarea
              id="custom-references-input"
              className="form-textarea"
              value={references}
              onChange={(e) => setReferences(e.target.value)}
              placeholder="Ex : Ps 46:1 ; Tour de Garde fév. 2024 art. 2"
              rows={3}
            />
          </div>

          {/* Boutons d'action */}
          <div style={{ display: 'flex', gap: '10px', marginTop: '20px' }}>
            <button
              type="submit"
              className="btn btn-primary"
              style={{ flex: 1 }}
            >
              <Check size={18} />
              <span>Enregistrer</span>
            </button>

            {currentOverride && (
              <button
                type="button"
                onClick={handleReset}
                className="btn btn-secondary"
                title="Rétablir le thème et les matières d'origine du programme"
              >
                <RotateCcw size={16} />
                <span>Rétablir l'original</span>
              </button>
            )}
          </div>
        </form>
      </div>
    </div>
  );
}
