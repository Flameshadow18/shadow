import { initializeApp, getApps } from 'firebase/app';
import {
  getAuth,
  createUserWithEmailAndPassword,
  signInWithEmailAndPassword,
  signOut,
  sendPasswordResetEmail,
  onAuthStateChanged
} from 'firebase/auth';
import {
  getFirestore,
  initializeFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
  doc,
  getDoc,
  setDoc,
  updateDoc,
  arrayUnion,
  onSnapshot
} from 'firebase/firestore';

import { firebaseConfig, isFirebaseConfigured } from '../firebase-config.js';
import {
  createDefaultProfileState,
  generateFamilyCode,
  formatFamilyCodeDisplay,
  cleanFamilyCodeInput
} from '../utils/codeUtils.js';

export {
  createDefaultProfileState,
  generateFamilyCode,
  formatFamilyCodeDisplay,
  cleanFamilyCodeInput
};

let app = null;
let auth = null;
let db = null;

// Initialisation de Firebase si les identifiants sont fournis
export function initFirebase() {
  if (!isFirebaseConfigured()) {
    console.info("Firebase n'est pas encore configuré. Mode local/hors ligne actif.");
    return null;
  }

  if (!getApps().length) {
    try {
      app = initializeApp(firebaseConfig);
      auth = getAuth(app);
      // Activation du cache persistant hors ligne pour Firestore
      try {
        db = initializeFirestore(app, {
          localCache: persistentLocalCache({
            tabManager: persistentMultipleTabManager()
          })
        });
      } catch (cacheErr) {
        console.warn("Utilisation de getFirestore standard:", cacheErr);
        db = getFirestore(app);
      }
    } catch (e) {
      console.error("Erreur d'initialisation Firebase:", e);
      return null;
    }
  } else {
    app = getApps()[0];
    auth = getAuth(app);
    db = getFirestore(app);
  }

  return { app, auth, db };
}

