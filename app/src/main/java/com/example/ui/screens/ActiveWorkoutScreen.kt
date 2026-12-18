package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.catalog.ExerciseCatalog
import com.example.model.BodyProfile
import com.example.model.Equipment
import com.example.model.ExerciseDefinition
import com.example.ui.components.ThreeDBodyViewport
import com.example.ui.theme.TabularMetricStyle
import com.example.viewmodel.ActiveWorkoutSessionState
import kotlin.math.roundToInt

@Composable
fun ActiveWorkoutScreen(
    session: ActiveWorkoutSessionState,
    bodyProfile: BodyProfile,
    activeEquipment: Set<Equipment>,
    isArabic: Boolean,
    onSelectExerciseIndex: (Int) -> Unit,
    onUpdateWeight: (Int, Int, Float) -> Unit,
    onUpdateReps: (Int, Int, Int) -> Unit,
    onToggleSetCompleted: (Int, Int) -> Unit,
    onAddSet: (Int) -> Unit,
    onAdjustRest: (Int) -> Unit,
    onSkipRest: () -> Unit,
    onSwapExercise: (Int, ExerciseDefinition) -> Unit,
    onFinishWorkout: () -> Unit,
    onDismissSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var show3dPreview by remember { mutableStateOf(true) }
    var showSwapDialog by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    BackHandler {
        if (session.justFinishedSummary != null) {
            onDismissSession()
        } else {
            showDiscardConfirm = true
        }
    }

    // Post-workout summary view
    session.justFinishedSummary?.let { summary ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = if (isArabic) "أتممت الجلسة بنجاح" else "Session Complete",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = summary.dayTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryMetric(
                        label = if (isArabic) "الحجم الكلي" else "Volume",
                        value = "${summary.totalVolumeKg.roundToInt()} kg"
                    )
                    SummaryMetric(
                        label = if (isArabic) "المجموعات" else "Sets",
                        value = "${summary.completedSets}"
                    )
                    SummaryMetric(
                        label = if (isArabic) "أرقام قياسية" else "PRs",
                        value = "${summary.prsAchieved}"
                    )
                    SummaryMetric(
                        label = if (isArabic) "المدة" else "Duration",
                        value = formatClock(summary.durationSeconds)
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onDismissSession,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("finish_summary_done_button")
            ) {
                Text(if (isArabic) "العودة للبرنامج" else "Back to Plans")
            }
        }
        return
    }

    val currentEx = session.currentExercise ?: return
    val volumeDelta = session.totalVolumeKg - session.previousSessionVolumeKg

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Momentum Bar (high-contrast tabular metrics, zero bloat)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showDiscardConfirm = true }) {
                        Icon(Icons.Filled.Close, contentDescription = if (isArabic) "إنهاء" else "Close")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatClock(session.elapsedSeconds),
                            style = TabularMetricStyle.copy(fontSize = 20.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${session.completedSetsCount}/${session.totalSetsCount} ${if (isArabic) "مجموعة" else "sets"} • ${session.totalVolumeKg.roundToInt()} kg" +
                                if (session.previousSessionVolumeKg > 0f) {
                                    val sign = if (volumeDelta >= 0f) "+" else ""
                                    " ($sign${volumeDelta.roundToInt()})"
                                } else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (volumeDelta >= 0f && session.totalVolumeKg > 0f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onFinishWorkout,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("finish_workout_button")
                    ) {
                        Text(if (isArabic) "إنهاء" else "Finish")
                    }
                }
                Spacer(Modifier.height(6.dp))
                val progress = if (session.totalSetsCount > 0) {
                    session.completedSetsCount.toFloat() / session.totalSetsCount.toFloat()
                } else 0f
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        // Sticky Rest Countdown Bar (auto-appears when a set is logged)
        AnimatedVisibility(visible = session.isRestActive) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rest_timer_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Column {
                            Text(
                                text = if (isArabic) "وقت الراحة" else "REST",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = formatClock(session.restRemainingSeconds),
                                style = TabularMetricStyle.copy(fontSize = 26.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { onAdjustRest(-15) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("-15s", style = TabularMetricStyle.copy(fontSize = 12.sp))
                        }
                        OutlinedButton(
                            onClick = { onAdjustRest(30) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("+30s", style = TabularMetricStyle.copy(fontSize = 12.sp))
                        }
                        Button(
                            onClick = onSkipRest,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("skip_rest_button")
                        ) {
                            Icon(Icons.Filled.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(if (isArabic) "تخطي" else "Skip")
                        }
                    }
                }
            }
        }

        // Exercise Stepper Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            session.exercises.forEachIndexed { idx, exState ->
                val doneSets = exState.sets.count { it.completed }
                val allDone = doneSets == exState.sets.size
                val selected = idx == session.currentExerciseIndex
                FilterChip(
                    selected = selected,
                    onClick = { onSelectExerciseIndex(idx) },
                    label = {
                        Text("${idx + 1}. ${exState.exercise.name(isArabic)} ($doneSets/${exState.sets.size})")
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                        containerColor = if (allDone) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
                    )
                )
            }
        }

        // Main Scrollable Active Exercise Sheet
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Exercise Header + Quick Swap + Collapsible 3D Form Preview
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentEx.exercise.name(isArabic),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "${currentEx.exercise.targetMuscle.label(isArabic)} • ${currentEx.exercise.equipmentRequired.label(isArabic)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { showSwapDialog = true },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("active_swap_button")
                                ) {
                                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isArabic) "بديل" else "Swap", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { show3dPreview = !show3dPreview }) {
                                    Icon(
                                        if (show3dPreview) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = if (isArabic) "إظهار/إخفاء المجسم" else "Toggle 3D preview"
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = show3dPreview) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ThreeDBodyViewport(
                                    bodyProfile = bodyProfile,
                                    activeExercise = currentEx.exercise,
                                    isArabic = isArabic,
                                    compactMode = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(232.dp)
                                )
                                Text(
                                    text = currentEx.exercise.formCues(isArabic).firstOrNull().orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Set Rows
            itemsIndexed(currentEx.sets, key = { idx, _ -> "${currentEx.exercise.id}_set_$idx" }) { setIdx, setLog ->
                Surface(
                    color = if (setLog.completed) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (setLog.completed) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Set Index + PR badge
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "#${setLog.setIndex}",
                                style = TabularMetricStyle.copy(fontSize = 16.sp),
                                color = if (setLog.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (setLog.isPr) {
                                Text(
                                    text = "PR!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Weight Stepper
                        if (currentEx.exercise.equipmentRequired != Equipment.BODYWEIGHT) {
                            StepperMetricControl(
                                label = if (isArabic) "كجم" else "KG",
                                valueText = if (setLog.weightKg % 1f == 0f) "${setLog.weightKg.toInt()}" else "${setLog.weightKg}",
                                onMinus = { onUpdateWeight(session.currentExerciseIndex, setIdx, -2.5f) },
                                onPlus = { onUpdateWeight(session.currentExerciseIndex, setIdx, 2.5f) }
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (isArabic) "المقاومة" else "LOAD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(if (isArabic) "وزن الجسم" else "BW", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        // Reps Stepper
                        StepperMetricControl(
                            label = if (isArabic) "عدّات" else "REPS",
                            valueText = "${setLog.reps}",
                            onMinus = { onUpdateReps(session.currentExerciseIndex, setIdx, -1) },
                            onPlus = { onUpdateReps(session.currentExerciseIndex, setIdx, 1) }
                        )

                        // Complete Set Button (>= 48.dp touch target)
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleSetCompleted(session.currentExerciseIndex, setIdx)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (setLog.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (setLog.completed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("complete_set_${session.currentExerciseIndex}_$setIdx")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = if (isArabic) "إتمام المجموعة" else "Complete set",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { onAddSet(session.currentExerciseIndex) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "إضافة مجموعة" else "Add Set")
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showSwapDialog) {
        val candidates = ExerciseCatalog.all.filter {
            it.id != currentEx.exercise.id &&
                it.equipmentRequired in activeEquipment &&
                (it.targetMuscle == currentEx.exercise.targetMuscle || it.id in currentEx.exercise.swapAlternatives)
        }
        AlertDialog(
            onDismissRequest = { showSwapDialog = false },
            title = { Text(if (isArabic) "تبديل سريع بمعداتك المتاحة" else "Quick Equipment-Matched Swap") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (candidates.isEmpty()) {
                        Text(if (isArabic) "لا توجد بدائل أخرى بالمعدات المحددة." else "No other alternatives match current equipment.")
                    } else {
                        candidates.take(5).forEach { alt ->
                            Surface(
                                onClick = {
                                    onSwapExercise(session.currentExerciseIndex, alt)
                                    showSwapDialog = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(alt.name(isArabic), style = MaterialTheme.typography.titleSmall)
                                        Text(alt.equipmentRequired.label(isArabic), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Icon(Icons.Outlined.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSwapDialog = false }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            }
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text(if (isArabic) "إنهاء الجلسة الحالية؟" else "Leave Active Workout?") },
            text = {
                Text(
                    if (isArabic) "يمكنك حفظ ما أنجزته الآن أو الخروج بدون حفظ."
                    else "Save completed sets to your log, or discard this session."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showDiscardConfirm = false
                    onFinishWorkout()
                }) {
                    Text(if (isArabic) "حفظ وإنهاء" else "Save & Finish")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    onDismissSession()
                }) {
                    Text(if (isArabic) "خروج بدون حفظ" else "Discard")
                }
            }
        )
    }
}

@Composable
private fun StepperMetricControl(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinus) {
                Text("-", style = TabularMetricStyle.copy(fontSize = 18.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = valueText,
                style = TabularMetricStyle.copy(fontSize = 17.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onPlus) {
                Text("+", style = TabularMetricStyle.copy(fontSize = 18.sp), color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun SummaryMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = TabularMetricStyle.copy(fontSize = 18.sp),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatClock(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}
