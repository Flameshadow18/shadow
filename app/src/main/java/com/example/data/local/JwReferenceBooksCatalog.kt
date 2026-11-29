package com.example.data.local

import android.net.Uri

/**
 * Thèmes d'étude approfondis issus des 6 ressources jw.org et wol.jw.org :
 * - La prophétie d'Isaïe, lumière pour tous les humains I & II
 * - Prêtons attention à la prophétie de Daniel !
 * - L'humanité à la recherche de Dieu
 * - Étude perspicace des Écritures (WOL)
 * - Index des publications des Témoins de Jéhovah (WOL)
 */
object JwReferenceBooksCatalog {

    const val URL_ISAIAH_I =
        "https://www.jw.org/fr/biblioth%C3%A8que/livres/La-proph%C3%A9tie-dIsa%C3%AFe-lumi%C3%A8re-pour-tous-les-humains-I/"
    const val URL_ISAIAH_II =
        "https://www.jw.org/fr/biblioth%C3%A8que/livres/La-proph%C3%A9tie-dIsa%C3%AFe-lumi%C3%A8re-pour-tous-les-humains-II/"
    const val URL_DANIEL =
        "https://www.jw.org/fr/biblioth%C3%A8que/livres/Pr%C3%AAtons-attention-%C3%A0-la-proph%C3%A9tie-de-Daniel/"
    const val URL_MANKIND_SEARCH =
        "https://www.jw.org/fr/biblioth%C3%A8que/livres/Lhumanit%C3%A9-%C3%A0-la-recherche-de-Dieu/"
    const val URL_INSIGHT =
        "https://wol.jw.org/fr/wol/library/r30/lp-f/toutes-les-publications/%C3%A9tude-perspicace"
    const val URL_INDEX =
        "https://wol.jw.org/fr/wol/library/r30/lp-f/toutes-les-publications/index"

    fun wolSearchUrl(query: String): String =
        "https://wol.jw.org/fr/wol/s/r30/lp-f?q=${Uri.encode(query.trim())}"

    fun jwSearchUrl(query: String): String =
        "https://www.jw.org/fr/recherche/?q=${Uri.encode(query.trim())}"

    val EXTRA_REFERENCE_BOOKS: List<StudyReferenceBook> = listOf(
        StudyReferenceBook(
            code = "Isaïe I",
            title = "La prophétie d'Isaïe, lumière pour tous les humains I",
            summary = "Étude d'Isaïe chapitres 1 à 39 : jugements, foi d'Ézéchias, promesse du Prince de paix et espérance du Paradis.",
            studyTip = "Lire d'abord le passage d'Isaïe indiqué, examiner le contexte historique assyrien puis les applications modernes.",
            url = URL_ISAIAH_I
        ),
        StudyReferenceBook(
            code = "Isaïe II",
            title = "La prophétie d'Isaïe, lumière pour tous les humains II",
            summary = "Étude d'Isaïe chapitres 40 à 66 : consolation, Serviteur de Jéhovah, délivrance de Babylone, nouveaux cieux et nouvelle terre.",
            studyTip = "Comparer les prophéties de rétablissement avec leur accomplissement messianique et spirituel.",
            url = URL_ISAIAH_II
        ),
        StudyReferenceBook(
            code = "Daniel",
            title = "Prêtons attention à la prophétie de Daniel !",
            summary = "18 chapitres couvrant Daniel 1 à 12 : intégrité des jeunes Hébreux, statue de métal, 4 bêtes, 70 semaines et rois du Nord/Sud.",
            studyTip = "Mettre en parallèle les chapitres narratifs (1–6) et les visions prophétiques (7–12) avec l'histoire mondiale.",
            url = URL_DANIEL
        ),
        StudyReferenceBook(
            code = "Recherche de Dieu",
            title = "L'humanité à la recherche de Dieu",
            summary = "16 chapitres comparant les origines des religions, mythologies, traditions d'Orient/Occident et le retour au vrai Dieu.",
            studyTip = "Idéal pour comprendre les croyances du prochain, préparer la prédication et affermir sa conviction.",
            url = URL_MANKIND_SEARCH
        ),
        StudyReferenceBook(
            code = "Perspicace",
            title = "Étude perspicace des Écritures",
            summary = "Encyclopédie biblique complète : personnages, lieux, faune, flore, mesures, fêtes, histoire et notions doctrinales.",
            studyTip = "Utiliser les articles alphabétiques, les cartes et les renvois bibliques pour éclaircir chaque détail d'un récit.",
            url = URL_INSIGHT
        ),
        StudyReferenceBook(
            code = "Index",
            title = "Index des publications des Témoins de Jéhovah",
            summary = "Index par sujets et par versets bibliques permettant de retrouver les explications et articles dans toutes les publications.",
            studyTip = "Consulter l'entrée par thème (famille, qualités, prophéties) ou par verset exact à approfondir.",
            url = URL_INDEX
        )
    )

    // 6. Prophéties : Isaïe I & II (12 thèmes couvrant Isaïe 1 à 66)
    val ISAIAH_ENTRIES: List<StudyMaterialEntry> = listOf(
        StudyMaterialEntry(
            id = "isa1_1",
            section = StudyCatalogSection.ISAIAH,
            groupLabel = "Isaïe I (ch. 1–6)",
            bookTags = listOf("Isaïe I", "Perspicace"),
            title = "Un père, des fils rebelles & la sainteté de Jéhovah",
            materials = "Isaïe I ch. 1–7 (« Un prophète ancien au message moderne », « Un père et ses fils rebelles », « L'élévation de la maison de Jéhovah », « Jéhovah Dieu est dans son saint temple »)",
            studyPlan = "① Lire És 1:1-20 ; 2:2-4 ; 6:1-8. ② Examiner : pourquoi Jéhovah compare-t-il Israël à une vigne infidèle et comment Isaïe a-t-il accepté sa mission ? ③ Appliquer : vérifier la sincérité de notre culte et notre disponibilité pour servir.",
            sourceUrl = URL_ISAIAH_I,
            extraLinks = listOf(
                StudyResourceLink("Isaïe I — Sommaire du livre (jw.org)", URL_ISAIAH_I),
                StudyResourceLink("Ch. 2 : Un père et ses fils rebelles", wolSearchUrl("Un père et ses fils rebelles Isaïe")),
                StudyResourceLink("Ch. 4 : L'élévation de la maison de Jéhovah", wolSearchUrl("L'élévation de la maison de Jéhovah")),
                StudyResourceLink("Ch. 7 : Jéhovah Dieu est dans son saint temple", wolSearchUrl("Jéhovah Dieu est dans son saint temple")),
                StudyResourceLink("Perspicace : Isaïe (livre biblique)", wolSearchUrl("Isaïe livre biblique"))
            )
        ),
        StudyMaterialEntry(
            id = "isa1_2",
            section = StudyCatalogSection.ISAIAH,
            groupLabel = "Isaïe I (ch. 7–12)",
            bookTags = listOf("Isaïe I"),
            title = "Confiance dans l'adversité & promesse du Prince de paix",
            materials = "Isaïe I ch. 8–12 (« La confiance en Jéhovah dans l'adversité », « La promesse d'un Prince de paix », « N'aie pas peur de l'Assyrien », « Salut et joie sous le règne du Messie »)",
            studyPlan = "① Lire És 7:14 ; 9:6, 7 ; 11:1-9 ; 12:1-6. ② Examiner : contraste entre le roi Ahaz craintif et la foi attendue ; comment le rejeton de Jessé apporte-t-il la paix ? ③ Appliquer : ne pas céder à la peur face aux crises.",
            sourceUrl = URL_ISAIAH_I,
            extraLinks = listOf(
                StudyResourceLink("Isaïe I — Sommaire du livre (jw.org)", URL_ISAIAH_I),
                StudyResourceLink("Ch. 8 : La confiance en Jéhovah dans l'adversité", wolSearchUrl("confiance en Jéhovah dans l'adversité")),
                StudyResourceLink("Ch. 9 : La promesse d'un Prince de paix", jwSearchUrl("La promesse d'un Prince de paix")),
                StudyResourceLink("Ch. 12 : Salut et joie sous le règne du Messie", wolSearchUrl("Salut et joie sous le règne du Messie"))
            )
        ),
        StudyMaterialEntry(
            id = "isa1_3",
            section = StudyCatalogSection.ISAIAH,
            groupLabel = "Isaïe I (ch. 13–23)",
            bookTags = listOf("Isaïe I", "Perspicace"),
            title = "Le conseil de Jéhovah contre Babylone et les nations",
            materials = "Isaïe I ch. 13–18 (« Le conseil de Jéhovah contre les nations », « Babylone est tombée ! Des leçons relatives à l'infidélité »)",
            studyPlan = "① Lire És 13:17-22 ; 14:12-17 ; 21:8, 9. ② Examiner : pourquoi Jéhovah annonce-t-il 200 ans à l'avance la chute de Babylone, Tyr et Égypte ? ③ Appliquer : ne jamais s'appuyer sur l'orgueil humain ni sur les alliances politiques.",
            sourceUrl = URL_ISAIAH_I,
            extraLinks = listOf(
                StudyResourceLink("Isaïe I — Sommaire du livre (jw.org)", URL_ISAIAH_I),
                StudyResourceLink("Le conseil de Jéhovah contre les nations", wolSearchUrl("Le conseil de Jéhovah contre les nations")),
                StudyResourceLink("Babylone est tombée !", wolSearchUrl("Babylone est tombée Isaïe 21")),
                StudyResourceLink("Perspicace : Babylone", wolSearchUrl("Babylone Isaïe"))
            )
        ),
        StudyMaterialEntry(
            id = "isa1_4",
            section = StudyCatalogSection.ISAIAH,
            groupLabel = "Isaïe I (ch. 24–27)",
            bookTags = listOf("Isaïe I"),
            title = "Jéhovah est roi : la mort engloutie pour toujours",
            materials = "Isaïe I ch. 19–22 (« Jéhovah est roi », « Continuez d'attendre Jéhovah », « Il engloutira la mort pour toujours »)",
            studyPlan = "① Lire És 25:6-9 ; 26:3, 4, 19. ② Examiner : que représente le grand festin sur la montagne de Jéhovah et comment fortifier une confiance inébranlable ? ③ Appliquer : méditer sur la résurrection quand on traverse un deuil.",
            sourceUrl = URL_ISAIAH_I,
            extraLinks = listOf(
                StudyResourceLink("Isaïe I — Sommaire du livre (jw.org)", URL_ISAIAH_I),
                StudyResourceLink("Jéhovah est roi (Isaïe 24)", wolSearchUrl("Jéhovah est roi Isaïe 24")),
                StudyResourceLink("Continuez d'attendre Jéhovah (Isaïe 25–26)", wolSearchUrl("Continuez d'attendre Jéhovah Isaïe"))
            )
        ),
        StudyMaterialEntry(
            id = "isa1_5",
            section = StudyCatalogSection.ISAIAH,
            groupLabel = "Isaïe I (ch. 28–35)",
            bookTags = listOf("Isaïe I"),
            title = "Le Paradis rétabli : « Aucun habitant ne dira : Je suis malade »",
            materials = "Isaïe I ch. 23–27 (« Un roi règnera pour la justice », « Aucun habitant ne dira : Je suis malade », « Le Paradis rétabli ! »)",
            studyPlan = "① Lire És 32:1, 2 ; 33:24 ; 35:1-10. ② Examiner : quel est le rôle protecteur des « princes » comme un abri contre le vent, et quelles promesses de guérison s'accompliront ? ③ Appliquer : devenir une source d'encouragement dans l'assemblée.",
            sourceUrl = URL_ISAIAH_I,
            extraLinks = listOf(
                StudyResourceLink("Isaïe I — Sommaire du livre (jw.org)", URL_ISAIAH_I),
                StudyResourceLink("Aucun habitant ne dira : Je suis malade", jwSearchUrl("Aucun habitant ne dira Je suis malade")),
                StudyResourceLink("Le Paradis rétabli ! (Isaïe 35)", wolSearchUrl("Le Paradis rétabli Isaïe 35"))
            )
        ),
        StudyMaterialEntry(
            id = "isa1_6",
            section = StudyCatalogSection.ISAIAH,
            groupLabel = "Isaïe I (ch. 36–39)",
            bookTags = listOf("Isaïe I", "Perspicace"),
            title = "La foi du roi Ézéchias face aux menaces de Sennakérib",
            materials = "Isaïe I ch. 28–29 (« La foi d'un roi est récompensée », « Un avertissement devant la fierté »)",
            studyPlan = "① Lire És 36–39. ② Examiner : comment Ézéchias a-t-il réagi aux lettres intimidantes de Rabshaqé, puis à sa guérison et à la visite des Babyloniens ? ③ Appliquer : déposer nos épreuves devant Jéhovah par la prière.",
            sourceUrl = URL_ISAIAH_I,
            extraLinks = listOf(
                StudyResourceLink("Isaïe I — Sommaire du livre (jw.org)", URL_ISAIAH_I),
                StudyResourceLink("La foi d'un roi est récompensée (Ézéchias)", wolSearchUrl("La foi d'un roi est récompensée")),
                StudyResourceLink("Perspicace : Ézéchias & Sennakérib", wolSearchUrl("Ézéchias Sennakérib"))
            )
        ),
        StudyMaterialEntry(
            id = "isa2_1",
            section = StudyCatalogSection.ISAIAH,
            groupLabel = "Isaïe II (ch. 40–42)",
            bookTags = listOf("Isaïe II"),
            title = "« Consolez mon peuple » & grandeur du Créateur",
            materials = "Isaïe II ch. 1–4 (« Un prophète de Dieu porte la lumière aux humains », « Des paroles de consolation prophétiques qui vous concernent », « Celui que j'ai choisi et que mon âme a agréé ! »)",
            studyPlan = "① Lire És 40:1-31 ; 42:1-9. ② Examiner : pourquoi Jéhovah invite-t-il à lever les yeux vers les étoiles, et comment le Serviteur soutient-il le « roseau froissé » ? ③ Appliquer : puiser une vigueur nouvelle en espérant en Jéhovah.",
            sourceUrl = URL_ISAIAH_II,
            extraLinks = listOf(
                StudyResourceLink("Isaïe II — Sommaire du livre (jw.org)", URL_ISAIAH_II),
                StudyResourceLink("Des paroles de consolation (Isaïe 40)", jwSearchUrl("Consolez mon peuple Isaïe 40")),
                StudyResourceLink("Celui que j'ai choisi (Isaïe 42)", wolSearchUrl("Celui que j'ai choisi et que mon âme a agréé"))
            )
        ),
        StudyMaterialEntry(
            id = "isa2_2",
            section = StudyCatalogSection.ISAIAH,
            groupLabel = "Isaïe II (ch. 43–44)",
            bookTags = listOf("Isaïe II", "Index"),
            title = "« Vous êtes mes témoins ! » : le vrai Dieu prédit l'avenir",
            materials = "Isaïe II ch. 5–7 (« Vous êtes mes témoins ! », « Jéhovah prouve sa divinité face aux idoles »)",
            studyPlan = "① Lire És 43:1-13 ; 44:6-20. ② Examiner : quel procès juridique Jéhovah intente-t-il contre les idoles muettes, et que signifie être ses témoins ? ③ Appliquer : défendre avec conviction l'unicité de Jéhovah en prédication.",
            sourceUrl = URL_ISAIAH_II,
            extraLinks = listOf(
                StudyResourceLink("Isaïe II — Sommaire du livre (jw.org)", URL_ISAIAH_II),
                StudyResourceLink("« Vous êtes mes témoins » ! (Isaïe 43)", wolSearchUrl("Vous êtes mes témoins Isaïe 43")),
                StudyResourceLink("Index WOL : Isaïe 44 — Idoles", wolSearchUrl("Isaïe 44 idoles"))
            )
        ),
        StudyMaterialEntry(
            id = "isa2_3",
            section = StudyCatalogSection.ISAIAH,
            groupLabel = "Isaïe II (ch. 45–48)",
            bookTags = listOf("Isaïe II", "Perspicace"),
            title = "Cyrus annoncé par son nom & chute de la fausse religion",
            materials = "Isaïe II ch. 8–12 (« Jéhovah, un Dieu juste et un Sauveur », « La fausse religion : vision anticipée de sa fin retentissante », « Faites attention à mes commandements ! »)",
            studyPlan = "① Lire És 45:1-7 ; 47:1-15 ; 48:17, 18. ② Examiner : comment la prise de Babylone par Cyrus confirme-t-elle l'inspiration biblique, et pourquoi És 48:18 lie-t-il paix et obéissance ? ③ Appliquer : écouter les conseils de Jéhovah pour une paix comme un fleuve.",
            sourceUrl = URL_ISAIAH_II,
            extraLinks = listOf(
                StudyResourceLink("Isaïe II — Sommaire du livre (jw.org)", URL_ISAIAH_II),
                StudyResourceLink("Jéhovah, un Dieu juste et un Sauveur", wolSearchUrl("un Dieu juste et un Sauveur")),
                StudyResourceLink("La fausse religion : sa fin retentissante", wolSearchUrl("La fausse religion vision anticipée de sa fin retentissante")),
                StudyResourceLink("Perspicace : Cyrus le Grand", wolSearchUrl("Cyrus Isaïe 45"))
            )
        ),
        StudyMaterialEntry(
            id = "isa2_4",
            section = StudyCatalogSection.ISAIAH,
            groupLabel = "Isaïe II (ch. 49–55)",
            bookTags = listOf("Isaïe II"),
            title = "Le Serviteur messianique & l'alliance de paix",
            materials = "Isaïe II ch. 13–20 (« Jéhovah exalte son Serviteur messianique », « Poussez à l'unisson des cris de joie ! », « La femme stérile se réjouit », « Venez aux eaux ! »)",
            studyPlan = "① Lire És 52:13 – 53:12 ; 54:1-17 ; 55:1-11. ② Examiner : comment Isaïe 53 décrit-il avec précision le sacrifice du Messie, et que garantit És 54:17 contre toute arme forgée ? ③ Appliquer : approfondir sa gratitude pour la rançon.",
            sourceUrl = URL_ISAIAH_II,
            extraLinks = listOf(
                StudyResourceLink("Isaïe II — Sommaire du livre (jw.org)", URL_ISAIAH_II),
                StudyResourceLink("Jéhovah exalte son Serviteur messianique", wolSearchUrl("Jéhovah exalte son Serviteur messianique")),
                StudyResourceLink("La femme stérile se réjouit (Isaïe 54)", wolSearchUrl("La femme stérile se réjouit Isaïe 54")),
                StudyResourceLink("Passage biblique : Isaïe 53", wolSearchUrl("Isaïe 53 Serviteur messianique"))
            )
        ),
        StudyMaterialEntry(
            id = "isa2_5",
            section = StudyCatalogSection.ISAIAH,
            groupLabel = "Isaïe II (ch. 56–60)",
            bookTags = listOf("Isaïe II"),
            title = "Une maison de prière pour tous & la lumière sur Sion",
            materials = "Isaïe II ch. 21–24 (« Des étrangers rassemblés vers la maison de prière de Dieu », « L'hypocrisie dévoilée ! », « Lève-toi, ô femme, répands la lumière ! »)",
            studyPlan = "① Lire És 56:6, 7 ; 58:6-11 ; 60:1-22. ② Examiner : quel « jeûne » plaît vraiment à Jéhovah, et comment « le petit deviendra un millier » ? ③ Appliquer : cultiver une hospitalité sans partialité et briller dans un monde sombre.",
            sourceUrl = URL_ISAIAH_II,
            extraLinks = listOf(
                StudyResourceLink("Isaïe II — Sommaire du livre (jw.org)", URL_ISAIAH_II),
                StudyResourceLink("Des étrangers rassemblés (Isaïe 56)", wolSearchUrl("Des étrangers rassemblés vers la maison de prière")),
                StudyResourceLink("L'hypocrisie dévoilée ! (Isaïe 58)", wolSearchUrl("L'hypocrisie dévoilée Isaïe 58"))
            )
        ),
        StudyMaterialEntry(
            id = "isa2_6",
            section = StudyCatalogSection.ISAIAH,
            groupLabel = "Isaïe II (ch. 61–66)",
            bookTags = listOf("Isaïe II"),
            title = "« Soyez joyeux pour toujours » : nouveaux cieux et nouvelle terre",
            materials = "Isaïe II ch. 25–28 (« Un nom nouveau », « Une prière de repentance », « Soyez joyeux pour toujours en ce que je crée », « Jéhovah bénit le culte pur »)",
            studyPlan = "① Lire És 61:1-3 ; 65:17-25 ; 66:1, 2, 22, 23. ② Examiner : quelles bénédictions concrètes (maisons, vignes, paix avec les animaux) décrit Isaïe 65 ? ③ Appliquer : entretenir chaque semaine l'espérance vive du monde nouveau.",
            sourceUrl = URL_ISAIAH_II,
            extraLinks = listOf(
                StudyResourceLink("Isaïe II — Sommaire du livre (jw.org)", URL_ISAIAH_II),
                StudyResourceLink("Un nom nouveau (Isaïe 62)", wolSearchUrl("Un nom nouveau Isaïe 62")),
                StudyResourceLink("Soyez joyeux pour toujours (Isaïe 65)", jwSearchUrl("Soyez joyeux pour toujours en ce que je crée")),
                StudyResourceLink("Jéhovah bénit le culte pur (Isaïe 66)", wolSearchUrl("Jéhovah bénit le culte pur Une lumière pour les nations"))
            )
        )
    )

    // 7. Prophéties : Daniel (6 thèmes couvrant les 18 chapitres)
    val DANIEL_ENTRIES: List<StudyMaterialEntry> = listOf(
        StudyMaterialEntry(
            id = "dan_1",
            section = StudyCatalogSection.DANIEL,
            groupLabel = "Daniel ch. 1–3",
            bookTags = listOf("Daniel", "Perspicace"),
            title = "Authenticité du livre de Daniel & intégrité des jeunes exilés",
            materials = "Daniel ch. 1–3 (« Le livre de Daniel et vous », « Daniel, un livre au banc des accusés », « Mis à l'épreuve, mais fidèles à Jéhovah ! »)",
            studyPlan = "① Lire Dn 1:1-21. ② Examiner : pourquoi l'exactitude historique et linguistique de Daniel réfute-t-elle les critiques, et comment Daniel est-il resté pur malgré le changement de nom et les mets du roi ? ③ Appliquer : définir ses limites morales dès le plus jeune âge.",
            sourceUrl = URL_DANIEL,
            extraLinks = listOf(
                StudyResourceLink("Prophétie de Daniel — Sommaire (jw.org)", URL_DANIEL),
                StudyResourceLink("Ch. 2 : Daniel, un livre au banc des accusés", wolSearchUrl("Daniel un livre au banc des accusés")),
                StudyResourceLink("Ch. 3 : Mis à l'épreuve, mais fidèles à Jéhovah !", wolSearchUrl("Mis à l'épreuve mais fidèles à Jéhovah Daniel")),
                StudyResourceLink("Perspicace : Daniel (livre de)", wolSearchUrl("Daniel livre de"))
            )
        ),
        StudyMaterialEntry(
            id = "dan_2",
            section = StudyCatalogSection.DANIEL,
            groupLabel = "Daniel ch. 4",
            bookTags = listOf("Daniel", "Royaume"),
            title = "La statue immense (Dn 2) : succession des empires et Royaume éternel",
            materials = "Daniel ch. 4 (« L'élévation et la chute d'une image immense ») ; Dn 2:1-49",
            studyPlan = "① Lire Dn 2:31-45. ② Examiner : identifier l'or (Babylone), l'argent (Mèdes et Perses), le cuivre (Grèce), le fer (Rome) et le fer mêlé d'argile (puissance anglo-américaine), puis la pierre détachée sans mains. ③ Appliquer : garder une neutralité totale et placer sa confiance dans le Royaume.",
            sourceUrl = URL_DANIEL,
            extraLinks = listOf(
                StudyResourceLink("Prophétie de Daniel — Sommaire (jw.org)", URL_DANIEL),
                StudyResourceLink("Ch. 4 : L'élévation et la chute d'une image immense", wolSearchUrl("L'élévation et la chute d'une image immense")),
                StudyResourceLink("Passage biblique : Daniel 2:31-45", wolSearchUrl("Daniel 2:31-45"))
            )
        ),
        StudyMaterialEntry(
            id = "dan_3",
            section = StudyCatalogSection.DANIEL,
            groupLabel = "Daniel ch. 5–6",
            bookTags = listOf("Daniel", "Index"),
            title = "La fournaise ardente & le mystère du grand arbre (7 temps)",
            materials = "Daniel ch. 5–6 (« Leur foi a passé l'épreuve », « Le mystère du grand arbre est élucidé ») ; Dn 3–4",
            studyPlan = "① Lire Dn 3:13-30 ; 4:10-37. ② Examiner : la réponse « même si Dieu ne nous sauve pas » des 3 Hébreux, puis la double réalisation des « sept temps » (7 ans sur Neboukadnetsar, 2 520 ans jusqu'à 1914). ③ Appliquer : rejeter l'orgueil et rester loyal sous la contrainte.",
            sourceUrl = URL_DANIEL,
            extraLinks = listOf(
                StudyResourceLink("Prophétie de Daniel — Sommaire (jw.org)", URL_DANIEL),
                StudyResourceLink("Ch. 5 : Leur foi a passé l'épreuve", wolSearchUrl("Leur foi a passé l'épreuve Daniel 3")),
                StudyResourceLink("Ch. 6 : Le mystère du grand arbre est élucidé", wolSearchUrl("Le mystère du grand arbre est élucidé")),
                StudyResourceLink("Index WOL : Sept temps / 1914", wolSearchUrl("sept temps Daniel 4"))
            )
        ),
        StudyMaterialEntry(
            id = "dan_4",
            section = StudyCatalogSection.DANIEL,
            groupLabel = "Daniel ch. 7–8",
            bookTags = listOf("Daniel", "Marche"),
            title = "« Mené, Mené, Teqel et Parsîn » & Daniel dans la fosse aux lions",
            materials = "Daniel ch. 7–8 (« Quatre mots qui changèrent le monde », « Sauvé de la gueule des lions ! ») ; Dn 5–6",
            studyPlan = "① Lire Dn 5:1-31 ; 6:1-28. ② Examiner : l'arrogance de Belshatsar lors du festin face à la constance quotidienne de Daniel qui priait trois fois par jour fenêtre ouverte vers Jérusalem. ③ Appliquer : protéger sa routine de prière même sous interdiction.",
            sourceUrl = URL_DANIEL,
            extraLinks = listOf(
                StudyResourceLink("Prophétie de Daniel — Sommaire (jw.org)", URL_DANIEL),
                StudyResourceLink("Ch. 7 : Quatre mots qui changèrent le monde", wolSearchUrl("Quatre mots qui changèrent le monde")),
                StudyResourceLink("Ch. 8 : Sauvé de la gueule des lions !", wolSearchUrl("Sauvé de la gueule des lions")),
                StudyResourceLink("Perspicace : Belshatsar", wolSearchUrl("Belshatsar Mené"))
            )
        ),
        StudyMaterialEntry(
            id = "dan_5",
            section = StudyCatalogSection.DANIEL,
            groupLabel = "Daniel ch. 9–11",
            bookTags = listOf("Daniel", "Perspicace"),
            title = "Les 4 bêtes, le Prince des princes & les 70 semaines prophétiques",
            materials = "Daniel ch. 9–11 (« Qui dominera le monde ? », « Qui peut tenir contre le Prince des princes ? », « Le moment de la venue du Messie est révélé ») ; Dn 7–9",
            studyPlan = "① Lire Dn 7:1-14 ; 8:1-25 ; 9:24-27. ② Examiner : les visions de l'Ancien des jours, du Fils d'homme intronisé, du bélier et du bouc, et le calcul précis des 69 semaines d'années (455 av. n. è. à 29 de n. è.). ③ Appliquer : montrer par Dn 9 comment la Bible prouve que Jésus est le Messie.",
            sourceUrl = URL_DANIEL,
            extraLinks = listOf(
                StudyResourceLink("Prophétie de Daniel — Sommaire (jw.org)", URL_DANIEL),
                StudyResourceLink("Ch. 9 : Qui dominera le monde ? (Daniel 7)", wolSearchUrl("Qui dominera le monde Daniel 7")),
                StudyResourceLink("Ch. 11 : Le moment de la venue du Messie est révélé", wolSearchUrl("Le moment de la venue du Messie est révélé")),
                StudyResourceLink("Perspicace : Soixante-dix semaines", wolSearchUrl("soixante-dix semaines Daniel 9"))
            )
        ),
        StudyMaterialEntry(
            id = "dan_6",
            section = StudyCatalogSection.DANIEL,
            groupLabel = "Daniel ch. 12–18",
            bookTags = listOf("Daniel", "Index"),
            title = "Les deux rois en conflit & la récompense promise à Daniel",
            materials = "Daniel ch. 12–18 (« Fortifié par un messager de Dieu », « Deux rois en conflit », « Les deux rois changent d'identité », « Les rois rivaux entrent dans le XXe siècle », « L'identification des vrais adorateurs au temps de la fin », « Jéhovah promet une récompense merveilleuse à Daniel »)",
            studyPlan = "① Lire Dn 10:12-19 ; 11:27-45 ; 12:1-13. ② Examiner : l'évolution du roi du Nord et du roi du Sud jusqu'au temps de la fin, l'intervention de Mikaël et la promesse : « Tu te lèveras pour ton lot à la fin des jours ». ③ Appliquer : demeurer attentif et persévérant comme « homme très désirable ».",
            sourceUrl = URL_DANIEL,
            extraLinks = listOf(
                StudyResourceLink("Prophétie de Daniel — Sommaire (jw.org)", URL_DANIEL),
                StudyResourceLink("Ch. 13 : Deux rois en conflit (Daniel 11)", wolSearchUrl("Deux rois en conflit Daniel 11")),
                StudyResourceLink("Ch. 17 : Les vrais adorateurs au temps de la fin", wolSearchUrl("L'identification des vrais adorateurs au temps de la fin")),
                StudyResourceLink("Ch. 18 : Une récompense merveilleuse à Daniel", wolSearchUrl("Jéhovah promet une récompense merveilleuse à Daniel"))
            )
        )
    )

    // 8. Recherche de vérité : L'humanité à la recherche de Dieu (6 thèmes couvrant les 16 chapitres)
    val RELIGIONS_ENTRIES: List<StudyMaterialEntry> = listOf(
        StudyMaterialEntry(
            id = "rel_1",
            section = StudyCatalogSection.RELIGIONS,
            groupLabel = "Recherche de Dieu ch. 1–4",
            bookTags = listOf("Recherche de Dieu", "Perspicace"),
            title = "Origines de la religion, mythologie, magie et spiritisme",
            materials = "Recherche de Dieu ch. 1–4 (« Pourquoi s'intéresser aux autres religions ? », « D'où vient-elle ? », « Mythologie : Des traits communs », « À la recherche de l'inconnu par la magie et le spiritisme »)",
            studyPlan = "① Lire Ac 17:22-27 ; Dt 18:10-12. ② Examiner : pourquoi retrouve-t-on le déluge, les triades et l'âme immortelle dans d'anciennes mythologies babyloniennes ou grecques ? ③ Appliquer : aborder nos voisins avec respect comme Paul à Athènes tout en rejetant toute pratique occulte.",
            sourceUrl = URL_MANKIND_SEARCH,
            extraLinks = listOf(
                StudyResourceLink("L'humanité à la recherche de Dieu — Sommaire (jw.org)", URL_MANKIND_SEARCH),
                StudyResourceLink("Ch. 1–2 : Pourquoi s'intéresser aux autres religions ?", wolSearchUrl("Pourquoi s'intéresser aux autres religions")),
                StudyResourceLink("Ch. 3 : Mythologie : Des traits communs", wolSearchUrl("Mythologie Des traits communs")),
                StudyResourceLink("Ch. 4 : Magie et spiritisme", jwSearchUrl("spiritisme magie Bible"))
            )
        ),
        StudyMaterialEntry(
            id = "rel_2",
            section = StudyCatalogSection.RELIGIONS,
            groupLabel = "Recherche de Dieu ch. 5–6",
            bookTags = listOf("Recherche de Dieu"),
            title = "Hindouisme et bouddhisme : karma, réincarnation & espérance biblique",
            materials = "Recherche de Dieu ch. 5–6 (« L'hindouisme : À la recherche de la Délivrance », « Le bouddhisme : À la recherche de l'Illumination, mais sans Dieu »)",
            studyPlan = "① Lire Ec 9:5, 10 ; Jean 5:28, 29. ② Examiner : comprendre le cycle du samsara, du karma, des Quatre Nobles Vérités et du nirvana face à l'espérance concrète de la résurrection sur une terre paradisiaque. ③ Appliquer : préparer une entrée en matière respectueuse pour dialoguer avec une personne d'origine hindoue ou bouddhiste.",
            sourceUrl = URL_MANKIND_SEARCH,
            extraLinks = listOf(
                StudyResourceLink("L'humanité à la recherche de Dieu — Sommaire (jw.org)", URL_MANKIND_SEARCH),
                StudyResourceLink("Ch. 5 : L'hindouisme — Délivrance & karma", wolSearchUrl("L'hindouisme À la recherche de la Délivrance")),
                StudyResourceLink("Ch. 6 : Le bouddhisme — Illumination", wolSearchUrl("Le bouddhisme À la recherche de l'Illumination")),
                StudyResourceLink("WOL : Réincarnation ou résurrection ?", wolSearchUrl("réincarnation résurrection"))
            )
        ),
        StudyMaterialEntry(
            id = "rel_3",
            section = StudyCatalogSection.RELIGIONS,
            groupLabel = "Recherche de Dieu ch. 7–8",
            bookTags = listOf("Recherche de Dieu"),
            title = "Taoïsme, confucianisme et shintō : sagesse, piété filiale & Création",
            materials = "Recherche de Dieu ch. 7–8 (« Taoïsme et confucianisme : À la recherche de la voie du ciel », « Le shintō : À la recherche de Dieu au Japon »)",
            studyPlan = "① Lire Pr 3:5, 6 ; Ép 6:1-3 ; Rm 1:20. ② Examiner : les valeurs d'harmonie, de respect des aînés et de la nature dans la pensée asiatique, et en quoi la Bible révèle le Créateur personnel derrière ces lois morales. ③ Appliquer : valoriser les points communs positifs en prédication.",
            sourceUrl = URL_MANKIND_SEARCH,
            extraLinks = listOf(
                StudyResourceLink("L'humanité à la recherche de Dieu — Sommaire (jw.org)", URL_MANKIND_SEARCH),
                StudyResourceLink("Ch. 7 : Taoïsme et confucianisme", wolSearchUrl("Taoïsme et confucianisme À la recherche de la voie du ciel")),
                StudyResourceLink("Ch. 8 : Le shintō au Japon", wolSearchUrl("Le shintō À la recherche de Dieu au Japon"))
            )
        ),
        StudyMaterialEntry(
            id = "rel_4",
            section = StudyCatalogSection.RELIGIONS,
            groupLabel = "Recherche de Dieu ch. 9–10",
            bookTags = listOf("Recherche de Dieu", "Perspicace"),
            title = "Judaïsme (Écriture et tradition) & Christianisme : Jésus le chemin",
            materials = "Recherche de Dieu ch. 9–10 (« Le judaïsme : À la recherche de Dieu par l'Écriture et la tradition », « Le christianisme : Jésus était-il le chemin menant à Dieu ? »)",
            studyPlan = "① Lire Mt 15:1-9 ; Jn 14:6 ; Ac 2:22-36. ② Examiner : comment les traditions orales (Talmud) ont parfois occulté le nom divin et les prophéties messianiques, et ce qu'enseignait réellement Jésus au Ier siècle. ③ Appliquer : fonder notre foi sur l'Écriture pure plutôt que sur des traditions humaines.",
            sourceUrl = URL_MANKIND_SEARCH,
            extraLinks = listOf(
                StudyResourceLink("L'humanité à la recherche de Dieu — Sommaire (jw.org)", URL_MANKIND_SEARCH),
                StudyResourceLink("Ch. 9 : Le judaïsme — Écriture et tradition", wolSearchUrl("Le judaïsme À la recherche de Dieu par l'Écriture et la tradition")),
                StudyResourceLink("Ch. 10 : Le christianisme — Jésus le chemin", wolSearchUrl("Le christianisme Jésus était-il le chemin menant à Dieu"))
            )
        ),
        StudyMaterialEntry(
            id = "rel_5",
            section = StudyCatalogSection.RELIGIONS,
            groupLabel = "Recherche de Dieu ch. 11–13",
            bookTags = listOf("Recherche de Dieu", "Royaume"),
            title = "Apostasie, islām & Réforme : l'histoire de la quête de vérité",
            materials = "Recherche de Dieu ch. 11–13 (« L'apostasie : Une barrière sur le chemin menant à Dieu », « L'islām : Le chemin menant à Dieu par la soumission », « La Réforme : Un nouveau tournant dans la recherche »)",
            studyPlan = "① Lire 2Th 2:3-8 ; Ac 20:29, 30 ; Rm 10:2. ② Examiner : l'introduction des dogmes non bibliques (Trinité, enfer, vénération d'images), les croyances fondamentales de l'islām sur le Dieu unique et les prophètes, et le courage des traducteurs de la Réforme. ③ Appliquer : savoir expliquer avec tact l'origine de la chrétienté.",
            sourceUrl = URL_MANKIND_SEARCH,
            extraLinks = listOf(
                StudyResourceLink("L'humanité à la recherche de Dieu — Sommaire (jw.org)", URL_MANKIND_SEARCH),
                StudyResourceLink("Ch. 11 : L'apostasie — barrière sur le chemin", wolSearchUrl("L'apostasie Une barrière sur le chemin menant à Dieu")),
                StudyResourceLink("Ch. 12 : L'islām — soumission à Dieu", wolSearchUrl("L'islām Le chemin menant à Dieu par la soumission")),
                StudyResourceLink("Ch. 13 : La Réforme — un nouveau tournant", wolSearchUrl("La Réforme Un nouveau tournant dans la recherche"))
            )
        ),
        StudyMaterialEntry(
            id = "rel_6",
            section = StudyCatalogSection.RELIGIONS,
            groupLabel = "Recherche de Dieu ch. 14–16",
            bookTags = listOf("Recherche de Dieu"),
            title = "Face à l'incroyance moderne : le retour au vrai Dieu et l'avenir",
            materials = "Recherche de Dieu ch. 14–16 (« L'incroyance aujourd'hui : Faut-il poursuivre la recherche ? », « Un retour au vrai Dieu », « Le vrai Dieu et votre avenir »)",
            studyPlan = "① Lire Héb 11:6 ; Jean 17:3 ; Rév 18:4. ② Examiner : pourquoi beaucoup rejettent Dieu à cause de l'hypocrisie religieuse ou de la souffrance, et comment les preuves de la Bible répondent à la raison et au cœur. ③ Appliquer : aider quelqu'un de sceptique à découvrir Jéhovah.",
            sourceUrl = URL_MANKIND_SEARCH,
            extraLinks = listOf(
                StudyResourceLink("L'humanité à la recherche de Dieu — Sommaire (jw.org)", URL_MANKIND_SEARCH),
                StudyResourceLink("Ch. 14 : L'incroyance aujourd'hui", wolSearchUrl("L'incroyance aujourd'hui Faut-il poursuivre la recherche")),
                StudyResourceLink("Ch. 15–16 : Un retour au vrai Dieu", wolSearchUrl("Un retour au vrai Dieu Le vrai Dieu et votre avenir")),
                StudyResourceLink("jw.org : Pourquoi Dieu permet la souffrance", jwSearchUrl("pourquoi Dieu permet la souffrance"))
            )
        )
    )

    // 9. Étude de Dieu & Recherche de vérité : Étude perspicace & Index des publications WOL (8 thèmes)
    val INSIGHT_INDEX_ENTRIES: List<StudyMaterialEntry> = listOf(
        StudyMaterialEntry(
            id = "tool_ins_1",
            section = StudyCatalogSection.INSIGHT_INDEX,
            groupLabel = "Étude perspicace",
            bookTags = listOf("Perspicace"),
            title = "Personnages & lignées bibliques (biographies approfondies)",
            materials = "Étude perspicace : articles sur Moïse, David, Isaïe, Daniel, Marie, Paul, Tabitha/Dorcas, Timothée ; tableaux généalogiques",
            studyPlan = "① Choisir un personnage de la lecture de la Bible de la semaine. ② Examiner son article dans Étude perspicace : époque, famille, qualités, erreurs et leçons spirituelles. ③ Appliquer : résumer en 3 points comment imiter cet exemple en famille.",
            sourceUrl = URL_INSIGHT,
            extraLinks = listOf(
                StudyResourceLink("Étude perspicace — Bibliothèque WOL", URL_INSIGHT),
                StudyResourceLink("Article : Moïse (Perspicace)", wolSearchUrl("Moïse Étude perspicace")),
                StudyResourceLink("Article : David (Perspicace)", wolSearchUrl("David fils de Jessé Étude perspicace")),
                StudyResourceLink("Article : Paul apôtre (Perspicace)", wolSearchUrl("Paul apôtre Étude perspicace"))
            )
        ),
        StudyMaterialEntry(
            id = "tool_ins_2",
            section = StudyCatalogSection.INSIGHT_INDEX,
            groupLabel = "Étude perspicace",
            bookTags = listOf("Perspicace"),
            title = "Géographie biblique, cartes & archéologie (Jérusalem, Galilée, empires)",
            materials = "Étude perspicace : articles « Jérusalem », « Temple », « Galilée », « Nil », « Babylone », cartes et plans en couleurs",
            studyPlan = "① Ouvrir un récit des Évangiles ou des Rois. ② Examiner les cartes, distances, reliefs et découvertes archéologiques (cylindre de Cyrus, pierre de Moab, inscription de Pilate). ③ Appliquer : visualiser le trajet du récit pour le rendre vivant aux enfants ou lors d'un exposé.",
            sourceUrl = URL_INSIGHT,
            extraLinks = listOf(
                StudyResourceLink("Étude perspicace — Bibliothèque WOL", URL_INSIGHT),
                StudyResourceLink("Article : Jérusalem & cartes (Perspicace)", wolSearchUrl("Jérusalem Étude perspicace")),
                StudyResourceLink("Article : Temple (Perspicace)", wolSearchUrl("Temple de Salomon Hérode Étude perspicace")),
                StudyResourceLink("Article : Archéologie biblique (WOL)", wolSearchUrl("archéologie biblique Étude perspicace"))
            )
        ),
        StudyMaterialEntry(
            id = "tool_ins_3",
            section = StudyCatalogSection.INSIGHT_INDEX,
            groupLabel = "Étude perspicace",
            bookTags = listOf("Perspicace"),
            title = "Vie quotidienne en Israël : fêtes, métiers, poids, mesures & nature",
            materials = "Étude perspicace : articles « Pâque », « Fête des Huttes », « Sabbat », « Poids et mesures », « Monnaies », « Olivier », « Berger »",
            studyPlan = "① Sélectionner une parabole de Jésus ou une fête de la Loi. ② Examiner les coutumes de l'époque (talents, deniers, lampe à huile, pressoir) dans Étude perspicace. ③ Appliquer : expliquer en une image claire le sens spirituel que Jésus voulait transmettre.",
            sourceUrl = URL_INSIGHT,
            extraLinks = listOf(
                StudyResourceLink("Étude perspicace — Bibliothèque WOL", URL_INSIGHT),
                StudyResourceLink("Article : Pâque & Fêtes (Perspicace)", wolSearchUrl("Fête des Huttes Pâque Étude perspicace")),
                StudyResourceLink("Article : Poids, mesures & monnaies", wolSearchUrl("Poids et mesures Étude perspicace")),
                StudyResourceLink("Article : Berger & brebis (Perspicace)", wolSearchUrl("Berger Étude perspicace"))
            )
        ),
        StudyMaterialEntry(
            id = "tool_ins_4",
            section = StudyCatalogSection.INSIGHT_INDEX,
            groupLabel = "Étude perspicace",
            bookTags = listOf("Perspicace"),
            title = "Notions doctrinales clés : Âme, Rançon, Royaume, Esprit saint, Alliance",
            materials = "Étude perspicace : articles « Âme », « Rançon », « Royaume de Dieu », « Esprit », « Alliance », « Résurrection », « Schéol / Hadès »",
            studyPlan = "① Lire 2 articles doctrinaux fondamentaux dans Étude perspicace. ② Examiner le sens des mots originaux hébreux et grecs (néphèsh, psukhê, rûaḥ, pneuma) et leur emploi dans différents versets. ③ Appliquer : savoir expliquer clairement un enseignement biblique avec 2 ou 3 versets.",
            sourceUrl = URL_INSIGHT,
            extraLinks = listOf(
                StudyResourceLink("Étude perspicace — Bibliothèque WOL", URL_INSIGHT),
                StudyResourceLink("Article : Âme (néphèsh / psukhê)", wolSearchUrl("Âme Étude perspicace")),
                StudyResourceLink("Article : Rançon", wolSearchUrl("Rançon Étude perspicace")),
                StudyResourceLink("Article : Royaume de Dieu", wolSearchUrl("Royaume de Dieu Étude perspicace")),
                StudyResourceLink("Article : Alliance & Résurrection", wolSearchUrl("Résurrection Étude perspicace"))
            )
        ),
        StudyMaterialEntry(
            id = "tool_idx_1",
            section = StudyCatalogSection.INSIGHT_INDEX,
            groupLabel = "Index des publications",
            bookTags = listOf("Index"),
            title = "Index par sujets : vie de famille, couple, jeunes & qualités chrétiennes",
            materials = "Index des publications (WOL) : rubriques « Mariage », « Parents », « Enfants », « Jeunes », « Prière », « Humilité », « Joie », « Amour »",
            studyPlan = "① Choisir un défi actuel du foyer dans l'Index par sujets. ② Examiner les 3 articles les plus récents de La Tour de Garde ou Réveillez-vous ! référencés. ③ Appliquer : noter une action concrète pour la semaine.",
            sourceUrl = URL_INDEX,
            extraLinks = listOf(
                StudyResourceLink("Index des publications — WOL", URL_INDEX),
                StudyResourceLink("Entrée Index : Mariage & famille", wolSearchUrl("Index mariage vie de famille")),
                StudyResourceLink("Entrée Index : Jeunes & parents", wolSearchUrl("Index jeunes parents éducation")),
                StudyResourceLink("Entrée Index : Qualités chrétiennes", wolSearchUrl("Index humilité amour joie"))
            )
        ),
        StudyMaterialEntry(
            id = "tool_idx_2",
            section = StudyCatalogSection.INSIGHT_INDEX,
            groupLabel = "Index des publications",
            bookTags = listOf("Index"),
            title = "Index des versets bibliques : éclaircir un passage difficile",
            materials = "Index des publications (WOL) : section « Index des versets » (Genèse à Révélation)",
            studyPlan = "① Noter 2 versets qui ont suscité des questions lors de votre lecture biblique hebdomadaire. ② Examiner dans l'Index des versets les explications publiées (« Questions des lecteurs », commentaires verset par verset). ③ Appliquer : enregistrer la réponse dans vos notes du calendrier de lecture.",
            sourceUrl = URL_INDEX,
            extraLinks = listOf(
                StudyResourceLink("Index des publications — WOL", URL_INDEX),
                StudyResourceLink("Rubrique : Questions des lecteurs (WOL)", wolSearchUrl("Questions des lecteurs")),
                StudyResourceLink("Index des versets bibliques (WOL)", wolSearchUrl("Index des versets"))
            )
        ),
        StudyMaterialEntry(
            id = "tool_idx_3",
            section = StudyCatalogSection.INSIGHT_INDEX,
            groupLabel = "Méthode combinée",
            bookTags = listOf("Perspicace", "Index"),
            title = "Atelier de recherche : croiser Bible, Étude perspicace et Index",
            materials = "Méthode de recherche WOL : Verset de base + Étude perspicace (contexte) + Index des publications (applications récentes)",
            studyPlan = "① Choisir un thème (ex. : « L'hospitalité », « Le courage », « La neutralité »). ② Examiner son sens et les exemples dans Étude perspicace, puis chercher des expériences et applications actuelles via l'Index. ③ Appliquer : préparer un mini-exposé familial de 10 minutes.",
            sourceUrl = URL_INDEX,
            extraLinks = listOf(
                StudyResourceLink("Étude perspicace — WOL", URL_INSIGHT),
                StudyResourceLink("Index des publications — WOL", URL_INDEX),
                StudyResourceLink("Guide : Comment faire des recherches (jw.org)", jwSearchUrl("faire des recherches Index Perspicace"))
            )
        ),
        StudyMaterialEntry(
            id = "tool_idx_4",
            section = StudyCatalogSection.INSIGHT_INDEX,
            groupLabel = "Prédication & défense de la foi",
            bookTags = listOf("Index", "Perspicace", "Recherche de Dieu"),
            title = "Préparer des réponses bibliques avec tact (Index + Recherche de Dieu)",
            materials = "Index : rubriques « Prédication », « Croyances (expliquer ses) », « Évolution / Création », « Souffrances » ; Recherche de Dieu",
            studyPlan = "① Sélectionner une objection ou question fréquente rencontrée dans le territoire ou à l'école/travail. ② Examiner les arguments bibliques et historiques dans l'Index et Recherche de Dieu. ③ Appliquer : s'exercer en jeu de rôle (2 minutes) à répondre avec douceur et respect (1 Pi 3:15).",
            sourceUrl = URL_INDEX,
            extraLinks = listOf(
                StudyResourceLink("Index des publications — WOL", URL_INDEX),
                StudyResourceLink("L'humanité à la recherche de Dieu (jw.org)", URL_MANKIND_SEARCH),
                StudyResourceLink("Entrée : Création ou évolution (jw.org)", jwSearchUrl("Création ou évolution Bible")),
                StudyResourceLink("Entrée : Expliquer ses croyances (WOL)", wolSearchUrl("expliquer ses croyances tact"))
            )
        )
    )

    val ALL_ENTRIES: List<StudyMaterialEntry> =
        ISAIAH_ENTRIES + DANIEL_ENTRIES + RELIGIONS_ENTRIES + INSIGHT_INDEX_ENTRIES
}
