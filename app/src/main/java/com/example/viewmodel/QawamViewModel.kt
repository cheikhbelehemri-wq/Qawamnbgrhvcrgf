package com.example.viewmodel

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiPipelineTrace
import com.example.ai.AiPlanResult
import com.example.ai.ApiKeyTestResult
import com.example.ai.ByoAiPlannerClient
import com.example.ai.ValidatorStatus
import com.example.catalog.ExerciseCatalog
import com.example.catalog.ReadyMadePlans
import com.example.data.local.BodyProfileEntity
import com.example.data.local.ByoApiProvider
import com.example.data.local.ExercisePrEntity
import com.example.data.local.FitnessRepository
import com.example.data.local.PreferencesStore
import com.example.data.local.UserSettingsState
import com.example.model.ActiveExerciseState
import com.example.model.AppLanguage
import com.example.model.BodyBuildPreset
import com.example.model.BodyProfile
import com.example.model.Equipment
import com.example.model.ExerciseDefinition
import com.example.model.GymProfile
import com.example.model.MuscleGroup
import com.example.model.PlanDay
import com.example.model.PlanGoal
import com.example.model.UserCapacityProfile
import com.example.model.WorkoutPlan
import com.example.model.WorkoutSetLog
import com.example.model.WorkoutSummaryRecord
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

data class ActiveWorkoutSessionState(
    val planTitle: String,
    val dayTitle: String,
    val exercises: List<ActiveExerciseState>,
    val currentExerciseIndex: Int = 0,
    val elapsedSeconds: Int = 0,
    val restRemainingSeconds: Int = 0,
    val restTotalSeconds: Int = 0,
    val isRestActive: Boolean = false,
    val justFinishedSummary: WorkoutSummaryRecord? = null
) {
    val currentExercise: ActiveExerciseState? get() = exercises.getOrNull(currentExerciseIndex)
    val completedSetsCount: Int get() = exercises.sumOf { ex -> ex.sets.count { it.completed } }
    val totalSetsCount: Int get() = exercises.sumOf { it.sets.size }
    val totalVolumeKg: Float get() = exercises.sumOf { ex ->
        ex.sets.filter { it.completed }.sumOf { (it.weightKg * it.reps).toDouble() }
    }.toFloat()
    val previousSessionVolumeKg: Float get() = exercises.sumOf { it.previousVolumeKg.toDouble() }.toFloat()
    val prsCount: Int get() = exercises.sumOf { ex -> ex.sets.count { it.completed && it.isPr } }
}

data class AiPlannerUiState(
    val goal: PlanGoal = PlanGoal.HYPERTROPHY,
    val daysPerWeek: Int = 3,
    val focusMuscles: Set<MuscleGroup> = setOf(MuscleGroup.CHEST, MuscleGroup.BACK),
    val isGenerating: Boolean = false,
    val errorEn: String? = null,
    val errorAr: String? = null,
    val generatedPlan: WorkoutPlan? = null,
    val sanitizationNoticeEn: String? = null,
    val sanitizationNoticeAr: String? = null,
    val trace: AiPipelineTrace = AiPipelineTrace()
)

class QawamViewModel(
    private val repository: FitnessRepository,
    private val preferencesStore: PreferencesStore,
    private val aiClient: ByoAiPlannerClient = ByoAiPlannerClient()
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureSeededDefaults()
        }
    }

    val settings: StateFlow<UserSettingsState> = preferencesStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettingsState())

    val bodyProfileEntity: StateFlow<BodyProfileEntity> = repository.bodyProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BodyProfileEntity())

    val gymProfiles: StateFlow<List<GymProfile>> = repository.gymProfilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedPlans: StateFlow<List<WorkoutPlan>> = repository.savedPlansFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutHistory: StateFlow<List<WorkoutSummaryRecord>> = repository.workoutHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exercisePrs: StateFlow<Map<String, ExercisePrEntity>> = repository.exercisePrsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val activeGymProfile: StateFlow<GymProfile?> = combine(bodyProfileEntity, gymProfiles) { body, gyms ->
        if (body.activeModeIsHome) {
            gyms.firstOrNull { it.isHome }
        } else {
            gyms.firstOrNull { it.id == body.activeGymId && !it.isHome }
                ?: gyms.firstOrNull { !it.isHome }
                ?: gyms.firstOrNull()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeEquipment: StateFlow<Set<Equipment>> = activeGymProfile.combine(bodyProfileEntity) { gym, body ->
        val base = gym?.equipment ?: if (body.activeModeIsHome) {
            setOf(Equipment.BODYWEIGHT, Equipment.DUMBBELLS, Equipment.BANDS)
        } else {
            Equipment.entries.toSet()
        }
        base + Equipment.BODYWEIGHT
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Equipment.entries.toSet())

    private val _selectedPreviewExercise = MutableStateFlow<ExerciseDefinition?>(ExerciseCatalog.all.first())
    val selectedPreviewExercise: StateFlow<ExerciseDefinition?> = _selectedPreviewExercise.asStateFlow()

    private val _aiPlannerState = MutableStateFlow(AiPlannerUiState())
    val aiPlannerState: StateFlow<AiPlannerUiState> = _aiPlannerState.asStateFlow()

    private val _apiKeyTestResult = MutableStateFlow<ApiKeyTestResult>(ApiKeyTestResult.Idle)
    val apiKeyTestResult: StateFlow<ApiKeyTestResult> = _apiKeyTestResult.asStateFlow()

    private val _activeWorkout = MutableStateFlow<ActiveWorkoutSessionState?>(null)
    val activeWorkout: StateFlow<ActiveWorkoutSessionState?> = _activeWorkout.asStateFlow()

    private val _planSwaps = MutableStateFlow<Map<String, String>>(emptyMap())
    val planSwaps: StateFlow<Map<String, String>> = _planSwaps.asStateFlow()

    private var timerJob: Job? = null

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (settings.value.isArabic) AppLanguage.ENGLISH else AppLanguage.ARABIC
            preferencesStore.setLanguage(next)
        }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            preferencesStore.setDarkTheme(!settings.value.darkTheme)
        }
    }

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch {
            preferencesStore.setDarkTheme(dark)
        }
    }

    fun toggleGoogleFit(connected: Boolean) {
        viewModelScope.launch {
            preferencesStore.setGoogleFitConnected(connected)
        }
    }

    fun completeOnboarding(
        goal: PlanGoal,
        selectedEquipment: Set<Equipment>,
        body: BodyProfile
    ) {
        viewModelScope.launch {
            repository.ensureSeededDefaults()
            val normalizedGear = selectedEquipment + Equipment.BODYWEIGHT
            val gymEquipmentOnly = setOf(Equipment.CABLES, Equipment.MACHINES, Equipment.SQUAT_RACK, Equipment.BARBELL)
            val isHome = normalizedGear.none { it in gymEquipmentOnly }

            val targetProfile = if (isHome) {
                GymProfile("home_minimal", "المنزل", true, normalizedGear)
            } else {
                GymProfile("gym_commercial", "النادي الأساسي", false, normalizedGear)
            }
            repository.saveGymProfile(targetProfile)

            val updatedBody = bodyProfileEntity.value.copy(
                heightCm = body.heightCm,
                weightKg = body.weightKg,
                muscleFactor = body.muscleFactor,
                fatFactor = body.fatFactor,
                activeModeIsHome = isHome,
                activeGymId = targetProfile.id
            )
            repository.updateBodyMeasurements(body, updatedBody)
            repository.setActiveEnvironment(isHome, targetProfile.id, updatedBody)

            _aiPlannerState.update { it.copy(goal = goal) }
            preferencesStore.completeOnboarding(goal)
        }
    }

    fun saveCapacityProfile(capacity: UserCapacityProfile, syncDays: Boolean = true) {
        viewModelScope.launch {
            preferencesStore.saveCapacityProfile(capacity)
            if (syncDays) {
                _aiPlannerState.update { it.copy(daysPerWeek = capacity.availableDays.coerceIn(2, 6)) }
            }
        }
    }

    fun updateBodyProfile(heightCm: Float, weightKg: Float, muscleFactor: Float, fatFactor: Float) {
        viewModelScope.launch {
            repository.updateBodyMeasurements(
                BodyProfile(heightCm, weightKg, muscleFactor, fatFactor),
                bodyProfileEntity.value
            )
        }
    }

    fun applyBuildPreset(preset: BodyBuildPreset) {
        val current = bodyProfileEntity.value
        updateBodyProfile(current.heightCm, current.weightKg, preset.muscleFactor, preset.fatFactor)
    }

    fun selectPreviewExercise(exercise: ExerciseDefinition?) {
        _selectedPreviewExercise.value = exercise
    }

    fun setEnvironmentMode(isHome: Boolean, gymId: String? = null) {
        viewModelScope.launch {
            val targetId = gymId ?: if (isHome) {
                gymProfiles.value.firstOrNull { it.isHome }?.id ?: "home_minimal"
            } else {
                gymProfiles.value.firstOrNull { !it.isHome }?.id ?: "gym_commercial"
            }
            repository.setActiveEnvironment(isHome, targetId, bodyProfileEntity.value)
        }
    }

    fun toggleEquipmentOnActiveProfile(equipment: Equipment) {
        if (equipment == Equipment.BODYWEIGHT) return
        val current = activeGymProfile.value ?: return
        val nextSet = if (equipment in current.equipment) {
            current.equipment - equipment
        } else {
            current.equipment + equipment
        }
        viewModelScope.launch {
            repository.saveGymProfile(current.copy(equipment = nextSet))
        }
    }

    fun createNewGymProfile(name: String, isHome: Boolean, equipment: Set<Equipment>) {
        if (name.isBlank()) return
        val id = "gym_${UUID.randomUUID().toString().take(8)}"
        viewModelScope.launch {
            val profile = GymProfile(id, name.trim(), isHome, equipment + Equipment.BODYWEIGHT)
            repository.saveGymProfile(profile)
            repository.setActiveEnvironment(isHome, id, bodyProfileEntity.value)
        }
    }

    fun deleteGymProfile(id: String) {
        viewModelScope.launch {
            repository.deleteGymProfile(id)
        }
    }

    fun swapPlanExercise(planDayKey: String, originalId: String, replacementId: String) {
        _planSwaps.update { it + ("$planDayKey:$originalId" to replacementId) }
    }

    fun resolveExerciseId(planDayKey: String, originalId: String): String {
        return _planSwaps.value["$planDayKey:$originalId"] ?: originalId
    }

    fun saveApiConfig(provider: ByoApiProvider, apiKey: String, customModel: String) {
        viewModelScope.launch {
            preferencesStore.saveByoApiConfig(provider, apiKey, customModel)
            _apiKeyTestResult.value = ApiKeyTestResult.Idle
        }
    }

    fun clearApiKey() {
        viewModelScope.launch {
            preferencesStore.clearApiKey()
            _apiKeyTestResult.value = ApiKeyTestResult.Idle
        }
    }

    fun testApiKey(provider: ByoApiProvider, apiKey: String, model: String) {
        viewModelScope.launch {
            _apiKeyTestResult.value = ApiKeyTestResult.Testing
            _apiKeyTestResult.value = aiClient.testApiKey(
                provider,
                apiKey,
                model.ifBlank { provider.defaultModel }
            )
        }
    }

    fun updateAiGoal(goal: PlanGoal) {
        _aiPlannerState.update { it.copy(goal = goal) }
    }

    fun updateAiDays(days: Int) {
        _aiPlannerState.update { it.copy(daysPerWeek = days.coerceIn(2, 6)) }
    }

    fun toggleAiFocusMuscle(muscle: MuscleGroup) {
        _aiPlannerState.update { state ->
            val next = if (muscle in state.focusMuscles) {
                state.focusMuscles - muscle
            } else {
                state.focusMuscles + muscle
            }
            state.copy(focusMuscles = next)
        }
    }

    fun generateWithByoApi(overrideCapacity: UserCapacityProfile? = null, overrideGoal: PlanGoal? = null) {
        val cfg = settings.value
        val capacity = overrideCapacity ?: cfg.capacity
        val state = _aiPlannerState.value
        val goal = overrideGoal ?: state.goal
        val days = capacity.availableDays.coerceIn(2, 6)

        viewModelScope.launch {
            if (overrideCapacity != null) {
                preferencesStore.saveCapacityProfile(overrideCapacity)
            }
            _aiPlannerState.update {
                it.copy(
                    goal = goal,
                    daysPerWeek = days,
                    isGenerating = true,
                    errorEn = null,
                    errorAr = null,
                    sanitizationNoticeEn = null,
                    sanitizationNoticeAr = null
                )
            }
            when (
                val result = aiClient.generatePlan(
                    provider = cfg.provider,
                    apiKey = cfg.apiKey,
                    model = cfg.effectiveModel,
                    goal = goal,
                    daysPerWeek = days,
                    focusMuscles = state.focusMuscles,
                    availableEquipment = activeEquipment.value,
                    isHomeMode = bodyProfileEntity.value.activeModeIsHome,
                    capacity = capacity
                )
            ) {
                is AiPlanResult.Success -> {
                    repository.saveWorkoutPlan(result.plan)
                    val noteEn = when (result.trace.validatorStatus) {
                        ValidatorStatus.FAILED_SAFE_FALLBACK -> result.trace.validatorSummaryEn
                        ValidatorStatus.REPAIRED -> "Validated against catalog: ${result.sanitizedReplacements} adjusted for your gear."
                        else -> null
                    }
                    val noteAr = when (result.trace.validatorStatus) {
                        ValidatorStatus.FAILED_SAFE_FALLBACK -> result.trace.validatorSummaryAr
                        ValidatorStatus.REPAIRED -> "تم التحقق مع الكتالوج: تم تعديل ${result.sanitizedReplacements} تمرين ليتوافق مع معداتك."
                        else -> null
                    }
                    _aiPlannerState.update {
                        it.copy(
                            isGenerating = false,
                            generatedPlan = result.plan,
                            sanitizationNoticeEn = noteEn,
                            sanitizationNoticeAr = noteAr,
                            trace = result.trace
                        )
                    }
                }
                is AiPlanResult.Error -> {
                    _aiPlannerState.update {
                        it.copy(
                            isGenerating = false,
                            errorEn = result.messageEn,
                            errorAr = result.messageAr,
                            trace = result.trace
                        )
                    }
                }
            }
        }
    }

    fun generateOfflineEquipmentPlan(overrideCapacity: UserCapacityProfile? = null, overrideGoal: PlanGoal? = null) {
        val cfg = settings.value
        val capacity = overrideCapacity ?: cfg.capacity
        val state = _aiPlannerState.value
        val goal = overrideGoal ?: state.goal
        val days = if (overrideCapacity != null) capacity.availableDays.coerceIn(2, 6) else state.daysPerWeek

        viewModelScope.launch {
            if (overrideCapacity != null) {
                preferencesStore.saveCapacityProfile(overrideCapacity)
            }
            val (sysPrompt, userPrompt) = aiClient.buildPromptBundle(
                goal = goal,
                daysPerWeek = days,
                focusMuscles = state.focusMuscles,
                availableEquipment = activeEquipment.value,
                isHomeMode = bodyProfileEntity.value.activeModeIsHome,
                capacity = capacity
            )
            val plan = aiClient.generateEquipmentSmartPlan(
                goal = goal,
                daysPerWeek = days,
                focusMuscles = state.focusMuscles,
                availableEquipment = activeEquipment.value,
                isHomeMode = bodyProfileEntity.value.activeModeIsHome,
                capacity = capacity
            )
            repository.saveWorkoutPlan(plan)
            _aiPlannerState.update {
                it.copy(
                    goal = goal,
                    daysPerWeek = days,
                    errorEn = null,
                    errorAr = null,
                    generatedPlan = plan,
                    sanitizationNoticeEn = "Built locally & calibrated to your capacity and equipment.",
                    sanitizationNoticeAr = "تم الإنشاء محلياً ومعايرة الخطة حسب قدرتك البدنية ومعداتك المتاحة.",
                    trace = AiPipelineTrace(
                        outgoingPayloadPreview = "[LOCAL_CALIBRATION_PAYLOAD]\n$userPrompt\n\n[PROMPT_TEMPLATE_LOCKED]\n${sysPrompt.take(400)}...",
                        rawResponseLog = "// Local deterministic builder executed (${plan.days.size} days, catalog-verified).",
                        validatorStatus = ValidatorStatus.PASSED,
                        validatorSummaryEn = "100% catalog & equipment verified locally.",
                        validatorSummaryAr = "مطابقة كاملة مع الكتالوج والمعدات محلياً."
                    )
                )
            }
        }
    }

    fun deleteSavedPlan(id: String) {
        viewModelScope.launch {
            repository.deleteSavedPlan(id)
        }
    }

    fun startWorkout(plan: WorkoutPlan, day: PlanDay, isArabic: Boolean) {
        val gear = activeEquipment.value
        val prs = exercisePrs.value
        val cap = settings.value.capacity
        val planDayKey = "${plan.id}_${day.dayNumber}"

        val activeExercises = day.exercises.mapNotNull { entry ->
            val resolvedId = resolveExerciseId(planDayKey, entry.exerciseId)
            val def = ExerciseCatalog.getById(resolvedId)?.let {
                if (it.equipmentRequired in gear) it else ExerciseCatalog.findBestSwap(it.id, gear) ?: it
            } ?: return@mapNotNull null

            val pr = prs[def.id]
            val calibratedWeight = when (def.targetMuscle) {
                MuscleGroup.CHEST, MuscleGroup.SHOULDERS -> ((cap.maxBenchKg * 0.72f) / 2.5f).roundToInt() * 2.5f
                MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS_GLUTES -> ((cap.maxSquatKg * 0.72f) / 2.5f).roundToInt() * 2.5f
                MuscleGroup.BACK -> ((cap.maxRowKg * 0.72f) / 2.5f).roundToInt() * 2.5f
                else -> 15f
            }.coerceAtLeast(5f)

            val defaultWeight = when {
                pr != null && pr.bestWeightKg > 0f -> pr.bestWeightKg
                def.equipmentRequired == Equipment.BODYWEIGHT -> 0f
                def.equipmentRequired == Equipment.KETTLEBELLS -> 16f
                else -> calibratedWeight
            }
            val defaultRepsInt = entry.targetReps.filter { it.isDigit() }.take(2).toIntOrNull()?.coerceIn(5, 30) ?: 10

            val sets = (1..entry.sets).map { idx ->
                WorkoutSetLog(setIndex = idx, weightKg = defaultWeight, reps = defaultRepsInt, completed = false)
            }.toMutableList()

            ActiveExerciseState(
                exercise = def,
                sets = sets,
                restSeconds = entry.restSeconds,
                previousBestWeightKg = pr?.bestWeightKg ?: 0f,
                previousVolumeKg = pr?.lastVolumeKg ?: 0f
            )
        }

        if (activeExercises.isEmpty()) return

        _activeWorkout.value = ActiveWorkoutSessionState(
            planTitle = plan.title(isArabic),
            dayTitle = day.title(isArabic),
            exercises = activeExercises,
            currentExerciseIndex = 0
        )
        startSessionTicker()
    }

    fun startQuickExerciseWorkout(exercise: ExerciseDefinition, isArabic: Boolean) {
        val pr = exercisePrs.value[exercise.id]
        val defaultWeight = when {
            pr != null && pr.bestWeightKg > 0f -> pr.bestWeightKg
            exercise.equipmentRequired == Equipment.BODYWEIGHT -> 0f
            exercise.equipmentRequired == Equipment.BARBELL -> 40f
            else -> 15f
        }
        val sets = (1..exercise.defaultSets).map { idx ->
            WorkoutSetLog(idx, defaultWeight, 10, false)
        }.toMutableList()
        _activeWorkout.value = ActiveWorkoutSessionState(
            planTitle = if (isArabic) "تمرين سريع" else "Quick Session",
            dayTitle = exercise.name(isArabic),
            exercises = listOf(
                ActiveExerciseState(
                    exercise = exercise,
                    sets = sets,
                    restSeconds = exercise.defaultRestSec,
                    previousBestWeightKg = pr?.bestWeightKg ?: 0f,
                    previousVolumeKg = pr?.lastVolumeKg ?: 0f
                )
            )
        )
        startSessionTicker()
    }

    private fun startSessionTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeWorkout.value ?: break
                if (current.justFinishedSummary != null) continue
                val nextRest = if (current.isRestActive && current.restRemainingSeconds > 0) {
                    current.restRemainingSeconds - 1
                } else 0
                val stillResting = current.isRestActive && nextRest > 0
                if (current.isRestActive && nextRest == 0) {
                    playRestEndBeep()
                }
                _activeWorkout.value = current.copy(
                    elapsedSeconds = current.elapsedSeconds + 1,
                    restRemainingSeconds = nextRest,
                    isRestActive = stillResting
                )
            }
        }
    }

    private fun playRestEndBeep() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
        } catch (_: Exception) {
            // Audio device unavailable in headless/muted environments
        }
    }

    fun selectActiveExerciseIndex(index: Int) {
        _activeWorkout.update { session ->
            session?.copy(currentExerciseIndex = index.coerceIn(0, (session.exercises.size - 1).coerceAtLeast(0)))
        }
    }

    fun updateSetWeight(exIndex: Int, setIndex: Int, deltaKg: Float) {
        _activeWorkout.update { session ->
            session ?: return@update null
            val list = session.exercises.mapIndexed { i, ex ->
                if (i != exIndex) ex else {
                    val newSets = ex.sets.mapIndexed { j, s ->
                        if (j != setIndex) s else s.copy(weightKg = (s.weightKg + deltaKg).coerceIn(0f, 400f))
                    }.toMutableList()
                    ex.copy(sets = newSets)
                }
            }
            session.copy(exercises = list)
        }
    }

    fun updateSetReps(exIndex: Int, setIndex: Int, deltaReps: Int) {
        _activeWorkout.update { session ->
            session ?: return@update null
            val list = session.exercises.mapIndexed { i, ex ->
                if (i != exIndex) ex else {
                    val newSets = ex.sets.mapIndexed { j, s ->
                        if (j != setIndex) s else s.copy(reps = (s.reps + deltaReps).coerceIn(1, 100))
                    }.toMutableList()
                    ex.copy(sets = newSets)
                }
            }
            session.copy(exercises = list)
        }
    }

    fun toggleSetCompleted(exIndex: Int, setIndex: Int) {
        var startedRest = false
        var restSec = 60
        _activeWorkout.update { session ->
            session ?: return@update null
            val list = session.exercises.mapIndexed { i, ex ->
                if (i != exIndex) ex else {
                    val newSets = ex.sets.mapIndexed { j, s ->
                        if (j != setIndex) s else {
                            val nowCompleted = !s.completed
                            if (nowCompleted) {
                                startedRest = true
                                restSec = ex.restSeconds
                            }
                            val isPr = nowCompleted && s.weightKg > 0f && s.weightKg > ex.previousBestWeightKg
                            s.copy(completed = nowCompleted, isPr = isPr)
                        }
                    }.toMutableList()
                    ex.copy(sets = newSets)
                }
            }
            session.copy(
                exercises = list,
                isRestActive = if (startedRest) true else session.isRestActive,
                restRemainingSeconds = if (startedRest) restSec else session.restRemainingSeconds,
                restTotalSeconds = if (startedRest) restSec else session.restTotalSeconds
            )
        }
    }

    fun addSetToActiveExercise(exIndex: Int) {
        _activeWorkout.update { session ->
            session ?: return@update null
            val list = session.exercises.mapIndexed { i, ex ->
                if (i != exIndex) ex else {
                    val last = ex.sets.lastOrNull()
                    val newSet = WorkoutSetLog(
                        setIndex = ex.sets.size + 1,
                        weightKg = last?.weightKg ?: 0f,
                        reps = last?.reps ?: 10,
                        completed = false
                    )
                    ex.copy(sets = (ex.sets + newSet).toMutableList())
                }
            }
            session.copy(exercises = list)
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        _activeWorkout.update { session ->
            session ?: return@update null
            val next = (session.restRemainingSeconds + deltaSeconds).coerceAtLeast(0)
            session.copy(
                restRemainingSeconds = next,
                restTotalSeconds = maxOf(session.restTotalSeconds, next),
                isRestActive = next > 0
            )
        }
    }

    fun skipRestTimer() {
        _activeWorkout.update { it?.copy(isRestActive = false, restRemainingSeconds = 0) }
    }

    fun swapExerciseInActiveSession(exIndex: Int, replacement: ExerciseDefinition) {
        _activeWorkout.update { session ->
            session ?: return@update null
            val pr = exercisePrs.value[replacement.id]
            val list = session.exercises.mapIndexed { i, ex ->
                if (i != exIndex) ex else {
                    ex.copy(
                        exercise = replacement,
                        restSeconds = replacement.defaultRestSec,
                        previousBestWeightKg = pr?.bestWeightKg ?: 0f,
                        previousVolumeKg = pr?.lastVolumeKg ?: 0f
                    )
                }
            }
            session.copy(exercises = list)
        }
    }

    fun finishActiveWorkout() {
        val session = _activeWorkout.value ?: return
        timerJob?.cancel()
        viewModelScope.launch {
            val stats = session.exercises.map { ex ->
                val done = ex.sets.filter { it.completed }
                val maxW = done.maxOfOrNull { it.weightKg } ?: 0f
                val vol = done.sumOf { (it.weightKg * it.reps).toDouble() }.toFloat()
                Triple(ex.exercise.id, maxW, vol)
            }
            val prs = repository.recordCompletedWorkout(
                planTitle = session.planTitle,
                dayTitle = session.dayTitle,
                durationSeconds = session.elapsedSeconds,
                totalVolumeKg = session.totalVolumeKg,
                completedSets = session.completedSetsCount,
                exerciseStats = stats
            )
            _activeWorkout.value = session.copy(
                isRestActive = false,
                justFinishedSummary = WorkoutSummaryRecord(
                    id = System.currentTimeMillis(),
                    planTitle = session.planTitle,
                    dayTitle = session.dayTitle,
                    completedAtMillis = System.currentTimeMillis(),
                    durationSeconds = session.elapsedSeconds,
                    totalVolumeKg = session.totalVolumeKg,
                    completedSets = session.completedSetsCount,
                    prsAchieved = prs
                )
            )
        }
    }

    fun dismissActiveWorkout() {
        timerJob?.cancel()
        _activeWorkout.value = null
    }

    fun getAvailablePlans(): List<WorkoutPlan> = ReadyMadePlans.plans

    class Factory(
        private val repository: FitnessRepository,
        private val preferencesStore: PreferencesStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QawamViewModel(repository, preferencesStore) as T
        }
    }
}
