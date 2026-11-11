import React, { useState } from 'react';
import { Mail, Lock, LogIn, UserPlus, HelpCircle, ShieldCheck } from 'lucide-react';

export function AuthModal({
  isOpen,
  onClose,
  onLogin,
  onRegister,
  onResetPassword,
  onContinueGuest
}) {
  const [mode, setMode] = useState('login'); // 'login' | 'register' | 'forgot'
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  if (!isOpen) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setLoading(true);

    try {
      if (mode === 'login') {
        await onLogin(email.trim(), password);
        onClose();
      } else if (mode === 'register') {
        if (password.length < 6) {
          throw new Error("Le mot de passe doit comporter au moins 6 caractères.");
        }
        if (password !== confirmPassword) {
          throw new Error("Les mots de passe ne correspondent pas.");
        }
        await onRegister(email.trim(), password);
        onClose();
      } else if (mode === 'forgot') {
        await onResetPassword(email.trim());
        setSuccess("Un e-mail de réinitialisation vous a été envoyé si l'adresse existe.");
      }
    } catch (err) {
      setError(err.message || "Une erreur est survenue.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="modal-overlay" role="dialog" aria-modal="true">
      <div className="modal-content" style={{ maxWidth: '440px' }}>
        <div style={{ textAlign: 'center', marginBottom: '20px' }}>
          <div style={{ width: '54px', height: '54px', borderRadius: '50%', backgroundColor: 'var(--color-accent-subtle)', color: 'var(--color-primary)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', marginBottom: '10px' }}>
            <ShieldCheck size={28} />
          </div>
          <h2 style={{ fontSize: '1.35rem', fontWeight: 800 }}>
            {mode === 'login' && 'Connexion'}
            {mode === 'register' && 'Créer un compte'}
            {mode === 'forgot' && 'Mot de passe oublié'}
          </h2>
          <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginTop: '4px' }}>
            Synchronisez votre culte familial avec votre conjoint(e)
          </p>
        </div>

        {error && (
          <div style={{ backgroundColor: '#FEE2E2', color: '#B91C1C', padding: '10px 12px', borderRadius: 'var(--radius-sm)', fontSize: '0.85rem', marginBottom: '14px' }}>
            {error}
          </div>
        )}

        {success && (
          <div style={{ backgroundColor: '#D1FAE5', color: '#047857', padding: '10px 12px', borderRadius: 'var(--radius-sm)', fontSize: '0.85rem', marginBottom: '14px' }}>
            {success}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label" htmlFor="auth-email">Adresse e-mail</label>
            <div style={{ position: 'relative' }}>
              <input
                id="auth-email"
                type="email"
                className="form-input"
                style={{ paddingLeft: '36px' }}
                placeholder="votre.email@exemple.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
              <Mail size={16} style={{ position: 'absolute', left: '12px', top: '14px', color: 'var(--text-muted)' }} />
            </div>
          </div>

          {mode !== 'forgot' && (
            <div className="form-group">
              <label className="form-label" htmlFor="auth-password">Mot de passe</label>
              <div style={{ position: 'relative' }}>
                <input
                  id="auth-password"
                  type="password"
                  className="form-input"
                  style={{ paddingLeft: '36px' }}
                  placeholder="••••••••"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
                <Lock size={16} style={{ position: 'absolute', left: '12px', top: '14px', color: 'var(--text-muted)' }} />
              </div>
            </div>
          )}

          {mode === 'register' && (
            <div className="form-group">
              <label className="form-label" htmlFor="auth-confirm-password">Confirmer le mot de passe</label>
              <div style={{ position: 'relative' }}>
                <input
                  id="auth-confirm-password"
                  type="password"
                  className="form-input"
                  style={{ paddingLeft: '36px' }}
                  placeholder="••••••••"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  required
                />
                <Lock size={16} style={{ position: 'absolute', left: '12px', top: '14px', color: 'var(--text-muted)' }} />
              </div>
            </div>
          )}

          <button
            type="submit"
            className="btn btn-primary"
            style={{ width: '100%', marginTop: '8px' }}
            disabled={loading}
          >
            {loading ? 'Traitement…' : mode === 'login' ? 'Se connecter' : mode === 'register' ? 'Créer mon compte' : 'Envoyer le lien'}
          </button>
        </form>

        <div style={{ marginTop: '16px', display: 'flex', flexDirection: 'column', gap: '8px', textAlign: 'center', fontSize: '0.85rem' }}>
          {mode === 'login' && (
            <>
              <button
                type="button"
                onClick={() => { setMode('register'); setError(''); setSuccess(''); }}
                style={{ color: 'var(--color-primary)', fontWeight: 600 }}
              >
                Pas encore de compte ? S'inscrire
              </button>
              <button
                type="button"
                onClick={() => { setMode('forgot'); setError(''); setSuccess(''); }}
                style={{ color: 'var(--text-muted)' }}
              >
                Mot de passe oublié ?
              </button>
            </>
          )}

          {mode === 'register' && (
            <button
              type="button"
              onClick={() => { setMode('login'); setError(''); setSuccess(''); }}
              style={{ color: 'var(--color-primary)', fontWeight: 600 }}
            >
              Déjà un compte ? Se connecter
            </button>
          )}

          {mode === 'forgot' && (
            <button
              type="button"
              onClick={() => { setMode('login'); setError(''); setSuccess(''); }}
              style={{ color: 'var(--color-primary)', fontWeight: 600 }}
            >
              Retour à la connexion
            </button>
          )}

          <div style={{ margin: '10px 0', borderTop: '1px solid var(--border-subtle)' }} />

          <button
            type="button"
            onClick={onContinueGuest}
            className="btn btn-secondary btn-sm"
            style={{ width: '100%' }}
          >
            Continuer en mode démonstration locale
          </button>
        </div>
      </div>
    </div>
  );
}
