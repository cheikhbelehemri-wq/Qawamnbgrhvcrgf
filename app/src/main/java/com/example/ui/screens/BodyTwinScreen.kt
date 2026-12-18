package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.BodyProfileEntity
import com.example.model.BodyBuildPreset
import com.example.model.BodyProfile
import com.example.model.Equipment
import com.example.model.ExerciseDefinition
import com.example.model.GymProfile
import com.example.ui.components.ThreeDBodyViewport
import com.example.ui.theme.TabularMetricStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BodyTwinScreen(
    bodyEntity: BodyProfileEntity,
    gymProfiles: List<GymProfile>,
    activeGym: GymProfile?,
    activeEquipment: Set<Equipment>,
    selectedExercise: ExerciseDefinition?,
    isArabic: Boolean,
    onUpdateBody: (Float, Float, Float, Float) -> Unit,
    onApplyPreset: (BodyBuildPreset) -> Unit,
    onSelectExercise: (ExerciseDefinition?) -> Unit,
    onSetEnvironmentMode: (Boolean, String?) -> Unit,
    onToggleEquipment: (Equipment) -> Unit,
    onCreateGymProfile: (String, Boolean, Set<Equipment>) -> Unit,
    onDeleteGymProfile: (String) -> Unit,
    onStartQuickExercise: (ExerciseDefinition) -> Unit,
    onOpenArchitectureNotes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bodyProfile = remember(bodyEntity) {
        BodyProfile(
            heightCm = bodyEntity.heightCm,
            weightKg = bodyEntity.weightKg,
            muscleFactor = bodyEntity.muscleFactor,
            fatFactor = bodyEntity.fatFactor
        )
    }

    var showCreateGymDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    ThreeDBodyViewport(
                        bodyProfile = bodyProfile,
                        activeExercise = selectedExercise,
                        isArabic = isArabic,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    Spacer(Modifier.height(10.dp))
                    ExerciseCueBar(
                        selectedExercise = selectedExercise,
                        isArabic = isArabic,
                        onClear = { onSelectExercise(null) },
                        onStartQuick = { selectedExercise?.let(onStartQuickExercise) }
                    )
                }
                LazyColumn(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        BodyCalibrationCard(
                            bodyProfile = bodyProfile,
                            isArabic = isArabic,
                            onUpdateBody = onUpdateBody,
                            onApplyPreset = onApplyPreset,
                            onOpenArchitectureNotes = onOpenArchitectureNotes
                        )
                    }
                    item {
                        EnvironmentEquipmentCard(
                            isHomeMode = bodyEntity.activeModeIsHome,
                            gymProfiles = gymProfiles,
                            activeGym = activeGym,
                            activeEquipment = activeEquipment,
                            isArabic = isArabic,
                            onSetEnvironmentMode = onSetEnvironmentMode,
                            onToggleEquipment = onToggleEquipment,
                            onOpenNewGymDialog = { showCreateGymDialog = true },
                            onDeleteGymProfile = onDeleteGymProfile
                        )
                    }
                    item {
                        CatalogPreviewStrip(
                            selectedExercise = selectedExercise,
                            activeEquipment = activeEquipment,
                            isArabic = isArabic,
                            onSelectExercise = onSelectExercise
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    ThreeDBodyViewport(
                        bodyProfile = bodyProfile,
                        activeExercise = selectedExercise,
                        isArabic = isArabic,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(330.dp)
                    )
                }
                item {
                    ExerciseCueBar(
                        selectedExercise = selectedExercise,
                        isArabic = isArabic,
                        onClear = { onSelectExercise(null) },
                        onStartQuick = { selectedExercise?.let(onStartQuickExercise) }
                    )
                }
                item {
                    CatalogPreviewStrip(
                        selectedExercise = selectedExercise,
                        activeEquipment = activeEquipment,
                        isArabic = isArabic,
                        onSelectExercise = onSelectExercise
                    )
                }
                item {
                    BodyCalibrationCard(
                        bodyProfile = bodyProfile,
                        isArabic = isArabic,
                        onUpdateBody = onUpdateBody,
                        onApplyPreset = onApplyPreset,
                        onOpenArchitectureNotes = onOpenArchitectureNotes
                    )
                }
                item {
                    EnvironmentEquipmentCard(
                        isHomeMode = bodyEntity.activeModeIsHome,
                        gymProfiles = gymProfiles,
                        activeGym = activeGym,
                        activeEquipment = activeEquipment,
                        isArabic = isArabic,
                        onSetEnvironmentMode = onSetEnvironmentMode,
                        onToggleEquipment = onToggleEquipment,
                        onOpenNewGymDialog = { showCreateGymDialog = true },
                        onDeleteGymProfile = onDeleteGymProfile
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showCreateGymDialog) {
        CreateGymProfileDialog(
            isArabic = isArabic,
            onDismiss = { showCreateGymDialog = false },
            onSave = { name, isHome ->
                onCreateGymProfile(name, isHome, setOf(Equipment.BODYWEIGHT, Equipment.DUMBBELLS))
                showCreateGymDialog = false
            }
        )
    }
}

@Composable
private fun ExerciseCueBar(
    selectedExercise: ExerciseDefinition?,
    isArabic: Boolean,
    onClear: () -> Unit,
    onStartQuick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (selectedExercise == null) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isArabic) "وضع المعاينة الحرة — اختر تمريناً أدناه لعرض حركته 3D" else "Free posture preview — pick an exercise below to animate 3D form",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedExercise.name(isArabic),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${selectedExercise.targetMuscle.label(isArabic)} • ${selectedExercise.equipmentRequired.label(isArabic)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onClear) {
                            Text(if (isArabic) "إلغاء التمرين" else "Idle")
                        }
                        Button(
                            onClick = onStartQuick,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("quick_start_exercise_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isArabic) "ابدأ" else "Train")
                        }
                    }
                }
                selectedExercise.formCues(isArabic).take(2).forEach { cue ->
                    Text(
                        text = "• $cue",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogPreviewStrip(
    selectedExercise: ExerciseDefinition?,
    activeEquipment: Set<Equipment>,
    isArabic: Boolean,
    onSelectExercise: (ExerciseDefinition?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isArabic) "كتالوج التمارين ثلاثي الأبعاد (مصدر موحد)" else "3D Exercise Mechanics Catalog",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ExerciseCatalog.all, key = { it.id }) { ex ->
                val isSelected = selectedExercise?.id == ex.id
                val hasGear = ex.equipmentRequired in activeEquipment
                Surface(
                    onClick = { onSelectExercise(ex) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.testTag("catalog_item_${ex.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = ex.name(isArabic),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = ex.targetMuscle.label(isArabic),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "• ${ex.equipmentRequired.label(isArabic)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasGear) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BodyCalibrationCard(
    bodyProfile: BodyProfile,
    isArabic: Boolean,
    onUpdateBody: (Float, Float, Float, Float) -> Unit,
    onApplyPreset: (BodyBuildPreset) -> Unit,
    onOpenArchitectureNotes: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "تخصيص المجسم الثلاثي" else "3D Body Twin Proportions",
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(
                    onClick = onOpenArchitectureNotes,
                    modifier = Modifier.testTag("open_3d_notes_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = if (isArabic) "ملاحظات الأصول ثلاثية الأبعاد" else "3D asset integration notes",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Build presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BodyBuildPreset.entries.forEach { preset ->
                    val selected = kotlin.math.abs(bodyProfile.muscleFactor - preset.muscleFactor) < 0.08f &&
                        kotlin.math.abs(bodyProfile.fatFactor - preset.fatFactor) < 0.08f
                    FilterChip(
                        selected = selected,
                        onClick = { onApplyPreset(preset) },
                        label = { Text(if (isArabic) preset.labelAr else preset.labelEn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            // Height slider
            MetricSliderRow(
                label = if (isArabic) "الطول" else "Height",
                valueText = "${bodyProfile.heightCm.roundToInt()} cm",
                value = bodyProfile.heightCm,
                range = 150f..210f,
                onValueChange = { onUpdateBody(it, bodyProfile.weightKg, bodyProfile.muscleFactor, bodyProfile.fatFactor) }
            )

            // Weight slider
            MetricSliderRow(
                label = if (isArabic) "الوزن" else "Weight",
                valueText = "${bodyProfile.weightKg.roundToInt()} kg",
                value = bodyProfile.weightKg,
                range = 45f..140f,
                onValueChange = { onUpdateBody(bodyProfile.heightCm, it, bodyProfile.muscleFactor, bodyProfile.fatFactor) }
            )

            // Muscle volume slider
            MetricSliderRow(
                label = if (isArabic) "الكتلة العضلية" else "Muscle Build",
                valueText = "${(bodyProfile.muscleFactor * 100).roundToInt()}%",
                value = bodyProfile.muscleFactor,
                range = 0.2f..1.0f,
                onValueChange = { onUpdateBody(bodyProfile.heightCm, bodyProfile.weightKg, it, bodyProfile.fatFactor) }
            )
        }
    }
}

@Composable
private fun MetricSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = valueText,
                style = TabularMetricStyle,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EnvironmentEquipmentCard(
    isHomeMode: Boolean,
    gymProfiles: List<GymProfile>,
    activeGym: GymProfile?,
    activeEquipment: Set<Equipment>,
    isArabic: Boolean,
    onSetEnvironmentMode: (Boolean, String?) -> Unit,
    onToggleEquipment: (Equipment) -> Unit,
    onOpenNewGymDialog: () -> Unit,
    onDeleteGymProfile: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "بيئة التمرين والمعدات المتوفرة" else "Environment & Gym Gear",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedButton(
                    onClick = onOpenNewGymDialog,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isArabic) "ملف جديد" else "New Profile")
                }
            }

            // Home vs Gym mode toggle
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = isHomeMode,
                    onClick = { onSetEnvironmentMode(true, null) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text(if (isArabic) "المنزل" else "Home")
                }
                SegmentedButton(
                    selected = !isHomeMode,
                    onClick = { onSetEnvironmentMode(false, null) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Filled.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text(if (isArabic) "النادي" else "Gym")
                }
            }

            // Saved gym profiles matching mode
            val modeProfiles = gymProfiles.filter { it.isHome == isHomeMode }
            if (modeProfiles.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    modeProfiles.forEach { profile ->
                        val selected = activeGym?.id == profile.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSetEnvironmentMode(profile.isHome, profile.id) },
                            label = { Text(profile.name) },
                            trailingIcon = if (modeProfiles.size > 1 && profile.id !in listOf("home_minimal", "gym_commercial")) {
                                {
                                    IconButton(onClick = { onDeleteGymProfile(profile.id) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = if (isArabic) "حذف" else "Delete",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            } else null
                        )
                    }
                }
            }

            Text(
                text = if (isArabic) "حدد المعدات المتاحة لتصفية التمارين والذكاء الاصطناعي تلقائياً:" else "Select available equipment (auto-filters plans & AI):",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Equipment.entries.forEach { eq ->
                    val checked = eq in activeEquipment
                    FilterChip(
                        selected = checked,
                        onClick = { onToggleEquipment(eq) },
                        enabled = eq != Equipment.BODYWEIGHT,
                        leadingIcon = if (checked) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(eq.label(isArabic)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("equip_chip_${eq.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateGymProfileDialog(
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var isHome by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isArabic) "إنشاء ملف معدات جديد" else "New Equipment Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isArabic) "اسم النادي أو المكان" else "Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isHome,
                        onClick = { isHome = false },
                        label = { Text(if (isArabic) "نادي رياضي" else "Gym") }
                    )
                    FilterChip(
                        selected = isHome,
                        onClick = { isHome = true },
                        label = { Text(if (isArabic) "منزلي" else "Home") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name, isHome) },
                enabled = name.isNotBlank()
            ) {
                Text(if (isArabic) "حفظ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}
