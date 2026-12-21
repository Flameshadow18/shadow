# Culte et Étude — Guide Complet de Déploiement et Publication Google Play

Application mobile-first en français conçue pour organiser le **culte familial** (profil commun partagé en couple via un code de 12 caractères) et l'**étude personnelle** (profil privé), assortie d'un **programme dynamique annuel** et du **plan de lecture de la Bible en 364 groupes**.

---

## Sommaire
1. [Fonctionnalités Principales](#1-fonctionnalités-principales)
2. [Structure du Projet](#2-structure-du-projet)
3. [Configuration Firebase (Auth & Firestore)](#3-configuration-firebase)
4. [Installation Locale et Tests](#4-installation-locale-et-tests)
5. [Construction et Synchronisation Capacitor](#5-construction-et-synchronisation-capacitor)
6. [Compilation Android & Génération de l'AAB](#6-compilation-android--génération-de-laab)
7. [Guide de Publication sur le Google Play Store](#7-guide-de-publication-sur-le-google-play-store)
8. [Déclaration de Sécurité des Données (Google Play)](#8-déclaration-de-sécurité-des-données)
9. [Politique de Concurrence et Synchronisation](#9-politique-de-concurrence-et-synchronisation)

---

## 1. Fonctionnalités Principales

- **Deux Profils Dédiés :**
  - **Culte familial (commun) :** partagé en temps réel entre conjoints grâce à un code de famille de 12 caractères.
  - **Étude personnelle (privé) :** totalement indépendant et invisible du conjoint.
- **Programme Annuel Dynamique :**
  - Commence en novembre 2026 et s'étend automatiquement jusqu'à décembre de l'année civile suivante.
  - 4 séances par mois avec objectifs spirituels, dates précises du lundi, liens de recherche directe sur `jw.org`, champs pour articles et notes.
  - Rentrée de septembre : Séance S4 dédiée automatiquement aux préparatifs en cas de catastrophe (sac de survie, directives anticipées).
  - Personnalisation illimitée de chaque séance avec rétablissement de l'original.
  - Bouton « Vers mon étude personnelle » pour exporter un thème du culte familial vers son étude privée sans doublon.
- **Banque « Mes thèmes » :** 14 idées officielles initiales, ajout/modification/suppression libre.
- **Plan de Lecture de la Bible (364 groupes) :**
  - Basé sur la brochure *« Lecture de la Bible — Programme »*.
  - 4 ordres : Brochure, Livres de la Bible (Genèse → Révélation), Chronologique (événements), et Par thème (classement 1 à 10 des 10 sections).
  - 5 durées : 6 mois, 1 an, 18 mois, 2 ans, 3 ans.
  - Repères colorés : ♦ Rouge (aperçu historique des manières d'agir de Dieu avec Israël), ● Bleu (développement de l'assemblée chrétienne).
  - Intégration de la « Lecture biblique de la semaine » dans chaque séance du programme.
- **Fonctionnement Hors-Ligne & Cache Persistant :** L'application fonctionne sans connexion réseau et synchronise dès la reconnexion.

---

## 2. Structure du Projet

```text
├── index.html                   # Point d'entrée Web mobile-first
├── package.json                 # Scripts npm et dépendances (React, Vite, Firebase, Capacitor)
├── vite.config.js               # Configuration du bundler Vite
├── capacitor.config.json        # Configuration Capacitor (appId: com.aistudio.culteetude.jwapp)
├── firestore.rules              # Règles de sécurité Firestore sécurisées
├── PRIVACY_POLICY.md            # Modèle de politique de confidentialité
├── src/
│   ├── main.jsx                 # Montage React
│   ├── App.jsx                  # Composant racine (navigation 4 onglets, gestion profils)
│   ├── index.css                # Thèmes clair/sombre automatiques, styles tactiles >= 44px
│   ├── firebase-config.js       # Configuration Firebase Web cliente
│   ├── components/              # Composants React (Header, Program, Themes, Bible, Settings...)
│   ├── data/                    # Données (programmes 14 mois, 364 groupes bibliques, thèmes initiaux)
│   ├── services/                # Services d'état, Firebase et stockage persistant
│   └── utils/                   # Moteur de dates et calculs annuels
├── test/
│   └── acceptance.test.js       # Suite de tests d'acceptation (8 critères de spécification)
└── app/                         # Projet Android natif (Gradle, Kotlin, WebView sécurisée, icônes adaptatives)
```

---

## 3. Configuration Firebase

1. Rendez-vous sur la [Console Firebase](https://console.firebase.google.com/).
2. Créez un nouveau projet (ex : `culte-etude-famille`).
3. **Activer l'Authentification :**
   - Allez dans **Authentication** > **Sign-in method**.
   - Activez le fournisseur **E-mail / Mot de passe**.
4. **Créer la base Cloud Firestore :**
   - Allez dans **Firestore Database** > **Créer une base de données**.
   - Choisissez le mode **Production**.
   - Déployez les règles contenues dans `firestore.rules` :
     ```rules
     rules_version = '2';
     service cloud.firestore {
       match /databases/{database}/documents {
         match /users/{uid} {
           allow read, write: if request.auth != null && request.auth.uid == uid;
           match /private/{docId} {
             allow read, write: if request.auth != null && request.auth.uid == uid;
           }
         }
         match /families/{fid} {
           allow read: if request.auth != null && request.auth.uid in resource.data.members;
           allow create: if request.auth != null && request.resource.data.members == [request.auth.uid];
           allow update: if request.auth != null && (
             request.auth.uid in resource.data.members
             || (request.resource.data.members.hasAll(resource.data.members)
                 && request.resource.data.members.size() == resource.data.members.size() + 1
                 && request.auth.uid in request.resource.data.members
                 && request.resource.data.diff(resource.data).affectedKeys().hasOnly(['members'])));
           allow delete: if false;
         }
       }
     }
     ```
5. **Enregistrer l'application Web :**
   - Dans les paramètres du projet, ajoutez une application Web.
   - Copiez les identifiants dans `src/firebase-config.js` :
     ```javascript
     export const firebaseConfig = {
       apiKey: "VOTRE_API_KEY",
       authDomain: "VOTRE_PROJECT.firebaseapp.com",
       projectId: "VOTRE_PROJECT_ID",
       storageBucket: "VOTRE_PROJECT.appspot.com",
       messagingSenderId: "VOTRE_SENDER_ID",
       appId: "VOTRE_APP_ID"
     };
     ```

---

## 4. Installation Locale et Tests

Installez les dépendances :
```bash
npm install
```

Lancez le serveur de développement local :
```bash
npm run dev
```

Exécutez la suite complète de tests d'acceptation :
```bash
npm test
```

Tous les critères d'acceptation (unicités des 364 groupes dans les 4 ordres, calculs des durées 6 mois / 1 an / 2 ans, rotation de septembre pour les catastrophes, synchronisation de janvier 2028 vers 2027, etc.) sont validés automatiquement.

---

## 5. Construction et Synchronisation Capacitor

Construisez le bundle de production Web et synchronisez avec Android :
```bash
npm run build
npm run sync:android
```

Si vous souhaitez utiliser la CLI Capacitor nativement :
```bash
npx cap add android
npx cap sync android
```

Pour générer automatiquement les icônes et écrans de démarrage adaptatifs via `@capacitor/assets` :
```bash
npx @capacitor/assets generate --android
```

---

## 6. Compilation Android & Génération de l'AAB

Ouvrez le projet dans **Android Studio** ou utilisez la ligne de commande :
```bash
gradle :app:bundleRelease
```

Le fichier signé `.aab` (Android App Bundle) prêt pour le Google Play Store sera généré dans :
`app/build/outputs/bundle/release/app-release.aab`.

---

## 7. Guide de Publication sur le Google Play Store

1. **Créer un compte développeur Google Play :**
   - Rendez-vous sur la [Google Play Console](https://play.google.com/console).
   - Réglez les frais d'inscription uniques (25 $).
2. **Créer l'application :**
   - Nom de l'application : `Culte et Étude` (≤ 30 caractères).
   - Langue par défaut : Français (`fr-FR`).
   - Type : Application, Gratuite.
3. **Tester l'application (Nouveaux comptes personnels) :**
   - *Règle Google Play en vigueur* : Si vous possédez un compte personnel créé après le 13 novembre 2023, Google exige de mener un **test fermé** avec au minimum **20 testeurs** inscrits pendant au moins **14 jours consécutifs** avant de pouvoir demander l'accès à la production.
4. **Fiche du magasin :**
   - **Titre :** Culte et Étude
   - **Description courte :** Organisation du culte familial, de l'étude personnelle et lecture de la Bible.
   - **Description complète :** Mettez en avant le profil partagé de couple, la progression synchronisée, la banque d'idées de thèmes et les 364 lectures bibliques.
   - **Captures d'écran :** Au minimum 4 captures d'écran mobiles au format 16:9 ou 9:16.
   - **Icône haute résolution :** 512 x 512 px PNG 32 bits.
   - **Bannière graphique :** 1024 x 500 px JPG ou PNG.
5. **Questionnaire de classification du contenu :**
   - Catégorie : Référence / Style de vie / Éducation.
   - Réponses au questionnaire : Absence de violence, de langage grossier ou de contenu réservé aux adultes. Note obtenue : PEGI 3 / Tout public.

---

## 8. Déclaration de Sécurité des Données

Dans la section **Sécurité des données** de la Google Play Console :
- **Données collectées :**
  - *Identifiants personnels* : Adresse e-mail (utilisée pour la création de compte, l'authentification et la réinitialisation de mot de passe).
  - *Données de l'application* : Notes textuelles saisies par l'utilisateur, intitulés des thèmes choisis et état d'avancement des lectures.
- **Partage avec des tiers :** Non (aucune donnée n'est cédée, vendue ni partagée avec des tiers).
- **Chiffrement des données en transit :** Oui (HTTPS/TLS géré par Google Cloud Firebase).
- **Suppression des données :** Oui, les utilisateurs peuvent demander la suppression de leur compte et de toutes les données associées.
- **URL de la politique de confidentialité :** Fournissez l'URL pointant vers le contenu de `PRIVACY_POLICY.md` (hébergé sur GitHub Pages ou Firebase Hosting).

---

## 9. Politique de Concurrence et Synchronisation

- **Écritures différées (Anti-rebond ~500 ms) :** Pour préserver la batterie et optimiser les quotas réseau, chaque modification (saisie de note, case cochée, changement de thème) est mise à jour immédiatement en local puis enregistrée sur Firestore après 500 ms d'inactivité.
- **Abonnement temps réel :** Le conjoint connecté avec le même code de famille reçoit instantanément les mises à jour dès qu'elles sont enregistrées.
- **Règle de concurrence :** En cas de modifications simultanées sur le même champ par les deux conjoints au même instant, **la dernière sauvegarde l'emporte** (*Last-Write-Wins*).

---

## 10. Publication sur le Microsoft Store (Windows 10 / 11)

Microsoft ayant arrêté la prise en charge directe des APK Android (Sous-système Windows pour Android), la distribution officielle sur le **Microsoft Store** s'effectue via une **PWA empaquetée en `.msixbundle`** (avec PWABuilder).

Le projet inclut désormais tout le nécessaire :
- `public/manifest.webmanifest` (manifeste PWA compatible Microsoft Edge & Windows)
- `public/sw.js` (Service Worker hors-ligne enregistré automatiquement au démarrage)
- `public/icons/` et `microsoft-store/Assets/` (icônes 44×44, 50×50, 150×150, 192×192, 512×512, maskable, tuile large 310×150 et écran de démarrage 620×300)
- `microsoft-store/AppxManifest.xml` et `microsoft-store/pwabuilder-config.json` (modèles MSIX prêts pour Partner Center)

### Étapes de publication Microsoft Store :
1. **Déployer la version Web en HTTPS** (ex. Firebase Hosting, Vercel ou Netlify) :
   ```bash
   npm install
   npm run build
   ```
   *(Renseignez les variables `VITE_FIREBASE_*` de votre projet Web Firebase avant le build.)*
2. **Générer le package `.msixbundle` avec PWABuilder** :
   - Ouvrez [https://www.pwabuilder.com](https://www.pwabuilder.com), saisissez l'URL HTTPS de votre application déployée, puis cliquez sur **Package for Stores → Windows**.
   - Dans la fenêtre Windows, renseignez le **Package ID**, le **Publisher ID** et le **Publisher Display Name** fournis par votre compte **Microsoft Partner Center** (`Espace développeur` → `Identité du produit`).
   - Téléchargez l'archive contenant le fichier `.msixbundle`.
3. **Soumettre dans Microsoft Partner Center** :
   - Connectez-vous sur [partner.microsoft.com](https://partner.microsoft.com), créez l'application `Culte et Étude`, importez le `.msixbundle`, joignez l'URL de la politique de confidentialité (`PRIVACY_POLICY.md`) et les captures d'écran Windows (1366×768 minimum), puis envoyez pour certification.
