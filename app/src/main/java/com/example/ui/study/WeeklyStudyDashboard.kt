package com.example.ui.study

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ThemeMaterialProgressEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.LocalAppLanguage
import com.example.i18n.StudyContentLocalization
import com.example.i18n.txt
import com.example.ui.adaptive.desktopPointerHover
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

data class WeeklyStudyBucket(
    val weekIsoKey: String,
    val shortLabel: String,
    val rangeLabel: String,
    val count: Int,
    val materialLabels: List<String>,
    val isCurrentWeek: Boolean
)

data class WeeklyRegularitySummary(
    val buckets: List<WeeklyStudyBucket>,
    val totalStudiedInPeriod: Int,
    val totalAllTimeStudied: Int,
    val currentWeekCount: Int,
    val averagePerWeek: Float,
    val maxCountInPeriod: Int,
    val activeWeeksCount: Int,
    val currentWeeklyStreak: Int,
    val regularityPercent: Int,
    val regularityLabelFr: String
)

object WeeklyStudyStatsHelper {

    fun mondayIsoKeyForTimestamp(timestampMillis: Long): String {
        val cal = mondayCalendarForTimestamp(timestampMillis)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun mondayCalendarForTimestamp(timestampMillis: Long): Calendar {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestampMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysSinceMonday = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        cal.add(Calendar.DAY_OF_YEAR, -daysSinceMonday)
        return cal
    }

    fun computeWeeklySummary(
        readMaterials: List<ThemeMaterialProgressEntity>,
        weeksCount: Int = 8,
        referenceTimeMillis: Long = System.currentTimeMillis(),
        lang: AppLanguage = LanguagePreferences.currentLanguage
    ): WeeklyRegularitySummary {
        val safeWeeksCount = weeksCount.coerceIn(1, 24)
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val shortDateFormatter = SimpleDateFormat("d MMM", lang.locale)

        val validMaterials = readMaterials.filter { it.isRead && it.readAt > 0L }
        val groupedByWeekKey = validMaterials
            .sortedByDescending { it.readAt }
            .groupBy { mondayIsoKeyForTimestamp(it.readAt) }

        val currentMondayCal = mondayCalendarForTimestamp(referenceTimeMillis)
        val currentMondayKey = isoFormatter.format(currentMondayCal.time)

        val buckets = (safeWeeksCount - 1 downTo 0).map { weeksAgo ->
            val startCal = (currentMondayCal.clone() as Calendar).apply {
                add(Calendar.WEEK_OF_YEAR, -weeksAgo)
            }
            val endCal = (startCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 6)
            }
            val key = isoFormatter.format(startCal.time)
            val weekItems = groupedByWeekKey[key].orEmpty()
            val isCurrent = key == currentMondayKey
            val startShort = shortDateFormatter.format(startCal.time).replace(".", "")
            val endShort = shortDateFormatter.format(endCal.time).replace(".", "")
            val shortLabel = if (isCurrent) {
                txt("Cette sem.", "This wk", "Esta sem.", lang)
            } else {
                startShort
            }
            val rangeLabel = if (isCurrent) {
                txt(
                    "Cette semaine ($startShort – $endShort)",
                    "This week ($startShort – $endShort)",
                    "Esta semana ($startShort – $endShort)",
                    lang
                )
            } else {
                txt(
                    "Sem. du $startShort au $endShort",
                    "Week $startShort – $endShort",
                    "Sem. del $startShort al $endShort",
                    lang
                )
            }

            WeeklyStudyBucket(
                weekIsoKey = key,
                shortLabel = shortLabel,
                rangeLabel = rangeLabel,
                count = weekItems.size,
                materialLabels = weekItems.map { it.materialLabel }.distinct(),
                isCurrentWeek = isCurrent
            )
        }

        // Calcul de la série active en remontant semaine par semaine (sans pénaliser un début de semaine à 0)
        var streak = 0
        var checkCal = (currentMondayCal.clone() as Calendar)
        val currentWeekHasReads = !groupedByWeekKey[currentMondayKey].isNullOrEmpty()
        if (!currentWeekHasReads) {
            checkCal.add(Calendar.WEEK_OF_YEAR, -1)
        }
        var guard = 0
        while (guard < 52) {
            val k = isoFormatter.format(checkCal.time)
            if (groupedByWeekKey[k].isNullOrEmpty()) {
                break
            }
            streak++
            checkCal.add(Calendar.WEEK_OF_YEAR, -1)
            guard++
        }

        val totalPeriod = buckets.sumOf { it.count }
        val activeWeeks = buckets.count { it.count > 0 }
        val avg = totalPeriod.toFloat() / safeWeeksCount.toFloat()
        val maxPeriod = buckets.maxOfOrNull { it.count } ?: 0
        val currentCount = buckets.lastOrNull()?.count ?: 0
        val regularityPct = ((activeWeeks * 100f) / safeWeeksCount.toFloat()).roundToInt()

        val labelFr = when {
            validMaterials.isEmpty() -> txt("À démarrer", "Get started", "Por empezar", lang)
            regularityPct >= 75 && streak >= 3 -> txt("Très régulier", "Very consistent", "Muy constante", lang)
            regularityPct >= 50 || streak >= 2 -> txt("Régulier", "Consistent", "Constante", lang)
            else -> txt("En progression", "Improving", "En progreso", lang)
        }

        return WeeklyRegularitySummary(
            buckets = buckets,
            totalStudiedInPeriod = totalPeriod,
            totalAllTimeStudied = validMaterials.size,
            currentWeekCount = currentCount,
            averagePerWeek = avg,
            maxCountInPeriod = maxPeriod,
            activeWeeksCount = activeWeeks,
            currentWeeklyStreak = streak,
            regularityPercent = regularityPct,
            regularityLabelFr = labelFr
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyStudyDashboardCard(
    readMaterials: List<ThemeMaterialProgressEntity>,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = true
) {
    val appLanguage = LocalAppLanguage.current
    var weeksRange by rememberSaveable { mutableIntStateOf(8) }
    var isExpanded by rememberSaveable { mutableStateOf(initiallyExpanded) }

    val summary = remember(readMaterials, weeksRange, appLanguage) {
        WeeklyStudyStatsHelper.computeWeeklySummary(
            readMaterials = readMaterials,
            weeksCount = weeksRange,
            lang = appLanguage
        )
    }

    var selectedBucketIndex by remember(weeksRange) {
        mutableIntStateOf((summary.buckets.size - 1).coerceAtLeast(0))
    }
    LaunchedEffect(summary.buckets.size) {
        if (selectedBucketIndex !in summary.buckets.indices) {
            selectedBucketIndex = (summary.buckets.size - 1).coerceAtLeast(0)
        }
    }

    val selectedBucket = summary.buckets.getOrNull(selectedBucketIndex)
    val wkUnit = txt("sem.", "wk", "sem.", appLanguage)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_study_dashboard_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .desktopPointerHover()
                    .clickable { isExpanded = !isExpanded }
                    .testTag("weekly_dashboard_header_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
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
                                imageVector = Icons.Default.BarChart,
                                contentDescription = txt(
                                    "Tableau de bord hebdomadaire",
                                    "Weekly study dashboard",
                                    "Panel de estudio semanal",
                                    appLanguage
                                ),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = txt(
                                "Régularité d'étude par semaine",
                                "Weekly study consistency",
                                "Constancia de estudio semanal",
                                appLanguage
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = txt(
                                "Matières étudiées sur les $weeksRange dernières semaines · ${summary.activeWeeksCount}/$weeksRange sem. actives",
                                "Materials studied over last $weeksRange weeks · ${summary.activeWeeksCount}/$weeksRange active wks",
                                "Materiales estudiados en las últimas $weeksRange semanas · ${summary.activeWeeksCount}/$weeksRange sem. activas",
                                appLanguage
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (summary.regularityPercent >= 50 && summary.totalAllTimeStudied > 0) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        Text(
                            text = summary.regularityLabelFr,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.regularityPercent >= 50 && summary.totalAllTimeStudied > 0) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                .testTag("weekly_regularity_badge")
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) {
                            txt("Réduire le graphique", "Collapse chart", "Contraer gráfico", appLanguage)
                        } else {
                            txt("Afficher le graphique", "Show chart", "Mostrar gráfico", appLanguage)
                        },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(4, 8, 12).forEach { count ->
                            FilterChip(
                                selected = weeksRange == count,
                                onClick = { weeksRange = count },
                                label = {
                                    Text(
                                        text = "$count $wkUnit",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .desktopPointerHover()
                                    .testTag("weekly_chart_range_$count")
                            )
                        }
                    }

                    val thisWeekLbl = txt("Cette semaine", "This week", "Esta semana", appLanguage)
                    val avgLbl = txt("Moy. / semaine", "Avg / week", "Prom. / semana", appLanguage)
                    val streakLbl = txt("Série active", "Active streak", "Racha activa", appLanguage)
                    val bestLbl = txt("Meilleure sem.", "Best week", "Mejor semana", appLanguage)
                    val avgFormatted = String.format(appLanguage.locale, "%.1f", summary.averagePerWeek)

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val twoPerRow = maxWidth < 520.dp
                        if (twoPerRow) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RegularityMetricPill(
                                        label = thisWeekLbl,
                                        value = "${summary.currentWeekCount}",
                                        accentColor = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("metric_current_week")
                                    )
                                    RegularityMetricPill(
                                        label = avgLbl,
                                        value = avgFormatted,
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("metric_weekly_average")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RegularityMetricPill(
                                        label = streakLbl,
                                        value = "${summary.currentWeeklyStreak} $wkUnit",
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("metric_weekly_streak")
                                    )
                                    RegularityMetricPill(
                                        label = bestLbl,
                                        value = "${summary.maxCountInPeriod}",
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("metric_best_week")
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RegularityMetricPill(
                                    label = thisWeekLbl,
                                    value = "${summary.currentWeekCount}",
                                    accentColor = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_current_week")
                                )
                                RegularityMetricPill(
                                    label = avgLbl,
                                    value = avgFormatted,
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_weekly_average")
                                )
                                RegularityMetricPill(
                                    label = streakLbl,
                                    value = "${summary.currentWeeklyStreak} $wkUnit",
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_weekly_streak")
                                )
                                RegularityMetricPill(
                                    label = bestLbl,
                                    value = "${summary.maxCountInPeriod}",
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_best_week")
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ChartLegendDot(
                            color = MaterialTheme.colorScheme.primary,
                            label = txt("Semaines passées", "Past weeks", "Semanas pasadas", appLanguage)
                        )
                        ChartLegendDot(
                            color = MaterialTheme.colorScheme.tertiary,
                            label = txt("Semaine en cours", "Current week", "Semana actual", appLanguage)
                        )
                        ChartLegendDot(
                            color = MaterialTheme.colorScheme.secondary,
                            label = txt("Moyenne hebdomadaire", "Weekly average", "Promedio semanal", appLanguage)
                        )
                    }

                    WeeklyColumnsBarChartCanvas(
                        buckets = summary.buckets,
                        averagePerWeek = summary.averagePerWeek,
                        selectedIndex = selectedBucketIndex,
                        currentWeekBarLabel = txt("Act.", "Now", "Act.", appLanguage),
                        onSelectBucket = { idx -> selectedBucketIndex = idx },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(196.dp)
                            .testTag("weekly_study_bar_chart")
                    )

                    if (selectedBucket != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selectedBucket.isCurrentWeek) {
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weekly_chart_tooltip")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (selectedBucketIndex > 0) {
                                                selectedBucketIndex--
                                            }
                                        },
                                        enabled = selectedBucketIndex > 0,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("weekly_chart_prev_week")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = txt("Semaine précédente", "Previous week", "Semana anterior", appLanguage)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = selectedBucket.rangeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("weekly_tooltip_range_label")
                                        )
                                        Text(
                                            text = if (selectedBucket.count <= 1) {
                                                txt(
                                                    "${selectedBucket.count} matière étudiée",
                                                    "${selectedBucket.count} material studied",
                                                    "${selectedBucket.count} material estudiado",
                                                    appLanguage
                                                )
                                            } else {
                                                txt(
                                                    "${selectedBucket.count} matières étudiées",
                                                    "${selectedBucket.count} materials studied",
                                                    "${selectedBucket.count} materiales estudiados",
                                                    appLanguage
                                                )
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (selectedBucket.isCurrentWeek) {
                                                MaterialTheme.colorScheme.tertiary
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.testTag("weekly_tooltip_count")
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            if (selectedBucketIndex < summary.buckets.lastIndex) {
                                                selectedBucketIndex++
                                            }
                                        },
                                        enabled = selectedBucketIndex < summary.buckets.lastIndex,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("weekly_chart_next_week")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = txt("Semaine suivante", "Next week", "Semana siguiente", appLanguage)
                                        )
                                    }
                                }

                                if (selectedBucket.materialLabels.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                    selectedBucket.materialLabels.take(3).forEach { label ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = StudyContentLocalization.translateMaterials(label, appLanguage),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (selectedBucket.materialLabels.size > 3) {
                                        val extraCount = selectedBucket.materialLabels.size - 3
                                        Text(
                                            text = txt(
                                                "+ $extraCount autre(s) matière(s)",
                                                "+ $extraCount more material(s)",
                                                "+ $extraCount material(es) más",
                                                appLanguage
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (summary.totalAllTimeStudied == 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weekly_chart_empty_tip")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TipsAndUpdates,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = txt(
                                        "Complétez vos séances hebdomadaires de Culte ou d'Étude pour suivre votre régularité chaque semaine.",
                                        "Complete your weekly Worship or Study sessions to track your weekly study consistency.",
                                        "Completa tus sesiones semanales de Adoración o Estudio para seguir tu constancia semanal.",
                                        appLanguage
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else if (summary.currentWeeklyStreak >= 2) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = txt(
                                        "Belle régularité : ${summary.currentWeeklyStreak} semaines consécutives d'étude active !",
                                        "Great consistency: ${summary.currentWeeklyStreak} consecutive weeks of active study!",
                                        "¡Excelente constancia: ${summary.currentWeeklyStreak} semanas consecutivas de estudio activo!",
                                        appLanguage
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyColumnsBarChartCanvas(
    buckets: List<WeeklyStudyBucket>,
    averagePerWeek: Float,
    selectedIndex: Int,
    currentWeekBarLabel: String,
    onSelectBucket: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "weekly_bar_chart_rise"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
    val axisLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    val maxBucketCount = buckets.maxOfOrNull { it.count } ?: 0
    val yAxisMax = when {
        maxBucketCount <= 4 -> 4
        else -> ((ceil(maxBucketCount / 2.0)).toInt() * 2).coerceAtLeast(4)
    }

    val yAxisStyle = TextStyle(
        color = axisLabelColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium
    )
    val xAxisStyle = TextStyle(
        color = axisLabelColor,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.SemiBold
    )
    val barValueStyle = TextStyle(
        color = onSurfaceColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold
    )

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(buckets) {
                    detectTapGestures { tapOffset ->
                        if (buckets.isEmpty()) return@detectTapGestures
                        val leftPad = 32.dp.toPx()
                        val rightPad = 12.dp.toPx()
                        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                        val relX = (tapOffset.x - leftPad).coerceIn(0f, chartW - 1f)
                        val slotW = chartW / buckets.size
                        val tapped = (relX / slotW).toInt().coerceIn(0, buckets.lastIndex)
                        onSelectBucket(tapped)
                    }
                }
        ) {
            if (buckets.isEmpty()) return@Canvas

            val leftPad = 30.dp.toPx()
            val rightPad = 10.dp.toPx()
            val topPad = 20.dp.toPx()
            val bottomPad = 28.dp.toPx()

            val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val bottomY = topPad + chartHeight

            // Grille horizontale pointillée & graduations Y (0, mid, max)
            val yTicks = listOf(0, yAxisMax / 2, yAxisMax).distinct()
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            yTicks.forEach { tick ->
                val ratio = tick.toFloat() / yAxisMax.toFloat()
                val y = bottomY - (ratio * chartHeight)
                drawLine(
                    color = if (tick == 0) gridColor else gridColor.copy(alpha = 0.65f),
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + chartWidth, y),
                    strokeWidth = if (tick == 0) 1.5.dp.toPx() else 1.dp.toPx(),
                    pathEffect = if (tick == 0) null else dashEffect
                )
                val tickText = textMeasurer.measure(tick.toString(), style = yAxisStyle)
                drawText(
                    textLayoutResult = tickText,
                    topLeft = Offset(
                        x = (leftPad - tickText.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                        y = (y - tickText.size.height / 2f).coerceIn(0f, size.height - tickText.size.height)
                    )
                )
            }

            // Colonnes hebdomadaires
            val slotWidth = chartWidth / buckets.size
            val barWidth = (slotWidth * 0.56f).coerceIn(10.dp.toPx(), 36.dp.toPx())
            val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

            buckets.forEachIndexed { index, bucket ->
                val centerX = leftPad + slotWidth * (index + 0.5f)
                val barLeft = centerX - (barWidth / 2f)
                val isSelected = index == selectedIndex

                val rawRatio = (bucket.count.toFloat() / yAxisMax.toFloat()).coerceIn(0f, 1f)
                val barHeight = if (bucket.count > 0) {
                    (rawRatio * chartHeight * animProgress).coerceAtLeast(6.dp.toPx())
                } else {
                    4.dp.toPx()
                }
                val barTop = bottomY - barHeight

                val barColor = when {
                    bucket.count == 0 -> emptyBarColor
                    bucket.isCurrentWeek -> tertiaryColor
                    else -> primaryColor
                }

                if (isSelected) {
                    drawRoundRect(
                        color = barColor.copy(alpha = 0.16f),
                        topLeft = Offset(centerX - (slotWidth * 0.42f), topPad),
                        size = Size(slotWidth * 0.84f, chartHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(barLeft, barTop),
                    size = Size(barWidth, barHeight),
                    cornerRadius = corner
                )

                if (isSelected) {
                    drawRoundRect(
                        color = onSurfaceColor.copy(alpha = 0.65f),
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barWidth, barHeight),
                        cornerRadius = corner,
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }

                // Valeur numérique au-dessus des barres actives
                if (bucket.count > 0) {
                    val valueLayout = textMeasurer.measure(
                        text = bucket.count.toString(),
                        style = barValueStyle.copy(
                            color = if (isSelected) barColor else onSurfaceColor
                        )
                    )
                    drawText(
                        textLayoutResult = valueLayout,
                        topLeft = Offset(
                            x = centerX - (valueLayout.size.width / 2f),
                            y = (barTop - valueLayout.size.height - 2.dp.toPx()).coerceAtLeast(0f)
                        )
                    )
                }

                // Étiquette axe X (toutes les 2 semaines si 12 sem. sur écran étroit pour éviter tout chevauchement)
                val showXLabel = when {
                    buckets.size <= 8 -> true
                    chartWidth >= 420.dp.toPx() -> true
                    else -> index % 2 == 0 || index == buckets.lastIndex
                }
                if (showXLabel) {
                    val xLabel = if (bucket.isCurrentWeek) currentWeekBarLabel else bucket.shortLabel
                    val xLayout = textMeasurer.measure(
                        text = xLabel,
                        style = xAxisStyle.copy(
                            color = if (isSelected) primaryColor else axisLabelColor,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                        )
                    )
                    drawText(
                        textLayoutResult = xLayout,
                        topLeft = Offset(
                            x = (centerX - xLayout.size.width / 2f).coerceIn(
                                leftPad,
                                (size.width - xLayout.size.width).coerceAtLeast(leftPad)
                            ),
                            y = bottomY + 6.dp.toPx()
                        )
                    )
                }
            }

            // Ligne de référence horizontale : moyenne hebdomadaire
            if (averagePerWeek > 0f) {
                val avgRatio = (averagePerWeek / yAxisMax.toFloat()).coerceIn(0f, 1f)
                val avgY = bottomY - (avgRatio * chartHeight)
                drawLine(
                    color = secondaryColor,
                    start = Offset(leftPad, avgY),
                    end = Offset(leftPad + chartWidth, avgY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            }
        }
    }
}

@Composable
private fun RegularityMetricPill(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChartLegendDot(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
