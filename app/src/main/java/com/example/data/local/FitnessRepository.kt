package com.example.data.local

import com.example.model.BodyProfile
import com.example.model.Equipment
import com.example.model.GymProfile
import com.example.model.PlanDay
import com.example.model.PlanExerciseEntry
import com.example.model.PlanGoal
import com.example.model.PlanSplit
import com.example.model.WorkoutPlan
import com.example.model.WorkoutSummaryRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class FitnessRepository(private val dao: FitnessDao) {

    suspend fun ensureSeededDefaults() {
        if (dao.getGymCount() == 0) {
            dao.upsertGymProfile(
                GymProfileEntity(
                    id = "home_minimal",
                    name = "المنزل / Home",
                    isHome = true,
                    equipmentCsv = listOf(
                        Equipment.BODYWEIGHT.id,
                        Equipment.DUMBBELLS.id,
                        Equipment.BANDS.id,
                        Equipment.PULL_UP_BAR.id
                    ).joinToString(",")
                )
            )
            dao.upsertGymProfile(
                GymProfileEntity(
                    id = "gym_commercial",
                    name = "النادي الرئيسي / Main Gym",
                    isHome = false,
                    equipmentCsv = Equipment.entries.joinToString(",") { it.id }
                )
            )
            dao.upsertBodyProfile(BodyProfileEntity())
        }
    }

    val bodyProfileFlow: Flow<BodyProfileEntity> = dao.observeBodyProfile().map {
        it ?: BodyProfileEntity()
    }

    val gymProfilesFlow: Flow<List<GymProfile>> = dao.observeGymProfiles().map { list ->
        list.map { entity ->
            GymProfile(
                id = entity.id,
                name = entity.name,
                isHome = entity.isHome,
                equipment = entity.equipmentCsv
                    .split(",")
                    .mapNotNull { Equipment.fromId(it) }
                    .toSet() + Equipment.BODYWEIGHT
            )
        }
    }

    val savedPlansFlow: Flow<List<WorkoutPlan>> = dao.observeSavedPlans().map { list ->
        list.mapNotNull { entity -> entityToPlan(entity) }
    }

    val workoutHistoryFlow: Flow<List<WorkoutSummaryRecord>> = dao.observeWorkoutHistory().map { list ->
        list.map {
            WorkoutSummaryRecord(
                id = it.id,
                planTitle = it.planTitle,
                dayTitle = it.dayTitle,
                completedAtMillis = it.completedAtMillis,
                durationSeconds = it.durationSeconds,
                totalVolumeKg = it.totalVolumeKg,
                completedSets = it.completedSets,
                prsAchieved = it.prsAchieved
            )
        }
    }

    val exercisePrsFlow: Flow<Map<String, ExercisePrEntity>> = dao.observeExercisePrs().map { list ->
        list.associateBy { it.exerciseId }
    }

    suspend fun updateBodyMeasurements(profile: BodyProfile, currentEntity: BodyProfileEntity) {
        dao.upsertBodyProfile(
            currentEntity.copy(
                heightCm = profile.heightCm,
                weightKg = profile.weightKg,
                muscleFactor = profile.muscleFactor,
                fatFactor = profile.fatFactor
            )
        )
    }

    suspend fun setActiveEnvironment(isHome: Boolean, gymId: String, currentEntity: BodyProfileEntity) {
        dao.upsertBodyProfile(
            currentEntity.copy(
                activeModeIsHome = isHome,
                activeGymId = gymId
            )
        )
    }

    suspend fun saveGymProfile(profile: GymProfile) {
        val equipmentWithBw = profile.equipment + Equipment.BODYWEIGHT
        dao.upsertGymProfile(
            GymProfileEntity(
                id = profile.id,
                name = profile.name,
                isHome = profile.isHome,
                equipmentCsv = equipmentWithBw.joinToString(",") { it.id }
            )
        )
    }

    suspend fun deleteGymProfile(id: String) {
        dao.deleteGymProfile(id)
    }

    suspend fun saveWorkoutPlan(plan: WorkoutPlan) {
        dao.upsertSavedPlan(planToEntity(plan))
    }

    suspend fun deleteSavedPlan(id: String) {
        dao.deleteSavedPlan(id)
    }

    suspend fun recordCompletedWorkout(
        planTitle: String,
        dayTitle: String,
        durationSeconds: Int,
        totalVolumeKg: Float,
        completedSets: Int,
        exerciseStats: List<Triple<String, Float, Float>> // exerciseId, maxWeightKg, sessionVolumeKg
    ): Int {
        var prs = 0
        for ((exId, maxWeight, exVol) in exerciseStats) {
            val prev = dao.getExercisePr(exId)
            val prevBestW = prev?.bestWeightKg ?: 0f
            val prevBestV = prev?.bestVolumeKg ?: 0f
            if (maxWeight > prevBestW || exVol > prevBestV) {
                if (prev != null && (maxWeight > prevBestW || exVol > prevBestV)) {
                    prs++
                }
                dao.upsertExercisePr(
                    ExercisePrEntity(
                        exerciseId = exId,
                        bestWeightKg = maxOf(prevBestW, maxWeight),
                        bestVolumeKg = maxOf(prevBestV, exVol),
                        lastVolumeKg = exVol
                    )
                )
            } else if (prev != null) {
                dao.upsertExercisePr(prev.copy(lastVolumeKg = exVol))
            }
        }
        dao.insertWorkoutHistory(
            WorkoutHistoryEntity(
                planTitle = planTitle,
                dayTitle = dayTitle,
                completedAtMillis = System.currentTimeMillis(),
                durationSeconds = durationSeconds,
                totalVolumeKg = totalVolumeKg,
                completedSets = completedSets,
                prsAchieved = prs
            )
        )
        return prs
    }

    private fun planToEntity(plan: WorkoutPlan): SavedPlanEntity {
        val daysArr = JSONArray()
        for (day in plan.days) {
            val exArr = JSONArray()
            for (entry in day.exercises) {
                exArr.put(
                    JSONObject().apply {
                        put("exerciseId", entry.exerciseId)
                        put("sets", entry.sets)
                        put("targetReps", entry.targetReps)
                        put("restSeconds", entry.restSeconds)
                    }
                )
            }
            daysArr.put(
                JSONObject().apply {
                    put("dayNumber", day.dayNumber)
                    put("titleEn", day.titleEn)
                    put("titleAr", day.titleAr)
                    put("exercises", exArr)
                }
            )
        }
        return SavedPlanEntity(
            id = plan.id,
            titleEn = plan.titleEn,
            titleAr = plan.titleAr,
            goalId = plan.goal.id,
            splitName = plan.split.name,
            durationMinutes = plan.durationMinutes,
            isHomeFriendly = plan.isHomeFriendly,
            isAiGenerated = plan.isAiGenerated,
            daysJson = daysArr.toString()
        )
    }

    private fun entityToPlan(entity: SavedPlanEntity): WorkoutPlan? {
        return try {
            val daysArr = JSONArray(entity.daysJson)
            val days = buildList {
                for (i in 0 until daysArr.length()) {
                    val dObj = daysArr.getJSONObject(i)
                    val exArr = dObj.getJSONArray("exercises")
                    val exercises = buildList {
                        for (j in 0 until exArr.length()) {
                            val eObj = exArr.getJSONObject(j)
                            add(
                                PlanExerciseEntry(
                                    exerciseId = eObj.getString("exerciseId"),
                                    sets = eObj.optInt("sets", 3),
                                    targetReps = eObj.optString("targetReps", "8-12"),
                                    restSeconds = eObj.optInt("restSeconds", 90)
                                )
                            )
                        }
                    }
                    add(
                        PlanDay(
                            dayNumber = dObj.optInt("dayNumber", i + 1),
                            titleEn = dObj.optString("titleEn", "Day ${i + 1}"),
                            titleAr = dObj.optString("titleAr", "اليوم ${i + 1}"),
                            exercises = exercises
                        )
                    )
                }
            }
            val goal = PlanGoal.entries.firstOrNull { it.id == entity.goalId } ?: PlanGoal.HYPERTROPHY
            val split = PlanSplit.entries.firstOrNull { it.name == entity.splitName } ?: PlanSplit.FULL_BODY
            WorkoutPlan(
                id = entity.id,
                titleEn = entity.titleEn,
                titleAr = entity.titleAr,
                goal = goal,
                split = split,
                durationMinutes = entity.durationMinutes,
                isHomeFriendly = entity.isHomeFriendly,
                isAiGenerated = entity.isAiGenerated,
                days = days
            )
        } catch (_: Exception) {
            null
        }
    }
}
