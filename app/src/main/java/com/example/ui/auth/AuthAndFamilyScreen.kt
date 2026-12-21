package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.BiblePlanConfig
import com.example.data.local.BiblePlanDuration
import com.example.data.local.BiblePlanOrder
import com.example.data.local.UserSituationPreferences
import com.example.data.remote.FamilyHouseholdDoc
import com.example.data.remote.FamilyProgramTailor
import com.example.data.remote.FamilyType
import com.example.data.remote.ServiceProfile
import com.example.data.remote.ServiceProfileCategory
import com.example.data.remote.UserProfileDoc
import com.example.i18n.L
import com.example.i18n.LanguageMenuButton
import com.example.i18n.LanguageSettingsCard
import com.example.i18n.LocalAppLanguage
import com.example.ui.adaptive.LocalAdaptiveWindowInfo
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.warmScreenBackgroundBrush
import com.example.utils.NotesExportAndShareHelper
import java.util.Calendar

@Composable
fun SignInScreen(
    isSigningIn: Boolean,
    errorMessage: String?,
    onGoogleSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDismissError: () -> Unit = {}
) {
    val context = LocalContext.current
    val isDarkTheme = LocalIsDarkTheme.current
    val adaptiveInfo = LocalAdaptiveWindowInfo.current
    val appTitle = L("Culte et Étude", "Worship & Study", "Adoración y Estudio")
    val appSubtitle = L(
        "Programme de culte familial, étude individuelle, lecture biblique et rapport de service.",
        "Family worship schedule, personal study, Bible reading plan, and ministry report.",
        "Programa de adoración en familia, estudio personal, lectura bíblica e informe de servicio."
    )
    val feature1Title = L(
        "Culte familial adapté & partagé",
        "Tailored & shared Family Worship",
        "Adoración en familia adaptada y compartida"
    )
    val feature1Subtitle = L(
        "Composez votre foyer (célibataire, couple seul, enfants par âge). Seul le culte familial est partagé avec votre famille.",
        "Set up your household (single, couple, children by age). Only Family Worship is shared with your family.",
        "Configura tu hogar (soltero, pareja, hijos por edad). Solo la Adoración en familia se comparte con tu familia."
    )
    val feature2Title = L(
        "Étude personnelle & Service 100 % privés",
        "100% private Personal Study & Ministry",
        "Estudio personal y Servicio 100 % privados"
    )
    val feature2Subtitle = L(
        "Vos notes individuelles et vos heures (Prédication, CLH, LDC, Formation, Autres) restent strictement personnelles.",
        "Your personal notes and service hours (Ministry, HLC, LDC, Training, Other) remain strictly private.",
        "Tus notas personales y tus horas (Predicación, CEH, LDC, Capacitación, Otros) siguen siendo estrictamente privadas."
    )
    val feature3Title = L(
        "Partage de thèmes modéré",
        "Moderated topic sharing",
        "Temas compartidos con moderación"
    )
    val feature3Subtitle = L(
        "Proposez vos meilleurs thèmes à la communauté : chaque ajout est validé par l'administrateur.",
        "Share your best study topics with the community: each submission is reviewed by an administrator.",
        "Propón tus mejores temas a la comunidad: cada aporte es aprobado por el administrador."
    )
    val signingInLabel = L("Connexion en cours…", "Signing in…", "Iniciando sesión…")
    val googleSignInLabel = L("Continuer avec Google", "Continue with Google", "Continuar con Google")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(warmScreenBackgroundBrush())
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            LanguageMenuButton(compact = true)
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .desktopPointerHover()
                    .clickable { ThemePreferences.toggleLightDark(context, isDarkTheme) }
                    .testTag("signin_theme_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = if (isDarkTheme) {
                            L("Activer le mode clair", "Enable light mode", "Activar modo claro")
                        } else {
                            L("Activer le mode sombre", "Enable dark mode", "Activar modo oscuro")
                        },
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isDarkTheme) {
                            L("Mode clair", "Light mode", "Modo claro")
                        } else {
                            L("Mode sombre", "Dark mode", "Modo oscuro")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
        if (adaptiveInfo.showTwoPane) {
            Row(
                modifier = Modifier
                    .widthIn(max = 960.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(0.95f),
                    horizontalAlignment = Alignment.Start
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(80.dp),
                        shadowElevation = 6.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = appTitle,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = appTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = appSubtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    if (!errorMessage.isNullOrBlank()) {
                        SignInErrorBanner(
                            message = errorMessage,
                            onDismiss = onDismissError
                        )
                    }

                    Button(
                        onClick = onGoogleSignInClick,
                        enabled = !isSigningIn,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .desktopPointerHover()
                            .testTag("google_sign_in_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(signingInLabel, fontWeight = FontWeight.Bold)
                        } else {
                            Text(
                                text = googleSignInLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1.05f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeatureIntroCard(
                        icon = Icons.Default.FamilyRestroom,
                        title = feature1Title,
                        subtitle = feature1Subtitle
                    )
                    FeatureIntroCard(
                        icon = Icons.Default.Lock,
                        title = feature2Title,
                        subtitle = feature2Subtitle
                    )
                    FeatureIntroCard(
                        icon = Icons.Default.VerifiedUser,
                        title = feature3Title,
                        subtitle = feature3Subtitle
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(76.dp),
                    shadowElevation = 6.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = appTitle,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = appTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = appSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                FeatureIntroCard(
                    icon = Icons.Default.FamilyRestroom,
                    title = feature1Title,
                    subtitle = feature1Subtitle
                )

                Spacer(modifier = Modifier.height(10.dp))

                FeatureIntroCard(
                    icon = Icons.Default.Lock,
                    title = feature2Title,
                    subtitle = feature2Subtitle
                )

                Spacer(modifier = Modifier.height(10.dp))

                FeatureIntroCard(
                    icon = Icons.Default.VerifiedUser,
                    title = feature3Title,
                    subtitle = feature3Subtitle
                )

                Spacer(modifier = Modifier.height(24.dp))

                if (!errorMessage.isNullOrBlank()) {
                    SignInErrorBanner(
                        message = errorMessage,
                        onDismiss = onDismissError
                    )
                }

                Button(
                    onClick = onGoogleSignInClick,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .desktopPointerHover()
                        .testTag("google_sign_in_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(signingInLabel, fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = googleSignInLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun SignInErrorBanner(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .testTag("signin_error_banner")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = L("Fermer le message", "Dismiss message", "Cerrar mensaje"),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FeatureIntroCard(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyOnboardingScreen(
    initialDisplayName: String,
    email: String,
    isSaving: Boolean,
    errorMessage: String?,
    onSave: (
        displayName: String,
        email: String,
        familyType: FamilyType,
        childrenAges: List<Int>,
        serviceProfile: ServiceProfile,
        joinFamilyCode: String?,
        familyName: String
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalAppLanguage.current
    val adaptiveInfo = LocalAdaptiveWindowInfo.current
    var displayName by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var selectedFamilyType by remember { mutableStateOf(FamilyType.COUPLE) }
    var childrenCount by remember { mutableIntStateOf(1) }
    val childrenAges = remember { mutableStateListOf(8) }
    var selectedServiceProfile by remember { mutableStateOf(ServiceProfile.PUBLISHER) }
    var joinExistingMode by remember { mutableStateOf(false) }
    var familyName by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }

    fun syncChildrenCount(newCount: Int) {
        val clamped = newCount.coerceIn(1, 10)
        childrenCount = clamped
        while (childrenAges.size < clamped) {
            childrenAges.add(7)
        }
        while (childrenAges.size > clamped) {
            childrenAges.removeAt(childrenAges.lastIndex)
        }
    }

    val familySectionContent: @Composable () -> Unit = {
        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text(L("Votre prénom / nom affiché", "Your first / display name", "Tu nombre / nombre visible")) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_name_input")
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = L("1. Situation familiale", "1. Family situation", "1. Situación familiar"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        FamilyType.entries.forEach { type ->
            val isSelected = selectedFamilyType == type
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .desktopPointerHover()
                    .clickable { selectedFamilyType = type }
                    .testTag("family_type_${type.code}"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = type.localizedLabel(appLanguage),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = type.localizedSubtitle(appLanguage),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = L("Sélectionné", "Selected", "Seleccionado"),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (selectedFamilyType.supportsChildren) {
            Spacer(modifier = Modifier.height(12.dp))
            ChildrenAgesEditorCard(
                childrenCount = childrenCount,
                childrenAges = childrenAges,
                onChangeCount = { syncChildrenCount(it) },
                onChangeAge = { index, age -> childrenAges[index] = age.coerceIn(0, 25) }
            )
        }
    }

    val serviceAndHouseholdContent: @Composable () -> Unit = {
        Text(
            text = L(
                "2. Votre profil de service (onglet Service)",
                "2. Your ministry profile (Ministry tab)",
                "2. Tu perfil de servicio (pestaña Servicio)"
            ),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ServiceProfile.entries.forEach { profile ->
                FilterChip(
                    selected = selectedServiceProfile == profile,
                    onClick = { selectedServiceProfile = profile },
                    label = { Text(profile.localizedLabel(appLanguage), fontSize = 12.sp) },
                    modifier = Modifier.desktopPointerHover()
                )
            }
        }
        Text(
            text = if (selectedServiceProfile.hasAnnualGoal) {
                L(
                    "Objectif mensuel : ${selectedServiceProfile.monthlyGoalHours}h • Objectif annuel : ${selectedServiceProfile.annualGoalHours}h (${selectedServiceProfile.monthlyGoalHours}h × 12)",
                    "Monthly goal: ${selectedServiceProfile.monthlyGoalHours}h • Annual goal: ${selectedServiceProfile.annualGoalHours}h (${selectedServiceProfile.monthlyGoalHours}h × 12)",
                    "Meta mensual: ${selectedServiceProfile.monthlyGoalHours}h • Meta anual: ${selectedServiceProfile.annualGoalHours}h (${selectedServiceProfile.monthlyGoalHours}h × 12)"
                )
            } else if (selectedServiceProfile.monthlyGoalHours > 0) {
                L(
                    "Objectif mensuel : ${selectedServiceProfile.monthlyGoalHours}h • Aucun objectif annuel pour ce profil",
                    "Monthly goal: ${selectedServiceProfile.monthlyGoalHours}h • No annual goal for this profile",
                    "Meta mensual: ${selectedServiceProfile.monthlyGoalHours}h • Sin meta anual para este perfil"
                )
            } else {
                L(
                    "Aucun objectif fixe requis (suivi libre de vos heures)",
                    "No fixed goal required (flexible hour tracking)",
                    "Sin meta fija requerida (seguimiento libre de tus horas)"
                )
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = L(
                "3. Foyer familial (Culte familial uniquement)",
                "3. Family household (Family Worship only)",
                "3. Hogar familiar (solo Adoración en familia)"
            ),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !joinExistingMode,
                onClick = { joinExistingMode = false },
                label = { Text(L("Créer un foyer", "Create household", "Crear hogar"), fontSize = 13.sp) },
                modifier = Modifier
                    .weight(1f)
                    .desktopPointerHover()
            )
            FilterChip(
                selected = joinExistingMode,
                onClick = { joinExistingMode = true },
                label = { Text(L("Rejoindre un foyer", "Join household", "Unirse a un hogar"), fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier
                    .weight(1f)
                    .desktopPointerHover()
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (!joinExistingMode) {
            OutlinedTextField(
                value = familyName,
                onValueChange = { familyName = it },
                label = { Text(L("Nom du foyer (ex: Foyer Lukolongo)", "Household name (e.g. Smith Family)", "Nombre del hogar (ej. Familia García)")) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            OutlinedTextField(
                value = joinCode,
                onValueChange = { joinCode = it.uppercase() },
                label = { Text(L("Code foyer partagé par votre conjoint(e) (FAM_...)", "Household code shared by your spouse (FAM_...)", "Código de hogar compartido por tu cónyuge (FAM_...)")) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("join_family_code_input")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = L(
                        "Seul le Culte familial est visible par les membres de votre foyer. Votre Étude individuelle et vos heures de Service restent strictement privées.",
                        "Only Family Worship is visible to household members. Your Personal Study and Ministry hours remain strictly private.",
                        "Solo la Adoración en familia es visible para los miembros de tu hogar. Tu Estudio personal y tus horas de Servicio siguen siendo estrictamente privados."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        val fallbackName = L("Frère / Sœur", "Brother / Sister", "Hermano / Hermana")
        Button(
            enabled = !isSaving && (!joinExistingMode || joinCode.isNotBlank()),
            onClick = {
                onSave(
                    displayName.ifBlank { fallbackName },
                    email,
                    selectedFamilyType,
                    if (selectedFamilyType.supportsChildren) childrenAges.toList() else emptyList(),
                    selectedServiceProfile,
                    if (joinExistingMode) joinCode.trim() else null,
                    familyName
                )
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .desktopPointerHover()
                .testTag("complete_onboarding_button")
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(L("Configuration en cours…", "Setting up…", "Configurando…"))
            } else {
                Text(
                    text = L("Accéder à mon programme", "Open my program", "Acceder a mi programa"),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(warmScreenBackgroundBrush())
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = if (adaptiveInfo.showTwoPane) 1080.dp else 580.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L("Composer votre foyer", "Set up your household", "Configura tu hogar"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = L(
                            "Le Culte familial reste varié tout en s'enrichissant selon votre foyer.",
                            "Family Worship stays varied while adapting to your household.",
                            "La Adoración en familia sigue variada y se enriquece según tu hogar."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LanguageMenuButton(compact = true)
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.desktopPointerHover()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = L("Changer de compte", "Switch account", "Cambiar de cuenta"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (adaptiveInfo.showTwoPane) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        familySectionContent()
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        serviceAndHouseholdContent()
                    }
                }
            } else {
                familySectionContent()
                Spacer(modifier = Modifier.height(18.dp))
                serviceAndHouseholdContent()
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ChildrenAgesEditorCard(
    childrenCount: Int,
    childrenAges: List<Int>,
    onChangeCount: (Int) -> Unit,
    onChangeAge: (index: Int, newAge: Int) -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = L("Nombre d'enfants", "Number of children", "Número de hijos"),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onChangeCount(childrenCount - 1) },
                        enabled = childrenCount > 1,
                        modifier = Modifier.testTag("children_count_decrease")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = L("Diminuer le nombre d'enfants", "Decrease number of children", "Reducir número de hijos"))
                    }
                    Text(
                        text = "$childrenCount",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("children_count_value")
                    )
                    IconButton(
                        onClick = { onChangeCount(childrenCount + 1) },
                        enabled = childrenCount < 10,
                        modifier = Modifier.testTag("children_count_increase")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = L("Augmenter le nombre d'enfants", "Increase number of children", "Aumentar número de hijos"))
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            childrenAges.forEachIndexed { index, age ->
                val bracketLabel = when {
                    age < 6 -> L("Tout-petit", "Toddler", "Pequeño/a")
                    age <= 11 -> L("Enfant", "Child", "Niño/a")
                    else -> L("Ado", "Teen", "Joven")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = L("Enfant ${index + 1}", "Child ${index + 1}", "Hijo/a ${index + 1}"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = bracketLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onChangeAge(index, age - 1) },
                            enabled = age > 0
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = L("Âge -1", "Age -1", "Edad -1"))
                        }
                        Text(
                            text = L("$age ans", "$age yrs", "$age años"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(54.dp),
                            textAlign = TextAlign.Center
                        )
                        IconButton(
                            onClick = { onChangeAge(index, age + 1) },
                            enabled = age < 25
                        ) {
                            Icon(Icons.Default.Add, contentDescription = L("Âge +1", "Age +1", "Edad +1"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FamilySettingsDialog(
    userProfile: UserProfileDoc,
    familyHousehold: FamilyHouseholdDoc?,
    isAdmin: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onUpdateComposition: (familyName: String, familyType: FamilyType, childrenAges: List<Int>) -> Unit,
    onOpenAdminModeration: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    val defaultHouseholdName = L("Mon foyer", "My household", "Mi hogar")
    var familyName by remember(familyHousehold?.familyName) {
        mutableStateOf(familyHousehold?.familyName ?: defaultHouseholdName)
    }
    var selectedType by remember(userProfile.familyType) {
        mutableStateOf(FamilyType.fromCode(userProfile.familyType))
    }
    val ages = remember(userProfile.childrenAges) {
        mutableStateListOf<Int>().apply {
            if (userProfile.childrenAges.isNotEmpty()) {
                addAll(userProfile.childrenAges)
            } else {
                add(8)
            }
        }
    }

    fun syncCount(newCount: Int) {
        val clamped = newCount.coerceIn(1, 10)
        while (ages.size < clamped) ages.add(7)
        while (ages.size > clamped) ages.removeAt(ages.lastIndex)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FamilyRestroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(L("Foyer & Compte", "Household & Account", "Hogar y Cuenta"), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = userProfile.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = userProfile.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (userProfile.familyId.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = L(
                                            "Code foyer : ${userProfile.familyId}",
                                            "Household code: ${userProfile.familyId}",
                                            "Código de hogar: ${userProfile.familyId}"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val membersCount = familyHousehold?.members?.size ?: 1
                                    Text(
                                        text = L(
                                            "$membersCount membre(s) connecté(s) au Culte familial",
                                            "$membersCount member(s) connected to Family Worship",
                                            "$membersCount miembro(s) conectado(s) a Adoración en familia"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val codeLabel = L("Code foyer", "Household code", "Código de hogar")
                                IconButton(
                                    onClick = {
                                        NotesExportAndShareHelper.copyToClipboard(
                                            context,
                                            codeLabel,
                                            userProfile.familyId
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = L("Copier le code", "Copy code", "Copiar código"))
                                }
                                val inviteMsg = L(
                                    "Rejoins notre Culte familial sur l'application Culte et Étude avec le code : ${userProfile.familyId}",
                                    "Join our Family Worship on the Worship & Study app with code: ${userProfile.familyId}",
                                    "Únete a nuestra Adoración en familia en Adoración y Estudio con el código: ${userProfile.familyId}"
                                )
                                IconButton(
                                    onClick = {
                                        NotesExportAndShareHelper.shareTextMessage(
                                            context,
                                            inviteMsg,
                                            null
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = L("Inviter mon conjoint", "Invite spouse", "Invitar a mi cónyuge"))
                                }
                            }
                        }
                    }
                }

                if (isAdmin) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenAdminModeration()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(L("Administration : valider les thèmes communautaires", "Admin: review community topics", "Administración: validar temas comunitarios"))
                    }
                }

                OutlinedTextField(
                    value = familyName,
                    onValueChange = { familyName = it },
                    label = { Text(L("Nom du foyer", "Household name", "Nombre del hogar")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = L("Adapter la composition familiale", "Update family composition", "Adaptar la composición familiar"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                FamilyType.entries.forEach { type ->
                    val active = selectedType == type
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedType = type }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(type.localizedLabel(appLanguage), fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                            if (active) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (selectedType.supportsChildren) {
                    ChildrenAgesEditorCard(
                        childrenCount = ages.size,
                        childrenAges = ages,
                        onChangeCount = { syncCount(it) },
                        onChangeAge = { idx, newAge -> ages[idx] = newAge.coerceIn(0, 25) }
                    )
                }

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(L("Se déconnecter", "Sign out", "Cerrar sesión"))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    onUpdateComposition(
                        familyName,
                        selectedType,
                        if (selectedType.supportsChildren) ages.toList() else emptyList()
                    )
                    onDismiss()
                }
            ) {
                Text(L("Enregistrer", "Save", "Guardar"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L("Fermer", "Close", "Cerrar"))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FamilyProfileConfigScreen(
    userProfile: UserProfileDoc,
    familyHousehold: FamilyHouseholdDoc?,
    isAdmin: Boolean,
    isSaving: Boolean,
    onNavigateBack: () -> Unit,
    onSaveComposition: (familyName: String, familyType: FamilyType, childrenAges: List<Int>) -> Unit,
    onOpenAdminModeration: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onSaveServiceProfile: (ServiceProfile) -> Unit = {},
    biblePlanConfig: BiblePlanConfig = BiblePlanConfig(),
    onSaveBiblePlanConfig: (BiblePlanDuration, BiblePlanOrder, startToday: Boolean) -> Unit = { _, _, _ -> },
    onOpenReminders: () -> Unit = {},
    backupRestoreContent: (@Composable () -> Unit)? = null
) {
    BackHandler(onBack = onNavigateBack)

    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    val adaptiveInfo = LocalAdaptiveWindowInfo.current
    val defaultHouseholdName = L("Mon foyer", "My household", "Mi hogar")

    // Situation 1 : Culte familial
    var familyName by remember(familyHousehold?.familyName, appLanguage) {
        mutableStateOf(familyHousehold?.familyName ?: defaultHouseholdName)
    }
    var selectedType by remember(userProfile.familyType) {
        mutableStateOf(FamilyType.fromCode(userProfile.familyType))
    }
    val ages = remember(userProfile.childrenAges) {
        mutableStateListOf<Int>().apply {
            if (userProfile.childrenAges.isNotEmpty()) {
                addAll(userProfile.childrenAges)
            } else {
                add(8)
            }
        }
    }

    val initialSituationConfig = remember(context) {
        UserSituationPreferences.ensureLaunchAnchorInitialized(context)
    }
    var familyWorshipDay by remember(initialSituationConfig.familyWorshipDayOfWeek) {
        mutableIntStateOf(initialSituationConfig.familyWorshipDayOfWeek)
    }
    var familyDurationMinutes by remember(initialSituationConfig.familySessionDurationMinutes) {
        mutableIntStateOf(initialSituationConfig.familySessionDurationMinutes)
    }
    var familyFocusTopics by remember(initialSituationConfig.familyFocusTopics) {
        mutableStateOf(initialSituationConfig.familyFocusTopics)
    }

    // Situation 2 : Étude individuelle
    var personalDurationMinutes by remember(initialSituationConfig.personalSessionDurationMinutes) {
        mutableIntStateOf(initialSituationConfig.personalSessionDurationMinutes)
    }
    var personalFocusTopics by remember(initialSituationConfig.personalFocusTopics) {
        mutableStateOf(initialSituationConfig.personalFocusTopics)
    }

    // Situation 3 : Lecture de la Bible
    var selectedBibleDuration by remember(biblePlanConfig.duration) {
        mutableStateOf(biblePlanConfig.duration)
    }
    var selectedBibleOrder by remember(biblePlanConfig.order) {
        mutableStateOf(biblePlanConfig.order)
    }
    var restartBibleToday by remember { mutableStateOf(false) }

    // Situation 4 : Service
    val savedServiceProfile = remember(userProfile.serviceProfile) {
        ServiceProfile.fromCode(userProfile.serviceProfile)
    }
    var selectedServiceProfile by remember(userProfile.serviceProfile) {
        mutableStateOf(ServiceProfile.fromCode(userProfile.serviceProfile))
    }

    fun syncCount(newCount: Int) {
        val clamped = newCount.coerceIn(1, 10)
        while (ages.size < clamped) ages.add(7)
        while (ages.size > clamped) ages.removeAt(ages.lastIndex)
    }

    val activeAges = if (selectedType.supportsChildren) ages.toList() else emptyList()
    val detectedBrackets = remember(selectedType, activeAges.toList(), appLanguage) {
        FamilyProgramTailor.describeAgeBrackets(selectedType.code, activeAges, appLanguage)
    }

    val weekDaysOrdered = remember {
        listOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY,
            Calendar.SATURDAY,
            Calendar.SUNDAY
        )
    }

    val familySituationCard: @Composable () -> Unit = {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_situation_family_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.FamilyRestroom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L("1. Culte familial", "1. Family Worship", "1. Adoración en familia"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = L(
                                "Composition du foyer, jour, durée et besoins pour guider l'IA",
                                "Household setup, day, duration, and focus topics for AI generation",
                                "Composición del hogar, día, duración y necesidades para la IA"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = familyName,
                    onValueChange = { familyName = it },
                    label = { Text(L("Nom du foyer", "Household name", "Nombre del hogar")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("family_config_name_input")
                )

                Text(
                    text = L("Composition du foyer", "Household composition", "Composición del hogar"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FamilyType.entries.forEach { type ->
                        val isSelected = selectedType == type
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .desktopPointerHover()
                                .clickable { selectedType = type }
                                .testTag("config_family_type_${type.code}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = type.localizedLabel(appLanguage),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = type.localizedSubtitle(appLanguage),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = L("Sélectionné", "Selected", "Seleccionado"),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedType.supportsChildren) {
                    Text(
                        text = L("Nombre d'enfants et âge de chacun", "Number and ages of children", "Número y edades de los hijos"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    ChildrenAgesEditorCard(
                        childrenCount = ages.size,
                        childrenAges = ages,
                        onChangeCount = { syncCount(it) },
                        onChangeAge = { idx, newAge -> ages[idx] = newAge.coerceIn(0, 25) }
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    detectedBrackets.forEach { bracket ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = bracket,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Text(
                    text = L("Jour habituel du culte familial", "Preferred Family Worship day", "Día habitual de adoración en familia"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekDaysOrdered.forEach { day ->
                        val active = familyWorshipDay == day
                        FilterChip(
                            selected = active,
                            onClick = { familyWorshipDay = day },
                            label = {
                                Text(
                                    text = UserSituationPreferences.localizedDayOfWeekLabel(day, appLanguage),
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("family_day_chip_$day")
                        )
                    }
                }

                Text(
                    text = L("Durée de la séance", "Session duration", "Duración de la sesión"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(60, 75, 90, 120).forEach { mins ->
                        val active = familyDurationMinutes == mins
                        FilterChip(
                            selected = active,
                            onClick = { familyDurationMinutes = mins },
                            label = {
                                Text(
                                    text = "$mins min",
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("family_duration_chip_$mins")
                        )
                    }
                }

                OutlinedTextField(
                    value = familyFocusTopics,
                    onValueChange = { familyFocusTopics = it },
                    label = {
                        Text(
                            L(
                                "Besoins / thèmes prioritaires du foyer (optionnel)",
                                "Household needs / priority themes (optional)",
                                "Necesidades / temas prioritarios del hogar (opcional)"
                            )
                        )
                    },
                    placeholder = {
                        Text(
                            L(
                                "Ex. préparer les réunions, encourager les enfants, paix dans le couple…",
                                "E.g. meeting preparation, encouraging kids, communication…",
                                "Ej. preparar reuniones, animar a los hijos, comunicación…"
                            ),
                            fontSize = 12.sp
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("family_focus_topics_input")
                )
            }
        }
    }

    val personalSituationCard: @Composable () -> Unit = {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_situation_personal_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L("2. Étude individuelle", "2. Personal Study", "2. Estudio personal"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = L(
                                "Objectif hebdomadaire, thèmes personnels et rappels",
                                "Weekly study duration, personal needs, and reminders",
                                "Duración semanal, temas personales y recordatorios"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = L("Durée cible par séance", "Target duration per session", "Duración objetivo por sesión"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(60, 75, 90, 120).forEach { mins ->
                        val active = personalDurationMinutes == mins
                        FilterChip(
                            selected = active,
                            onClick = { personalDurationMinutes = mins },
                            label = {
                                Text(
                                    text = "$mins min",
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("personal_duration_chip_$mins")
                        )
                    }
                }

                OutlinedTextField(
                    value = personalFocusTopics,
                    onValueChange = { personalFocusTopics = it },
                    label = {
                        Text(
                            L(
                                "Besoins / axes de progression personnelle (optionnel)",
                                "Personal spiritual needs / goals (optional)",
                                "Necesidades / metas personales (opcional)"
                            )
                        )
                    },
                    placeholder = {
                        Text(
                            L(
                                "Ex. prière, prophéties, prédication, qualités chrétiennes…",
                                "E.g. prayer, prophecies, ministry, Christian qualities…",
                                "Ej. oración, profecías, predicación, cualidades cristianas…"
                            ),
                            fontSize = 12.sp
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_focus_topics_input")
                )

                OutlinedButton(
                    onClick = onOpenReminders,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .desktopPointerHover()
                        .testTag("settings_open_reminders_button")
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        L(
                            "Configurer les rappels d'étude & de culte",
                            "Configure study & worship reminders",
                            "Configurar recordatorios de estudio"
                        )
                    )
                }
            }
        }
    }

    val bibleSituationCard: @Composable () -> Unit = {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_situation_bible_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L("3. Lecture de la Bible", "3. Bible Reading", "3. Lectura de la Biblia"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = L(
                                "Rythme, ordre des livres et ancrage sur la semaine actuelle",
                                "Pace, book order, and current-week schedule start",
                                "Ritmo, orden de los libros e inicio en la semana actual"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = L("Durée du programme biblique", "Bible plan duration", "Duración del plan bíblico"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BiblePlanDuration.entries.forEach { dur ->
                        val active = selectedBibleDuration == dur
                        FilterChip(
                            selected = active,
                            onClick = { selectedBibleDuration = dur },
                            label = {
                                Text(
                                    text = dur.localizedLabel(appLanguage),
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("settings_bible_duration_${dur.code}")
                        )
                    }
                }
                Text(
                    text = selectedBibleDuration.localizedPaceHint(appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = L("Ordre de lecture", "Reading order", "Orden de lectura"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BiblePlanOrder.entries.forEach { order ->
                        val active = selectedBibleOrder == order
                        FilterChip(
                            selected = active,
                            onClick = { selectedBibleOrder = order },
                            label = {
                                Text(
                                    text = order.localizedLabel(appLanguage),
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .desktopPointerHover()
                                .testTag("settings_bible_order_${order.code}")
                        )
                    }
                }
                Text(
                    text = selectedBibleOrder.localizedDescription(appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilterChip(
                    selected = restartBibleToday,
                    onClick = { restartBibleToday = !restartBibleToday },
                    label = {
                        Text(
                            text = L(
                                "Réaligner le début du plan sur aujourd'hui",
                                "Reset plan start date to today",
                                "Reiniciar el inicio del plan a hoy"
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .desktopPointerHover()
                        .testTag("settings_bible_start_today_chip")
                )
            }
        }
    }

    val saveAndAccountColumn: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                enabled = !isSaving,
                onClick = {
                    UserSituationPreferences.saveFamilyPreferences(
                        context = context,
                        worshipDayOfWeek = familyWorshipDay,
                        durationMinutes = familyDurationMinutes,
                        focusTopics = familyFocusTopics
                    )
                    UserSituationPreferences.savePersonalPreferences(
                        context = context,
                        durationMinutes = personalDurationMinutes,
                        focusTopics = personalFocusTopics
                    )
                    if (selectedBibleDuration != biblePlanConfig.duration ||
                        selectedBibleOrder != biblePlanConfig.order ||
                        restartBibleToday
                    ) {
                        onSaveBiblePlanConfig(selectedBibleDuration, selectedBibleOrder, restartBibleToday)
                    }
                    if (selectedServiceProfile != savedServiceProfile) {
                        onSaveServiceProfile(selectedServiceProfile)
                    }
                    onSaveComposition(
                        familyName,
                        selectedType,
                        activeAges
                    )
                    onNavigateBack()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .desktopPointerHover()
                    .testTag("save_family_profile_config_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(L("Enregistrement…", "Saving…", "Guardando…"))
                } else {
                    Text(
                        text = L(
                            "Enregistrer les profils (4 situations)",
                            "Save all profiles (4 situations)",
                            "Guardar perfiles (4 situaciones)"
                        ),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isAdmin) {
                OutlinedButton(
                    onClick = onOpenAdminModeration,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .desktopPointerHover()
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(L("Administration : valider les thèmes communautaires", "Admin: review community topics", "Administración: validar temas comunitarios"))
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .desktopPointerHover()
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(L("Se déconnecter", "Sign out", "Cerrar sesión"))
            }
        }
    }

    val currentThemeMode by ThemePreferences.themeModeFlow.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(warmScreenBackgroundBrush()),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = L("Paramètres · 4 Situations", "Settings · 4 Situations", "Ajustes · 4 Situaciones"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = L(
                                "Culte familial, Étude individuelle, Lecture biblique, Service et Préférences",
                                "Family Worship, Personal Study, Bible Reading, Ministry, and Preferences",
                                "Adoración, Estudio personal, Lectura bíblica, Servicio y Preferencias"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("family_profile_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = L("Retour", "Back", "Volver"))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = if (adaptiveInfo.showTwoPane) 1080.dp else 640.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (adaptiveInfo.showTwoPane) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            familySituationCard()
                            bibleSituationCard()
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            personalSituationCard()
                            ServiceProfileSettingsCard(
                                selectedProfile = selectedServiceProfile,
                                savedProfile = savedServiceProfile,
                                isSaving = isSaving,
                                onSelectProfile = { selectedServiceProfile = it },
                                onSaveProfile = { onSaveServiceProfile(selectedServiceProfile) }
                            )
                        }
                    }
                } else {
                    familySituationCard()
                    personalSituationCard()
                    bibleSituationCard()
                    ServiceProfileSettingsCard(
                        selectedProfile = selectedServiceProfile,
                        savedProfile = savedServiceProfile,
                        isSaving = isSaving,
                        onSelectProfile = { selectedServiceProfile = it },
                        onSaveProfile = { onSaveServiceProfile(selectedServiceProfile) }
                    )
                }

                // Langue : Français, English, Español
                LanguageSettingsCard()

                // Apparence : Mode clair (dégradé beige), sombre ou système
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = L("Apparence de l'application", "App appearance", "Apariencia de la aplicación"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = L(
                                "Choisissez entre le thème clair (dégradé beige doux), le mode sombre ou le réglage du système.",
                                "Choose between the light theme (warm cream), dark mode, or system setting.",
                                "Elige entre el tema claro (tono crema suave), el modo oscuro o el ajuste del sistema."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple(AppThemeMode.LIGHT, L("Clair · Beige", "Light · Warm", "Claro · Cálido"), Icons.Default.LightMode),
                                Triple(AppThemeMode.DARK, L("Sombre", "Dark", "Oscuro"), Icons.Default.DarkMode),
                                Triple(AppThemeMode.SYSTEM, L("Système", "System", "Sistema"), Icons.Default.BrightnessAuto)
                            ).forEach { (mode, label, icon) ->
                                FilterChip(
                                    selected = currentThemeMode == mode,
                                    onClick = { ThemePreferences.setThemeMode(context, mode) },
                                    label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier
                                        .desktopPointerHover()
                                        .testTag("theme_mode_chip_${mode.code}")
                                )
                            }
                        }
                    }
                }

                backupRestoreContent?.invoke()

                // Identité & code d'invitation du foyer
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = userProfile.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = userProfile.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (userProfile.familyId.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = L(
                                            "Code foyer : ${userProfile.familyId}",
                                            "Household code: ${userProfile.familyId}",
                                            "Código de hogar: ${userProfile.familyId}"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val membersCount = familyHousehold?.members?.size ?: 1
                                    Text(
                                        text = L(
                                            "$membersCount membre(s) partagent le Culte familial",
                                            "$membersCount member(s) share Family Worship",
                                            "$membersCount miembro(s) comparten Adoración en familia"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val codeLabel = L("Code foyer", "Household code", "Código de hogar")
                                IconButton(
                                    onClick = {
                                        NotesExportAndShareHelper.copyToClipboard(
                                            context,
                                            codeLabel,
                                            userProfile.familyId
                                        )
                                    },
                                    modifier = Modifier.desktopPointerHover()
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = L("Copier le code foyer", "Copy household code", "Copiar código de hogar"))
                                }
                                val inviteMsg = L(
                                    "Rejoins notre Culte familial sur l'application Culte et Étude avec le code : ${userProfile.familyId}",
                                    "Join our Family Worship on the Worship & Study app with code: ${userProfile.familyId}",
                                    "Únete a nuestra Adoración en familia en Adoración y Estudio con el código: ${userProfile.familyId}"
                                )
                                IconButton(
                                    onClick = {
                                        NotesExportAndShareHelper.shareTextMessage(
                                            context,
                                            inviteMsg,
                                            null
                                        )
                                    },
                                    modifier = Modifier.desktopPointerHover()
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = L("Partager le code foyer", "Share household code", "Compartir código de hogar"))
                                }
                            }
                        }
                    }
                }

                saveAndAccountColumn()

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceProfileSettingsCard(
    selectedProfile: ServiceProfile,
    savedProfile: ServiceProfile,
    isSaving: Boolean,
    onSelectProfile: (ServiceProfile) -> Unit,
    onSaveProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalAppLanguage.current
    val selectedCategory = selectedProfile.category
    val categoryProfiles = remember(selectedCategory) {
        ServiceProfile.profilesForCategory(selectedCategory)
    }
    val hasPendingChange = selectedProfile != savedProfile

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (hasPendingChange) 1.5.dp else 1.dp,
            color = if (hasPendingChange) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_service_profile_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L("Profil de prédication", "Ministry Profile", "Perfil de predicación"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = L(
                            "Définissez votre statut pour calculer automatiquement vos objectifs mensuel et annuel",
                            "Set your status to automatically calculate monthly and annual hour goals",
                            "Define tu estado para calcular automáticamente tus metas mensuales y anuales"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = L("1. Statut de prédication", "1. Ministry status", "1. Estado de predicación"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ServiceProfileCategory.entries.forEach { category ->
                    val isSelected = selectedCategory == category
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (selectedCategory != category) {
                                onSelectProfile(category.defaultProfile)
                            }
                        },
                        label = {
                            Text(
                                text = category.localizedLabel(appLanguage),
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .desktopPointerHover()
                            .testTag("service_category_${category.code}")
                    )
                }
            }

            Text(
                text = selectedCategory.localizedDescription(appLanguage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = categoryProfiles.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = L(
                            "2. Engagement horaire mensuel (${selectedCategory.localizedLabel(appLanguage)})",
                            "2. Monthly hour goal (${selectedCategory.localizedLabel(appLanguage)})",
                            "2. Compromiso horario mensual (${selectedCategory.localizedLabel(appLanguage)})"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        categoryProfiles.forEach { tier ->
                            val isSelectedTier = selectedProfile == tier
                            FilterChip(
                                selected = isSelectedTier,
                                onClick = { onSelectProfile(tier) },
                                label = {
                                    Text(
                                        text = L("${tier.monthlyGoalHours}h / mois", "${tier.monthlyGoalHours}h / mo", "${tier.monthlyGoalHours}h / mes"),
                                        fontWeight = if (isSelectedTier) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .desktopPointerHover()
                                    .testTag("service_tier_${tier.code}")
                            )
                        }
                    }
                }
            }

            // Aperçu automatique des objectifs horaires calculés
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = L("Objectifs calculés automatiquement", "Auto-calculated goals", "Metas calculadas automáticamente"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = selectedProfile.localizedIndicativeWeeklyLabel(appLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) {}
                                .testTag("settings_computed_monthly_goal")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AccessTime,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = L("Objectif mensuel", "Monthly goal", "Meta mensual"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (selectedProfile.monthlyGoalHours > 0) {
                                        L("${selectedProfile.monthlyGoalHours}h / mois", "${selectedProfile.monthlyGoalHours}h / mo", "${selectedProfile.monthlyGoalHours}h / mes")
                                    } else {
                                        L("Suivi libre (0h)", "Flexible (0h)", "Seguimiento libre (0h)")
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = selectedProfile.localizedLabel(appLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) {}
                                .testTag("settings_computed_annual_goal")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = L("Objectif annuel", "Annual goal", "Meta anual"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (selectedProfile.hasAnnualGoal) {
                                        L("${selectedProfile.annualGoalHours}h / an", "${selectedProfile.annualGoalHours}h / yr", "${selectedProfile.annualGoalHours}h / año")
                                    } else {
                                        L("Non requis", "Not required", "No requerido")
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selectedProfile.hasAnnualGoal) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    text = if (selectedProfile.hasAnnualGoal) {
                                        L("${selectedProfile.monthlyGoalHours}h × 12 mois", "${selectedProfile.monthlyGoalHours}h × 12 mos", "${selectedProfile.monthlyGoalHours}h × 12 meses")
                                    } else {
                                        L("Profil sans quota annuel", "No annual quota", "Sin cuota anual")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Button(
                enabled = !isSaving && hasPendingChange,
                onClick = onSaveProfile,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .desktopPointerHover()
                    .testTag("save_service_profile_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasPendingChange) {
                        L("Enregistrer le profil de prédication", "Save ministry profile", "Guardar perfil de predicación")
                    } else {
                        L(
                            "Profil actif : ${savedProfile.localizedLabel(appLanguage)}",
                            "Active profile: ${savedProfile.localizedLabel(appLanguage)}",
                            "Perfil activo: ${savedProfile.localizedLabel(appLanguage)}"
                        )
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

