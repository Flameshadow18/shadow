package com.example.ui.service

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import com.example.data.remote.ServiceActivityType
import com.example.i18n.L
import com.example.i18n.LocalAppLanguage
import com.example.i18n.txt
import com.example.ui.theme.ChartPlum
import com.example.ui.theme.ChartTeal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceMonthlyDashboardCard(
    uiState: ServiceReportUiState,
    onAddHoursClick: () -> Unit,
    onOpenProfilePicker: () -> Unit,
    onUpdateBibleStudiesCount: (Int) -> Unit,
    onShareReportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalAppLanguage.current
    val dashboard = uiState.dashboard
    val profile = uiState.serviceProfile
    val hasMonthlyGoal = dashboard.monthlyGoalMinutes > 0
    val goalReached = hasMonthlyGoal && dashboard.monthlyRemainingMinutes == 0

    val activityColors = mapOf(
        ServiceActivityType.PREDICATION to MaterialTheme.colorScheme.primary,
        ServiceActivityType.CLH to MaterialTheme.colorScheme.tertiary,
        ServiceActivityType.LDC to MaterialTheme.colorScheme.secondary,
        ServiceActivityType.FORMATION to ChartTeal,
        ServiceActivityType.AUTRES to ChartPlum
    )

    val animState = rememberServiceDashboardAnimationState(
        monthKey = uiState.monthKey,
        profile = profile,
        dashboard = dashboard
    )
    val animatedCardBorderColor = lerp(
        start = MaterialTheme.colorScheme.outlineVariant,
        stop = if (goalReached) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
        fraction = (animState.pulseHighlightAlpha.value * 2.5f).coerceIn(0f, 1f)
    )
    val animatedStatusBg by animateColorAsState(
        targetValue = when {
            goalReached -> MaterialTheme.colorScheme.tertiaryContainer
            hasMonthlyGoal -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(durationMillis = 360),
        label = "status_pill_bg"
    )
    val animatedStatusFg by animateColorAsState(
        targetValue = when {
            goalReached -> MaterialTheme.colorScheme.onTertiaryContainer
            hasMonthlyGoal -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 360),
        label = "status_pill_fg"
    )
    val animatedRemainingStatusMinutes by animateIntAsState(
        targetValue = dashboard.monthlyRemainingMinutes,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "header_remaining_minutes"
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (animState.pulseHighlightAlpha.value > 0.02f) 1.5.dp else 1.dp, animatedCardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("service_dashboard_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Bandeau éditorial du tableau de bord
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L(
                                "Tableau de bord · ${uiState.monthLabelFr}",
                                "Dashboard · ${uiState.monthLabelFr}",
                                "Panel · ${uiState.monthLabelFr}"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = profile.localizedLabel(appLanguage),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenProfilePicker() }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ServiceHourDeltaPill(deltaMinutes = animState.recentDeltaMinutes)

                        // Pilule statut objectif / temps restant
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = animatedStatusBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (goalReached) Icons.Default.CheckCircle else Icons.Default.Flag,
                                    contentDescription = null,
                                    tint = animatedStatusFg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                val remainingFormatted = ServiceReportViewModel.formatMinutes(
                                    animatedRemainingStatusMinutes,
                                    appLanguage
                                )
                                AnimatedContent(
                                    targetState = when {
                                        goalReached -> txt(
                                            "Objectif atteint",
                                            "Goal reached",
                                            "Meta alcanzada",
                                            appLanguage
                                        )
                                        hasMonthlyGoal -> txt(
                                            "Reste $remainingFormatted",
                                            "$remainingFormatted left",
                                            "Faltan $remainingFormatted",
                                            appLanguage
                                        )
                                        else -> txt(
                                            "Suivi libre",
                                            "Open tracking",
                                            "Seguimiento libre",
                                            appLanguage
                                        )
                                    },
                                    transitionSpec = {
                                        (fadeIn(tween(220))).togetherWith(fadeOut(tween(150)))
                                    },
                                    label = "status_pill_text"
                                ) { statusLabel ->
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = animatedStatusFg
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ServiceMilestoneCelebrationBanner(
                    milestone = animState.activeMilestone,
                    onDismiss = animState.dismissMilestone
                )

                // Deux graphiques circulaires principaux côte à côte (ou adaptés selon largeur)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isCompactWidth = maxWidth < 340.dp
                    val ringSize = if (isCompactWidth) 118.dp else 134.dp

                    if (isCompactWidth) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MonthlyObjectiveRingColumn(
                                dashboard = dashboard,
                                monthlyGoalHours = profile.monthlyGoalHours,
                                ringSize = ringSize,
                                ringScale = animState.ringScale.value,
                                celebrationRipple = animState.celebrationRipple.value,
                                onOpenProfilePicker = onOpenProfilePicker
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ActivityBreakdownRingColumn(
                                dashboard = dashboard,
                                breakdownByActivity = uiState.breakdownByActivity,
                                activityColors = activityColors,
                                ringSize = ringSize,
                                ringScale = animState.ringScale.value
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            MonthlyObjectiveRingColumn(
                                dashboard = dashboard,
                                monthlyGoalHours = profile.monthlyGoalHours,
                                ringSize = ringSize,
                                ringScale = animState.ringScale.value,
                                celebrationRipple = animState.celebrationRipple.value,
                                onOpenProfilePicker = onOpenProfilePicker,
                                modifier = Modifier.weight(1f)
                            )
                            ActivityBreakdownRingColumn(
                                dashboard = dashboard,
                                breakdownByActivity = uiState.breakdownByActivity,
                                activityColors = activityColors,
                                ringSize = ringSize,
                                ringScale = animState.ringScale.value,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Légende détaillée des activités du graphique circulaire
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ServiceActivityType.entries.forEach { activity ->
                        val mins = uiState.breakdownByActivity[activity] ?: 0
                        val dotColor = activityColors[activity] ?: MaterialTheme.colorScheme.primary
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (mins > 0) {
                                dotColor.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = activity.localizedLabel(appLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = ServiceReportViewModel.formatMinutes(mins, appLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (mins > 0) dotColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Encadré Temps restant & Rythme conseillé
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        goalReached -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                        hasMonthlyGoal -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (goalReached) Icons.Default.CheckCircle else Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = if (goalReached) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = when {
                                            goalReached -> {
                                                if (dashboard.monthlySurplusMinutes > 0) {
                                                    val surplus = ServiceReportViewModel.formatMinutes(dashboard.monthlySurplusMinutes, appLanguage)
                                                    L(
                                                        "Objectif mensuel dépassé (+$surplus)",
                                                        "Monthly goal exceeded (+$surplus)",
                                                        "Meta mensual superada (+$surplus)"
                                                    )
                                                } else {
                                                    L(
                                                        "Objectif mensuel de ${profile.monthlyGoalHours}h atteint !",
                                                        "Monthly goal of ${profile.monthlyGoalHours}h reached!",
                                                        "¡Meta mensual de ${profile.monthlyGoalHours}h alcanzada!"
                                                    )
                                                }
                                            }
                                            hasMonthlyGoal -> {
                                                val rem = ServiceReportViewModel.formatMinutes(dashboard.monthlyRemainingMinutes, appLanguage)
                                                L(
                                                    "Temps restant : $rem sur ${profile.monthlyGoalHours}h",
                                                    "Remaining: $rem out of ${profile.monthlyGoalHours}h",
                                                    "Tiempo restante: $rem de ${profile.monthlyGoalHours}h"
                                                )
                                            }
                                            else -> {
                                                L(
                                                    "Aucun objectif mensuel fixe pour le profil Proclamateur",
                                                    "No fixed monthly hour goal for Publisher profile",
                                                    "Sin meta mensual fija para el perfil de Publicador"
                                                )
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    val pacingSubtitle = when {
                                        hasMonthlyGoal && dashboard.monthlyRemainingMinutes > 0 && dashboard.isPastMonth -> {
                                            val rem = ServiceReportViewModel.formatMinutes(dashboard.monthlyRemainingMinutes, appLanguage)
                                            L(
                                                "Mois terminé · il manquait $rem",
                                                "Month ended · $rem short of goal",
                                                "Mes terminado · faltaron $rem"
                                            )
                                        }
                                        hasMonthlyGoal && dashboard.monthlyRemainingMinutes > 0 && dashboard.recommendedDailyMinutes > 0 -> {
                                            val daily = ServiceReportViewModel.formatMinutes(dashboard.recommendedDailyMinutes, appLanguage)
                                            L(
                                                "Rythme conseillé : ~$daily / jour (${dashboard.remainingDaysInPeriod} j restants)",
                                                "Suggested pace: ~$daily / day (${dashboard.remainingDaysInPeriod} d left)",
                                                "Ritmo sugerido: ~$daily / día (${dashboard.remainingDaysInPeriod} d restantes)"
                                            )
                                        }
                                        hasMonthlyGoal && goalReached -> {
                                            val done = ServiceReportViewModel.formatMinutes(dashboard.monthlyDoneMinutes, appLanguage)
                                            L(
                                                "Total validé : $done",
                                                "Validated total: $done",
                                                "Total validado: $done"
                                            )
                                        }
                                        else -> L(
                                            "Changez de profil si vous êtes pionnier auxiliaire, permanent ou spécial.",
                                            "Switch profile if you serve as an auxiliary, regular, or special pioneer.",
                                            "Cambia de perfil si eres precursor auxiliar, regular o especial."
                                        )
                                    }
                                    Text(
                                        text = pacingSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onAddHoursClick,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_quick_add_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    L("Ajouter des heures", "Add Hours", "Añadir horas"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenProfilePicker,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("dashboard_pick_profile_button")
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    L("Objectif", "Goal", "Meta"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Structure du rapport de prédication (Heures, Cours bibliques, Crédit d'heures max 55h)
                MonthlyReportStructureCard(
                    dashboard = dashboard,
                    bibleStudiesCount = uiState.bibleStudiesCount,
                    onUpdateBibleStudiesCount = onUpdateBibleStudiesCount,
                    onShareReportClick = onShareReportClick
                )

                // 3e graphique circulaire (Objectif Annuel pour Pionnier permanent / spécial / missionnaire)
                if (profile.hasAnnualGoal) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AnnualGoalCircularSummaryRow(
                        selectedYear = uiState.selectedYear,
                        monthlyGoalHours = profile.monthlyGoalHours,
                        annualGoalHours = profile.annualGoalHours,
                        dashboard = dashboard
                    )
                } else {
                    Text(
                        text = L(
                            "Note : seuls les pionniers permanents (600h), pionniers spéciaux (1 080h / 1 200h) et missionnaires (1 080h / 1 200h) ont un objectif annuel.",
                            "Note: only regular pioneers (600h), special pioneers (1,080h / 1,200h), and missionaries (1,080h / 1,200h) have an annual hour goal.",
                            "Nota: solo los precursores regulares (600h), especiales (1080h / 1200h) y misioneros (1080h / 1200h) tienen una meta anual."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyObjectiveRingColumn(
    dashboard: ServiceDashboardSummary,
    monthlyGoalHours: Int,
    ringSize: Dp,
    ringScale: Float,
    celebrationRipple: Float,
    onOpenProfilePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalAppLanguage.current
    val hasGoal = monthlyGoalHours > 0
    val goalReached = hasGoal && dashboard.monthlyRemainingMinutes == 0
    val targetFraction = if (hasGoal) {
        dashboard.monthlyFraction
    } else if (dashboard.monthlyDoneMinutes > 0) {
        1f
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "monthly_goal_arc"
    )
    val animatedCompletionPercent by animateIntAsState(
        targetValue = dashboard.monthlyCompletionPercent,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "monthly_percent_count"
    )
    val animatedDoneMinutes by animateIntAsState(
        targetValue = dashboard.monthlyDoneMinutes,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "monthly_done_minutes"
    )
    val animatedRemainingMinutes by animateIntAsState(
        targetValue = dashboard.monthlyRemainingMinutes,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "monthly_remaining_minutes"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val remainingColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val activeAccentColor by animateColorAsState(
        targetValue = if (goalReached) tertiaryColor else primaryColor,
        animationSpec = tween(durationMillis = 360),
        label = "monthly_ring_accent"
    )
    val activeSecondaryColor by animateColorAsState(
        targetValue = if (goalReached) tertiaryColor else secondaryColor,
        animationSpec = tween(durationMillis = 360),
        label = "monthly_ring_secondary"
    )

    Column(
        modifier = modifier.testTag("monthly_goal_donut"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(ringSize)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 13.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)
                val centerPoint = Offset(size.width / 2f, size.height / 2f)
                val ringRadius = arcSize.width / 2f

                // Onde de célébration radiale lorsqu'un palier est franchi
                if (celebrationRipple > 0f && celebrationRipple < 1f) {
                    val rippleAlpha = (1f - celebrationRipple) * 0.55f
                    val rippleRadius = ringRadius + (strokeWidth / 2f) + celebrationRipple * 14.dp.toPx()
                    drawCircle(
                        color = activeAccentColor.copy(alpha = rippleAlpha),
                        radius = rippleRadius,
                        center = centerPoint,
                        style = Stroke(width = (1f - celebrationRipple) * 5.dp.toPx() + 1.dp.toPx())
                    )
                }

                // Anneau de fond (objectif complet ou piste neutre)
                drawArc(
                    color = if (hasGoal && dashboard.monthlyRemainingMinutes > 0) remainingColor else trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Progression réalisée
                val clampedProgress = animatedProgress.coerceIn(0f, 1f)
                if (clampedProgress > 0f) {
                    drawArc(
                        brush = Brush.sweepGradient(colors = listOf(activeAccentColor, activeSecondaryColor)),
                        startAngle = -90f,
                        sweepAngle = 360f * clampedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                // Repères discrets des paliers 25%, 50%, 75% sur l'anneau d'objectif
                if (hasGoal) {
                    listOf(0.25f, 0.50f, 0.75f).forEach { milestoneFraction ->
                        val angleRad = Math.toRadians((-90f + 360f * milestoneFraction).toDouble())
                        val markerCenter = Offset(
                            x = centerPoint.x + (ringRadius * cos(angleRad)).toFloat(),
                            y = centerPoint.y + (ringRadius * sin(angleRad)).toFloat()
                        )
                        val reached = clampedProgress >= milestoneFraction
                        drawCircle(
                            color = if (reached) activeAccentColor else trackColor,
                            radius = if (reached) 3.dp.toPx() else 2.2.dp.toPx(),
                            center = markerCenter
                        )
                    }
                }

                // Point lumineux à l'extrémité de la progression active
                if (clampedProgress > 0.02f && clampedProgress < 0.995f) {
                    val tipRad = Math.toRadians((-90f + 360f * clampedProgress).toDouble())
                    val tipOffset = Offset(
                        x = centerPoint.x + (ringRadius * cos(tipRad)).toFloat(),
                        y = centerPoint.y + (ringRadius * sin(tipRad)).toFloat()
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = strokeWidth * 0.24f,
                        center = tipOffset
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                if (hasGoal) {
                    Text(
                        text = "$animatedCompletionPercent%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = activeAccentColor
                    )
                    val ringRem = ServiceReportViewModel.formatMinutes(animatedRemainingMinutes, appLanguage)
                    Text(
                        text = if (goalReached) {
                            L("Atteint !", "Reached!", "¡Logrado!")
                        } else {
                            L("Reste $ringRem", "$ringRem left", "Faltan $ringRem")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = ServiceReportViewModel.formatMinutes(animatedDoneMinutes, appLanguage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = L("ce mois", "this month", "este mes"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = L("Objectif du mois", "Monthly Goal", "Meta del mes"),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = if (hasGoal) {
                "${ServiceReportViewModel.formatMinutes(animatedDoneMinutes, appLanguage)} / ${monthlyGoalHours}h"
            } else {
                L("Définir un objectif", "Set a goal", "Definir una meta")
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (hasGoal) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            fontWeight = if (hasGoal) FontWeight.Normal else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = if (!hasGoal) {
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onOpenProfilePicker() }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            } else {
                Modifier
            }
        )
    }
}

@Composable
private fun ActivityBreakdownRingColumn(
    dashboard: ServiceDashboardSummary,
    breakdownByActivity: Map<ServiceActivityType, Int>,
    activityColors: Map<ServiceActivityType, Color>,
    ringSize: Dp,
    ringScale: Float,
    modifier: Modifier = Modifier
) {
    val appLanguage = LocalAppLanguage.current
    val totalMinutes = breakdownByActivity.values.sum()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val animatedFill by animateFloatAsState(
        targetValue = if (totalMinutes > 0) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
        label = "activity_donut_fill"
    )
    val animatedTotalMinutes by animateIntAsState(
        targetValue = totalMinutes,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "activity_total_minutes"
    )
    val animatedPredicationSharePercent by animateIntAsState(
        targetValue = dashboard.predicationSharePercent,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "predication_share_percent"
    )

    // Animation fluide de chaque part d'activité pour que les tranches glissent en douceur
    val animatedShares = ServiceActivityType.entries.associateWith { act ->
        val mins = (breakdownByActivity[act] ?: 0).coerceAtLeast(0)
        val targetShare = if (totalMinutes > 0) mins.toFloat() / totalMinutes.toFloat() else 0f
        animateFloatAsState(
            targetValue = targetShare,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
            label = "activity_slice_${act.name}"
        ).value
    }

    val visibleSlices = ServiceActivityType.entries.mapNotNull { act ->
        val share = animatedShares[act] ?: 0f
        if (share > 0.002f) act to share else null
    }
    val totalAnimatedShare = visibleSlices.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(0.0001f)

    Column(
        modifier = modifier.testTag("activity_breakdown_donut"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(ringSize)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 13.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)

                // Piste de fond si vide
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                val clampedFill = animatedFill.coerceIn(0f, 1f)
                if (visibleSlices.isNotEmpty() && clampedFill > 0f) {
                    val gapDegrees = if (visibleSlices.size > 1) 3.5f else 0f
                    val availableDegrees = (360f - gapDegrees * visibleSlices.size) * clampedFill
                    var currentStart = -90f

                    visibleSlices.forEach { (activity, share) ->
                        val segmentSweep = (share / totalAnimatedShare) * availableDegrees
                        if (segmentSweep > 0.5f) {
                            drawArc(
                                color = activityColors[activity] ?: Color.Gray,
                                startAngle = currentStart,
                                sweepAngle = segmentSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(
                                    width = strokeWidth,
                                    cap = if (visibleSlices.size == 1) StrokeCap.Round else StrokeCap.Butt
                                )
                            )
                        }
                        currentStart += segmentSweep + gapDegrees
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Text(
                    text = if (totalMinutes > 0 || animatedTotalMinutes > 0) "$animatedPredicationSharePercent%" else "0h",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (totalMinutes > 0) {
                        L("Prédication", "Ministry", "Predicación")
                    } else {
                        L("Aucune heure", "No hours", "Sin horas")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = L("Répartition", "Breakdown", "Desglose"),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = if (totalMinutes > 0 || animatedTotalMinutes > 0) {
                val totalFormatted = ServiceReportViewModel.formatMinutes(animatedTotalMinutes, appLanguage)
                L("Total : $totalFormatted", "Total: $totalFormatted", "Total: $totalFormatted")
            } else {
                L("En attente d'heures", "Awaiting hours", "En espera de horas")
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AnnualGoalCircularSummaryRow(
    selectedYear: Int,
    monthlyGoalHours: Int,
    annualGoalHours: Int,
    dashboard: ServiceDashboardSummary
) {
    val appLanguage = LocalAppLanguage.current
    val animatedAnnual by animateFloatAsState(
        targetValue = dashboard.annualFraction,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "annual_goal_arc"
    )
    val animatedAnnualPercent by animateIntAsState(
        targetValue = dashboard.annualCompletionPercent,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "annual_percent_count"
    )
    val animatedAnnualDoneMinutes by animateIntAsState(
        targetValue = dashboard.annualDoneMinutes,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "annual_done_minutes"
    )
    val animatedAnnualRemainingMinutes by animateIntAsState(
        targetValue = dashboard.annualRemainingMinutes,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "annual_remaining_minutes"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val annualReached = dashboard.annualRemainingMinutes == 0 && dashboard.annualGoalMinutes > 0
    val animatedAnnualColor by animateColorAsState(
        targetValue = if (annualReached) tertiaryColor else primaryColor,
        animationSpec = tween(durationMillis = 360),
        label = "annual_goal_color"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("annual_goal_donut"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.size(68.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 8.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                val clampedAnnual = animatedAnnual.coerceIn(0f, 1f)
                if (clampedAnnual > 0f) {
                    drawArc(
                        color = animatedAnnualColor,
                        startAngle = -90f,
                        sweepAngle = 360f * clampedAnnual,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }
            Text(
                text = "$animatedAnnualPercent%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = animatedAnnualColor
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = L(
                    "Objectif annuel ($selectedYear)",
                    "Annual Goal ($selectedYear)",
                    "Meta anual ($selectedYear)"
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            val annualDoneFormatted = ServiceReportViewModel.formatMinutes(animatedAnnualDoneMinutes, appLanguage)
            val annualRemFormatted = ServiceReportViewModel.formatMinutes(animatedAnnualRemainingMinutes, appLanguage)
            Text(
                text = L(
                    "$annualDoneFormatted / ${annualGoalHours}h (${monthlyGoalHours}h/mois × 12)",
                    "$annualDoneFormatted / ${annualGoalHours}h (${monthlyGoalHours}h/mo × 12)",
                    "$annualDoneFormatted / ${annualGoalHours}h (${monthlyGoalHours}h/mes × 12)"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (annualReached) {
                    L("Objectif annuel atteint !", "Annual goal reached!", "¡Meta anual alcanzada!")
                } else {
                    L(
                        "Reste $annualRemFormatted sur l'année",
                        "$annualRemFormatted remaining for the year",
                        "Faltan $annualRemFormatted en el año"
                    )
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = animatedAnnualColor
            )
        }
    }
}

@Composable
private fun MonthlyReportStructureCard(
    dashboard: ServiceDashboardSummary,
    bibleStudiesCount: Int,
    onUpdateBibleStudiesCount: (Int) -> Unit,
    onShareReportClick: () -> Unit
) {
    val appLanguage = LocalAppLanguage.current
    val animatedPredicationMinutes by animateIntAsState(
        targetValue = dashboard.predicationMinutes,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "report_predication_minutes"
    )
    val animatedValidatedCreditMinutes by animateIntAsState(
        targetValue = dashboard.validatedCreditMinutes,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "report_credit_minutes"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monthly_report_structure_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = L(
                        "Rapport mensuel à envoyer",
                        "Monthly Report to Send",
                        "Informe mensual para enviar"
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedButton(
                    onClick = onShareReportClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("dashboard_send_report_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(L("Envoyer", "Send", "Enviar"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // 1. Heures (seulement prédication) & 2. Crédit d'heures (autres activités, plafonné à 55h cumulées)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = L("Heures (Prédication)", "Hours (Ministry)", "Horas (Predicación)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = ServiceReportViewModel.formatReportHours(animatedPredicationMinutes, appLanguage),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = L("Crédit d'heures", "Hour Credit", "Crédito de horas"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = ServiceReportViewModel.formatReportHours(animatedValidatedCreditMinutes, appLanguage),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (dashboard.isCreditCapped) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            }
                        )
                    }
                }
            }

            // Explication animée de la règle des 55 heures si d'autres activités sont renseignées
            AnimatedVisibility(
                visible = dashboard.rawCreditMinutes > 0,
                enter = fadeIn(tween(220)) + expandVertically(),
                exit = fadeOut(tween(180)) + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (dashboard.isCreditCapped) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val predStr = ServiceReportViewModel.formatReportHours(dashboard.predicationMinutes, appLanguage)
                    val credStr = ServiceReportViewModel.formatReportHours(dashboard.validatedCreditMinutes, appLanguage)
                    val rawCredStr = ServiceReportViewModel.formatReportHours(dashboard.rawCreditMinutes, appLanguage)
                    val sumStr = ServiceReportViewModel.formatReportHours(
                        dashboard.predicationMinutes + dashboard.validatedCreditMinutes,
                        appLanguage
                    )
                    Text(
                        text = if (dashboard.isCreditCapped) {
                            L(
                                "Plafond 55h appliqué : $predStr de prédication + $credStr de crédit = 55h max (saisi brut : $rawCredStr).",
                                "55h cap applied: $predStr ministry + $credStr credit = 55h max (raw entered: $rawCredStr).",
                                "Tope de 55h aplicado: $predStr predicación + $credStr crédito = 55h máx. (bruto: $rawCredStr)."
                            )
                        } else {
                            L(
                                "Règle max 55h : Prédication ($predStr) + Crédit ($credStr) = $sumStr.",
                                "55h max rule: Ministry ($predStr) + Credit ($credStr) = $sumStr.",
                                "Regla máx. 55h: Predicación ($predStr) + Crédito ($credStr) = $sumStr."
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // 3. Cours bibliques donnés pendant le mois
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = L("Cours bibliques donnés", "Bible Studies Conducted", "Cursos bíblicos dirigidos"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = L("Total pendant le mois", "Total during the month", "Total durante el mes"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.IconButton(
                            onClick = { onUpdateBibleStudiesCount((bibleStudiesCount - 1).coerceAtLeast(0)) },
                            enabled = bibleStudiesCount > 0,
                            modifier = Modifier.testTag("bible_studies_decrease")
                        ) {
                            Icon(
                                Icons.Default.Remove,
                                contentDescription = L(
                                    "Diminuer les cours bibliques",
                                    "Decrease Bible studies",
                                    "Disminuir cursos bíblicos"
                                )
                            )
                        }
                        Text(
                            text = bibleStudiesCount.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .testTag("bible_studies_value")
                        )
                        androidx.compose.material3.IconButton(
                            onClick = { onUpdateBibleStudiesCount((bibleStudiesCount + 1).coerceAtMost(200)) },
                            modifier = Modifier.testTag("bible_studies_increase")
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = L(
                                    "Augmenter les cours bibliques",
                                    "Increase Bible studies",
                                    "Aumentar cursos bíblicos"
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

