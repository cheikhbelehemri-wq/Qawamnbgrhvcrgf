package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.ValidatorStatus
import com.example.catalog.ExerciseCatalog
import com.example.data.local.UserSettingsState
import com.example.model.Equipment
import com.example.model.MuscleGroup
import com.example.model.PlanDay
import com.example.model.PlanGoal
import com.example.model.WorkoutPlan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TabularMetricStyle
import com.example.viewmodel.AiPlannerUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiPlannerScreen(
    plannerState: AiPlannerUiState,
    settings: UserSettingsState,
    activeEquipment: Set<Equipment>,
    isHomeMode: Boolean,
    isArabic: Boolean,
    onUpdateGoal: (PlanGoal) -> Unit,
    onUpdateDays: (Int) -> Unit,
    onToggleFocusMuscle: (MuscleGroup) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCustomizer: () -> Unit,
    onGenerateWithByoApi: () -> Unit,
    onGenerateOfflineSmart: () -> Unit,
    onStartDay: (WorkoutPlan, PlanDay) -> Unit,
    modifier: Modifier = Modifier
) {
    val eligibleExercisesCount = ExerciseCatalog.all.count { it.equipmentRequired in activeEquipment }
    val hasKey = settings.apiKey.isNotBlank()
    var terminalExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isArabic) "مصمم الخطط التدريبية" else "Custom Routine Builder",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = if (isArabic) {
                        "تُمرَّر قدراتك البدنية وقائمة معداتك المتاحة وكتالوج التمارين المعتمد بصيغة JSON صارمة مع التحقق الفوري."
                    } else {
                        "Sends your strength baseline, equipment whitelist, and verified catalog with strict JSON schema validation."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // API Key Status Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (hasKey) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = if (hasKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text(
                                text = if (hasKey) {
                                    if (isArabic) "مفتاح الربط محفوظ محلياً (${settings.provider.labelAr})" else "Local Key Active (${settings.provider.labelEn})"
                                } else {
                                    if (isArabic) "لم يتم ضبط مفتاح الربط" else "No API Key Configured"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (hasKey) {
                                    if (isArabic) "النموذج: ${settings.effectiveModel}" else "Model: ${settings.effectiveModel}"
                                } else {
                                    if (isArabic) "أضف مفتاحك من الإعدادات أو أنشئ خطة معايرة محلياً" else "Add your key in Settings or build a local calibrated plan"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_api_settings_button")
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isArabic) "الإعدادات" else "Settings")
                    }
                }
            }
        }

        // Capacity & Equipment Whitelist Badges
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isArabic) {
                                "البيئة النشطة (${if (isHomeMode) "منزلي" else "نادي"}): ${activeEquipment.size} معدات • $eligibleExercisesCount تمرين مؤهل"
                            } else {
                                "Active Whitelist (${if (isHomeMode) "Home" else "Gym"}): ${activeEquipment.size} gear items • $eligibleExercisesCount eligible exercises"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val cap = settings.capacity
                        Text(
                            text = if (isArabic) {
                                "القدرة المسجلة: ضغط ${cap.maxPushUps} • صدر ${cap.maxBenchKg.roundToInt()}كجم • قرفصاء ${cap.maxSquatKg.roundToInt()}كجم"
                            } else {
                                "Baseline: ${cap.maxPushUps} push-ups • Bench ${cap.maxBenchKg.roundToInt()}kg • Squat ${cap.maxSquatKg.roundToInt()}kg"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onOpenCustomizer,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(if (isArabic) "تعديل القدرات" else "Edit Capacity", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Parameters Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(if (isArabic) "1. الهدف التدريبي" else "1. Training Goal", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlanGoal.entries.forEach { goal ->
                            FilterChip(
                                selected = plannerState.goal == goal,
                                onClick = { onUpdateGoal(goal) },
                                label = { Text(if (isArabic) goal.labelAr else goal.labelEn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isArabic) "2. أيام التدريب أسبوعياً" else "2. Training Days / Week", style = MaterialTheme.typography.titleSmall)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = { onUpdateDays(plannerState.daysPerWeek - 1) },
                                enabled = plannerState.daysPerWeek > 2
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = if (isArabic) "إنقاص" else "Decrease")
                            }
                            Text(
                                text = "${plannerState.daysPerWeek}",
                                style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = { onUpdateDays(plannerState.daysPerWeek + 1) },
                                enabled = plannerState.daysPerWeek < 6
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = if (isArabic) "زيادة" else "Increase")
                            }
                        }
                    }

                    Text(if (isArabic) "3. عضلات التركيز" else "3. Focus Muscle Groups", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MuscleGroup.entries.forEach { muscle ->
                            val selected = muscle in plannerState.focusMuscles
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleFocusMuscle(muscle) },
                                label = { Text(muscle.label(isArabic)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onGenerateWithByoApi,
                            enabled = !plannerState.isGenerating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("generate_byo_ai_button")
                        ) {
                            if (plannerState.isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(if (isArabic) "جاري البناء والتحقق الصارم..." else "Generating & Validating JSON...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (isArabic) "توليد خطة عبر واجهة الربط" else "Generate via Connected API")
                            }
                        }

                        OutlinedButton(
                            onClick = onGenerateOfflineSmart,
                            enabled = !plannerState.isGenerating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("generate_offline_plan_button")
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isArabic) "بناء خطة معايرة محلياً (بدون اتصال)" else "Build Calibrated Plan Locally")
                        }
                    }
                }
            }
        }

        // Collapsible AI Terminal / Schema Inspector Drawer
        item {
            val trace = plannerState.trace
            val statusColor = when (trace.validatorStatus) {
                ValidatorStatus.PASSED -> MaterialTheme.colorScheme.primary
                ValidatorStatus.REPAIRED -> MaterialTheme.colorScheme.secondary
                ValidatorStatus.FAILED_SAFE_FALLBACK -> MaterialTheme.colorScheme.tertiary
                ValidatorStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_terminal_inspector")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Terminal, contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    text = if (isArabic) "وحدة فحص البنية والاستجابة (Terminal)" else "AI Pipeline & Schema Inspector",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${trace.validatorStatus.code} • ${if (isArabic) trace.validatorStatus.labelAr else trace.validatorStatus.labelEn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor
                                )
                            }
                        }
                        IconButton(
                            onClick = { terminalExpanded = !terminalExpanded },
                            modifier = Modifier.testTag("toggle_ai_terminal_button")
                        ) {
                            Icon(
                                imageVector = if (terminalExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (isArabic) "فتح/إغلاق الفحص" else "Toggle inspector"
                            )
                        }
                    }

                    AnimatedVisibility(visible = terminalExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (trace.validatorSummaryEn.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isArabic) trace.validatorSummaryAr else trace.validatorSummaryEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = statusColor,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            Text(
                                text = if (isArabic) "1. الحمولة المرسلة وقفل اللغة والكتالوج:" else "1. Outgoing Payload & Language/Catalog Lock:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TerminalLogBox(
                                content = trace.outgoingPayloadPreview.ifBlank {
                                    if (isArabic) "// لم يُنفَّذ طلب بعد. اضغط توليد لعرض الحمولة الصادرة وقفل اللغة." else "// No dispatch yet. Generate a plan to inspect outgoing payload & language lock."
                                }
                            )

                            Text(
                                text = if (isArabic) "2. سجل الاستجابة الخام والتحقق:" else "2. Raw AI Response & Validator Log:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TerminalLogBox(
                                content = trace.rawResponseLog.ifBlank {
                                    if (isArabic) "// في انتظار الاستجابة الخام..." else "// Awaiting raw response..."
                                }
                            )
                        }
                    }
                }
            }
        }

        // Error Banner
        val errorMsg = if (isArabic) plannerState.errorAr else plannerState.errorEn
        if (errorMsg != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Generated Plan Output
        plannerState.generatedPlan?.let { plan ->
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generated_plan_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(plan.title(isArabic), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        val notice = if (isArabic) plannerState.sanitizationNoticeAr else plannerState.sanitizationNoticeEn
                        if (notice != null) {
                            Text(notice, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }

                        plan.days.forEach { day ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(day.title(isArabic), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        Button(
                                            onClick = { onStartDay(plan, day) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isArabic) "ابدأ" else "Start")
                                        }
                                    }
                                    day.exercises.forEach { entry ->
                                        val ex = ExerciseCatalog.getById(entry.exerciseId) ?: return@forEach
                                        Text(
                                            text = "• ${ex.name(isArabic)} — ${entry.sets}×${entry.targetReps} (${ex.equipmentRequired.label(isArabic)})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable
private fun TerminalLogBox(content: String) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = content,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(10.dp)
        )
    }
}
