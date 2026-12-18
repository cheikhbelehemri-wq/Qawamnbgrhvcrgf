package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.catalog.ExerciseCatalog
import com.example.model.Equipment
import com.example.model.ExerciseDefinition
import com.example.model.PlanDay
import com.example.model.PlanGoal
import com.example.model.WorkoutPlan
import com.example.model.WorkoutSummaryRecord
import com.example.ui.theme.TabularMetricStyle
import kotlin.math.roundToInt

@Composable
fun PlansScreen(
    readyMadePlans: List<WorkoutPlan>,
    savedAiPlans: List<WorkoutPlan>,
    activeEquipment: Set<Equipment>,
    isHomeMode: Boolean,
    planSwaps: Map<String, String>,
    history: List<WorkoutSummaryRecord>,
    isArabic: Boolean,
    onSwapExercise: (String, String, String) -> Unit,
    onStartDay: (WorkoutPlan, PlanDay) -> Unit,
    onInspectExercise: (ExerciseDefinition) -> Unit,
    onDeleteSavedPlan: (String) -> Unit,
    onOpenCustomizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGoal by remember { mutableStateOf<PlanGoal?>(null) }
    var homeOnlyFilter by remember { mutableStateOf(false) }

    val combinedPlans = remember(savedAiPlans, readyMadePlans, selectedGoal, homeOnlyFilter, isHomeMode) {
        (savedAiPlans + readyMadePlans).filter { plan ->
            (selectedGoal == null || plan.goal == selectedGoal) &&
                (!homeOnlyFilter || plan.isHomeFriendly)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Plan Customizer Banner
        item {
            Surface(
                onClick = onOpenCustomizer,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plans_customizer_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (isArabic) "لم تناسبك الخطط؟ قم بتغيير خطتك" else "Plans don't fit? Customize your plan",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isArabic) {
                                "أدخل قدراتك الفعلية واستعرض الكتالوج لتفصيل برنامج مخصص"
                            } else {
                                "Enter your real strength capacity & browse catalog to tailor your plan"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onOpenCustomizer,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("open_plan_customizer_button")
                    ) {
                        Text(if (isArabic) "تخصيص" else "Customize")
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isArabic) "الخطط الجاهزة والمحفوظة" else "Ready-Made & Saved Plans",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = if (isArabic) {
                        "تتكيّف الخطط تلقائياً مع معداتك الحالية مع تبديل فوري بضغطة واحدة."
                    } else {
                        "Plans automatically check against your active gear with 1-tap swaps."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedGoal == null,
                        onClick = { selectedGoal = null },
                        label = { Text(if (isArabic) "الكل" else "All Goals") }
                    )
                    PlanGoal.entries.forEach { goal ->
                        FilterChip(
                            selected = selectedGoal == goal,
                            onClick = { selectedGoal = if (selectedGoal == goal) null else goal },
                            label = { Text(if (isArabic) goal.labelAr else goal.labelEn) }
                        )
                    }
                    FilterChip(
                        selected = homeOnlyFilter,
                        onClick = { homeOnlyFilter = !homeOnlyFilter },
                        label = { Text(if (isArabic) "مناسب للمنزل" else "Home-Friendly") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary
                        )
                    )
                }
            }
        }

        items(combinedPlans, key = { it.id }) { plan ->
            PlanCard(
                plan = plan,
                activeEquipment = activeEquipment,
                planSwaps = planSwaps,
                isArabic = isArabic,
                onSwapExercise = onSwapExercise,
                onStartDay = onStartDay,
                onInspectExercise = onInspectExercise,
                onDeleteSavedPlan = if (plan.id.startsWith("ai_") || plan.id.startsWith("smart_")) {
                    { onDeleteSavedPlan(plan.id) }
                } else null
            )
        }

        if (history.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isArabic) "سجل التمارين الأخيرة" else "Recent Completed Sessions",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            items(history.take(5), key = { it.id }) { rec ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.dayTitle, style = MaterialTheme.typography.titleSmall)
                            Text(rec.planTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${rec.totalVolumeKg.roundToInt()} kg",
                                style = TabularMetricStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${rec.completedSets} sets • ${rec.durationSeconds / 60}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable
private fun PlanCard(
    plan: WorkoutPlan,
    activeEquipment: Set<Equipment>,
    planSwaps: Map<String, String>,
    isArabic: Boolean,
    onSwapExercise: (String, String, String) -> Unit,
    onStartDay: (WorkoutPlan, PlanDay) -> Unit,
    onInspectExercise: (ExerciseDefinition) -> Unit,
    onDeleteSavedPlan: (() -> Unit)?
) {
    var expanded by remember { mutableStateOf(plan.isAiGenerated) }

    val allEntries = plan.days.flatMap { day ->
        val key = "${plan.id}_${day.dayNumber}"
        day.exercises.map { key to it }
    }
    val missingCount = allEntries.count { (key, entry) ->
        val resolvedId = planSwaps["$key:${entry.exerciseId}"] ?: entry.exerciseId
        val ex = ExerciseCatalog.getById(resolvedId)
        ex != null && ex.equipmentRequired !in activeEquipment
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plan_card_${plan.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (plan.isAiGenerated) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                        Text(plan.title(isArabic), style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isArabic) plan.goal.labelAr else plan.goal.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "• ${if (isArabic) plan.split.labelAr else plan.split.labelEn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${plan.durationMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onDeleteSavedPlan != null) {
                        IconButton(onClick = onDeleteSavedPlan) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = if (isArabic) "حذف الخطة" else "Delete plan",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (isArabic) "توسيع" else "Expand",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Equipment status badge
            Surface(
                color = if (missingCount == 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (missingCount == 0) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = if (missingCount == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (missingCount == 0) {
                            if (isArabic) "جميع التمارين متوافقة مع معداتك (${plan.days.size} أيام)" else "100% compatible with your equipment (${plan.days.size} days)"
                        } else {
                            if (isArabic) "$missingCount تمارين تحتاج لتبديل المعدات (اضغط للتبديل الفوري)" else "$missingCount exercises need gear swap (expand for 1-tap swap)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (missingCount == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    plan.days.forEach { day ->
                        val dayKey = "${plan.id}_${day.dayNumber}"
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = day.title(isArabic),
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = { onStartDay(plan, day) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("start_day_${plan.id}_${day.dayNumber}")
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isArabic) "بدء التمرين" else "Start")
                                    }
                                }

                                day.exercises.forEach { entry ->
                                    val resolvedId = planSwaps["$dayKey:${entry.exerciseId}"] ?: entry.exerciseId
                                    val ex = ExerciseCatalog.getById(resolvedId) ?: return@forEach
                                    val isAvailable = ex.equipmentRequired in activeEquipment
                                    val bestSwap = if (!isAvailable) ExerciseCatalog.findBestSwap(ex.id, activeEquipment) else null

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ex.name(isArabic),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = if (isAvailable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.tertiary
                                            )
                                            Text(
                                                text = "${entry.sets}×${entry.targetReps} • ${ex.equipmentRequired.label(isArabic)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (!isAvailable && bestSwap != null) {
                                                OutlinedButton(
                                                    onClick = { onSwapExercise(dayKey, entry.exerciseId, bestSwap.id) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isArabic) "تبديل" else "Swap",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            } else {
                                                OutlinedButton(
                                                    onClick = { onInspectExercise(ex) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Text("3D", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
