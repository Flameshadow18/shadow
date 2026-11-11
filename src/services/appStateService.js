import {
  initFirebase,
  createDefaultProfileState,
  generateFamilyCode,
  cleanFamilyCodeInput
} from './firebaseService.js';

import {
  createUserWithEmailAndPassword,
  signInWithEmailAndPassword,
  signOut,
  sendPasswordResetEmail,
  onAuthStateChanged
} from 'firebase/auth';

import {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  arrayUnion,
  onSnapshot
} from 'firebase/firestore';

const LOCAL_STORAGE_KEY_PREFIX = 'culte_etude_';

export class AppStateManager {
  constructor() {
    this.fb = initFirebase();
    this.currentUser = { uid: 'local_user', email: 'famille@locale.app' };
    this.familyId = 'FAM-2026-CHRE';
    this.activeProfile = 'family'; // 'family' | 'personal'
    this.syncStatus = 'synced'; // 'synced' | 'saving' | 'offline'

    // Profils
    this.familyProfile = createDefaultProfileState();
    this.personalProfile = createDefaultProfileState();

    this.listeners = new Set();
    this.debounceTimers = {
      family: null,
      personal: null
    };

    this.unsubFamilyDoc = null;
    this.unsubPersonalDoc = null;

    // Détecteur réseau hors-ligne
    if (typeof window !== 'undefined') {
      window.addEventListener('online', () => this.handleNetworkChange(true));
      window.addEventListener('offline', () => this.handleNetworkChange(false));
      if (!navigator.onLine) {
        this.syncStatus = 'offline';
      }
    }

    this.initAuth();
  }

  handleNetworkChange(isOnline) {
    if (!isOnline) {
      this.syncStatus = 'offline';
    } else {
      this.syncStatus = 'synced';
    }
    this.notify();
  }

  subscribe(listener) {
    this.listeners.add(listener);
    return () => this.listeners.delete(listener);
  }

  notify() {
    for (const listener of this.listeners) {
      try {
        listener(this.getState());
      } catch (e) {
        console.error("Erreur listener notification:", e);
      }
    }
  }

  getState() {
    return {
      currentUser: this.currentUser,
      familyId: this.familyId,
      activeProfile: this.activeProfile,
      syncStatus: this.syncStatus,
      familyProfile: this.familyProfile,
      personalProfile: this.personalProfile,
      isFirebaseReady: Boolean(this.fb && this.fb.auth)
    };
  }

  initAuth() {
    // Si Firebase est configuré
    if (this.fb && this.fb.auth) {
      onAuthStateChanged(this.fb.auth, async (user) => {
        if (user) {
          this.currentUser = { uid: user.uid, email: user.email };
          await this.loadUserDataFromFirestore(user.uid);
        } else {
          this.currentUser = null;
          this.familyId = null;
          this.detachFirestoreListeners();
        }
        this.notify();
      });
    } else {
      // Mode local / démo
      const savedUserStr = localStorage.getItem(`${LOCAL_STORAGE_KEY_PREFIX}local_user`);
      if (savedUserStr) {
        try {
          const user = JSON.parse(savedUserStr);
          this.currentUser = user;
          this.familyId = localStorage.getItem(`${LOCAL_STORAGE_KEY_PREFIX}family_id`) || null;
          this.loadLocalProfiles();
        } catch (e) {
          console.error("Erreur chargement session locale:", e);
        }
      }
    }
  }

  loadLocalProfiles() {
    const fStr = localStorage.getItem(`${LOCAL_STORAGE_KEY_PREFIX}family_${this.familyId || 'default'}`);
    if (fStr) {
      try { this.familyProfile = JSON.parse(fStr); } catch (e) {}
    }
    const pStr = localStorage.getItem(`${LOCAL_STORAGE_KEY_PREFIX}personal_${this.currentUser?.uid || 'default'}`);
    if (pStr) {
      try { this.personalProfile = JSON.parse(pStr); } catch (e) {}
    }
    this.syncStatus = 'synced';
    this.notify();
  }

  async loadUserDataFromFirestore(uid) {
    if (!this.fb || !this.fb.db) return;

    try {
      const userDocRef = doc(this.fb.db, 'users', uid);
      const userSnap = await getDoc(userDocRef);

      if (userSnap.exists()) {
        const data = userSnap.data();
        this.familyId = data.familyId || null;
      } else {
        this.familyId = null;
      }

      // Écoute du profil privé
      const privateDocRef = doc(this.fb.db, 'users', uid, 'private', 'study');
      this.unsubPersonalDoc = onSnapshot(privateDocRef, (snap) => {
        if (snap.exists()) {
          const data = snap.data();
          if (data && data.json) {
            try {
              this.personalProfile = JSON.parse(data.json);
              this.notify();
            } catch (e) {
              console.error("Erreur parse JSON profil privé:", e);
            }
          }
        } else {
          // Premier document privé : créer par défaut
          this.savePersonalProfile(this.personalProfile, true);
        }
      }, (err) => {
        console.warn("Erreur snapshot profil privé:", err);
      });

      // Écoute du profil commun de la famille si familyId existe
      if (this.familyId) {
        this.attachFamilyListener(this.familyId);
      }

      this.notify();
    } catch (e) {
      console.error("Erreur chargement Firestore utilisateur:", e);
      // Repli vers stockage local
      this.loadLocalProfiles();
    }
  }

  attachFamilyListener(familyId) {
    if (this.unsubFamilyDoc) {
      this.unsubFamilyDoc();
      this.unsubFamilyDoc = null;
    }
    if (!this.fb || !this.fb.db || !familyId) return;

    const famDocRef = doc(this.fb.db, 'families', familyId);
    this.unsubFamilyDoc = onSnapshot(famDocRef, (snap) => {
      if (snap.exists()) {
        const data = snap.data();
        if (data && data.json) {
          try {
            this.familyProfile = JSON.parse(data.json);
            this.notify();
          } catch (e) {
            console.error("Erreur parse JSON profil commun:", e);
          }
        }
      }
    }, (err) => {
      console.warn("Erreur snapshot profil commun:", err);
    });
  }

  detachFirestoreListeners() {
    if (this.unsubFamilyDoc) {
      this.unsubFamilyDoc();
      this.unsubFamilyDoc = null;
    }
    if (this.unsubPersonalDoc) {
      this.unsubPersonalDoc();
      this.unsubPersonalDoc = null;
    }
  }

  // --- ACTIONS D'AUTHENTIFICATION ---

  async registerUser(email, password) {
    if (this.fb && this.fb.auth) {
      const cred = await createUserWithEmailAndPassword(this.fb.auth, email, password);
      this.currentUser = { uid: cred.user.uid, email: cred.user.email };
      // Document utilisateur vide
      await setDoc(doc(this.fb.db, 'users', cred.user.uid), { familyId: null });
      this.familyId = null;
      this.notify();
      return cred.user;
    } else {
      // Local demo auth
      const uid = 'user_' + Date.now().toString(36);
      const user = { uid, email };
      this.currentUser = user;
      localStorage.setItem(`${LOCAL_STORAGE_KEY_PREFIX}local_user`, JSON.stringify(user));
      this.notify();
      return user;
    }
  }

  async loginUser(email, password) {
    if (this.fb && this.fb.auth) {
      const cred = await signInWithEmailAndPassword(this.fb.auth, email, password);
      this.currentUser = { uid: cred.user.uid, email: cred.user.email };
      await this.loadUserDataFromFirestore(cred.user.uid);
      return cred.user;
    } else {
      // Local demo login
      const uid = 'user_' + email.replace(/[^a-zA-Z0-9]/g, '_');
      const user = { uid, email };
      this.currentUser = user;
      localStorage.setItem(`${LOCAL_STORAGE_KEY_PREFIX}local_user`, JSON.stringify(user));
      this.familyId = localStorage.getItem(`${LOCAL_STORAGE_KEY_PREFIX}family_id`) || null;
      this.loadLocalProfiles();
      return user;
    }
  }

  async resetPassword(email) {
    if (this.fb && this.fb.auth) {
      await sendPasswordResetEmail(this.fb.auth, email);
    } else {
      // Local confirmation
      return true;
    }
  }

  async logoutUser() {
    if (this.fb && this.fb.auth) {
      await signOut(this.fb.auth);
    }
    this.currentUser = null;
    this.familyId = null;
    localStorage.removeItem(`${LOCAL_STORAGE_KEY_PREFIX}local_user`);
    this.detachFirestoreListeners();
    this.notify();
  }

  // --- GESTION DU CODE DE FAMILLE ---

  async createFamilyProfile() {
    const code = generateFamilyCode();
    this.familyId = code;
    this.familyProfile = createDefaultProfileState();

    if (this.fb && this.fb.db && this.currentUser) {
      const uid = this.currentUser.uid;
      // 1. Créer le document famille
      const famRef = doc(this.fb.db, 'families', code);
      await setDoc(famRef, {
        members: [uid],
        json: JSON.stringify(this.familyProfile)
      });
      // 2. Associer la famille à l'utilisateur
      await updateDoc(doc(this.fb.db, 'users', uid), {
        familyId: code
      });
      this.attachFamilyListener(code);
    } else {
      localStorage.setItem(`${LOCAL_STORAGE_KEY_PREFIX}family_id`, code);
      localStorage.setItem(`${LOCAL_STORAGE_KEY_PREFIX}family_${code}`, JSON.stringify(this.familyProfile));
    }

    this.notify();
    return code;
  }

  async joinFamilyProfile(inputCode) {
    const code = cleanFamilyCodeInput(inputCode);
    if (!code || code.length !== 12) {
      throw new Error("Le code de famille doit comporter exactement 12 caractères alphanumériques.");
    }

    if (this.fb && this.fb.db && this.currentUser) {
      const uid = this.currentUser.uid;
      const famRef = doc(this.fb.db, 'families', code);
      const famSnap = await getDoc(famRef);

      if (!famSnap.exists()) {
        throw new Error("Aucun profil de famille trouvé avec ce code. Vérifiez la saisie.");
      }

      // Rejoindre le document conformément aux règles Firestore
      await updateDoc(famRef, {
        members: arrayUnion(uid)
      });
      await updateDoc(doc(this.fb.db, 'users', uid), {
        familyId: code
      });

      this.familyId = code;
      const data = famSnap.data();
      if (data && data.json) {
        this.familyProfile = JSON.parse(data.json);
      }
      this.attachFamilyListener(code);
    } else {
      this.familyId = code;
      localStorage.setItem(`${LOCAL_STORAGE_KEY_PREFIX}family_id`, code);
      this.loadLocalProfiles();
    }

    this.notify();
    return code;
  }

  // --- SÉLECTION DE PROFIL ---

  setActiveProfile(profile) {
    if (profile === 'family' || profile === 'personal') {
      this.activeProfile = profile;
      this.notify();
    }
  }

  // --- SAUVEGARDE & PERSISTANCE AVEC ANTI-REBOND (500ms) ---

  saveFamilyProfile(newProfileState, immediate = false) {
    this.familyProfile = { ...newProfileState };
    this.syncStatus = 'saving';
    this.notify();

    // Cache local immédiat
    if (this.familyId) {
      localStorage.setItem(`${LOCAL_STORAGE_KEY_PREFIX}family_${this.familyId}`, JSON.stringify(this.familyProfile));
    }

    if (this.debounceTimers.family) {
      clearTimeout(this.debounceTimers.family);
    }

    const doSave = async () => {
      if (this.fb && this.fb.db && this.familyId) {
        try {
          const famRef = doc(this.fb.db, 'families', this.familyId);
          await updateDoc(famRef, {
            json: JSON.stringify(this.familyProfile)
          });
          this.syncStatus = 'synced';
        } catch (e) {
          console.warn("Erreur sauvegarde Firestore famille (gardé en cache):", e);
          this.syncStatus = navigator.onLine ? 'synced' : 'offline';
        }
      } else {
        this.syncStatus = 'synced';
      }
      this.notify();
    };

    if (immediate) {
      doSave();
    } else {
      this.debounceTimers.family = setTimeout(doSave, 500);
    }
  }

  savePersonalProfile(newProfileState, immediate = false) {
    this.personalProfile = { ...newProfileState };
    this.syncStatus = 'saving';
    this.notify();

    // Cache local immédiat
    const uid = this.currentUser?.uid || 'default';
    localStorage.setItem(`${LOCAL_STORAGE_KEY_PREFIX}personal_${uid}`, JSON.stringify(this.personalProfile));

    if (this.debounceTimers.personal) {
      clearTimeout(this.debounceTimers.personal);
    }

    const doSave = async () => {
      if (this.fb && this.fb.db && this.currentUser) {
        try {
          const privateDocRef = doc(this.fb.db, 'users', this.currentUser.uid, 'private', 'study');
          await setDoc(privateDocRef, {
            json: JSON.stringify(this.personalProfile)
          });
          this.syncStatus = 'synced';
        } catch (e) {
          console.warn("Erreur sauvegarde Firestore privé (gardé en cache):", e);
          this.syncStatus = navigator.onLine ? 'synced' : 'offline';
        }
      } else {
        this.syncStatus = 'synced';
      }
      this.notify();
    };

    if (immediate) {
      doSave();
    } else {
      this.debounceTimers.personal = setTimeout(doSave, 500);
    }
  }

  getCurrentProfile() {
    return this.activeProfile === 'family' ? this.familyProfile : this.personalProfile;
  }

  updateCurrentProfile(updater) {
    if (this.activeProfile === 'family') {
      const next = updater(this.familyProfile);
      this.saveFamilyProfile(next);
    } else {
      const next = updater(this.personalProfile);
      this.savePersonalProfile(next);
    }
  }

  // --- ACTIONS DU PROGRAMME ---

  toggleSessionDone(sessionId) {
    this.updateCurrentProfile((prof) => {
      const done = { ...(prof.done || {}) };
      done[sessionId] = !done[sessionId];
      return { ...prof, done };
    });
  }

  updateSessionNotes(sessionId, text) {
    this.updateCurrentProfile((prof) => {
      const notes = { ...(prof.notes || {}) };
      notes[sessionId] = text;
      return { ...prof, notes };
    });
  }

  updateSessionResource(sessionId, text) {
    this.updateCurrentProfile((prof) => {
      const res = { ...(prof.res || {}) };
      res[sessionId] = text;
      return { ...prof, res };
    });
  }

  setSessionOverride(sessionId, theme, references) {
    this.updateCurrentProfile((prof) => {
      const ov = { ...(prof.ov || {}) };
      ov[sessionId] = { t: theme, r: references };
      return { ...prof, ov };
    });
  }

  resetSessionOverride(sessionId) {
    this.updateCurrentProfile((prof) => {
      const ov = { ...(prof.ov || {}) };
      delete ov[sessionId];
      return { ...prof, ov };
    });
  }

  // --- GESTION DES THÈMES (« Mes thèmes ») ---

  addBankTheme(title, references) {
    this.updateCurrentProfile((prof) => {
      const bank = [...(prof.bank || [])];
      bank.unshift({ t: title, r: references });
      return { ...prof, bank };
    });
  }

  updateBankTheme(index, title, references) {
    this.updateCurrentProfile((prof) => {
      const bank = [...(prof.bank || [])];
      if (bank[index]) {
        bank[index] = { t: title, r: references };
      }
      return { ...prof, bank };
    });
  }

  deleteBankTheme(index) {
    this.updateCurrentProfile((prof) => {
      const bank = [...(prof.bank || [])];
      bank.splice(index, 1);
      return { ...prof, bank };
    });
  }

  resetBankThemesToDefault() {
    this.updateCurrentProfile((prof) => {
      return { ...prof, bank: [...INITIAL_BANK_THEMES] };
    });
  }

  /**
   * Action : « Vers mon étude personnelle »
   * Copie le thème affiché en tête de la liste « Mes thèmes » du profil privé
   * sans doublon (comparaison insensible à la casse sur le titre).
   * Renvoie true si ajouté, false si doublon déjà présent.
   */
  copyThemeToPersonalStudy(title, references) {
    const cleanTitle = (title || '').trim();
    if (!cleanTitle) return false;

    const privateBank = [...(this.personalProfile.bank || [])];
    const alreadyExists = privateBank.some(
      item => item.t.trim().toLowerCase() === cleanTitle.toLowerCase()
    );

    if (alreadyExists) {
      return false; // Doublon détecté
    }

    privateBank.unshift({ t: cleanTitle, r: references || '' });
    this.savePersonalProfile({
      ...this.personalProfile,
      bank: privateBank
    }, true);

    return true;
  }

  // --- PLAN DE LECTURE DE LA BIBLE ---

  toggleBibleReading(k) {
    this.updateCurrentProfile((prof) => {
      const b = { ...(prof.b || {}) };
      let r = b.r || '0'.repeat(364);
      if (r.length < 364) {
        r = r.padEnd(364, '0');
      }
      const currentBit = r.charAt(k);
      const newBit = currentBit === '1' ? '0' : '1';
      const newR = r.substring(0, k) + newBit + r.substring(k + 1);
      return {
        ...prof,
        b: { ...b, r: newR }
      };
    });
  }

  updateBibleSettings({ order, durationDays, startDate, ranks }) {
    this.updateCurrentProfile((prof) => {
      const b = { ...(prof.b || {}) };
      if (order !== undefined) b.o = order;
      if (durationDays !== undefined) b.d = durationDays;
      if (startDate !== undefined) b.s = startDate;
      if (ranks !== undefined) b.rank = ranks;
      return { ...prof, b };
    });
  }
}

export const appState = new AppStateManager();
