import React from 'react';
import {
  BookOpen,
  Users,
  Lock,
  Sparkles,
  Sun,
  Moon,
  ArrowRight,
  LogIn,
  Globe
} from 'lucide-react';

const COPY = {
  fr: {
    title: 'Culte et Étude',
    subtitle: 'Programme de culte familial, étude individuelle, lecture biblique et rapport de service.',
    f1t: 'Culte familial adapté & partagé',
    f1d: 'Composez votre foyer (célibataire, couple, enfants par âge) et synchronisez votre programme sur 1 semaine, 1, 3, 6 mois ou 1 an.',
    f2t: 'Étude personnelle & Service 100 % privés',
    f2d: 'Vos notes individuelles et vos heures (Prédication, CLH, LDC, Formation, Autres) restent strictement personnelles.',
    f3t: 'Histoires bibliques & accessibilité',
    f3d: 'Basées sur jw.org, wol.jw.org et La Bible. Traduction du monde nouveau (édition d’étude), avec mode dyslexie (syllabes bleu/rouge) et accès LSF.',
    ctaPrimary: 'Commencer maintenant',
    ctaSignIn: 'Se connecter / Synchroniser',
    light: 'Mode clair',
    dark: 'Mode sombre'
  },
  en: {
    title: 'Worship & Study',
    subtitle: 'Family worship schedule, personal study, Bible reading plan, and ministry report.',
    f1t: 'Tailored & shared Family Worship',
    f1d: 'Configure your household (single, couple, children by age) and plan for 1 week, 1, 3, 6 months, or 1 year.',
    f2t: '100% private Personal Study & Ministry',
    f2d: 'Your personal notes and service hours (Ministry, HLC, LDC, Training, Other) remain strictly private.',
    f3t: 'Bible Stories & Accessibility',
    f3d: 'Grounded in jw.org, wol.jw.org, and the New World Translation (Study Edition), with dyslexia mode (blue/red syllables) and sign language links.',
    ctaPrimary: 'Get started',
    ctaSignIn: 'Sign in / Sync',
    light: 'Light mode',
    dark: 'Dark mode'
  },
  es: {
    title: 'Adoración y Estudio',
    subtitle: 'Programa de adoración en familia, estudio personal, lectura bíblica e informe de servicio.',
    f1t: 'Adoración en familia adaptada',
    f1d: 'Configura tu hogar (soltero, pareja, hijos por edad) y planifica 1 semana, 1, 3, 6 meses o 1 año.',
    f2t: 'Estudio personal y Servicio privados',
    f2d: 'Tus notas personales y horas (Predicación, CEH, LDC, Capacitación, Otros) siguen siendo privadas.',
    f3t: 'Historias bíblicas y accesibilidad',
    f3d: 'Basadas en jw.org, wol.jw.org y La Biblia. Traducción del Nuevo Mundo (edición de estudio), con modo dislexia y vídeos en señas.',
    ctaPrimary: 'Empezar ahora',
    ctaSignIn: 'Iniciar sesión / Sincronizar',
    light: 'Modo claro',
    dark: 'Modo oscuro'
  }
};

export function WelcomeScreen({
  language = 'fr',
  onChangeLanguage,
  isDark,
  onToggleTheme,
  onEnterApp,
  onOpenSignIn
}) {
  const t = COPY[language] || COPY.fr;

  return (
    <div className="welcome-screen">
      <div className="welcome-topbar">
        <button
          type="button"
          className="icon-chip-btn"
          onClick={() => {
            const order = ['fr', 'en', 'es'];
            const next = order[(order.indexOf(language) + 1) % order.length];
            onChangeLanguage(next);
          }}
          aria-label="Changer la langue"
        >
          <Globe size={15} style={{ color: 'var(--color-primary)' }} />
          <span>{language.toUpperCase()}</span>
        </button>

        <button
          type="button"
          className="icon-chip-btn"
          onClick={onToggleTheme}
          aria-label={isDark ? t.light : t.dark}
        >
          {isDark ? (
            <Sun size={16} style={{ color: 'var(--color-primary)' }} />
          ) : (
            <Moon size={16} style={{ color: 'var(--color-primary)' }} />
          )}
          <span>{isDark ? t.light : t.dark}</span>
        </button>
      </div>

      <main className="welcome-content">
        <div>
          <div className="welcome-logo">
            <BookOpen size={38} />
          </div>

          <h1 className="welcome-title">{t.title}</h1>
          <p className="welcome-subtitle">{t.subtitle}</p>

          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '12px', marginTop: '28px' }}>
            <button
              type="button"
              className="btn btn-primary"
              onClick={onEnterApp}
              style={{ padding: '12px 24px', fontSize: '0.98rem' }}
            >
              <span>{t.ctaPrimary}</span>
              <ArrowRight size={18} />
            </button>

            <button
              type="button"
              className="btn btn-secondary"
              onClick={onOpenSignIn}
              style={{ padding: '12px 20px' }}
            >
              <LogIn size={17} />
              <span>{t.ctaSignIn}</span>
            </button>
          </div>

          <div style={{ marginTop: '18px' }}>
            <span className="badge badge-amber">
              jw.org · wol.jw.org · Traduction du monde nouveau (édition d’étude)
            </span>
          </div>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
          <div className="welcome-feature-card">
            <div
              className="welcome-feature-icon"
              style={{
                backgroundColor: 'var(--color-primary-container)',
                color: 'var(--color-on-primary-container)'
              }}
            >
              <Users size={22} />
            </div>
            <div>
              <div style={{ fontWeight: 800, fontSize: '0.98rem', color: 'var(--text-main)' }}>
                {t.f1t}
              </div>
              <div style={{ fontSize: '0.86rem', color: 'var(--text-muted)', marginTop: '3px' }}>
                {t.f1d}
              </div>
            </div>
          </div>

          <div className="welcome-feature-card">
            <div
              className="welcome-feature-icon"
              style={{
                backgroundColor: 'var(--color-secondary-container)',
                color: 'var(--color-on-secondary-container)'
              }}
            >
              <Lock size={22} />
            </div>
            <div>
              <div style={{ fontWeight: 800, fontSize: '0.98rem', color: 'var(--text-main)' }}>
                {t.f2t}
              </div>
              <div style={{ fontSize: '0.86rem', color: 'var(--text-muted)', marginTop: '3px' }}>
                {t.f2d}
              </div>
            </div>
          </div>

          <div className="welcome-feature-card">
            <div
              className="welcome-feature-icon"
              style={{
                backgroundColor: 'var(--color-tertiary-container)',
                color: 'var(--color-on-tertiary-container)'
              }}
            >
              <Sparkles size={22} />
            </div>
            <div>
              <div style={{ fontWeight: 800, fontSize: '0.98rem', color: 'var(--text-main)' }}>
                {t.f3t}
              </div>
              <div style={{ fontSize: '0.86rem', color: 'var(--text-muted)', marginTop: '3px' }}>
                {t.f3d}
              </div>
            </div>
          </div>
        </div>
      </main>
    </div>
  );
}
