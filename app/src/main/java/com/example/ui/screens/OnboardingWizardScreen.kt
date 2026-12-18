package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.model.BodyBuildPreset
import com.example.model.BodyProfile
import com.example.model.Equipment
import com.example.model.PlanGoal
import com.example.ui.components.EquipmentIllustration
import com.example.ui.components.ThreeDBodyViewport
import com.example.ui.theme.TabularMetricStyle
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingWizardScreen(
    initialGoal: PlanGoal,
    initialBody: BodyProfile,
    isArabic: Boolean,
    onToggleLanguage: () -> Unit,
    onComplete: (PlanGoal, Set<Equipment>, BodyProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableIntStateOf(0) }
    var selectedGoal by remember { mutableStateOf(initialGoal) }
    var selectedEquipment by remember {
        mutableStateOf(
            setOf(
                Equipment.BODYWEIGHT,
                Equipment.BARBELL,
                Equipment.DUMBBELLS,
                Equipment.CABLES,
                Equipment.BENCH,
                Equipment.PULL_UP_BAR
            )
        )
    }
    var heightCm by remember { mutableFloatStateOf(initialBody.heightCm) }
    var weightKg by remember { mutableFloatStateOf(initialBody.weightKg) }
    var muscleFactor by remember { mutableFloatStateOf(initialBody.muscleFactor) }
    var fatFactor by remember { mutableFloatStateOf(initialBody.fatFactor) }
    var liveMorphPreview by remember { mutableStateOf(false) }

    // Live expanding/shrinking 3D morph animation if user is unsure of their exact build
    val morphTransition = rememberInfiniteTransition(label = "onboarding_build_morph")
    val morphPhase by morphTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "morph_phase"
    )
    val morphWave = 0.5f + 0.5f * sin(morphPhase * 2f * PI.toFloat())
    val previewBody = if (liveMorphPreview && step == 2) {
        BodyProfile(
            heightCm = heightCm,
            weightKg = weightKg,
            muscleFactor = 0.25f + morphWave * 0.70f,
            fatFactor = 0.18f + (1f - morphWave) * 0.42f
        )
    } else {
        BodyProfile(heightCm, weightKg, muscleFactor, fatFactor)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Header + Language switch + Progress Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (isArabic) "إعداد قوام 3D" else "Qawam 3D Setup",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isArabic) "الخطوة ${step + 1} من 3" else "Step ${step + 1} of 3",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            OutlinedButton(
                onClick = onToggleLanguage,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(if (isArabic) "English" else "العربية")
            }
        }

        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (step + 1) / 3f },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        Spacer(Modifier.height(14.dp))

        // Step Body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (step) {
                0 -> {
                    Text(
                        text = if (isArabic) "ما هو هدفك التدريبي الأساسي؟" else "What is your primary training goal?",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (isArabic) {
                            "يحدد اختيارك شدة التمارين، عدد التكرارات، وفترات الراحة المناسبة لك."
                        } else {
                            "Your choice calibrates rep ranges, volume, and rest intervals across all plans."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    PlanGoal.entries.forEach { goal ->
                        val isSelected = selectedGoal == goal
                        Surface(
                            onClick = { selectedGoal = goal },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_goal_${goal.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (isArabic) goal.labelAr else goal.labelEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isArabic) goal.subtitleAr else goal.subtitleEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.FitnessCenter,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                1 -> {
                    Text(
                        text = if (isArabic) "اختر المعدات المتاحة لك" else "Pick Your Available Equipment",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (isArabic) {
                            "اضغط على بطاقات المعدات التي تمتلكها أو تتوفر في ناديك ليتم تصفية الخطط تلقائياً."
                        } else {
                            "Tap the visual equipment cards available to you so plans match your exact setup."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Quick Equipment Presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { selectedEquipment = Equipment.entries.toSet() },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(if (isArabic) "نادي متكامل" else "Full Gym", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                selectedEquipment = setOf(
                                    Equipment.BODYWEIGHT,
                                    Equipment.DUMBBELLS,
                                    Equipment.BANDS,
                                    Equipment.PULL_UP_BAR,
                                    Equipment.BENCH
                                )
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(if (isArabic) "منزلي" else "Home Gear", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { selectedEquipment = setOf(Equipment.BODYWEIGHT) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(if (isArabic) "وزن الجسم فقط" else "Bodyweight", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // 2-Column Visual Equipment Cards
                    val itemsList = Equipment.entries
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsList.chunked(2).forEach { rowPair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowPair.forEach { eq ->
                                    val isChecked = eq in selectedEquipment
                                    Surface(
                                        onClick = {
                                            if (eq != Equipment.BODYWEIGHT) {
                                                selectedEquipment = if (isChecked) {
                                                    selectedEquipment - eq
                                                } else {
                                                    selectedEquipment + eq
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isChecked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (isChecked) 1.8.dp else 1.dp,
                                            color = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_equip_${eq.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                EquipmentIllustration(
                                                    equipment = eq,
                                                    accentColor = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    steelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                                    modifier = Modifier
                                                        .size(56.dp)
                                                        .align(Alignment.Center)
                                                )
                                                if (isChecked) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .align(Alignment.TopEnd)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = eq.label(isArabic),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                                if (rowPair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Text(
                        text = if (isArabic) "قياسات الجسم والمجسم التفاعلي" else "Body Measurements & 3D Twin",
                        style = MaterialTheme.typography.headlineSmall
                    )

                    ThreeDBodyViewport(
                        bodyProfile = previewBody,
                        activeExercise = null,
                        isArabic = isArabic,
                        compactMode = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                    )

                    // Live expanding/shrinking preview toggle for users unsure of their build
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (liveMorphPreview) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoMode,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = if (isArabic) "غير متأكد من بنيتك؟" else "Unsure of your build?",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (isArabic) {
                                            "فعّل العرض الحي لتمدد وتقلص المجسم ثم ثبّت الشكل الأقرب لك"
                                        } else {
                                            "Animate body volume live and lock the closest physique"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = liveMorphPreview,
                                onCheckedChange = { enabled ->
                                    if (!enabled && liveMorphPreview) {
                                        muscleFactor = previewBody.muscleFactor
                                        fatFactor = previewBody.fatFactor
                                    }
                                    liveMorphPreview = enabled
                                },
                                modifier = Modifier.testTag("onboarding_live_morph_switch")
                            )
                        }
                    }

                    // Height & Weight Sliders
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isArabic) "الطول" else "Height", style = MaterialTheme.typography.bodyMedium)
                                Text("${heightCm.roundToInt()} سم", style = TabularMetricStyle, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = heightCm,
                                onValueChange = { heightCm = it },
                                valueRange = 150f..210f,
                                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isArabic) "الوزن" else "Weight", style = MaterialTheme.typography.bodyMedium)
                                Text("${weightKg.roundToInt()} كجم", style = TabularMetricStyle, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = weightKg,
                                onValueChange = { weightKg = it },
                                valueRange = 45f..140f,
                                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
                            )

                            Text(
                                text = if (isArabic) "اختر البنية والكتلة العضلية:" else "Muscle & Frame Build:",
                                style = MaterialTheme.typography.labelLarge
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BodyBuildPreset.entries.forEach { preset ->
                                    val selected = !liveMorphPreview &&
                                        kotlin.math.abs(muscleFactor - preset.muscleFactor) < 0.08f &&
                                        kotlin.math.abs(fatFactor - preset.fatFactor) < 0.08f
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            liveMorphPreview = false
                                            muscleFactor = preset.muscleFactor
                                            fatFactor = preset.fatFactor
                                        },
                                        leadingIcon = if (selected) {
                                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        label = { Text(if (isArabic) preset.labelAr else preset.labelEn) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isArabic) "الكتلة العضلية" else "Muscle Volume", style = MaterialTheme.typography.bodyMedium)
                                Text("${(previewBody.muscleFactor * 100).roundToInt()}%", style = TabularMetricStyle, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = previewBody.muscleFactor,
                                onValueChange = {
                                    liveMorphPreview = false
                                    muscleFactor = it
                                },
                                valueRange = 0.2f..1.0f,
                                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Wizard Footer Navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step -= 1 },
                    modifier = Modifier
                        .weight(0.42f)
                        .height(50.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "السابق" else "Back")
                }
            }
            Button(
                onClick = {
                    if (step < 2) {
                        step += 1
                    } else {
                        val finalBody = BodyProfile(
                            heightCm = heightCm,
                            weightKg = weightKg,
                            muscleFactor = previewBody.muscleFactor,
                            fatFactor = previewBody.fatFactor
                        )
                        onComplete(selectedGoal, selectedEquipment, finalBody)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag(if (step < 2) "onboarding_next_button" else "onboarding_finish_button")
            ) {
                Text(
                    text = if (step < 2) {
                        if (isArabic) "التالي" else "Continue"
                    } else {
                        if (isArabic) "اعتماد الملف والبدء" else "Save Profile & Enter"
                    }
                )
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}
