package com.example.ui.service

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.ServiceProfile
import com.example.i18n.AppLanguage
import com.example.i18n.L
import com.example.i18n.LanguagePreferences
import com.example.i18n.LocalAppLanguage
import com.example.i18n.txt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class ServiceMilestoneEvent(
    val id: String,
    val badgeLabel: String,
    val titleFr: String,
    val subtitleFr: String,
    val isFullGoalReached: Boolean,
    val isAnnualMilestone: Boolean = false
)

object ServiceMilestoneDetector {
    private val goalPercentMilestones = listOf(25, 50, 75, 100, 125)
    private val freePublisherHourMilestones = listOf(5, 10, 20, 30, 50)

    fun highestGoalMilestoneReached(percent: Int): Int {
        return goalPercentMilestones.lastOrNull { percent >= it } ?: 0
    }

    fun highestFreeHoursMilestoneReached(minutes: Int): Int {
        val hours = minutes / 60
        return freePublisherHourMilestones.lastOrNull { hours >= it } ?: 0
    }

    fun detectCrossedMilestone(
        profile: ServiceProfile,
        previousMonthlyMinutes: Int,
        newMonthlyMinutes: Int,
        previousMonthlyPercent: Int,
        newMonthlyPercent: Int,
        previousAnnualPercent: Int,
        newAnnualPercent: Int,
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): ServiceMilestoneEvent? {
        if (newMonthlyMinutes <= previousMonthlyMinutes && newMonthlyPercent <= previousMonthlyPercent && newAnnualPercent <= previousAnnualPercent) {
            return null
        }

        if (profile.monthlyGoalHours > 0) {
            val prevTier = highestGoalMilestoneReached(previousMonthlyPercent)
            val newTier = highestGoalMilestoneReached(newMonthlyPercent)
            if (newTier > prevTier) {
                return when (newTier) {
                    25 -> ServiceMilestoneEvent(
                        id = "monthly_25_$newMonthlyMinutes",
                        badgeLabel = txt("25 %", "25%", "25 %", lang),
                        titleFr = txt(
                            "Palier des 25 % franchi !",
                            "25% milestone reached!",
                            "¡Meta del 25 % alcanzada!",
                            lang
                        ),
                        subtitleFr = txt(
                            "Un quart de votre objectif mensuel (${profile.monthlyGoalHours}h) est déjà accompli.",
                            "A quarter of your monthly goal (${profile.monthlyGoalHours}h) is already complete.",
                            "Ya completaste una cuarta parte de tu meta mensual (${profile.monthlyGoalHours}h).",
                            lang
                        ),
                        isFullGoalReached = false
                    )
                    50 -> ServiceMilestoneEvent(
                        id = "monthly_50_$newMonthlyMinutes",
                        badgeLabel = txt("50 %", "50%", "50 %", lang),
                        titleFr = txt(
                            "Mi-parcours atteint !",
                            "Halfway there!",
                            "¡A mitad de camino!",
                            lang
                        ),
                        subtitleFr = txt(
                            "Vous êtes à la moitié de votre objectif mensuel de ${profile.monthlyGoalHours}h.",
                            "You are halfway to your ${profile.monthlyGoalHours}h monthly goal.",
                            "Estás a la mitad de tu meta mensual de ${profile.monthlyGoalHours}h.",
                            lang
                        ),
                        isFullGoalReached = false
                    )
                    75 -> ServiceMilestoneEvent(
                        id = "monthly_75_$newMonthlyMinutes",
                        badgeLabel = txt("75 %", "75%", "75 %", lang),
                        titleFr = txt(
                            "Dernière ligne droite (75 %) !",
                            "Final stretch (75%)!",
                            "¡Recta final (75 %)!",
                            lang
                        ),
                        subtitleFr = txt(
                            "Plus que quelques heures pour compléter votre mois de ${profile.monthlyGoalHours}h.",
                            "Only a few hours left to complete your ${profile.monthlyGoalHours}h month.",
                            "Solo faltan unas horas para completar tu mes de ${profile.monthlyGoalHours}h.",
                            lang
                        ),
                        isFullGoalReached = false
                    )
                    100 -> ServiceMilestoneEvent(
                        id = "monthly_100_$newMonthlyMinutes",
                        badgeLabel = txt("100 %", "100%", "100 %", lang),
                        titleFr = txt(
                            "Objectif mensuel atteint !",
                            "Monthly goal reached!",
                            "¡Meta mensual alcanzada!",
                            lang
                        ),
                        subtitleFr = txt(
                            "Bravo ! Vos ${profile.monthlyGoalHours}h pour ce mois sont accomplies.",
                            "Well done! Your ${profile.monthlyGoalHours}h for this month are complete.",
                            "¡Bien hecho! Tus ${profile.monthlyGoalHours}h de este mes están completas.",
                            lang
                        ),
                        isFullGoalReached = true
                    )
                    else -> ServiceMilestoneEvent(
                        id = "monthly_125_$newMonthlyMinutes",
                        badgeLabel = "${newMonthlyPercent}%",
                        titleFr = txt(
                            "Objectif dépassé avec zèle !",
                            "Goal exceeded with zeal!",
                            "¡Meta superada con celo!",
                            lang
                        ),
                        subtitleFr = txt(
                            "Vous totalisez ${ServiceReportViewModel.formatMinutes(newMonthlyMinutes, lang)} sur ${profile.monthlyGoalHours}h.",
                            "You have reached ${ServiceReportViewModel.formatMinutes(newMonthlyMinutes, lang)} out of ${profile.monthlyGoalHours}h.",
                            "Llevas ${ServiceReportViewModel.formatMinutes(newMonthlyMinutes, lang)} de ${profile.monthlyGoalHours}h.",
                            lang
                        ),
                        isFullGoalReached = true
                    )
                }
            }
        } else {
            val prevHourTier = highestFreeHoursMilestoneReached(previousMonthlyMinutes)
            val newHourTier = highestFreeHoursMilestoneReached(newMonthlyMinutes)
            if (newHourTier > prevHourTier) {
                return ServiceMilestoneEvent(
                    id = "free_${newHourTier}h_$newMonthlyMinutes",
                    badgeLabel = "${newHourTier}h",
                    titleFr = txt(
                        "Cap des ${newHourTier} heures franchi !",
                        "${newHourTier}-hour milestone reached!",
                        "¡Meta de ${newHourTier} horas alcanzada!",
                        lang
                    ),
                    subtitleFr = txt(
                        "Total du mois : ${ServiceReportViewModel.formatMinutes(newMonthlyMinutes, lang)} de ministère.",
                        "Monthly total: ${ServiceReportViewModel.formatMinutes(newMonthlyMinutes, lang)} in the ministry.",
                        "Total del mes: ${ServiceReportViewModel.formatMinutes(newMonthlyMinutes, lang)} de ministerio.",
                        lang
                    ),
                    isFullGoalReached = false
                )
            }
        }

        if (profile.hasAnnualGoal) {
            val prevAnnualTier = highestGoalMilestoneReached(previousAnnualPercent)
            val newAnnualTier = highestGoalMilestoneReached(newAnnualPercent)
            if (newAnnualTier > prevAnnualTier) {
                val annualTitle = when (newAnnualTier) {
                    100 -> txt(
                        "Objectif annuel de ${profile.annualGoalHours}h atteint !",
                        "Annual goal of ${profile.annualGoalHours}h reached!",
                        "¡Meta anual de ${profile.annualGoalHours}h alcanzada!",
                        lang
                    )
                    else -> txt(
                        "Palier annuel de $newAnnualTier % franchi !",
                        "Annual $newAnnualTier% milestone reached!",
                        "¡Meta anual del $newAnnualTier % alcanzada!",
                        lang
                    )
                }
                return ServiceMilestoneEvent(
                    id = "annual_${newAnnualTier}_$newAnnualPercent",
                    badgeLabel = txt("$newAnnualTier % an", "$newAnnualTier% yr", "$newAnnualTier % año", lang),
                    titleFr = annualTitle,
                    subtitleFr = txt(
                        "Votre régularité porte du fruit sur l'année (${profile.annualGoalHours}h).",
                        "Your consistency is bearing fruit across the year (${profile.annualGoalHours}h).",
                        "Tu constancia está dando fruto durante el año (${profile.annualGoalHours}h).",
                        lang
                    ),
                    isFullGoalReached = newAnnualTier >= 100,
                    isAnnualMilestone = true
                )
            }
        }

        return null
    }
}

@Stable
class ServiceDashboardAnimationState(
    val ringScale: Animatable<Float, *>,
    val celebrationRipple: Animatable<Float, *>,
    val pulseHighlightAlpha: Animatable<Float, *>,
    recentDeltaMinutes: Int,
    activeMilestone: ServiceMilestoneEvent?,
    onDismissMilestone: () -> Unit
) {
    var recentDeltaMinutes by mutableIntStateOf(recentDeltaMinutes)
    var activeMilestone by mutableStateOf(activeMilestone)
    val dismissMilestone: () -> Unit = onDismissMilestone
}

@Composable
fun rememberServiceDashboardAnimationState(
    monthKey: String,
    profile: ServiceProfile,
    dashboard: ServiceDashboardSummary
): ServiceDashboardAnimationState {
    val appLanguage = LocalAppLanguage.current
    val contextKey = "$monthKey:${profile.code}"
    var lastObservedContextKey by remember { mutableStateOf(contextKey) }
    var lastObservedMonthlyMinutes by remember { mutableIntStateOf(dashboard.monthlyDoneMinutes) }
    var lastObservedMonthlyPercent by remember { mutableIntStateOf(dashboard.monthlyCompletionPercent) }
    var lastObservedAnnualPercent by remember { mutableIntStateOf(dashboard.annualCompletionPercent) }
    var recentDeltaMinutes by remember { mutableIntStateOf(0) }
    var activeMilestone by remember { mutableStateOf<ServiceMilestoneEvent?>(null) }

    val ringScale = remember { Animatable(1f) }
    val celebrationRipple = remember { Animatable(0f) }
    val pulseHighlightAlpha = remember { Animatable(0f) }

    LaunchedEffect(
        contextKey,
        dashboard.monthlyDoneMinutes,
        dashboard.monthlyCompletionPercent,
        dashboard.annualCompletionPercent
    ) {
        if (lastObservedContextKey != contextKey) {
            // Changement de mois ou de profil : réinitialisation silencieuse de la base
            lastObservedContextKey = contextKey
            lastObservedMonthlyMinutes = dashboard.monthlyDoneMinutes
            lastObservedMonthlyPercent = dashboard.monthlyCompletionPercent
            lastObservedAnnualPercent = dashboard.annualCompletionPercent
            recentDeltaMinutes = 0
            activeMilestone = null
            ringScale.snapTo(1f)
            celebrationRipple.snapTo(0f)
            pulseHighlightAlpha.snapTo(0f)
            return@LaunchedEffect
        }

        val delta = dashboard.monthlyDoneMinutes - lastObservedMonthlyMinutes
        val crossed = ServiceMilestoneDetector.detectCrossedMilestone(
            profile = profile,
            previousMonthlyMinutes = lastObservedMonthlyMinutes,
            newMonthlyMinutes = dashboard.monthlyDoneMinutes,
            previousMonthlyPercent = lastObservedMonthlyPercent,
            newMonthlyPercent = dashboard.monthlyCompletionPercent,
            previousAnnualPercent = lastObservedAnnualPercent,
            newAnnualPercent = dashboard.annualCompletionPercent,
            lang = appLanguage
        )

        lastObservedMonthlyMinutes = dashboard.monthlyDoneMinutes
        lastObservedMonthlyPercent = dashboard.monthlyCompletionPercent
        lastObservedAnnualPercent = dashboard.annualCompletionPercent

        if (delta != 0) {
            recentDeltaMinutes = delta

            // Rebond fluide du graphique lors de la mise à jour des heures
            launch {
                val targetBump = if (crossed != null) 1.07f else 1.038f
                ringScale.animateTo(
                    targetValue = targetBump,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                ringScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }

            // Halo discret sur la carte lors d'un ajout ou ajustement
            launch {
                pulseHighlightAlpha.snapTo(if (crossed != null) 0.28f else 0.16f)
                pulseHighlightAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing)
                )
            }
        }

        if (crossed != null) {
            activeMilestone = crossed
            launch {
                celebrationRipple.snapTo(0f)
                celebrationRipple.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
                )
                celebrationRipple.snapTo(0f)
            }
        }
    }

    LaunchedEffect(recentDeltaMinutes) {
        if (recentDeltaMinutes != 0) {
            delay(3200L)
            recentDeltaMinutes = 0
        }
    }

    LaunchedEffect(activeMilestone?.id) {
        if (activeMilestone != null) {
            delay(5000L)
            activeMilestone = null
        }
    }

    return remember(
        ringScale,
        celebrationRipple,
        pulseHighlightAlpha,
        recentDeltaMinutes,
        activeMilestone
    ) {
        ServiceDashboardAnimationState(
            ringScale = ringScale,
            celebrationRipple = celebrationRipple,
            pulseHighlightAlpha = pulseHighlightAlpha,
            recentDeltaMinutes = recentDeltaMinutes,
            activeMilestone = activeMilestone,
            onDismissMilestone = { activeMilestone = null }
        )
    }
}

@Composable
fun ServiceMilestoneCelebrationBanner(
    milestone: ServiceMilestoneEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = milestone != null,
        enter = fadeIn(tween(240)) +
            expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) +
            slideInVertically(initialOffsetY = { -it / 3 }),
        exit = fadeOut(tween(200)) +
            shrinkVertically(animationSpec = tween(220)) +
            slideOutVertically(targetOffsetY = { -it / 3 }),
        modifier = modifier
    ) {
        val current = milestone ?: return@AnimatedVisibility
        val isGoal = current.isFullGoalReached
        val containerGradient = if (isGoal) {
            Brush.horizontalGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                )
            )
        } else {
            Brush.horizontalGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                )
            )
        }
        val accentColor = if (isGoal) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
        val onAccent = if (isGoal) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f)),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("service_milestone_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(containerGradient)
                    .clickable { onDismiss() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isGoal -> Icons.Default.EmojiEvents
                            current.isAnnualMilestone -> Icons.AutoMirrored.Filled.TrendingUp
                            else -> Icons.Default.AutoAwesome
                        },
                        contentDescription = null,
                        tint = onAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = current.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = current.titleFr,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = current.subtitleFr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_milestone_banner_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = L(
                            "Fermer la notification de palier",
                            "Close milestone banner",
                            "Cerrar notificación de hito"
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ServiceHourDeltaPill(
    deltaMinutes: Int,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalAppLanguage.current
    AnimatedVisibility(
        visible = deltaMinutes != 0,
        enter = fadeIn(tween(200)) + slideInVertically(initialOffsetY = { it / 2 }),
        exit = fadeOut(tween(260)) + slideOutVertically(targetOffsetY = { -it / 2 }),
        modifier = modifier
    ) {
        val isPositive = deltaMinutes > 0
        val absFormatted = ServiceReportViewModel.formatMinutes(kotlin.math.abs(deltaMinutes), appLanguage)
        val text = if (isPositive) "+$absFormatted" else "-$absFormatted"
        val bg = if (isPositive) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.secondary
        }
        val fg = if (isPositive) {
            MaterialTheme.colorScheme.onTertiary
        } else {
            MaterialTheme.colorScheme.onSecondary
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = bg,
            shadowElevation = 2.dp,
            modifier = Modifier
                .semantics(mergeDescendants = true) {}
                .testTag("service_hours_delta_pill")
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = fg,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
