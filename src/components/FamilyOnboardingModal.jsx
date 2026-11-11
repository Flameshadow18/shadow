import React, { useState } from 'react';
import { Users, KeyRound, ArrowRight, PlusCircle, Check } from 'lucide-react';

export function FamilyOnboardingModal({
  isOpen,
  onClose,
  onCreate,
  onJoin
}) {
  const [tab, setTab] = useState('choice'); // 'choice' | 'join'
  const [joinCode, setJoinCode] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  if (!isOpen) return null;

  const handleCreate = async () => {
    setLoading(true);
    setError('');
    try {
      await onCreate();
      onClose();
    } catch (e) {
      setError(e.message || "Erreur lors de la création du code.");
    } finally {
      setLoading(false);
    }
  };

  const handleJoinSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    try {
      await onJoin(joinCode.trim());
      onClose();
    } catch (e) {
      setError(e.message || "Code invalide ou introuvable.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="modal-overlay" role="dialog" aria-modal="true">
      <div className="modal-content" style={{ maxWidth: '460px' }}>
        <div style={{ textAlign: 'center', marginBottom: '20px' }}>
          <div style={{ width: '56px', height: '56px', borderRadius: '50%', backgroundColor: 'var(--color-accent-subtle)', color: 'var(--color-primary)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', marginBottom: '10px' }}>
            <Users size={28} />
          </div>
          <h2 style={{ fontSize: '1.35rem', fontWeight: 800 }}>Profil Culte Familial</h2>
          <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginTop: '4px' }}>
            Pour synchroniser votre programme en couple, choisissez une option :
          </p>
        </div>

        {error && (
          <div style={{ backgroundColor: '#FEE2E2', color: '#B91C1C', padding: '10px 12px', borderRadius: 'var(--radius-sm)', fontSize: '0.85rem', marginBottom: '14px' }}>
            {error}
          </div>
        )}

        {tab === 'choice' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
            {/* Option 1 : Créer */}
            <button
              type="button"
              onClick={handleCreate}
              disabled={loading}
              className="card"
              style={{
                display: 'flex',
                alignItems: 'center',
                gap: '14px',
                padding: '16px',
                textAlign: 'left',
                border: '2px solid var(--border-subtle)',
                marginBottom: 0,
                cursor: 'pointer'
              }}
            >
              <div style={{ width: '42px', height: '42px', borderRadius: 'var(--radius-sm)', backgroundColor: 'var(--color-primary)', color: '#FFFFFF', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
                <PlusCircle size={22} />
              </div>
              <div>
                <div style={{ fontWeight: 700, fontSize: '1rem', color: 'var(--text-main)' }}>
                  Créer le profil commun
                </div>
                <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)', marginTop: '2px' }}>
                  Génère un code de famille de 12 caractères à partager avec votre conjoint(e).
                </div>
              </div>
            </button>

            {/* Option 2 : Rejoindre */}
            <button
              type="button"
              onClick={() => { setTab('join'); setError(''); }}
              className="card"
              style={{
                display: 'flex',
                alignItems: 'center',
                gap: '14px',
                padding: '16px',
                textAlign: 'left',
                border: '2px solid var(--border-subtle)',
                marginBottom: 0,
                cursor: 'pointer'
              }}
            >
              <div style={{ width: '42px', height: '42px', borderRadius: 'var(--radius-sm)', backgroundColor: 'var(--bg-card-subtle)', color: 'var(--color-primary)', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
                <KeyRound size={22} />
              </div>
              <div>
                <div style={{ fontWeight: 700, fontSize: '1rem', color: 'var(--text-main)' }}>
                  Rejoindre avec un code
                </div>
                <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)', marginTop: '2px' }}>
                  Votre conjoint a déjà créé le profil et vous a transmis son code.
                </div>
              </div>
            </button>
          </div>
        )}

        {tab === 'join' && (
          <form onSubmit={handleJoinSubmit}>
            <div className="form-group">
              <label className="form-label" htmlFor="onboard-join-code">
                Code de famille de votre conjoint(e) (12 caractères)
              </label>
              <input
                id="onboard-join-code"
                type="text"
                className="form-input"
                style={{ fontSize: '1.1rem', letterSpacing: '1px', textTransform: 'uppercase', textAlign: 'center' }}
                placeholder="Ex : CE-9F2A-8K4M"
                value={joinCode}
                onChange={(e) => setJoinCode(e.target.value)}
                required
              />
            </div>

            <div style={{ display: 'flex', gap: '10px', marginTop: '16px' }}>
              <button
                type="submit"
                disabled={loading}
                className="btn btn-primary"
                style={{ flex: 1 }}
              >
                {loading ? 'Connexion…' : 'Valider et rejoindre'}
              </button>
              <button
                type="button"
                onClick={() => setTab('choice')}
                className="btn btn-secondary"
              >
                Retour
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
