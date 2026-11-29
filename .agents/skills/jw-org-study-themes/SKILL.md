---
name: "jw-org-study-themes"
description: >-
  Recherche des thèmes de culte en famille et d'étude individuelle exclusivement sur jw.org
  (chaque requête inclut site:jw.org et seules les pages du domaine jw.org sont ouvertes).
  Déclenchement automatique dès que l'utilisateur mentionne le culte en famille, le culte familial,
  l'étude personnelle, l'étude individuelle, des thèmes à étudier, des idées de soirée familiale ou
  des sujets bibliques à approfondir, même sans jamais écrire « jw.org ».
---

# Recherche de thèmes d'étude sur jw.org

Ce skill aide à trouver et structurer des thèmes d'étude biblique pour le **culte en famille** et l'**étude individuelle** en s'appuyant **exclusivement** sur des pages officielles trouvées sur `jw.org`.

## 1. Déclenchement automatique (Triggers)

Appliquer ce skill automatiquement dès que la demande évoque, même sans citer `jw.org` :
- le **culte en famille** ou **culte familial** (en couple, avec jeunes enfants, préados ou adolescents) ;
- l'**étude personnelle** ou **étude individuelle** ;
- des **thèmes à étudier**, **sujets d'étude biblique**, **idées d'étude**, **pistes de méditation** ou **préparation spirituelle**.

### Détection du mode de réponse
- Si l'utilisateur demande uniquement le **culte en famille** (ou parle d'enfants, ados, couple, soirée familiale) -> fournir la section **Culte en famille (3 à 5 thèmes)**.
- Si l'utilisateur demande uniquement l'**étude individuelle / personnelle** -> fournir la section **Étude individuelle (3 à 5 thèmes)**.
- Si la demande porte sur des **thèmes à étudier** en général ou mentionne les deux -> fournir **les deux sections** (3 à 5 thèmes chacune).

---

## 2. Règle stricte de périmètre : `jw.org` uniquement

1. **Opérateur obligatoire** : chaque requête envoyée à l'outil de recherche web **DOIT** contenir `site:jw.org` (ex. `site:jw.org/fr ...` ou `site:jw.org ...`).
2. **Ouverture limitée au domaine** : n'ouvrir et n'analyser **que** des URL dont le nom de domaine appartient strictement à `jw.org` (par exemple `https://www.jw.org/...`). Ne jamais ouvrir ni consulter d'autres sites, blogs, forums, encyclopédies ou commentaires externes.
3. **Interdiction de repli externe** : si aucune page pertinente ne ressort sur `jw.org` après 2 à 3 reformulations de requêtes `site:jw.org`, **ne jamais chercher ailleurs** et **ne jamais combler de mémoire**. Indiquer clairement :
   - les requêtes `site:jw.org` exécutées ;
   - qu'aucun résultat exploitable n'a été trouvé sur `jw.org` pour ce sujet ;
   - 2 à 3 mots-clés alternatifs à tester sur `jw.org`.

---

## 3. Rubriques à explorer sur jw.org

Lors des recherches, varier et prioriser les rubriques officielles suivantes (voir `references/jw-org-search-patterns.md` pour les modèles de requêtes prêts à l'emploi) :

1. **Pour la famille** (*La Bible et vous > Couples et familles* : vie de couple, communication, culte familial, gestion du temps et des écrans).
2. **Pages Enfants** (*La Bible et vous > Enfants* : *Deviens l'ami de Jéhovah*, fiches d'activités, leçons bibliques illustrées, chansons).
3. **Pages Adolescents** (*La Bible et vous > Adolescents* : pression des camarades, choix scolaires, réseaux sociaux, foi personnelle).
4. **Enseignements bibliques** (*La Bible et vous > Questions bibliques*, leçons et principes bibliques fondamentaux).
5. **La Tour de Garde** (articles d'étude et édition grand public).
6. **Réveillez-vous !** (sujets pratiques, société, santé émotionnelle, création).
7. **Cahier Vie et ministère** (sections *Joyaux de la Parole de Dieu* et *Vie chrétienne*).
8. **Vidéos** (*Bibliothèque > Vidéos* : animations, tableaux blancs animés, portraits bibliques, interviews et mises en scène).

---

## 4. Protocole de recherche et fiabilité des contenus

1. **Lancer des requêtes ciblées avec `site:jw.org`** : combiner le sujet demandé par l'utilisateur (ou les rubriques ci-dessus si la demande est ouverte) avec l'opérateur `site:jw.org`.
2. **Vérifier chaque résultat** :
   - Confirmer que l'URL finale résolue appartient bien au domaine `jw.org`.
   - Ouvrir ou inspecter le contenu de la page pour vérifier le titre réel, le public visé et les versets bibliques effectivement cités sur la page.
3. **Paraphrase obligatoire** :
   - Résumer les idées avec ses propres mots en français clair et naturel.
   - Ne jamais recopier de longs extraits textuels ni reproduire mot pour mot les paragraphes des articles.
4. **Zéro invention (Anti-hallucination)** :
   - **Liens** : inclure uniquement les URL exactes retournées et vérifiées dans la session de recherche. Ne jamais reconstituer une URL de mémoire.
   - **Titres** : utiliser le titre exact constaté sur la page trouvée (ou une description factuelle fidèle si le titre est tronqué, sans inventer de numéro de revue).
   - **Références et versets** : ne citer un numéro de *Tour de Garde*, *Réveillez-vous !*, *Cahier Vie et ministère* ou un texte biblique **que s'il apparaît réellement** sur la page `jw.org` consultée. Si aucun verset n'a pu être vérifié sur la page, le signaler explicitement plutôt que d'en deviner.

---

## 5. Format de sortie attendu

### A. Pour le culte en famille (3 à 5 thèmes)

Présenter **3 à 5 thèmes** distincts et variés (en puisant idéalement dans différentes rubriques : *Pour la famille*, *Enfants*, *Adolescents*, *Vidéos*, *Cahier Vie et ministère*...). Pour **chaque** thème, inclure obligatoirement :

```markdown
### [N]. [Titre exact issu de la page jw.org]
- **Lien jw.org :** [URL vérifiée sur jw.org]
- **Rubrique / Source :** [ex. Pour la famille / Enfants / Adolescents / Vidéos / La Tour de Garde]
- **Synthèse :** [Paraphrase courte de l'idée principale]
- **Idée d'activité :** [Activité concrète et participative adaptée à la famille]
- **Durée estimée :** [ex. 25 à 35 min]
- **Tranche d'âge :** [ex. Enfants 6–10 ans / Adolescents 12–17 ans / Couple & toute la famille]
```

### B. Pour l'étude individuelle (3 à 5 thèmes)

Présenter **3 à 5 thèmes** approfondis (en s'appuyant par exemple sur *Enseignements bibliques*, *La Tour de Garde*, *Réveillez-vous !*, *Cahier Vie et ministère*, *Vidéos*). Pour **chaque** thème, inclure obligatoirement :

```markdown
### [N]. [Titre exact issu de la page jw.org]
- **Lien jw.org :** [URL vérifiée sur jw.org]
- **Objectif :** [Ce que cette étude permet de comprendre, fortifier ou mettre en pratique]
- **Sources et textes bibliques :** [Titre vérifié de la page/publication jw.org + passages bibliques réellement cités sur la page]
- **Synthèse :** [Résumé paraphrasé des points clés]
- **Questions de réflexion :**
  1. [Question personnelle d'application]
  2. [Question personnelle d'examen]
- **Pistes de recherche :** [1 à 3 requêtes `site:jw.org` ou rubriques précises sur jw.org pour prolonger l'étude]
```

---

## 6. Vérification finale avant de répondre

Avant d'envoyer la réponse, contrôler chaque point :
- [ ] Chaque requête de recherche utilisée contenait-elle `site:jw.org` ?
- [ ] Toutes les pages ouvertes et tous les liens affichés appartiennent-ils uniquement au domaine `jw.org` ?
- [ ] Tous les liens ont-ils été réellement trouvés et vérifiés dans cette session ?
- [ ] Aucun titre, numéro de publication ni verset biblique n'a-t-il été inventé ?
- [ ] Le texte est-il entièrement paraphrasé (aucun copier-coller massif) ?
- [ ] Le nombre de thèmes est-il bien compris entre **3 et 5** par volet demandé, avec tous les champs requis ?
- [ ] Si rien n'a été trouvé sur `jw.org`, l'absence de résultats est-elle annoncée honnêtement sans aucun recours à un autre site ?
