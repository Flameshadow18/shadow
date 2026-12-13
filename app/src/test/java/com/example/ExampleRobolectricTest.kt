package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.BibleReadingDao
import com.example.data.local.BibleReadingSeedData
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionDao
import com.example.data.remote.JwOrgContentService
import com.example.data.repository.BibleReadingRepository
import com.example.data.repository.StudyProgramRepository
import com.example.ui.bible.BibleReadingViewModel
import com.example.ui.bible.ReadingDayStatus
import com.example.utils.NotesExportAndShareHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.unit.dp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var db: AppDatabase
  private lateinit var dao: BibleReadingDao
  private lateinit var studyDao: StudySessionDao
  private lateinit var testViewModelStore: androidx.lifecycle.ViewModelStore
  private lateinit var roomQueryExecutor: java.util.concurrent.ThreadPoolExecutor
  private var testVmCounter = 0

  private inline fun <reified T : androidx.lifecycle.ViewModel> createTestVm(
    crossinline create: () -> T
  ): T {
    val factory = object : androidx.lifecycle.ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <VM : androidx.lifecycle.ViewModel> create(modelClass: Class<VM>): VM = create() as VM
    }
    return androidx.lifecycle.ViewModelProvider(
      testViewModelStore,
      factory
    )["vm_${testVmCounter++}", T::class.java]
  }

  @Before
  fun createDb() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    testViewModelStore = androidx.lifecycle.ViewModelStore()
    roomQueryExecutor = java.util.concurrent.Executors.newFixedThreadPool(4)
      as java.util.concurrent.ThreadPoolExecutor
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .setQueryExecutor(roomQueryExecutor)
      .setTransactionExecutor(roomQueryExecutor)
      .build()
    dao = db.bibleReadingDao()
    studyDao = db.studySessionDao()
  }

  @After
  fun closeDb() {
    testViewModelStore.clear()
    val deadlineMs = System.currentTimeMillis() + 2_000L
    while (System.currentTimeMillis() < deadlineMs) {
      runCatching {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      }
      if (roomQueryExecutor.activeCount == 0 && roomQueryExecutor.queue.isEmpty()) {
        break
      }
      Thread.sleep(5)
    }
    roomQueryExecutor.shutdown()
    runCatching {
      roomQueryExecutor.awaitTermination(2, java.util.concurrent.TimeUnit.SECONDS)
    }
    db.close()
  }

  @Test
  fun testAppNameString() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Culte et Étude", appName)
  }

  @Test
  fun testRoomDatabaseSeedAndToggleCompleted() = runBlocking {
    assertEquals(0, dao.getReadingCount())

    dao.insertAll(BibleReadingSeedData.initialReadings)
    assertEquals(364, dao.getReadingCount())

    val readings = dao.getAllReadings().first()
    assertEquals(364, readings.size)
    val first = readings[0]
    assertEquals(1, first.id)
    assertEquals("Genèse", first.book)
    assertEquals("1-3", first.chapters)
    assertFalse(first.isCompleted)

    val now = System.currentTimeMillis()
    dao.setCompleted(first.id, true, now)

    val updatedFirst = dao.getReadingById(first.id).first()
    assertTrue(updatedFirst?.isCompleted == true)
    assertEquals(now, updatedFirst?.completedAt)

    val completedCount = dao.getCompletedCount().first()
    assertEquals(1, completedCount)

    dao.setCompleted(first.id, false, null)
    val resetFirst = dao.getReadingById(first.id).first()
    assertFalse(resetFirst?.isCompleted == true)
    assertEquals(0, dao.getCompletedCount().first())
  }

  @Test
  fun testBibleReminderManagerSchedulingAndCancel() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val reminderManager = com.example.reminder.BibleReminderManager(context)

    assertFalse(reminderManager.isReminderEnabled())

    reminderManager.scheduleDailyReminders(hour = 8, minute = 30, remind1HourBefore = true, remind30MinBefore = true)
    assertTrue(reminderManager.isReminderEnabled())
    assertEquals(8, reminderManager.getReminderHour())
    assertEquals(30, reminderManager.getReminderMinute())
    assertTrue(reminderManager.isRemind1HourBeforeEnabled())
    assertTrue(reminderManager.isRemind30MinBeforeEnabled())

    // Vérifier le calcul exact des déclenchements 1h avant (07h30) et 30min avant (08h00)
    val nowCal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.NOVEMBER, 14, 6, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val t1h = java.util.Calendar.getInstance().apply {
      timeInMillis = reminderManager.computeNextTriggerMillis(8, 30, com.example.reminder.BibleReminderManager.LEAD_1_HOUR, nowCal.timeInMillis)
    }
    assertEquals(7, t1h.get(java.util.Calendar.HOUR_OF_DAY))
    assertEquals(30, t1h.get(java.util.Calendar.MINUTE))

    val t30m = java.util.Calendar.getInstance().apply {
      timeInMillis = reminderManager.computeNextTriggerMillis(8, 30, com.example.reminder.BibleReminderManager.LEAD_30_MIN, nowCal.timeInMillis)
    }
    assertEquals(8, t30m.get(java.util.Calendar.HOUR_OF_DAY))
    assertEquals(0, t30m.get(java.util.Calendar.MINUTE))

    // Vérifier le passage de minuit (lecture à 00h15 -> 23h15 et 23h45)
    val lateEvening = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.NOVEMBER, 14, 22, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val midnight1h = java.util.Calendar.getInstance().apply {
      timeInMillis = reminderManager.computeNextTriggerMillis(0, 15, com.example.reminder.BibleReminderManager.LEAD_1_HOUR, lateEvening.timeInMillis)
    }
    assertEquals(23, midnight1h.get(java.util.Calendar.HOUR_OF_DAY))
    assertEquals(15, midnight1h.get(java.util.Calendar.MINUTE))

    val midnight30m = java.util.Calendar.getInstance().apply {
      timeInMillis = reminderManager.computeNextTriggerMillis(0, 15, com.example.reminder.BibleReminderManager.LEAD_30_MIN, lateEvening.timeInMillis)
    }
    assertEquals(23, midnight30m.get(java.util.Calendar.HOUR_OF_DAY))
    assertEquals(45, midnight30m.get(java.util.Calendar.MINUTE))

    reminderManager.cancelDailyReminder()
    assertFalse(reminderManager.isReminderEnabled())
  }

  @Test
  fun testStudyProgramOfflineCachingAndCopyToPersonal() = runBlocking {
    val studyRepo = StudyProgramRepository(studyDao)
    studyRepo.ensureHorizonSeeded()

    val familySessions = studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_FAMILY).first()
    val personalSessions = studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_PERSONAL).first()

    assertTrue(familySessions.size >= 56) // au moins 14 mois x 4 semaines
    assertTrue(personalSessions.size >= 56)

    val novFirst = familySessions.first { it.monthIndex == 0 && it.week == 1 }
    assertEquals("Jéhovah, notre Père et notre ami", novFirst.theme)

    studyRepo.updateChosenArticle(novFirst.id, "Tour de Garde — Proche de Jéhovah")
    studyRepo.updateNotes(novFirst.id, "Nous avons médité Psaume 25:14 ensemble.")
    studyRepo.toggleCompleted(novFirst)

    val updated = studyDao.getSessionById(novFirst.id)!!
    assertTrue(updated.isCompleted)
    assertEquals("Tour de Garde — Proche de Jéhovah", updated.chosenArticle)
    assertEquals("Nous avons médité Psaume 25:14 ensemble.", updated.notes)

    val copied = studyRepo.copyFamilyThemeToPersonalStudy(
      theme = updated.theme,
      references = updated.references,
      weekNumber = updated.week,
      monthIndex = updated.monthIndex
    )
    assertTrue(copied)
    val copiedPersonal = studyDao.getSessionById("${StudyProgramSeedData.PROFILE_PERSONAL}_0_1")!!
    assertEquals(updated.theme, copiedPersonal.theme)
    assertTrue(copiedPersonal.isCustomTheme)
  }

  @Test
  fun testJwOrgRssAndHtmlParsing() {
    val service = JwOrgContentService()
    val sampleRss = """
      <rss version="2.0">
        <channel>
          <item>
            <title>Comment renforcer la paix dans le couple</title>
            <link>https://www.jw.org/fr/bibliotheque/revues/paix-couple/</link>
            <description>Des principes bibliques pratiques pour la famille.</description>
            <pubDate>Mon, 02 Nov 2026 08:00:00 GMT</pubDate>
          </item>
        </channel>
      </rss>
    """.trimIndent()

    val rssItems = service.parseRssFeed(sampleRss, 1000L)
    assertEquals(1, rssItems.size)
    assertEquals("Comment renforcer la paix dans le couple", rssItems[0].title)
    assertEquals("family", rssItems[0].profileHint)

    val sampleHtml = """
      <html><body>
        <a href="/fr/bibliotheque/bible/nwt/livres/">Lire la Bible en ligne sur jw.org</a>
      </body></html>
    """.trimIndent()
    val htmlItems = service.parseJwOrgHtmlLinks(sampleHtml, 1000L)
    assertEquals(1, htmlItems.size)
    assertEquals("https://www.jw.org/fr/bibliotheque/bible/nwt/livres/", htmlItems[0].url)
  }

  @Test
  fun testNotesExportPdfAndTextGeneration() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    dao.insertAll(BibleReadingSeedData.initialReadings.take(2))
    dao.updateNotes(1, "Méditation sur la création (Genèse 1).", System.currentTimeMillis())

    val studyRepo = StudyProgramRepository(studyDao)
    studyRepo.ensureHorizonSeeded()
    val familyFirst = studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_FAMILY).first().first()
    studyRepo.updateNotes(familyFirst.id, "Discussion familiale sur la bonté de Jéhovah.")
    val personalFirst = studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_PERSONAL).first().first()
    studyRepo.updateNotes(personalFirst.id, "Application personnelle pour la prière.")

    val calNote = com.example.data.local.BibleCalendarNoteEntity(
      noteKey = com.example.data.local.BibleCalendarNoteEntity.chapterKey("Genèse 1"),
      targetType = com.example.data.local.BibleCalendarNoteEntity.TYPE_CHAPTER,
      dateIso = "2026-11-10",
      chapterLabel = "Genèse 1",
      content = "Note de calendrier sur Genèse 1."
    )
    val themeNote = com.example.data.local.ThemeMaterialNoteEntity(
      materialKey = "isa1_1#0",
      themeId = "isa1_1",
      themeTitle = "Un père, des fils rebelles & la sainteté de Jéhovah",
      materialIndex = 0,
      materialLabel = "Isaïe I — Chapitre 1",
      noteContent = "Réflexion personnelle sur la miséricorde divine."
    )

    val bibleNotes = dao.getAllReadings().first().filter { !it.notes.isNullOrBlank() }
    val familyNotes = studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_FAMILY).first().filter { it.notes.isNotBlank() }
    val personalNotes = studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_PERSONAL).first().filter { it.notes.isNotBlank() }

    val formatted = NotesExportAndShareHelper.buildFormattedNotesText(
      bibleNotes = bibleNotes,
      familyNotes = familyNotes,
      personalNotes = personalNotes,
      calendarNotes = listOf(calNote),
      themeMaterialNotes = listOf(themeNote)
    )
    assertTrue(formatted.contains("Méditation sur la création (Genèse 1)."))
    assertTrue(formatted.contains("Note de calendrier sur Genèse 1."))
    assertTrue(formatted.contains("Discussion familiale sur la bonté de Jéhovah."))
    assertTrue(formatted.contains("Application personnelle pour la prière."))
    assertTrue(formatted.contains("THÈMES & MATIÈRES - RÉFLEXIONS PERSONNELLES (1)"))
    assertTrue(formatted.contains("Isaïe I — Chapitre 1"))
    assertTrue(formatted.contains("Réflexion personnelle sur la miséricorde divine."))

    val txtFile = NotesExportAndShareHelper.createTextExportFile(
      context = context,
      bibleNotes = bibleNotes,
      familyNotes = familyNotes,
      personalNotes = personalNotes,
      calendarNotes = listOf(calNote),
      themeMaterialNotes = listOf(themeNote)
    )
    assertTrue(txtFile.exists())
    val txtContent = txtFile.readText()
    assertTrue(txtContent.contains("Méditation sur la création"))
    assertTrue(txtContent.contains("Réflexion personnelle sur la miséricorde divine."))

    val pdfFile = NotesExportAndShareHelper.createPdfExportFile(
      context = context,
      bibleNotes = bibleNotes,
      familyNotes = familyNotes,
      personalNotes = personalNotes,
      calendarNotes = listOf(calNote),
      themeMaterialNotes = listOf(themeNote)
    )
    assertTrue(pdfFile.exists())
    assertTrue(pdfFile.length() > 500)

    // Vérifier aussi l'écriture directe vers une URI (sauvegarde externe sur l'appareil)
    val customTxt = java.io.File(context.cacheDir, "backup_notes_test.txt")
    val customPdf = java.io.File(context.cacheDir, "backup_notes_test.pdf")
    val txtSaved = NotesExportAndShareHelper.writeTextExportToUri(
      context = context,
      targetUri = android.net.Uri.fromFile(customTxt),
      bibleNotes = bibleNotes,
      familyNotes = familyNotes,
      personalNotes = personalNotes,
      calendarNotes = listOf(calNote),
      themeMaterialNotes = listOf(themeNote)
    )
    val pdfSaved = NotesExportAndShareHelper.writePdfExportToUri(
      context = context,
      targetUri = android.net.Uri.fromFile(customPdf),
      bibleNotes = bibleNotes,
      familyNotes = familyNotes,
      personalNotes = personalNotes,
      calendarNotes = listOf(calNote),
      themeMaterialNotes = listOf(themeNote)
    )
    assertTrue(txtSaved && customTxt.exists() && customTxt.readText().contains("Réflexion personnelle sur la miséricorde divine."))
    assertTrue(pdfSaved && customPdf.exists() && customPdf.length() > 500)
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testCalendarStatusMarksPastUnreadAsMissedAndCompletedAsRead() = runBlocking {
    val testDispatcher = UnconfinedTestDispatcher()
    kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
    try {
      dao.insertAll(BibleReadingSeedData.initialReadings.take(10))
      dao.setCompleted(1, true, System.currentTimeMillis())

      val vm = createTestVm {
        BibleReadingViewModel(
          repository = BibleReadingRepository(dao),
          studyRepository = StudyProgramRepository(studyDao)
        )
      }
      // Vérifier que les statuts sont bien calculés sur les jours passés/présents/futurs
      val state = withTimeout(10_000L) {
        vm.uiState.first { !it.isLoading && it.allEnrichedItems.isNotEmpty() }
      }
      val day0 = state.allEnrichedItems.first { it.entity.id == 1 }
      val day1 = state.allEnrichedItems.first { it.entity.id == 2 }
      assertEquals(ReadingDayStatus.READ, day0.dayStatus)
      assertEquals(ReadingDayStatus.MISSED, day1.dayStatus)
      assertTrue(state.evolutionStats.missedCount >= 1)

      // Vérifier également le basculement dynamique vers 6 mois / Chronologique dans le ViewModel
      vm.updateBiblePlan(
        duration = com.example.data.local.BiblePlanDuration.SIX_MONTHS,
        order = com.example.data.local.BiblePlanOrder.CHRONOLOGICAL,
        startToday = false
      )
      val updatedState = withTimeout(10_000L) {
        vm.uiState.first {
          !it.isLoading &&
            it.planConfig.duration == com.example.data.local.BiblePlanDuration.SIX_MONTHS &&
            it.planConfig.order == com.example.data.local.BiblePlanOrder.CHRONOLOGICAL
        }
      }
      assertEquals(10, updatedState.allEnrichedItems.size)
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @Test
  fun testServiceProfileGoalsAndActivities() {
    val activities = com.example.data.remote.ServiceActivityType.entries.map { it.labelFr }
    assertEquals(listOf("Prédication", "CLH", "LDC", "Formation", "Autres"), activities)

    // Seuls pionniers permanents, spéciaux et missionnaires ont un objectif annuel (× 12)
    assertFalse(com.example.data.remote.ServiceProfile.PUBLISHER.hasAnnualGoal)
    assertEquals(0, com.example.data.remote.ServiceProfile.PUBLISHER.annualGoalHours)

    assertEquals(15, com.example.data.remote.ServiceProfile.AUX_15.monthlyGoalHours)
    assertFalse(com.example.data.remote.ServiceProfile.AUX_15.hasAnnualGoal)
    assertEquals(0, com.example.data.remote.ServiceProfile.AUX_15.annualGoalHours)

    assertEquals(30, com.example.data.remote.ServiceProfile.AUX_30.monthlyGoalHours)
    assertFalse(com.example.data.remote.ServiceProfile.AUX_30.hasAnnualGoal)
    assertEquals(0, com.example.data.remote.ServiceProfile.AUX_30.annualGoalHours)

    assertTrue(com.example.data.remote.ServiceProfile.REGULAR_50.hasAnnualGoal)
    assertEquals(600, com.example.data.remote.ServiceProfile.REGULAR_50.annualGoalHours)

    assertTrue(com.example.data.remote.ServiceProfile.SPECIAL_90.hasAnnualGoal)
    assertEquals(1080, com.example.data.remote.ServiceProfile.SPECIAL_90.annualGoalHours)

    assertTrue(com.example.data.remote.ServiceProfile.SPECIAL_100.hasAnnualGoal)
    assertEquals(1200, com.example.data.remote.ServiceProfile.SPECIAL_100.annualGoalHours)

    assertTrue(com.example.data.remote.ServiceProfile.MISSIONARY_90.hasAnnualGoal)
    assertEquals(1080, com.example.data.remote.ServiceProfile.MISSIONARY_90.annualGoalHours)

    assertTrue(com.example.data.remote.ServiceProfile.MISSIONARY_100.hasAnnualGoal)
    assertEquals(1200, com.example.data.remote.ServiceProfile.MISSIONARY_100.annualGoalHours)
  }

  @Test
  fun testFamilyCompositionAdaptation() = runBlocking {
    val studyRepo = StudyProgramRepository(studyDao)
    studyRepo.ensureHorizonSeeded()

    // Couple seul : mois pair (mois 0 S3) axé sur le couple, mais mois impair (mois 1 S3) varié !
    studyRepo.adaptFamilySessionsForComposition("couple", emptyList())
    val coupleM0W3 = studyDao.getSessionById("${StudyProgramSeedData.PROFILE_FAMILY}_0_3")!!
    val coupleM1W3 = studyDao.getSessionById("${StudyProgramSeedData.PROFILE_FAMILY}_1_3")!!
    assertTrue(coupleM0W3.objective.contains("couple", ignoreCase = true))
    assertFalse(coupleM1W3.objective.contains("couple", ignoreCase = true))

    // Célibataire : semaine 3 adaptée sans verrou couple et diversifiée sur mois impair
    studyRepo.adaptFamilySessionsForComposition("single", emptyList())
    val singleW3 = studyDao.getSessionById("${StudyProgramSeedData.PROFILE_FAMILY}_0_3")!!
    assertFalse(singleW3.objective.contains("couple", ignoreCase = true))

    // Couple avec enfant (4 ans) : mois 0 S3 adaptée aux tout-petits (< 6 ans), mois 1 S3 varié
    studyRepo.adaptFamilySessionsForComposition("couple_with_children", listOf(4))
    val kidsM0W3 = studyDao.getSessionById("${StudyProgramSeedData.PROFILE_FAMILY}_0_3")!!
    val kidsM1W3 = studyDao.getSessionById("${StudyProgramSeedData.PROFILE_FAMILY}_1_3")!!
    assertTrue(kidsM0W3.objective.contains("Tout-petits", ignoreCase = true))
    assertFalse(kidsM1W3.objective.contains("Tout-petits", ignoreCase = true))
  }

  @Test
  fun testFamilyProgramTailorFilteringAndSuggestions() {
    // 1. Tranches d'âge détectées pour une famille avec 3 enfants d'âges variés
    val brackets = com.example.data.remote.FamilyProgramTailor.describeAgeBrackets(
      familyTypeCode = "couple_with_children",
      childrenAges = listOf(3, 9, 15)
    )
    assertEquals(
      listOf("Tout-petits (< 6 ans)", "Enfants (6-11 ans)", "Ados (12+ ans)"),
      brackets
    )

    val suggestions = com.example.data.remote.FamilyProgramTailor.getTailoredSuggestions(
      familyTypeCode = "couple_with_children",
      childrenAges = listOf(3, 9, 15)
    )
    assertTrue(suggestions.size >= 15)
    assertTrue(suggestions.any { it.category == "Tout-petits (< 6 ans)" })
    assertTrue(suggestions.any { it.category == "Enfants (6-11 ans)" })
    assertTrue(suggestions.any { it.category == "Ados (12+ ans)" })
    assertTrue(suggestions.any { it.category == "Personnages bibliques" })
    assertTrue(suggestions.any { it.category == "Connaître Jéhovah" })

    // Couple seul : doit aussi recevoir des thèmes variés (pas uniquement des thèmes de couple)
    val coupleSuggestions = com.example.data.remote.FamilyProgramTailor.getTailoredSuggestions(
      familyTypeCode = "couple",
      childrenAges = emptyList()
    )
    val coupleCategories = coupleSuggestions.map { it.category }.toSet()
    assertTrue(coupleCategories.contains("Couple seul"))
    assertTrue(coupleCategories.contains("Connaître Jéhovah"))
    assertTrue(coupleCategories.contains("Personnages bibliques"))
    assertTrue(coupleCategories.contains("Création"))
    assertTrue(coupleCategories.contains("Espérance"))
    assertTrue(coupleCategories.size >= 6)

    // Célibataire : doit aussi recevoir un éventail varié de thèmes
    val singleSuggestions = com.example.data.remote.FamilyProgramTailor.getTailoredSuggestions(
      familyTypeCode = "single",
      childrenAges = emptyList()
    )
    assertTrue(singleSuggestions.map { it.category }.toSet().size >= 6)

    // 2. Correspondance par public cible selon l'âge des enfants
    assertTrue(
      com.example.data.remote.FamilyProgramTailor.matchesFamilyProfile(
        targetAudience = "kids_under_6",
        familyTypeCode = "couple_with_children",
        childrenAges = listOf(4)
      )
    )
    assertFalse(
      com.example.data.remote.FamilyProgramTailor.matchesFamilyProfile(
        targetAudience = "teens_12_plus",
        familyTypeCode = "couple_with_children",
        childrenAges = listOf(4)
      )
    )
    assertFalse(
      com.example.data.remote.FamilyProgramTailor.matchesFamilyProfile(
        targetAudience = "kids_6_11",
        familyTypeCode = "couple",
        childrenAges = emptyList()
      )
    )

    // 3. Filtrage et tri des thèmes communautaires selon la composition du foyer
    val communityThemes = listOf(
      com.example.data.remote.CommunityThemeDoc(id = "1", title = "Pour célibataire", targetAudience = "single", status = "approved"),
      com.example.data.remote.CommunityThemeDoc(id = "2", title = "Pour tout-petits", targetAudience = "kids_under_6", status = "approved"),
      com.example.data.remote.CommunityThemeDoc(id = "3", title = "Pour tous", targetAudience = "all", status = "approved")
    )
    val onlyMatchingKids = com.example.data.remote.FamilyProgramTailor.filterAndSortCommunityThemes(
      themes = communityThemes,
      familyTypeCode = "single_parent",
      childrenAges = listOf(5),
      onlyMatching = true
    )
    assertEquals(listOf("2", "3"), onlyMatchingKids.map { it.id })

    // 4. Filtrage de la banque intégrée pour un célibataire (exclut "Vie de couple" et "Vie de famille")
    val curatedBank = listOf(
      com.example.data.local.StudyThemeIdea("Routine de couple", "Ecc 4:12", "Vie de couple"),
      com.example.data.local.StudyThemeIdea("Soirée avec enfants", "Deut 6:6-7", "Vie de famille"),
      com.example.data.local.StudyThemeIdea("Jéhovah notre Père", "Ps 25:14", "Connaître Jéhovah")
    )
    val singleFiltered = com.example.data.remote.FamilyProgramTailor.filterCuratedBankForFamily(
      bank = curatedBank,
      familyTypeCode = "single",
      childrenAges = emptyList(),
      onlyMatching = true
    )
    assertEquals(listOf("Jéhovah notre Père"), singleFiltered.map { it.title })
  }

  @Test
  fun testServiceDashboardCalculatorMetrics() {
    val refCal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.NOVEMBER, 21, 10, 0, 0) // 10 jours restants en novembre (21..30)
    }

    val breakdown = mapOf(
      com.example.data.remote.ServiceActivityType.PREDICATION to 1800, // 30h
      com.example.data.remote.ServiceActivityType.CLH to 300, // 5h
      com.example.data.remote.ServiceActivityType.LDC to 120 // 2h
    )

    // Pionnier permanent (50h/mois, 600h/an) avec 37h réalisées ce mois et 200h cette année
    val summary = com.example.ui.service.ServiceDashboardCalculator.compute(
      serviceProfile = com.example.data.remote.ServiceProfile.REGULAR_50,
      monthlyMinutesTotal = 2220, // 37h
      annualMinutesTotal = 12000, // 200h
      breakdownByActivity = breakdown,
      selectedYear = 2026,
      selectedMonthZero = java.util.Calendar.NOVEMBER,
      referenceCalendar = refCal
    )

    assertEquals(3000, summary.monthlyGoalMinutes) // 50h
    assertEquals(2220, summary.monthlyDoneMinutes) // 37h
    assertEquals(780, summary.monthlyRemainingMinutes) // 13h restantes
    assertEquals(74, summary.monthlyCompletionPercent)
    assertEquals(0.74f, summary.monthlyFraction, 0.001f)
    assertEquals(1800, summary.predicationMinutes)
    assertEquals(81, summary.predicationSharePercent)
    assertEquals(10, summary.remainingDaysInPeriod)
    assertEquals(78, summary.recommendedDailyMinutes) // 780 / 10 = 78 min/jour
    assertFalse(summary.isPastMonth)
    assertEquals(36000, summary.annualGoalMinutes) // 600h
    assertEquals(24000, summary.annualRemainingMinutes) // 400h restantes
    assertEquals(33, summary.annualCompletionPercent)

    // Mois passé : pas de rythme quotidien conseillé (17h réalisées = 15h prédication + 2h CLH, surplus +2h)
    val pastBreakdown = mapOf(
      com.example.data.remote.ServiceActivityType.PREDICATION to 15 * 60,
      com.example.data.remote.ServiceActivityType.CLH to 2 * 60
    )
    val pastSummary = com.example.ui.service.ServiceDashboardCalculator.compute(
      serviceProfile = com.example.data.remote.ServiceProfile.AUX_15,
      monthlyMinutesTotal = 1020, // 17h (> 15h objectif)
      annualMinutesTotal = 1020,
      breakdownByActivity = pastBreakdown,
      selectedYear = 2026,
      selectedMonthZero = java.util.Calendar.OCTOBER,
      referenceCalendar = refCal
    )
    assertTrue(pastSummary.isPastMonth)
    assertEquals(0, pastSummary.monthlyRemainingMinutes)
    assertEquals(120, pastSummary.monthlySurplusMinutes) // +2h surplus
    assertEquals(1f, pastSummary.monthlyFraction, 0.001f)
    assertEquals(0, pastSummary.recommendedDailyMinutes)
  }

  @Test
  fun testMonthlyCreditCap55HoursRule() {
    val refCal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.NOVEMBER, 15, 10, 0, 0)
    }

    // Cas 1 : 40h Prédication + 25h autres activités (CLH+LDC) = 65h brutes -> plafonné à 55h (15h de crédit)
    val cappedBreakdown = mapOf(
      com.example.data.remote.ServiceActivityType.PREDICATION to 40 * 60,
      com.example.data.remote.ServiceActivityType.CLH to 10 * 60,
      com.example.data.remote.ServiceActivityType.LDC to 15 * 60
    )
    val cappedSummary = com.example.ui.service.ServiceDashboardCalculator.compute(
      serviceProfile = com.example.data.remote.ServiceProfile.REGULAR_50,
      monthlyMinutesTotal = 65 * 60,
      annualMinutesTotal = 55 * 60,
      breakdownByActivity = cappedBreakdown,
      selectedYear = 2026,
      selectedMonthZero = java.util.Calendar.NOVEMBER,
      referenceCalendar = refCal
    )
    assertEquals(40 * 60, cappedSummary.predicationMinutes)
    assertEquals(25 * 60, cappedSummary.rawCreditMinutes)
    assertEquals(15 * 60, cappedSummary.validatedCreditMinutes)
    assertEquals(10 * 60, cappedSummary.creditCappedOutMinutes)
    assertTrue(cappedSummary.isCreditCapped)
    assertEquals(55 * 60, cappedSummary.monthlyDoneMinutes)

    // Cas 2 : 60h Prédication + 10h Formation -> 0h de crédit retenu car prédication >= 55h
    val over55PreachingBreakdown = mapOf(
      com.example.data.remote.ServiceActivityType.PREDICATION to 60 * 60,
      com.example.data.remote.ServiceActivityType.FORMATION to 10 * 60
    )
    val over55Summary = com.example.ui.service.ServiceDashboardCalculator.compute(
      serviceProfile = com.example.data.remote.ServiceProfile.SPECIAL_90,
      monthlyMinutesTotal = 70 * 60,
      annualMinutesTotal = 60 * 60,
      breakdownByActivity = over55PreachingBreakdown,
      selectedYear = 2026,
      selectedMonthZero = java.util.Calendar.NOVEMBER,
      referenceCalendar = refCal
    )
    assertEquals(60 * 60, over55Summary.predicationMinutes)
    assertEquals(0, over55Summary.validatedCreditMinutes)
    assertTrue(over55Summary.isCreditCapped)
    assertEquals(60 * 60, over55Summary.monthlyDoneMinutes)

    // Formatage des heures de rapport
    assertEquals("0h", com.example.ui.service.ServiceReportViewModel.formatReportHoursFr(0))
    assertEquals("40h", com.example.ui.service.ServiceReportViewModel.formatReportHoursFr(40 * 60))
    assertEquals("15h 30min", com.example.ui.service.ServiceReportViewModel.formatReportHoursFr(15 * 60 + 30))
  }

  @Test
  fun testBibleReadingPlansDurationsAndOrders() {
    val all = BibleReadingSeedData.initialReadings
    assertEquals(364, all.size)

    // Vérifier que TOUTES les combinaisons (durée × ordre) fournissent une portion CHAQUE jour sans exception !
    for (duration in com.example.data.local.BiblePlanDuration.entries) {
      for (order in com.example.data.local.BiblePlanOrder.entries) {
        val scheduled = com.example.data.local.BiblePlanEngine.scheduleReadings(
          all,
          com.example.data.local.BiblePlanConfig(duration = duration, order = order)
        )
        val coveredDays = scheduled.map { it.dayOffset }.toSet()
        assertEquals(
          "Chaque jour de ${duration.code} (${order.code}) doit avoir au moins une portion",
          (0 until duration.totalDays).toSet(),
          coveredDays
        )
        assertEquals(
          "Toutes les 364 portions bibliques doivent être couvertes pour ${duration.code} (${order.code})",
          364,
          scheduled.map { it.entity.id }.toSet().size
        )
      }
    }

    // 1. Durée 6 mois : 2 portions/jour -> 182 jours (0..181) et Josué avant Job en canonique
    val sixMonths = com.example.data.local.BiblePlanEngine.scheduleReadings(
      all,
      com.example.data.local.BiblePlanConfig(
        duration = com.example.data.local.BiblePlanDuration.SIX_MONTHS,
        order = com.example.data.local.BiblePlanOrder.CANONICAL
      )
    )
    assertEquals(364, sixMonths.size)
    assertEquals(0, sixMonths.first().dayOffset)
    assertEquals(181, sixMonths.last().dayOffset)
    assertEquals("Genèse", sixMonths.first().displayBook)
    val joshuaPos = sixMonths.indexOfFirst { it.entity.book == "Josué" }
    val jobPos = sixMonths.indexOfFirst { it.entity.book == "Job" }
    assertTrue(joshuaPos in 0 until jobPos)

    // 2. Durée 18 mois + Chronologique -> 546 jours (0..545), tous les jours couverts et Job après Genèse / avant Exode
    val eighteenMonths = com.example.data.local.BiblePlanEngine.scheduleReadings(
      all,
      com.example.data.local.BiblePlanConfig(
        duration = com.example.data.local.BiblePlanDuration.EIGHTEEN_MONTHS,
        order = com.example.data.local.BiblePlanOrder.CHRONOLOGICAL
      )
    )
    assertEquals(545, eighteenMonths.last().dayOffset)
    val jobChronPos = eighteenMonths.indexOfFirst { it.entity.book == "Job" }
    val exodeChronPos = eighteenMonths.indexOfFirst { it.entity.book == "Exode" }
    assertTrue(jobChronPos in 1 until exodeChronPos)

    // 3. Durée 2 ans + Par thème -> 728 jours (0..727), tous les jours couverts et Évangiles regroupés tôt
    val twoYearsThematic = com.example.data.local.BiblePlanEngine.scheduleReadings(
      all,
      com.example.data.local.BiblePlanConfig(
        duration = com.example.data.local.BiblePlanDuration.TWO_YEARS,
        order = com.example.data.local.BiblePlanOrder.THEMATIC
      )
    )
    assertEquals(727, twoYearsThematic.last().dayOffset)
    assertTrue(twoYearsThematic.any { it.themeGroupLabel.contains("Vie & enseignements de Jésus") })
    val johnThemePos = twoYearsThematic.indexOfFirst { it.entity.book == "Jean" }
    val revelationPos = twoYearsThematic.indexOfFirst { it.entity.book == "Révélation" }
    assertTrue(johnThemePos in 0 until revelationPos)
  }

  @Test
  fun testStudyAndFamilyWorshipNotificationScheduling() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.reminder.StudyNotificationManager(context)

    val familyCfg = com.example.reminder.StudyReminderConfig(
      enabled = true,
      daysOfWeek = setOf(java.util.Calendar.SUNDAY),
      hour = 19,
      minute = 30,
      leadMinutes = 15
    )
    manager.saveAndSchedule(com.example.reminder.StudyReminderType.FAMILY_WORSHIP, familyCfg)
    val loadedFamily = manager.getConfig(com.example.reminder.StudyReminderType.FAMILY_WORSHIP)
    assertTrue(loadedFamily.enabled)
    assertEquals(setOf(java.util.Calendar.SUNDAY), loadedFamily.daysOfWeek)
    assertEquals(19, loadedFamily.hour)
    assertEquals(30, loadedFamily.minute)
    assertEquals(15, loadedFamily.leadMinutes)

    // Vérifier que computeNextTriggerMillis applique bien les 15 min d'avance (19h15 le dimanche)
    val nowCal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.NOVEMBER, 14, 10, 0, 0) // Samedi 14 nov 2026 10h00
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val nextTrigger = manager.computeNextTriggerMillis(familyCfg, nowCal.timeInMillis)
    val triggerCal = java.util.Calendar.getInstance().apply { timeInMillis = nextTrigger }
    assertEquals(java.util.Calendar.SUNDAY, triggerCal.get(java.util.Calendar.DAY_OF_WEEK))
    assertEquals(19, triggerCal.get(java.util.Calendar.HOUR_OF_DAY))
    assertEquals(15, triggerCal.get(java.util.Calendar.MINUTE))

    // Désactivation propre
    manager.saveAndSchedule(
      com.example.reminder.StudyReminderType.FAMILY_WORSHIP,
      familyCfg.copy(enabled = false)
    )
    assertFalse(manager.getConfig(com.example.reminder.StudyReminderType.FAMILY_WORSHIP).enabled)
  }

  @Test
  fun testNetworkStatusLabels() {
    val offline = com.example.utils.NetworkStatus(isOnline = false, transport = com.example.utils.ConnectivityTransport.NONE)
    assertEquals("Hors-ligne · Room", offline.labelFr)
    val wifi = com.example.utils.NetworkStatus(isOnline = true, transport = com.example.utils.ConnectivityTransport.WIFI)
    assertEquals("En ligne (Wi-Fi)", wifi.labelFr)
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testStudyMaterialsCatalogAndSessionApplication() = runBlocking {
    val books = com.example.data.local.StudyMaterialsCatalog.REFERENCE_BOOKS
    assertEquals(
      listOf("Marche", "Foi", "Royaume", "Versets", "Isaïe I", "Isaïe II", "Daniel", "Recherche de Dieu", "Perspicace", "Index"),
      books.map { it.code }
    )
    assertTrue(books.all { it.url.startsWith("https://") })

    assertEquals(13, com.example.data.local.StudyMaterialsCatalog.entriesBySection(com.example.data.local.StudyCatalogSection.COUPLE).size)
    assertEquals(19, com.example.data.local.StudyMaterialsCatalog.entriesBySection(com.example.data.local.StudyCatalogSection.CHILDREN).size)
    assertEquals(8, com.example.data.local.StudyMaterialsCatalog.entriesBySection(com.example.data.local.StudyCatalogSection.TEENS).size)
    assertEquals(28, com.example.data.local.StudyMaterialsCatalog.entriesBySection(com.example.data.local.StudyCatalogSection.PERSONAL).size)
    assertEquals(10, com.example.data.local.StudyMaterialsCatalog.entriesBySection(com.example.data.local.StudyCatalogSection.DIFFICULTIES).size)
    assertEquals(12, com.example.data.local.StudyMaterialsCatalog.entriesBySection(com.example.data.local.StudyCatalogSection.ISAIAH).size)
    assertEquals(6, com.example.data.local.StudyMaterialsCatalog.entriesBySection(com.example.data.local.StudyCatalogSection.DANIEL).size)
    assertEquals(6, com.example.data.local.StudyMaterialsCatalog.entriesBySection(com.example.data.local.StudyCatalogSection.RELIGIONS).size)
    assertEquals(8, com.example.data.local.StudyMaterialsCatalog.entriesBySection(com.example.data.local.StudyCatalogSection.INSIGHT_INDEX).size)
    assertEquals(110, com.example.data.local.StudyMaterialsCatalog.ALL_ENTRIES.size)

    com.example.data.local.StudyMaterialsCatalog.ALL_ENTRIES.forEach { entry ->
      assertTrue(entry.title.isNotBlank())
      assertTrue(entry.materials.isNotBlank())
      assertTrue(entry.bookTags.isNotEmpty())
      assertTrue("Plan ①②③ requis pour ${entry.id}", entry.studyPlan.contains("①") && entry.studyPlan.contains("②") && entry.studyPlan.contains("③"))
    }
    com.example.data.local.JwReferenceBooksCatalog.ALL_ENTRIES.forEach { entry ->
      assertTrue("Lien direct requis pour ${entry.id}", entry.sourceUrl.startsWith("https://"))
      assertTrue("ExtraLinks requis pour ${entry.id}", entry.extraLinks.isNotEmpty())
    }

    val searchMatches = com.example.data.local.StudyMaterialsCatalog.filterEntries(
      section = com.example.data.local.StudyCatalogSection.DIFFICULTIES,
      bookCode = "Marche",
      query = "Découragement"
    )
    assertEquals(1, searchMatches.size)
    assertEquals("Découragement", searchMatches.first().title)

    val danielMatches = com.example.data.local.StudyMaterialsCatalog.filterEntries(
      section = com.example.data.local.StudyCatalogSection.DANIEL,
      bookCode = "Daniel",
      query = "statue"
    )
    assertEquals(1, danielMatches.size)
    assertEquals(com.example.data.local.JwReferenceBooksCatalog.URL_DANIEL, danielMatches.first().sourceUrl)

    val testDispatcher = UnconfinedTestDispatcher()
    kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
    try {
      val studyRepo = StudyProgramRepository(studyDao)
      studyRepo.ensureHorizonSeeded()
      val personalVm = createTestVm { com.example.ui.study.EtudeIndividuelleViewModel(studyRepo) }

      val state = withTimeout(10_000L) {
        personalVm.uiState.first { !it.isLoading && it.monthGroups.isNotEmpty() }
      }
      assertTrue(state.tailoredSuggestions.any { it.title == "Les fondations de la foi" })
      assertTrue(state.tailoredSuggestions.any { it.title == "Découragement" })
      assertTrue(state.tailoredSuggestions.any { it.title.contains("statue immense") })

      val targetSession = studyDao.getSessionById("${StudyProgramSeedData.PROFILE_PERSONAL}_0_1")!!
      personalVm.applyThemeToSession(targetSession, searchMatches.first().toStudyThemeIdea())

      val updated = withTimeout(5_000L) {
        studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_PERSONAL)
          .first { list ->
            val match = list.firstOrNull { it.id == targetSession.id }
            match != null && match.theme == "Découragement" && match.notes.contains("① Lire 1R 19:1-18")
          }
          .first { it.id == targetSession.id }
      }
      assertEquals("Découragement", updated.theme)
      assertTrue(updated.references.contains("Paul"))
      assertTrue(updated.chosenArticle.contains("Versets « Découragement »"))
      assertTrue(updated.notes.contains("① Lire 1R 19:1-18"))
      assertTrue(updated.isCustomTheme)

      val secondSession = studyDao.getSessionById("${StudyProgramSeedData.PROFILE_PERSONAL}_0_2")!!
      personalVm.applyThemeToSession(secondSession, danielMatches.first().toStudyThemeIdea())
      val updatedDaniel = withTimeout(5_000L) {
        studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_PERSONAL)
          .first { list ->
            val match = list.firstOrNull { it.id == secondSession.id }
            match != null && match.jwOrgSuggestedUrl == com.example.data.local.JwReferenceBooksCatalog.URL_DANIEL
          }
          .first { it.id == secondSession.id }
      }
      assertTrue(updatedDaniel.chosenArticle.contains(com.example.data.local.JwReferenceBooksCatalog.URL_DANIEL))
      val resolvedLinks = com.example.data.local.StudyMaterialsCatalog.findResourceLinksForSession(
        themeTitle = updatedDaniel.theme,
        chosenArticle = updatedDaniel.chosenArticle,
        notes = updatedDaniel.notes,
        jwSuggestedUrl = updatedDaniel.jwOrgSuggestedUrl
      )
      assertTrue(resolvedLinks.any { it.url == com.example.data.local.JwReferenceBooksCatalog.URL_DANIEL })
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testFamilyWorshipCalendarPlanningAndHistory() = runBlocking {
    val gridNov2026 = com.example.ui.study.FamilyCalendarHelper.buildMonthGrid(
      year = 2026,
      monthZeroIndexed = java.util.Calendar.NOVEMBER,
      sessionsByDate = emptyMap(),
      todayIso = "2026-11-14"
    )
    // 1er novembre 2026 est un dimanche -> 6 cases vides avant dimanche (lundi..samedi) + 30 jours + 6 vides = 42 cases (6 semaines)
    assertEquals(42, gridNov2026.size)
    assertEquals(6, gridNov2026.takeWhile { it == null }.size)
    val dayCells = gridNov2026.filterNotNull()
    assertEquals(30, dayCells.size)
    assertTrue(dayCells.first { it.isoDate == "2026-11-14" }.isToday)

    val testDispatcher = UnconfinedTestDispatcher()
    kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
    try {
      val studyRepo = StudyProgramRepository(studyDao)
      studyRepo.ensureHorizonSeeded()
      val familyVm = createTestVm { com.example.ui.study.CulteFamilialViewModel(studyRepo) }

      withTimeout(10_000L) {
        familyVm.uiState.first { !it.isLoading && it.allSessions.isNotEmpty() }
      }

      // 1. Planifier une nouvelle session marquée comme déjà abordée le 19 novembre 2026
      familyVm.scheduleNewSessionOnDate(
        year = 2026,
        monthZeroIndexed = java.util.Calendar.NOVEMBER,
        dayOfMonth = 19,
        objective = "Vie de famille",
        theme = "Prier en famille chaque jour",
        references = "Ph 4:6, 7",
        chosenArticle = "Tour de Garde — La prière",
        notes = "① Lire Ph 4:6 ② Examiner ③ Appliquer",
        isCompleted = true
      )

      val createdCustom = withTimeout(5_000L) {
        studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_FAMILY)
          .first { list -> list.any { it.id.contains("_cal_") && it.theme == "Prier en famille chaque jour" } }
          .first { it.id.contains("_cal_") && it.theme == "Prier en famille chaque jour" }
      }
      assertEquals("2026-11-19", createdCustom.mondayDateIso)
      assertEquals("19 nov.", createdCustom.mondayDateShortFr)
      assertTrue(createdCustom.isCompleted)
      assertEquals(3, createdCustom.week)

      // 2. Déplacer une séance existante au 21 novembre 2026
      val targetId = "${StudyProgramSeedData.PROFILE_FAMILY}_0_2"
      familyVm.rescheduleSessionToDate(
        sessionId = targetId,
        year = 2026,
        monthZeroIndexed = java.util.Calendar.NOVEMBER,
        dayOfMonth = 21
      )
      val rescheduled = withTimeout(5_000L) {
        studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_FAMILY)
          .first { list -> list.any { it.id == targetId && it.mondayDateIso == "2026-11-21" } }
          .first { it.id == targetId }
      }
      assertEquals("21 nov.", rescheduled.mondayDateShortFr)
      assertEquals(3, rescheduled.week)

      // 3. Vérifier l'historique des thèmes abordés (tous, mois vu, avec notes, recherche)
      val allAfter = studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_FAMILY).first()
      val historyAll = com.example.ui.study.FamilyCalendarHelper.buildTopicHistory(
        allSessions = allAfter,
        filterMode = com.example.ui.study.HistoryFilterMode.ALL_COMPLETED,
        viewedYear = 2026,
        viewedMonthZero = java.util.Calendar.NOVEMBER
      )
      assertTrue(historyAll.any { it.id == createdCustom.id })
      assertFalse(historyAll.any { it.id == targetId }) // non terminée donc exclue de l'historique

      val historyMonth = com.example.ui.study.FamilyCalendarHelper.buildTopicHistory(
        allSessions = allAfter,
        filterMode = com.example.ui.study.HistoryFilterMode.VIEWED_MONTH,
        viewedYear = 2026,
        viewedMonthZero = java.util.Calendar.NOVEMBER
      )
      assertEquals(1, historyMonth.size)

      val historyQuery = com.example.ui.study.FamilyCalendarHelper.buildTopicHistory(
        allSessions = allAfter,
        filterMode = com.example.ui.study.HistoryFilterMode.WITH_NOTES,
        viewedYear = 2026,
        viewedMonthZero = java.util.Calendar.NOVEMBER,
        query = "Prier"
      )
      assertEquals(listOf(createdCustom.id), historyQuery.map { it.id })

      // 4. Suppression autorisée uniquement pour les sessions personnalisées (_cal_)
      familyVm.deleteCustomSession(targetId)
      familyVm.deleteCustomSession(createdCustom.id)
      val afterDelete = withTimeout(5_000L) {
        studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_FAMILY)
          .first { list -> list.none { it.id == createdCustom.id } }
      }
      assertTrue(afterDelete.any { it.id == targetId })
      assertFalse(afterDelete.any { it.id == createdCustom.id })
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @Test
  fun testAdaptiveBreakpointsForPhoneTabletAndPc() {
    val phone = com.example.ui.adaptive.AdaptiveBreakpointCalculator.classify(widthDp = 360, heightDp = 780)
    assertEquals(com.example.ui.adaptive.AdaptiveWidthClass.COMPACT, phone.widthClass)
    assertEquals(com.example.ui.adaptive.AdaptiveNavigationType.BOTTOM_BAR, phone.navigationType)
    assertFalse(phone.showTwoPane)
    assertEquals(1, phone.recommendedGridColumns)

    val phoneLandscape = com.example.ui.adaptive.AdaptiveBreakpointCalculator.classify(widthDp = 740, heightDp = 360)
    assertEquals(com.example.ui.adaptive.AdaptiveWidthClass.MEDIUM, phoneLandscape.widthClass)
    assertEquals(com.example.ui.adaptive.AdaptiveHeightClass.COMPACT, phoneLandscape.heightClass)
    assertEquals(com.example.ui.adaptive.AdaptiveNavigationType.NAVIGATION_RAIL, phoneLandscape.navigationType)
    assertFalse("Pas de deux panneaux si hauteur < 480dp", phoneLandscape.showTwoPane)

    val tabletPortrait = com.example.ui.adaptive.AdaptiveBreakpointCalculator.classify(widthDp = 768, heightDp = 1024)
    assertEquals(com.example.ui.adaptive.AdaptiveWidthClass.MEDIUM, tabletPortrait.widthClass)
    assertEquals(com.example.ui.adaptive.AdaptiveNavigationType.NAVIGATION_RAIL, tabletPortrait.navigationType)
    assertFalse(tabletPortrait.showTwoPane)
    assertEquals(2, tabletPortrait.recommendedGridColumns)

    val tabletLandscape = com.example.ui.adaptive.AdaptiveBreakpointCalculator.classify(widthDp = 960, heightDp = 640)
    assertEquals(com.example.ui.adaptive.AdaptiveWidthClass.EXPANDED, tabletLandscape.widthClass)
    assertEquals(com.example.ui.adaptive.AdaptiveNavigationType.NAVIGATION_RAIL, tabletLandscape.navigationType)
    assertTrue(tabletLandscape.showTwoPane)
    assertFalse(tabletLandscape.isDesktopWide)
    assertEquals(2, tabletLandscape.recommendedGridColumns)

    val pcDesktop = com.example.ui.adaptive.AdaptiveBreakpointCalculator.classify(widthDp = 1366, heightDp = 768)
    assertEquals(com.example.ui.adaptive.AdaptiveWidthClass.LARGE, pcDesktop.widthClass)
    assertEquals(com.example.ui.adaptive.AdaptiveNavigationType.PERMANENT_DRAWER, pcDesktop.navigationType)
    assertTrue(pcDesktop.showTwoPane)
    assertTrue(pcDesktop.isDesktopWide)
    assertEquals(3, pcDesktop.recommendedGridColumns)
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testBibleReadingCalendarAndChapterChecklist() = runBlocking {
    // 1. Extraction des chapitres (plage simple, Ps 116-119:63, livres groupés)
    val genChapters = com.example.ui.bible.BibleCalendarHelper.extractChapters("Genèse", "1-3")
    assertEquals(listOf("1", "2", "3"), genChapters.map { it.keySuffix })

    val psChapters = com.example.ui.bible.BibleCalendarHelper.extractChapters("Psaumes", "116-119:63")
    assertEquals(4, psChapters.size)
    assertEquals("119_1_63", psChapters.last().keySuffix)

    val minorProphets = com.example.ui.bible.BibleCalendarHelper.extractChapters("Abdias/Jonas", "Livres entiers")
    assertEquals(5, minorProphets.size)
    assertEquals("Abdias_1", minorProphets.first().keySuffix)

    val testDispatcher = UnconfinedTestDispatcher()
    kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
    try {
      dao.insertAll(BibleReadingSeedData.initialReadings.take(6))
      val fixedStartCal = java.util.Calendar.getInstance().apply {
        set(2026, java.util.Calendar.NOVEMBER, 10, 0, 0, 0)
        set(java.util.Calendar.MILLISECOND, 0)
      }
      val vm = createTestVm {
        BibleReadingViewModel(
          repository = BibleReadingRepository(dao),
          studyRepository = StudyProgramRepository(studyDao),
          startDateMillis = fixedStartCal.timeInMillis
        )
      }

      val initialState = withTimeout(10_000L) {
        vm.uiState.first { !it.isLoading && it.allEnrichedItems.size == 6 }
      }
      val firstItem = initialState.allEnrichedItems.first() // 2026-11-10 : Genèse 1-3
      assertEquals("2026-11-10", firstItem.scheduledDateIso)

      // 2. Cocher chapitre 1 puis chapitre 2 -> progression partielle (2/3) sans terminer la portion
      vm.toggleChapterCompleted(firstItem, "1")
      val afterCh1 = withTimeout(5_000L) {
        vm.uiState.first { it.checkedChapterKeys.contains("${firstItem.portionKey}#1") }
      }
      assertFalse(afterCh1.allEnrichedItems.first().isCompletedForPlan)
      assertEquals(
        1 to 3,
        com.example.ui.bible.BibleCalendarHelper.countCheckedChaptersForItem(
          afterCh1.allEnrichedItems.first(),
          afterCh1.checkedChapterKeys
        )
      )

      vm.toggleChapterCompleted(afterCh1.allEnrichedItems.first(), "2")
      val afterCh2 = withTimeout(5_000L) {
        vm.uiState.first { it.checkedChapterKeys.contains("${firstItem.portionKey}#2") }
      }
      assertFalse(afterCh2.allEnrichedItems.first().isCompletedForPlan)

      // Vérifier l'état PARTIAL dans la grille mensuelle
      val readingsByDatePartial = afterCh2.allEnrichedItems.groupBy { it.scheduledDateIso }
      val (cellsPartial, summaryPartial) = com.example.ui.bible.BibleCalendarHelper.buildMonthGrid(
        year = 2026,
        monthZeroIndexed = java.util.Calendar.NOVEMBER,
        readingsByDate = readingsByDatePartial,
        checkedChapterKeys = afterCh2.checkedChapterKeys,
        todayIso = "2026-11-12"
      )
      val nov10Partial = cellsPartial.filterNotNull().first { it.isoDate == "2026-11-10" }
      assertEquals(com.example.ui.bible.BibleCalendarDayState.PARTIAL, nov10Partial.state)
      assertEquals(2, nov10Partial.completedChapters)
      assertEquals(3, nov10Partial.totalChapters)
      assertEquals(1, summaryPartial.partialDays)

      // 3. Cocher le dernier chapitre ("3") -> portion automatiquement marquée terminée dans Room
      vm.toggleChapterCompleted(afterCh2.allEnrichedItems.first(), "3")
      val afterCh3 = withTimeout(5_000L) {
        vm.uiState.first { it.allEnrichedItems.first().isCompletedForPlan }
      }
      assertTrue(afterCh3.allEnrichedItems.first().entity.isCompleted)
      assertEquals(
        3 to 3,
        com.example.ui.bible.BibleCalendarHelper.countCheckedChaptersForItem(
          afterCh3.allEnrichedItems.first(),
          afterCh3.checkedChapterKeys
        )
      )

      // 4. Décocher un chapitre d'une portion déjà terminée -> repasse à non terminé en conservant les 2 autres
      vm.toggleChapterCompleted(afterCh3.allEnrichedItems.first(), "2")
      val afterUncheckCh2 = withTimeout(5_000L) {
        vm.uiState.first { !it.allEnrichedItems.first().isCompletedForPlan }
      }
      assertEquals(
        2 to 3,
        com.example.ui.bible.BibleCalendarHelper.countCheckedChaptersForItem(
          afterUncheckCh2.allEnrichedItems.first(),
          afterUncheckCh2.checkedChapterKeys
        )
      )

      // 5. Tout cocher pour deux jours consécutifs (10 et 11 nov) -> série de 2 jours et état READ
      val twoDaysItems = afterUncheckCh2.allEnrichedItems.take(2)
      vm.markAllReadingsForDay(twoDaysItems, completed = true)
      val afterBulk = withTimeout(5_000L) {
        vm.uiState.first { state -> state.allEnrichedItems.take(2).all { it.isCompletedForPlan } }
      }
      val readingsByDateDone = afterBulk.allEnrichedItems.groupBy { it.scheduledDateIso }
      val streak = com.example.ui.bible.BibleCalendarHelper.computeStreakStats(
        readingsByDate = readingsByDateDone,
        todayIso = "2026-11-12"
      )
      assertEquals(2, streak.currentStreakDays)
      assertEquals(2, streak.bestStreakDays)

      val (cellsDone, _) = com.example.ui.bible.BibleCalendarHelper.buildMonthGrid(
        year = 2026,
        monthZeroIndexed = java.util.Calendar.NOVEMBER,
        readingsByDate = readingsByDateDone,
        checkedChapterKeys = afterBulk.checkedChapterKeys,
        todayIso = "2026-11-13"
      )
      assertEquals(
        com.example.ui.bible.BibleCalendarDayState.READ,
        cellsDone.filterNotNull().first { it.isoDate == "2026-11-10" }.state
      )
      assertEquals(
        com.example.ui.bible.BibleCalendarDayState.MISSED,
        cellsDone.filterNotNull().first { it.isoDate == "2026-11-12" }.state
      )
      assertEquals(
        com.example.ui.bible.BibleCalendarDayState.TODAY,
        cellsDone.filterNotNull().first { it.isoDate == "2026-11-13" }.state
      )
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testBibleCalendarDateAndChapterNotes() = runBlocking {
    val testDispatcher = UnconfinedTestDispatcher()
    kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
    try {
      dao.insertAll(BibleReadingSeedData.initialReadings.take(4))
      val fixedStartCal = java.util.Calendar.getInstance().apply {
        set(2026, java.util.Calendar.NOVEMBER, 10, 0, 0, 0)
        set(java.util.Calendar.MILLISECOND, 0)
      }
      val calendarNoteDao = db.bibleCalendarNoteDao()
      val repo = BibleReadingRepository(dao, calendarNoteDao)
      val vm = createTestVm {
        BibleReadingViewModel(
          repository = repo,
          studyRepository = StudyProgramRepository(studyDao),
          startDateMillis = fixedStartCal.timeInMillis
        )
      }

      withTimeout(10_000L) {
        vm.uiState.first { !it.isLoading && it.allEnrichedItems.size == 4 }
      }

      // 1. Enregistrer une note pour un chapitre précis ("Genèse 2") et une note pour une date ("2026-11-15")
      vm.saveChapterNote("2026-11-10", "Genèse 2", "Création du jardin d'Éden et du sabbat.")
      vm.saveDateNote("2026-11-15", "Méditation personnelle : gratitude pour la création.")

      val stateWithNotes = withTimeout(5_000L) {
        vm.uiState.first {
          it.calendarNotesByKey.containsKey(com.example.data.local.BibleCalendarNoteEntity.chapterKey("Genèse 2")) &&
            it.calendarNotesByKey.containsKey(com.example.data.local.BibleCalendarNoteEntity.dateKey("2026-11-15"))
        }
      }
      assertEquals(2, stateWithNotes.calendarNotesList.size)
      assertEquals(2, stateWithNotes.notesCount)

      // 2. Vérifier la grille mensuelle (hasNotes, noteCount, notedDays)
      val readingsByDate = stateWithNotes.allEnrichedItems.groupBy { it.scheduledDateIso }
      val (cells, monthSummary) = com.example.ui.bible.BibleCalendarHelper.buildMonthGrid(
        year = 2026,
        monthZeroIndexed = java.util.Calendar.NOVEMBER,
        readingsByDate = readingsByDate,
        checkedChapterKeys = stateWithNotes.checkedChapterKeys,
        todayIso = "2026-11-10",
        calendarNotesByKey = stateWithNotes.calendarNotesByKey
      )
      val nov10 = cells.filterNotNull().first { it.isoDate == "2026-11-10" }
      val nov15 = cells.filterNotNull().first { it.isoDate == "2026-11-15" }
      assertTrue(nov10.hasNotes)
      assertEquals(1, nov10.noteCount)
      assertTrue(nov15.hasNotes)
      assertEquals(1, nov15.noteCount)
      assertEquals(2, monthSummary.notedDays)

      // 3. Vérifier le filtre "Notes" et la recherche
      vm.toggleShowOnlyNotes()
      val notesFilteredState = withTimeout(5_000L) {
        vm.uiState.first { it.showOnlyNotes && it.items.size == 1 }
      }
      assertEquals("Genèse", notesFilteredState.items.first().displayBook)
      vm.toggleShowOnlyNotes()

      // 4. Vérifier que la note de chapitre survit au changement de rythme (1 an -> 2 ans)
      vm.updateBiblePlan(
        duration = com.example.data.local.BiblePlanDuration.TWO_YEARS,
        order = com.example.data.local.BiblePlanOrder.CANONICAL,
        startToday = false
      )
      val afterPlanChange = withTimeout(5_000L) {
        vm.uiState.first { it.planConfig.duration == com.example.data.local.BiblePlanDuration.TWO_YEARS }
      }
      val persistedGen2 = afterPlanChange.calendarNotesByKey[
        com.example.data.local.BibleCalendarNoteEntity.chapterKey("Genèse 2")
      ]
      assertEquals("Création du jardin d'Éden et du sabbat.", persistedGen2?.content)

      // 5. Vérifier l'export texte incluant chapitres et dates
      val exported = NotesExportAndShareHelper.buildFormattedNotesText(
        bibleNotes = emptyList(),
        familyNotes = emptyList(),
        personalNotes = emptyList(),
        calendarNotes = afterPlanChange.calendarNotesList
      )
      assertTrue(exported.contains("Genèse 2"))
      assertTrue(exported.contains("2026-11-15"))
      assertTrue(exported.contains("Création du jardin d'Éden et du sabbat."))

      // 6. Suppression automatique quand le texte enregistré est vide
      vm.saveDateNote("2026-11-15", "   ")
      val afterDelete = withTimeout(5_000L) {
        vm.uiState.first {
          !it.calendarNotesByKey.containsKey(com.example.data.local.BibleCalendarNoteEntity.dateKey("2026-11-15"))
        }
      }
      assertEquals(1, afterDelete.calendarNotesList.size)
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @Test
  fun testPersonalStudyDailyReminderScheduling() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.reminder.StudyNotificationManager(context)
    val revBefore = com.example.reminder.StudyNotificationManager.remindersRevision.value

    // 1. Planification quotidienne à 07h30 (30 min d'étude, 15 min avant)
    manager.schedulePersonalDailyReminder(
      hour = 7,
      minute = 30,
      leadMinutes = 15,
      durationMinutes = 30,
      focusTopic = "Qualités chrétiennes",
      frequency = com.example.reminder.StudyReminderFrequency.DAILY
    )

    assertTrue(com.example.reminder.StudyNotificationManager.remindersRevision.value > revBefore)

    val loaded = manager.getConfig(com.example.reminder.StudyReminderType.PERSONAL_STUDY)
    assertTrue(loaded.enabled)
    assertEquals(com.example.reminder.StudyReminderFrequency.DAILY, loaded.frequency)
    assertEquals(7, loaded.hour)
    assertEquals(30, loaded.minute)
    assertEquals(15, loaded.leadMinutes)
    assertEquals(30, loaded.dailyDurationMinutes)
    assertEquals("Qualités chrétiennes", loaded.focusTopic)
    assertEquals(7, loaded.effectiveDays().size)
    assertTrue(manager.getPersonalDailySummaryFr().contains("Tous les jours à 07h30 (30 min)"))
    assertTrue(manager.getPersonalDailySummaryFr().contains("Qualités chrétiennes"))

    // Si on est samedi 14 nov 2026 à 08h00, le prochain rappel DAILY doit tomber dimanche 15 nov à 07h15
    val satMorning = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.NOVEMBER, 14, 8, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val nextDailyCal = java.util.Calendar.getInstance().apply {
      timeInMillis = manager.computeNextTriggerMillis(loaded, satMorning.timeInMillis)
    }
    assertEquals(java.util.Calendar.SUNDAY, nextDailyCal.get(java.util.Calendar.DAY_OF_WEEK))
    assertEquals(7, nextDailyCal.get(java.util.Calendar.HOUR_OF_DAY))
    assertEquals(15, nextDailyCal.get(java.util.Calendar.MINUTE))

    // 2. Passage en semaine ouvrée (Lun - Ven) -> depuis samedi matin, le prochain rappel tombe lundi 16 nov à 07h15
    val weekdaysCfg = loaded.copy(frequency = com.example.reminder.StudyReminderFrequency.WEEKDAYS)
    manager.saveAndSchedule(com.example.reminder.StudyReminderType.PERSONAL_STUDY, weekdaysCfg)
    val loadedWeekdays = manager.getConfig(com.example.reminder.StudyReminderType.PERSONAL_STUDY)
    assertEquals(5, loadedWeekdays.effectiveDays().size)
    val nextWeekdayCal = java.util.Calendar.getInstance().apply {
      timeInMillis = manager.computeNextTriggerMillis(loadedWeekdays, satMorning.timeInMillis)
    }
    assertEquals(java.util.Calendar.MONDAY, nextWeekdayCal.get(java.util.Calendar.DAY_OF_WEEK))
    assertEquals(7, nextWeekdayCal.get(java.util.Calendar.HOUR_OF_DAY))
    assertEquals(15, nextWeekdayCal.get(java.util.Calendar.MINUTE))

    // 3. Désactivation propre
    manager.saveAndSchedule(
      com.example.reminder.StudyReminderType.PERSONAL_STUDY,
      loadedWeekdays.copy(enabled = false)
    )
    assertFalse(manager.getConfig(com.example.reminder.StudyReminderType.PERSONAL_STUDY).enabled)
  }

  @Test
  fun testPersonalStudyNotificationDispatchAndBootReschedule() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.reminder.StudyNotificationManager(context)
    val notificationManager =
      context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    val alarmManager =
      context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
    val shadowNotifManager = org.robolectric.Shadows.shadowOf(notificationManager)
    val shadowAlarmManager = org.robolectric.Shadows.shadowOf(alarmManager)

    shadowNotifManager.allNotifications.clear()

    manager.schedulePersonalDailyReminder(
      hour = 8,
      minute = 0,
      leadMinutes = 15,
      durationMinutes = 25,
      focusTopic = "Proverbes et sagesse",
      frequency = com.example.reminder.StudyReminderFrequency.DAILY
    )

    // 1. Vérifier la publication directe de la notification locale sur le canal dédié
    val latch = java.util.concurrent.CountDownLatch(1)
    manager.dispatchNotification(com.example.reminder.StudyReminderType.PERSONAL_STUDY) {
      latch.countDown()
    }
    assertTrue("La coroutine de notification doit se terminer rapidement", latch.await(5, java.util.concurrent.TimeUnit.SECONDS))

    val postedAfterDispatch = shadowNotifManager.allNotifications
    assertTrue(postedAfterDispatch.isNotEmpty())
    val personalNotif = postedAfterDispatch.last()
    assertEquals(
      com.example.reminder.StudyReminderType.PERSONAL_STUDY.channelId,
      personalNotif.channelId
    )
    val channel = notificationManager.getNotificationChannel("personal_study_reminders")
    assertEquals("Sessions d'Étude individuelle", channel?.name?.toString())

    // 2. Vérifier la réception d'un Broadcast de test via BibleReminderReceiver
    shadowNotifManager.allNotifications.clear()
    val testIntent = android.content.Intent(context, com.example.reminder.BibleReminderReceiver::class.java).apply {
      action = com.example.reminder.StudyNotificationManager.ACTION_STUDY_REMINDER
      putExtra(
        com.example.reminder.StudyNotificationManager.EXTRA_REMINDER_TYPE,
        com.example.reminder.StudyReminderType.PERSONAL_STUDY.code
      )
      putExtra(com.example.reminder.StudyNotificationManager.EXTRA_IS_TEST, true)
    }
    val receiver = com.example.reminder.BibleReminderReceiver()
    receiver.onReceive(context, testIntent)

    val deadline = System.currentTimeMillis() + 5_000L
    while (shadowNotifManager.allNotifications.isEmpty() && System.currentTimeMillis() < deadline) {
      Thread.sleep(50L)
    }
    assertTrue(
      "Le receiver doit poster la notification de test d'étude personnelle",
      shadowNotifManager.allNotifications.any { it.channelId == "personal_study_reminders" }
    )

    // 3. Vérifier la reprogrammation après redémarrage (ACTION_BOOT_COMPLETED)
    shadowAlarmManager.scheduledAlarms.clear()
    val bootIntent = android.content.Intent(android.content.Intent.ACTION_BOOT_COMPLETED)
    receiver.onReceive(context, bootIntent)
    assertTrue(
      "Une alarme doit être reprogrammée après BOOT_COMPLETED",
      shadowAlarmManager.scheduledAlarms.isNotEmpty()
    )
  }

  @Test
  fun testThemePreferencesLightDarkAndSystemPersistence() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // Par défaut au démarrage, le mode clair (dégradé beige lisible) doit être actif
    assertEquals(
      com.example.ui.theme.AppThemeMode.LIGHT,
      com.example.ui.theme.ThemePreferences.getThemeMode(context)
    )

    // Basculer depuis le mode clair vers sombre
    val toggledToDark = com.example.ui.theme.ThemePreferences.toggleLightDark(context, currentlyDark = false)
    assertEquals(com.example.ui.theme.AppThemeMode.DARK, toggledToDark)
    assertEquals(com.example.ui.theme.AppThemeMode.DARK, com.example.ui.theme.ThemePreferences.themeModeFlow.value)
    assertEquals(com.example.ui.theme.AppThemeMode.DARK, com.example.ui.theme.ThemePreferences.getThemeMode(context))

    // Basculer depuis le mode sombre vers clair (dégradé beige)
    val toggledToLight = com.example.ui.theme.ThemePreferences.toggleLightDark(context, currentlyDark = true)
    assertEquals(com.example.ui.theme.AppThemeMode.LIGHT, toggledToLight)
    assertEquals(com.example.ui.theme.AppThemeMode.LIGHT, com.example.ui.theme.ThemePreferences.themeModeFlow.value)
    assertEquals(com.example.ui.theme.AppThemeMode.LIGHT, com.example.ui.theme.ThemePreferences.getThemeMode(context))

    // Sélectionner explicitement le mode Système puis revenir en clair
    com.example.ui.theme.ThemePreferences.setThemeMode(context, com.example.ui.theme.AppThemeMode.SYSTEM)
    assertEquals(com.example.ui.theme.AppThemeMode.SYSTEM, com.example.ui.theme.ThemePreferences.getThemeMode(context))
    com.example.ui.theme.ThemePreferences.setThemeMode(context, com.example.ui.theme.AppThemeMode.LIGHT)
    assertEquals(com.example.ui.theme.AppThemeMode.LIGHT, com.example.ui.theme.ThemePreferences.getThemeMode(context))
  }

  @Test
  fun testThemesSectionCategoriesClickableMaterialsAndNoEmptyThemes() {
    // 1. Aucun thème sans matières à examiner dans le catalogue, la banque intégrée ni les suggestions adaptées
    assertTrue(
      "Tous les thèmes du catalogue doivent contenir des matières",
      com.example.data.local.StudyMaterialsCatalog.ALL_ENTRIES.all { it.materials.isNotBlank() }
    )
    assertTrue(
      "Tous les thèmes de CURATED_THEME_BANK doivent contenir des matières",
      StudyProgramSeedData.CURATED_THEME_BANK.all { it.materials.isNotBlank() && it.extraLinks.isNotEmpty() }
    )
    assertEquals(
      com.example.data.local.StudyMaterialsCatalog.ALL_ENTRIES.size,
      StudyProgramSeedData.CURATED_THEME_BANK.size
    )

    com.example.data.remote.FamilyType.entries.forEach { familyType ->
      val ages = if (familyType.supportsChildren) listOf(4, 9, 14) else emptyList()
      val suggestions = com.example.data.remote.FamilyProgramTailor.getTailoredSuggestions(
        familyTypeCode = familyType.code,
        childrenAges = ages
      )
      assertTrue(
        "Chaque suggestion pour ${familyType.code} doit avoir des matières et des liens cliquables",
        suggestions.all { it.materials.isNotBlank() && it.extraLinks.isNotEmpty() }
      )
    }

    // 2. Chaque thème possède des matières cliquables avec URL valide (https://) et une catégorie organisée
    com.example.data.local.StudyMaterialsCatalog.ALL_ENTRIES.forEach { entry ->
      val links = entry.resolveClickableMaterials()
      assertTrue("Liens cliquables manquants pour ${entry.id}", links.isNotEmpty())
      assertTrue(
        "URL invalide dans ${entry.id}",
        links.all { it.label.isNotBlank() && it.url.startsWith("https://") }
      )
    }

    val prophecies = com.example.data.local.StudyMaterialsCatalog.entriesByThemeCategory(
      com.example.data.local.StudyThemeCategory.PROPHETIES,
      onlyFromProvidedLinks = true
    )
    val etudeDieu = com.example.data.local.StudyMaterialsCatalog.entriesByThemeCategory(
      com.example.data.local.StudyThemeCategory.ETUDE_DE_DIEU,
      onlyFromProvidedLinks = true
    )
    val rechercheVerite = com.example.data.local.StudyMaterialsCatalog.entriesByThemeCategory(
      com.example.data.local.StudyThemeCategory.RECHERCHE_DE_VERITE,
      onlyFromProvidedLinks = true
    )
    assertEquals(18, prophecies.size) // 12 Isaïe I & II + 6 Daniel
    assertEquals(2, etudeDieu.size)   // Étude perspicace : personnages & notions doctrinales
    assertEquals(12, rechercheVerite.size) // 6 Recherche de Dieu + 6 Perspicace/Index
    assertEquals(32, prophecies.size + etudeDieu.size + rechercheVerite.size)

    // 3. Vérification Compose UI de StudyThemesSectionScreen (catégories + matières cliquables)
    var appliedFamilyTitle = ""
    composeTestRule.setContent {
      com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
        com.example.ui.study.StudyThemesSectionScreen(
          onApplyToFamily = { appliedFamilyTitle = it.title },
          onApplyToPersonal = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("study_themes_section_screen").assertIsDisplayed()
    composeTestRule.onNodeWithText("Thèmes d'étude & Matières").assertIsDisplayed()
    // Paramètres/filtres masqués par défaut pour maximiser la visibilité des thèmes
    composeTestRule.onNodeWithTag("themes_controls_panel").assertDoesNotExist()
    composeTestRule.onNodeWithTag("toggle_themes_controls_button").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("themes_controls_panel").assertIsDisplayed()

    composeTestRule.onNodeWithTag("theme_category_chip_PROPHETIES").assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_category_chip_ETUDE_DE_DIEU").assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_category_chip_RECHERCHE_DE_VERITE").assertIsDisplayed()

    // Filtrer sur les thèmes extraits des 6 liens + catégorie Prophéties et vérifier les matières cliquables
    composeTestRule.onNodeWithTag("filter_extracted_links_only").performClick()
    composeTestRule.onNodeWithTag("theme_category_chip_PROPHETIES").performClick()
    // Replier le panneau pour confirmer l'affichage du badge actif et la visibilité du programme
    composeTestRule.onNodeWithTag("toggle_themes_controls_button").performClick()
    composeTestRule.onNodeWithTag("themes_controls_panel").assertDoesNotExist()

    composeTestRule.onNodeWithTag("themes_section_list")
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("theme_section_card_isa1_1"))
    composeTestRule.onNodeWithTag("theme_section_card_isa1_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_material_link_isa1_1_0").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_material_link_isa1_1_1").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("apply_theme_family_isa1_1").performScrollTo().performClick()
    assertEquals("Un père, des fils rebelles & la sainteté de Jéhovah", appliedFamilyTitle)
  }

  @Test
  fun testThemeSearchByKeywordsTitleAndMaterialLabels() {
    // 1. Recherche insensible aux accents et multi-mots-clés sur titre + matières
    val isaBabylon = com.example.data.local.StudyMaterialsCatalog.filterEntries(query = "isaie babylone")
    assertTrue("La recherche 'isaie babylone' doit trouver au moins un thème", isaBabylon.isNotEmpty())
    assertTrue(isaBabylon.any { it.id == "isa1_5" || it.title.contains("Babylone", ignoreCase = true) })

    // 2. Recherche combinée par mots-clés présents dans les étiquettes cliquables / plans
    val statueResults = com.example.data.local.StudyMaterialsCatalog.filterEntries(query = "statue immense")
    assertTrue("La recherche sur matière cliquable 'statue immense' doit trouver Daniel ch. 4", statueResults.any { it.id == "dan_2" })

    // 3. Recherche accentuée / désaccentuée (« ame » doit trouver « âme »)
    val soulResults = com.example.data.local.StudyMaterialsCatalog.filterEntries(query = "ame")
    assertTrue("La recherche 'ame' doit trouver les thèmes sur l'âme", soulResults.isNotEmpty())

    // 4. Recherche combinée avec catégorie thématique et filtre non lus
    val prayerPerso = com.example.data.local.StudyMaterialsCatalog.filterEntries(
      themeCategory = com.example.data.local.StudyThemeCategory.VIE_CHRETIENNE_ET_EPREUVES,
      query = "priere"
    )
    assertTrue(prayerPerso.isNotEmpty())

    // 5. Requête introuvable retourne une liste vide
    val empty = com.example.data.local.StudyMaterialsCatalog.filterEntries(query = "xyzinexistant123")
    assertTrue(empty.isEmpty())
  }

  @Test
  fun testThemeMaterialProgressRoomPersistenceAndComposeUi() = runBlocking {
    val progressDao = db.themeMaterialProgressDao()
    val progressRepo = com.example.data.repository.ThemeMaterialProgressRepository(progressDao)

    val isa1 = com.example.data.local.StudyMaterialsCatalog.ALL_ENTRIES.first { it.id == "isa1_1" }
    val links = isa1.resolveClickableMaterials()
    assertTrue(links.size >= 2)

    // Initialement aucune matière lue
    val initialKeys = progressRepo.readMaterialKeys.first()
    assertTrue(initialKeys.isEmpty())
    val initialStats = com.example.data.local.StudyMaterialsCatalog.computeThemeCompletion(isa1, initialKeys)
    assertEquals(0, initialStats.readMaterials)
    assertEquals(0, initialStats.progressPercent)
    assertFalse(initialStats.isCompleted)

    // Cocher la 1re matière via Repository Room
    progressRepo.toggleMaterialRead(isa1, 0, links[0])
    val afterOne = progressRepo.readMaterialKeys.first()
    assertTrue(afterOne.contains(com.example.data.local.StudyMaterialsCatalog.materialProgressKey("isa1_1", 0)))
    val partialStats = com.example.data.local.StudyMaterialsCatalog.computeThemeCompletion(isa1, afterOne)
    assertEquals(1, partialStats.readMaterials)
    assertFalse(partialStats.isCompleted)

    // Tout cocher sur le thème
    progressRepo.setThemeAllMaterialsRead(isa1, isRead = true)
    val afterAll = progressRepo.readMaterialKeys.first()
    val completedStats = com.example.data.local.StudyMaterialsCatalog.computeThemeCompletion(isa1, afterAll)
    assertEquals(links.size, completedStats.readMaterials)
    assertEquals(100, completedStats.progressPercent)
    assertTrue(completedStats.isCompleted)

    // Tout décocher sur le thème
    progressRepo.setThemeAllMaterialsRead(isa1, isRead = false)
    val afterReset = progressRepo.readMaterialKeys.first()
    assertFalse(com.example.data.local.StudyMaterialsCatalog.computeThemeCompletion(isa1, afterReset).isCompleted)

    // Vérification Compose UI : recherche + cases à cocher + barre de progression + raccourci rappel
    var readKeysState by mutableStateOf(emptySet<String>())
    var reminderClicked = false
    composeTestRule.setContent {
      com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
        com.example.ui.study.StudyThemesSectionScreen(
          readMaterialKeys = readKeysState,
          onToggleMaterialRead = { entry, idx, _ ->
            val k = com.example.data.local.StudyMaterialsCatalog.materialProgressKey(entry.id, idx)
            readKeysState = if (readKeysState.contains(k)) readKeysState - k else readKeysState + k
          },
          onToggleThemeAllRead = { entry, markRead ->
            val keysForEntry = entry.resolveClickableMaterials().indices.map { idx ->
              com.example.data.local.StudyMaterialsCatalog.materialProgressKey(entry.id, idx)
            }.toSet()
            readKeysState = if (markRead) readKeysState + keysForEntry else readKeysState - keysForEntry
          },
          onOpenDailyReminderSettings = { reminderClicked = true },
          onApplyToFamily = {},
          onApplyToPersonal = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("toggle_themes_controls_button").performClick()
    composeTestRule.onNodeWithTag("themes_open_daily_reminder_button").performClick()
    assertTrue(reminderClicked)

    // Saisir un mot-clé dans la barre de recherche et vérifier l'affichage des résultats
    composeTestRule.onNodeWithTag("themes_section_search_input").performTextInput("Babylone")
    composeTestRule.onNodeWithTag("themes_search_results_count").assertIsDisplayed()
    composeTestRule.onNodeWithTag("themes_section_list")
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("theme_section_card_isa1_3"))
    composeTestRule.onNodeWithTag("theme_section_card_isa1_3").assertIsDisplayed()

    // Cocher une matière puis tout le thème et vérifier le texte de progression
    composeTestRule.onNodeWithTag("theme_material_checkbox_isa1_3_0").performScrollTo().performClick()
    val oneKey = com.example.data.local.StudyMaterialsCatalog.materialProgressKey("isa1_3", 0)
    assertTrue(readKeysState.contains(oneKey))

    composeTestRule.onNodeWithTag("toggle_theme_complete_isa1_3").performScrollTo().performClick()
    val isa3Stats = com.example.data.local.StudyMaterialsCatalog.computeThemeCompletion(
      com.example.data.local.StudyMaterialsCatalog.ALL_ENTRIES.first { it.id == "isa1_3" },
      readKeysState
    )
    assertTrue(isa3Stats.isCompleted)
  }

  @Test
  fun testBibleDailyReminderExactTimeAndPickerScheduling() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val bibleManager = com.example.reminder.BibleReminderManager(context)
    val alarmManager =
      context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
    val shadowAlarmManager = org.robolectric.Shadows.shadowOf(alarmManager)

    shadowAlarmManager.scheduledAlarms.clear()

    // 1. Planification d'un rappel quotidien d'étude biblique à une heure spécifique exacte (06h42)
    bibleManager.scheduleDailyReminders(
      hour = 6,
      minute = 42,
      remind1HourBefore = true,
      remind30MinBefore = false,
      remindAtExactTime = true
    )

    assertTrue(bibleManager.isReminderEnabled())
    assertEquals(6, bibleManager.getReminderHour())
    assertEquals(42, bibleManager.getReminderMinute())
    assertTrue(bibleManager.isRemindAtExactTimeEnabled())
    assertTrue(bibleManager.isRemind1HourBeforeEnabled())
    assertFalse(bibleManager.isRemind30MinBeforeEnabled())
    assertTrue(
      "Deux alarmes (06h42 exact et 05h42 1h avant) doivent être planifiées",
      shadowAlarmManager.scheduledAlarms.size >= 2
    )

    // 2. Vérifier le dialogue de planification quotidienne avec le sélecteur d'heure TimePicker M3
    composeTestRule.setContent {
      com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
        com.example.ui.study.PersonalStudyDailyPlannerDialog(
          isOpen = true,
          onClose = {}
        )
      }
    }
    composeTestRule.onNodeWithTag("personal_daily_time_picker_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("study_reminder_time_picker_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("confirm_study_time_picker_button").performClick()
  }

  @Test
  fun testThemeMaterialNotesRoomPersistenceAndComposeUi() = runBlocking {
    val noteDao = db.themeMaterialNoteDao()
    val noteRepo = com.example.data.repository.ThemeMaterialNoteRepository(noteDao)

    val entry = com.example.data.local.StudyMaterialsCatalog.ALL_ENTRIES.first { it.id == "isa1_3" }
    val links = entry.resolveClickableMaterials()
    assertTrue(links.isNotEmpty())
    val materialKey = com.example.data.local.StudyMaterialsCatalog.materialProgressKey(entry.id, 0)

    // 1. Vérifier persistance Room via Repository (enregistrement, mise à jour, suppression)
    assertTrue(noteRepo.notesByMaterialKey.first().isEmpty())

    noteRepo.saveNote(entry, 0, links[0], "  Méditation sur Isaïe 13 : fidélité de Jéhovah.  ")
    val afterSave = noteRepo.notesByMaterialKey.first()
    assertEquals(
      "Méditation sur Isaïe 13 : fidélité de Jéhovah.",
      afterSave[materialKey]?.noteContent
    )
    assertEquals(entry.title, afterSave[materialKey]?.themeTitle)
    assertEquals(links[0].label, afterSave[materialKey]?.materialLabel)

    noteRepo.deleteNote(materialKey)
    assertTrue(noteRepo.notesByMaterialKey.first().isEmpty())

    // 2. Vérifier Compose UI : bouton 'Prendre une note' sous la matière cliquable, dialogue, affichage et suppression
    var notesMap by mutableStateOf<Map<String, com.example.data.local.ThemeMaterialNoteEntity>>(emptyMap())

    composeTestRule.setContent {
      com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
        com.example.ui.study.StudyThemesSectionScreen(
          materialNotes = notesMap,
          onSaveMaterialNote = { targetEntry, idx, targetLink, text ->
            val key = com.example.data.local.StudyMaterialsCatalog.materialProgressKey(targetEntry.id, idx)
            val trimmed = text.trim()
            notesMap = if (trimmed.isEmpty()) {
              notesMap - key
            } else {
              notesMap + (key to com.example.data.local.ThemeMaterialNoteEntity(
                materialKey = key,
                themeId = targetEntry.id,
                themeTitle = targetEntry.title,
                materialIndex = idx,
                materialLabel = targetLink.label,
                noteContent = trimmed
              ))
            }
          },
          onDeleteMaterialNote = { key ->
            notesMap = notesMap - key
          },
          onApplyToFamily = {},
          onApplyToPersonal = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("toggle_themes_controls_button").performClick()
    composeTestRule.onNodeWithTag("themes_section_search_input").performTextInput("Babylone")
    composeTestRule.onNodeWithTag("themes_section_list")
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("theme_section_card_isa1_3"))

    // Le bouton 'Prendre une note' est affiché sous la matière cliquable
    composeTestRule.onNodeWithTag("take_note_button_isa1_3_0")
      .performScrollTo()
      .assertIsDisplayed()
      .assertTextContains("Prendre une note")
    composeTestRule.onNodeWithTag("take_note_button_isa1_3_0").performClick()

    // Saisir et enregistrer une réflexion personnelle
    composeTestRule.onNodeWithTag("theme_material_note_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_material_note_input")
      .performTextInput("Jéhovah prédit avec précision la chute de Babylone.")
    composeTestRule.onNodeWithTag("save_theme_material_note_button").performClick()

    // La réflexion enregistrée s'affiche directement sous la matière
    composeTestRule.onNodeWithTag("theme_material_note_card_isa1_3_0")
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_material_note_text_isa1_3_0", useUnmergedTree = true)
      .assertIsDisplayed()
    composeTestRule.onNodeWithText("Jéhovah prédit avec précision la chute de Babylone.").assertIsDisplayed()
    assertEquals(
      "Jéhovah prédit avec précision la chute de Babylone.",
      notesMap[materialKey]?.noteContent
    )

    // Modifier puis supprimer la réflexion
    composeTestRule.onNodeWithTag("take_note_button_isa1_3_0").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("theme_material_note_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("delete_theme_material_note_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()
    assertFalse(notesMap.containsKey(materialKey))
  }

  @Test
  fun testExportAllNotesDialogAndThemesButtonUi() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val themeNote = com.example.data.local.ThemeMaterialNoteEntity(
      materialKey = "dan_1#0",
      themeId = "dan_1",
      themeTitle = "Les jeunes Hébreux intègres à Babylone",
      materialIndex = 0,
      materialLabel = "Daniel — Chapitre 3",
      noteContent = "Rester ferme même sous pression."
    )
    val bibleReading = BibleReadingSeedData.initialReadings.first().copy(
      isCompleted = true,
      notes = "Le Seigneur est mon berger."
    )

    var openExportDialog by mutableStateOf(false)
    composeTestRule.setContent {
      com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
        com.example.ui.study.StudyThemesSectionScreen(
          materialNotes = mapOf(themeNote.materialKey to themeNote),
          onOpenNotesExport = { openExportDialog = true },
          onApplyToFamily = {},
          onApplyToPersonal = {}
        )
        if (openExportDialog) {
          com.example.ui.study.NotesExportDialog(
            bibleNotes = listOf(bibleReading),
            familyNotes = emptyList(),
            personalNotes = emptyList(),
            calendarNotes = emptyList(),
            themeMaterialNotes = listOf(themeNote),
            onDismiss = { openExportDialog = false }
          )
        }
      }
    }

    // 1. Le bouton Exporter dans Thèmes & Matières est accessible après ouverture du panneau d'outils
    composeTestRule.onNodeWithTag("toggle_themes_controls_button").performClick()
    composeTestRule.onNodeWithTag("themes_open_export_notes_button")
      .assertIsDisplayed()
      .performClick()

    // 2. Vérifier toutes les options de sauvegarde et partage (PDF + Texte + Presse-papiers + Imprimer)
    composeTestRule.onNodeWithTag("notes_export_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithText("2 note(s) prête(s) à être exportée(s) :", substring = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("export_pdf_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_pdf_device_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("export_txt_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_txt_device_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("copy_all_notes_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("print_notes_pdf_button").performScrollTo().assertIsDisplayed()

    // 3. Copier toutes les notes dans le presse-papiers vérifie le contenu unifié
    composeTestRule.onNodeWithTag("copy_all_notes_button").performClick()
    composeTestRule.waitForIdle()
    assertFalse(openExportDialog)
    val copiedText = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
    assertTrue(copiedText.contains("Le Seigneur est mon berger."))
    assertTrue(copiedText.contains("Rester ferme même sous pression."))
    assertTrue(copiedText.contains("Daniel — Chapitre 3"))
  }

  @Test
  fun testWeeklyStudyDashboardHelperAndComposeUi(): Unit = runBlocking {
    val refCal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.NOVEMBER, 18, 12, 0, 0) // Mercredi 18 nov 2026
      set(java.util.Calendar.MILLISECOND, 0)
    }
    fun dayMillis(year: Int, monthZero: Int, day: Int): Long =
      java.util.Calendar.getInstance().apply {
        set(year, monthZero, day, 10, 0, 0)
        set(java.util.Calendar.MILLISECOND, 0)
      }.timeInMillis

    // 1. Cas vide : 0 matières étudiées
    val emptySummary = com.example.ui.study.WeeklyStudyStatsHelper.computeWeeklySummary(
      readMaterials = emptyList(),
      weeksCount = 4,
      referenceTimeMillis = refCal.timeInMillis
    )
    assertEquals(4, emptySummary.buckets.size)
    assertEquals(0, emptySummary.totalStudiedInPeriod)
    assertEquals(0, emptySummary.currentWeeklyStreak)
    assertEquals("À démarrer", emptySummary.regularityLabelFr)

    // 2. Matières étudiées sur 3 semaines consécutives (semaine actuelle : 2, S-1 : 3, S-2 : 1)
    val sampleMaterials = listOf(
      com.example.data.local.ThemeMaterialProgressEntity("isa1_1#0", "isa1_1", 0, "Isaïe I — Ch. 1", true, dayMillis(2026, java.util.Calendar.NOVEMBER, 17)),
      com.example.data.local.ThemeMaterialProgressEntity("isa1_1#1", "isa1_1", 1, "Isaïe I — Ch. 2", true, dayMillis(2026, java.util.Calendar.NOVEMBER, 18)),
      com.example.data.local.ThemeMaterialProgressEntity("dan_1#0", "dan_1", 0, "Daniel — Ch. 3", true, dayMillis(2026, java.util.Calendar.NOVEMBER, 10)),
      com.example.data.local.ThemeMaterialProgressEntity("dan_2#0", "dan_2", 0, "Daniel — Ch. 4", true, dayMillis(2026, java.util.Calendar.NOVEMBER, 12)),
      com.example.data.local.ThemeMaterialProgressEntity("dan_2#1", "dan_2", 1, "Perspicace — Neboukadnetsar", true, dayMillis(2026, java.util.Calendar.NOVEMBER, 14)),
      com.example.data.local.ThemeMaterialProgressEntity("rel_1#0", "rel_1", 0, "Recherche de Dieu — Ch. 1", true, dayMillis(2026, java.util.Calendar.NOVEMBER, 4))
    )

    val summary4 = com.example.ui.study.WeeklyStudyStatsHelper.computeWeeklySummary(
      readMaterials = sampleMaterials,
      weeksCount = 4,
      referenceTimeMillis = refCal.timeInMillis
    )
    assertEquals(listOf(0, 1, 3, 2), summary4.buckets.map { it.count })
    assertEquals(6, summary4.totalStudiedInPeriod)
    assertEquals(2, summary4.currentWeekCount)
    assertEquals(3, summary4.maxCountInPeriod)
    assertEquals(3, summary4.activeWeeksCount)
    assertEquals(3, summary4.currentWeeklyStreak)
    assertEquals(75, summary4.regularityPercent)
    assertEquals("Très régulier", summary4.regularityLabelFr)
    assertTrue(summary4.buckets.last().isCurrentWeek)
    assertEquals(listOf("Isaïe I — Ch. 2", "Isaïe I — Ch. 1"), summary4.buckets.last().materialLabels)

    // 3. Vérifier la persistance Room via observeReadMaterials()
    val progressDao = db.themeMaterialProgressDao()
    val progressRepo = com.example.data.repository.ThemeMaterialProgressRepository(progressDao)
    progressDao.upsertAll(sampleMaterials)
    val observed = progressRepo.readMaterials.first()
    assertEquals(6, observed.size)

    // 4. Vérifier Compose UI : affichage graphique vide -> actif, sélecteur de période et navigation entre semaines
    val now = System.currentTimeMillis()
    val liveMaterials = listOf(
      com.example.data.local.ThemeMaterialProgressEntity("isa1_3#0", "isa1_3", 0, "Isaïe I — Ch. 13", true, now),
      com.example.data.local.ThemeMaterialProgressEntity(
        "isa1_3#1",
        "isa1_3",
        1,
        "Perspicace — Babylone",
        true,
        now - (7L * 24 * 60 * 60 * 1000)
      )
    )
    var materialsState by mutableStateOf<List<com.example.data.local.ThemeMaterialProgressEntity>>(emptyList())

    composeTestRule.setContent {
      com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
        androidx.compose.foundation.layout.Column(
          modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
          com.example.ui.study.WeeklyStudyDashboardCard(
            readMaterials = materialsState
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("weekly_study_dashboard_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("weekly_study_bar_chart").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("weekly_chart_empty_tip").performScrollTo().assertIsDisplayed()

    materialsState = liveMaterials
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("weekly_chart_tooltip").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("weekly_tooltip_count").assertTextContains("1 matière étudiée")

    // Changer de fenêtre temporelle (4 sem. / 12 sem.) et naviguer à la semaine précédente
    composeTestRule.onNodeWithTag("weekly_chart_range_4").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("weekly_chart_prev_week").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Perspicace — Babylone").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("weekly_chart_range_12").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("weekly_study_bar_chart").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun testJwOrgAgentStrictDomainSearchAndSanitization() = runBlocking {
    // 1. Vérifier le contrôle strict du domaine jw.org et wol.jw.org/fr/wol/h/r30/lp-f
    assertTrue(com.example.data.remote.JwOrgAgentSearchService.isStrictlyJwOrgUrl("https://www.jw.org/fr/la-bible-et-vous/couples-et-familles/"))
    assertTrue(com.example.data.remote.JwOrgAgentSearchService.isStrictlyJwOrgUrl("https://wol.jw.org/fr/wol/h/r30/lp-f"))
    assertTrue(com.example.data.remote.JwOrgAgentSearchService.isStrictlyJwOrgUrl("https://wol.jw.org/fr/wol/d/r30/lp-f/1102000020"))
    assertTrue(com.example.data.remote.JwOrgAgentSearchService.isWolJwOrgUrl("https://wol.jw.org/fr/wol/h/r30/lp-f"))
    assertFalse(com.example.data.remote.JwOrgAgentSearchService.isWolJwOrgUrl("https://www.jw.org/fr/bibliotheque/"))
    assertFalse(com.example.data.remote.JwOrgAgentSearchService.isStrictlyJwOrgUrl("https://fr.wikipedia.org/wiki/Bible"))
    assertFalse(com.example.data.remote.JwOrgAgentSearchService.isStrictlyJwOrgUrl("https://evil-jw.org.example.com/fr/"))
    assertFalse(com.example.data.remote.JwOrgAgentSearchService.isStrictlyJwOrgUrl("javascript:alert(1)"))

    val sanitized = com.example.ui.agent.JwOrgAgentViewModel.sanitizeOnlyJwOrgUrls(
      "Sources : https://www.jw.org/fr/bibliotheque/ et https://wol.jw.org/fr/wol/h/r30/lp-f mais pas https://example.com/article"
    )
    assertTrue(sanitized.contains("https://www.jw.org/fr/bibliotheque/"))
    assertTrue(sanitized.contains("https://wol.jw.org/fr/wol/h/r30/lp-f"))
    assertFalse(sanitized.contains("https://example.com/article"))
    assertTrue(sanitized.contains("[lien externe retiré — jw.org uniquement]"))

    // 2. Vérifier le filtrage HTML strictement limité à jw.org & wol.jw.org/fr/wol/h/r30/lp-f
    val service = com.example.data.remote.JwOrgAgentSearchService()
    val sampleHtml = """
      <html>
        <head><title>Comment cultiver la patience en famille | JW.ORG</title></head>
        <body>
          <h1>Comment cultiver la patience en famille</h1>
          <p>En méditant Proverbes 14:29 et Colossiens 3:12-14, toute la famille apprend à garder son calme.</p>
          <a href="/fr/la-bible-et-vous/couples-et-familles/cultiver-la-patience/">Cultiver la patience dans votre foyer</a>
          <a href="https://external-site.org/autre-article/">Lien externe interdit</a>
        </body>
      </html>
    """.trimIndent()
    val links = service.parseJwOrgPageLinks(sampleHtml, "Pour la famille")
    assertEquals(1, links.size)
    assertEquals("https://www.jw.org/fr/la-bible-et-vous/couples-et-familles/cultiver-la-patience/", links[0].url)
    assertTrue(links[0].estimatedDurationMinutes >= 60)

    val wolSampleHtml = """
      <html>
        <head><title>Accueil — Bibliothèque en ligne Watchtower | WOL</title></head>
        <body>
          <a href="/fr/wol/d/r30/lp-f/1200003425">Patience — Étude perspicace des Écritures</a>
          <a href="/fr/wol/library/r30/lp-f/toutes-les-publications/index">Index des publications des Témoins de Jéhovah</a>
          <a href="https://evil-site.com/test">Lien externe interdit</a>
        </body>
      </html>
    """.trimIndent()
    val wolLinks = service.parseJwOrgPageLinks(
      wolSampleHtml,
      "Accueil WOL (wol.jw.org)",
      baseUrl = com.example.data.remote.JwOrgAgentSearchService.WOL_FR_HOME_URL
    )
    assertEquals(2, wolLinks.size)
    assertEquals("https://wol.jw.org/fr/wol/d/r30/lp-f/1200003425", wolLinks[0].url)
    assertTrue(wolLinks.all { com.example.data.remote.JwOrgAgentSearchService.isWolJwOrgUrl(it.url) })
    assertTrue(wolLinks.all { it.estimatedDurationMinutes >= 60 })

    val details = service.parsePageDetails(sampleHtml)
    assertEquals("Comment cultiver la patience en famille", details.title)
    assertTrue(details.verses.any { it.contains("Proverbes 14:29") })
    assertTrue(details.verses.any { it.contains("Colossiens 3:12") })

    // 3. Vérifier que la recherche s'appuie sur jw.org et wol.jw.org et garantit >= 1h d'étude par source
    val foundReport = service.searchJwOrgOnly(
      userQuery = "culte familial patience",
      mode = com.example.data.remote.JwAgentStudyMode.FAMILY_WORSHIP,
      familySummary = "Couple avec 2 enfants (6 ans, 10 ans)",
      childrenAges = listOf(6, 10),
      cachedArticles = emptyList(),
      isOnline = false
    )
    assertTrue(foundReport.queriesExecuted.any { it.contains("site:jw.org") })
    assertTrue(foundReport.queriesExecuted.any { it.contains("site:wol.jw.org/fr/wol/h/r30/lp-f") })
    assertTrue(foundReport.sources.isNotEmpty())
    assertTrue(foundReport.sources.all { com.example.data.remote.JwOrgAgentSearchService.isStrictlyJwOrgUrl(it.url) })
    assertTrue(foundReport.sources.all { it.estimatedDurationMinutes >= 60 })

    val emptyReport = service.searchJwOrgOnly(
      userQuery = "cryptomonnaie blockchain trading",
      mode = com.example.data.remote.JwAgentStudyMode.PERSONAL_STUDY,
      familySummary = "Couple seul",
      childrenAges = emptyList(),
      cachedArticles = emptyList(),
      isOnline = false
    )
    assertTrue(emptyReport.queriesExecuted.any { it.contains("site:jw.org") })
    assertTrue(emptyReport.queriesExecuted.any { it.contains("site:wol.jw.org") })
    assertTrue(emptyReport.sources.isEmpty())
  }

  @Test
  fun testJwOrgAgentWolHomepageParsingAndMinimumOneHourStudyEnforcement() {
    // 1. Parsing WOL dans JwOrgContentService
    val contentService = com.example.data.remote.JwOrgContentService()
    val wolHomeHtml = """
      <html>
        <body>
          <a href="/fr/wol/d/r30/lp-f/1102000025">Isaïe ch. 1 — Un prophète ancien au message moderne</a>
          <a href="/fr/wol/d/r30/lp-f/1200001480">La foi : définition et exemples bibliques</a>
        </body>
      </html>
    """.trimIndent()
    val cachedWolArticles = contentService.parseJwOrgHtmlLinks(
      html = wolHomeHtml,
      timestamp = 1_700_000_000_000L,
      baseUrl = com.example.data.remote.JwOrgContentService.WOL_FR_HOME_URL
    )
    assertEquals(2, cachedWolArticles.size)
    assertTrue(cachedWolArticles.all { it.url.startsWith("https://wol.jw.org/fr/wol/") })

    // 2. Conversion d'une source wol.jw.org en StudyThemeIdea : >= 60 min garanti + plan complet
    val wolSrc = com.example.data.remote.JwOrgVerifiedSource(
      title = "La foi : définition et exemples bibliques",
      url = "https://wol.jw.org/fr/wol/d/r30/lp-f/1200001480",
      sectionLabel = "Accueil WOL (wol.jw.org)",
      snippet = "Article encyclopédique de la Bibliothèque en ligne Watchtower.",
      citedVerses = listOf("Hébreux 11:1, 6"),
      isLiveVerified = true,
      estimatedDurationMinutes = 30 // Même si inférieur à 60 en entrée, doit être relevé à >= 60
    )
    val wolIdea = com.example.ui.agent.JwOrgAgentViewModel.toStudyThemeIdea(
      source = wolSrc,
      mode = com.example.data.remote.JwAgentStudyMode.PERSONAL_STUDY
    )
    assertTrue(wolIdea.estimatedDurationMinutes >= 60)
    assertTrue(wolIdea.studyPlan.contains("1 heure") || wolIdea.studyPlan.contains("1 h 00"))
    assertTrue(wolIdea.studyPlan.contains("wol.jw.org"))
    assertTrue(wolIdea.extraLinks.any { it.url == "https://wol.jw.org/fr/wol/h/r30/lp-f" })

    // 3. Si Gemini mentionne une durée < 60 min (ex. 25 min), enforceMinimumOneHourInMarkdown relève automatiquement à >= 1h
    val rawShortMarkdown = """
      ### 1. La foi : définition et exemples bibliques
      - Lien : https://wol.jw.org/fr/wol/d/r30/lp-f/1200001480
      - Durée : 25 min
      - Objectif : Comprendre Hébreux 11:1, 6.
    """.trimIndent()
    val enforcedMarkdown = com.example.ui.agent.JwOrgAgentViewModel.enforceMinimumOneHourInMarkdown(
      markdown = rawShortMarkdown,
      sources = listOf(wolSrc),
      mode = com.example.data.remote.JwAgentStudyMode.PERSONAL_STUDY
    )
    assertFalse(enforcedMarkdown.contains("Durée : 25 min"))
    assertTrue(enforcedMarkdown.contains("1 h 00 (60 min minimum)"))
    assertTrue(enforcedMarkdown.contains("Programme complet d'au moins 1 heure"))
    assertTrue((com.example.ui.agent.JwOrgAgentViewModel.parseDurationMinutes(enforcedMarkdown) ?: 0) >= 60)
  }

  @Test
  fun testJwOrgAgentScreenComposeUi() {
    val studyRepo = StudyProgramRepository(studyDao)
    val vm = createTestVm { com.example.ui.agent.JwOrgAgentViewModel(studyRepo) }
    vm.updateFamilyContext("Couple avec 1 enfant (8 ans)", listOf(8))

    var closed = false
    composeTestRule.setContent {
      com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
        com.example.ui.agent.JwOrgAgentScreen(
          viewModel = vm,
          onClose = { closed = true },
          onApplyToFamily = {},
          onApplyToPersonal = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("jw_org_agent_screen").assertIsDisplayed()
    composeTestRule.onNodeWithText("Agent jw.org & WOL").assertIsDisplayed()
    composeTestRule.onNodeWithText("jw.org · wol").assertIsDisplayed()
    composeTestRule.onNodeWithTag("jw_agent_open_wol_home_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("jw_agent_mode_family").performClick()
    composeTestRule.waitForIdle()
    assertEquals(com.example.data.remote.JwAgentStudyMode.FAMILY_WORSHIP, vm.uiState.value.selectedMode)

    composeTestRule.onNodeWithTag("jw_agent_input_field").assertIsDisplayed()
    composeTestRule.onNodeWithTag("jw_agent_send_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("jw_agent_back_button").performClick()
    assertTrue(closed)
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testJwOrgAgentThemeExtractionAndPlanningInsertion() = runBlocking {
    val src1 = com.example.data.remote.JwOrgVerifiedSource(
      title = "Cultiver la patience dans votre foyer",
      url = "https://www.jw.org/fr/la-bible-et-vous/couples-et-familles/patience/",
      sectionLabel = "Pour la famille",
      snippet = "Principes bibliques pour garder son calme.",
      citedVerses = listOf("Proverbes 14:29", "Colossiens 3:12")
    )
    val src2 = com.example.data.remote.JwOrgVerifiedSource(
      title = "Fortifier sa foi par la prière quotidienne",
      url = "https://wol.jw.org/fr/wol/d/r30/lp-f/1200003538",
      sectionLabel = "Bibliothèque WOL (wol.jw.org)",
      snippet = "Comment prier avec persévérance.",
      citedVerses = listOf("Philippiens 4:6, 7"),
      estimatedDurationMinutes = 75
    )
    val msg = com.example.ui.agent.JwAgentChatMessage(
      isUser = false,
      text = """
        ### 1. Cultiver la patience dans votre foyer
        - Lien : https://www.jw.org/fr/la-bible-et-vous/couples-et-familles/patience/
        - Activité : Jeu de rôle en famille sur Proverbes 14:29.
        - Durée : 30 min

        ### 2. Fortifier sa foi par la prière quotidienne
        - Lien : https://wol.jw.org/fr/wol/d/r30/lp-f/1200003538
        - Durée : 1 h 15 (75 min)
        - Objectif : Méditer Philippiens 4:6, 7.
      """.trimIndent(),
      verifiedSources = listOf(src1, src2),
      mode = com.example.data.remote.JwAgentStudyMode.BOTH
    )

    val proposed = com.example.ui.agent.JwOrgAgentViewModel.extractThemesForPlanning(msg)
    assertEquals(2, proposed.size)
    assertEquals("Cultiver la patience dans votre foyer", proposed[0].idea.title)
    assertEquals("https://www.jw.org/fr/la-bible-et-vous/couples-et-familles/patience/", proposed[0].idea.sourceUrl)
    assertTrue(proposed[0].idea.references.contains("Proverbes 14:29"))
    // Garantie >= 60 minutes même si le texte initial indiquait 30 min
    assertTrue(proposed[0].idea.estimatedDurationMinutes >= 60)
    assertTrue(proposed[0].idea.studyPlan.contains("1 h 00") || proposed[0].idea.studyPlan.contains("60 min"))
    assertTrue(proposed[0].idea.extraLinks.any { com.example.data.remote.JwOrgAgentSearchService.isWolJwOrgUrl(it.url) })
    assertTrue(proposed[1].idea.estimatedDurationMinutes >= 75)
    assertEquals("https://wol.jw.org/fr/wol/d/r30/lp-f/1200003538", proposed[1].idea.sourceUrl)

    val testDispatcher = UnconfinedTestDispatcher()
    kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
    try {
      val studyRepo = StudyProgramRepository(studyDao)
      studyRepo.ensureHorizonSeeded()
      val familyVm = createTestVm { com.example.ui.study.CulteFamilialViewModel(studyRepo) }
      val personalVm = createTestVm { com.example.ui.study.EtudeIndividuelleViewModel(studyRepo) }

      val familySessions = studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_FAMILY).first()
      val personalSessions = studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_PERSONAL).first()

      var insertedProfile: String? = null
      var insertedSessionId: String? = null
      var insertedNewDate: Triple<Int, Int, Int>? = null
      var insertedIdeaTitle: String? = null

      // Test Compose UI : sélectionner une séance du programme Culte familial
      composeTestRule.setContent {
        com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
          com.example.ui.agent.JwAgentInsertPlanningDialog(
            themes = proposed,
            initialSelectedIndex = 0,
            initialTargetProfile = StudyProgramSeedData.PROFILE_FAMILY,
            familySessions = familySessions,
            personalSessions = personalSessions,
            onDismiss = {},
            onConfirmExistingSession = { profile, session, idea ->
              insertedProfile = profile
              insertedSessionId = session.id
              insertedIdeaTitle = idea.title
              familyVm.applyThemeToSession(session, idea)
            },
            onConfirmNewDate = { profile, year, month, day, idea ->
              insertedProfile = profile
              insertedNewDate = Triple(year, month, day)
              insertedIdeaTitle = idea.title
              personalVm.insertThemeOnDate(idea, year, month, day)
            }
          )
        }
      }

      composeTestRule.onNodeWithTag("jw_agent_insert_planning_dialog").assertIsDisplayed()
      val targetSession = familySessions.first { !it.isCompleted }
      composeTestRule.onNodeWithTag("plan_session_item_${targetSession.id}").performClick()
      composeTestRule.onNodeWithTag("confirm_insert_planning_button").performClick()
      composeTestRule.waitForIdle()

      assertEquals(StudyProgramSeedData.PROFILE_FAMILY, insertedProfile)
      assertEquals(targetSession.id, insertedSessionId)
      assertEquals("Cultiver la patience dans votre foyer", insertedIdeaTitle)

      val updatedFamilySession = withTimeout(5_000L) {
        studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_FAMILY)
          .first { list -> list.any { it.id == targetSession.id && it.theme == "Cultiver la patience dans votre foyer" } }
          .first { it.id == targetSession.id }
      }
      assertEquals("https://www.jw.org/fr/la-bible-et-vous/couples-et-familles/patience/", updatedFamilySession.jwOrgSuggestedUrl)

      // Test insertion à une date précise en Étude individuelle
      personalVm.insertThemeOnDate(
        idea = proposed[1].idea,
        year = 2026,
        monthZeroIndexed = java.util.Calendar.NOVEMBER,
        dayOfMonth = 28
      )
      val createdPersonal = withTimeout(5_000L) {
        studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_PERSONAL)
          .first { list -> list.any { it.id.contains("_cal_") && it.theme == "Fortifier sa foi par la prière quotidienne" } }
          .first { it.id.contains("_cal_") && it.theme == "Fortifier sa foi par la prière quotidienne" }
      }
      assertEquals("2026-11-28", createdPersonal.mondayDateIso)
      assertEquals("https://wol.jw.org/fr/wol/d/r30/lp-f/1200003538", createdPersonal.jwOrgSuggestedUrl)
      assertTrue(createdPersonal.notes.contains("1 h") || createdPersonal.notes.contains("60 min"))
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @Test
  fun testPreachingProfileSettingsFormAndAutoGoals() {
    var savedProfile = com.example.data.remote.ServiceProfile.PUBLISHER
    val initialUser = com.example.data.remote.UserProfileDoc(
      id = "u1",
      userId = "u1",
      displayName = "David",
      email = "david@example.com",
      familyType = "couple",
      serviceProfile = com.example.data.remote.ServiceProfile.PUBLISHER.code,
      onboardingCompleted = true
    )

    composeTestRule.setContent {
      com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
        com.example.ui.auth.FamilyProfileConfigScreen(
          userProfile = initialUser,
          familyHousehold = null,
          isAdmin = false,
          isSaving = false,
          onNavigateBack = {},
          onSaveComposition = { _, _, _ -> },
          onOpenAdminModeration = {},
          onSignOut = {},
          onSaveServiceProfile = { savedProfile = it }
        )
      }
    }

    // 1. Par défaut Proclamateur (suivi libre)
    composeTestRule.onNodeWithTag("settings_service_profile_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_computed_monthly_goal").assertTextContains("Suivi libre (0h)", substring = true)
    composeTestRule.onNodeWithTag("settings_computed_annual_goal").assertTextContains("Non requis", substring = true)

    // 2. Pionnier auxiliaire : basculer 15h et 30h (aucun objectif annuel)
    composeTestRule.onNodeWithTag("service_category_auxiliary_pioneer").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_computed_monthly_goal").assertTextContains("30h / mois", substring = true)
    composeTestRule.onNodeWithTag("settings_computed_annual_goal").assertTextContains("Non requis", substring = true)
    composeTestRule.onNodeWithTag("service_tier_aux_15").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_computed_monthly_goal").assertTextContains("15h / mois", substring = true)

    // 3. Pionnier permanent : calcul automatique 50h/mois et 600h/an
    composeTestRule.onNodeWithTag("service_category_regular_pioneer").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_computed_monthly_goal").assertTextContains("50h / mois", substring = true)
    composeTestRule.onNodeWithTag("settings_computed_annual_goal").assertTextContains("600h / an", substring = true)

    // 4. Pionnier spécial : 90h (1080h/an) et 100h (1200h/an)
    composeTestRule.onNodeWithTag("service_category_special_pioneer").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_computed_monthly_goal").assertTextContains("100h / mois", substring = true)
    composeTestRule.onNodeWithTag("settings_computed_annual_goal").assertTextContains("1200h / an", substring = true)
    composeTestRule.onNodeWithTag("service_tier_special_90").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_computed_monthly_goal").assertTextContains("90h / mois", substring = true)
    composeTestRule.onNodeWithTag("settings_computed_annual_goal").assertTextContains("1080h / an", substring = true)

    // 5. Missionnaire : 90h (1080h/an) et 100h (1200h/an) + enregistrement
    composeTestRule.onNodeWithTag("service_category_missionary").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_computed_monthly_goal").assertTextContains("100h / mois", substring = true)
    composeTestRule.onNodeWithTag("settings_computed_annual_goal").assertTextContains("1200h / an", substring = true)
    composeTestRule.onNodeWithTag("save_service_profile_button").performScrollTo().performClick()
    assertEquals(com.example.data.remote.ServiceProfile.MISSIONARY_100, savedProfile)
  }

  @Test
  fun testServiceMilestoneDetectorCrossings() {
    // Crossing 25% for Regular Pioneer (50h)
    val m25 = com.example.ui.service.ServiceMilestoneDetector.detectCrossedMilestone(
      profile = com.example.data.remote.ServiceProfile.REGULAR_50,
      previousMonthlyMinutes = 10 * 60,
      newMonthlyMinutes = 13 * 60,
      previousMonthlyPercent = 20,
      newMonthlyPercent = 26,
      previousAnnualPercent = 20,
      newAnnualPercent = 20
    )
    assertEquals("25 %", m25?.badgeLabel)
    assertFalse(m25?.isFullGoalReached ?: true)

    // Crossing 100% goal
    val m100 = com.example.ui.service.ServiceMilestoneDetector.detectCrossedMilestone(
      profile = com.example.data.remote.ServiceProfile.AUX_30,
      previousMonthlyMinutes = 26 * 60,
      newMonthlyMinutes = 30 * 60,
      previousMonthlyPercent = 86,
      newMonthlyPercent = 100,
      previousAnnualPercent = 0,
      newAnnualPercent = 0
    )
    assertEquals("100 %", m100?.badgeLabel)
    assertTrue(m100?.isFullGoalReached == true)

    // No milestone crossed when updating within same tier
    val sameTier = com.example.ui.service.ServiceMilestoneDetector.detectCrossedMilestone(
      profile = com.example.data.remote.ServiceProfile.REGULAR_50,
      previousMonthlyMinutes = 15 * 60,
      newMonthlyMinutes = 18 * 60,
      previousMonthlyPercent = 30,
      newMonthlyPercent = 36,
      previousAnnualPercent = 5,
      newAnnualPercent = 6
    )
    org.junit.Assert.assertNull(sameTier)

    // Free publisher crossing 10h milestone
    val free10h = com.example.ui.service.ServiceMilestoneDetector.detectCrossedMilestone(
      profile = com.example.data.remote.ServiceProfile.PUBLISHER,
      previousMonthlyMinutes = 8 * 60,
      newMonthlyMinutes = 11 * 60,
      previousMonthlyPercent = 0,
      newMonthlyPercent = 0,
      previousAnnualPercent = 0,
      newAnnualPercent = 0
    )
    assertEquals("10h", free10h?.badgeLabel)
  }

  @Test
  fun testServiceDashboardFluidAnimationsOnHourAndMilestoneUpdates() {
    fun buildState(predMinutes: Int, clhMinutes: Int = 0): com.example.ui.service.ServiceReportUiState {
      val breakdown = mapOf(
        com.example.data.remote.ServiceActivityType.PREDICATION to predMinutes,
        com.example.data.remote.ServiceActivityType.CLH to clhMinutes,
        com.example.data.remote.ServiceActivityType.LDC to 0,
        com.example.data.remote.ServiceActivityType.FORMATION to 0,
        com.example.data.remote.ServiceActivityType.AUTRES to 0
      )
      val total = predMinutes + clhMinutes
      val summary = com.example.ui.service.ServiceDashboardCalculator.compute(
        serviceProfile = com.example.data.remote.ServiceProfile.REGULAR_50,
        monthlyMinutesTotal = total,
        annualMinutesTotal = total,
        breakdownByActivity = breakdown,
        selectedYear = 2026,
        selectedMonthZero = 10
      )
      return com.example.ui.service.ServiceReportUiState(
        selectedYear = 2026,
        selectedMonthZero = 10,
        monthKey = "2026-11",
        monthLabelFr = "Novembre 2026",
        serviceProfile = com.example.data.remote.ServiceProfile.REGULAR_50,
        monthlyMinutesTotal = total,
        annualMinutesTotal = total,
        breakdownByActivity = breakdown,
        dashboard = summary
      )
    }

    var uiState by mutableStateOf(buildState(predMinutes = 20 * 60)) // 40%
    composeTestRule.mainClock.autoAdvance = false

    composeTestRule.setContent {
      com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
        androidx.compose.foundation.layout.Column(
          modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
          com.example.ui.service.ServiceMonthlyDashboardCard(
            uiState = uiState,
            onAddHoursClick = {},
            onOpenProfilePicker = {},
            onUpdateBibleStudiesCount = {},
            onShareReportClick = {}
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.mainClock.advanceTimeBy(100L)
    composeTestRule.onNodeWithText("40%").assertIsDisplayed()
    composeTestRule.onNodeWithTag("service_milestone_banner").assertDoesNotExist()

    // Mise à jour des heures : +10h -> franchit le palier des 50% (30h / 50h = 60%)
    uiState = buildState(predMinutes = 26 * 60, clhMinutes = 4 * 60)
    composeTestRule.waitForIdle()
    composeTestRule.mainClock.advanceTimeBy(800L)
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("service_hours_delta_pill").assertIsDisplayed()
    composeTestRule.onNodeWithTag("service_hours_delta_pill").assertTextContains("+10h", substring = true)
    composeTestRule.onNodeWithTag("service_milestone_banner").assertIsDisplayed()
    composeTestRule.onNodeWithText("Mi-parcours atteint", substring = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("60%").assertIsDisplayed()

    // Deuxième mise à jour : atteint 100% (50h / 50h)
    uiState = buildState(predMinutes = 42 * 60, clhMinutes = 8 * 60)
    composeTestRule.waitForIdle()
    composeTestRule.mainClock.advanceTimeBy(800L)
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("service_hours_delta_pill").assertTextContains("+20h", substring = true)
    composeTestRule.onNodeWithTag("service_milestone_banner").assertIsDisplayed()
    composeTestRule.onNodeWithText("Objectif mensuel atteint !", substring = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("100%").assertIsDisplayed()

    // Fermeture manuelle du bandeau de palier
    composeTestRule.onNodeWithTag("dismiss_milestone_banner_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.mainClock.advanceTimeBy(400L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("service_milestone_banner").assertDoesNotExist()
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testBibleReadingTabInlineAndDialogPlanConfiguration() {
    val testDispatcher = UnconfinedTestDispatcher()
    kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
    try {
      val context = ApplicationProvider.getApplicationContext<Context>()
      runBlocking {
        dao.insertAll(BibleReadingSeedData.initialReadings)
      }
      val repo = BibleReadingRepository(dao, db.bibleCalendarNoteDao())
      val prefs = com.example.data.local.BiblePlanPreferences(context)
      val vm = createTestVm {
        BibleReadingViewModel(
          repository = repo,
          studyRepository = null,
          planPreferences = prefs
        )
      }

      composeTestRule.setContent {
        com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
          com.example.ui.bible.BibleReadingScreen(viewModel = vm)
        }
      }
      composeTestRule.waitUntil(timeoutMillis = 8000L) {
        Thread.sleep(15)
        !vm.uiState.value.isLoading
      }
      composeTestRule.waitForIdle()

      // 1. Les paramètres du plan et filtres sont masqués par défaut pour mettre le programme en avant
      composeTestRule.onNodeWithTag("bible_controls_panel").assertDoesNotExist()
      composeTestRule.onNodeWithTag("bible_plan_inline_options").assertDoesNotExist()
      composeTestRule.onNodeWithTag("toggle_bible_controls_button").assertIsDisplayed().performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("bible_controls_panel").assertIsDisplayed()

      composeTestRule.onNodeWithTag("bible_plan_inline_options").assertIsDisplayed()
      composeTestRule.onNodeWithTag("inline_plan_duration_6_months").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("inline_plan_duration_1_year").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("inline_plan_duration_18_months").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("inline_plan_duration_2_years").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("inline_plan_order_chronological").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("inline_plan_order_thematic").performScrollTo().assertIsDisplayed()

      // 2. Sélection directe de "6 mois" + "Chronologique"
      composeTestRule.onNodeWithTag("inline_plan_duration_6_months").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("inline_plan_order_chronological").performScrollTo().performClick()
      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(15)
        vm.uiState.value.planConfig.duration == com.example.data.local.BiblePlanDuration.SIX_MONTHS &&
          vm.uiState.value.planConfig.order == com.example.data.local.BiblePlanOrder.CHRONOLOGICAL
      }
      composeTestRule.waitForIdle()

      assertEquals(com.example.data.local.BiblePlanDuration.SIX_MONTHS, vm.uiState.value.planConfig.duration)
      assertEquals(com.example.data.local.BiblePlanOrder.CHRONOLOGICAL, vm.uiState.value.planConfig.order)
      composeTestRule.onNodeWithText("Configuration du plan · 6 mois · Chronologique", substring = true).assertIsDisplayed()

      // 3. Sélection directe de "18 mois" + "Thématique"
      composeTestRule.onNodeWithTag("inline_plan_duration_18_months").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("inline_plan_order_thematic").performScrollTo().performClick()
      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(15)
        vm.uiState.value.planConfig.duration == com.example.data.local.BiblePlanDuration.EIGHTEEN_MONTHS &&
          vm.uiState.value.planConfig.order == com.example.data.local.BiblePlanOrder.THEMATIC
      }
      composeTestRule.waitForIdle()

      assertEquals(com.example.data.local.BiblePlanDuration.EIGHTEEN_MONTHS, vm.uiState.value.planConfig.duration)
      assertEquals(com.example.data.local.BiblePlanOrder.THEMATIC, vm.uiState.value.planConfig.order)
      composeTestRule.onNodeWithText("Configuration du plan · 18 mois · Thématique", substring = true).assertIsDisplayed()

      // 4. Ouverture des options avancées (Dialogue) pour choisir 2 ans + Thématique
      composeTestRule.onNodeWithTag("change_bible_plan_button").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("bible_plan_config_dialog").assertIsDisplayed()
      composeTestRule.onNodeWithTag("plan_duration_2_years").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("plan_order_thematic").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("apply_bible_plan_button").performClick()
      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(15)
        vm.uiState.value.planConfig.duration == com.example.data.local.BiblePlanDuration.TWO_YEARS &&
          vm.uiState.value.planConfig.order == com.example.data.local.BiblePlanOrder.THEMATIC
      }
      composeTestRule.waitForIdle()

      assertEquals(com.example.data.local.BiblePlanDuration.TWO_YEARS, vm.uiState.value.planConfig.duration)
      assertEquals(com.example.data.local.BiblePlanOrder.THEMATIC, vm.uiState.value.planConfig.order)
      composeTestRule.onNodeWithText("Configuration du plan · 2 ans · Thématique", substring = true).assertIsDisplayed()

      // 5. Réduction puis réouverture du panneau inline, puis fermeture complète des paramètres
      composeTestRule.onNodeWithTag("toggle_bible_plan_config_button").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("bible_plan_inline_options").assertDoesNotExist()
      composeTestRule.onNodeWithTag("toggle_bible_plan_config_button").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("bible_plan_inline_options").assertIsDisplayed()

      composeTestRule.onNodeWithTag("toggle_bible_controls_button").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("bible_controls_panel").assertDoesNotExist()
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @Test
  fun testServiceReportRoomAutoSavePersistenceAcrossRestart(): Unit = runBlocking {
    val uid = "user_service_test_1"
    val localDao = db.serviceReportLocalDao()
    val repo1 = com.example.data.repository.ServiceReportRepository(localDao = localDao)
    val vm1 = createTestVm {
      com.example.ui.service.ServiceReportViewModel(uid = uid, serviceRepository = repo1)
    }

    // 1. Saisie en cours sauvegardée automatiquement dans Room (brouillon)
    vm1.selectYearMonth(2026, 10)
    vm1.saveDraft(
      dateIso = "2026-11-20",
      activityType = com.example.data.remote.ServiceActivityType.CLH,
      hours = 3,
      minutes = 45,
      note = "Visite hôpital frère Marc",
      isComposerOpen = true,
      hasUserEdits = true
    )

    // 2. Sauvegarde immédiate des cours bibliques dans Room
    vm1.updateBibleStudiesCount(4)

    var savedDraft: com.example.data.local.ServiceReportDraftEntity? = null
    val deadline = System.currentTimeMillis() + 3000L
    while (System.currentTimeMillis() < deadline) {
      savedDraft = localDao.getDraftOnce(uid)
      val reports = localDao.getAllLocalMonthlyReportsOnce(uid)
      if (savedDraft != null && reports.any { it.monthKey == "2026-11" && it.bibleStudiesCount == 4 }) {
        break
      }
      kotlinx.coroutines.delay(20)
    }

    assertNotNull(savedDraft)
    assertEquals("CLH", savedDraft!!.activityTypeName)
    assertEquals(3, savedDraft.hours)
    assertEquals(45, savedDraft.minutes)
    assertEquals("2026-11-20", savedDraft.dateIso)
    assertEquals("Visite hôpital frère Marc", savedDraft.note)
    assertTrue(savedDraft.isComposerOpen)

    // 3. Simulation d'une interruption accidentelle : nouvelle instance Repository + ViewModel sur la même base Room
    val repo2 = com.example.data.repository.ServiceReportRepository(localDao = localDao)
    val vm2 = createTestVm {
      com.example.ui.service.ServiceReportViewModel(uid = uid, serviceRepository = repo2)
    }
    vm2.selectYearMonth(2026, 10)
    val restoredState = vm2.uiState.first { it.hasLoadedDraft && it.activeDraft != null && it.bibleStudiesCount == 4 }
    assertEquals("Visite hôpital frère Marc", restoredState.activeDraft!!.note)
    assertEquals(4, restoredState.bibleStudiesCount)

    // 4. Validation du rapport : persistance dans service_logs_local et suppression du brouillon
    vm2.addServiceLog(
      dateIso = restoredState.activeDraft!!.dateIso,
      activityType = com.example.data.remote.ServiceActivityType.CLH,
      hours = restoredState.activeDraft!!.hours,
      minutes = restoredState.activeDraft!!.minutes,
      note = restoredState.activeDraft!!.note
    )
    val afterSave = vm2.uiState.first { it.monthLogs.isNotEmpty() && it.activeDraft == null }
    assertEquals(1, afterSave.monthLogs.size)
    assertEquals(225, afterSave.monthLogs.first().minutes)
    assertEquals("Visite hôpital frère Marc", afterSave.monthLogs.first().note)
    assertNull(localDao.getDraftOnce(uid))
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testServiceReportUiAutoSaveInDialogAndBannerRecovery() {
    kotlinx.coroutines.Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
      val uid = "user_ui_autosave"
      val localDao = db.serviceReportLocalDao()
      val repo = com.example.data.repository.ServiceReportRepository(localDao = localDao)
      val vm = createTestVm {
        com.example.ui.service.ServiceReportViewModel(uid = uid, serviceRepository = repo)
      }

      composeTestRule.setContent {
        com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
          com.example.ui.service.ServiceReportScreen(viewModel = vm)
        }
      }
      composeTestRule.waitForIdle()

      // 1. Ouvrir le dialogue et saisir un rapport
      composeTestRule.onNodeWithTag("add_service_hours_fab").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("activity_chip_LDC").performClick()
      composeTestRule.onNodeWithTag("service_hours_input").performScrollTo().performTextReplacement("5")
      composeTestRule.onNodeWithTag("service_note_input").performScrollTo().performTextInput("Chantier Salle du Royaume")

      // Attendre l'auto-sauvegarde Room (anti-rebond 180ms)
      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(25)
        val draft = runBlocking { localDao.getDraftOnce(uid) }
        draft != null &&
          draft.activityTypeName == "LDC" &&
          draft.hours == 5 &&
          draft.note == "Chantier Salle du Royaume"
      }
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("service_draft_autosave_status")
        .performScrollTo()
        .assertTextContains("Sauvegardé automatiquement dans Room", substring = true)

      // 2. Fermeture sans perte (bouton X) -> la bannière de reprise doit apparaître
      composeTestRule.onNodeWithTag("close_keep_service_draft_button").performClick()
      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        val draft = runBlocking { localDao.getDraftOnce(uid) }
        draft != null && !draft.isComposerOpen
      }
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("service_draft_recovery_banner").assertIsDisplayed()
      composeTestRule.onNodeWithTag("resume_service_draft_button").performClick()
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("service_note_input")
        .performScrollTo()
        .assertIsDisplayed()
        .assertTextContains("Chantier Salle du Royaume", substring = true)
      composeTestRule.onNodeWithTag("save_service_log_button").performClick()

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        vm.uiState.value.monthLogs.any { it.note == "Chantier Salle du Royaume" } &&
          runBlocking { localDao.getDraftOnce(uid) } == null
      }
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("service_logs_list")
        .performScrollToNode(androidx.compose.ui.test.hasText("Chantier Salle du Royaume"))
      composeTestRule.onNodeWithText("Chantier Salle du Royaume").assertIsDisplayed()
      composeTestRule.onNodeWithTag("service_draft_recovery_banner").assertDoesNotExist()
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testServiceReportUiAutomaticDialogRestoreAfterCrash() {
    kotlinx.coroutines.Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
      val uid = "user_crash_restore"
      val localDao = db.serviceReportLocalDao()
      val nowCal = java.util.Calendar.getInstance()
      val year = nowCal.get(java.util.Calendar.YEAR)
      val monthZero = nowCal.get(java.util.Calendar.MONTH)
      val dateIso = String.format(java.util.Locale.US, "%04d-%02d-14", year, monthZero + 1)

      // Pré-remplir Room comme si l'app avait été brutalement interrompue dialogue ouvert
      runBlocking {
        localDao.upsertDraft(
          com.example.data.local.ServiceReportDraftEntity(
            uid = uid,
            selectedYear = year,
            selectedMonthZero = monthZero,
            dateIso = dateIso,
            activityTypeName = com.example.data.remote.ServiceActivityType.FORMATION.name,
            hours = 6,
            minutes = 15,
            note = "École des pionniers - Session récupérée",
            isComposerOpen = true,
            hasUserEdits = true,
            updatedAt = System.currentTimeMillis()
          )
        )
      }

      val repo = com.example.data.repository.ServiceReportRepository(localDao = localDao)
      val vm = createTestVm {
        com.example.ui.service.ServiceReportViewModel(uid = uid, serviceRepository = repo)
      }

      composeTestRule.setContent {
        com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
          com.example.ui.service.ServiceReportScreen(viewModel = vm)
        }
      }

      // Le dialogue doit se rouvrir automatiquement avec le message de restauration et le contenu exact
      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        vm.uiState.value.hasLoadedDraft && vm.uiState.value.activeDraft != null
      }
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("service_draft_autosave_status")
        .assertIsDisplayed()
        .assertTextContains("Brouillon restauré après interruption", substring = true)
      composeTestRule.onNodeWithTag("service_note_input")
        .performScrollTo()
        .assertIsDisplayed()
        .assertTextContains("École des pionniers - Session récupérée", substring = true)
      composeTestRule.onNodeWithTag("save_service_log_button").performClick()

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        vm.uiState.value.monthLogs.any { it.note == "École des pionniers - Session récupérée" && it.minutes == 375 }
      }
      composeTestRule.waitForIdle()
      assertNull(runBlocking { localDao.getDraftOnce(uid) })
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testCulteFamilialQuickProfileSelectorAdjustsThemeSuggestions() {
    kotlinx.coroutines.Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
      val studyRepo = StudyProgramRepository(studyDao)
      runBlocking { studyRepo.ensureHorizonSeeded() }
      val familyVm = createTestVm { com.example.ui.study.CulteFamilialViewModel(studyRepo) }

      composeTestRule.setContent {
        com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
          com.example.ui.study.CulteFamilialScreen(viewModel = familyVm)
        }
      }

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        !familyVm.uiState.value.isLoading && familyVm.uiState.value.tailoredSuggestions.isNotEmpty()
      }
      composeTestRule.waitForIdle()

      // Panneau d'options masqué par défaut pour améliorer la visibilité du programme
      composeTestRule.onNodeWithTag("study_controls_panel_${com.example.data.local.StudyProgramSeedData.PROFILE_FAMILY}").assertDoesNotExist()
      composeTestRule.onNodeWithTag("culte_familial_profile_selector").assertDoesNotExist()
      composeTestRule.onNodeWithTag("toggle_study_controls_button_${com.example.data.local.StudyProgramSeedData.PROFILE_FAMILY}")
        .assertIsDisplayed()
        .performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("study_controls_panel_${com.example.data.local.StudyProgramSeedData.PROFILE_FAMILY}").assertIsDisplayed()

      // Sélecteur visible avec les 3 profils et vue initiale Couple
      composeTestRule.onNodeWithTag("culte_familial_profile_selector").assertIsDisplayed()
      composeTestRule.onNodeWithTag("family_profile_chip_couple").assertIsDisplayed()
      composeTestRule.onNodeWithTag("family_profile_chip_with_children").assertIsDisplayed()
      composeTestRule.onNodeWithTag("family_profile_chip_single").assertIsDisplayed()

      assertEquals(
        com.example.ui.study.QuickFamilyViewProfile.COUPLE,
        familyVm.uiState.value.activeFamilyViewProfile
      )
      assertTrue(familyVm.uiState.value.suggestionCategories.contains("Couple seul"))
      assertFalse(familyVm.uiState.value.suggestionCategories.contains("Célibataire"))

      // Basculer sur « Avec enfants » -> suggestions adaptées aux enfants et ados
      composeTestRule.onNodeWithTag("family_profile_chip_with_children").performClick()
      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        familyVm.uiState.value.activeFamilyViewProfile == com.example.ui.study.QuickFamilyViewProfile.WITH_CHILDREN &&
          familyVm.uiState.value.suggestionCategories.contains("Vie de famille")
      }
      composeTestRule.waitForIdle()

      assertEquals(
        com.example.data.remote.FamilyType.COUPLE_WITH_CHILDREN.code,
        familyVm.uiState.value.effectiveFamilyTypeCode
      )
      assertTrue(familyVm.uiState.value.suggestionCategories.contains("Vie de famille"))
      assertTrue(familyVm.uiState.value.suggestionCategories.contains("Ados (12+ ans)"))
      assertFalse(familyVm.uiState.value.suggestionCategories.contains("Couple seul"))
      assertEquals("Couple avec enfant(s)", familyVm.uiState.value.familySummaryLabel)

      // Basculer sur « Célibataire » -> suggestions adaptées au profil célibataire
      composeTestRule.onNodeWithTag("family_profile_chip_single").performClick()
      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        familyVm.uiState.value.activeFamilyViewProfile == com.example.ui.study.QuickFamilyViewProfile.SINGLE &&
          familyVm.uiState.value.suggestionCategories.contains("Célibataire")
      }
      composeTestRule.waitForIdle()

      assertEquals(
        com.example.data.remote.FamilyType.SINGLE.code,
        familyVm.uiState.value.effectiveFamilyTypeCode
      )
      assertTrue(familyVm.uiState.value.suggestionCategories.contains("Célibataire"))
      assertFalse(familyVm.uiState.value.suggestionCategories.contains("Couple seul"))
      assertFalse(familyVm.uiState.value.suggestionCategories.contains("Vie de famille"))
      assertEquals("Célibataire", familyVm.uiState.value.familySummaryLabel)

      // Revenir sur « Couple » puis masquer le panneau
      composeTestRule.onNodeWithTag("family_profile_chip_couple").performClick()
      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        familyVm.uiState.value.activeFamilyViewProfile == com.example.ui.study.QuickFamilyViewProfile.COUPLE &&
          familyVm.uiState.value.suggestionCategories.contains("Couple seul")
      }
      assertEquals(
        com.example.data.remote.FamilyType.COUPLE.code,
        familyVm.uiState.value.effectiveFamilyTypeCode
      )

      composeTestRule.onNodeWithTag("toggle_study_controls_button_${com.example.data.local.StudyProgramSeedData.PROFILE_FAMILY}")
        .performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("study_controls_panel_${com.example.data.local.StudyProgramSeedData.PROFILE_FAMILY}").assertDoesNotExist()
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testEtudeIndividuelleHidesCulteFamilialProfileSelector() {
    kotlinx.coroutines.Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
      val studyRepo = StudyProgramRepository(studyDao)
      runBlocking { studyRepo.ensureHorizonSeeded() }
      val personalVm = createTestVm { com.example.ui.study.EtudeIndividuelleViewModel(studyRepo) }

      composeTestRule.setContent {
        com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
          com.example.ui.study.EtudeIndividuelleScreen(viewModel = personalVm)
        }
      }

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        !personalVm.uiState.value.isLoading
      }
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("study_controls_panel_${com.example.data.local.StudyProgramSeedData.PROFILE_PERSONAL}").assertDoesNotExist()
      composeTestRule.onNodeWithTag("culte_familial_profile_selector").assertDoesNotExist()
      composeTestRule.onNodeWithTag("toggle_study_controls_button_${com.example.data.local.StudyProgramSeedData.PROFILE_PERSONAL}")
        .assertIsDisplayed()
        .performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("study_controls_panel_${com.example.data.local.StudyProgramSeedData.PROFILE_PERSONAL}").assertIsDisplayed()
      composeTestRule.onNodeWithTag("culte_familial_profile_selector").assertDoesNotExist()
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  @Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
  fun testStudyAndCulteHeadersRenderHorizontallyOnCompactPhone() {
    kotlinx.coroutines.Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
      val studyRepo = StudyProgramRepository(studyDao)
      runBlocking { studyRepo.ensureHorizonSeeded() }
      val familyVm = createTestVm { com.example.ui.study.CulteFamilialViewModel(studyRepo) }
      val personalVm = createTestVm { com.example.ui.study.EtudeIndividuelleViewModel(studyRepo) }

      var showPersonal by mutableStateOf(false)

      composeTestRule.setContent {
        com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
          com.example.ui.adaptive.AdaptiveWindowProvider {
            Box(modifier = Modifier.width(360.dp)) {
              if (showPersonal) {
                com.example.ui.study.EtudeIndividuelleScreen(viewModel = personalVm)
              } else {
                com.example.ui.study.CulteFamilialScreen(viewModel = familyVm)
              }
            }
          }
        }
      }

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        !familyVm.uiState.value.isLoading
      }
      composeTestRule.waitForIdle()

      val familyTitleBounds = composeTestRule
        .onNodeWithTag("study_header_title_${StudyProgramSeedData.PROFILE_FAMILY}")
        .assertIsDisplayed()
        .getBoundsInRoot()
      val familySubtitleBounds = composeTestRule
        .onNodeWithTag("study_header_subtitle_${StudyProgramSeedData.PROFILE_FAMILY}")
        .assertIsDisplayed()
        .getBoundsInRoot()

      val familyTitleWidth = familyTitleBounds.right - familyTitleBounds.left
      val familyTitleHeight = familyTitleBounds.bottom - familyTitleBounds.top
      val familySubtitleWidth = familySubtitleBounds.right - familySubtitleBounds.left
      val familySubtitleHeight = familySubtitleBounds.bottom - familySubtitleBounds.top

      assertTrue("Le titre Culte familial doit être large et horizontal ($familyTitleWidth x $familyTitleHeight)", familyTitleWidth > 180.dp && familyTitleWidth > familyTitleHeight * 2)
      assertTrue("Le sous-titre Culte familial doit être large et horizontal ($familySubtitleWidth x $familySubtitleHeight)", familySubtitleWidth > 180.dp && familySubtitleWidth > familySubtitleHeight * 2)

      composeTestRule.runOnUiThread {
        showPersonal = true
      }

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        !personalVm.uiState.value.isLoading
      }
      composeTestRule.waitForIdle()

      val personalTitleBounds = composeTestRule
        .onNodeWithTag("study_header_title_${StudyProgramSeedData.PROFILE_PERSONAL}")
        .assertIsDisplayed()
        .getBoundsInRoot()
      val personalSubtitleBounds = composeTestRule
        .onNodeWithTag("study_header_subtitle_${StudyProgramSeedData.PROFILE_PERSONAL}")
        .assertIsDisplayed()
        .getBoundsInRoot()

      val personalTitleWidth = personalTitleBounds.right - personalTitleBounds.left
      val personalTitleHeight = personalTitleBounds.bottom - personalTitleBounds.top
      val personalSubtitleWidth = personalSubtitleBounds.right - personalSubtitleBounds.left
      val personalSubtitleHeight = personalSubtitleBounds.bottom - personalSubtitleBounds.top

      assertTrue("Le titre Étude individuelle doit être large et horizontal ($personalTitleWidth x $personalTitleHeight)", personalTitleWidth > 180.dp && personalTitleWidth > personalTitleHeight * 2)
      assertTrue("Le sous-titre Étude individuelle doit être large et horizontal ($personalSubtitleWidth x $personalSubtitleHeight)", personalSubtitleWidth > 180.dp && personalSubtitleWidth > personalSubtitleHeight * 2)
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @Test
  fun testJwOrgAgentRecoversGracefullyFromMaxTokensResponseStoppedException() {
    val truncatedMarkdown = """
      ### 1. Cultiver la joie dans le foyer
      - Lien : https://wol.jw.org/fr/wol/h/r30/lp-f
      - Durée : 1 h 10 (70 min)
      ① Lecture biblique (20 min) — Philippiens 4:4-9
      ② Étude WOL (25 min) — Examiner les articles liés sur https://wol.jw.org/fr/wol/h/r30/lp-f
      ③ Atelier & prière (25 min) — Application familiale
      ### 2. La prière persévérante
      - Lien : https://www.jw.org/fr/
      - Lien cassé : https://wol
    """.trimIndent()

    val recoveredUnary = com.example.ui.agent.JwOrgAgentViewModel.extractRecoverableMaxTokensText(
      finishReasons = listOf(com.google.firebase.ai.type.FinishReason.MAX_TOKENS),
      responseText = truncatedMarkdown,
      exceptionMessage = "Content generation stopped. Reason: MAX_TOKENS"
    )
    assertNotNull(recoveredUnary)
    assertTrue(recoveredUnary!!.contains("Cultiver la joie dans le foyer"))
    assertFalse("Le lien tronqué en fin de réponse doit être nettoyé", recoveredUnary.contains("https://wol\n") || recoveredUnary.endsWith("https://wol"))

    // Si une section finale était coupée avant d'atteindre 1 h, enforceMinimumOneHourInMarkdown garantit >= 60 min
    val verifiedWolSource = com.example.data.remote.JwOrgVerifiedSource(
      title = "La prière persévérante",
      url = "https://www.jw.org/fr/",
      sectionLabel = "jw.org",
      snippet = "Prier sans relâche et approfondir sur wol.jw.org.",
      citedVerses = listOf("1Th 5:17", "Ph 4:6, 7"),
      estimatedDurationMinutes = 60
    )
    val completed = com.example.ui.agent.JwOrgAgentViewModel.enforceMinimumOneHourInMarkdown(
      markdown = com.example.ui.agent.JwOrgAgentViewModel.sanitizeOnlyJwOrgUrls(recoveredUnary),
      sources = listOf(verifiedWolSource),
      mode = com.example.data.remote.JwAgentStudyMode.FAMILY_WORSHIP
    )
    assertTrue(completed.contains("1 h 00 (60 min)"))
    assertTrue(completed.contains("wol.jw.org"))

    // Récupération depuis le buffer streaming si responseText est vide et candidates vides avec message MAX_TOKENS
    val recoveredStream = com.example.ui.agent.JwOrgAgentViewModel.extractRecoverableMaxTokensText(
      finishReasons = emptyList(),
      responseText = "",
      exceptionMessage = "Content generation stopped. Reason: MAX_TOKENS",
      streamedSoFar = truncatedMarkdown
    )
    assertNotNull(recoveredStream)

    // Si un blocage SAFETY survient, ne jamais récupérer de contenu partiel
    assertEquals(
      null,
      com.example.ui.agent.JwOrgAgentViewModel.extractRecoverableMaxTokensText(
        finishReasons = listOf(com.google.firebase.ai.type.FinishReason.SAFETY),
        responseText = truncatedMarkdown,
        exceptionMessage = "Content generation stopped. Reason: SAFETY",
        streamedSoFar = truncatedMarkdown
      )
    )
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testJwOrgAgentAddEachFoundThemeToExistingThemesOrChosenDate() {
    kotlinx.coroutines.Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
      val customDao = db.customStudyThemeDao()
      val studyRepo = StudyProgramRepository(studyDao, customThemeDao = customDao)
      runBlocking { studyRepo.ensureHorizonSeeded() }

      val familyVm = createTestVm { com.example.ui.study.CulteFamilialViewModel(studyRepo) }
      val personalVm = createTestVm { com.example.ui.study.EtudeIndividuelleViewModel(studyRepo) }
      val agentVm = createTestVm { com.example.ui.agent.JwOrgAgentViewModel(studyRepo) }

      val src1 = com.example.data.remote.JwOrgVerifiedSource(
        title = "Les prophéties d'Isaïe sur le Messie",
        url = "https://wol.jw.org/fr/wol/d/r30/lp-f/1102000031",
        sectionLabel = "Bibliothèque WOL",
        snippet = "Étude approfondie d'Isaïe 53.",
        citedVerses = listOf("Isaïe 53:3-5"),
        estimatedDurationMinutes = 65
      )
      val src2 = com.example.data.remote.JwOrgVerifiedSource(
        title = "Garder une foi forte face aux épreuves",
        url = "https://www.jw.org/fr/la-bible-et-vous/foi-epreuves/",
        sectionLabel = "Vie chrétienne",
        snippet = "Persévérer avec joie dans la prière.",
        citedVerses = listOf("Jacques 1:2-4", "1 Pierre 1:6, 7"),
        estimatedDurationMinutes = 70
      )
      val agentMsg = com.example.ui.agent.JwAgentChatMessage(
        isUser = false,
        text = """
          ### 1. Les prophéties d'Isaïe sur le Messie
          - Lien : https://wol.jw.org/fr/wol/d/r30/lp-f/1102000031
          - Durée : 1 h 05 (65 min)
          ### 2. Garder une foi forte face aux épreuves
          - Lien : https://www.jw.org/fr/la-bible-et-vous/foi-epreuves/
          - Durée : 1 h 10 (70 min)
        """.trimIndent(),
        verifiedSources = listOf(src1, src2),
        mode = com.example.data.remote.JwAgentStudyMode.BOTH
      )
      agentVm.seedMessagesForTesting(listOf(agentMsg))

      val familySessions = runBlocking {
        studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_FAMILY).first()
      }
      val personalSessions = runBlocking {
        studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_PERSONAL).first()
      }
      var navigatedToThemes = false

      composeTestRule.setContent {
        com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
          com.example.ui.agent.JwOrgAgentScreen(
            viewModel = agentVm,
            onClose = {},
            familySessions = familySessions,
            personalSessions = personalSessions,
            onInsertIntoSession = { profile, session, idea ->
              if (profile == StudyProgramSeedData.PROFILE_PERSONAL) {
                personalVm.applyThemeToSession(session, idea)
              } else {
                familyVm.applyThemeToSession(session, idea)
              }
            },
            onInsertOnNewDate = { profile, year, monthZero, day, idea ->
              if (profile == StudyProgramSeedData.PROFILE_PERSONAL) {
                personalVm.insertThemeOnDate(idea, year, monthZero, day)
              } else {
                familyVm.insertThemeOnDate(idea, year, monthZero, day)
              }
            },
            onNavigateToThemes = { navigatedToThemes = true }
          )
        }
      }
      composeTestRule.waitForIdle()

      // 1. Chaque thème trouvé affiche ses deux boutons dédiés
      composeTestRule.onNodeWithTag("jw_agent_found_theme_card_0").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("jw_agent_add_to_themes_0").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("jw_agent_plan_theme_0").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("jw_agent_found_theme_card_1").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("jw_agent_add_to_themes_1").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("jw_agent_plan_theme_1").performScrollTo().assertIsDisplayed()

      // 2. Ajouter le thème #1 aux thèmes d'étude existants (catégorie Prophéties, public Couple)
      composeTestRule.onNodeWithTag("jw_agent_add_to_themes_0").performScrollTo().performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("jw_agent_save_to_themes_dialog").assertIsDisplayed()
      composeTestRule.onNodeWithTag("save_theme_category_PROPHETIES").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("save_theme_audience_couple").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("confirm_save_theme_button").performClick()

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        runBlocking {
          customDao.getAllCustomThemesOnce().any {
            it.title == "Les prophéties d'Isaïe sur le Messie" &&
              it.themeCategoryName == com.example.data.local.StudyThemeCategory.PROPHETIES.name &&
              it.targetAudience == "couple"
          }
        }
      }
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("jw_agent_theme_saved_badge_0").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("jw_agent_inserted_banner").assertIsDisplayed()
      composeTestRule.onNodeWithTag("jw_agent_view_themes_button").assertIsDisplayed().performClick()
      assertTrue(navigatedToThemes)

      // 3. Planifier le thème #2 à une date choisie (27 du mois) en Étude individuelle + sauvegarde dans Thèmes
      composeTestRule.onNodeWithTag("jw_agent_plan_theme_1").performScrollTo().performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("jw_agent_insert_planning_dialog").assertIsDisplayed()
      // Le thème #2 doit être pré-sélectionné et le calendrier ouvert directement sur "Choisir une date"
      composeTestRule.onNodeWithTag("plan_theme_title_input").assertTextContains("Garder une foi forte face aux épreuves")
      composeTestRule.onNodeWithTag("plan_target_personal").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("plan_calendar_day_27").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("plan_also_save_to_themes_row").performScrollTo().performClick()
      composeTestRule.onNodeWithTag("confirm_insert_planning_button").performClick()

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        runBlocking {
          val personalCreated = studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_PERSONAL).first()
            .any { it.theme == "Garder une foi forte face aux épreuves" && it.mondayDateIso.endsWith("-27") }
          val themeSaved = customDao.getAllCustomThemesOnce()
            .any { it.title == "Garder une foi forte face aux épreuves" }
          personalCreated && themeSaved
        }
      }
      composeTestRule.waitForIdle()

      // Vérifier l'intégration dans tailoredSuggestions du ViewModel
      val updatedFamilyState = runBlocking {
        withTimeout(5000L) {
          familyVm.uiState.first { state ->
            !state.isLoading && state.tailoredSuggestions.any {
              it.title == "Les prophéties d'Isaïe sur le Messie"
            }
          }
        }
      }
      assertTrue(
        updatedFamilyState.tailoredSuggestions.any {
          it.title == "Les prophéties d'Isaïe sur le Messie"
        }
      )
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testCustomAddedThemesIntegrateIntoStudyThemesScreenAndDeleteCleanly() {
    kotlinx.coroutines.Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
      val customDao = db.customStudyThemeDao()
      val studyRepo = StudyProgramRepository(studyDao, customThemeDao = customDao)
      val savedEntity = runBlocking {
        studyRepo.saveCustomStudyTheme(
          idea = com.example.data.local.StudyThemeIdea(
            title = "Le Royaume établi en 1914 (Thème Agent)",
            references = "Daniel 4:10-17",
            category = "Prophéties",
            materials = "Programme d'au moins 60 minutes.",
            targetAudience = "all",
            sourceUrl = "https://wol.jw.org/fr/wol/d/r30/lp-f/1101999018",
            studyPlan = "Programme de 60 min",
            estimatedDurationMinutes = 60
          ),
          category = com.example.data.local.StudyThemeCategory.PROPHETIES,
          targetAudience = "all"
        )!!
      }

      composeTestRule.setContent {
        val customs by studyRepo.getCustomStudyThemes().collectAsState(initial = emptyList())
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
          com.example.ui.study.StudyThemesSectionScreen(
            customEntries = customs.map { it.toStudyMaterialEntry() },
            onDeleteCustomTheme = { id ->
              scope.launch { studyRepo.deleteCustomStudyTheme(id) }
            },
            onApplyToFamily = {},
            onApplyToPersonal = {}
          )
        }
      }
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("themes_section_list")
        .performScrollToNode(androidx.compose.ui.test.hasTestTag("theme_section_card_${savedEntity.id}"))
      composeTestRule.onNodeWithTag("theme_section_card_${savedEntity.id}").assertIsDisplayed()
      composeTestRule.onNodeWithTag("custom_theme_badge_${savedEntity.id}").assertIsDisplayed()
      composeTestRule.onAllNodesWithText("Le Royaume établi en 1914 (Thème Agent)").onFirst().assertIsDisplayed()

      composeTestRule.onNodeWithTag("delete_custom_theme_${savedEntity.id}").performClick()
      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        runBlocking { customDao.getAllCustomThemesOnce().isEmpty() }
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("theme_section_card_${savedEntity.id}").assertDoesNotExist()
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @Test
  fun testAppBackupManagerCreateListAndRestoreAllData(): Unit = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "backup_user_1"
    com.example.utils.AppBackupManager.listLocalBackups(context).forEach {
      com.example.utils.AppBackupManager.deleteLocalBackup(context, it.fileName)
    }

    try {
      // 1. Remplir toutes les données : Lecture biblique, notes calendrier, études, thèmes perso, progression/notes, service, préférences
      dao.insertAll(BibleReadingSeedData.initialReadings.take(5))
      val firstReading = dao.getAllReadingsOnce().first()
      dao.upsertAll(
        listOf(
          firstReading.copy(
            isCompleted = true,
            completedAt = 1_700_000_000_000L,
            notes = "Note biblique Genèse 1",
            notesUpdatedAt = 1_700_000_001_000L
          )
        )
      )
      db.bibleCalendarNoteDao().upsertNote(
        com.example.data.local.BibleCalendarNoteEntity(
          noteKey = "BIBLE_2026-11-26",
          targetType = "BIBLE",
          dateIso = "2026-11-26",
          chapterLabel = "Genèse 1-3",
          content = "Méditation création",
          updatedAt = 1_700_000_002_000L
        )
      )

      val studyRepo = StudyProgramRepository(studyDao, customThemeDao = db.customStudyThemeDao())
      studyRepo.ensureHorizonSeeded()
      val firstFamily = studyDao.getSessionsByProfile(StudyProgramSeedData.PROFILE_FAMILY).first().first()
      studyDao.upsertSessions(
        listOf(
          firstFamily.copy(
            theme = "Thème sauvegardé en famille",
            notes = "Note du culte familial",
            isCompleted = true
          )
        )
      )
      studyRepo.saveCustomStudyTheme(
        idea = com.example.data.local.StudyThemeIdea(
          title = "Mon thème personnalisé sauvegardé",
          references = "Psaume 23:1-6",
          category = "Foi & Confiance",
          materials = "Étude complète de 60 min.",
          targetAudience = "couple",
          sourceUrl = "https://wol.jw.org/fr/wol/d/r30/lp-f/1102000031",
          studyPlan = "Plan 60 min",
          estimatedDurationMinutes = 65
        ),
        category = com.example.data.local.StudyThemeCategory.ETUDE_DE_DIEU,
        targetAudience = "couple"
      )
      db.themeMaterialProgressDao().upsert(
        com.example.data.local.ThemeMaterialProgressEntity(
          materialKey = "mat_key_1",
          themeId = "custom_1",
          materialIndex = 0,
          materialLabel = "Article WOL",
          isRead = true,
          readAt = 1_700_000_003_000L
        )
      )
      db.themeMaterialNoteDao().upsert(
        com.example.data.local.ThemeMaterialNoteEntity(
          materialKey = "mat_key_1",
          themeId = "custom_1",
          themeTitle = "Mon thème personnalisé sauvegardé",
          materialIndex = 0,
          materialLabel = "Article WOL",
          noteContent = "Point clé retenu",
          updatedAt = 1_700_000_004_000L
        )
      )

      val serviceDao = db.serviceReportLocalDao()
      serviceDao.upsertLog(
        com.example.data.local.ServiceLogLocalEntity(
          id = "log_backup_1",
          uid = uid,
          dateIso = "2026-11-26",
          monthKey = "2026-11",
          yearKey = "2026",
          activityType = "PREACHING",
          minutes = 150,
          note = "Porte-à-porte matin",
          syncState = com.example.data.local.ServiceSyncState.SYNCED,
          updatedAt = 1_700_000_005_000L
        )
      )
      serviceDao.upsertMonthlyReport(
        com.example.data.local.ServiceMonthlyReportLocalEntity(
          reportKey = com.example.data.local.ServiceMonthlyReportLocalEntity.keyFor(uid, "2026-11"),
          uid = uid,
          monthKey = "2026-11",
          bibleStudiesCount = 4,
          syncState = com.example.data.local.ServiceSyncState.SYNCED,
          updatedAt = 1_700_000_006_000L
        )
      )
      serviceDao.upsertDraft(
        com.example.data.local.ServiceReportDraftEntity(
          uid = uid,
          selectedYear = 2026,
          selectedMonthZero = java.util.Calendar.NOVEMBER,
          dateIso = "2026-11-26",
          activityTypeName = "LDC",
          hours = 3,
          minutes = 30,
          note = "Brouillon sauvegardé",
          isComposerOpen = false,
          hasUserEdits = true,
          updatedAt = 1_700_000_007_000L
        )
      )

      val planPrefs = com.example.data.local.BiblePlanPreferences(context)
      planPrefs.saveConfig(
        com.example.data.local.BiblePlanConfig(
          duration = com.example.data.local.BiblePlanDuration.SIX_MONTHS,
          order = com.example.data.local.BiblePlanOrder.CHRONOLOGICAL,
          startDateMillis = 1_700_000_000_000L
        )
      )
      planPrefs.markPlanExplicitlyConfigured(true)
      planPrefs.saveCompletedSliceKeys(setOf("slice_1", "slice_2"))
      planPrefs.saveCompletedChapterKeys(setOf("Genèse_1"))
      com.example.ui.theme.ThemePreferences.setThemeMode(context, com.example.ui.theme.AppThemeMode.DARK)

      // 2. Créer la sauvegarde locale
      val created = com.example.utils.AppBackupManager.createLocalBackup(
        context = context,
        db = db,
        currentUid = uid,
        label = "Avant changement"
      )
      assertEquals("Avant changement", created.preview.label)
      assertEquals(1, created.preview.stats.bibleCompletedCount)
      assertEquals(5, created.preview.stats.bibleTotalCount)
      assertEquals(1, created.preview.stats.customThemesCount)
      assertEquals(1, created.preview.stats.serviceLogsCount)
      assertEquals(4, created.preview.stats.totalNotesCount)

      val listed = com.example.utils.AppBackupManager.listLocalBackups(context)
      assertEquals(1, listed.size)
      assertEquals(created.fileName, listed.first().fileName)

      // 3. Altérer / effacer toutes les tables locales et modifier les préférences
      dao.clearAll()
      db.bibleCalendarNoteDao().clearAll()
      studyDao.deleteAllSessions()
      db.customStudyThemeDao().clearAll()
      db.themeMaterialProgressDao().clearAll()
      db.themeMaterialNoteDao().clearAll()
      serviceDao.deleteAllLogsForUser(uid)
      serviceDao.deleteAllMonthlyReportsForUser(uid)
      serviceDao.deleteDraft(uid)
      planPrefs.saveConfig(
        com.example.data.local.BiblePlanConfig(
          duration = com.example.data.local.BiblePlanDuration.TWO_YEARS,
          order = com.example.data.local.BiblePlanOrder.CANONICAL,
          startDateMillis = 1_600_000_000_000L
        )
      )
      planPrefs.saveCompletedSliceKeys(emptySet())
      com.example.ui.theme.ThemePreferences.setThemeMode(context, com.example.ui.theme.AppThemeMode.LIGHT)

      assertEquals(0, dao.getReadingCount())
      assertTrue(db.customStudyThemeDao().getAllCustomThemesOnce().isEmpty())

      // 4. Charger la sauvegarde et vérifier la restauration intégrale
      val restoreResult = com.example.utils.AppBackupManager.restoreFromLocalBackup(
        context = context,
        db = db,
        currentUid = uid,
        fileName = created.fileName
      )
      assertTrue(restoreResult.isSuccess)
      val restoredReading = dao.getAllReadingsOnce().first { it.id == firstReading.id }
      assertTrue(restoredReading.isCompleted)
      assertEquals("Note biblique Genèse 1", restoredReading.notes)
      assertEquals("Méditation création", db.bibleCalendarNoteDao().getAllNotesOnce().first().content)
      assertEquals("Thème sauvegardé en famille", studyDao.getSessionById(firstFamily.id)?.theme)
      assertTrue(studyDao.getSessionById(firstFamily.id)?.isCompleted == true)
      assertEquals("Mon thème personnalisé sauvegardé", db.customStudyThemeDao().getAllCustomThemesOnce().single().title)
      assertTrue(db.themeMaterialProgressDao().getAllOnce().single().isRead)
      assertEquals("Point clé retenu", db.themeMaterialNoteDao().getAllOnce().single().noteContent)
      assertEquals("Porte-à-porte matin", serviceDao.getAllLocalLogsOnce(uid).single().note)
      assertEquals(4, serviceDao.getAllLocalMonthlyReportsOnce(uid).single().bibleStudiesCount)
      assertEquals("Brouillon sauvegardé", serviceDao.getDraftOnce(uid)?.note)
      assertEquals(com.example.data.local.BiblePlanDuration.SIX_MONTHS, planPrefs.loadConfig().duration)
      assertEquals(com.example.data.local.BiblePlanOrder.CHRONOLOGICAL, planPrefs.loadConfig().order)
      assertEquals(setOf("slice_1", "slice_2"), planPrefs.loadCompletedSliceKeys())
      assertEquals(setOf("Genèse_1"), planPrefs.loadCompletedChapterKeys())
      assertEquals(com.example.ui.theme.AppThemeMode.DARK, com.example.ui.theme.ThemePreferences.getThemeMode(context))
    } finally {
      com.example.utils.AppBackupManager.listLocalBackups(context).forEach {
        com.example.utils.AppBackupManager.deleteLocalBackup(context, it.fileName)
      }
      com.example.ui.theme.ThemePreferences.setThemeMode(context, com.example.ui.theme.AppThemeMode.LIGHT)
    }
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun testBackupRestoreUiCreatePreviewConfirmAndLoad() {
    kotlinx.coroutines.Dispatchers.setMain(UnconfinedTestDispatcher())
    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "backup_ui_user"
    runBlocking {
      com.example.utils.AppBackupManager.listLocalBackups(context).forEach {
        com.example.utils.AppBackupManager.deleteLocalBackup(context, it.fileName)
      }
      dao.insertAll(BibleReadingSeedData.initialReadings.take(3))
      val first = dao.getAllReadingsOnce().first()
      dao.upsertAll(listOf(first.copy(isCompleted = true, notes = "Note UI sauvegardée")))
    }

    try {
      var restoredCallbacks = 0
      composeTestRule.setContent {
        com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
          Box(
            modifier = Modifier
              .verticalScroll(rememberScrollState())
          ) {
            com.example.ui.backup.BackupRestoreCard(
              database = db,
              currentUid = uid,
              onBackupRestored = { restoredCallbacks++ }
            )
          }
        }
      }
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("settings_backup_restore_card").assertIsDisplayed()
      composeTestRule.onNodeWithTag("empty_backups_hint").assertIsDisplayed()

      // 1. Saisir un nom et créer une sauvegarde locale
      composeTestRule.onNodeWithTag("backup_label_input").performScrollTo().performTextInput("Point UI 1")
      composeTestRule.onNodeWithTag("create_local_backup_button").performScrollTo().performClick()

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        runBlocking { com.example.utils.AppBackupManager.listLocalBackups(context).isNotEmpty() }
      }
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("backup_status_banner").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("backup_status_banner").assertTextContains("Point UI 1", substring = true)
      composeTestRule.onNodeWithTag("backup_item_0").performScrollTo().assertIsDisplayed()

      // 2. Altérer les données puis charger la sauvegarde via le dialogue de confirmation
      runBlocking { dao.clearAll() }
      assertEquals(0, runBlocking { dao.getReadingCount() })

      composeTestRule.onNodeWithTag("load_backup_button_0").performScrollTo().performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("backup_restore_confirm_dialog").assertIsDisplayed()
      composeTestRule.onNodeWithTag("confirm_load_backup_button").performClick()

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        restoredCallbacks == 1 && runBlocking { dao.getReadingCount() == 3 }
      }
      composeTestRule.waitForIdle()

      assertEquals(1, restoredCallbacks)
      assertEquals("Note UI sauvegardée", runBlocking { dao.getAllReadingsOnce().first().notes })
      composeTestRule.onNodeWithTag("backup_status_banner")
        .performScrollTo()
        .assertTextContains("chargée avec succès", substring = true)

      // 3. Supprimer la sauvegarde locale via le bouton poubelle
      composeTestRule.onNodeWithTag("delete_backup_button_0").performScrollTo().performClick()
      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        runBlocking { com.example.utils.AppBackupManager.listLocalBackups(context).isEmpty() } &&
          composeTestRule.onAllNodes(androidx.compose.ui.test.hasTestTag("empty_backups_hint")).fetchSemanticsNodes().isNotEmpty()
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("empty_backups_hint").performScrollTo().assertIsDisplayed()
    } finally {
      runBlocking {
        com.example.utils.AppBackupManager.listLocalBackups(context).forEach {
          com.example.utils.AppBackupManager.deleteLocalBackup(context, it.fileName)
        }
      }
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @Test
  fun testLoadNewDifferentThemesAndResetToInitialRestoresOriginalSchedule() = runBlocking {
    val studyRepo = StudyProgramRepository(studyDao, customThemeDao = db.customStudyThemeDao())
    studyRepo.ensureHorizonSeeded()
    val currentMonthIdx = StudyProgramSeedData.getMonthIndex(
      java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
      java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
    ).coerceAtLeast(0)

    val initialSeedNormalized = StudyProgramSeedData.getInitialSeedThemeTitlesNormalized()
    val upcomingBefore = studyDao.getSessionsByProfileOnce(StudyProgramSeedData.PROFILE_FAMILY)
      .filter { !it.isCompleted && it.monthIndex >= currentMonthIdx }
    assertTrue("Des séances à venir doivent exister", upcomingBefore.isNotEmpty())

    // Ajouter une note personnelle sur la première séance à venir pour vérifier sa préservation
    val firstTarget = upcomingBefore.first()
    val originalFirstTheme = firstTarget.theme
    studyRepo.updateNotes(firstTarget.id, "Note personnelle importante de la famille")

    // 1. Charger de nouveaux thèmes variés différents du programme initial (lot 1)
    val loadedBatch1 = studyRepo.loadNewDifferentThemes(
      profileType = StudyProgramSeedData.PROFILE_FAMILY,
      familyTypeCode = "couple",
      childrenAges = emptyList(),
      source = com.example.data.local.StudyThemePoolSource.ALL_VARIED,
      rotationSeed = 1,
      includePastAndCompleted = false,
      keepExistingNotes = true,
      currentMonthIndex = currentMonthIdx
    )
    assertTrue("Des nouveaux thèmes doivent être appliqués", loadedBatch1.isNotEmpty())
    loadedBatch1.forEach { session ->
      assertFalse(
        "Le thème chargé '${session.theme}' ne doit pas figurer dans les thèmes initiaux",
        initialSeedNormalized.contains(session.theme.trim().lowercase())
      )
      assertTrue("Chaque thème rechargé doit être marqué personnalisé", session.isCustomTheme)
    }
    val reloadedFirst = studyRepo.getSessionById(firstTarget.id)!!
    assertTrue(
      "La note personnelle existante doit être conservée",
      reloadedFirst.notes.contains("Note personnelle importante de la famille")
    )
    assertTrue(
      "Le plan ①②③ doit être inclus dans les notes du nouveau thème",
      reloadedFirst.notes.contains("①")
    )

    // 2. Charger une 2e rotation : doit fournir des thèmes différents du lot 1 et toujours hors programme initial
    val batch1Titles = loadedBatch1.map { it.theme.trim().lowercase() }.toSet()
    val loadedBatch2 = studyRepo.loadNewDifferentThemes(
      profileType = StudyProgramSeedData.PROFILE_FAMILY,
      familyTypeCode = "couple",
      childrenAges = emptyList(),
      source = com.example.data.local.StudyThemePoolSource.PROPHETIC_AND_RESEARCH,
      rotationSeed = 2,
      includePastAndCompleted = false,
      keepExistingNotes = true,
      currentMonthIndex = currentMonthIdx
    )
    assertTrue(loadedBatch2.isNotEmpty())
    loadedBatch2.forEach { session ->
      assertFalse(initialSeedNormalized.contains(session.theme.trim().lowercase()))
    }
    val batch2Titles = loadedBatch2.map { it.theme.trim().lowercase() }.toSet()
    assertTrue("La rotation doit renouveler les thèmes par rapport au lot 1", batch2Titles != batch1Titles)

    // 3. Réinitialiser aux thèmes initiaux
    val resetSessions = studyRepo.resetProgramThemesToInitial(
      profileType = StudyProgramSeedData.PROFILE_FAMILY,
      familyTypeCode = "couple",
      childrenAges = emptyList(),
      includePastAndCompleted = false,
      keepExistingNotes = false,
      currentMonthIndex = currentMonthIdx
    )
    assertTrue(resetSessions.isNotEmpty())
    val restoredFirst = studyRepo.getSessionById(firstTarget.id)!!
    assertEquals("Le thème initial exact doit être restauré", originalFirstTheme, restoredFirst.theme)
    assertFalse("isCustomTheme doit redevenir false après réinitialisation", restoredFirst.isCustomTheme)
    assertEquals("Sans keepExistingNotes, les notes doivent être vidées", "", restoredFirst.notes)
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  @Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
  fun testResetAndReloadThemesDialogWorkflowInCulteFamilialScreen() {
    kotlinx.coroutines.Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
      val studyRepo = StudyProgramRepository(studyDao, customThemeDao = db.customStudyThemeDao())
      runBlocking { studyRepo.ensureHorizonSeeded() }
      val vm = createTestVm { com.example.ui.study.CulteFamilialViewModel(studyRepo) }

      composeTestRule.setContent {
        com.example.ui.theme.MyApplicationTheme(darkTheme = false) {
          com.example.ui.adaptive.AdaptiveWindowProvider {
            com.example.ui.study.CulteFamilialScreen(viewModel = vm)
          }
        }
      }

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        !vm.uiState.value.isLoading && vm.uiState.value.monthGroups.isNotEmpty()
      }
      composeTestRule.waitForIdle()

      val currentMonthIdx = StudyProgramSeedData.getMonthIndex(
        java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
        java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
      ).coerceAtLeast(0)
      val initialSeedNormalized = StudyProgramSeedData.getInitialSeedThemeTitlesNormalized()
      val firstUpcomingInitial = runBlocking {
        studyDao.getSessionsByProfileOnce(StudyProgramSeedData.PROFILE_FAMILY)
          .first { !it.isCompleted && it.monthIndex >= currentMonthIdx }
      }

      // 1. Ouvrir la boîte de dialogue via le bouton rapide sur la carte d'idées
      composeTestRule.onNodeWithTag("quick_reload_themes_button_${StudyProgramSeedData.PROFILE_FAMILY}")
        .performScrollTo()
        .performClick()
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("reset_reload_themes_dialog").assertIsDisplayed()
      composeTestRule.onNodeWithTag("source_PROPHETIC_AND_RESEARCH_chip").performClick()
      composeTestRule.onNodeWithTag("confirm_reset_reload_themes_button").performClick()

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        val after = runBlocking { studyRepo.getSessionById(firstUpcomingInitial.id) }
        after != null && !vm.uiState.value.isUpdatingThemes &&
          after.theme != firstUpcomingInitial.theme
      }
      composeTestRule.waitForIdle()

      val replacedSession = runBlocking { studyRepo.getSessionById(firstUpcomingInitial.id) }!!
      assertFalse(
        "Le nouveau thème affiché doit être différent du programme initial",
        initialSeedNormalized.contains(replacedSession.theme.trim().lowercase())
      )

      // 2. Rouvrir via le panneau Options -> Nouveaux thèmes / Réinitialiser et réinitialiser à l'initial
      composeTestRule.onNodeWithTag("toggle_study_controls_button_${StudyProgramSeedData.PROFILE_FAMILY}")
        .performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("reset_reload_themes_button_${StudyProgramSeedData.PROFILE_FAMILY}")
        .performScrollTo()
        .performClick()
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("mode_reset_initial_themes_chip").performClick()
      composeTestRule.onNodeWithTag("confirm_reset_reload_themes_button").performClick()

      composeTestRule.waitUntil(timeoutMillis = 5000L) {
        Thread.sleep(20)
        val restored = runBlocking { studyRepo.getSessionById(firstUpcomingInitial.id) }
        restored != null && !vm.uiState.value.isUpdatingThemes &&
          restored.theme == firstUpcomingInitial.theme
      }
      composeTestRule.waitForIdle()

      val restoredSession = runBlocking { studyRepo.getSessionById(firstUpcomingInitial.id) }!!
      assertEquals(firstUpcomingInitial.theme, restoredSession.theme)
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
    }
  }

  @Test
  fun testAllCatalogAndFreshThemesRespectFirestoreRuleLimits() = runBlocking {
    val allEntries = com.example.data.local.StudyMaterialsCatalog.ALL_ENTRIES
    assertTrue(allEntries.size >= 110)

    // 1. Vérifier que les entrées longues (Spiritualité, Conduite, Difficultés) restent <= 400 car.
    // tout en conservant leur lien direct complet et intact.
    val longTitles = listOf("Spiritualité", "Conduite", "Difficultés")
    longTitles.forEach { targetTitle ->
      val entry = allEntries.first { it.title == targetTitle }
      val idea = entry.toStudyThemeIdea()
      val compactArticle = StudyProgramSeedData.buildCompactChosenArticle(
        title = idea.title,
        materials = idea.materials,
        sourceUrl = idea.sourceUrl,
        maxLength = 400
      )
      assertTrue(
        "chosenArticle pour '$targetTitle' doit être <= 400 car. (actuel=${compactArticle.length})",
        compactArticle.length <= 400
      )
      assertTrue(
        "Le lien direct complet pour '$targetTitle' doit être préservé intact",
        compactArticle.endsWith(idea.sourceUrl) && idea.sourceUrl.startsWith("https://")
      )
    }

    // 2. Vérifier chaque entrée du catalogue + chaque rotation/source de nouveaux thèmes
    val studyRepo = StudyProgramRepository(studyDao, customThemeDao = db.customStudyThemeDao())
    studyRepo.ensureHorizonSeeded()
    val currentMonthIdx = StudyProgramSeedData.getMonthIndex(
      java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
      java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
    ).coerceAtLeast(0)

    for (source in com.example.data.local.StudyThemePoolSource.entries) {
      val updated = studyRepo.loadNewDifferentThemes(
        profileType = StudyProgramSeedData.PROFILE_FAMILY,
        familyTypeCode = "couple_with_children",
        childrenAges = listOf(4, 9, 14),
        source = source,
        rotationSeed = source.ordinal + 1,
        includePastAndCompleted = true,
        keepExistingNotes = true,
        currentMonthIndex = currentMonthIdx
      )
      assertTrue("Des séances doivent être mises à jour pour ${source.name}", updated.isNotEmpty())
      updated.forEach { s ->
        assertTrue("monthIndex hors limites pour ${s.id}", s.monthIndex in 0..600)
        assertTrue("week hors limites pour ${s.id}", s.week in 1..5)
        assertTrue("monthName invalide pour ${s.id}", s.monthName.length in 1..60)
        assertTrue("mondayDateIso invalide pour ${s.id}", s.mondayDateIso.length in 8..20)
        assertTrue("mondayDateShortFr invalide pour ${s.id}", s.mondayDateShortFr.length in 1..30)
        assertTrue("objective invalide pour ${s.id}: '${s.objective}'", s.objective.length in 1..80)
        assertTrue("theme invalide pour ${s.id}: '${s.theme}'", s.theme.length in 1..200)
        assertTrue("references > 300 pour ${s.id}: ${s.references.length}", s.references.length <= 300)
        assertTrue("chosenArticle > 400 pour ${s.id}: ${s.chosenArticle.length}", s.chosenArticle.length <= 400)
        assertTrue("notes > 4000 pour ${s.id}: ${s.notes.length}", s.notes.length <= 4000)
      }
    }
  }
}

