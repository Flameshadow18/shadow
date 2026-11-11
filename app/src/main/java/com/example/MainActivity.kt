package com.example

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AppDatabase
import com.example.data.repository.BibleReadingRepository
import com.example.ui.agenda.AgendaAndStatsScreen
import com.example.ui.bible.BibleReadingScreen
import com.example.ui.bible.BibleReadingViewModel
import com.example.ui.bible.BibleReadingViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        MainAppContainer()
      }
    }
  }
}

@Composable
fun MainAppContainer() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val database = remember { AppDatabase.getDatabase(context, scope) }
  val repository = remember { BibleReadingRepository(database.bibleReadingDao()) }
  val bibleViewModel: BibleReadingViewModel = viewModel(
    factory = BibleReadingViewModelFactory(repository)
  )

  // 0 = Culte familial, 1 = Étude individuelle, 2 = Plan Biblique (Room), 3 = Agenda & Stats
  var selectedNavigationIndex by remember { mutableIntStateOf(0) }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    bottomBar = {
      NavigationBar(
        modifier = Modifier.testTag("native_bottom_navigation"),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
      ) {
        NavigationBarItem(
          selected = selectedNavigationIndex == 0,
          onClick = { selectedNavigationIndex = 0 },
          icon = {
            Icon(
              imageVector = if (selectedNavigationIndex == 0) Icons.Filled.FamilyRestroom else Icons.Outlined.FamilyRestroom,
              contentDescription = "Culte familial",
              modifier = Modifier.size(24.dp)
            )
          },
          label = { Text("Culte familial", fontSize = 11.sp, maxLines = 1) },
          modifier = Modifier.testTag("nav_item_culte_familial")
        )

        NavigationBarItem(
          selected = selectedNavigationIndex == 1,
          onClick = { selectedNavigationIndex = 1 },
          icon = {
            Icon(
              imageVector = if (selectedNavigationIndex == 1) Icons.Filled.Person else Icons.Outlined.Person,
              contentDescription = "Étude individuelle",
              modifier = Modifier.size(24.dp)
            )
          },
          label = { Text("Étude perso", fontSize = 11.sp, maxLines = 1) },
          modifier = Modifier.testTag("nav_item_etude_individuelle")
        )

        NavigationBarItem(
          selected = selectedNavigationIndex == 2,
          onClick = { selectedNavigationIndex = 2 },
          icon = {
            Icon(
              imageVector = if (selectedNavigationIndex == 2) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook,
              contentDescription = "Plan Biblique Room",
              modifier = Modifier.size(24.dp)
            )
          },
          label = { Text("Plan Biblique", fontSize = 11.sp, maxLines = 1) },
          modifier = Modifier.testTag("nav_item_bible_room")
        )

        NavigationBarItem(
          selected = selectedNavigationIndex == 3,
          onClick = { selectedNavigationIndex = 3 },
          icon = {
            Icon(
              imageVector = if (selectedNavigationIndex == 3) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth,
              contentDescription = "Agenda et Statistiques",
              modifier = Modifier.size(24.dp)
            )
          },
          label = { Text("Agenda & Stats", fontSize = 11.sp, maxLines = 1) },
          modifier = Modifier.testTag("nav_item_agenda_stats")
        )
      }
    }
  ) { innerPadding ->
    when (selectedNavigationIndex) {
      0 -> {
        // Onglet 1: Programme de culte familial
        AppWebView(
          profile = "family",
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        )
      }
      1 -> {
        // Onglet 2: Programme d'étude individuelle
        AppWebView(
          profile = "personal",
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        )
      }
      2 -> {
        // Onglet 3: Vue de liste native pour le plan de lecture biblique (Room) avec notes et réflexions
        BibleReadingScreen(
          viewModel = bibleViewModel,
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        )
      }
      3 -> {
        // Onglet 4: Agenda perpétuel (année après année) et Statistiques d'évolution
        AgendaAndStatsScreen(
          viewModel = bibleViewModel,
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        )
      }
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AppWebView(
  profile: String,
  modifier: Modifier = Modifier
) {
  var webViewInstance by remember { mutableStateOf<WebView?>(null) }
  var canGoBack by remember { mutableStateOf(false) }

  BackHandler(enabled = canGoBack) {
    webViewInstance?.goBack()
  }

  // Dès que le profil change (famille ou individuel), communiquer avec le WebView
  LaunchedEffect(profile, webViewInstance) {
    webViewInstance?.evaluateJavascript(
      """
      (function() {
        if (window.dispatchEvent) {
          window.dispatchEvent(new CustomEvent('switch-profile', { detail: { profile: '$profile' } }));
        }
        try {
          var targetTab = document.querySelector('[data-profile="$profile"]');
          if (targetTab) { targetTab.click(); }
        } catch(e) {}
      })();
      """.trimIndent(),
      null
    )
  }

  AndroidView(
    modifier = modifier,
    factory = { context ->
      WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.MATCH_PARENT
        )

        settings.apply {
          javaScriptEnabled = true
          domStorageEnabled = true
          databaseEnabled = true
          allowFileAccess = true
          allowContentAccess = true
          cacheMode = WebSettings.LOAD_DEFAULT
          useWideViewPort = true
          loadWithOverviewMode = true
          setSupportZoom(false)
          builtInZoomControls = false
          displayZoomControls = false
        }

        webChromeClient = WebChromeClient()

        webViewClient = object : WebViewClient() {
          override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
          ): Boolean {
            val url = request?.url?.toString() ?: return false
            if (url.startsWith("http://") || url.startsWith("https://")) {
              try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                context.startActivity(intent)
                return true
              } catch (e: Exception) {
                return false
              }
            }
            return false
          }

          override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            super.onPageStarted(view, url, favicon)
            canGoBack = view?.canGoBack() == true
          }

          override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            canGoBack = view?.canGoBack() == true
            // Basculer vers le profil demandé (famille ou personnel) dès la fin du chargement
            view?.evaluateJavascript(
              """
              (function() {
                if (window.dispatchEvent) {
                  window.dispatchEvent(new CustomEvent('switch-profile', { detail: { profile: '$profile' } }));
                }
                try {
                  var targetTab = document.querySelector('[data-profile="$profile"]');
                  if (targetTab) { targetTab.click(); }
                } catch(e) {}
              })();
              """.trimIndent(),
              null
            )
          }
        }

        loadUrl("file:///android_asset/public/index.html?profile=$profile")
        webViewInstance = this
      }
    },
    update = { webView ->
      webViewInstance = webView
    }
  )
}
