package com.example.three_d

import com.example.model.AnimationKey
import com.example.model.BodyProfile
import com.example.model.Equipment
import com.example.model.JointCalloutAnchor
import com.example.model.MuscleGroup
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length().coerceAtLeast(1e-5f)
        return Vec3(x / len, y / len, z / len)
    }
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
}

fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
fun lerpVec3(a: Vec3, b: Vec3, t: Float): Vec3 = Vec3(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t))

data class AnatomicalMetrics(
    val heightScale: Float,
    val pelvicHeight: Float,
    val lumbarLen: Float,
    val ribcageLen: Float,
    val neckLen: Float,
    val headRadius: Float,
    val clavicleHalfSpan: Float,
    val shoulderOffsetFromClavicle: Float,
    val hipHalfSpan: Float,
    val upperArmLen: Float,
    val forearmLen: Float,
    val handLen: Float,
    val thighLen: Float,
    val shinLen: Float,
    val footLen: Float,
    val pelvisRadius: Float,
    val waistRadius: Float,
    val chestRadius: Float,
    val upperArmRadius: Float,
    val forearmRadius: Float,
    val handRadius: Float,
    val thighRadius: Float,
    val calfRadius: Float,
    val footRadius: Float,
    val supineBackOffset: Float,
    val chestSurfaceOffset: Float
) {
    val totalStandingHipY: Float get() = thighLen + shinLen + 0.03f
}

data class BenchGeometrySpec(
    val padTopY: Float,
    val padThickness: Float,
    val padHalfWidth: Float,
    val padMinZ: Float,
    val padMaxZ: Float,
    val uprightZ: Float,
    val uprightHalfSpanX: Float
)

data class SkeletonPose(
    val pelvis: Vec3,
    val spineMid: Vec3,
    val ribcage: Vec3,
    val neck: Vec3,
    val head: Vec3,
    val lClavicle: Vec3,
    val rClavicle: Vec3,
    val lShoulder: Vec3,
    val rShoulder: Vec3,
    val lElbow: Vec3,
    val rElbow: Vec3,
    val lWrist: Vec3,
    val rWrist: Vec3,
    val lHand: Vec3,
    val rHand: Vec3,
    val lHip: Vec3,
    val rHip: Vec3,
    val lKnee: Vec3,
    val rKnee: Vec3,
    val lAnkle: Vec3,
    val rAnkle: Vec3,
    val lFoot: Vec3,
    val rFoot: Vec3,
    val benchSpec: BenchGeometrySpec? = null,
    val barEnds: Pair<Vec3, Vec3>? = null,
    val barHasPlates: Boolean = false,
    val dumbbells: List<Pair<Vec3, Vec3>> = emptyList(),
    val kettlebellPos: Vec3? = null,
    val pullupBar: Pair<Vec3, Vec3>? = null
) {
    // Compatibility aliases
    val chest: Vec3 get() = ribcage
}

data class BodySegment(
    val start: Vec3,
    val end: Vec3,
    val radiusStart: Float,
    val radiusMid: Float,
    val radiusEnd: Float,
    val muscle: MuscleGroup? = null,
    val secondaryMuscle: MuscleGroup? = null,
    val isHead: Boolean = false,
    val flattenZRatio: Float = 1.0f
)

data class JointSphere(
    val center: Vec3,
    val radius: Float,
    val muscle: MuscleGroup? = null
)

data class RigBounds(
    val center: Vec3,
    val radius: Float
)

object BodyTwin3DEngine {

    fun computeMetrics(body: BodyProfile): AnatomicalMetrics {
        val clampedH = body.heightCm.coerceIn(150f, 210f)
        val clampedW = body.weightKg.coerceIn(45f, 140f)
        val muscle = body.muscleFactor.coerceIn(0.2f, 1.0f)
        val fat = body.fatFactor.coerceIn(0.15f, 0.85f)

        // Smooth clamped height multiplier (prevents raw extreme distortion)
        val hNorm = (clampedH - 150f) / 60f
        val hScale = 0.88f + hNorm * 0.24f

        // Anatomical mass index normalized cleanly
        val heightM = clampedH / 100f
        val bmi = (clampedW / (heightM * heightM)).coerceIn(16f, 36f)
        val massNorm = ((bmi - 18f) / 16f).coerceIn(0f, 1f)

        val leanBulk = (0.84f + muscle * 0.30f + massNorm * 0.10f).coerceIn(0.82f, 1.26f)
        val torsoBulk = (0.86f + muscle * 0.22f + fat * 0.20f + massNorm * 0.14f).coerceIn(0.85f, 1.32f)
        val waistBulk = (0.82f + fat * 0.34f + massNorm * 0.14f).coerceIn(0.82f, 1.34f)

        val chestRadius = (0.128f * torsoBulk).coerceIn(0.105f, 0.182f)
        val pelvisRadius = (0.106f * waistBulk).coerceIn(0.088f, 0.152f)
        val waistRadius = (0.095f * waistBulk).coerceIn(0.078f, 0.142f)

        val clavicleHalfSpan = (0.132f * hScale * (0.94f + muscle * 0.14f)).coerceIn(0.11f, 0.185f)
        val shoulderOffsetFromClavicle = (0.056f * (0.92f + muscle * 0.16f)).coerceIn(0.045f, 0.078f)
        val hipHalfSpan = (0.096f * hScale * (0.94f + fat * 0.10f)).coerceIn(0.08f, 0.128f)

        // Joint-offset compensation so heavier/muscular torsos rest flush on pads & floor
        val chestDepthScale = 0.72f
        val supineBackOffset = max(chestRadius * chestDepthScale, pelvisRadius * 0.78f)
        val chestSurfaceOffset = chestRadius * chestDepthScale * 1.05f

        return AnatomicalMetrics(
            heightScale = hScale,
            pelvicHeight = 0.12f * hScale,
            lumbarLen = 0.21f * hScale,
            ribcageLen = 0.25f * hScale,
            neckLen = 0.095f * hScale,
            headRadius = (0.095f * (0.94f + hScale * 0.06f)).coerceIn(0.086f, 0.106f),
            clavicleHalfSpan = clavicleHalfSpan,
            shoulderOffsetFromClavicle = shoulderOffsetFromClavicle,
            hipHalfSpan = hipHalfSpan,
            upperArmLen = 0.285f * hScale,
            forearmLen = 0.255f * hScale,
            handLen = 0.095f * hScale,
            thighLen = 0.415f * hScale,
            shinLen = 0.405f * hScale,
            footLen = 0.155f * hScale,
            pelvisRadius = pelvisRadius,
            waistRadius = waistRadius,
            chestRadius = chestRadius,
            upperArmRadius = (0.044f * leanBulk).coerceIn(0.036f, 0.064f),
            forearmRadius = (0.034f * (0.88f + muscle * 0.22f)).coerceIn(0.028f, 0.048f),
            handRadius = (0.024f * (0.92f + massNorm * 0.12f)).coerceIn(0.021f, 0.031f),
            thighRadius = (0.068f * leanBulk * (0.94f + fat * 0.12f)).coerceIn(0.056f, 0.098f),
            calfRadius = (0.044f * (0.88f + muscle * 0.22f)).coerceIn(0.037f, 0.062f),
            footRadius = 0.032f,
            supineBackOffset = supineBackOffset,
            chestSurfaceOffset = chestSurfaceOffset
        )
    }

    /**
     * Exact analytical 2-bone Inverse Kinematics solver.
     * Preserves exact bone lengths (len1, len2) so joints never detach or stretch.
     */
    fun solveTwoBoneIK(
        root: Vec3,
        target: Vec3,
        len1: Float,
        len2: Float,
        poleHint: Vec3
    ): Pair<Vec3, Vec3> {
        val toTarget = target - root
        val rawDist = toTarget.length()
        val minDist = abs(len1 - len2) + 0.015f
        val maxDist = (len1 + len2) * 0.994f
        val dist = rawDist.coerceIn(minDist, maxDist)
        val dir = if (rawDist > 1e-4f) toTarget * (1f / rawDist) else Vec3(0f, -1f, 0f)
        val clampedEnd = root + dir * dist

        // Law of cosines for triangle (len1, len2, dist)
        val cosAngle = ((len1 * len1 + dist * dist - len2 * len2) / (2f * len1 * dist)).coerceIn(-1f, 1f)
        val sinAngle = sqrt((1f - cosAngle * cosAngle).coerceAtLeast(0f))

        // Orthonormal bend direction in the plane spanned by (dir, poleHint)
        val proj = poleHint - dir * poleHint.dot(dir)
        val bendDir = if (proj.length() > 1e-4f) {
            proj.normalized()
        } else {
            val fallback = if (abs(dir.y) < 0.9f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
            dir.cross(fallback).normalized()
        }

        val mid = root + dir * (len1 * cosAngle) + bendDir * (len1 * sinAngle)
        return Pair(mid, clampedEnd)
    }

    fun computePose(
        animationKey: AnimationKey,
        phase: Float,
        body: BodyProfile,
        equipment: Equipment
    ): SkeletonPose {
        val m = computeMetrics(body)
        val rep = 0.5f - 0.5f * cos(phase * 2f * PI.toFloat())

        return when (animationKey) {
            AnimationKey.IDLE -> buildIdlePose(m, phase)

            AnimationKey.BENCH_PRESS -> buildBenchPressPose(m, rep, equipment)

            AnimationKey.SQUAT, AnimationKey.GOBLET_SQUAT ->
                buildSquatPose(m, rep, animationKey == AnimationKey.GOBLET_SQUAT, equipment)

            AnimationKey.DEADLIFT -> buildDeadliftPose(m, rep, equipment)

            AnimationKey.PUSH_UP, AnimationKey.PLANK ->
                buildFloorPressPose(m, if (animationKey == AnimationKey.PLANK) 0f else rep, isPlank = animationKey == AnimationKey.PLANK)

            AnimationKey.PULL_UP, AnimationKey.LAT_PULLDOWN ->
                buildVerticalPullPose(m, rep, isPullUp = animationKey == AnimationKey.PULL_UP)

            AnimationKey.BARBELL_ROW -> buildRowPose(m, rep, equipment)

            AnimationKey.OVERHEAD_PRESS -> buildOverheadPressPose(m, rep)

            AnimationKey.LATERAL_RAISE -> buildLateralRaisePose(m, rep)

            AnimationKey.BICEP_CURL -> buildBicepCurlPose(m, rep)

            AnimationKey.TRICEP_PUSHDOWN -> buildTricepPushdownPose(m, rep)

            AnimationKey.LUNGE -> buildLungePose(m, rep, equipment)

            AnimationKey.KETTLEBELL_SWING -> buildKettlebellSwingPose(m, rep)

            AnimationKey.DIP -> buildDipPose(m, rep)
        }
    }

    private fun buildStandingChain(
        m: AnatomicalMetrics,
        pelvis: Vec3,
        torsoLeanAngle: Float,
        breatheY: Float = 0f,
        lAnkleTarget: Vec3,
        rAnkleTarget: Vec3,
        lFootDir: Vec3 = Vec3(-0.08f, 0f, 1f).normalized(),
        rFootDir: Vec3 = Vec3(0.08f, 0f, 1f).normalized()
    ): SkeletonPose {
        val up = Vec3(0f, cos(torsoLeanAngle), sin(torsoLeanAngle)).normalized()
        val fwd = Vec3(0f, -sin(torsoLeanAngle), cos(torsoLeanAngle)).normalized()

        val spineMid = pelvis + up * m.lumbarLen
        val ribcage = spineMid + up * (m.ribcageLen + breatheY) + fwd * 0.01f
        val neck = ribcage + up * m.neckLen + fwd * 0.01f
        val head = neck + up * (m.headRadius * 1.15f) + fwd * 0.015f

        val clavCenter = ribcage + up * (m.ribcageLen * 0.24f)
        val lClav = clavCenter + Vec3(-m.clavicleHalfSpan * 0.55f, 0f, 0f)
        val rClav = clavCenter + Vec3(m.clavicleHalfSpan * 0.55f, 0f, 0f)
        val lSh = clavCenter + Vec3(-m.clavicleHalfSpan - m.shoulderOffsetFromClavicle, -0.015f, 0f)
        val rSh = clavCenter + Vec3(m.clavicleHalfSpan + m.shoulderOffsetFromClavicle, -0.015f, 0f)

        val lHip = pelvis + Vec3(-m.hipHalfSpan, -0.02f, 0f)
        val rHip = pelvis + Vec3(m.hipHalfSpan, -0.02f, 0f)

        val (lKnee, lAnkle) = solveTwoBoneIK(lHip, lAnkleTarget, m.thighLen, m.shinLen, Vec3(-0.18f, 0.1f, 1f))
        val (rKnee, rAnkle) = solveTwoBoneIK(rHip, rAnkleTarget, m.thighLen, m.shinLen, Vec3(0.18f, 0.1f, 1f))

        val lFoot = lAnkle + lFootDir * m.footLen
        val rFoot = rAnkle + rFootDir * m.footLen

        val lEl = lSh + Vec3(-0.03f, -m.upperArmLen, 0.02f)
        val rEl = rSh + Vec3(0.03f, -m.upperArmLen, 0.02f)
        val lWr = lEl + Vec3(-0.01f, -m.forearmLen, 0.05f)
        val rWr = rEl + Vec3(0.01f, -m.forearmLen, 0.05f)
        val lHand = lWr + Vec3(0f, -m.handLen, 0.02f)
        val rHand = rWr + Vec3(0f, -m.handLen, 0.02f)

        return SkeletonPose(
            pelvis = pelvis, spineMid = spineMid, ribcage = ribcage, neck = neck, head = head,
            lClavicle = lClav, rClavicle = rClav, lShoulder = lSh, rShoulder = rSh,
            lElbow = lEl, rElbow = rEl, lWrist = lWr, rWrist = rWr, lHand = lHand, rHand = rHand,
            lHip = lHip, rHip = rHip, lKnee = lKnee, rKnee = rKnee,
            lAnkle = lAnkle, rAnkle = rAnkle, lFoot = lFoot, rFoot = rFoot
        )
    }

    private fun buildIdlePose(m: AnatomicalMetrics, phase: Float): SkeletonPose {
        val breathe = sin(phase * 2f * PI.toFloat()) * 0.008f
        val pelvis = Vec3(0f, m.totalStandingHipY, 0f)
        val lAnk = Vec3(-m.hipHalfSpan * 1.08f, 0.03f, 0f)
        val rAnk = Vec3(m.hipHalfSpan * 1.08f, 0.03f, 0f)
        return buildStandingChain(m, pelvis, torsoLeanAngle = 0.02f, breatheY = breathe, lAnkleTarget = lAnk, rAnkleTarget = rAnk)
    }

    /**
     * Unified Bench-Press & Equipment Coordinate System:
     * - Floor plane at y = 0.0f.
     * - Bench pad top surface at y = 0.44f, steel frame legs seated squarely at y = 0.0f.
     * - Supine torso aligned along bench centerline with back/scapulae flush on pad (compensated by body thickness).
     * - Feet planted flat on floor (y = 0.03f) with realistic ~90° knee bend via 2-bone IK.
     * - Both hands pinned strictly to the single barbell mesh (or matched dumbbells) moving on a realistic J-curve arc.
     */
    private fun buildBenchPressPose(
        m: AnatomicalMetrics,
        rep: Float,
        equipment: Equipment
    ): SkeletonPose {
        val padTopY = 0.44f
        val bench = BenchGeometrySpec(
            padTopY = padTopY,
            padThickness = 0.065f,
            padHalfWidth = 0.145f,
            padMinZ = -0.34f,
            padMaxZ = 0.68f,
            uprightZ = 0.64f,
            uprightHalfSpanX = 0.48f
        )

        val pelvisY = padTopY + m.pelvisRadius * 0.76f
        val backY = padTopY + m.supineBackOffset
        val pelvis = Vec3(0f, pelvisY, -0.18f)
        // Slight natural lumbar arch in middle of spine, then scapulae flush on bench pad
        val spineMid = pelvis + Vec3(0f, 0.018f, m.lumbarLen)
        val ribcage = Vec3(0f, backY, pelvis.z + m.lumbarLen + m.ribcageLen)
        val neck = Vec3(0f, backY + 0.008f, ribcage.z + m.neckLen)
        val head = Vec3(0f, padTopY + m.headRadius * 0.92f, neck.z + m.headRadius * 1.15f)

        // Scapulae retracted slightly down into pad
        val clavCenter = ribcage + Vec3(0f, -0.012f, m.ribcageLen * 0.24f)
        val lClav = clavCenter + Vec3(-m.clavicleHalfSpan * 0.55f, 0f, 0f)
        val rClav = clavCenter + Vec3(m.clavicleHalfSpan * 0.55f, 0f, 0f)
        val lSh = clavCenter + Vec3(-m.clavicleHalfSpan - m.shoulderOffsetFromClavicle, 0f, 0f)
        val rSh = clavCenter + Vec3(m.clavicleHalfSpan + m.shoulderOffsetFromClavicle, 0f, 0f)

        // Planted feet on the floor with realistic athletic knee flexion
        val lHip = pelvis + Vec3(-m.hipHalfSpan, -0.01f, -0.02f)
        val rHip = pelvis + Vec3(m.hipHalfSpan, -0.01f, -0.02f)
        val footStanceX = (m.hipHalfSpan + 0.135f).coerceIn(0.21f, 0.30f)
        val footZ = pelvis.z - (m.thighLen * 0.92f)
        val lAnkTarget = Vec3(-footStanceX, 0.03f, footZ)
        val rAnkTarget = Vec3(footStanceX, 0.03f, footZ)

        val (lKnee, lAnk) = solveTwoBoneIK(lHip, lAnkTarget, m.thighLen, m.shinLen, Vec3(-0.22f, 0.65f, -0.75f))
        val (rKnee, rAnk) = solveTwoBoneIK(rHip, rAnkTarget, m.thighLen, m.shinLen, Vec3(0.22f, 0.65f, -0.75f))
        val lFoot = lAnk + Vec3(-0.18f, 0f, -1f).normalized() * m.footLen
        val rFoot = rAnk + Vec3(0.18f, 0f, -1f).normalized() * m.footLen

        // Realistic J-Curve Bar Arc:
        // Bottom (rep = 0): slight touch at mid-chest (z = ribcage.z - 0.055f)
        // Top (rep = 1): lockout stacked vertically above shoulder sockets (z = clavCenter.z + 0.015f)
        val chestTouchY = backY + m.chestSurfaceOffset + 0.025f
        val armReach = (m.upperArmLen + m.forearmLen) * 0.93f
        val lockoutY = lSh.y + armReach
        val touchZ = ribcage.z - 0.055f
        val lockoutZ = clavCenter.z + 0.015f

        // Smooth J-curve: bar sweeps slightly back toward shoulders early in the press
        val arcProgress = rep * rep * (3f - 2f * rep)
        val zArc = lerp(touchZ, lockoutZ, sqrt(arcProgress.coerceIn(0f, 1f)))
        val yArc = lerp(chestTouchY, lockoutY, arcProgress)

        val isBarbell = equipment == Equipment.BARBELL || equipment == Equipment.MACHINES || equipment == Equipment.CABLES
        val gripHalfW = if (isBarbell) {
            (m.clavicleHalfSpan + m.shoulderOffsetFromClavicle + 0.085f).coerceIn(0.24f, 0.36f)
        } else {
            (m.clavicleHalfSpan + m.shoulderOffsetFromClavicle + 0.03f).coerceIn(0.20f, 0.30f)
        }

        val lWristTarget = Vec3(-gripHalfW, yArc, zArc)
        val rWristTarget = Vec3(gripHalfW, yArc, zArc)

        // ~45° elbow tuck pole hint (outward + toward hips -Z + down toward floor)
        val lElbowPole = Vec3(-0.68f, -0.55f, -0.48f)
        val rElbowPole = Vec3(0.68f, -0.55f, -0.48f)
        val (lEl, lWr) = solveTwoBoneIK(lSh, lWristTarget, m.upperArmLen, m.forearmLen, lElbowPole)
        val (rEl, rWr) = solveTwoBoneIK(rSh, rWristTarget, m.upperArmLen, m.forearmLen, rElbowPole)

        // Hands wrap around bar / dumbbells
        val lHand = lWr + Vec3(0f, 0.035f, 0.02f).normalized() * (m.handLen * 0.65f)
        val rHand = rWr + Vec3(0f, 0.035f, 0.02f).normalized() * (m.handLen * 0.65f)

        val bar = if (isBarbell) {
            val midBar = (lWr + rWr) * 0.5f
            val barHalfLen = 0.62f
            Pair(Vec3(-barHalfLen, midBar.y, midBar.z), Vec3(barHalfLen, midBar.y, midBar.z))
        } else null

        val dbs = if (equipment == Equipment.DUMBBELLS) {
            listOf(
                Pair(lWr + Vec3(-0.085f, 0f, 0f), lWr + Vec3(0.085f, 0f, 0f)),
                Pair(rWr + Vec3(-0.085f, 0f, 0f), rWr + Vec3(0.085f, 0f, 0f))
            )
        } else emptyList()

        return SkeletonPose(
            pelvis = pelvis, spineMid = spineMid, ribcage = ribcage, neck = neck, head = head,
            lClavicle = lClav, rClavicle = rClav, lShoulder = lSh, rShoulder = rSh,
            lElbow = lEl, rElbow = rEl, lWrist = lWr, rWrist = rWr, lHand = lHand, rHand = rHand,
            lHip = lHip, rHip = rHip, lKnee = lKnee, rKnee = rKnee,
            lAnkle = lAnk, rAnkle = rAnk, lFoot = lFoot, rFoot = rFoot,
            benchSpec = bench,
            barEnds = bar,
            barHasPlates = equipment == Equipment.BARBELL || equipment == Equipment.MACHINES,
            dumbbells = dbs
        )
    }

    private fun buildSquatPose(
        m: AnatomicalMetrics,
        rep: Float,
        isGoblet: Boolean,
        equipment: Equipment
    ): SkeletonPose {
        val drop = rep * m.thighLen * 0.86f
        val hipBack = -rep * 0.19f * m.heightScale
        val lean = 0.06f + rep * 0.36f
        val pelvis = Vec3(0f, m.totalStandingHipY - drop, hipBack)
        val stanceW = m.hipHalfSpan * 1.24f
        val lAnk = Vec3(-stanceW, 0.03f, 0f)
        val rAnk = Vec3(stanceW, 0.03f, 0f)

        val base = buildStandingChain(
            m, pelvis, torsoLeanAngle = lean,
            lAnkleTarget = lAnk, rAnkleTarget = rAnk,
            lFootDir = Vec3(-0.22f, 0f, 0.98f).normalized(),
            rFootDir = Vec3(0.22f, 0f, 0.98f).normalized()
        )

        val lWristTarget: Vec3
        val rWristTarget: Vec3
        val poleL: Vec3
        val poleR: Vec3
        if (isGoblet) {
            lWristTarget = base.ribcage + Vec3(-0.055f, -0.02f, 0.22f)
            rWristTarget = base.ribcage + Vec3(0.055f, -0.02f, 0.22f)
            poleL = Vec3(-0.3f, -0.8f, 0.3f)
            poleR = Vec3(0.3f, -0.8f, 0.3f)
        } else {
            val gripW = (m.clavicleHalfSpan + m.shoulderOffsetFromClavicle + 0.11f)
            lWristTarget = base.neck + Vec3(-gripW, -0.03f, -0.08f)
            rWristTarget = base.neck + Vec3(gripW, -0.03f, -0.08f)
            poleL = Vec3(-0.4f, -0.85f, -0.35f)
            poleR = Vec3(0.4f, -0.85f, -0.35f)
        }

        val (lEl, lWr) = solveTwoBoneIK(base.lShoulder, lWristTarget, m.upperArmLen, m.forearmLen, poleL)
        val (rEl, rWr) = solveTwoBoneIK(base.rShoulder, rWristTarget, m.upperArmLen, m.forearmLen, poleR)

        val bar = if (!isGoblet && (equipment == Equipment.BARBELL || equipment == Equipment.SQUAT_RACK)) {
            val barCenter = base.neck + Vec3(0f, -0.02f, -0.08f)
            Pair(barCenter + Vec3(-0.62f, 0f, 0f), barCenter + Vec3(0.62f, 0f, 0f))
        } else null
        val kb = if (isGoblet) (lWr + rWr) * 0.5f + Vec3(0f, -0.04f, 0.02f) else null

        return base.copy(
            lElbow = lEl, rElbow = rEl, lWrist = lWr, rWrist = rWr,
            lHand = lWr + Vec3(0f, 0.04f, 0f), rHand = rWr + Vec3(0f, 0.04f, 0f),
            barEnds = bar, barHasPlates = bar != null, kettlebellPos = kb
        )
    }

    private fun buildDeadliftPose(m: AnatomicalMetrics, rep: Float, equipment: Equipment): SkeletonPose {
        val hipDrop = rep * m.thighLen * 0.36f
        val hipBack = -rep * 0.22f * m.heightScale
        val lean = 0.08f + rep * 0.92f
        val pelvis = Vec3(0f, m.totalStandingHipY - hipDrop, hipBack)
        val lAnk = Vec3(-m.hipHalfSpan * 1.05f, 0.03f, 0.02f)
        val rAnk = Vec3(m.hipHalfSpan * 1.05f, 0.03f, 0.02f)

        val base = buildStandingChain(m, pelvis, torsoLeanAngle = lean, lAnkleTarget = lAnk, rAnkleTarget = rAnk)

        val gripW = (m.clavicleHalfSpan + m.shoulderOffsetFromClavicle + 0.02f)
        val barZ = lerp(0.14f, 0.16f, rep)
        val barY = max(0.22f, base.lShoulder.y - (m.upperArmLen + m.forearmLen) * 0.95f)
        val lWristTarget = Vec3(-gripW, barY, barZ)
        val rWristTarget = Vec3(gripW, barY, barZ)

        val (lEl, lWr) = solveTwoBoneIK(base.lShoulder, lWristTarget, m.upperArmLen, m.forearmLen, Vec3(-0.2f, 0f, -0.9f))
        val (rEl, rWr) = solveTwoBoneIK(base.rShoulder, rWristTarget, m.upperArmLen, m.forearmLen, Vec3(0.2f, 0f, -0.9f))

        val bar = if (equipment == Equipment.BARBELL) {
            val mid = (lWr + rWr) * 0.5f
            Pair(Vec3(-0.58f, mid.y, mid.z), Vec3(0.58f, mid.y, mid.z))
        } else null
        val dbs = if (equipment == Equipment.DUMBBELLS) listOf(
            Pair(lWr + Vec3(-0.08f, 0f, 0f), lWr + Vec3(0.08f, 0f, 0f)),
            Pair(rWr + Vec3(-0.08f, 0f, 0f), rWr + Vec3(0.08f, 0f, 0f))
        ) else emptyList()

        return base.copy(
            lElbow = lEl, rElbow = rEl, lWrist = lWr, rWrist = rWr,
            lHand = lWr + Vec3(0f, -m.handLen * 0.6f, 0f),
            rHand = rWr + Vec3(0f, -m.handLen * 0.6f, 0f),
            barEnds = bar, barHasPlates = bar != null, dumbbells = dbs
        )
    }

    private fun buildFloorPressPose(m: AnatomicalMetrics, rep: Float, isPlank: Boolean): SkeletonPose {
        val chestH = if (isPlank) 0.25f else lerp(0.42f, 0.16f, rep)
        val footY = 0.05f
        val bodySpanZ = (m.thighLen + m.shinLen + m.lumbarLen + m.ribcageLen) * 0.85f
        val ankleZ = -bodySpanZ * 0.56f
        val shoulderZ = bodySpanZ * 0.36f

        val lAnk = Vec3(-m.hipHalfSpan * 0.72f, footY, ankleZ)
        val rAnk = Vec3(m.hipHalfSpan * 0.72f, footY, ankleZ)
        val lFoot = lAnk + Vec3(0f, -0.025f, -0.08f)
        val rFoot = rAnk + Vec3(0f, -0.025f, -0.08f)

        val shoulderCenter = Vec3(0f, chestH, shoulderZ)
        val ankleCenter = Vec3(0f, footY + 0.03f, ankleZ)
        val plankDir = (shoulderCenter - ankleCenter).normalized()
        val plankUp = Vec3(0f, plankDir.z, -plankDir.y).normalized()

        val pelvis = lerpVec3(ankleCenter, shoulderCenter, 0.52f)
        val spineMid = pelvis + plankDir * m.lumbarLen
        val ribcage = spineMid + plankDir * m.ribcageLen
        val neck = ribcage + plankDir * m.neckLen
        val head = neck + plankDir * (m.headRadius * 1.15f) + plankUp * 0.02f

        val clavCenter = ribcage + plankDir * (m.ribcageLen * 0.22f)
        val lClav = clavCenter + Vec3(-m.clavicleHalfSpan * 0.55f, 0f, 0f)
        val rClav = clavCenter + Vec3(m.clavicleHalfSpan * 0.55f, 0f, 0f)
        val lSh = clavCenter + Vec3(-m.clavicleHalfSpan - m.shoulderOffsetFromClavicle, 0f, 0f)
        val rSh = clavCenter + Vec3(m.clavicleHalfSpan + m.shoulderOffsetFromClavicle, 0f, 0f)

        val lHip = pelvis + Vec3(-m.hipHalfSpan * 0.9f, 0f, 0f)
        val rHip = pelvis + Vec3(m.hipHalfSpan * 0.9f, 0f, 0f)
        val (lKnee, lAnkSolved) = solveTwoBoneIK(lHip, lAnk, m.thighLen, m.shinLen, Vec3(-0.05f, 0.9f, 0.3f))
        val (rKnee, rAnkSolved) = solveTwoBoneIK(rHip, rAnk, m.thighLen, m.shinLen, Vec3(0.05f, 0.9f, 0.3f))

        val lWrTarget = Vec3(lSh.x - 0.02f, 0.03f, clavCenter.z + 0.02f)
        val rWrTarget = Vec3(rSh.x + 0.02f, 0.03f, clavCenter.z + 0.02f)
        val (lEl, lWr) = if (isPlank) {
            Pair(Vec3(lSh.x, 0.055f, clavCenter.z - 0.04f), Vec3(lSh.x, 0.04f, clavCenter.z + m.forearmLen * 0.88f))
        } else {
            solveTwoBoneIK(lSh, lWrTarget, m.upperArmLen, m.forearmLen, Vec3(-0.6f, 0.4f, -0.7f))
        }
        val (rEl, rWr) = if (isPlank) {
            Pair(Vec3(rSh.x, 0.055f, clavCenter.z - 0.04f), Vec3(rSh.x, 0.04f, clavCenter.z + m.forearmLen * 0.88f))
        } else {
            solveTwoBoneIK(rSh, rWrTarget, m.upperArmLen, m.forearmLen, Vec3(0.6f, 0.4f, -0.7f))
        }

        return SkeletonPose(
            pelvis, spineMid, ribcage, neck, head,
            lClav, rClav, lSh, rSh, lEl, rEl, lWr, rWr,
            lWr + Vec3(0f, 0f, m.handLen * 0.7f), rWr + Vec3(0f, 0f, m.handLen * 0.7f),
            lHip, rHip, lKnee, rKnee, lAnkSolved, rAnkSolved, lFoot, rFoot
        )
    }

    private fun buildVerticalPullPose(m: AnatomicalMetrics, rep: Float, isPullUp: Boolean): SkeletonPose {
        val lift = if (isPullUp) rep * 0.34f * m.heightScale else 0f
        val pelvis = Vec3(0f, m.totalStandingHipY + (if (isPullUp) 0.22f + lift else -0.22f), 0f)
        val lAnk = if (isPullUp) Vec3(-m.hipHalfSpan, pelvis.y - m.thighLen - m.shinLen * 0.65f, -0.18f) else Vec3(-m.hipHalfSpan, 0.03f, 0.35f)
        val rAnk = if (isPullUp) Vec3(m.hipHalfSpan, pelvis.y - m.thighLen - m.shinLen * 0.65f, -0.18f) else Vec3(m.hipHalfSpan, 0.03f, 0.35f)

        val base = buildStandingChain(m, pelvis, torsoLeanAngle = -0.10f, lAnkleTarget = lAnk, rAnkleTarget = rAnk)
        val barY = if (isPullUp) {
            m.totalStandingHipY + 0.22f + m.lumbarLen + m.ribcageLen + m.upperArmLen + m.forearmLen + 0.08f
        } else {
            base.ribcage.y + lerp(m.upperArmLen + m.forearmLen + 0.04f, 0.14f, rep)
        }
        val gripW = (m.clavicleHalfSpan + m.shoulderOffsetFromClavicle) * 1.38f
        val lWristTarget = Vec3(-gripW, barY, 0.06f)
        val rWristTarget = Vec3(gripW, barY, 0.06f)
        val (lEl, lWr) = solveTwoBoneIK(base.lShoulder, lWristTarget, m.upperArmLen, m.forearmLen, Vec3(-0.7f, -0.3f, 0.4f))
        val (rEl, rWr) = solveTwoBoneIK(base.rShoulder, rWristTarget, m.upperArmLen, m.forearmLen, Vec3(0.7f, -0.3f, 0.4f))

        return base.copy(
            lElbow = lEl, rElbow = rEl, lWrist = lWr, rWrist = rWr,
            lHand = lWr + Vec3(0f, m.handLen * 0.5f, 0f),
            rHand = rWr + Vec3(0f, m.handLen * 0.5f, 0f),
            pullupBar = Pair(Vec3(-0.62f, barY, 0.06f), Vec3(0.62f, barY, 0.06f))
        )
    }

    private fun buildRowPose(m: AnatomicalMetrics, rep: Float, equipment: Equipment): SkeletonPose {
        val pelvis = Vec3(0f, m.totalStandingHipY - 0.10f, -0.16f)
        val lAnk = Vec3(-m.hipHalfSpan * 1.05f, 0.03f, 0.02f)
        val rAnk = Vec3(m.hipHalfSpan * 1.05f, 0.03f, 0.02f)
        val base = buildStandingChain(m, pelvis, torsoLeanAngle = 0.85f, lAnkleTarget = lAnk, rAnkleTarget = rAnk)

        val gripW = (m.clavicleHalfSpan + m.shoulderOffsetFromClavicle) * 0.96f
        val lowL = base.lShoulder + Vec3(0f, -(m.upperArmLen + m.forearmLen) * 0.94f, 0.03f)
        val lowR = base.rShoulder + Vec3(0f, -(m.upperArmLen + m.forearmLen) * 0.94f, 0.03f)
        val highL = base.spineMid + Vec3(-gripW, -0.05f, 0.08f)
        val highR = base.spineMid + Vec3(gripW, -0.05f, 0.08f)

        val (lEl, lWr) = solveTwoBoneIK(base.lShoulder, lerpVec3(lowL, highL, rep), m.upperArmLen, m.forearmLen, Vec3(-0.35f, 0.6f, -0.7f))
        val (rEl, rWr) = solveTwoBoneIK(base.rShoulder, lerpVec3(lowR, highR, rep), m.upperArmLen, m.forearmLen, Vec3(0.35f, 0.6f, -0.7f))

        val bar = if (equipment == Equipment.BARBELL) {
            val mid = (lWr + rWr) * 0.5f
            Pair(Vec3(-0.56f, mid.y, mid.z), Vec3(0.56f, mid.y, mid.z))
        } else null
        val dbs = if (equipment == Equipment.DUMBBELLS) listOf(
            Pair(lWr + Vec3(0f, 0f, -0.08f), lWr + Vec3(0f, 0f, 0.08f)),
            Pair(rWr + Vec3(0f, 0f, -0.08f), rWr + Vec3(0f, 0f, 0.08f))
        ) else emptyList()

        return base.copy(
            lElbow = lEl, rElbow = rEl, lWrist = lWr, rWrist = rWr,
            barEnds = bar, barHasPlates = bar != null, dumbbells = dbs
        )
    }

    private fun buildOverheadPressPose(m: AnatomicalMetrics, rep: Float): SkeletonPose {
        val base = buildIdlePose(m, 0f)
        val lBottom = base.lShoulder + Vec3(-0.04f, 0.08f, 0.12f)
        val rBottom = base.rShoulder + Vec3(0.04f, 0.08f, 0.12f)
        val lTop = base.lShoulder + Vec3(0.02f, (m.upperArmLen + m.forearmLen) * 0.94f, 0.02f)
        val rTop = base.rShoulder + Vec3(-0.02f, (m.upperArmLen + m.forearmLen) * 0.94f, 0.02f)

        val (lEl, lWr) = solveTwoBoneIK(base.lShoulder, lerpVec3(lBottom, lTop, rep), m.upperArmLen, m.forearmLen, Vec3(-0.5f, -0.4f, 0.7f))
        val (rEl, rWr) = solveTwoBoneIK(base.rShoulder, lerpVec3(rBottom, rTop, rep), m.upperArmLen, m.forearmLen, Vec3(0.5f, -0.4f, 0.7f))
        val dbs = listOf(
            Pair(lWr + Vec3(-0.08f, 0f, 0f), lWr + Vec3(0.08f, 0f, 0f)),
            Pair(rWr + Vec3(-0.08f, 0f, 0f), rWr + Vec3(0.08f, 0f, 0f))
        )
        return base.copy(
            lElbow = lEl, rElbow = rEl, lWrist = lWr, rWrist = rWr,
            lHand = lWr + Vec3(0f, m.handLen * 0.55f, 0f),
            rHand = rWr + Vec3(0f, m.handLen * 0.55f, 0f),
            dumbbells = dbs
        )
    }

    private fun buildLateralRaisePose(m: AnatomicalMetrics, rep: Float): SkeletonPose {
        val base = buildIdlePose(m, 0f)
        val angle = lerp(0.18f, 1.52f, rep)
        val reach = (m.upperArmLen + m.forearmLen) * 0.94f
        val lWrTarget = base.lShoulder + Vec3(-sin(angle) * reach, -cos(angle) * reach, 0.14f * rep)
        val rWrTarget = base.rShoulder + Vec3(sin(angle) * reach, -cos(angle) * reach, 0.14f * rep)
        val (lEl, lWr) = solveTwoBoneIK(base.lShoulder, lWrTarget, m.upperArmLen, m.forearmLen, Vec3(-0.2f, 0.3f, -0.8f))
        val (rEl, rWr) = solveTwoBoneIK(base.rShoulder, rWrTarget, m.upperArmLen, m.forearmLen, Vec3(0.2f, 0.3f, -0.8f))
        val dbs = listOf(
            Pair(lWr + Vec3(0f, 0f, -0.08f), lWr + Vec3(0f, 0f, 0.08f)),
            Pair(rWr + Vec3(0f, 0f, -0.08f), rWr + Vec3(0f, 0f, 0.08f))
        )
        return base.copy(lElbow = lEl, rElbow = rEl, lWrist = lWr, rWrist = rWr, dumbbells = dbs)
    }

    private fun buildBicepCurlPose(m: AnatomicalMetrics, rep: Float): SkeletonPose {
        val base = buildIdlePose(m, 0f)
        val lEl = base.lShoulder + Vec3(-0.025f, -m.upperArmLen, 0.02f)
        val rEl = base.rShoulder + Vec3(0.025f, -m.upperArmLen, 0.02f)
        val curlAngle = lerp(0.18f, 2.25f, rep)
        val lWr = lEl + Vec3(0f, -cos(curlAngle) * m.forearmLen, sin(curlAngle) * m.forearmLen)
        val rWr = rEl + Vec3(0f, -cos(curlAngle) * m.forearmLen, sin(curlAngle) * m.forearmLen)
        val dbs = listOf(
            Pair(lWr + Vec3(-0.08f, 0f, 0f), lWr + Vec3(0.08f, 0f, 0f)),
            Pair(rWr + Vec3(-0.08f, 0f, 0f), rWr + Vec3(0.08f, 0f, 0f))
        )
        return base.copy(
            lElbow = lEl, rElbow = rEl, lWrist = lWr, rWrist = rWr,
            lHand = lWr + (lWr - lEl).normalized() * (m.handLen * 0.65f),
            rHand = rWr + (rWr - rEl).normalized() * (m.handLen * 0.65f),
            dumbbells = dbs
        )
    }

    private fun buildTricepPushdownPose(m: AnatomicalMetrics, rep: Float): SkeletonPose {
        val base = buildIdlePose(m, 0f)
        val lEl = base.lShoulder + Vec3(-0.02f, -m.upperArmLen * 0.96f, 0.05f)
        val rEl = base.rShoulder + Vec3(0.02f, -m.upperArmLen * 0.96f, 0.05f)
        val angle = lerp(2.10f, 0.14f, rep)
        val lWr = lEl + Vec3(0.03f, -cos(angle) * m.forearmLen, sin(angle) * m.forearmLen)
        val rWr = rEl + Vec3(-0.03f, -cos(angle) * m.forearmLen, sin(angle) * m.forearmLen)
        val bar = Pair(lWr + Vec3(-0.14f, 0f, 0f), rWr + Vec3(0.14f, 0f, 0f))
        return base.copy(lElbow = lEl, rElbow = rEl, lWrist = lWr, rWrist = rWr, barEnds = bar)
    }

    private fun buildLungePose(m: AnatomicalMetrics, rep: Float, equipment: Equipment): SkeletonPose {
        val drop = rep * m.thighLen * 0.68f
        val pelvis = Vec3(0f, m.totalStandingHipY - drop, 0f)
        val lAnk = Vec3(-m.hipHalfSpan, 0.03f, 0.34f * m.heightScale)
        val rAnk = Vec3(m.hipHalfSpan, 0.03f + rep * 0.04f, -0.35f * m.heightScale)
        val base = buildStandingChain(m, pelvis, torsoLeanAngle = 0.08f, lAnkleTarget = lAnk, rAnkleTarget = rAnk)
        val dbs = if (equipment == Equipment.DUMBBELLS) listOf(
            Pair(base.lWrist + Vec3(0f, 0f, -0.08f), base.lWrist + Vec3(0f, 0f, 0.08f)),
            Pair(base.rWrist + Vec3(0f, 0f, -0.08f), base.rWrist + Vec3(0f, 0f, 0.08f))
        ) else emptyList()
        return base.copy(dumbbells = dbs)
    }

    private fun buildKettlebellSwingPose(m: AnatomicalMetrics, rep: Float): SkeletonPose {
        val hinge = 1f - rep
        val pelvis = Vec3(0f, m.totalStandingHipY - hinge * 0.14f, -hinge * 0.18f)
        val lAnk = Vec3(-m.hipHalfSpan * 1.18f, 0.03f, 0f)
        val rAnk = Vec3(m.hipHalfSpan * 1.18f, 0.03f, 0f)
        val base = buildStandingChain(m, pelvis, torsoLeanAngle = hinge * 0.85f, lAnkleTarget = lAnk, rAnkleTarget = rAnk)

        val swingAngle = lerp(-0.35f, 1.52f, rep)
        val reach = (m.upperArmLen + m.forearmLen) * 0.94f
        val centerSh = (base.lShoulder + base.rShoulder) * 0.5f
        val kbCenter = centerSh + Vec3(0f, -cos(swingAngle) * reach, sin(swingAngle) * reach)
        val (lEl, lWr) = solveTwoBoneIK(base.lShoulder, kbCenter + Vec3(-0.04f, 0f, 0f), m.upperArmLen, m.forearmLen, Vec3(-0.2f, -0.8f, -0.4f))
        val (rEl, rWr) = solveTwoBoneIK(base.rShoulder, kbCenter + Vec3(0.04f, 0f, 0f), m.upperArmLen, m.forearmLen, Vec3(0.2f, -0.8f, -0.4f))

        return base.copy(
            lElbow = lEl, rElbow = rEl, lWrist = lWr, rWrist = rWr,
            kettlebellPos = kbCenter + Vec3(0f, -0.045f, 0.03f)
        )
    }

    private fun buildDipPose(m: AnatomicalMetrics, rep: Float): SkeletonPose {
        val dip = rep * 0.25f * m.heightScale
        val pelvis = Vec3(0f, m.totalStandingHipY + 0.12f - dip, 0f)
        val lAnk = Vec3(-m.hipHalfSpan, pelvis.y - m.thighLen - m.shinLen * 0.65f, -0.22f)
        val rAnk = Vec3(m.hipHalfSpan, pelvis.y - m.thighLen - m.shinLen * 0.65f, -0.22f)
        val base = buildStandingChain(m, pelvis, torsoLeanAngle = 0.16f, lAnkleTarget = lAnk, rAnkleTarget = rAnk)

        val barY = m.totalStandingHipY + 0.12f + m.lumbarLen * 0.8f
        val gripW = (m.clavicleHalfSpan + m.shoulderOffsetFromClavicle) * 1.12f
        val (lEl, lWr) = solveTwoBoneIK(base.lShoulder, Vec3(-gripW, barY, 0.04f), m.upperArmLen, m.forearmLen, Vec3(-0.4f, 0.3f, -0.85f))
        val (rEl, rWr) = solveTwoBoneIK(base.rShoulder, Vec3(gripW, barY, 0.04f), m.upperArmLen, m.forearmLen, Vec3(0.4f, 0.3f, -0.85f))
        return base.copy(lElbow = lEl, rElbow = rEl, lWrist = lWr, rWrist = rWr)
    }

    /**
     * Builds smooth tapered anatomical capsule segments for the hierarchical mannequin rig.
     */
    fun buildSegments(pose: SkeletonPose, body: BodyProfile): List<BodySegment> {
        val m = computeMetrics(body)
        return listOf(
            // Core & Spine
            BodySegment(pose.pelvis, pose.spineMid, m.pelvisRadius, m.waistRadius * 0.96f, m.waistRadius, MuscleGroup.CORE, MuscleGroup.HAMSTRINGS_GLUTES, flattenZRatio = 0.78f),
            BodySegment(pose.spineMid, pose.ribcage, m.waistRadius, m.chestRadius * 0.92f, m.chestRadius, MuscleGroup.CHEST, MuscleGroup.BACK, flattenZRatio = 0.72f),
            BodySegment(pose.ribcage, pose.neck, m.chestRadius * 0.50f, m.chestRadius * 0.36f, 0.048f, MuscleGroup.BACK, MuscleGroup.SHOULDERS, flattenZRatio = 0.82f),
            BodySegment(pose.neck, pose.head, 0.048f, m.headRadius * 0.95f, m.headRadius * 0.86f, isHead = true),
            // Clavicles (shoulder girdle bridge so shoulders never float)
            BodySegment(pose.lClavicle, pose.lShoulder, 0.048f, 0.046f, m.upperArmRadius * 1.10f, MuscleGroup.SHOULDERS),
            BodySegment(pose.rClavicle, pose.rShoulder, 0.048f, 0.046f, m.upperArmRadius * 1.10f, MuscleGroup.SHOULDERS),
            // Left Arm (Shoulder -> Elbow -> Wrist -> Hand)
            BodySegment(pose.lShoulder, pose.lElbow, m.upperArmRadius * 1.15f, m.upperArmRadius * 1.22f, m.upperArmRadius * 0.84f, MuscleGroup.ARMS, MuscleGroup.SHOULDERS),
            BodySegment(pose.lElbow, pose.lWrist, m.forearmRadius * 1.06f, m.forearmRadius * 0.96f, m.forearmRadius * 0.68f, MuscleGroup.ARMS),
            BodySegment(pose.lWrist, pose.lHand, m.handRadius, m.handRadius * 0.92f, m.handRadius * 0.58f),
            // Right Arm
            BodySegment(pose.rShoulder, pose.rElbow, m.upperArmRadius * 1.15f, m.upperArmRadius * 1.22f, m.upperArmRadius * 0.84f, MuscleGroup.ARMS, MuscleGroup.SHOULDERS),
            BodySegment(pose.rElbow, pose.rWrist, m.forearmRadius * 1.06f, m.forearmRadius * 0.96f, m.forearmRadius * 0.68f, MuscleGroup.ARMS),
            BodySegment(pose.rWrist, pose.rHand, m.handRadius, m.handRadius * 0.92f, m.handRadius * 0.58f),
            // Hip bridges & Left Leg (Hip -> Knee -> Ankle -> Foot)
            BodySegment(pose.pelvis, pose.lHip, m.pelvisRadius * 0.68f, m.pelvisRadius * 0.64f, m.thighRadius * 0.88f, MuscleGroup.HAMSTRINGS_GLUTES),
            BodySegment(pose.pelvis, pose.rHip, m.pelvisRadius * 0.68f, m.pelvisRadius * 0.64f, m.thighRadius * 0.88f, MuscleGroup.HAMSTRINGS_GLUTES),
            BodySegment(pose.lHip, pose.lKnee, m.thighRadius * 1.06f, m.thighRadius * 0.98f, m.thighRadius * 0.68f, MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS_GLUTES),
            BodySegment(pose.lKnee, pose.lAnkle, m.calfRadius * 0.96f, m.calfRadius * 1.08f, m.calfRadius * 0.58f, MuscleGroup.HAMSTRINGS_GLUTES),
            BodySegment(pose.lAnkle, pose.lFoot, m.footRadius, m.footRadius * 0.90f, m.footRadius * 0.65f),
            // Right Leg
            BodySegment(pose.rHip, pose.rKnee, m.thighRadius * 1.06f, m.thighRadius * 0.98f, m.thighRadius * 0.68f, MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS_GLUTES),
            BodySegment(pose.rKnee, pose.rAnkle, m.calfRadius * 0.96f, m.calfRadius * 1.08f, m.calfRadius * 0.58f, MuscleGroup.HAMSTRINGS_GLUTES),
            BodySegment(pose.rAnkle, pose.rFoot, m.footRadius, m.footRadius * 0.90f, m.footRadius * 0.65f)
        )
    }

    /**
     * Joint pivot spheres eliminate seams and gaps at every rotating articulation.
     */
    fun buildJointSpheres(pose: SkeletonPose, body: BodyProfile): List<JointSphere> {
        val m = computeMetrics(body)
        return listOf(
            JointSphere(pose.lShoulder, m.upperArmRadius * 1.16f, MuscleGroup.SHOULDERS),
            JointSphere(pose.rShoulder, m.upperArmRadius * 1.16f, MuscleGroup.SHOULDERS),
            JointSphere(pose.lElbow, m.forearmRadius * 1.02f, MuscleGroup.ARMS),
            JointSphere(pose.rElbow, m.forearmRadius * 1.02f, MuscleGroup.ARMS),
            JointSphere(pose.lWrist, m.handRadius * 0.96f),
            JointSphere(pose.rWrist, m.handRadius * 0.96f),
            JointSphere(pose.lHip, m.thighRadius * 0.86f, MuscleGroup.HAMSTRINGS_GLUTES),
            JointSphere(pose.rHip, m.thighRadius * 0.86f, MuscleGroup.HAMSTRINGS_GLUTES),
            JointSphere(pose.lKnee, m.thighRadius * 0.68f, MuscleGroup.QUADS),
            JointSphere(pose.rKnee, m.thighRadius * 0.68f, MuscleGroup.QUADS),
            JointSphere(pose.lAnkle, m.footRadius * 0.94f),
            JointSphere(pose.rAnkle, m.footRadius * 0.94f)
        )
    }

    /**
     * Computes bounding center and radius across the entire articulated rig + active bench/equipment
     * so camera auto-fit keeps everything cleanly centered at all body scales.
     */
    fun computeRigBounds(pose: SkeletonPose): RigBounds {
        val pts = mutableListOf(
            pose.pelvis, pose.spineMid, pose.ribcage, pose.neck, pose.head,
            pose.lShoulder, pose.rShoulder, pose.lElbow, pose.rElbow,
            pose.lWrist, pose.rWrist, pose.lHand, pose.rHand,
            pose.lHip, pose.rHip, pose.lKnee, pose.rKnee,
            pose.lAnkle, pose.rAnkle, pose.lFoot, pose.rFoot
        )
        pose.barEnds?.let { (a, b) -> pts.add(a); pts.add(b) }
        pose.pullupBar?.let { (a, b) -> pts.add(a); pts.add(b) }
        pose.benchSpec?.let { b ->
            pts.add(Vec3(-b.padHalfWidth, 0f, b.padMinZ))
            pts.add(Vec3(b.padHalfWidth, b.padTopY, b.padMaxZ))
            pts.add(Vec3(-b.uprightHalfSpanX, 0f, b.uprightZ))
            pts.add(Vec3(b.uprightHalfSpanX, b.padTopY + 0.5f, b.uprightZ))
        }

        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (p in pts) {
            minX = min(minX, p.x); maxX = max(maxX, p.x)
            minY = min(minY, p.y); maxY = max(maxY, p.y)
            minZ = min(minZ, p.z); maxZ = max(maxZ, p.z)
        }
        val center = Vec3((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f)
        val dx = (maxX - minX) * 0.5f + 0.16f
        val dy = (maxY - minY) * 0.5f + 0.16f
        val dz = (maxZ - minZ) * 0.5f + 0.16f
        val radius = sqrt(dx * dx + dy * dy + dz * dz).coerceIn(0.65f, 1.85f)
        return RigBounds(center, radius)
    }

    fun getAnchorPosition(pose: SkeletonPose, anchor: JointCalloutAnchor): Vec3 = when (anchor) {
        JointCalloutAnchor.CHEST_SCAPULA -> pose.ribcage
        JointCalloutAnchor.ELBOW_PATH -> pose.rElbow
        JointCalloutAnchor.LUMBAR_NEUTRAL -> pose.spineMid
        JointCalloutAnchor.KNEE_TRACKING -> pose.rKnee
        JointCalloutAnchor.SHOULDER_STACK -> pose.rShoulder
        JointCalloutAnchor.HIP_HINGE -> pose.pelvis
        JointCalloutAnchor.CORE_BRACE -> pose.spineMid
    }
}
