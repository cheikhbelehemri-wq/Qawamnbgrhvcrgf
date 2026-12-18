package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.model.PlanGoal
import com.example.model.UserCapacityProfile
import com.example.ui.theme.TabularMetricStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlanCustomizerSheet(
    initialGoal: PlanGoal,
    initialCapacity: UserCapacityProfile,
    activeEquipment: Set<Equipment>,
    hasApiKey: Boolean,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onInspectExercise: (ExerciseDefinition) -> Unit,
    onBuildWithAi: (UserCapacityProfile, PlanGoal) -> Unit,
    onBuildLocalCalibrated: (UserCapacityProfile, PlanGoal) -> Unit
) {
    var goal by remember(initialGoal) { mutableStateOf(initialGoal) }
    var maxPushUps by remember(initialCapacity) { mutableIntStateOf(initialCapacity.maxPushUps) }
    var maxBenchKg by remember(initialCapacity) { mutableFloatStateOf(initialCapacity.maxBenchKg) }
    var maxSquatKg by remember(initialCapacity) { mutableFloatStateOf(initialCapacity.maxSquatKg) }
    var maxRowKg by remember(initialCapacity) { mutableFloatStateOf(initialCapacity.maxRowKg) }
    var availableDays by remember(initialCapacity) { mutableIntStateOf(initialCapacity.availableDays) }
    var sorenessOrLimits by remember(initialCapacity) { mutableStateOf(initialCapacity.sorenessOrLimits) }
    var showFullCatalog by remember { mutableStateOf(false) }

    fun currentCapacity(): UserCapacityProfile = UserCapacityProfile(
        maxPushUps = maxPushUps,
        maxBenchKg = maxBenchKg,
        maxSquatKg = maxSquatKg,
        maxRowKg = maxRowKg,
        availableDays = availableDays,
        sorenessOrLimits = sorenessOrLimits
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isArabic) "تخصيص الخطة حسب مستواك" else "Customize Plan to Your Capacity",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = if (isArabic) {
                    "أدخل أقصى قدراتك الحالية وأي إجهاد أو قيود في المفاصل لضبط الأوزان والتكرارات من الكتالوج المعتمد."
                } else {
                    "Enter your real strength baseline, weekly days, and soreness limits to calibrate exercises from the verified catalog."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Goal selector
            Text(if (isArabic) "الهدف التدريبي" else "Goal", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlanGoal.entries.forEach { g ->
                    FilterChip(
                        selected = goal == g,
                        onClick = { goal = g },
                        label = { Text(if (isArabic) g.labelAr else g.labelEn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            // Capacity Inputs Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isArabic) "القدرة البدنية الفعلية" else "Current Capacity Baseline",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    CapacityStepperRow(
                        label = if (isArabic) "أقصى تكرارات ضغط متواصلة" else "Max Push-Ups",
                        valueText = "$maxPushUps",
                        onMinus = { maxPushUps = (maxPushUps - 2).coerceAtLeast(1) },
                        onPlus = { maxPushUps = (maxPushUps + 2).coerceAtMost(100) }
                    )
                    CapacityStepperRow(
                        label = if (isArabic) "أقصى وزن دفع صدر (كجم)" else "Bench Press Load (kg)",
                        valueText = "${maxBenchKg.roundToInt()} كجم",
                        onMinus = { maxBenchKg = (maxBenchKg - 5f).coerceAtLeast(10f) },
                        onPlus = { maxBenchKg = (maxBenchKg + 5f).coerceAtMost(240f) }
                    )
                    CapacityStepperRow(
                        label = if (isArabic) "أقصى وزن قرفصاء (كجم)" else "Squat Load (kg)",
                        valueText = "${maxSquatKg.roundToInt()} كجم",
                        onMinus = { maxSquatKg = (maxSquatKg - 5f).coerceAtLeast(15f) },
                        onPlus = { maxSquatKg = (maxSquatKg + 5f).coerceAtMost(300f) }
                    )
                    CapacityStepperRow(
                        label = if (isArabic) "أقصى وزن سحب ظهر (كجم)" else "Row Load (kg)",
                        valueText = "${maxRowKg.roundToInt()} كجم",
                        onMinus = { maxRowKg = (maxRowKg - 5f).coerceAtLeast(10f) },
                        onPlus = { maxRowKg = (maxRowKg + 5f).coerceAtMost(220f) }
                    )
                    CapacityStepperRow(
                        label = if (isArabic) "الأيام المتاحة أسبوعياً" else "Available Days / Week",
                        valueText = "$availableDays",
                        onMinus = { availableDays = (availableDays - 1).coerceAtLeast(2) },
                        onPlus = { availableDays = (availableDays + 1).coerceAtMost(6) }
                    )

                    OutlinedTextField(
                        value = sorenessOrLimits,
                        onValueChange = { sorenessOrLimits = it },
                        label = { Text(if (isArabic) "إجهاد أو قيود مفاصل (اختياري)" else "Soreness or Joint Limits (optional)") },
                        placeholder = { Text(if (isArabic) "مثال: إجهاد في الركبة أو أسفل الظهر" else "e.g., knee soreness, lower back") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customizer_soreness_input")
                    )
                }
            }

            // Verified Exercise Catalog Preview inside Customizer
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "كتالوج التمارين المعتمد (${ExerciseCatalog.all.size})" else "Verified Exercise Catalog (${ExerciseCatalog.all.size})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        OutlinedButton(
                            onClick = { showFullCatalog = !showFullCatalog },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(if (showFullCatalog) (if (isArabic) "إخفاء" else "Hide") else (if (isArabic) "استعراض" else "Browse"))
                        }
                    }
                    val previewList = if (showFullCatalog) ExerciseCatalog.all else ExerciseCatalog.all.take(4)
                    previewList.forEach { ex ->
                        val available = ex.equipmentRequired in activeEquipment
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.name(isArabic),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${ex.targetMuscle.label(isArabic)} • ${ex.equipmentRequired.label(isArabic)}" +
                                        if (!available) (if (isArabic) " (غير متوفر)" else " (Unavailable)") else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (available) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.tertiary
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    onInspectExercise(ex)
                                    onDismiss()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("3D", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Build Actions
            Button(
                onClick = {
                    onBuildWithAi(currentCapacity(), goal)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("customizer_build_ai_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (hasApiKey) {
                        if (isArabic) "إرسال لمصمم الخطط الذكي وبناء الخطة" else "Send to AI Planner & Build"
                    } else {
                        if (isArabic) "فتح مصمم الخطط مع هذه القياسات" else "Open Planner with These Metrics"
                    }
                )
            }

            OutlinedButton(
                onClick = {
                    onBuildLocalCalibrated(currentCapacity(), goal)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("customizer_build_local_button")
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isArabic) "بناء خطة معايرة محلياً فوراً" else "Build Calibrated Plan Locally Now")
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun CapacityStepperRow(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinus) {
                Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Text(
                text = valueText,
                style = TabularMetricStyle,
                color = MaterialTheme.colorScheme.primary
            )
            IconButton(onClick = onPlus) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}
