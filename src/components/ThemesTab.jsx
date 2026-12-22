import React, { useState } from 'react';
import {
  Plus,
  Trash2,
  Edit2,
  Check,
  RotateCcw,
  ArrowRight,
  AlertTriangle,
  X,
  Sparkles,
  Gamepad2
} from 'lucide-react';
import { AiActivitiesModal } from './AiActivitiesModal.jsx';

export function ThemesTab({
  embedded = false,
  activeProfile,
  themes = [],
  onAddTheme,
  onUpdateTheme,
  onDeleteTheme,
  onResetThemes,
  onCopyToPersonal,
  language = 'fr',
  childrenAges = [],
  onOpenSettings
}) {
  const [isAdding, setIsAdding] = useState(false);
  const [newTitle, setNewTitle] = useState('');
  const [newRefs, setNewRefs] = useState('');

  const [editingIndex, setEditingIndex] = useState(null);
  const [editTitle, setEditTitle] = useState('');
  const [editRefs, setEditRefs] = useState('');

  const [showResetConfirm, setShowResetConfirm] = useState(false);
  const [copiedMap, setCopiedMap] = useState({});
  const [activityTheme, setActivityTheme] = useState(null);

  const handleAddSubmit = (e) => {
    e.preventDefault();
    if (!newTitle.trim()) return;
    onAddTheme(newTitle.trim(), newRefs.trim());
    setNewTitle('');
    setNewRefs('');
    setIsAdding(false);
  };

  const startEdit = (index, item) => {
    setEditingIndex(index);
    setEditTitle(item.t);
    setEditRefs(item.r || '');
  };

  const handleSaveEdit = (index) => {
    if (!editTitle.trim()) return;
    onUpdateTheme(index, editTitle.trim(), editRefs.trim());
    setEditingIndex(null);
  };

  const handleCopy = (index, item) => {
    const success = onCopyToPersonal(item.t, item.r);
    setCopiedMap((prev) => ({
      ...prev,
      [index]: success ? 'added' : 'already'
    }));
    setTimeout(() => {
      setCopiedMap((prev) => {
        const next = { ...prev };
        delete next[index];
        return next;
      });
    }, 2500);
  };

  return (
    <div className={embedded ? '' : 'page-content'}>
      {/* En-tête de section */}
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '16px' }}>
        <div>
          <h2 style={{ fontSize: '1.25rem', fontWeight: 800 }}>
            Mes thèmes ({themes.length})
          </h2>
          <p style={{ fontSize: '0.825rem', color: 'var(--text-muted)' }}>
            {activeProfile === 'family'
              ? 'Idées partagées pour le culte familial'
              : 'Idées privées pour votre étude personnelle'}
          </p>
        </div>

        <button
          type="button"
          onClick={() => setIsAdding((p) => !p)}
          className="btn btn-primary btn-sm"
        >
          <Plus size={16} />
          <span>Ajouter</span>
        </button>
      </div>

      {/* Formulaire d'ajout rapide */}
      {isAdding && (
        <div className="card" style={{ border: '2px dashed var(--color-primary)', marginBottom: '16px' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px' }}>
            <span style={{ fontWeight: 700, fontSize: '0.95rem', display: 'flex', alignItems: 'center', gap: '6px' }}>
              <Sparkles size={16} style={{ color: 'var(--color-accent)' }} />
              <span>Nouveau thème</span>
            </span>
            <button
              type="button"
              className="touch-target btn-icon"
              onClick={() => setIsAdding(false)}
              aria-label="Annuler l'ajout"
            >
              <X size={18} />
            </button>
          </div>

          <form onSubmit={handleAddSubmit}>
            <div className="form-group">
              <label className="form-label">Titre du thème *</label>
              <input
                type="text"
                className="form-input"
                placeholder="Ex : Jéhovah console les affligés"
                value={newTitle}
                onChange={(e) => setNewTitle(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label">Matières (textes bibliques, articles, publications…)</label>
              <textarea
                className="form-textarea"
                placeholder="Ex : 2 Co 1:3, 4 ; Ps 34:18"
                value={newRefs}
                onChange={(e) => setNewRefs(e.target.value)}
                rows={2}
              />
            </div>

            <div style={{ display: 'flex', gap: '10px' }}>
              <button type="submit" className="btn btn-primary" style={{ flex: 1 }}>
                <Check size={16} />
                <span>Enregistrer le thème</span>
              </button>
              <button
                type="button"
                onClick={() => setIsAdding(false)}
                className="btn btn-secondary"
              >
                Annuler
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Liste des thèmes */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
        {themes.map((item, idx) => {
          const isEditing = editingIndex === idx;
          const copyStatus = copiedMap[idx];

          if (isEditing) {
            return (
              <div key={idx} className="card" style={{ border: '1px solid var(--border-focus)' }}>
                <div className="form-group">
                  <label className="form-label">Titre</label>
                  <input
                    type="text"
                    className="form-input"
                    value={editTitle}
                    onChange={(e) => setEditTitle(e.target.value)}
                    required
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Matières</label>
                  <textarea
                    className="form-textarea"
                    value={editRefs}
                    onChange={(e) => setEditRefs(e.target.value)}
                    rows={2}
                  />
                </div>
                <div style={{ display: 'flex', gap: '8px' }}>
                  <button
                    type="button"
                    onClick={() => handleSaveEdit(idx)}
                    className="btn btn-primary btn-sm"
                  >
                    <Check size={14} />
                    <span>Valider</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => setEditingIndex(null)}
                    className="btn btn-secondary btn-sm"
                  >
                    Annuler
                  </button>
                </div>
              </div>
            );
          }

          return (
            <div
              key={idx}
              className="card"
              style={{
                display: 'flex',
                flexDirection: 'column',
                gap: '8px',
                padding: '14px',
                marginBottom: 0
              }}
            >
              <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: '8px' }}>
                <div style={{ flex: 1 }}>
                  <div style={{ fontWeight: 700, fontSize: '0.975rem', color: 'var(--text-main)' }}>
                    {item.t}
                  </div>
                  {item.r && (
                    <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginTop: '2px' }}>
                      {item.r}
                    </div>
                  )}
                </div>

                <div style={{ display: 'flex', alignItems: 'center', gap: '4px' }}>
                  <button
                    type="button"
                    onClick={() => startEdit(idx, item)}
                    className="touch-target btn-icon"
                    title="Modifier ce thème"
                    aria-label={`Modifier ${item.t}`}
                  >
                    <Edit2 size={16} style={{ color: 'var(--text-muted)' }} />
                  </button>
                  <button
                    type="button"
                    onClick={() => onDeleteTheme(idx)}
                    className="touch-target btn-icon"
                    title="Supprimer ce thème"
                    aria-label={`Supprimer ${item.t}`}
                  >
                    <Trash2 size={16} style={{ color: '#EF4444' }} />
                  </button>
                </div>
              </div>

              <div style={{ borderTop: '1px solid var(--border-subtle)', paddingTop: '8px', display: 'flex', flexWrap: 'wrap', gap: '8px', justifyContent: 'space-between', alignItems: 'center' }}>
                <button
                  type="button"
                  onClick={() => setActivityTheme(item)}
                  className="btn btn-tonal btn-sm"
                  style={{ fontSize: '0.775rem' }}
                >
                  <Gamepad2 size={14} />
                  <span>Activités ludiques (IA)</span>
                </button>

                {activeProfile === 'family' && (
                  <button
                    type="button"
                    onClick={() => handleCopy(idx, item)}
                    className="btn btn-secondary btn-sm"
                    style={{ fontSize: '0.775rem' }}
                  >
                    <ArrowRight size={14} />
                    <span>
                      {copyStatus === 'added' ? 'Ajouté ✓' : copyStatus === 'already' ? 'Déjà présent dans mon étude' : 'Vers mon étude personnelle'}
                    </span>
                  </button>
                )}
              </div>
            </div>
          );
        })}
      </div>

      {/* Bouton Rétablir la liste d'origine */}
      <div style={{ marginTop: '24px', textAlign: 'center' }}>
        <button
          type="button"
          onClick={() => setShowResetConfirm(true)}
          className="btn btn-secondary btn-sm"
          style={{ color: 'var(--text-muted)' }}
        >
          <RotateCcw size={14} />
          <span>Rétablir la liste d'origine (14 idées)</span>
        </button>
      </div>

      {/* Modale de confirmation personnalisée dans l'interface (pas de confirm natif) */}
      {showResetConfirm && (
        <div className="modal-overlay" onClick={() => setShowResetConfirm(false)} role="dialog" aria-modal="true">
          <div className="modal-content" onClick={(e) => e.stopPropagation()} style={{ maxWidth: '420px' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '14px', color: '#D97706' }}>
              <AlertTriangle size={24} />
              <h3 style={{ fontSize: '1.1rem', fontWeight: 700 }}>Rétablir les thèmes d'origine ?</h3>
            </div>
            <p style={{ fontSize: '0.875rem', color: 'var(--text-muted)', marginBottom: '18px', lineHeight: 1.5 }}>
              Cette action remplacera votre liste actuelle de thèmes par les 14 idées initiales de la brochure. Vos thèmes personnalisés non enregistrés dans les séances seront écrasés.
            </p>
            <div style={{ display: 'flex', gap: '10px' }}>
              <button
                type="button"
                onClick={() => {
                  onResetThemes();
                  setShowResetConfirm(false);
                }}
                className="btn btn-primary"
                style={{ flex: 1, backgroundColor: '#EF4444' }}
              >
                Oui, rétablir
              </button>
              <button
                type="button"
                onClick={() => setShowResetConfirm(false)}
                className="btn btn-secondary"
                style={{ flex: 1 }}
              >
                Annuler
              </button>
            </div>
          </div>
        </div>
      )}

      {activityTheme && (
        <AiActivitiesModal
          isOpen={Boolean(activityTheme)}
          onClose={() => setActivityTheme(null)}
          theme={activityTheme.t}
          references={activityTheme.r || ''}
          isFamily={activeProfile === 'family'}
          childrenAges={childrenAges}
          language={language}
          onOpenSettings={onOpenSettings}
          onSaveToNotes={(text) => {
            onUpdateTheme(
              themes.indexOf(activityTheme),
              activityTheme.t,
              [activityTheme.r, text].filter(Boolean).join('\n\n')
            );
          }}
        />
      )}
    </div>
  );
}
