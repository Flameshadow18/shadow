package com.example.i18n

object BibleLocalization {

    private data class BookTranslation(
        val fr: String,
        val en: String,
        val es: String,
        val enSlug: String = en.lowercase().replace(" ", "-"),
        val esSlug: String = es.lowercase().replace(" ", "-")
    )

    private val BOOK_MAP: Map<String, BookTranslation> = listOf(
        BookTranslation("Genèse", "Genesis", "Génesis", "genesis", "genesis"),
        BookTranslation("Exode", "Exodus", "Éxodo", "exodus", "exodo"),
        BookTranslation("Lévitique", "Leviticus", "Levítico", "leviticus", "levitico"),
        BookTranslation("Nombres", "Numbers", "Números", "numbers", "numeros"),
        BookTranslation("Deutéronome", "Deuteronomy", "Deuteronomio", "deuteronomy", "deuteronomio"),
        BookTranslation("Josué", "Joshua", "Josué", "joshua", "josue"),
        BookTranslation("Juges", "Judges", "Jueces", "judges", "jueces"),
        BookTranslation("Ruth", "Ruth", "Rut", "ruth", "rut"),
        BookTranslation("1 Samuel", "1 Samuel", "1 Samuel", "1-samuel", "1-samuel"),
        BookTranslation("2 Samuel", "2 Samuel", "2 Samuel", "2-samuel", "2-samuel"),
        BookTranslation("1 Rois", "1 Kings", "1 Reyes", "1-kings", "1-reyes"),
        BookTranslation("2 Rois", "2 Kings", "2 Reyes", "2-kings", "2-reyes"),
        BookTranslation("1 Chroniques", "1 Chronicles", "1 Crónicas", "1-chronicles", "1-cronicas"),
        BookTranslation("2 Chroniques", "2 Chronicles", "2 Crónicas", "2-chronicles", "2-cronicas"),
        BookTranslation("Esdras", "Ezra", "Esdras", "ezra", "esdras"),
        BookTranslation("Néhémie", "Nehemiah", "Nehemías", "nehemiah", "nehemias"),
        BookTranslation("Esther", "Esther", "Ester", "esther", "ester"),
        BookTranslation("Job", "Job", "Job", "job", "job"),
        BookTranslation("Psaumes", "Psalms", "Salmos", "psalms", "salmos"),
        BookTranslation("Proverbes", "Proverbs", "Proverbios", "proverbs", "proverbios"),
        BookTranslation("Ecclésiaste", "Ecclesiastes", "Eclesiastés", "ecclesiastes", "eclesiastes"),
        BookTranslation("Chant de Salomon", "Song of Solomon", "El Cantar de los Cantares", "song-of-solomon", "el-cantar-de-los-cantares"),
        BookTranslation("Isaïe", "Isaiah", "Isaías", "isaiah", "isaias"),
        BookTranslation("Jérémie", "Jeremiah", "Jeremías", "jeremiah", "jeremias"),
        BookTranslation("Lamentations", "Lamentations", "Lamentaciones", "lamentations", "lamentaciones"),
        BookTranslation("Ézéchiel", "Ezekiel", "Ezequiel", "ezekiel", "ezequiel"),
        BookTranslation("Daniel", "Daniel", "Daniel", "daniel", "daniel"),
        BookTranslation("Osée", "Hosea", "Oseas", "hosea", "oseas"),
        BookTranslation("Joël", "Joel", "Joel", "joel", "joel"),
        BookTranslation("Amos", "Amos", "Amós", "amos", "amos"),
        BookTranslation("Abdias", "Obadiah", "Abdías", "obadiah", "abdias"),
        BookTranslation("Jonas", "Jonah", "Jonás", "jonah", "jonas"),
        BookTranslation("Abdias/Jonas", "Obadiah/Jonah", "Abdías/Jonás", "obadiah", "abdias"),
        BookTranslation("Michée", "Micah", "Miqueas", "micah", "miqueas"),
        BookTranslation("Nahum", "Nahum", "Nahúm", "nahum", "nahum"),
        BookTranslation("Habacuc", "Habakkuk", "Habacuc", "habakkuk", "habacuc"),
        BookTranslation("Nahum/Habacuc", "Nahum/Habakkuk", "Nahúm/Habacuc", "nahum", "nahum"),
        BookTranslation("Sophonie", "Zephaniah", "Sofonías", "zephaniah", "sofonias"),
        BookTranslation("Aggée", "Haggai", "Ageo", "haggai", "ageo"),
        BookTranslation("Sophonie/Aggée", "Zephaniah/Haggai", "Sofonías/Ageo", "zephaniah", "sofonias"),
        BookTranslation("Zacharie", "Zechariah", "Zacarías", "zechariah", "zacarias"),
        BookTranslation("Malachie", "Malachi", "Malaquías", "malachi", "malaquias"),
        BookTranslation("Matthieu", "Matthew", "Mateo", "matthew", "mateo"),
        BookTranslation("Marc", "Mark", "Marcos", "mark", "marcos"),
        BookTranslation("Luc", "Luke", "Lucas", "luke", "lucas"),
        BookTranslation("Jean", "John", "Juan", "john", "juan"),
        BookTranslation("Actes", "Acts", "Hechos", "acts", "hechos"),
        BookTranslation("Romains", "Romans", "Romanos", "romans", "romanos"),
        BookTranslation("1 Corinthiens", "1 Corinthians", "1 Corintios", "1-corinthians", "1-corintios"),
        BookTranslation("2 Corinthiens", "2 Corinthians", "2 Corintios", "2-corinthians", "2-corintios"),
        BookTranslation("Galates", "Galatians", "Gálatas", "galatians", "galatas"),
        BookTranslation("Éphésiens", "Ephesians", "Efesios", "ephesians", "efesios"),
        BookTranslation("Philippiens", "Philippians", "Filipenses", "philippians", "filipenses"),
        BookTranslation("Colossiens", "Colossians", "Colosenses", "colossians", "colosenses"),
        BookTranslation("1 Thessaloniciens", "1 Thessalonians", "1 Tesalonicenses", "1-thessalonians", "1-tesalonicenses"),
        BookTranslation("2 Thessaloniciens", "2 Thessalonians", "2 Tesalonicenses", "2-thessalonians", "2-tesalonicenses"),
        BookTranslation("1 Timothée", "1 Timothy", "1 Timoteo", "1-timothy", "1-timoteo"),
        BookTranslation("2 Timothée", "2 Timothy", "2 Timoteo", "2-timothy", "2-timoteo"),
        BookTranslation("Tite", "Titus", "Tito", "titus", "tito"),
        BookTranslation("Philémon", "Philemon", "Filemón", "philemon", "filemon"),
        BookTranslation("Tite/Philémon", "Titus/Philemon", "Tito/Filemón", "titus", "tito"),
        BookTranslation("Hébreux", "Hebrews", "Hebreos", "hebrews", "hebreos"),
        BookTranslation("Jacques", "James", "Santiago", "james", "santiago"),
        BookTranslation("1 Pierre", "1 Peter", "1 Pedro", "1-peter", "1-pedro"),
        BookTranslation("2 Pierre", "2 Peter", "2 Pedro", "2-peter", "2-pedro"),
        BookTranslation("1 Jean", "1 John", "1 Juan", "1-john", "1-juan"),
        BookTranslation("2 Jean", "2 John", "2 Juan", "2-john", "2-juan"),
        BookTranslation("3 Jean", "3 John", "3 Juan", "3-john", "3-juan"),
        BookTranslation("Jude", "Jude", "Judas", "jude", "judas"),
        BookTranslation("2 Jean/3 Jean/Jude", "2 John/3 John/Jude", "2 Juan/3 Juan/Judas", "2-john", "2-juan"),
        BookTranslation("Révélation", "Revelation", "Apocalipsis", "revelation", "apocalipsis")
    ).associateBy { it.fr }

    private val SECTION_MAP: Map<String, Pair<String, String>> = mapOf(
        "Écrits de Moïse" to ("Writings of Moses" to "Escritos de Moisés"),
        "Entrée d'Israël en Terre promise" to ("Israel Enters the Promised Land" to "Entrada de Israel en la Tierra Prometida"),
        "Période des rois d'Israël" to ("Period of Israel's Kings" to "Período de los reyes de Israel"),
        "Retour d'exil des Juifs" to ("Return of the Jews From Exile" to "Regreso de los judíos del exilio"),
        "Chants et paroles de sagesse" to ("Songs and Wise Sayings" to "Cánticos y proverbios sabios"),
        "Prophètes" to ("Prophets" to "Profetas"),
        "Vie et ministère de Jésus" to ("Jesus' Life and Ministry" to "Vida y ministerio de Jesús"),
        "Développement de l'assemblée chrétienne" to ("Growth of the Christian Congregation" to "Desarrollo de la congregación cristiana"),
        "Lettres de Paul" to ("Paul's Letters" to "Cartas de Pablo"),
        "Écrits des autres apôtres et disciples" to ("Writings by Other Apostles and Disciples" to "Escritos de otros apóstoles y discípulos")
    )

    private val THEMATIC_BUCKET_MAP: Map<String, Pair<String, String>> = mapOf(
        "Origines & Alliance de Dieu" to ("Origins & God's Covenant" to "Orígenes y Pacto de Dios"),
        "Vie & enseignements de Jésus" to ("Jesus' Life & Teachings" to "Vida y enseñanzas de Jesús"),
        "Prière, Sagesse & Réconfort" to ("Prayer, Wisdom & Comfort" to "Oración, Sabiduría y Consuelo"),
        "Foi & Histoire du peuple de Dieu" to ("Faith & History of God's People" to "Fe e Historia del pueblo de Dios"),
        "Vie chrétienne & Ministère" to ("Christian Living & Ministry" to "Vida cristiana y Ministerio"),
        "Prophéties & Promesses messianiques" to ("Prophecies & Messianic Promises" to "Profecías y Promesas mesiánicas"),
        "Espérance & Royaume à venir" to ("Hope & Coming Kingdom" to "Esperanza y Reino venidero")
    )

    fun translateBook(bookFr: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = bookFr.trim()
        if (lang == AppLanguage.FRENCH) return trimmed
        val entry = BOOK_MAP[trimmed] ?: return trimmed
        return when (lang) {
            AppLanguage.FRENCH -> trimmed
            AppLanguage.ENGLISH -> entry.en
            AppLanguage.SPANISH -> entry.es
        }
    }

    fun translateChapters(chaptersFr: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = chaptersFr.trim()
        return if (trimmed == "Livres entiers") {
            txt("Livres entiers", "Whole books", "Libros completos", lang)
        } else {
            trimmed
        }
    }

    fun translateSection(sectionFr: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        val trimmed = sectionFr.trim()
        if (lang == AppLanguage.FRENCH) return trimmed
        val pair = SECTION_MAP[trimmed] ?: return trimmed
        return when (lang) {
            AppLanguage.FRENCH -> trimmed
            AppLanguage.ENGLISH -> pair.first
            AppLanguage.SPANISH -> pair.second
        }
    }

    fun translateThemeGroupLabel(labelFr: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        if (lang == AppLanguage.FRENCH) return labelFr
        THEMATIC_BUCKET_MAP[labelFr]?.let { (en, es) ->
            return if (lang == AppLanguage.ENGLISH) en else es
        }
        if (labelFr.startsWith("Chronologie · ")) {
            val sec = labelFr.removePrefix("Chronologie · ")
            val prefix = txt("Chronologie", "Chronological", "Cronológico", lang)
            return "$prefix · ${translateSection(sec, lang)}"
        }
        if (labelFr.startsWith("Mix équilibré · ")) {
            val sec = labelFr.removePrefix("Mix équilibré · ")
            val prefix = txt("Mix équilibré", "Balanced mix", "Mix equilibrado", lang)
            return "$prefix · ${translateSection(sec, lang)}"
        }
        return translateSection(labelFr, lang)
    }

    fun bibleRootUrl(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (lang) {
        AppLanguage.FRENCH -> "https://www.jw.org/fr/bibliotheque/bible/nwt/livres/"
        AppLanguage.ENGLISH -> "https://www.jw.org/en/library/bible/nwt/books/"
        AppLanguage.SPANISH -> "https://www.jw.org/es/biblioteca/biblia/nwt/libros/"
    }

    fun bibleBookUrl(bookFr: String, lang: AppLanguage = LanguagePreferences.currentLanguage): String {
        if (lang == AppLanguage.FRENCH) return bibleRootUrl(lang)
        val cleanBook = bookFr.substringBefore("/").trim()
        val entry = BOOK_MAP[cleanBook] ?: BOOK_MAP[bookFr.trim()] ?: return bibleRootUrl(lang)
        return when (lang) {
            AppLanguage.ENGLISH -> "https://www.jw.org/en/library/bible/nwt/books/${entry.enSlug}/"
            AppLanguage.SPANISH -> "https://www.jw.org/es/biblioteca/biblia/nwt/libros/${entry.esSlug}/"
            AppLanguage.FRENCH -> bibleRootUrl(lang)
        }
    }
}
