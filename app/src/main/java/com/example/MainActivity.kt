package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.adaptive.AdaptiveNavigationType
import com.example.ui.adaptive.AdaptiveWindowProvider
import com.example.ui.adaptive.LocalAdaptiveWindowInfo
import com.example.ui.adaptive.desktopPointerHover
import com.example.data.local.AppDatabase
import com.example.data.local.StudyProgramSeedData
import com.example.data.remote.AuthManager
import com.example.data.remote.AuthManager.authStateFlow
import com.example.data.repository.BibleReadingRepository
import com.example.data.repository.FamilyAndCommunityRepository
import com.example.data.repository.ServiceReportRepository
import com.example.data.repository.StudyProgramRepository
import com.example.data.repository.ThemeMaterialNoteRepository
import com.example.data.repository.ThemeMaterialProgressRepository
import com.example.i18n.AppDateLocalization
import com.example.i18n.AppLanguage
import com.example.i18n.L
import com.example.i18n.LanguageMenuButton
import com.example.i18n.LanguagePreferences
import com.example.i18n.LocalAppLanguage
import com.example.i18n.txt
import com.example.reminder.BibleReminderManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.reminder.StudyNotificationManager
import com.example.reminder.StudyReminderType
import com.example.ui.agenda.AgendaAndStatsScreen
import com.example.ui.auth.AuthFamilyViewModel
import com.example.ui.auth.AuthFamilyViewModelFactory
import com.example.ui.auth.FamilyOnboardingScreen
import com.example.ui.auth.FamilyProfileConfigScreen
import com.example.ui.auth.SignInScreen
import com.example.ui.backup.BackupRestoreCard
import com.example.ui.backup.BackupRestoreDialog
import com.example.ui.bible.BibleReadingScreen
import com.example.ui.bible.BibleReadingViewModel
import com.example.ui.bible.BibleReadingViewModelFactory
import com.example.ui.service.ServiceReportScreen
import com.example.ui.service.ServiceReportViewModel
import com.example.ui.service.ServiceReportViewModelFactory
import com.example.data.remote.JwAgentStudyMode
import com.example.ui.agent.JwOrgAgentScreen
import com.example.ui.agent.JwOrgAgentViewModel
import com.example.ui.agent.JwOrgAgentViewModelFactory
import com.example.ui.study.CommunityThemesAndAdminDialog
import com.example.ui.study.CulteFamilialScreen
import com.example.ui.study.CulteFamilialViewModel
import com.example.ui.study.EtudeIndividuelleScreen
import com.example.ui.study.EtudeIndividuelleViewModel
import com.example.ui.study.NotesExportDialog
import com.example.ui.study.StudyProgramViewModelFactory
import com.example.ui.study.StudyRemindersCenterDialog
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ForestGreenContainer
import com.example.ui.theme.ForestGreenOnContainer
import com.example.ui.theme.ForestGreenTertiary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.warmScreenBackgroundBrush
import com.example.utils.ConnectivityTransport
import com.example.utils.NetworkConnectivityMonitor
import com.example.utils.NetworkStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  private var requestedTabState by mutableIntStateOf(-1)
  private var appCheckDebugTokenState by mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    appCheckDebugTokenState = com.example.utils.extractAppCheckDebugToken(intent)
    val initialThemeMode = ThemePreferences.getThemeMode(applicationContext)
    val systemDarkAtLaunch = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
      android.content.res.Configuration.UI_MODE_NIGHT_YES
    val initialDark = when (initialThemeMode) {
      AppThemeMode.LIGHT -> false
      AppThemeMode.DARK -> true
      AppThemeMode.SYSTEM -> systemDarkAtLaunch
    }
    enableEdgeToEdge(
      statusBarStyle = if (initialDark) {
        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
      } else {
        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
      },
      navigationBarStyle = if (initialDark) {
        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
      } else {
        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
      }
    )
    handleIntentTab(intent)
    setContent {
      LaunchedEffect(applicationContext) {
        withContext(Dispatchers.IO) {
          LanguagePreferences.getLanguage(applicationContext)
        }
      }
      val themeMode by ThemePreferences.themeModeFlow.collectAsStateWithLifecycle()
      val appLanguage by LanguagePreferences.languageFlow.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val isDarkTheme = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> systemDark
      }
      CompositionLocalProvider(LocalAppLanguage provides appLanguage) {
        MyApplicationTheme(darkTheme = isDarkTheme) {
          AdaptiveWindowProvider {
            RootAuthGate(
              requestedTab = requestedTabState,
              appCheckDebugToken = appCheckDebugTokenState,
              onConsumedRequestedTab = { requestedTabState = -1 }
            )
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIntentTab(intent)
    val debugToken = com.example.utils.extractAppCheckDebugToken(intent)
    if (!debugToken.isNullOrEmpty()) {
      appCheckDebugTokenState = debugToken
      val appCtx = applicationContext
      lifecycleScope.launch(Dispatchers.IO) {
        com.example.utils.configureAppCheck(appCtx, debugToken)
      }
    }
  }

  private fun handleIntentTab(intent: Intent?) {
    val tab = intent?.getIntExtra(StudyNotificationManager.EXTRA_TARGET_TAB, -1) ?: -1
    if (tab in 0..4) {
      requestedTabState = tab
    }
  }
}

@Composable
fun RootAuthGate(
  requestedTab: Int = -1,
  appCheckDebugToken: String? = null,
  onConsumedRequestedTab: () -> Unit = {}
) {
  val context = LocalContext.current
  val appContext = context.applicationContext
  val scope = rememberCoroutineScope()

  LaunchedEffect(appCheckDebugToken) {
    if (!appCheckDebugToken.isNullOrEmpty()) {
      withContext(Dispatchers.IO) {
        com.example.utils.configureAppCheck(appContext, appCheckDebugToken)
      }
    }
  }

  val authReady by produceState<FirebaseAuth?>(initialValue = null, appContext) {
    value = withContext(Dispatchers.IO) {
      com.example.utils.configureAppCheck(appContext, appCheckDebugToken)
      Firebase.auth
    }
  }

  val auth = authReady
  if (auth == null) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(warmScreenBackgroundBrush()),
      contentAlignment = Alignment.Center
    ) {
      CircularProgressIndicator()
    }
    return
  }

  val credentialManager = remember(context) { CredentialManager.create(context) }
  val currentUser by remember(auth) { auth.authStateFlow() }
    .collectAsStateWithLifecycle(initialValue = auth.currentUser)

  var isSigningIn by remember { mutableStateOf(false) }
  var manualSignInStarted by remember { mutableStateOf(false) }
  var cancelAttempts by remember { mutableIntStateOf(0) }
  var authError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(auth) {
    if (auth.currentUser == null) {
      androidx.compose.runtime.withFrameNanos { }
      delay(1100L)
      if (auth.currentUser == null && !manualSignInStarted && !isSigningIn) {
        AuthManager.attemptAutoSignIn(
          context = context,
          credentialManager = credentialManager,
          onAuthSuccess = {
            isSigningIn = false
            authError = null
            cancelAttempts = 0
          },
          onUnauthenticated = {
            // Ne pas écraser isSigningIn si l'utilisateur a cliqué entre-temps
          },
          scope = scope
        )
      }
    }
  }

  val user = currentUser
  if (user == null) {
    SignInScreen(
      isSigningIn = isSigningIn,
      errorMessage = authError,
      onDismissError = { authError = null },
      onGoogleSignInClick = {
        manualSignInStarted = true
        isSigningIn = true
        authError = null
        AuthManager.onGoogleSignInClicked(
          context = context,
          credentialManager = credentialManager,
          onAuthSuccess = {
            isSigningIn = false
            authError = null
            cancelAttempts = 0
          },
          onAuthError = { msg ->
            isSigningIn = false
            authError = msg
            cancelAttempts = 0
          },
          onAuthCancelled = { diagnostic ->
            isSigningIn = false
            cancelAttempts += 1
            authError = diagnostic ?: if (cancelAttempts >= 2) {
              AuthManager.publishedSignInDiagnosticMessage()
            } else {
              null
            }
          },
          scope = scope
        )
      }
    )
  } else {
    key(user.uid) {
      AuthenticatedAppContainer(
        currentUser = user,
        requestedTab = requestedTab,
        onConsumedRequestedTab = onConsumedRequestedTab,
        onSignOut = {
          AuthManager.signOut(credentialManager, scope)
        }
      )
    }
  }
}

private data class PreparedAppDeps(
  val database: AppDatabase,
  val bibleRepository: BibleReadingRepository,
  val studyRepository: StudyProgramRepository,
  val themeProgressRepository: ThemeMaterialProgressRepository,
  val themeNoteRepository: ThemeMaterialNoteRepository,
  val familyRepository: FamilyAndCommunityRepository,
  val serviceRepository: ServiceReportRepository
)

@Composable
fun AuthenticatedAppContainer(
  currentUser: FirebaseUser,
  requestedTab: Int = -1,
  onConsumedRequestedTab: () -> Unit = {},
  onSignOut: () -> Unit
) {
  val context = LocalContext.current
  val appContext = context.applicationContext
  val scope = rememberCoroutineScope()
  val uid = currentUser.uid

  val networkStatus by remember(appContext) {
    NetworkConnectivityMonitor.observeStatus(appContext).flowOn(Dispatchers.IO)
  }.collectAsStateWithLifecycle(
    initialValue = NetworkStatus(isOnline = false, transport = ConnectivityTransport.NONE)
  )

  val preparedDeps by produceState<PreparedAppDeps?>(initialValue = null, uid) {
    value = withContext(Dispatchers.IO) {
      val db = AppDatabase.getDatabase(appContext, scope)
      val firestore = FirebaseFirestore.getInstance(
        appContext.getString(R.string.firestore_database_id)
      )
      val firebaseAuth = Firebase.auth
      val studyRepo = StudyProgramRepository(
        dao = db.studySessionDao(),
        customThemeDao = db.customStudyThemeDao()
      )

      // Garantit qu'un changement de compte Google sur le même appareil n'expose pas les données privées locales du compte précédent
      val prefs = appContext.getSharedPreferences("culte_etude_account_prefs", Context.MODE_PRIVATE)
      val prev = prefs.getString("last_uid", null)
      if (prev != uid) {
        prefs.edit().putString("last_uid", uid).apply()
        if (prev != null) {
          studyRepo.resetSessionsForAccountSwitch()
        }
      }

      // Garantir l'initialisation sur la semaine du lancement sans thématiques pré-ajoutées
      studyRepo.ensureHorizonSeeded(appContext)

      PreparedAppDeps(
        database = db,
        bibleRepository = BibleReadingRepository(db.bibleReadingDao(), db.bibleCalendarNoteDao()),
        studyRepository = studyRepo,
        themeProgressRepository = ThemeMaterialProgressRepository(db.themeMaterialProgressDao()),
        themeNoteRepository = ThemeMaterialNoteRepository(db.themeMaterialNoteDao()),
        familyRepository = FamilyAndCommunityRepository(firestore, firebaseAuth),
        serviceRepository = ServiceReportRepository(
          db = firestore,
          auth = firebaseAuth,
          localDao = db.serviceReportLocalDao()
        )
      )
    }
  }

  val deps = preparedDeps
  if (deps == null) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(warmScreenBackgroundBrush()),
      contentAlignment = Alignment.Center
    ) {
      CircularProgressIndicator()
    }
    return
  }

  val database = deps.database
  val bibleRepository = deps.bibleRepository
  val studyRepository = deps.studyRepository
  val themeProgressRepository = deps.themeProgressRepository
  val themeNoteRepository = deps.themeNoteRepository
  val familyRepository = deps.familyRepository
  val serviceRepository = deps.serviceRepository

  val authFamilyViewModel: AuthFamilyViewModel = viewModel(
    key = "auth_family_$uid",
    factory = AuthFamilyViewModelFactory(uid, familyRepository, studyRepository)
  )
  val authFamilyState by authFamilyViewModel.uiState.collectAsStateWithLifecycle()

  LaunchedEffect(authFamilyState.successMessage) {
    val msg = authFamilyState.successMessage
    if (!msg.isNullOrBlank()) {
      Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
      authFamilyViewModel.clearMessages()
    }
  }

  LaunchedEffect(authFamilyState.errorMessage) {
    val msg = authFamilyState.errorMessage
    if (!msg.isNullOrBlank() && authFamilyState.userProfile?.onboardingCompleted == true) {
      Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
      authFamilyViewModel.clearMessages()
    }
  }

  val appLanguage = LocalAppLanguage.current

  if (authFamilyState.isLoadingProfile) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = L(
            "Chargement de votre programme…",
            "Loading your program…",
            "Cargando tu programa…"
          ),
          style = MaterialTheme.typography.bodyMedium
        )
      }
    }
    return
  }

  val profile = authFamilyState.userProfile
  if (profile == null || !profile.onboardingCompleted) {
    FamilyOnboardingScreen(
      initialDisplayName = currentUser.displayName.orEmpty(),
      email = currentUser.email.orEmpty(),
      isSaving = authFamilyState.isSaving,
      errorMessage = authFamilyState.errorMessage,
      onSave = { displayName, email, familyType, childrenAges, serviceProfile, joinCode, familyName ->
        authFamilyViewModel.saveOnboarding(
          displayName = displayName,
          email = email,
          familyType = familyType,
          childrenAges = childrenAges,
          serviceProfile = serviceProfile,
          joinFamilyCode = joinCode,
          familyName = familyName
        )
      },
      onSignOut = onSignOut
    )
    return
  }

  val culteFamilialViewModel: CulteFamilialViewModel = viewModel(
    key = "family_$uid",
    factory = StudyProgramViewModelFactory(studyRepository, uid, familyRepository)
  )

  // Synchroniser l'indicateur réseau en temps réel vers le ViewModel actif (Culte familial)
  LaunchedEffect(networkStatus.isOnline) {
    culteFamilialViewModel.setNetworkOnline(networkStatus.isOnline)
  }

  val getBibleViewModel: @Composable () -> BibleReadingViewModel = {
    viewModel(
      key = "bible_$uid",
      factory = BibleReadingViewModelFactory(
        repository = bibleRepository,
        studyRepository = studyRepository,
        context = context,
        themeNoteDao = database.themeMaterialNoteDao(),
        themeProgressDao = database.themeMaterialProgressDao()
      )
    )
  }

  val getEtudeIndividuelleViewModel: @Composable () -> EtudeIndividuelleViewModel = {
    val vm: EtudeIndividuelleViewModel = viewModel(
      key = "personal_$uid",
      factory = StudyProgramViewModelFactory(studyRepository, uid, familyRepository)
    )
    LaunchedEffect(networkStatus.isOnline) {
      vm.setNetworkOnline(networkStatus.isOnline)
    }
    vm
  }

  // 0 = Culte familial, 1 = Étude perso, 2 = Service, 3 = Plan Biblique, 4 = Agenda & Stats
  var selectedNavigationIndex by rememberSaveable { mutableIntStateOf(0) }
  LaunchedEffect(requestedTab) {
    if (requestedTab in 0..4) {
      selectedNavigationIndex = requestedTab
      onConsumedRequestedTab()
    }
  }

  var showFamilyProfileConfig by remember { mutableStateOf(false) }
  var showAdminModerationDialog by remember { mutableStateOf(false) }
  var showConnectivityDetailsDialog by remember { mutableStateOf(false) }
  var showGlobalRemindersDialog by remember { mutableStateOf(false) }
  var showNotesExportDialog by remember { mutableStateOf(false) }
  var showBackupRestoreDialog by remember { mutableStateOf(false) }
  var showJwOrgAgentScreen by rememberSaveable { mutableStateOf(false) }
  var pendingJwAgentMode by rememberSaveable { mutableStateOf<JwAgentStudyMode?>(null) }

  val openJwOrgAgent: (JwAgentStudyMode) -> Unit = { mode ->
    pendingJwAgentMode = mode
    showJwOrgAgentScreen = true
  }

  val studyRemindersRevision by StudyNotificationManager.remindersRevision.collectAsStateWithLifecycle()
  val hasAnyReminderActive by produceState(
    initialValue = false,
    showGlobalRemindersDialog,
    studyRemindersRevision
  ) {
    value = withContext(Dispatchers.IO) {
      BibleReminderManager(context).isReminderEnabled() ||
        StudyNotificationManager(context).getConfig(StudyReminderType.FAMILY_WORSHIP).enabled ||
        StudyNotificationManager(context).getConfig(StudyReminderType.PERSONAL_STUDY).enabled
    }
  }

  val adaptiveInfo = LocalAdaptiveWindowInfo.current
  val destinations = remember(appLanguage) {
    listOf(
      AppNavDestination(
        index = 0,
        shortLabel = txt("Culte", "Worship", "Adoración", appLanguage),
        fullLabel = txt("Culte familial", "Family Worship", "Adoración en familia", appLanguage),
        shortcutHint = "Alt+1",
        selectedIcon = Icons.Filled.FamilyRestroom,
        unselectedIcon = Icons.Outlined.FamilyRestroom,
        testTag = "nav_item_culte_familial"
      ),
      AppNavDestination(
        index = 1,
        shortLabel = txt("Étude", "Study", "Estudio", appLanguage),
        fullLabel = txt("Étude individuelle", "Personal Study", "Estudio personal", appLanguage),
        shortcutHint = "Alt+2",
        selectedIcon = Icons.Filled.AutoStories,
        unselectedIcon = Icons.Outlined.AutoStories,
        testTag = "nav_item_etude_individuelle"
      ),
      AppNavDestination(
        index = 2,
        shortLabel = txt("Service", "Ministry", "Servicio", appLanguage),
        fullLabel = txt("Rapport de service", "Ministry Report", "Informe de servicio", appLanguage),
        shortcutHint = "Alt+3",
        selectedIcon = Icons.Filled.AccessTime,
        unselectedIcon = Icons.Outlined.AccessTime,
        testTag = "nav_item_service"
      ),
      AppNavDestination(
        index = 3,
        shortLabel = txt("Bible", "Bible", "Biblia", appLanguage),
        fullLabel = txt("Plan de lecture", "Reading Plan", "Plan de lectura", appLanguage),
        shortcutHint = "Alt+4",
        selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
        testTag = "nav_item_bible_room"
      ),
      AppNavDestination(
        index = 4,
        shortLabel = txt("Agenda", "Agenda", "Agenda", appLanguage),
        fullLabel = txt("Agenda & Stats", "Calendar & Stats", "Agenda y Estadísticas", appLanguage),
        shortcutHint = "Alt+5",
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_item_agenda_stats"
      )
    )
  }

  val keyboardShortcutModifier = Modifier.onPreviewKeyEvent { event ->
    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
    if (event.key == Key.Escape) {
      when {
        showAdminModerationDialog -> { showAdminModerationDialog = false; true }
        showBackupRestoreDialog -> { showBackupRestoreDialog = false; true }
        showConnectivityDetailsDialog -> { showConnectivityDetailsDialog = false; true }
        showGlobalRemindersDialog -> { showGlobalRemindersDialog = false; true }
        showNotesExportDialog -> { showNotesExportDialog = false; true }
        showJwOrgAgentScreen -> { showJwOrgAgentScreen = false; true }
        showFamilyProfileConfig -> { showFamilyProfileConfig = false; true }
        else -> false
      }
    } else if (event.isAltPressed || event.isCtrlPressed) {
      when (event.key) {
        Key.One, Key.NumPad1 -> { selectedNavigationIndex = 0; showFamilyProfileConfig = false; true }
        Key.Two, Key.NumPad2 -> { selectedNavigationIndex = 1; showFamilyProfileConfig = false; true }
        Key.Three, Key.NumPad3 -> { selectedNavigationIndex = 2; showFamilyProfileConfig = false; true }
        Key.Four, Key.NumPad4 -> { selectedNavigationIndex = 3; showFamilyProfileConfig = false; true }
        Key.Five, Key.NumPad5 -> { selectedNavigationIndex = 4; showFamilyProfileConfig = false; true }
        else -> false
      }
    } else {
      false
    }
  }

  if (showFamilyProfileConfig) {
    val bibleVmForSettings = getBibleViewModel()
    val bibleUiStateForSettings by bibleVmForSettings.uiState.collectAsStateWithLifecycle()
    Box(modifier = Modifier.fillMaxSize().then(keyboardShortcutModifier)) {
      FamilyProfileConfigScreen(
        userProfile = profile,
        familyHousehold = authFamilyState.familyHousehold,
        isAdmin = authFamilyState.isAdmin,
        isSaving = authFamilyState.isSaving,
        biblePlanConfig = bibleUiStateForSettings.planConfig,
        onSaveBiblePlanConfig = { duration, order, startToday ->
          bibleVmForSettings.updateBiblePlan(
            duration = duration,
            order = order,
            startToday = startToday
          )
        },
        onOpenReminders = { showGlobalRemindersDialog = true },
        onNavigateBack = { showFamilyProfileConfig = false },
        onSaveComposition = { familyName, familyType, childrenAges ->
          authFamilyViewModel.updateFamilyComposition(familyName, familyType, childrenAges)
        },
        onSaveServiceProfile = { serviceProfile ->
          authFamilyViewModel.updateServiceProfile(serviceProfile)
        },
        onOpenAdminModeration = { showAdminModerationDialog = true },
        onSignOut = {
          showFamilyProfileConfig = false
          onSignOut()
        },
        backupRestoreContent = {
          BackupRestoreCard(
            database = database,
            currentUid = uid,
            onBackupRestored = { bibleVmForSettings.reloadFromPreferences() }
          )
        }
      )
    }
    if (showGlobalRemindersDialog) {
      StudyRemindersCenterDialog(
        isOpen = true,
        initialFocusType = StudyReminderType.PERSONAL_STUDY,
        onClose = { showGlobalRemindersDialog = false }
      )
    }
    if (showAdminModerationDialog) {
      val familyUiState by culteFamilialViewModel.uiState.collectAsStateWithLifecycle()
      CommunityThemesAndAdminDialog(
        approvedThemes = familyUiState.approvedCommunityThemes,
        mySubmissions = familyUiState.mySubmittedThemes,
        pendingAdminThemes = familyUiState.pendingThemesForAdmin,
        isAdmin = authFamilyState.isAdmin,
        initialTab = 2,
        onDismiss = { showAdminModerationDialog = false },
        onModerateTheme = { themeId, approve ->
          culteFamilialViewModel.moderateCommunityTheme(themeId, approve)
        }
      )
    }
    return
  }

  if (showJwOrgAgentScreen) {
    val jwOrgAgentViewModel: JwOrgAgentViewModel = viewModel(
      key = "jw_agent_$uid",
      factory = JwOrgAgentViewModelFactory(studyRepository)
    )
    LaunchedEffect(pendingJwAgentMode) {
      pendingJwAgentMode?.let { mode ->
        jwOrgAgentViewModel.setMode(mode)
        pendingJwAgentMode = null
      }
    }
    LaunchedEffect(networkStatus.isOnline) {
      jwOrgAgentViewModel.setNetworkOnline(networkStatus.isOnline)
    }
    val familyUiState by culteFamilialViewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(familyUiState.familySummaryLabel, profile.childrenAges) {
      jwOrgAgentViewModel.updateFamilyContext(
        summaryLabel = familyUiState.familySummaryLabel,
        childrenAges = profile.childrenAges
      )
    }
    val etudeIndividuelleViewModel = getEtudeIndividuelleViewModel()
    val personalUiState by etudeIndividuelleViewModel.uiState.collectAsStateWithLifecycle()
    Box(modifier = Modifier.fillMaxSize().then(keyboardShortcutModifier)) {
      JwOrgAgentScreen(
        viewModel = jwOrgAgentViewModel,
        onClose = { showJwOrgAgentScreen = false },
        familySessions = familyUiState.allSessions,
        personalSessions = personalUiState.allSessions,
        onInsertIntoSession = { targetProfile, session, idea ->
          val titleDisplay = idea.localizedTitle(appLanguage)
          val dateDisplay = AppDateLocalization.formatShortDateFromIso(
            session.mondayDateIso,
            session.mondayDateShortFr,
            appLanguage
          )
          if (targetProfile == StudyProgramSeedData.PROFILE_PERSONAL) {
            etudeIndividuelleViewModel.applyThemeToSession(session, idea)
            Toast.makeText(
              context,
              txt(
                "Thème « $titleDisplay » inséré en Étude individuelle ($dateDisplay)",
                "Topic \"$titleDisplay\" added to Personal Study ($dateDisplay)",
                "Tema «$titleDisplay» añadido a Estudio personal ($dateDisplay)",
                appLanguage
              ),
              Toast.LENGTH_SHORT
            ).show()
          } else {
            culteFamilialViewModel.applyThemeToSession(session, idea)
            Toast.makeText(
              context,
              txt(
                "Thème « $titleDisplay » inséré en Culte familial ($dateDisplay)",
                "Topic \"$titleDisplay\" added to Family Worship ($dateDisplay)",
                "Tema «$titleDisplay» añadido a Adoración en familia ($dateDisplay)",
                appLanguage
              ),
              Toast.LENGTH_SHORT
            ).show()
          }
        },
        onInsertOnNewDate = { targetProfile, year, monthZero, day, idea ->
          val titleDisplay = idea.localizedTitle(appLanguage)
          if (targetProfile == StudyProgramSeedData.PROFILE_PERSONAL) {
            etudeIndividuelleViewModel.insertThemeOnDate(idea, year, monthZero, day)
          } else {
            culteFamilialViewModel.insertThemeOnDate(idea, year, monthZero, day)
          }
          Toast.makeText(
            context,
            txt(
              "Thème « $titleDisplay » planifié dans votre calendrier",
              "Topic \"$titleDisplay\" scheduled in your calendar",
              "Tema «$titleDisplay» programado en tu calendario",
              appLanguage
            ),
            Toast.LENGTH_SHORT
          ).show()
        },
        onSaveThemeToExistingLibrary = { idea, category, targetAudience ->
          jwOrgAgentViewModel.addThemeToExistingLibrary(
            idea = idea,
            category = category,
            targetAudience = targetAudience
          )
          Toast.makeText(
            context,
            txt(
              "Thème « ${idea.localizedTitle(appLanguage)} » ajouté aux Thèmes d'étude (${category.localizedLabel(appLanguage)})",
              "Topic \"${idea.localizedTitle(appLanguage)}\" added to Study Topics (${category.localizedLabel(appLanguage)})",
              "Tema «${idea.localizedTitle(appLanguage)}» añadido a Temas de estudio (${category.localizedLabel(appLanguage)})",
              appLanguage
            ),
            Toast.LENGTH_SHORT
          ).show()
        },
        onNavigateToPlanning = { targetProfile ->
          showJwOrgAgentScreen = false
          selectedNavigationIndex = if (targetProfile == StudyProgramSeedData.PROFILE_PERSONAL) 1 else 0
        },
        onApplyToFamily = { idea ->
          culteFamilialViewModel.applySuggestedThemeToNextSession(idea)
          Toast.makeText(
            context,
            txt(
              "Thème « ${idea.localizedTitle(appLanguage)} » appliqué au prochain Culte familial",
              "Topic \"${idea.localizedTitle(appLanguage)}\" applied to next Family Worship",
              "Tema «${idea.localizedTitle(appLanguage)}» aplicado a la próxima Adoración en familia",
              appLanguage
            ),
            Toast.LENGTH_SHORT
          ).show()
          showJwOrgAgentScreen = false
          selectedNavigationIndex = 0
        },
        onApplyToPersonal = { idea ->
          etudeIndividuelleViewModel.applySuggestedThemeToNextSession(idea)
          Toast.makeText(
            context,
            txt(
              "Thème « ${idea.localizedTitle(appLanguage)} » appliqué à la prochaine Étude individuelle",
              "Topic \"${idea.localizedTitle(appLanguage)}\" applied to next Personal Study",
              "Tema «${idea.localizedTitle(appLanguage)}» aplicado al próximo Estudio personal",
              appLanguage
            ),
            Toast.LENGTH_SHORT
          ).show()
          showJwOrgAgentScreen = false
          selectedNavigationIndex = 1
        }
      )
    }
    return
  }

  val renderActiveTabContent: @Composable (Modifier) -> Unit = { contentModifier ->
    when (selectedNavigationIndex) {
      0 -> CulteFamilialScreen(
        viewModel = culteFamilialViewModel,
        onOpenFamilySettings = { showFamilyProfileConfig = true },
        onOpenNotesExport = { showNotesExportDialog = true },
        onOpenJwOrgAgent = { openJwOrgAgent(JwAgentStudyMode.FAMILY_WORSHIP) },
        modifier = contentModifier
      )
      1 -> {
        val etudeIndividuelleViewModel = getEtudeIndividuelleViewModel()
        EtudeIndividuelleScreen(
          viewModel = etudeIndividuelleViewModel,
          onOpenFamilySettings = { showFamilyProfileConfig = true },
          onOpenNotesExport = { showNotesExportDialog = true },
          onOpenJwOrgAgent = { openJwOrgAgent(JwAgentStudyMode.PERSONAL_STUDY) },
          modifier = contentModifier
        )
      }
      2 -> {
        val serviceReportViewModel: ServiceReportViewModel = viewModel(
          key = "service_$uid",
          factory = ServiceReportViewModelFactory(uid, serviceRepository, familyRepository)
        )
        ServiceReportScreen(
          viewModel = serviceReportViewModel,
          modifier = contentModifier
        )
      }
      3 -> BibleReadingScreen(
        viewModel = getBibleViewModel(),
        childrenAges = profile.childrenAges,
        userProfile = profile,
        modifier = contentModifier
      )
      4 -> {
        val googleCalendarViewModel: com.example.calendar.GoogleCalendarSyncViewModel = viewModel(
          key = "gcal_$uid",
          factory = com.example.calendar.GoogleCalendarSyncViewModelFactory(appContext, uid)
        )
        AgendaAndStatsScreen(
          viewModel = getBibleViewModel(),
          studyRepository = studyRepository,
          googleCalendarViewModel = googleCalendarViewModel,
          modifier = contentModifier
        )
      }
    }
  }

  val isDarkTheme = LocalIsDarkTheme.current
  val onToggleThemeMode: () -> Unit = {
    ThemePreferences.toggleLightDark(context, isDarkTheme)
  }
  val bgBrush = warmScreenBackgroundBrush()

  when (adaptiveInfo.navigationType) {
    AdaptiveNavigationType.BOTTOM_BAR -> {
      Scaffold(
        modifier = Modifier
          .fillMaxSize()
          .background(bgBrush)
          .then(keyboardShortcutModifier),
        containerColor = Color.Transparent,
        topBar = {
          AppGlobalConnectivityHeader(
            networkStatus = networkStatus,
            hasAnyReminderActive = hasAnyReminderActive,
            isDarkTheme = isDarkTheme,
            showBrandTitle = true,
            onToggleThemeMode = onToggleThemeMode,
            onOpenConnectivityInfo = { showConnectivityDetailsDialog = true },
            onOpenReminders = { showGlobalRemindersDialog = true },
            onOpenJwOrgAgent = {
              val mode = when (selectedNavigationIndex) {
                0 -> JwAgentStudyMode.FAMILY_WORSHIP
                1 -> JwAgentStudyMode.PERSONAL_STUDY
                else -> JwAgentStudyMode.BOTH
              }
              openJwOrgAgent(mode)
            },
            onOpenSettings = { showFamilyProfileConfig = true }
          )
        },
        bottomBar = {
          NavigationBar(
            modifier = Modifier.testTag("native_bottom_navigation"),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
          ) {
            destinations.forEach { dest ->
              val selected = selectedNavigationIndex == dest.index
              NavigationBarItem(
                selected = selected,
                onClick = { selectedNavigationIndex = dest.index },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.fullLabel,
                    modifier = Modifier.size(23.dp)
                  )
                },
                label = {
                  Text(
                    text = dest.shortLabel,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.primary,
                  selectedTextColor = MaterialTheme.colorScheme.primary,
                  indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                  .desktopPointerHover()
                  .testTag(dest.testTag)
              )
            }
          }
        }
      ) { innerPadding ->
        renderActiveTabContent(
          Modifier
            .fillMaxSize()
            .padding(innerPadding)
        )
      }
    }

    AdaptiveNavigationType.NAVIGATION_RAIL -> {
      Scaffold(
        modifier = Modifier
          .fillMaxSize()
          .background(bgBrush)
          .then(keyboardShortcutModifier),
        containerColor = Color.Transparent,
        topBar = {
          AppGlobalConnectivityHeader(
            networkStatus = networkStatus,
            hasAnyReminderActive = hasAnyReminderActive,
            isDarkTheme = isDarkTheme,
            showBrandTitle = true,
            onToggleThemeMode = onToggleThemeMode,
            onOpenConnectivityInfo = { showConnectivityDetailsDialog = true },
            onOpenReminders = { showGlobalRemindersDialog = true },
            onOpenJwOrgAgent = {
              val mode = when (selectedNavigationIndex) {
                0 -> JwAgentStudyMode.FAMILY_WORSHIP
                1 -> JwAgentStudyMode.PERSONAL_STUDY
                else -> JwAgentStudyMode.BOTH
              }
              openJwOrgAgent(mode)
            },
            onOpenSettings = { showFamilyProfileConfig = true }
          )
        }
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        ) {
          NavigationRail(
            modifier = Modifier
              .fillMaxHeight()
              .testTag("native_navigation_rail"),
            containerColor = MaterialTheme.colorScheme.surface,
            header = {
              IconButton(
                onClick = { showFamilyProfileConfig = true },
                modifier = Modifier
                  .padding(top = 6.dp)
                  .desktopPointerHover()
                  .testTag("rail_settings_button")
              ) {
                Icon(
                  imageVector = Icons.Outlined.Settings,
                  contentDescription = L("Paramètres (4 situations)", "Settings (4 situations)", "Ajustes (4 situaciones)"),
                  tint = MaterialTheme.colorScheme.primary
                )
              }
            }
          ) {
            Spacer(modifier = Modifier.height(4.dp))
            destinations.forEach { dest ->
              val selected = selectedNavigationIndex == dest.index
              NavigationRailItem(
                selected = selected,
                onClick = { selectedNavigationIndex = dest.index },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.fullLabel,
                    modifier = Modifier.size(23.dp)
                  )
                },
                label = {
                  Text(
                    text = dest.shortLabel,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.primary,
                  selectedTextColor = MaterialTheme.colorScheme.primary,
                  indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                  .desktopPointerHover()
                  .testTag(dest.testTag)
              )
            }
          }
          VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
          renderActiveTabContent(
            Modifier
              .weight(1f)
              .fillMaxHeight()
          )
        }
      }
    }

    AdaptiveNavigationType.PERMANENT_DRAWER -> {
      val familyUiState by culteFamilialViewModel.uiState.collectAsStateWithLifecycle()
      Row(
        modifier = Modifier
          .fillMaxSize()
          .background(bgBrush)
          .then(keyboardShortcutModifier)
      ) {
        DesktopPermanentSidebar(
          destinations = destinations,
          selectedIndex = selectedNavigationIndex,
          userDisplayName = profile.displayName,
          familySummary = familyUiState.familySummaryLabel,
          networkStatus = networkStatus,
          isDarkTheme = isDarkTheme,
          onSelectDestination = { selectedNavigationIndex = it },
          onOpenFamilyProfile = { showFamilyProfileConfig = true },
          onToggleThemeMode = onToggleThemeMode,
          onOpenReminders = { showGlobalRemindersDialog = true },
          onOpenConnectivityInfo = { showConnectivityDetailsDialog = true }
        )

        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

        Scaffold(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          containerColor = Color.Transparent,
          topBar = {
            AppGlobalConnectivityHeader(
              networkStatus = networkStatus,
              hasAnyReminderActive = hasAnyReminderActive,
              isDarkTheme = isDarkTheme,
              showBrandTitle = false,
              currentSectionTitle = destinations.getOrNull(selectedNavigationIndex)?.fullLabel,
              onToggleThemeMode = onToggleThemeMode,
              onOpenConnectivityInfo = { showConnectivityDetailsDialog = true },
              onOpenReminders = { showGlobalRemindersDialog = true },
              onOpenJwOrgAgent = {
                val mode = when (selectedNavigationIndex) {
                  0 -> JwAgentStudyMode.FAMILY_WORSHIP
                  1 -> JwAgentStudyMode.PERSONAL_STUDY
                  else -> JwAgentStudyMode.BOTH
                }
                openJwOrgAgent(mode)
              },
              onOpenSettings = { showFamilyProfileConfig = true }
            )
          }
        ) { innerPadding ->
          renderActiveTabContent(
            Modifier
              .fillMaxSize()
              .padding(innerPadding)
          )
        }
      }
    }
  }

  if (showConnectivityDetailsDialog) {
    RoomSyncDetailsDialog(
      networkStatus = networkStatus,
      onOpenBackupRestore = {
        showConnectivityDetailsDialog = false
        showBackupRestoreDialog = true
      },
      onDismiss = { showConnectivityDetailsDialog = false }
    )
  }

  if (showBackupRestoreDialog) {
    val bibleViewModel = getBibleViewModel()
    BackupRestoreDialog(
      database = database,
      currentUid = uid,
      onBackupRestored = { bibleViewModel.reloadFromPreferences() },
      onDismiss = { showBackupRestoreDialog = false }
    )
  }

  if (showGlobalRemindersDialog) {
    StudyRemindersCenterDialog(
      isOpen = true,
      initialFocusType = when (selectedNavigationIndex) {
        0 -> StudyReminderType.FAMILY_WORSHIP
        1 -> StudyReminderType.PERSONAL_STUDY
        else -> null
      },
      onClose = { showGlobalRemindersDialog = false }
    )
  }

  if (showNotesExportDialog) {
    val bibleViewModel = getBibleViewModel()
    val bibleUiState by bibleViewModel.uiState.collectAsStateWithLifecycle()
    val materialNotes by themeNoteRepository.notesByMaterialKey.collectAsStateWithLifecycle(initialValue = emptyMap())
    NotesExportDialog(
      bibleNotes = bibleUiState.bibleNotesList,
      familyNotes = bibleUiState.familyNotesList,
      personalNotes = bibleUiState.personalNotesList,
      calendarNotes = bibleUiState.calendarNotesList,
      themeMaterialNotes = materialNotes.values.sortedByDescending { it.updatedAt },
      onDismiss = { showNotesExportDialog = false }
    )
  }

  if (showAdminModerationDialog) {
    val familyUiState by culteFamilialViewModel.uiState.collectAsStateWithLifecycle()
    CommunityThemesAndAdminDialog(
      approvedThemes = familyUiState.approvedCommunityThemes,
      mySubmissions = familyUiState.mySubmittedThemes,
      pendingAdminThemes = familyUiState.pendingThemesForAdmin,
      isAdmin = authFamilyState.isAdmin,
      initialTab = 2,
      onDismiss = { showAdminModerationDialog = false },
      onModerateTheme = { themeId, approve ->
        culteFamilialViewModel.moderateCommunityTheme(themeId, approve)
      }
    )
  }
}

private data class AppNavDestination(
  val index: Int,
  val shortLabel: String,
  val fullLabel: String,
  val shortcutHint: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String
)

@Composable
private fun DesktopPermanentSidebar(
  destinations: List<AppNavDestination>,
  selectedIndex: Int,
  userDisplayName: String,
  familySummary: String,
  networkStatus: NetworkStatus,
  isDarkTheme: Boolean,
  onSelectDestination: (Int) -> Unit,
  onOpenFamilyProfile: () -> Unit,
  onToggleThemeMode: () -> Unit,
  onOpenReminders: () -> Unit,
  onOpenConnectivityInfo: () -> Unit
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    modifier = Modifier
      .width(248.dp)
      .fillMaxHeight()
      .testTag("native_desktop_sidebar")
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 12.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(34.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(19.dp)
              )
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = L("Culte & Étude", "Worship & Study", "Adoración y Estudio"),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = L("Tablette & Bureau", "Tablet & Desktop", "Tableta y Escritorio"),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        destinations.forEach { dest ->
          val selected = selectedIndex == dest.index
          NavigationDrawerItem(
            selected = selected,
            onClick = { onSelectDestination(dest.index) },
            icon = {
              Icon(
                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                contentDescription = dest.fullLabel,
                modifier = Modifier.size(20.dp)
              )
            },
            label = {
              Text(
                text = dest.fullLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            },
            badge = {
              Text(
                text = dest.shortcutHint,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            },
            colors = NavigationDrawerItemDefaults.colors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
              selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier
              .desktopPointerHover()
              .testTag(dest.testTag)
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .desktopPointerHover()
            .clickable { onOpenFamilyProfile() }
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.FamilyRestroom,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = userDisplayName.ifBlank { L("Mon foyer", "My household", "Mi hogar") },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = familySummary,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = onToggleThemeMode,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .desktopPointerHover()
            .testTag("desktop_theme_toggle_button")
        ) {
          Icon(
            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (isDarkTheme) {
              L("Passer en mode clair", "Switch to light mode", "Cambiar a modo claro")
            } else {
              L("Passer en mode sombre", "Switch to dark mode", "Cambiar a modo oscuro")
            },
            fontSize = 12.sp
          )
        }

        OutlinedButton(
          onClick = onOpenReminders,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .desktopPointerHover()
        ) {
          Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(L("Rappels locaux", "Local reminders", "Recordatorios locales"), fontSize = 12.sp)
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (networkStatus.isOnline) ForestGreenContainer.copy(alpha = 0.7f) else AmberContainer,
          modifier = Modifier
            .fillMaxWidth()
            .desktopPointerHover()
            .clickable { onOpenConnectivityInfo() }
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.Keyboard,
              contentDescription = null,
              tint = if (networkStatus.isOnline) ForestGreenOnContainer else AmberOnContainer,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = L(
                "Raccourcis Alt+1..5 · Échap",
                "Shortcuts Alt+1..5 · Esc",
                "Atajos Alt+1..5 · Esc"
              ),
              style = MaterialTheme.typography.labelSmall,
              fontSize = 10.5.sp,
              color = if (networkStatus.isOnline) ForestGreenOnContainer else AmberOnContainer
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AppGlobalConnectivityHeader(
  networkStatus: NetworkStatus,
  hasAnyReminderActive: Boolean,
  isDarkTheme: Boolean,
  showBrandTitle: Boolean = true,
  currentSectionTitle: String? = null,
  onToggleThemeMode: () -> Unit,
  onOpenConnectivityInfo: () -> Unit,
  onOpenReminders: () -> Unit,
  onOpenJwOrgAgent: () -> Unit = {},
  onOpenSettings: () -> Unit = {}
) {
  val isOnline = networkStatus.isOnline
  val pillBg by animateColorAsState(
    targetValue = if (isOnline) ForestGreenContainer else AmberContainer,
    label = "connectivity_bg"
  )
  val pillFg by animateColorAsState(
    targetValue = if (isOnline) ForestGreenOnContainer else AmberOnContainer,
    label = "connectivity_fg"
  )
  val accentColor by animateColorAsState(
    targetValue = if (isOnline) ForestGreenTertiary else AmberSecondary,
    label = "connectivity_accent"
  )

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("app_global_connectivity_header"),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.horizontalGradient(
            listOf(
              MaterialTheme.colorScheme.surface,
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
              MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.22f)
            )
          )
        )
        .windowInsetsPadding(WindowInsets.statusBars)
    ) {
      val adaptiveWindow = LocalAdaptiveWindowInfo.current
      val compactTopBar = adaptiveWindow.widthDp < 520
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = if (compactTopBar) 10.dp else 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          if (showBrandTitle) {
            Surface(
              shape = RoundedCornerShape(9.dp),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(26.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.MenuBook,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(15.dp)
                )
              }
            }
            Spacer(modifier = Modifier.width(6.dp))
          }
          val appTitle = L("Culte & Étude", "Worship & Study", "Adoración y Estudio")
          Text(
            text = if (showBrandTitle) appTitle else (currentSectionTitle ?: appTitle),
            style = if (compactTopBar) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(if (compactTopBar) 2.dp else 4.dp)
        ) {
          // Pilule claire d'état En-ligne / Hors-ligne & Synchronisation Room
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = pillBg,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            modifier = Modifier
              .clickable { onOpenConnectivityInfo() }
              .testTag("app_connectivity_status_pill")
          ) {
            Row(
              modifier = Modifier.padding(
                horizontal = if (compactTopBar) 7.dp else 10.dp,
                vertical = 5.dp
              ),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .background(accentColor, CircleShape)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                contentDescription = if (isOnline) {
                  L("Mode connecté", "Online mode", "Modo conectado")
                } else {
                  L("Mode hors-ligne", "Offline mode", "Modo sin conexión")
                },
                tint = pillFg,
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (compactTopBar) {
                  if (isOnline) {
                    when (networkStatus.transport) {
                      ConnectivityTransport.WIFI -> "Wi-Fi"
                      ConnectivityTransport.CELLULAR -> L("Mobile", "Mobile", "Móvil")
                      else -> L("En ligne", "Online", "En línea")
                    }
                  } else {
                    L("Hors-ligne", "Offline", "Sin red")
                  }
                } else if (isOnline) {
                  when (networkStatus.transport) {
                    ConnectivityTransport.WIFI -> L("Connecté (Wi-Fi) · Sync active", "Connected (Wi-Fi) · Sync active", "Conectado (Wi-Fi) · Sinc. activa")
                    ConnectivityTransport.CELLULAR -> L("Connecté (Mobile) · Sync active", "Connected (Mobile) · Sync active", "Conectado (Móvil) · Sinc. activa")
                    else -> L("Connecté · Sync Room active", "Connected · Room Sync active", "Conectado · Sinc. Room activa")
                  }
                } else {
                  L("Hors-ligne · Cache Room actif", "Offline · Room cache active", "Sin conexión · Caché Room activa")
                },
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = pillFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          LanguageMenuButton(compact = compactTopBar)

          IconButton(
            onClick = onToggleThemeMode,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .size(34.dp)
              .desktopPointerHover()
              .testTag("theme_mode_toggle_button")
          ) {
            Icon(
              imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
              contentDescription = if (isDarkTheme) {
                L("Activer le mode clair", "Enable light mode", "Activar modo claro")
              } else {
                L("Activer le mode sombre", "Enable dark mode", "Activar modo oscuro")
              },
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(19.dp)
            )
          }

          IconButton(
            onClick = onOpenJwOrgAgent,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .size(34.dp)
              .desktopPointerHover()
              .testTag("global_jw_agent_button")
          ) {
            Icon(
              imageVector = Icons.Default.AutoAwesome,
              contentDescription = L("Agent jw.org", "jw.org Assistant", "Asistente jw.org"),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(19.dp)
            )
          }

          IconButton(
            onClick = onOpenReminders,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .size(34.dp)
              .desktopPointerHover()
              .testTag("global_notifications_button")
          ) {
            Icon(
              imageVector = if (hasAnyReminderActive) Icons.Default.NotificationsActive else Icons.Outlined.Notifications,
              contentDescription = L("Notifications locales d'étude", "Local study reminders", "Recordatorios locales de estudio"),
              tint = if (hasAnyReminderActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(19.dp)
            )
          }

          IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .size(34.dp)
              .desktopPointerHover()
              .testTag("global_settings_button")
          ) {
            Icon(
              imageVector = Icons.Outlined.Settings,
              contentDescription = L("Paramètres (4 situations)", "Settings (4 situations)", "Ajustes (4 situaciones)"),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(19.dp)
            )
          }
        }
      }

      AnimatedVisibility(visible = !isOnline) {
        Surface(
          color = AmberContainer.copy(alpha = 0.7f),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenConnectivityInfo() }
            .testTag("offline_room_explanation_banner")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.Storage,
              contentDescription = null,
              tint = AmberOnContainer,
              modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = L(
                "Hors connexion : vos modifications sont enregistrées localement dans Room et seront synchronisées au retour du réseau.",
                "Offline: your changes are saved locally in Room and will sync once the connection returns.",
                "Sin conexión: tus cambios se guardan localmente en Room y se sincronizarán al volver la red."
              ),
              style = MaterialTheme.typography.labelSmall,
              fontSize = 10.5.sp,
              color = AmberOnContainer,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }
  }
}

@Composable
private fun RoomSyncDetailsDialog(
  networkStatus: NetworkStatus,
  onOpenBackupRestore: () -> Unit = {},
  onDismiss: () -> Unit
) {
  val isOnline = networkStatus.isOnline
  val lang = LocalAppLanguage.current
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
        contentDescription = null,
        tint = if (isOnline) ForestGreenTertiary else AmberSecondary,
        modifier = Modifier.size(30.dp)
      )
    },
    title = {
      Text(
        text = if (isOnline) {
          L("Connexion active & Synchronisation", "Active Connection & Sync", "Conexión activa y Sincronización")
        } else {
          L("Mode hors-ligne (Cache Room)", "Offline Mode (Room Cache)", "Modo sin conexión (Caché Room)")
        },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (isOnline) ForestGreenContainer else AmberContainer,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = if (isOnline) {
              L(
                "État réseau : ${networkStatus.localizedLabel(lang)}. La synchronisation bidirectionnelle avec le Cloud et les articles jw.org est opérationnelle.",
                "Network status: ${networkStatus.localizedLabel(lang)}. Two-way cloud sync and jw.org articles are active.",
                "Estado de red: ${networkStatus.localizedLabel(lang)}. La sincronización bidireccional con la nube y los artículos de jw.org está activa."
              )
            } else {
              L(
                "État réseau : Hors-ligne. Aucune connexion Internet détectée.",
                "Network status: Offline. No Internet connection detected.",
                "Estado de red: Sin conexión. No se detectó conexión a Internet."
              )
            },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isOnline) ForestGreenOnContainer else AmberOnContainer,
            modifier = Modifier.padding(10.dp)
          )
        }
        Text(
          text = L(
            "• Base locale Room : votre Plan biblique, vos programmes d'étude (Culte familial & Étude individuelle), vos articles jw.org en cache et vos notes sont toujours disponibles sans connexion.",
            "• Local Room database: your Bible reading plan, study programs (Family Worship & Personal Study), cached jw.org articles, and notes are always available offline.",
            "• Base local Room: tu Plan bíblico, tus programas de estudio (Adoración en familia y Estudio personal), artículos en caché y notas siguen disponibles sin conexión."
          ),
          style = MaterialTheme.typography.bodySmall
        )
        Text(
          text = L(
            "• Synchronisation : dès que vous êtes connecté, vos mises à jour sont enregistrées localement dans Room puis répliquées vers votre foyer et votre espace privé Cloud.",
            "• Sync: once connected, updates are saved locally in Room and synced to your household and private Cloud space.",
            "• Sincronización: al conectarte, tus cambios se guardan en Room y se sincronizan con tu hogar y tu espacio privado en la nube."
          ),
          style = MaterialTheme.typography.bodySmall
        )
        OutlinedButton(
          onClick = onOpenBackupRestore,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .desktopPointerHover()
            .testTag("open_backup_restore_from_sync_button")
        ) {
          Icon(
            imageVector = Icons.Default.Backup,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(L("Créer / charger une sauvegarde", "Create / load a backup", "Crear / cargar una copia"))
        }
      }
    },
    confirmButton = {
      Button(onClick = onDismiss) {
        Text(L("Compris", "Got it", "Entendido"))
      }
    }
  )
}
