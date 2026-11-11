import React from 'react';
import { X, Shield } from 'lucide-react';

export function PrivacyPolicyModal({ isOpen, onClose }) {
  if (!isOpen) return null;

  return (
    <div className="modal-overlay" onClick={onClose} role="dialog" aria-modal="true">
      <div className="modal-content" onClick={(e) => e.stopPropagation()} style={{ maxWidth: '520px' }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '14px' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
            <Shield size={20} style={{ color: 'var(--color-primary)' }} />
            <h3 style={{ fontSize: '1.15rem', fontWeight: 800 }}>Politique de confidentialité</h3>
          </div>
          <button type="button" className="touch-target btn-icon" onClick={onClose} aria-label="Fermer">
            <X size={20} />
          </button>
        </div>

        <div style={{ fontSize: '0.875rem', lineHeight: 1.6, color: 'var(--text-main)', display: 'flex', flexDirection: 'column', gap: '12px' }}>
          <p>
            <strong>Application :</strong> Culte & Étude (Culte familial & Étude personnelle).
          </p>
          <p>
            Cette politique décrit la manière dont vos informations sont traitées dans le cadre de l'utilisation de l'application.
          </p>

          <div>
            <strong>1. Données collectées :</strong>
            <ul style={{ paddingLeft: '20px', marginTop: '4px' }}>
              <li><strong>Adresse e-mail :</strong> utilisée exclusivement pour l'authentification et la réinitialisation de mot de passe (Firebase Authentication).</li>
              <li><strong>Contenu saisi :</strong> vos notes personnelles et de couple, les références d'articles choisis, vos personnalisations de thèmes et la progression de lecture de la Bible.</li>
            </ul>
          </div>

          <div>
            <strong>2. Finalité et stockage :</strong>
            <p style={{ marginTop: '4px' }}>
              Vos données sont stockées de manière sécurisée sur <strong>Google Cloud Firestore</strong> avec un cache hors ligne local sur votre appareil. Aucune donnée n'est vendue, cédée ni utilisée à des fins publicitaires.
            </p>
          </div>

          <div>
            <strong>3. Confidentialité entre conjoints :</strong>
            <p style={{ marginTop: '4px' }}>
              Le profil « Culte familial (commun) » est partagé exclusivement avec les membres disposant de votre code de famille à 12 caractères. Le profil « Étude personnelle (privé) » reste strictement privé et inaccessible à tout autre utilisateur.
            </p>
          </div>

          <div>
            <strong>4. Suppression des données :</strong>
            <p style={{ marginTop: '4px' }}>
              Conformément aux règlements applicables, vous pouvez demander la suppression complète de votre compte et de toutes les données associées en vous déconnectant ou en formulant une demande via l'adresse de support du développeur.
            </p>
          </div>

          <div style={{ marginTop: '8px' }}>
            <button type="button" onClick={onClose} className="btn btn-primary" style={{ width: '100%' }}>
              J'ai compris
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
