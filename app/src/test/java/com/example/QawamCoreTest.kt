package com.example

import com.example.ai.AiPlanResult
import com.example.ai.ByoAiPlannerClient
import com.example.ai.ValidatorStatus
import com.example.catalog.ExerciseCatalog
import com.example.catalog.ReadyMadePlans
import com.example.model.AnimationKey
import com.example.model.BodyProfile
import com.example.model.Equipment
import com.example.model.MuscleGroup
import com.example.model.PlanGoal
import com.example.model.UserCapacityProfile
import com.example.three_d.BodyTwin3DEngine
import com.example.three_d.GlbAssetLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QawamCoreTest {

    @Test
    fun allReadyMadePlansReferenceValidCatalogIds() {
        for (plan in ReadyMadePlans.plans) {
            assertTrue(plan.days.isNotEmpty())
            for (day in plan.days) {
                for (entry in day.exercises) {
                    assertNotNull("Missing catalog ID ${entry.exerciseId}", ExerciseCatalog.getById(entry.exerciseId))
                }
            }
        }
    }

    @Test
    fun bodyTwinEngineProducesValidHierarchicalSegmentsAndJointSpheresForAllAnimations() {
        val profile = BodyProfile(heightCm = 180f, weightKg = 82f, muscleFactor = 0.75f, fatFactor = 0.25f)
        for (key in AnimationKey.entries) {
            val pose = BodyTwin3DEngine.computePose(key, 0.35f, profile, Equipment.BARBELL)
            val segments = BodyTwin3DEngine.buildSegments(pose, profile)
            val spheres = BodyTwin3DEngine.buildJointSpheres(pose, profile)
            assertEquals(20, segments.size)
            assertEquals(12, spheres.size)
            for (seg in segments) {
                assertFalse(seg.start.x.isNaN())
                assertFalse(seg.end.y.isNaN())
                assertTrue(seg.radiusStart > 0f)
                assertTrue(seg.radiusMid > 0f)
                assertTrue(seg.radiusEnd > 0f)
            }
        }
    }

    @Test
    fun benchPressUnifiedCoordinateSystemKeepsLimbLengthsInvariantAndHandsOnBar() {
        val profile = BodyProfile(heightCm = 178f, weightKg = 80f, muscleFactor = 0.70f, fatFactor = 0.28f)
        val metrics = BodyTwin3DEngine.computeMetrics(profile)

        for (phase in listOf(0.0f, 0.25f, 0.5f, 0.75f)) {
            val pose = BodyTwin3DEngine.computePose(AnimationKey.BENCH_PRESS, phase, profile, Equipment.BARBELL)
            val bench = pose.benchSpec
            assertNotNull(bench)

            // Back/scapulae sit flush above bench pad top, feet planted near floor y = 0
            assertTrue(pose.ribcage.y > bench!!.padTopY)
            assertEquals(0.03f, pose.lAnkle.y, 0.02f)
            assertEquals(0.03f, pose.rAnkle.y, 0.02f)

            // Both hands pinned to single barbell height & depth
            val bar = pose.barEnds!!
            assertEquals(bar.first.y, pose.lWrist.y, 0.01f)
            assertEquals(bar.second.y, pose.rWrist.y, 0.01f)
            assertEquals(bar.first.z, pose.lWrist.z, 0.01f)

            // 2-bone IK preserves exact arm bone lengths across entire press arc
            val lUpper = (pose.lElbow - pose.lShoulder).length()
            val lFore = (pose.lWrist - pose.lElbow).length()
            assertTrue(abs(lUpper - metrics.upperArmLen) < 0.01f)
            assertTrue(abs(lFore - metrics.forearmLen) < 0.01f)
        }
    }

    @Test
    fun glbHeaderValidatorDetectsMagicBytes() {
        val validHeader = byteArrayOf(0x67, 0x6C, 0x54, 0x46, 0x02, 0x00, 0x00, 0x00)
        val invalidHeader = byteArrayOf(0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07)
        assertTrue(GlbAssetLoader.isValidGlbHeader(validHeader))
        assertFalse(GlbAssetLoader.isValidGlbHeader(invalidHeader))

        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val resolved = GlbAssetLoader.resolveForExercise(context, AnimationKey.BENCH_PRESS)
        assertTrue(resolved is com.example.three_d.GlbSlotState.GlbAssetReady)
    }

    @Test
    fun glbMeshParserAndSkinningProducesFiniteBoundedVertices() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val model = context.assets.open("models/body_twin.glb").use {
            com.example.three_d.GlbMeshParser.parse(it)
        }
        assertTrue(model.primitives.isNotEmpty())
        assertTrue(model.skinJoints.isNotEmpty())
        assertTrue(model.boneRoleMap.containsKey("hips"))
        assertTrue(model.boneRoleMap.containsKey("lArm"))

        val animator = com.example.three_d.GlbSkinningAnimator(model)
        val profile = BodyProfile(heightCm = 178f, weightKg = 80f, muscleFactor = 0.72f, fatFactor = 0.25f)

        for (key in listOf(AnimationKey.IDLE, AnimationKey.BENCH_PRESS, AnimationKey.SQUAT)) {
            animator.updatePose(key, 0.35f, profile, MuscleGroup.CHEST)
            var minY = Float.POSITIVE_INFINITY
            var maxY = Float.NEGATIVE_INFINITY
            for (posArr in animator.skinnedPositions) {
                assertTrue(posArr.isNotEmpty())
                var i = 0
                while (i + 2 < posArr.size) {
                    val x = posArr[i]
                    val y = posArr[i + 1]
                    val z = posArr[i + 2]
                    assertFalse(x.isNaN() || y.isNaN() || z.isNaN())
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                    i += 3
                }
            }
            val spanY = maxY - minY
            if (key == AnimationKey.IDLE) {
                assertTrue("Expected standing GLB height ~1.4-2.2m, got $spanY", spanY in 1.2f..2.3f)
            } else {
                assertTrue("Expected positive Y span for $key, got $spanY", spanY > 0.2f)
            }
        }
    }

    @Test
    fun aiPlanValidatorSubstitutesUnavailableEquipmentAndRejectsUnknownIds() {
        val client = ByoAiPlannerClient()
        val rawAiJson = """
            ```json
            {
              "title_en": "Home Test",
              "title_ar": "اختبار منزلي",
              "duration_minutes": 35,
              "days": [
                {
                  "day_number": 1,
                  "title_en": "Day 1",
                  "title_ar": "اليوم 1",
                  "exercises": [
                    { "id": "ex_barbell_bench_press", "sets": 3, "reps": "8-12", "rest_seconds": 90 },
                    { "id": "ex_nonexistent_fake", "sets": 3, "reps": "10", "rest_seconds": 60 },
                    { "id": "ex_plank", "sets": 3, "reps": "45s", "rest_seconds": 45 }
                  ]
                }
              ]
            }
            ```
        """.trimIndent()

        val homeGear = setOf(Equipment.BODYWEIGHT, Equipment.DUMBBELLS)
        val result = client.parseAndValidatePlan(rawAiJson, PlanGoal.HYPERTROPHY, 1, homeGear, isHomeMode = true)
        assertTrue(result is AiPlanResult.Success)
        val success = result as AiPlanResult.Success
        assertEquals(1, success.sanitizedReplacements)
        assertEquals(1, success.droppedInvalidItems)
        assertEquals(ValidatorStatus.REPAIRED, success.trace.validatorStatus)
        val exercises = success.plan.days.first().exercises
        assertEquals(2, exercises.size)
        assertEquals("ex_dumbbell_chest_press", exercises[0].exerciseId)
        assertEquals("ex_plank", exercises[1].exerciseId)
    }

    @Test
    fun aiPlanValidatorReturnsErrorOnInvalidJson() {
        val client = ByoAiPlannerClient()
        val result = client.parseAndValidatePlan("Not JSON at all", PlanGoal.STRENGTH, 3, setOf(Equipment.BODYWEIGHT), true)
        assertTrue(result is AiPlanResult.Error)
        val err = result as AiPlanResult.Error
        assertEquals(ValidatorStatus.FAILED_SAFE_FALLBACK, err.trace.validatorStatus)
    }

    @Test
    fun capacityProfileInjectsIntoPromptAndAvoidsAggravatingKneeSoreness() {
        val client = ByoAiPlannerClient()
        val cap = UserCapacityProfile(
            maxPushUps = 22,
            maxBenchKg = 75f,
            maxSquatKg = 95f,
            maxRowKg = 65f,
            availableDays = 4,
            sorenessOrLimits = "ألم في الركبة"
        )
        val (sys, user) = client.buildPromptBundle(
            goal = PlanGoal.STRENGTH,
            daysPerWeek = 4,
            focusMuscles = setOf(MuscleGroup.CHEST, MuscleGroup.BACK),
            availableEquipment = Equipment.entries.toSet(),
            isHomeMode = false,
            capacity = cap
        )
        assertTrue(sys.contains("LANGUAGE LOCK"))
        assertTrue(user.contains("Max Push-Ups: 22"))
        assertTrue(user.contains("ألم في الركبة"))

        val smartPlan = client.generateEquipmentSmartPlan(
            goal = PlanGoal.STRENGTH,
            daysPerWeek = 4,
            focusMuscles = setOf(MuscleGroup.CHEST, MuscleGroup.QUADS),
            availableEquipment = Equipment.entries.toSet(),
            isHomeMode = false,
            capacity = cap
        )
        val allIds = smartPlan.days.flatMap { d -> d.exercises.map { it.exerciseId } }
        assertFalse(allIds.contains("ex_barbell_squat"))
        assertFalse(allIds.contains("ex_dumbbell_lunge"))
    }
}
