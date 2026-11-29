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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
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
import com.example.data.remote.FamilyHouseholdDoc
import com.example.data.remote.FamilyProgramTailor
import com.example.data.remote.FamilyType
import com.example.data.remote.ServiceProfile
import com.example.data.remote.ServiceProfileCategory
import com.example.data.remote.UserProfileDoc
import com.example.ui.adaptive.LocalAdaptiveWindowInfo
import com.example.ui.adaptive.desktopPointerHover
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.warmScreenBackgroundBrush
import com.example.utils.NotesExportAndShareHelper

@Composable
fun SignInScreen(
    isSigningIn: Boolean,
    errorMessage: String?,
    onGoogleSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDarkTheme = LocalIsDarkTheme.current
    val adaptiveInfo = LocalAdaptiveWindowInfo.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(warmScreenBackgroundBrush())
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .align(Alignment.TopEnd)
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
                    contentDescription = if (isDarkTheme) "Activer le mode clair" else "Activer le mode sombre",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isDarkTheme) "Mode clair" else "Mode sombre",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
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
                                contentDescription = "Culte et Étude",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Culte et Étude",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Programme de culte familial, étude individuelle, lecture biblique et rapport de service.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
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
                            Text("Connexion en cours…", fontWeight = FontWeight.Bold)
                        } else {
                            Text(
                                text = "Continuer avec Google",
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
                        title = "Culte familial adapté & partagé",
                        subtitle = "Composez votre foyer (célibataire, couple seul, enfants par âge). Seul le culte familial est partagé avec votre famille."
                    )
                    FeatureIntroCard(
                        icon = Icons.Default.Lock,
                        title = "Étude personnelle & Service 100 % privés",
                        subtitle = "Vos notes individuelles et vos heures (Prédication, CLH, LDC, Formation, Autres) restent strictement personnelles."
                    )
                    FeatureIntroCard(
                        icon = Icons.Default.VerifiedUser,
                        title = "Partage de thèmes modéré",
                        subtitle = "Proposez vos meilleurs thèmes à la communauté : chaque ajout est validé par l'administrateur."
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
                            contentDescription = "Culte et Étude",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Culte et Étude",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Programme de culte familial, étude individuelle, lecture biblique et rapport de service",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                FeatureIntroCard(
                    icon = Icons.Default.FamilyRestroom,
                    title = "Culte familial adapté & partagé",
                    subtitle = "Composez votre foyer (célibataire, couple seul, enfants par âge). Seul le culte familial est partagé avec votre famille."
                )

                Spacer(modifier = Modifier.height(10.dp))

                FeatureIntroCard(
                    icon = Icons.Default.Lock,
                    title = "Étude personnelle & Service 100 % privés",
                    subtitle = "Vos notes individuelles et vos heures (Prédication, CLH, LDC, Formation, Autres) restent strictement personnelles."
                )

                Spacer(modifier = Modifier.height(10.dp))

                FeatureIntroCard(
                    icon = Icons.Default.VerifiedUser,
                    title = "Partage de thèmes modéré",
                    subtitle = "Proposez vos meilleurs thèmes à la communauté : chaque ajout est validé par l'administrateur."
                )

                Spacer(modifier = Modifier.height(24.dp))

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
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
                        Text("Connexion en cours…", fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = "Continuer avec Google",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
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
            label = { Text("Votre prénom / nom affiché") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_name_input")
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "1. Situation familiale",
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
                            text = type.labelFr,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = type.subtitleFr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Sélectionné",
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
            text = "2. Votre profil de service (onglet Service)",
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
                    label = { Text(profile.labelFr, fontSize = 12.sp) },
                    modifier = Modifier.desktopPointerHover()
                )
            }
        }
        Text(
            text = if (selectedServiceProfile.hasAnnualGoal) {
                "Objectif mensuel : ${selectedServiceProfile.monthlyGoalHours}h • Objectif annuel : ${selectedServiceProfile.annualGoalHours}h (${selectedServiceProfile.monthlyGoalHours}h × 12)"
            } else if (selectedServiceProfile.monthlyGoalHours > 0) {
                "Objectif mensuel : ${selectedServiceProfile.monthlyGoalHours}h • Aucun objectif annuel pour ce profil"
            } else {
                "Aucun objectif fixe requis (suivi libre de vos heures)"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "3. Foyer familial (Culte familial uniquement)",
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
                label = { Text("Créer un foyer", fontSize = 13.sp) },
                modifier = Modifier
                    .weight(1f)
                    .desktopPointerHover()
            )
            FilterChip(
                selected = joinExistingMode,
                onClick = { joinExistingMode = true },
                label = { Text("Rejoindre un foyer", fontSize = 13.sp) },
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
                label = { Text("Nom du foyer (ex: Foyer Lukolongo)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            OutlinedTextField(
                value = joinCode,
                onValueChange = { joinCode = it.uppercase() },
                label = { Text("Code foyer partagé par votre conjoint(e) (FAM_...)") },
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
                    text = "Seul le Culte familial est visible par les membres de votre foyer. Votre Étude individuelle et vos heures de Service restent strictement privées.",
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

        Button(
            enabled = !isSaving && (!joinExistingMode || joinCode.isNotBlank()),
            onClick = {
                onSave(
                    displayName.ifBlank { "Frère / Sœur" },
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
                Text("Configuration en cours…")
            } else {
                Text(
                    text = "Accéder à mon programme",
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
                        text = "Composer votre foyer",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Le Culte familial reste varié tout en s'enrichissant selon votre foyer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.desktopPointerHover()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Changer de compte",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                    text = "Nombre d'enfants",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onChangeCount(childrenCount - 1) },
                        enabled = childrenCount > 1,
                        modifier = Modifier.testTag("children_count_decrease")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Diminuer le nombre d'enfants")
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
                        Icon(Icons.Default.Add, contentDescription = "Augmenter le nombre d'enfants")
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            childrenAges.forEachIndexed { index, age ->
                val bracketLabel = when {
                    age < 6 -> "Tout-petit"
                    age <= 11 -> "Enfant"
                    else -> "Ado"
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
                            text = "Enfant ${index + 1}",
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
                            Icon(Icons.Default.Remove, contentDescription = "Âge -1")
                        }
                        Text(
                            text = "$age ans",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(54.dp),
                            textAlign = TextAlign.Center
                        )
                        IconButton(
                            onClick = { onChangeAge(index, age + 1) },
                            enabled = age < 25
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Âge +1")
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
    var familyName by remember(familyHousehold?.familyName) {
        mutableStateOf(familyHousehold?.familyName ?: "Mon foyer")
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
                Text("Foyer & Compte", fontWeight = FontWeight.Bold)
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
                                        text = "Code foyer : ${userProfile.familyId}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val membersCount = familyHousehold?.members?.size ?: 1
                                    Text(
                                        text = "$membersCount membre(s) connecté(s) au Culte familial",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        NotesExportAndShareHelper.copyToClipboard(
                                            context,
                                            "Code foyer",
                                            userProfile.familyId
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copier le code")
                                }
                                IconButton(
                                    onClick = {
                                        NotesExportAndShareHelper.shareTextMessage(
                                            context,
                                            "Rejoins notre Culte familial sur l'application Culte et Étude avec le code : ${userProfile.familyId}",
                                            null
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Inviter mon conjoint")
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
                        Text("Administration : valider les thèmes communautaires")
                    }
                }

                OutlinedTextField(
                    value = familyName,
                    onValueChange = { familyName = it },
                    label = { Text("Nom du foyer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Adapter la composition familiale",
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
                            Text(type.labelFr, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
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
                    Text("Se déconnecter")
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
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Fermer")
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
    backupRestoreContent: (@Composable () -> Unit)? = null
) {
    BackHandler(onBack = onNavigateBack)

    val context = LocalContext.current
    val adaptiveInfo = LocalAdaptiveWindowInfo.current
    val savedServiceProfile = remember(userProfile.serviceProfile) {
        ServiceProfile.fromCode(userProfile.serviceProfile)
    }
    var selectedServiceProfile by remember(userProfile.serviceProfile) {
        mutableStateOf(ServiceProfile.fromCode(userProfile.serviceProfile))
    }
    var familyName by remember(familyHousehold?.familyName) {
        mutableStateOf(familyHousehold?.familyName ?: "Mon foyer")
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

    val activeAges = if (selectedType.supportsChildren) ages.toList() else emptyList()
    val detectedBrackets = remember(selectedType, activeAges.toList()) {
        FamilyProgramTailor.describeAgeBrackets(selectedType.code, activeAges)
    }
    val liveSuggestedThemes = remember(selectedType, activeAges.toList()) {
        FamilyProgramTailor.getTailoredSuggestions(selectedType.code, activeAges)
    }

    val leftFormColumn: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = familyName,
                onValueChange = { familyName = it },
                label = { Text("Nom du foyer") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("family_config_name_input")
            )

            Text(
                text = "Composition du foyer",
                style = MaterialTheme.typography.titleSmall,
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
                                    text = type.labelFr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = type.subtitleFr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Sélectionné",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (selectedType.supportsChildren) {
                Text(
                    text = "Nombre d'enfants et âge de chacun",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                ChildrenAgesEditorCard(
                    childrenCount = ages.size,
                    childrenAges = ages,
                    onChangeCount = { syncCount(it) },
                    onChangeAge = { idx, newAge -> ages[idx] = newAge.coerceIn(0, 25) }
                )
            }
        }
    }

    val rightPreviewAndActionsColumn: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Aperçu des thèmes proposés (${liveSuggestedThemes.size} idées variées)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Mélange thèmes bibliques diversifiés et idées adaptées à ce foyer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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

                    liveSuggestedThemes.take(if (adaptiveInfo.showTwoPane) 6 else 4).forEach { idea ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = idea.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${idea.category} · ${idea.references}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Button(
                enabled = !isSaving,
                onClick = {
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
                    Text("Enregistrement…")
                } else {
                    Text(
                        text = "Enregistrer et adapter le programme",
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
                    Text("Administration : valider les thèmes communautaires")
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
                Text("Se déconnecter")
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
                            text = "Paramètres & Profils",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Profil de prédication, objectifs horaires, apparence et foyer",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .desktopPointerHover()
                            .testTag("family_profile_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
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
                modifier = Modifier.widthIn(max = if (adaptiveInfo.showTwoPane) 1080.dp else 600.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Formulaire : Profil de prédication & calcul automatique des objectifs mensuel et annuel
                ServiceProfileSettingsCard(
                    selectedProfile = selectedServiceProfile,
                    savedProfile = savedServiceProfile,
                    isSaving = isSaving,
                    onSelectProfile = { selectedServiceProfile = it },
                    onSaveProfile = { onSaveServiceProfile(selectedServiceProfile) }
                )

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
                            text = "Apparence de l'application",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Choisissez entre le thème clair (dégradé beige doux), le mode sombre ou le réglage du système.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple(AppThemeMode.LIGHT, "Clair · Beige", Icons.Default.LightMode),
                                Triple(AppThemeMode.DARK, "Sombre", Icons.Default.DarkMode),
                                Triple(AppThemeMode.SYSTEM, "Système", Icons.Default.BrightnessAuto)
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
                                        text = "Code foyer : ${userProfile.familyId}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val membersCount = familyHousehold?.members?.size ?: 1
                                    Text(
                                        text = "$membersCount membre(s) partagent le Culte familial",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        NotesExportAndShareHelper.copyToClipboard(
                                            context,
                                            "Code foyer",
                                            userProfile.familyId
                                        )
                                    },
                                    modifier = Modifier.desktopPointerHover()
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copier le code foyer")
                                }
                                IconButton(
                                    onClick = {
                                        NotesExportAndShareHelper.shareTextMessage(
                                            context,
                                            "Rejoins notre Culte familial sur l'application Culte et Étude avec le code : ${userProfile.familyId}",
                                            null
                                        )
                                    },
                                    modifier = Modifier.desktopPointerHover()
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Partager le code foyer")
                                }
                            }
                        }
                    }
                }

                if (adaptiveInfo.showTwoPane) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            leftFormColumn()
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            rightPreviewAndActionsColumn()
                        }
                    }
                } else {
                    leftFormColumn()
                    rightPreviewAndActionsColumn()
                }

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
                        text = "Profil de prédication",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Définissez votre statut pour calculer automatiquement vos objectifs mensuel et annuel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "1. Statut de prédication",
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
                                text = category.labelFr,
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
                text = selectedCategory.descriptionFr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = categoryProfiles.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "2. Engagement horaire mensuel (${selectedCategory.labelFr})",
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
                                        text = "${tier.monthlyGoalHours}h / mois",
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
                            text = "Objectifs calculés automatiquement",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = selectedProfile.indicativeWeeklyLabelFr,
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
                                        text = "Objectif mensuel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (selectedProfile.monthlyGoalHours > 0) {
                                        "${selectedProfile.monthlyGoalHours}h / mois"
                                    } else {
                                        "Suivi libre (0h)"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = selectedProfile.labelFr,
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
                                        text = "Objectif annuel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (selectedProfile.hasAnnualGoal) {
                                        "${selectedProfile.annualGoalHours}h / an"
                                    } else {
                                        "Non requis"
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
                                        "${selectedProfile.monthlyGoalHours}h × 12 mois"
                                    } else {
                                        "Profil sans quota annuel"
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
                        "Enregistrer le profil de prédication"
                    } else {
                        "Profil actif : ${savedProfile.labelFr}"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

