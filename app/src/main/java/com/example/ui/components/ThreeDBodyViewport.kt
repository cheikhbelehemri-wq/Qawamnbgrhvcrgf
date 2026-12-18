package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AnimationKey
import com.example.model.BodyProfile
import com.example.model.Equipment
import com.example.model.ExerciseDefinition
import com.example.model.JointCalloutAnchor
import com.example.three_d.BenchGeometrySpec
import com.example.three_d.BodyTwin3DEngine
import com.example.three_d.CameraPreset
import com.example.three_d.GlbAssetLoader
import com.example.three_d.GlbSlotState
import com.example.three_d.Vec3
import com.example.three_d.lerp
import com.example.three_d.lerpVec3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class ProjectedPoint(val x: Float, val y: Float, val depth: Float, val persp: Float)

private sealed interface RenderPrimitive {
    val depth: Float

    data class QuadFace(
        val points: List<Offset>,
        val fillColor: Color,
        val strokeColor: Color,
        override val depth: Float
    ) : RenderPrimitive

    data class SpherePrimitive(
        val center: Offset,
        val radius: Float,
        val highlightColor: Color,
        val midColor: Color,
        val shadowColor: Color,
        override val depth: Float
    ) : RenderPrimitive

    data class BarCylinder(
        val p1: Offset,
        val p2: Offset,
        val widthPx: Float,
        val color: Color,
        override val depth: Float
    ) : RenderPrimitive
}

@Composable
fun ThreeDBodyViewport(
    bodyProfile: BodyProfile,
    activeExercise: ExerciseDefinition?,
    isArabic: Boolean,
    modifier: Modifier = Modifier,
    compactMode: Boolean = false,
    initialYaw: Float = CameraPreset.THREE_QUARTER.yaw,
    customGlbUri: android.net.Uri? = null
) {
    val context = LocalContext.current
    var selectedPreset by remember { mutableStateOf<CameraPreset?>(CameraPreset.THREE_QUARTER) }
    var targetYaw by remember { mutableFloatStateOf(initialYaw) }
    var targetPitch by remember { mutableFloatStateOf(CameraPreset.THREE_QUARTER.pitch) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var isWireframe by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var slowMo by remember { mutableStateOf(false) }
    var showCallouts by remember { mutableStateOf(true) }

    val yaw by animateFloatAsState(
        targetValue = targetYaw,
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.85f),
        label = "camera_yaw"
    )
    val pitch by animateFloatAsState(
        targetValue = targetPitch,
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.85f),
        label = "camera_pitch"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "3d_rep_cycle")
    val rawPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (slowMo) 4400 else 2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rep_phase"
    )
    var pausedPhase by remember { mutableFloatStateOf(0.25f) }
    val activePhase = if (isPlaying) {
        pausedPhase = rawPhase
        rawPhase
    } else {
        pausedPhase
    }

    val animKey = activeExercise?.animationKey ?: AnimationKey.IDLE
    val equipment = activeExercise?.equipmentRequired ?: Equipment.BODYWEIGHT
    val targetMuscle = activeExercise?.targetMuscle
    val jointAnchor = activeExercise?.jointAnchor ?: JointCalloutAnchor.CHEST_SCAPULA

    // Clean GLB/GLTF loader slot with graceful fallback to procedural articulated mannequin
    val glbSlotState = remember(animKey, customGlbUri) {
        GlbAssetLoader.resolveForExercise(context, animKey, customGlbUri)
    }
    var glbRuntimeFailed by remember(glbSlotState) { mutableStateOf(false) }
    var preferProcedural by remember { mutableStateOf(false) }
    val useGlbRenderer = glbSlotState is GlbSlotState.GlbAssetReady && !glbRuntimeFailed && !preferProcedural

    // Reference bounds keep auto-fit framing rock-steady across animation phases
    val referenceBounds = remember(animKey, bodyProfile, equipment) {
        val refPose = BodyTwin3DEngine.computePose(animKey, 0.25f, bodyProfile, equipment)
        BodyTwin3DEngine.computeRigBounds(refPose)
    }

    val bgSurface = MaterialTheme.colorScheme.surfaceContainerLow
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.34f)
    val accentVolt = MaterialTheme.colorScheme.primary
    val mannequinNeutral = Color(0xFFB4BFCE)
    val mannequinOutline = MaterialTheme.colorScheme.surfaceVariant
    val equipmentSteel = Color(0xFF7D8899)
    val benchPadColor = Color(0xFF282E38)
    val propHighlight = MaterialTheme.colorScheme.tertiary
    val wireEdgeColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)

    var anchorScreenPos by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bgSurface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    selectedPreset = null
                    targetYaw += dragAmount.x * 0.0085f
                    targetPitch = (targetPitch + dragAmount.y * 0.0065f).coerceIn(-0.20f, 1.32f)
                }
            }
            .testTag("three_d_viewport")
    ) {
        if (useGlbRenderer) {
            GlbNativeViewport(
                glbReady = glbSlotState as GlbSlotState.GlbAssetReady,
                bodyProfile = bodyProfile,
                animKey = animKey,
                targetMuscle = targetMuscle,
                yaw = yaw,
                pitch = pitch,
                zoom = zoom,
                isWireframe = isWireframe,
                isPlaying = isPlaying,
                slowMo = slowMo,
                bgColor = bgSurface,
                accentColor = accentVolt,
                customGlbUri = customGlbUri,
                onFallbackToProcedural = { glbRuntimeFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pose = BodyTwin3DEngine.computePose(animKey, activePhase, bodyProfile, equipment)
            val segments = BodyTwin3DEngine.buildSegments(pose, bodyProfile)
            val jointSpheres = BodyTwin3DEngine.buildJointSpheres(pose, bodyProfile)

            // Auto-fit camera framing centered on full rig + equipment bounds
            val boundsCenter = referenceBounds.center
            val centerX = size.width * 0.5f
            val centerY = size.height * (if (compactMode) 0.52f else 0.50f)
            val fitScale = (size.minDimension * (if (compactMode) 0.42f else 0.40f)) / referenceBounds.radius.coerceAtLeast(0.72f)
            val baseScale = fitScale * zoom

            val cy = cos(yaw)
            val sy = sin(yaw)
            val cp = cos(pitch)
            val sp = sin(pitch)

            fun rotateToCamera(v: Vec3): Vec3 {
                val rel = v - boundsCenter
                val rx = rel.x * cy - rel.z * sy
                val rz0 = rel.x * sy + rel.z * cy
                val ry = rel.y * cp - rz0 * sp
                val rz = rel.y * sp + rz0 * cp
                return Vec3(rx, ry, rz)
            }

            fun rotateNormal(n: Vec3): Vec3 {
                val rx = n.x * cy - n.z * sy
                val rz0 = n.x * sy + n.z * cy
                val ry = n.y * cp - rz0 * sp
                val rz = n.y * sp + rz0 * cp
                return Vec3(rx, ry, rz)
            }

            fun project(v: Vec3): ProjectedPoint {
                val cam = rotateToCamera(v)
                val camDist = 3.8f
                val persp = camDist / (camDist - cam.z).coerceAtLeast(0.95f)
                return ProjectedPoint(
                    x = centerX + cam.x * baseScale * persp,
                    y = centerY - cam.y * baseScale * persp,
                    depth = cam.z,
                    persp = persp
                )
            }

            // 1. Floor Grid at y = 0.0
            val gridSteps = 5
            val gridSpan = 1.05f
            for (i in -gridSteps..gridSteps) {
                val t = i * (gridSpan / gridSteps)
                val p1 = project(Vec3(t, 0f, -gridSpan))
                val p2 = project(Vec3(t, 0f, gridSpan))
                drawLine(gridColor, Offset(p1.x, p1.y), Offset(p2.x, p2.y), strokeWidth = 1.2f)

                val q1 = project(Vec3(-gridSpan, 0f, t))
                val q2 = project(Vec3(gridSpan, 0f, t))
                drawLine(gridColor, Offset(q1.x, q1.y), Offset(q2.x, q2.y), strokeWidth = 1.2f)
            }

            val lightDir = Vec3(0.45f, 0.78f, 0.44f).normalized()
            val primitives = ArrayList<RenderPrimitive>(segments.size * 18 + 32)

            fun addBoxFaces(
                minX: Float, maxX: Float,
                minY: Float, maxY: Float,
                minZ: Float, maxZ: Float,
                fillBase: Color,
                strokeBase: Color
            ) {
                val v = arrayOf(
                    Vec3(minX, minY, minZ), Vec3(maxX, minY, minZ),
                    Vec3(maxX, maxY, minZ), Vec3(minX, maxY, minZ),
                    Vec3(minX, minY, maxZ), Vec3(maxX, minY, maxZ),
                    Vec3(maxX, maxY, maxZ), Vec3(minX, maxY, maxZ)
                )
                val quads = arrayOf(
                    intArrayOf(3, 2, 6, 7), // Top (+Y)
                    intArrayOf(0, 4, 5, 1), // Bottom (-Y)
                    intArrayOf(4, 7, 6, 5), // Front (+Z)
                    intArrayOf(1, 2, 3, 0), // Back (-Z)
                    intArrayOf(1, 5, 6, 2), // Right (+X)
                    intArrayOf(0, 3, 7, 4)  // Left (-X)
                )
                for (q in quads) {
                    val v0 = v[q[0]]; val v1 = v[q[1]]; val v2 = v[q[2]]; val v3 = v[q[3]]
                    val n = (v1 - v0).cross(v3 - v0).normalized()
                    val camN = rotateNormal(n)
                    if (camN.z < -0.15f) continue
                    val shade = 0.45f + 0.55f * n.dot(lightDir).coerceIn(0f, 1f)
                    val p0 = project(v0); val p1 = project(v1); val p2 = project(v2); val p3 = project(v3)
                    val depth = (p0.depth + p1.depth + p2.depth + p3.depth) * 0.25f
                    primitives.add(
                        RenderPrimitive.QuadFace(
                            points = listOf(Offset(p0.x, p0.y), Offset(p1.x, p1.y), Offset(p2.x, p2.y), Offset(p3.x, p3.y)),
                            fillColor = Color(fillBase.red * shade, fillBase.green * shade, fillBase.blue * shade, 0.98f),
                            strokeColor = strokeBase,
                            depth = depth
                        )
                    )
                }
            }

            // 2. Unified Bench-Press & Rack Geometry seated flat on y = 0.0
            pose.benchSpec?.let { b: BenchGeometrySpec ->
                val padBottomY = b.padTopY - b.padThickness
                // Upholstered bench pad
                addBoxFaces(
                    -b.padHalfWidth, b.padHalfWidth,
                    padBottomY, b.padTopY,
                    b.padMinZ, b.padMaxZ,
                    benchPadColor,
                    mannequinOutline.copy(alpha = 0.7f)
                )
                // Steel backbone beam under pad
                addBoxFaces(
                    -0.035f, 0.035f,
                    padBottomY - 0.04f, padBottomY,
                    b.padMinZ + 0.08f, b.padMaxZ - 0.08f,
                    equipmentSteel,
                    mannequinOutline.copy(alpha = 0.5f)
                )
                // Front & Rear steel legs planted at y = 0.0
                for (legZ in listOf(b.padMinZ + 0.12f, b.padMaxZ - 0.12f)) {
                    addBoxFaces(-0.03f, 0.03f, 0f, padBottomY, legZ - 0.025f, legZ + 0.025f, equipmentSteel, mannequinOutline.copy(alpha = 0.5f))
                    // Floor stabilizer bar flat on y = 0.0
                    addBoxFaces(-0.20f, 0.20f, 0f, 0.035f, legZ - 0.03f, legZ + 0.03f, equipmentSteel, mannequinOutline.copy(alpha = 0.5f))
                }
                // Bench rack uprights behind head
                val uprightTopY = b.padTopY + 0.62f
                for (side in listOf(-b.uprightHalfSpanX, b.uprightHalfSpanX)) {
                    addBoxFaces(side - 0.025f, side + 0.025f, 0f, uprightTopY, b.uprightZ - 0.025f, b.uprightZ + 0.025f, equipmentSteel.copy(alpha = 0.85f), mannequinOutline.copy(alpha = 0.45f))
                    addBoxFaces(side - 0.06f, side + 0.06f, 0f, 0.03f, b.uprightZ - 0.14f, b.uprightZ + 0.14f, equipmentSteel.copy(alpha = 0.85f), mannequinOutline.copy(alpha = 0.45f))
                }
            }

            // 3. Smooth Contoured Multi-Ring Capsule Segments
            val sides = if (isWireframe) 6 else 10
            val ringTs = floatArrayOf(0f, 0.32f, 0.68f, 1.0f)

            for (seg in segments) {
                val isPrimaryTarget = targetMuscle != null && seg.muscle == targetMuscle
                // Subtle emissive tint ONLY on active target muscle (no flat neon Lego blocks)
                val baseFill = if (isPrimaryTarget) {
                    lerpColor(mannequinNeutral, accentVolt, 0.38f)
                } else {
                    mannequinNeutral
                }
                val emissiveLift = if (isPrimaryTarget) 0.14f else 0.0f

                val axis = seg.end - seg.start
                if (axis.length() < 1e-4f) continue
                val nAxis = axis.normalized()
                val ref = if (abs(nAxis.y) < 0.9f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
                val tangentU = nAxis.cross(ref).normalized()
                val tangentV = nAxis.cross(tangentU).normalized()

                val rings = ArrayList<List<Vec3>>(ringTs.size)
                for (t in ringTs) {
                    val center = lerpVec3(seg.start, seg.end, t)
                    val radius = when {
                        t <= 0.5f -> lerp(seg.radiusStart, seg.radiusMid, t * 2f)
                        else -> lerp(seg.radiusMid, seg.radiusEnd, (t - 0.5f) * 2f)
                    }
                    val ring = ArrayList<Vec3>(sides)
                    for (s in 0 until sides) {
                        val theta = (s.toFloat() / sides) * 2f * PI.toFloat()
                        val dir = tangentU * cos(theta) + tangentV * (sin(theta) * seg.flattenZRatio)
                        ring.add(center + dir * radius)
                    }
                    rings.add(ring)
                }

                if (isWireframe) {
                    val wireColor = if (isPrimaryTarget) accentVolt else wireEdgeColor
                    for (r in 0 until rings.size - 1) {
                        val ringA = rings[r]
                        val ringB = rings[r + 1]
                        for (s in 0 until sides) {
                            val next = (s + 1) % sides
                            val pA = project(ringA[s])
                            val pB = project(ringB[s])
                            val pD = project(ringA[next])
                            drawLine(wireColor, Offset(pA.x, pA.y), Offset(pB.x, pB.y), strokeWidth = if (isPrimaryTarget) 2.0f else 1.3f)
                            drawLine(wireColor.copy(alpha = 0.45f), Offset(pA.x, pA.y), Offset(pD.x, pD.y), strokeWidth = 1.0f)
                        }
                    }
                } else {
                    for (r in 0 until rings.size - 1) {
                        val ringA = rings[r]
                        val ringB = rings[r + 1]
                        for (s in 0 until sides) {
                            val next = (s + 1) % sides
                            val v0 = ringA[s]
                            val v1 = ringA[next]
                            val v2 = ringB[next]
                            val v3 = ringB[s]

                            val faceNormal = (v1 - v0).cross(v3 - v0).normalized()
                            val camN = rotateNormal(faceNormal)
                            if (camN.z < -0.18f) continue

                            val diffuse = faceNormal.dot(lightDir).coerceIn(0f, 1f)
                            val rim = (1f - camN.z.coerceIn(0f, 1f)) * 0.16f
                            val shade = (0.34f + 0.62f * diffuse + rim + emissiveLift).coerceIn(0f, 1.05f)
                            val shadedColor = Color(
                                red = (baseFill.red * shade).coerceIn(0f, 1f),
                                green = (baseFill.green * shade).coerceIn(0f, 1f),
                                blue = (baseFill.blue * shade).coerceIn(0f, 1f),
                                alpha = 0.99f
                            )

                            val p0 = project(v0); val p1 = project(v1); val p2 = project(v2); val p3 = project(v3)
                            val avgDepth = (p0.depth + p1.depth + p2.depth + p3.depth) * 0.25f

                            primitives.add(
                                RenderPrimitive.QuadFace(
                                    points = listOf(Offset(p0.x, p0.y), Offset(p1.x, p1.y), Offset(p2.x, p2.y), Offset(p3.x, p3.y)),
                                    fillColor = shadedColor,
                                    strokeColor = if (isPrimaryTarget) accentVolt.copy(alpha = 0.22f) else mannequinOutline.copy(alpha = 0.18f),
                                    depth = avgDepth
                                )
                            )
                        }
                    }
                }
            }

            // 4. Joint Pivot Spheres (seamless rotation & cranium head sphere)
            val headProj = project(pose.head)
            val metrics = BodyTwin3DEngine.computeMetrics(bodyProfile)
            if (isWireframe) {
                for (js in jointSpheres) {
                    val p = project(js.center)
                    val col = if (targetMuscle != null && js.muscle == targetMuscle) accentVolt else wireEdgeColor
                    drawCircle(col, radius = (js.radius * baseScale * p.persp).coerceAtLeast(3.5f), center = Offset(p.x, p.y), style = Stroke(width = 1.6f))
                }
                drawCircle(wireEdgeColor, radius = metrics.headRadius * baseScale * headProj.persp, center = Offset(headProj.x, headProj.y), style = Stroke(width = 1.8f))
            } else {
                for (js in jointSpheres) {
                    val p = project(js.center)
                    val isJointTarget = targetMuscle != null && js.muscle == targetMuscle
                    val jBase = if (isJointTarget) lerpColor(mannequinNeutral, accentVolt, 0.34f) else mannequinNeutral
                    primitives.add(
                        RenderPrimitive.SpherePrimitive(
                            center = Offset(p.x, p.y),
                            radius = js.radius * baseScale * p.persp,
                            highlightColor = lerpColor(jBase, Color.White, 0.25f),
                            midColor = jBase,
                            shadowColor = lerpColor(jBase, Color.Black, 0.45f),
                            depth = p.depth
                        )
                    )
                }
                // Smooth shaded head sphere
                primitives.add(
                    RenderPrimitive.SpherePrimitive(
                        center = Offset(headProj.x, headProj.y),
                        radius = metrics.headRadius * baseScale * headProj.persp,
                        highlightColor = lerpColor(mannequinNeutral, Color.White, 0.28f),
                        midColor = mannequinNeutral,
                        shadowColor = lerpColor(mannequinNeutral, Color.Black, 0.48f),
                        depth = headProj.depth
                    )
                )
            }

            // 5. Equipment Props into Z-Sorted Render Queue
            pose.barEnds?.let { (a, b) ->
                val pa = project(a)
                val pb = project(b)
                val barAvgDepth = (pa.depth + pb.depth) * 0.5f
                primitives.add(
                    RenderPrimitive.BarCylinder(
                        p1 = Offset(pa.x, pa.y),
                        p2 = Offset(pb.x, pb.y),
                        widthPx = (0.028f * baseScale * ((pa.persp + pb.persp) * 0.5f)).coerceIn(4f, 10f),
                        color = Color(0xFFD0D7E2),
                        depth = barAvgDepth
                    )
                )
                if (pose.barHasPlates) {
                    val dir = (b - a).normalized()
                    for (platePos in listOf(a + dir * 0.08f, b - dir * 0.08f, a + dir * 0.13f, b - dir * 0.13f)) {
                        val pp = project(platePos)
                        primitives.add(
                            RenderPrimitive.SpherePrimitive(
                                center = Offset(pp.x, pp.y),
                                radius = (0.115f * baseScale * pp.persp).coerceIn(8f, 24f),
                                highlightColor = lerpColor(propHighlight, Color.White, 0.18f),
                                midColor = propHighlight,
                                shadowColor = lerpColor(propHighlight, Color.Black, 0.45f),
                                depth = pp.depth
                            )
                        )
                    }
                }
            }

            pose.pullupBar?.let { (a, b) ->
                val pa = project(a)
                val pb = project(b)
                primitives.add(
                    RenderPrimitive.BarCylinder(
                        p1 = Offset(pa.x, pa.y),
                        p2 = Offset(pb.x, pb.y),
                        widthPx = 7f,
                        color = equipmentSteel,
                        depth = (pa.depth + pb.depth) * 0.5f
                    )
                )
            }

            for ((d1, d2) in pose.dumbbells) {
                val p1 = project(d1)
                val p2 = project(d2)
                val avgD = (p1.depth + p2.depth) * 0.5f
                primitives.add(RenderPrimitive.BarCylinder(Offset(p1.x, p1.y), Offset(p2.x, p2.y), 5f, Color(0xFFD0D7E2), avgD))
                for (p in listOf(p1, p2)) {
                    primitives.add(
                        RenderPrimitive.SpherePrimitive(
                            center = Offset(p.x, p.y),
                            radius = (0.045f * baseScale * p.persp).coerceIn(5f, 12f),
                            highlightColor = lerpColor(propHighlight, Color.White, 0.2f),
                            midColor = propHighlight,
                            shadowColor = lerpColor(propHighlight, Color.Black, 0.45f),
                            depth = p.depth
                        )
                    )
                }
            }

            pose.kettlebellPos?.let { kb ->
                val pk = project(kb)
                primitives.add(
                    RenderPrimitive.SpherePrimitive(
                        center = Offset(pk.x, pk.y),
                        radius = (0.085f * baseScale * pk.persp).coerceIn(8f, 18f),
                        highlightColor = lerpColor(propHighlight, Color.White, 0.2f),
                        midColor = propHighlight,
                        shadowColor = lerpColor(propHighlight, Color.Black, 0.48f),
                        depth = pk.depth
                    )
                )
            }

            // 6. Unified Painter's Algorithm Draw Pass
            primitives.sortBy { it.depth }
            for (item in primitives) {
                when (item) {
                    is RenderPrimitive.QuadFace -> {
                        val path = Path().apply {
                            moveTo(item.points[0].x, item.points[0].y)
                            lineTo(item.points[1].x, item.points[1].y)
                            lineTo(item.points[2].x, item.points[2].y)
                            lineTo(item.points[3].x, item.points[3].y)
                            close()
                        }
                        drawPath(path, item.fillColor)
                        drawPath(path, item.strokeColor, style = Stroke(width = 0.9f))
                    }
                    is RenderPrimitive.SpherePrimitive -> {
                        val r = item.radius.coerceAtLeast(2f)
                        val lightOffset = Offset(item.center.x - r * 0.28f, item.center.y - r * 0.32f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(item.highlightColor, item.midColor, item.shadowColor),
                                center = lightOffset,
                                radius = r * 1.35f
                            ),
                            radius = r,
                            center = item.center
                        )
                    }
                    is RenderPrimitive.BarCylinder -> {
                        drawLine(item.color, item.p1, item.p2, strokeWidth = item.widthPx, cap = StrokeCap.Round)
                    }
                }
            }

            // 7. Joint Form Anchor Callout Dot
            if (activeExercise != null && showCallouts) {
                val anchor3d = BodyTwin3DEngine.getAnchorPosition(pose, jointAnchor)
                val projectedAnchor = project(anchor3d)
                anchorScreenPos = Offset(projectedAnchor.x, projectedAnchor.y)
                drawCircle(accentVolt.copy(alpha = 0.26f), radius = 16f, center = Offset(projectedAnchor.x, projectedAnchor.y))
                drawCircle(accentVolt, radius = 5.5f, center = Offset(projectedAnchor.x, projectedAnchor.y))
            } else {
                anchorScreenPos = null
            }
        }
        }

        // Anchored 3D Joint Callout Badge
        if (!useGlbRenderer && activeExercise != null && showCallouts && anchorScreenPos != null && !compactMode) {
            val pos = anchorScreenPos!!
            val density = LocalDensity.current
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, accentVolt.copy(alpha = 0.7f)),
                modifier = Modifier.offset {
                    IntOffset(
                        x = (pos.x - with(density) { 64.dp.toPx() }).roundToInt().coerceAtLeast(12),
                        y = (pos.y - with(density) { 42.dp.toPx() }).roundToInt().coerceAtLeast(12)
                    )
                }
            ) {
                Text(
                    text = activeExercise.jointCallout(isArabic),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentVolt,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Top-Start: Exercise / GLB Slot Status Tag
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (activeExercise != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Text(
                            text = activeExercise.targetMuscle.label(isArabic),
                            style = MaterialTheme.typography.labelSmall,
                            color = accentVolt,
                            fontWeight = FontWeight.Bold
                        )
                        if (!compactMode) {
                            Text(
                                text = activeExercise.name(isArabic),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            if (!compactMode) {
                Surface(
                    onClick = {
                        if (glbSlotState is GlbSlotState.GlbAssetReady && !glbRuntimeFailed) {
                            preferProcedural = !preferProcedural
                        }
                    },
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("glb_slot_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ViewInAr,
                            contentDescription = null,
                            tint = if (useGlbRenderer) accentVolt else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = when {
                                useGlbRenderer -> "GLB: ${glbSlotState.assetLabel}"
                                glbSlotState is GlbSlotState.GlbAssetReady -> if (isArabic) "مجسم هيكلي (اضغط لتشغيل GLB)" else "Procedural (Tap for GLB)"
                                else -> if (isArabic) "مجسم هيكلي 3D (بانتظار GLB)" else "Rig 3D (GLB Slot Ready)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (useGlbRenderer) accentVolt else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Top-End Viewport Controls (Wireframe + Callouts)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = { isWireframe = !isWireframe },
                modifier = Modifier.testTag("toggle_wireframe_button")
            ) {
                Icon(
                    imageVector = if (isWireframe) Icons.Outlined.Layers else Icons.Outlined.GridOn,
                    contentDescription = if (isArabic) "تبديل الشبكة والمجسم" else "Toggle wireframe / solid",
                    tint = if (isWireframe) accentVolt else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (!compactMode) {
                IconButton(
                    onClick = { showCallouts = !showCallouts },
                    modifier = Modifier.testTag("toggle_callouts_button")
                ) {
                    Icon(
                        imageVector = if (showCallouts) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = if (isArabic) "إظهار/إخفاء إرشادات المفاصل" else "Toggle joint callouts",
                        tint = if (showCallouts) accentVolt else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Bottom Controls Bar: Playback + Camera Preset Switcher (3/4, Side, Top) + Zoom/Reset
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier.testTag("toggle_play_3d_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (isArabic) "تشغيل/إيقاف الحركة" else "Play / Pause animation",
                        tint = accentVolt,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (!compactMode) {
                    IconButton(
                        onClick = { slowMo = !slowMo },
                        modifier = Modifier.testTag("toggle_slowmo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SlowMotionVideo,
                            contentDescription = if (isArabic) "حركة بطيئة" else "Slow motion",
                            tint = if (slowMo) accentVolt else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Camera Preset Switcher (3/4 View, Side Form Check, Top)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CameraPreset.entries.forEach { preset ->
                    val isSelected = selectedPreset == preset
                    Surface(
                        onClick = {
                            selectedPreset = preset
                            targetYaw = preset.yaw
                            targetPitch = preset.pitch
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) accentVolt else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("camera_preset_${preset.name.lowercase()}")
                    ) {
                        Text(
                            text = preset.label(isArabic),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (isSelected) accentVolt else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!compactMode) {
                    IconButton(onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.75f) }) {
                        Icon(
                            imageVector = Icons.Outlined.ZoomOut,
                            contentDescription = if (isArabic) "تصغير" else "Zoom out",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = { zoom = (zoom + 0.15f).coerceAtMost(1.55f) }) {
                        Icon(
                            imageVector = Icons.Outlined.ZoomIn,
                            contentDescription = if (isArabic) "تكبير" else "Zoom in",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(onClick = {
                    selectedPreset = CameraPreset.THREE_QUARTER
                    targetYaw = CameraPreset.THREE_QUARTER.yaw
                    targetPitch = CameraPreset.THREE_QUARTER.pitch
                    zoom = 1.0f
                }) {
                    Icon(
                        imageVector = Icons.Outlined.CenterFocusStrong,
                        contentDescription = if (isArabic) "إعادة ضبط الكاميرا" else "Reset camera",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
