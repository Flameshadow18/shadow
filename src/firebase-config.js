/**
 * Configuration Firebase pour le Culte Familial et l'Étude Personnelle.
 * 
 * Remplissez ces valeurs avec les identifiants de votre projet Firebase Console
 * (Paramètres du projet > Général > Vos applications > Application Web).
 * Ces identifiants Web ne sont pas des secrets de serveur et peuvent être inclus dans l'application cliente.
 */

const getEnvVar = (name) => {
  if (typeof import.meta !== 'undefined' && import.meta.env && import.meta.env[name]) {
    return import.meta.env[name];
  }
  if (typeof process !== 'undefined' && process.env && process.env[name]) {
    return process.env[name];
  }
  return '';
};

export const firebaseConfig = {
  apiKey: getEnvVar("VITE_FIREBASE_API_KEY") || "",
  authDomain: getEnvVar("VITE_FIREBASE_AUTH_DOMAIN") || "",
  projectId: getEnvVar("VITE_FIREBASE_PROJECT_ID") || "",
  storageBucket: getEnvVar("VITE_FIREBASE_STORAGE_BUCKET") || "",
  messagingSenderId: getEnvVar("VITE_FIREBASE_MESSAGING_SENDER_ID") || "",
  appId: getEnvVar("VITE_FIREBASE_APP_ID") || ""
};

/**
 * Vérifie si la configuration Firebase a été renseignée.
 */
export function isFirebaseConfigured() {
  return Boolean(
    firebaseConfig.apiKey &&
    firebaseConfig.projectId &&
    firebaseConfig.appId
  );
}
