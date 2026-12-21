package com.example.i18n

object StudyContentLocalization {

    private data class Tr(val en: String, val es: String)

    private val OBJECTIVES_MAP: Map<String, Tr> = mapOf(
        "Connaître Jéhovah" to Tr("Knowing Jehovah", "Conocer a Jehová"),
        "Mieux connaître Jéhovah" to Tr("Knowing Jehovah Better", "Conocer mejor a Jehová"),
        "Qualité chrétienne" to Tr("Christian Quality", "Cualidad cristiana"),
        "Vie de couple" to Tr("Couple Life", "Vida de pareja"),
        "Connaissances" to Tr("Bible Knowledge", "Conocimiento bíblico"),
        "Approfondir un sujet" to Tr("Deepen a Subject", "Profundizar un tema"),
        "Méditer et appliquer" to Tr("Meditate & Apply", "Meditar y aplicar"),
        "Vie spirituelle" to Tr("Spiritual Life", "Vida espiritual"),
        "Amitiés" to Tr("Friendships", "Amistades"),
        "Objectifs personnels" to Tr("Personal Goals", "Metas personales"),
        "Sérénité" to Tr("Peace of Mind", "Serenidad"),
        "Ministère" to Tr("Ministry", "Ministerio"),
        "Vie pratique" to Tr("Practical Living", "Vida práctica"),
        "Tout-petits (< 6 ans)" to Tr("Toddlers (< 6 yrs)", "Pequeños (< 6 años)"),
        "Enfants (6-11 ans)" to Tr("Children (6-11 yrs)", "Niños (6-11 años)"),
        "Ados (12+ ans)" to Tr("Teens (12+ yrs)", "Jóvenes (12+ años)"),
        "Vie de famille" to Tr("Family Life", "Vida de familia"),
        "Personnages bibliques" to Tr("Bible Characters", "Personajes bíblicos"),
        "Création" to Tr("Creation", "Creación"),
        "Prophéties" to Tr("Prophecies", "Profecías"),
        "Recherches jw.org" to Tr("jw.org Research", "Investigación jw.org"),
        "Recherche de vérité" to Tr("Search for Truth", "Búsqueda de la verdad"),
        "Espérance" to Tr("Hope", "Esperanza"),
        "Célibataire" to Tr("Single", "Soltero/a"),
        "Couple seul" to Tr("Couple", "Pareja sin hijos"),
        "Étude de Dieu" to Tr("Study of God", "Estudio de Dios"),
        "Vie de famille & Couple" to Tr("Family & Couple Life", "Familia y Pareja"),
        "Vie chrétienne & Épreuves" to Tr("Christian Living & Trials", "Vida cristiana y Pruebas")
    )

    private val THEMES_MAP: Map<String, Tr> = mapOf(
        // Family & Personal monthly templates
        "Jéhovah, notre Père et notre ami" to Tr("Jehovah, Our Father and Friend", "Jehová, nuestro Padre y Amigo"),
        "La persévérance et la régularité" to Tr("Perseverance and Consistency", "La perseverancia y la constancia"),
        "Mettre en place une routine spirituelle à deux" to Tr("Building a Spiritual Routine Together", "Establecer una rutina espiritual en pareja"),
        "Bien utiliser la Bibliothèque en ligne et JW Library" to Tr("Using Watchtower Online Library and JW Library Well", "Usar bien la Biblioteca en Línea y JW Library"),
        "Jéhovah, le Dieu heureux" to Tr("Jehovah, the Happy God", "Jehová, el Dios feliz"),
        "La joie" to Tr("Joy", "El gozo"),
        "Un geste spontané pour son conjoint" to Tr("A Thoughtful Gesture for Your Spouse", "Un detalle espontáneo para el cónyuge"),
        "Prophéties sur le Messie accomplies en Jésus" to Tr("Messianic Prophecies Fulfilled in Jesus", "Profecías sobre el Mesías cumplidas en Jesús"),
        "Ses noms et sa personnalité" to Tr("His Names and Personality", "Sus nombres y su personalidad"),
        "L’amour" to Tr("Love", "El amor"),
        "L'amour" to Tr("Love", "El amor"),
        "Fixer des objectifs spirituels pour l’année" to Tr("Setting Spiritual Goals for the Year", "Fijar metas espirituales para el año"),
        "Vue d’ensemble de la Bible" to Tr("Overview of the Bible", "Panorama general de la Biblia"),
        "Comment Jéhovah montre son amour" to Tr("How Jehovah Shows His Love", "Cómo demuestra Jehová su amor"),
        "L’affection et la bonté" to Tr("Affection and Kindness", "El cariño y la bondad"),
        "Exprimer son appréciation à son conjoint" to Tr("Expressing Appreciation to Your Spouse", "Expresar aprecio al cónyuge"),
        "Le Cantique des cantiques" to Tr("The Song of Solomon", "El Cantar de los Cantares"),
        "Sa miséricorde et la rançon" to Tr("His Mercy and the Ransom", "Su misericordia y el rescate"),
        "La reconnaissance" to Tr("Gratitude", "La gratitud"),
        "Se préparer ensemble au Mémorial" to Tr("Preparing Together for the Memorial", "Prepararse juntos para la Conmemoración"),
        "La dernière semaine de Jésus" to Tr("Jesus' Final Week on Earth", "La última semana de Jesús"),
        "Jésus, reflet de son Père" to Tr("Jesus, Reflection of His Father", "Jesús, reflejo de su Padre"),
        "L’humilité" to Tr("Humility", "La humildad"),
        "Prendre des décisions en équipe" to Tr("Making Decisions as a Team", "Tomar decisiones en equipo"),
        "Les miracles de Jésus" to Tr("Jesus' Miracles", "Los milagros de Jesús"),
        "Jéhovah entend nos prières" to Tr("Jehovah Hears Our Prayers", "Jehová escucha nuestras oraciones"),
        "La douceur et la maîtrise de la langue" to Tr("Mildness and Controlling the Tongue", "La apacibilidad y el dominio de la lengua"),
        "Communication et désaccords" to Tr("Communication and Handling Disagreements", "Comunicación y desacuerdos"),
        "Le livre des Proverbes" to Tr("The Book of Proverbs", "El libro de Proverbios"),
        "Un Dieu digne de confiance" to Tr("A Trustworthy God", "Un Dios digno de confianza"),
        "La foi et le courage" to Tr("Faith and Courage", "La fe y el valor"),
        "Prier ensemble à voix haute" to Tr("Praying Out Loud Together", "Orar juntos en voz alta"),
        "Les personnages de foi" to Tr("Examples of Faith", "Personajes de fe"),
        "Sa sagesse dans la création" to Tr("His Wisdom in Creation", "Su sabiduría en la creación"),
        "L’émerveillement" to Tr("Sense of Wonder", "El asombro ante la creación"),
        "Sortie nature ou détente à deux" to Tr("Nature Outing or Relaxing Together", "Paseo en la naturaleza o descanso juntos"),
        "La création" to Tr("Creation", "La creación"),
        "Jéhovah pourvoit à nos besoins" to Tr("Jehovah Provides for Our Needs", "Jehová provee lo necesario"),
        "Le contentement et la générosité" to Tr("Contentment and Generosity", "El contentamiento y la generosidad"),
        "Faire un budget commun" to Tr("Creating a Shared Budget", "Hacer un presupuesto juntos"),
        "Le bon usage des biens" to Tr("Wise Use of Material Things", "El buen uso de los bienes"),
        "Jéhovah veut que tous soient sauvés" to Tr("Jehovah Desires All to Be Saved", "Jehová quiere que todos se salven"),
        "Le courage et le zèle" to Tr("Courage and Zeal", "El valor y el celo"),
        "Préparer le ministère à deux" to Tr("Preparing for the Ministry Together", "Preparar el ministerio juntos"),
        "Catastrophes : se préparer (sac de survie, directives anticipées)" to Tr(
            "Disaster Preparedness (Go Bag, Advance Medical Directive)",
            "Desastres: prepararse (mochila de emergencia, directrices médicas)"
        ),
        "Jéhovah soutient ses serviteurs" to Tr("Jehovah Sustains His Servants", "Jehová sostiene a sus siervos"),
        "L’endurance (Job)" to Tr("Endurance (Job)", "El aguante (Job)"),
        "Se soutenir dans les épreuves" to Tr("Supporting One Another in Trials", "Apoyarse mutuamente en las pruebas"),
        "Joseph et Job" to Tr("Joseph and Job", "José y Job"),
        "Jéhovah tient ses promesses" to Tr("Jehovah Keeps His Promises", "Jehová cumple sus promesas"),
        "L’hospitalité" to Tr("Hospitality", "La hospitalidad"),
        "Une lettre de remerciement à l’autre" to Tr("Writing a Thank-You Letter to Your Spouse", "Escribir una carta de agradecimiento al cónyuge"),
        "Prophéties accomplies (Daniel)" to Tr("Fulfilled Prophecies (Daniel)", "Profecías cumplidas (Daniel)"),
        "Son projet pour l’avenir" to Tr("His Purpose for the Future", "Su propósito para el futuro"),
        "L’espérance et la paix" to Tr("Hope and Peace", "La esperanza y la paz"),
        "Bilan de l’année et objectifs de couple" to Tr("Year Review and Couple Goals", "Balance del año y metas en pareja"),
        "Quiz de révision biblique" to Tr("Bible Review Quiz", "Cuestionario de repaso bíblico"),
        // Personal specific
        "Les noms et titres de Jéhovah" to Tr("Jehovah's Names and Titles", "Los nombres y títulos de Jehová"),
        "La régularité dans l’étude" to Tr("Consistency in Personal Study", "La constancia en el estudio personal"),
        "Apprendre à faire des recherches" to Tr("Learning How to Do Bible Research", "Aprender a investigar en la Biblia"),
        "Une prière personnelle plus profonde" to Tr("Deepening Personal Prayer", "Oraciones personales más profundas"),
        "Jéhovah, le Créateur" to Tr("Jehovah the Creator", "Jehová, el Creador"),
        "La gratitude" to Tr("Gratitude", "La gratitud"),
        "Les prophéties sur le Messie" to Tr("Messianic Prophecies", "Las profecías sobre el Mesías"),
        "Méditer sur un texte" to Tr("Meditating on a Bible Passage", "Meditar en un texto bíblico"),
        "La personnalité de Jéhovah" to Tr("Jehovah's Personality", "La personalidad de Jehová"),
        "L’amour du prochain" to Tr("Love of Neighbor", "El amor al prójimo"),
        "Le plan de Dieu pour la terre" to Tr("God's Purpose for the Earth", "El propósito de Dios para la Tierra"),
        "Mes objectifs spirituels de l’année" to Tr("My Spiritual Goals for the Year", "Mis metas espirituales del año"),
        "La justice de Jéhovah" to Tr("Jehovah's Justice", "La justicia de Jehová"),
        "La bonté" to Tr("Goodness & Kindness", "La bondad"),
        "La Bible est-elle fiable ?" to Tr("Can You Trust the Bible?", "¿Es confiable la Biblia?"),
        "Appliquer un principe biblique au travail ou à l’école" to Tr("Applying a Bible Principle at Work or School", "Aplicar un principio bíblico en el trabajo o escuela"),
        "La rançon, preuve de l’amour de Jéhovah" to Tr("The Ransom, Proof of Jehovah's Love", "El rescate, prueba del amor de Jehová"),
        "Jésus, notre modèle" to Tr("Jesus, Our Role Model", "Jesús, nuestro modelo"),
        "Le Sermon sur la montagne" to Tr("The Sermon on the Mount", "El Sermón del Monte"),
        "Mettre en pratique un conseil de Jésus" to Tr("Putting Jesus' Counsel Into Practice", "Poner en práctica un consejo de Jesús"),
        "Jéhovah, source de sagesse" to Tr("Jehovah, Source of Wisdom", "Jehová, fuente de sabiduría"),
        "La maîtrise de soi" to Tr("Self-Control", "El autodominio"),
        "Mieux gérer mon temps" to Tr("Managing My Time Wisely", "Administrar mejor mi tiempo"),
        "La foi en Jéhovah" to Tr("Faith in Jehovah", "La fe en Jehová"),
        "Le courage" to Tr("Courage", "El valor"),
        "Les hommes et femmes de foi" to Tr("Men and Women of Faith", "Hombres y mujeres de fe"),
        "Fortifier ma foi face au doute" to Tr("Strengthening My Faith Against Doubts", "Fortalecer mi fe ante las dudas"),
        "Les œuvres de Jéhovah" to Tr("Jehovah's Works", "Las obras de Jehová"),
        "Rechercher des preuves de la création" to Tr("Researching Evidence of Creation", "Buscar pruebas de la creación"),
        "Un moment dans la nature" to Tr("Spending Time in Nature", "Un momento en la naturaleza"),
        "Jéhovah pourvoit" to Tr("Jehovah Provides", "Jehová provee"),
        "Le contentement" to Tr("Contentment", "El contentamiento"),
        "Les principes bibliques sur l’argent" to Tr("Bible Principles About Money", "Principios bíblicos sobre el dinero"),
        "Simplifier ma vie" to Tr("Simplifying My Life", "Simplificar mi vida"),
        "Le zèle" to Tr("Zeal", "El celo"),
        "Mieux enseigner la Bible" to Tr("Becoming a Better Bible Teacher", "Enseñar mejor la Biblia"),
        "Jéhovah, notre soutien" to Tr("Jehovah, Our Helper", "Jehová, nuestro apoyo"),
        "L’endurance" to Tr("Endurance", "El aguante"),
        "Job et Joseph" to Tr("Job and Joseph", "Job y José"),
        "Mon plan face à l’anxiété" to Tr("My Plan for Coping With Anxiety", "Mi plan frente a la ansiedad"),
        "Prophéties accomplies" to Tr("Fulfilled Prophecies", "Profecías cumplidas"),
        "Écrire mes remerciements à Jéhovah" to Tr("Writing My Thanks to Jehovah", "Escribir mi gratitud a Jehová"),
        "L’avenir selon Jéhovah" to Tr("The Future According to Jehovah", "El futuro según Jehová"),
        "L’espérance" to Tr("Hope", "La esperanza"),
        "Ce que j’ai appris cette année" to Tr("What I Learned This Year", "Lo que aprendí este año"),
        "Mes objectifs pour l’année suivante" to Tr("My Goals for Next Year", "Mis metas para el próximo año"),
        // Adapted Week 3 themes
        "Mettre à profit sa liberté au service de Jéhovah" to Tr("Using Singleness to Serve Jehovah", "Aprovechar la soltería al servicio de Jehová"),
        "Cultiver des amitiés spirituelles solides dans l'assemblée" to Tr("Building Strong Spiritual Friendships", "Cultivar amistades espirituales sólidas"),
        "Fixer mes objectifs spirituels et mon emploi du temps" to Tr("Setting Spiritual Goals and Schedule", "Fijar mis metas espirituales y horario"),
        "Vaincre la solitude en restant proche de Jéhovah" to Tr("Overcoming Loneliness by Drawing Close to Jehovah", "Vencer la soledad acercándose a Jehová"),
        "Élargir mon ministère et goûter à la joie de donner" to Tr("Expanding My Ministry and the Joy of Giving", "Ampliar mi ministerio y el gozo de dar"),
        "Gérer mon foyer et mes finances avec sagesse" to Tr("Managing My Home and Finances Wisely", "Administrar mi hogar y finanzas con sabiduría"),
        "Découvrir Jéhovah par la création (vidéos & dessins)" to Tr("Discovering Jehovah Through Creation (Videos & Drawing)", "Descubrir a Jehová mediante la creación (videos y dibujos)"),
        "Apprendre à prier avec ses propres mots chaque soir" to Tr("Learning to Pray in Your Own Words Each Night", "Aprender a orar con tus propias palabras cada noche"),
        "Histoires bibliques animées : Noé, David et Daniel" to Tr("Animated Bible Stories: Noah, David, and Daniel", "Historias bíblicas animadas: Noé, David y Daniel"),
        "Être obéissant, poli et reconnaissant comme Jésus enfant" to Tr("Being Obedient, Polite, and Thankful Like Young Jesus", "Ser obediente, amable y agradecido como el niño Jesús"),
        "Faire preuve de courage à l'école comme jeune Daniel" to Tr("Showing Courage at School Like Young Daniel", "Mostrar valor en la escuela como el joven Daniel"),
        "Ateliers ludiques : mimer des récits bibliques en famille" to Tr("Fun Workshops: Acting Out Bible Stories Together", "Talleres divertidos: dramatizar relatos bíblicos en familia"),
        "Bien utiliser son temps entre devoirs, jeux et prière" to Tr("Balancing Homework, Play, and Prayer Wisely", "Usar bien el tiempo entre tareas, juegos y oración"),
        "Choisir de bons amis et être gentil envers tous" to Tr("Choosing Good Friends and Being Kind to Everyone", "Elegir buenos amigos y ser amable con todos"),
        "Gérer les réseaux sociaux, écrans et pression des camarades" to Tr("Handling Social Media, Screens, and Peer Pressure", "Manejar redes sociales, pantallas y presión de grupo"),
        "Bâtir sa foi personnelle et savoir défendre ses croyances" to Tr("Building Personal Faith and Explaining Your Beliefs", "Edificar fe personal y saber defender tus creencias"),
        "Préparer son avenir spirituel et ses objectifs de jeune" to Tr("Planning Your Spiritual Future and Youth Goals", "Preparar tu futuro espiritual y metas de joven"),
        "Communiquer ouvertement avec ses parents sur ses défis" to Tr("Talking Openly With Parents About Challenges", "Comunicar abiertamente con los padres sobre tus retos"),
        "Transmettre l'amour de la Bible avec joie en famille" to Tr("Sharing a Joyful Love for the Bible as a Family", "Transmitir el amor por la Biblia con gozo en familia"),
        "Fixer des règles claires et bienveillantes pour les écrans" to Tr("Setting Clear, Kind Guidelines for Screen Time", "Fijar reglas claras y amables para las pantallas"),
        "Préparer les réunions et la prédication ensemble" to Tr("Preparing Meetings and Ministry Together", "Preparar las reuniones y la predicación juntos"),
        "Soirée de gratitude : remercier Jéhovah en famille" to Tr("Gratitude Evening: Thanking Jehovah as a Family", "Noche de gratitud: dar gracias a Jehová en familia"),
        "Ruth, Esther et David : fidélité dans les choix" to Tr("Ruth, Esther, and David: Loyalty in Choices", "Rut, Ester y David: lealtad en las decisiones"),
        "Observer la création pour renforcer notre confiance" to Tr("Observing Creation to Strengthen Our Trust", "Observar la creación para fortalecer nuestra confianza"),
        "Les prophéties de Daniel et l'avenir du Royaume" to Tr("Daniel's Prophecies and the Kingdom's Future", "Las profecías de Daniel y el futuro del Reino"),
        "Préparer ensemble des réponses et présentations bibliques" to Tr("Preparing Comments and Bible Presentations Together", "Preparar juntos comentarios y presentaciones bíblicas"),
        "Simplifier le quotidien et garder la paix intérieure" to Tr("Simplifying Daily Life and Keeping Inner Peace", "Simplificar la vida diaria y guardar paz interior"),
        "Explorer un sujet biblique passionnant avec les outils d'étude" to Tr("Exploring an Exciting Bible Topic With Study Tools", "Explorar un tema bíblico fascinante con herramientas de estudio"),
        // FamilyProgramTailor core ideas & popular catalog titles
        "Les noms et qualités de Jéhovah dans les Psaumes" to Tr("Jehovah's Names and Qualities in the Psalms", "Los nombres y cualidades de Jehová en los Salmos"),
        "Imiter le courage de Daniel et de ses compagnons" to Tr("Imitating the Courage of Daniel and His Companions", "Imitar el valor de Daniel y sus compañeros"),
        "Observer la création pour fortifier notre foi" to Tr("Observing Creation to Strengthen Our Faith", "Observar la creación para fortalecer la fe"),
        "Cultiver la douceur et l'écoute bienveillante" to Tr("Cultivating Mildness and Kind Listening", "Cultivar la apacibilidad y saber escuchar"),
        "Le monde nouveau et les promesses du Royaume" to Tr("The New World and Kingdom Promises", "El nuevo mundo y las promesas del Reino"),
        "La foi de Ruth, d'Esther et d'Abigaïl" to Tr("The Faith of Ruth, Esther, and Abigail", "La fe de Rut, Ester y Abigail"),
        "Préparer nos présentations et réponses aux réunions" to Tr("Preparing Meeting Comments and Ministry Presentations", "Preparar comentarios y presentaciones bíblicas"),
        "Comment la Bible répond à l'anxiété quotidienne" to Tr("How the Bible Helps With Daily Anxiety", "Cómo responde la Biblia a la ansiedad diaria"),
        "Marcher ensemble avec Dieu" to Tr("Walking Together With God", "Andar juntos con Dios"),
        "Prier ensemble" to Tr("Praying Together", "Orar juntos"),
        "Loyauté et soutien mutuel" to Tr("Loyalty and Mutual Support", "Lealtad y apoyo mutuo"),
        "Rôle de l'épouse et du mari" to Tr("Role of Wife and Husband", "Papel de la esposa y el esposo"),
        "Prudence et tact en cas de désaccord" to Tr("Prudence and Tact During Disagreements", "Prudencia y tacto ante desacuerdos"),
        "Pardonner" to Tr("Forgiving", "Perdonar"),
        "Protéger la famille spirituellement" to Tr("Protecting the Family Spiritually", "Proteger espiritualmente a la familia"),
        "Prendre des décisions ensemble" to Tr("Making Decisions Together", "Tomar decisiones juntos"),
        "Une vie de couple irréprochable" to Tr("A Blameless Marriage Life", "Una vida de pareja irreprochable"),
        "Protéger le mariage de la tentation" to Tr("Protecting Marriage From Temptation", "Proteger el matrimonio de la tentación"),
        "Argent, contentement, travail" to Tr("Money, Contentment, Work", "Dinero, contentamiento, trabajo"),
        "Épreuves, deuil, vieillissement" to Tr("Trials, Grief, Aging", "Pruebas, duelo, envejecimiento"),
        "Servir ensemble" to Tr("Serving Together", "Servir juntos"),
        "Hénoch, l'ami de Dieu" to Tr("Enoch, God's Friend", "Enoc, amigo de Dios"),
        "Noé, celui qui a obéi" to Tr("Noah, the One Who Obeyed", "Noé, el que obedeció"),
        "David et le géant" to Tr("David and the Giant", "David y el gigante"),
        "Daniel dit non" to Tr("Daniel Says No", "Daniel dice no"),
        "Les trois Hébreux" to Tr("The Three Hebrews", "Los tres hebreos"),
        "Joseph refuse de mal agir" to Tr("Joseph Refuses to Do Wrong", "José se niega a obrar mal"),
        "Samuel, un garçon au service de Jéhovah" to Tr("Samuel, a Boy Serving Jehovah", "Samuel, un niño al servicio de Jehová"),
        "La petite esclave qui a parlé de Dieu" to Tr("The Little Servant Girl Who Spoke About God", "La niña esclava que habló de Dios"),
        "Les femmes qui ont sauvé Moïse bébé" to Tr("The Women Who Saved Baby Moses", "Las mujeres que salvaron al bebé Moisés"),
        "Esther protège son peuple" to Tr("Esther Protects Her People", "Ester protege a su pueblo"),
        "Marc, un jeune qui a repris le dessus" to Tr("Mark, a Young Man Who Bounced Back", "Marcos, un joven que se recuperó"),
        "Obéir à Jéhovah et à ses parents" to Tr("Obeying Jehovah and Parents", "Obedecer a Jehová y a los padres"),
        "Dire la vérité" to Tr("Telling the Truth", "Decir la verdad"),
        "Bien choisir ses amis" to Tr("Choosing Friends Wisely", "Elegir bien a los amigos"),
        "Prier avec confiance" to Tr("Praying With Confidence", "Orar con confianza"),
        "Pardonner et réparer" to Tr("Forgiving and Making Peace", "Perdonar y hacer las paces"),
        "Le nom de Dieu, notre trésor" to Tr("God's Name, Our Treasure", "El nombre de Dios, nuestro tesoro"),
        "Une grande famille unie" to Tr("One Big United Family", "Una gran familia unida"),
        "Ce que nous attendons" to Tr("What We Look Forward To", "Lo que esperamos con anhelo"),
        "Résister à la pression des camarades" to Tr("Resisting Peer Pressure", "Resistir la presión de grupo"),
        "Écrans et divertissements" to Tr("Screens and Entertainment", "Pantallas y entretenimiento"),
        "Doutes et foi" to Tr("Doubts and Faith", "Dudas y fe"),
        "Prendre de bonnes décisions" to Tr("Making Good Decisions", "Tomar buenas decisiones"),
        "Étudier la Bible" to Tr("Studying the Bible", "Estudiar la Biblia"),
        "Dépasser un échec ou une honte" to Tr("Overcoming Failure or Shame", "Superar un fracaso o vergüenza"),
        "Assumer ses convictions à l'école" to Tr("Standing Up for Your Faith at School", "Mantener tus convicciones en la escuela"),
        "Objectifs spirituels" to Tr("Spiritual Goals", "Metas espirituales"),
        "Introduction" to Tr("Introduction", "Introducción"),
        "Se distinguer" to Tr("Standing Out as Different", "Ser diferente"),
        "Obéir quand c'est difficile" to Tr("Obeying When It Is Hard", "Obedecer cuando es difícil"),
        "Choisir Jéhovah" to Tr("Choosing Jehovah", "Elegir a Jehová"),
        "Fidélité dans la faiblesse" to Tr("Faithfulness Despite Weakness", "Fidelidad en la debilidad"),
        "Conscience et correction" to Tr("Conscience and Discipline", "Conciencia y corrección"),
        "Foi sous la pression" to Tr("Faith Under Pressure", "Fe bajo presión"),
        "Les débuts du christianisme" to Tr("Early Christianity", "Los inicios del cristianismo"),
        "Servir malgré tout" to Tr("Serving No Matter What", "Servir a pesar de todo"),
        "Les fondations de la foi" to Tr("Foundations of Faith", "Los cimientos de la fe"),
        "Loyauté et confiance en Dieu" to Tr("Loyalty and Trust in God", "Lealtad y confianza en Dios"),
        "Grandir, faire face aux déceptions" to Tr("Growing Up, Handling Disappointment", "Crecer y afrontar decepciones"),
        "Défendre le culte pur, patienter, être consolé" to Tr("Defending Pure Worship, Patience, Comfort", "Defender la adoración pura, paciencia y consuelo"),
        "Tirer leçon de ses erreurs, miséricorde" to Tr("Learning From Mistakes, Mercy", "Aprender de los errores, misericordia"),
        "Risquer sa vie, sagesse et courage" to Tr("Risking Life, Wisdom and Courage", "Arriesgar la vida, sabiduría y valor"),
        "La foi en famille et dans la douleur" to Tr("Faith in the Family and in Grief", "La fe en familia y ante el dolor"),
        "Crainte, doute, épreuve, pardon" to Tr("Fear, Doubt, Trial, Forgiveness", "Temor, duda, prueba, perdón"),
        "La vérité du Royaume" to Tr("Kingdom Truth", "La verdad del Reino"),
        "La prédication" to Tr("The Preaching Work", "La predicación"),
        "Les normes" to Tr("God's Standards", "Las normas de Dios"),
        "Les victoires" to Tr("Legal Victories", "Las victorias legales"),
        "L'instruction" to Tr("Divine Education", "La enseñanza divina"),
        "La solidarité" to Tr("Relief & Brotherhood", "Solidaridad y socorro"),
        "Les promesses" to Tr("Kingdom Promises", "Las promesas del Reino"),
        "Spiritualité" to Tr("Spirituality", "Espiritualidad"),
        "Conduite" to Tr("Christian Conduct", "Conducta cristiana"),
        "Difficultés" to Tr("Facing Challenges", "Afrontar dificultades"),
        "Un thème, un récit, un éclairage" to Tr("One Topic, One Account, Deeper Insight", "Un tema, un relato, un enfoque"),
        "Découragement" to Tr("Discouragement", "El desánimo"),
        "Crainte, peur" to Tr("Fear and Anxiety", "Temor y miedo"),
        "Doutes" to Tr("Doubts", "Las dudas"),
        "Déception" to Tr("Disappointment", "La decepción"),
        "Deuil, tristesse" to Tr("Grief and Sadness", "Duelo y tristeza"),
        "Culpabilité, repentir" to Tr("Guilt and Repentance", "Culpa y arrepentimiento"),
        "Rancœur, amertume" to Tr("Resentment and Bitterness", "Rencor y amargura"),
        "Persécution, opposition" to Tr("Persecution and Opposition", "Persecución y oposición"),
        "Vieillesse" to Tr("Old Age", "La vejez"),
        "Inquiétude" to Tr("Worry and Anxiety", "La preocupación"),
        // Isaiah / Daniel / Religions / Insight entries
        "Un père, des fils rebelles & la sainteté de Jéhovah" to Tr("A Father, Rebellious Sons & Jehovah's Holiness", "Un padre, hijos rebeldes y la santidad de Jehová"),
        "Confiance dans l'adversité & promesse du Prince de paix" to Tr("Trust in Adversity & Promise of the Prince of Peace", "Confianza en la adversidad y promesa del Príncipe de Paz"),
        "Le conseil de Jéhovah contre Babylone et les nations" to Tr("Jehovah's Counsel Against Babylon and the Nations", "El consejo de Jehová contra Babilonia y las naciones"),
        "Jéhovah est roi : la mort engloutie pour toujours" to Tr("Jehovah Has Become King: Death Swallowed Up Forever", "Jehová es Rey: la muerte devorada para siempre"),
        "Le Paradis rétabli : « Aucun habitant ne dira : Je suis malade »" to Tr("Paradise Restored: 'No Resident Will Say: I Am Sick'", "El Paraíso restaurado: 'Ningún residente dirá: Estoy enfermo'"),
        "La foi du roi Ézéchias face aux menaces de Sennakérib" to Tr("King Hezekiah's Faith Under Sennacherib's Threats", "La fe del rey Ezequías ante las amenazas de Senaquerib"),
        "« Consolez mon peuple » & grandeur du Créateur" to Tr("'Comfort My People' & the Creator's Greatness", "'Consuelen a mi pueblo' y la grandeza del Creador"),
        "« Vous êtes mes témoins ! » : le vrai Dieu prédit l'avenir" to Tr("'You Are My Witnesses!': The True God Foretells the Future", "'¡Ustedes son mis testigos!': el Dios verdadero predice el futuro"),
        "Cyrus annoncé par son nom & chute de la fausse religion" to Tr("Cyrus Named in Advance & Fall of False Religion", "Ciro anunciado por nombre y caída de la religión falsa"),
        "Le Serviteur messianique & l'alliance de paix" to Tr("The Messianic Servant & the Covenant of Peace", "El Siervo mesiánico y el pacto de paz"),
        "Une maison de prière pour tous & la lumière sur Sion" to Tr("A House of Prayer for All & Light Over Zion", "Una casa de oración para todos y luz sobre Sion"),
        "« Soyez joyeux pour toujours » : nouveaux cieux et nouvelle terre" to Tr("'Rejoice Forever': New Heavens and a New Earth", "'Regocíjense para siempre': nuevos cielos y nueva tierra"),
        "Authenticité du livre de Daniel & intégrité des jeunes exilés" to Tr("Authenticity of Daniel & Integrity of Young Exiles", "Autenticidad de Daniel e integridad de los jóvenes exiliados"),
        "La statue immense (Dn 2) : succession des empires et Royaume éternel" to Tr("The Immense Image (Dan 2): World Powers and Eternal Kingdom", "La imagen inmensa (Dan 2): sucesión de imperios y Reino eterno"),
        "La fournaise ardente & le mystère du grand arbre (7 temps)" to Tr("The Fiery Furnace & Mystery of the Great Tree (7 Times)", "El horno ardiente y el misterio del gran árbol (7 tiempos)"),
        "« Mené, Mené, Teqel et Parsîn » & Daniel dans la fosse aux lions" to Tr("'Mene, Mene, Tekel, Parsin' & Daniel in the Lions' Den", "'Mené, Mené, Tequel y Parsín' y Daniel en el foso de los leones"),
        "Les 4 bêtes, le Prince des princes & les 70 semaines prophétiques" to Tr("The 4 Beasts, Prince of Princes & the 70 Weeks Prophecy", "Las 4 bestias, Príncipe de príncipes y las 70 semanas"),
        "Les deux rois en conflit & la récompense promise à Daniel" to Tr("Two Rival Kings in Conflict & Daniel's Promised Reward", "Dos reyes en conflicto y la recompensa prometida a Daniel"),
        "Origines de la religion, mythologie, magie et spiritisme" to Tr("Origins of Religion, Mythology, Magic & Spiritism", "Orígenes de la religión, mitología, magia y espiritismo"),
        "Hindouisme et bouddhisme : karma, réincarnation & espérance biblique" to Tr("Hinduism & Buddhism: Karma, Reincarnation & Bible Hope", "Hinduismo y budismo: karma, reencarnación y esperanza bíblica"),
        "Taoïsme, confucianisme et shintō : sagesse, piété filiale & Création" to Tr("Taoism, Confucianism & Shinto: Wisdom, Filial Piety & Creation", "Taoísmo, confucianismo y sintoísmo: sabiduría y Creación"),
        "Judaïsme (Écriture et tradition) & Christianisme : Jésus le chemin" to Tr("Judaism (Scripture & Tradition) & Christianity: Jesus the Way", "Judaísmo (Escritura y tradición) y Cristianismo: Jesús el camino"),
        "Apostasie, islām & Réforme : l'histoire de la quête de vérité" to Tr("Apostasy, Islam & Reformation: History of the Search for Truth", "Apostasía, islam y Reforma: historia de la búsqueda de la verdad"),
        "Face à l'incroyance moderne : le retour au vrai Dieu et l'avenir" to Tr("Facing Modern Disbelief: Return to the True God & the Future", "Ante la incredulidad moderna: regreso al Dios verdadero"),
        "Personnages & lignées bibliques (biographies approfondies)" to Tr("Bible Characters & Lineages (In-Depth Biographies)", "Personajes y genealogías bíblicas (biografías)"),
        "Géographie biblique, cartes & archéologie (Jérusalem, Galilée, empires)" to Tr("Bible Geography, Maps & Archaeology", "Geografía bíblica, mapas y arqueología"),
        "Vie quotidienne en Israël : fêtes, métiers, poids, mesures & nature" to Tr("Daily Life in Israel: Festivals, Trades, Weights & Nature", "Vida diaria en Israel: fiestas, oficios, pesos y naturaleza"),
        "Notions doctrinales clés : Âme, Rançon, Royaume, Esprit saint, Alliance" to Tr("Key Doctrines: Soul, Ransom, Kingdom, Holy Spirit, Covenant", "Doctrinas clave: Alma, Rescate, Reino, Espíritu Santo, Pacto"),
        "Index par sujets : vie de famille, couple, jeunes & qualités chrétiennes" to Tr("Subject Index: Family, Marriage, Youth & Christian Qualities", "Índice temático: familia, pareja, jóvenes y cualidades"),
        "Index des versets bibliques : éclaircir un passage difficile" to Tr("Scripture Index: Clarifying Difficult Bible Passages", "Índice de textos bíblicos: aclarar pasajes difíciles"),
        "Atelier de recherche : croiser Bible, Étude perspicace et Index" to Tr("Research Workshop: Combining Bible, Insight & Index", "Taller de investigación: combinar Biblia, Perspicacia e Índice"),
        "Préparer des réponses bibliques avec tact (Index + Recherche de Dieu)" to Tr("Preparing Tactful Bible Answers (Index + Mankind's Search)", "Preparar respuestas bíblicas con tacto (Índice + Búsqueda de Dios)")
    )

    private val BIBLE_ABBR_REPLACEMENTS_EN = listOf(
        "Chant de Salomon" to "Song of Solomon",
        "Cantique des cantiques" to "Song of Solomon",
        "Outils d’étude de la Bible" to "Bible Study Tools",
        "Outils d'étude de la Bible" to "Bible Study Tools",
        "Lectures bibliques théâtrales" to "Dramatic Bible Readings",
        "Étude perspicace des Écritures" to "Insight on the Scriptures",
        "Étude perspicace" to "Insight",
        "Index des publications WOL" to "Watchtower Publications Index (WOL)",
        "Versets pour la vie chrétienne" to "Scriptures for Christian Living",
        "Imitez leur foi" to "Imitate Their Faith",
        "Réveillez-vous !" to "Awake!",
        "Évangiles" to "Gospels",
        "Proverbes" to "Proverbs",
        "Ecclésiaste" to "Ecclesiastes",
        "recherche jw.org : catastrophe, sac de secours, directives anticipées" to "jw.org search: disaster preparedness, go bag, advance medical directive",
        "Jacq " to "Jas ",
        "És " to "Isa ",
        "Éph " to "Eph ",
        "Héb " to "Heb ",
        "Rév " to "Rev ",
        "Gen " to "Gen ",
        "Ex " to "Ex ",
        "Deut " to "Deut ",
        "Jos " to "Josh ",
        "Jug " to "Judg ",
        "Mic " to "Mic ",
        "Mat " to "Matt ",
        "Luc " to "Luke ",
        "Jean " to "John ",
        "Actes " to "Acts ",
        "Rom " to "Rom ",
        "1 Co " to "1 Cor ",
        "2 Co " to "2 Cor ",
        "Gal " to "Gal ",
        "Phil " to "Phil ",
        "1 Th " to "1 Thess ",
        "2 Th " to "2 Thess ",
        "1 Tim " to "1 Tim ",
        "2 Tim " to "2 Tim ",
        "1 Pi " to "1 Pet ",
        "2 Pi " to "2 Pet ",
        "1 Pierre " to "1 Pet ",
        "1 Jean " to "1 John ",
        "Ecc " to "Eccl "
    )

    private val BIBLE_ABBR_REPLACEMENTS_ES = listOf(
        "Chant de Salomon" to "El Cantar de los Cantares",
        "Cantique des cantiques" to "El Cantar de los Cantares",
        "Outils d’étude de la Bible" to "Herramientas de estudio bíblico",
        "Outils d'étude de la Bible" to "Herramientas de estudio bíblico",
        "Lectures bibliques théâtrales" to "Lecturas bíblicas dramatizadas",
        "Étude perspicace des Écritures" to "Perspicacia para comprender las Escrituras",
        "Étude perspicace" to "Perspicacia",
        "Index des publications WOL" to "Índice de publicaciones WOL",
        "Versets pour la vie chrétienne" to "Textos bíblicos para la vida cristiana",
        "Imitez leur foi" to "Ejemplos de fe",
        "Réveillez-vous !" to "¡Despertad!",
        "Évangiles" to "Evangelios",
        "Proverbes" to "Proverbios",
        "Ecclésiaste" to "Eclesiastés",
        "recherche jw.org : catastrophe, sac de secours, directives anticipées" to "buscar en jw.org: desastres, mochila de emergencia, directrices médicas",
        "Jacq " to "Sant ",
        "És " to "Is ",
        "Éph " to "Ef ",
        "Héb " to "Heb ",
        "Rév " to "Apoc ",
        "Gen " to "Gén ",
        "Ex " to "Éx ",
        "Deut " to "Deut ",
        "Jos " to "Jos ",
        "Jug " to "Jue ",
        "Mic " to "Miq ",
        "Mat " to "Mat ",
        "Luc " to "Luc ",
        "Jean " to "Juan ",
        "Actes " to "Hech ",
        "Rom " to "Rom ",
        "1 Co " to "1 Cor ",
        "2 Co " to "2 Cor ",
        "Gal " to "Gál ",
        "Phil " to "Filip ",
        "1 Th " to "1 Tes ",
        "2 Th " to "2 Tes ",
        "1 Tim " to "1 Tim ",
        "2 Tim " to "2 Tim ",
        "1 Pi " to "1 Ped ",
        "2 Pi " to "2 Ped ",
        "1 Pierre " to "1 Ped ",
        "1 Jean " to "1 Juan ",
        "Ecc " to "Ecl "
    )

    fun translateObjective(raw: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = raw.trim()
        if (lang == AppLanguage.FRENCH) return trimmed
        OBJECTIVES_MAP[trimmed]?.let { tr ->
            return if (lang == AppLanguage.ENGLISH) tr.en else tr.es
        }
        return trimmed
    }

    fun translateTheme(raw: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = raw.trim()
        if (lang == AppLanguage.FRENCH) return trimmed
        THEMES_MAP[trimmed]?.let { tr ->
            return if (lang == AppLanguage.ENGLISH) tr.en else tr.es
        }
        return trimmed
    }

    fun translateReferences(raw: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = raw.trim()
        if (lang == AppLanguage.FRENCH || trimmed.isEmpty()) return trimmed
        var res = trimmed
        val replacements = if (lang == AppLanguage.ENGLISH) BIBLE_ABBR_REPLACEMENTS_EN else BIBLE_ABBR_REPLACEMENTS_ES
        replacements.forEach { (from, to) ->
            res = res.replace(from, to)
        }
        if (res.contains("Mariage") || res.contains("Objectifs")) {
            res = when (lang) {
                AppLanguage.ENGLISH -> res.replace("« Mariage »", "“Marriage”").replace("« Objectifs »", "“Goals”")
                AppLanguage.SPANISH -> res.replace("« Mariage »", "«Matrimonio»").replace("« Objectifs »", "«Metas»")
                AppLanguage.FRENCH -> res
            }
        }
        if (res.contains("articles étudiés")) {
            res = when (lang) {
                AppLanguage.ENGLISH -> res.replace("articles étudiés", "studied articles")
                AppLanguage.SPANISH -> res.replace("articles étudiés", "artículos estudiados")
                AppLanguage.FRENCH -> res
            }
        }
        return res
    }

    fun translateGroupLabel(raw: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = raw.trim()
        if (lang == AppLanguage.FRENCH) return trimmed
        return when (trimmed) {
            "Vie spirituelle à deux" -> txt(trimmed, "Spiritual Life Together", "Vida espiritual juntos", lang)
            "Prière" -> txt(trimmed, "Prayer", "Oración", lang)
            "Soutien mutuel" -> txt(trimmed, "Mutual Support", "Apoyo mutuo", lang)
            "Mariage" -> txt(trimmed, "Marriage", "Matrimonio", lang)
            "Communication" -> txt(trimmed, "Communication", "Comunicación", lang)
            "Qualités" -> txt(trimmed, "Qualities", "Cualidades", lang)
            "Protection du foyer" -> txt(trimmed, "Protecting the Home", "Protección del hogar", lang)
            "Décisions" -> txt(trimmed, "Decisions", "Decisiones", lang)
            "Fidélité" -> txt(trimmed, "Loyalty", "Fidelidad", lang)
            "Vie pratique" -> txt(trimmed, "Practical Life", "Vida práctica", lang)
            "Épreuves" -> txt(trimmed, "Trials", "Pruebas", lang)
            "Ministère" -> txt(trimmed, "Ministry", "Ministerio", lang)
            "Courage" -> txt(trimmed, "Courage", "Valor", lang)
            "Foi des jeunes" -> txt(trimmed, "Young People's Faith", "Fe de los jóvenes", lang)
            "Royaume" -> txt(trimmed, "God's Kingdom", "El Reino", lang)
            "Ados (12+ ans)" -> txt(trimmed, "Teens (12+ yrs)", "Jóvenes (12+ años)", lang)
            "Marche" -> txt(trimmed, "Walk With God", "Anda con Dios", lang)
            "Foi" -> txt(trimmed, "Imitate Their Faith", "Ejemplos de fe", lang)
            "Versets" -> txt(trimmed, "Scriptures", "Textos bíblicos", lang)
            "Croisé" -> txt(trimmed, "Cross-Reference", "Estudio combinado", lang)
            "Réconfort & persévérance" -> txt(trimmed, "Comfort & Perseverance", "Consuelo y perseverancia", lang)
            "Courage & sérénité" -> txt(trimmed, "Courage & Calm", "Valor y serenidad", lang)
            "Affermir sa foi" -> txt(trimmed, "Strengthening Faith", "Fortalecer la fe", lang)
            "Espérance" -> txt(trimmed, "Hope", "Esperanza", lang)
            "Consolation" -> txt(trimmed, "Comfort", "Consuelo", lang)
            "Miséricorde" -> txt(trimmed, "Mercy", "Misericordia", lang)
            "Paix & pardon" -> txt(trimmed, "Peace & Forgiveness", "Paz y perdón", lang)
            "Endurance" -> txt(trimmed, "Endurance", "Aguante", lang)
            "Zèle" -> txt(trimmed, "Zeal", "Celo", lang)
            "Sérénité" -> txt(trimmed, "Peace of Mind", "Serenidad", lang)
            "Étude perspicace" -> txt(trimmed, "Insight on the Scriptures", "Perspicacia", lang)
            "Index des publications" -> txt(trimmed, "Publications Index", "Índice de publicaciones", lang)
            "Méthode combinée" -> txt(trimmed, "Combined Method", "Método combinado", lang)
            "Prédication & défense de la foi" -> txt(trimmed, "Preaching & Defending Faith", "Predicación y defensa de la fe", lang)
            "Ajouté · Agent jw.org" -> txt(trimmed, "Added · jw.org Agent", "Añadido · Agente jw.org", lang)
            "Ajouté par l'agent" -> txt(trimmed, "Added by Agent", "Añadido por el agente", lang)
            else -> trimmed
                .replace("Isaïe", txt("Isaïe", "Isaiah", "Isaías", lang))
                .replace("Recherche de Dieu", txt("Recherche de Dieu", "Mankind's Search", "Búsqueda de Dios", lang))
                .replace("ch.", txt("ch.", "ch.", "cap.", lang))
        }
    }

    fun translateMaterials(raw: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = raw.trim()
        if (lang == AppLanguage.FRENCH || trimmed.isBlank()) return trimmed
        var res = translateReferences(trimmed, lang)
        res = when (lang) {
            AppLanguage.ENGLISH -> res
                .replace("Marche courageusement avec Dieu", "Walk Courageously With God")
                .replace("Marche :", "Walk:")
                .replace("Marche ", "Walk ")
                .replace("Foi :", "Faith:")
                .replace("Foi ", "Faith ")
                .replace("Royaume ", "Kingdom ")
                .replace("Versets :", "Scriptures:")
                .replace("Versets ", "Scriptures ")
                .replace("Recherche de Dieu", "Mankind's Search for God")
                .replace("Isaïe II", "Isaiah's Prophecy II")
                .replace("Isaïe I", "Isaiah's Prophecy I")
                .replace("Index :", "Index:")
                .replace("rubriques", "topics")
                .replace("articles sur", "articles on")
                .replace("articles", "articles")
            AppLanguage.SPANISH -> res
                .replace("Marche courageusement avec Dieu", "Andemos con valentía con Dios")
                .replace("Marche :", "Anda:")
                .replace("Marche ", "Anda ")
                .replace("Foi :", "Ejemplos de fe:")
                .replace("Foi ", "Ejemplos de fe ")
                .replace("Royaume ", "El Reino ")
                .replace("Versets :", "Textos bíblicos:")
                .replace("Versets ", "Textos bíblicos ")
                .replace("Recherche de Dieu", "El hombre en busca de Dios")
                .replace("Isaïe II", "Las profecías de Isaías II")
                .replace("Isaïe I", "Las profecías de Isaías I")
                .replace("Index :", "Índice:")
                .replace("rubriques", "entradas")
                .replace("articles sur", "artículos sobre")
                .replace("articles", "artículos")
                .replace(" ch. ", " cap. ")
            AppLanguage.FRENCH -> res
        }
        return res
    }

    fun translateStudyPlan(raw: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = raw.trim()
        if (lang == AppLanguage.FRENCH || trimmed.isBlank()) return trimmed
        var res = translateReferences(trimmed, lang)
        res = when (lang) {
            AppLanguage.ENGLISH -> res
                .replace("① Lire intégralement l'article et ses versets cités", "① Read the full article and its cited scriptures")
                .replace("② Examiner les leçons doctrinales et pratiques dans Insight / Index WOL.", "② Examine doctrinal and practical lessons using Insight / WOL Index.")
                .replace("③ Appliquer une résolution concrète cette semaine.", "③ Apply one concrete takeaway this week.")
                .replace("① Lire ", "① Read ")
                .replace("② Examiner :", "② Examine:")
                .replace("② Examiner ", "② Examine ")
                .replace("② Demander :", "② Ask:")
                .replace("③ Appliquer :", "③ Apply:")
                .replace("③ Activité :", "③ Activity:")
                .replace("Plan d'étude :", "Study plan:")
                .replace("Plan d'étude recommandé :", "Recommended study plan:")
                .replace("Durée recommandée :", "Recommended duration:")
                .replace("Source :", "Source:")
            AppLanguage.SPANISH -> res
                .replace("① Lire intégralement l'article et ses versets cités", "① Leer por completo el artículo y los textos citados")
                .replace("② Examiner les leçons doctrinales et pratiques dans Perspicacia / Index WOL.", "② Examinar las lecciones doctrinales y prácticas en Perspicacia / Índice WOL.")
                .replace("③ Appliquer une résolution concrète cette semaine.", "③ Aplicar una meta concreta esta semana.")
                .replace("① Lire ", "① Leer ")
                .replace("② Examiner :", "② Examinar:")
                .replace("② Examiner ", "② Examinar ")
                .replace("② Demander :", "② Preguntar:")
                .replace("③ Appliquer :", "③ Aplicar:")
                .replace("③ Activité :", "③ Actividad:")
                .replace("Plan d'étude :", "Plan de estudio:")
                .replace("Plan d'étude recommandé :", "Plan de estudio recomendado:")
                .replace("Durée recommandée :", "Duración recomendada:")
                .replace("Source :", "Fuente:")
            AppLanguage.FRENCH -> res
        }
        return res
    }

    fun translateBookTag(tagFr: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = tagFr.trim()
        if (lang == AppLanguage.FRENCH) return trimmed
        return when (trimmed) {
            "Marche" -> txt(trimmed, "Walk", "Anda", lang)
            "Foi" -> txt(trimmed, "Faith", "Fe", lang)
            "Royaume" -> txt(trimmed, "Kingdom", "Reino", lang)
            "Versets" -> txt(trimmed, "Scriptures", "Textos", lang)
            "Isaïe I" -> txt(trimmed, "Isaiah I", "Isaías I", lang)
            "Isaïe II" -> txt(trimmed, "Isaiah II", "Isaías II", lang)
            "Daniel" -> "Daniel"
            "Recherche de Dieu" -> txt(trimmed, "Search for God", "Busca de Dios", lang)
            "Perspicace" -> txt(trimmed, "Insight", "Perspicacia", lang)
            "Index" -> txt(trimmed, "Index", "Índice", lang)
            else -> trimmed
        }
    }

    fun translateCategoryLabel(raw: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = raw.trim()
        if (lang == AppLanguage.FRENCH) return trimmed
        if (trimmed.startsWith("Ajoutés (") && trimmed.endsWith(")")) {
            val inner = trimmed.removePrefix("Ajoutés (").removeSuffix(")")
            return "${txt("Ajoutés", "Added", "Añadidos", lang)} (${translateObjective(inner, lang)})"
        }
        if (trimmed.startsWith("jw.org · ")) {
            val inner = trimmed.removePrefix("jw.org · ")
            return "jw.org · ${translateObjective(inner, lang)}"
        }
        if (trimmed.contains(" · ")) {
            val parts = trimmed.split(" · ", limit = 2)
            return "${translateGroupLabel(parts[0], lang)} · ${translateGroupLabel(parts[1], lang)}"
        }
        return translateObjective(trimmed, lang)
    }

    fun translateBookSource(raw: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = raw.trim()
        if (lang == AppLanguage.FRENCH || trimmed.isBlank()) return trimmed
        return trimmed.split(",").joinToString(", ") { token ->
            translateBookTag(token.trim(), lang)
        }
    }
}
