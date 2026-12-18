package com.example.three_d

import android.opengl.Matrix
import com.example.model.AnimationKey
import com.example.model.BodyProfile
import com.example.model.MuscleGroup
import org.json.JSONObject
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class GlbNode(
    val index: Int,
    val name: String,
    val parentIndex: Int,
    val children: IntArray,
    val translation: FloatArray,
    val rotation: FloatArray, // x, y, z, w
    val scale: FloatArray
)

data class GlbPrimitiveMesh(
    val positions: FloatArray,
    val normals: FloatArray,
    val joints: ShortArray,
    val weights: FloatArray,
    val indices: ShortArray,
    val wireIndices: ShortArray,
    val baseColor: FloatArray,
    val isJointMaterial: Boolean
) {
    val vertexCount: Int get() = positions.size / 3
}

data class GlbModelData(
    val nodes: List<GlbNode>,
    val rootNodes: IntArray,
    val skinJoints: IntArray,
    val inverseBindMatrices: FloatArray, // 16 floats * skinJoints.size
    val primitives: List<GlbPrimitiveMesh>,
    val boneRoleMap: Map<String, Int> // canonical role -> node index
)

object GlbMeshParser {
    private const val GLB_MAGIC = 0x46546C67
    private const val CHUNK_JSON = 0x4E4F534A
    private const val CHUNK_BIN = 0x004E4942

    fun parse(input: InputStream): GlbModelData {
        val allBytes = input.readBytes()
        val buf = ByteBuffer.wrap(allBytes).order(ByteOrder.LITTLE_ENDIAN)
        if (allBytes.size < 20) error("GLB file too small")

        val magic = buf.int
        val version = buf.int
        val totalLen = buf.int
        if (magic != GLB_MAGIC || version != 2 || totalLen <= 0) {
            error("Invalid GLB v2 header")
        }

        var jsonBytes: ByteArray? = null
        var binBytes: ByteArray? = null
        while (buf.remaining() >= 8) {
            val chunkLen = buf.int
            val chunkType = buf.int
            if (chunkLen < 0 || chunkLen > buf.remaining()) break
            val chunkData = ByteArray(chunkLen)
            buf.get(chunkData)
            when (chunkType) {
                CHUNK_JSON -> jsonBytes = chunkData
                CHUNK_BIN -> binBytes = chunkData
            }
        }

        val gltf = JSONObject(String(jsonBytes ?: error("Missing JSON chunk"), Charsets.UTF_8))
        val bin = ByteBuffer.wrap(binBytes ?: error("Missing BIN chunk")).order(ByteOrder.LITTLE_ENDIAN)
        val bufferViews = gltf.getJSONArray("bufferViews")
        val accessors = gltf.getJSONArray("accessors")
        val nodesArr = gltf.getJSONArray("nodes")

        // Build parent lookup
        val parentOf = IntArray(nodesArr.length()) { -1 }
        val rawChildren = Array(nodesArr.length()) { IntArray(0) }
        for (i in 0 until nodesArr.length()) {
            val ch = nodesArr.getJSONObject(i).optJSONArray("children")
            if (ch != null) {
                val arr = IntArray(ch.length())
                for (k in 0 until ch.length()) {
                    val childIdx = ch.getInt(k)
                    arr[k] = childIdx
                    if (childIdx in parentOf.indices) parentOf[childIdx] = i
                }
                rawChildren[i] = arr
            }
        }

        val nodes = (0 until nodesArr.length()).map { i ->
            val n = nodesArr.getJSONObject(i)
            val t = n.optJSONArray("translation")?.let {
                floatArrayOf(it.getDouble(0).toFloat(), it.getDouble(1).toFloat(), it.getDouble(2).toFloat())
            } ?: floatArrayOf(0f, 0f, 0f)
            val r = n.optJSONArray("rotation")?.let {
                floatArrayOf(it.getDouble(0).toFloat(), it.getDouble(1).toFloat(), it.getDouble(2).toFloat(), it.getDouble(3).toFloat())
            } ?: floatArrayOf(0f, 0f, 0f, 1f)
            val s = n.optJSONArray("scale")?.let {
                floatArrayOf(it.getDouble(0).toFloat(), it.getDouble(1).toFloat(), it.getDouble(2).toFloat())
            } ?: floatArrayOf(1f, 1f, 1f)
            GlbNode(
                index = i,
                name = n.optString("name", "node_$i"),
                parentIndex = parentOf[i],
                children = rawChildren[i],
                translation = t,
                rotation = r,
                scale = s
            )
        }

        val scenes = gltf.optJSONArray("scenes")
        val sceneNodes = scenes?.getJSONObject(gltf.optInt("scene", 0))?.optJSONArray("nodes")
        val rootNodes = if (sceneNodes != null) {
            IntArray(sceneNodes.length()) { sceneNodes.getInt(it) }
        } else {
            nodes.filter { it.parentIndex == -1 }.map { it.index }.toIntArray()
        }

        fun readFloatAccessor(accIdx: Int, numComponents: Int): FloatArray {
            val acc = accessors.getJSONObject(accIdx)
            val count = acc.getInt("count")
            val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
            val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
            val stride = bv.optInt("byteStride", numComponents * 4).coerceAtLeast(numComponents * 4)
            val out = FloatArray(count * numComponents)
            for (i in 0 until count) {
                val off = baseOffset + i * stride
                for (c in 0 until numComponents) {
                    out[i * numComponents + c] = bin.getFloat(off + c * 4)
                }
            }
            return out
        }

        fun readJointsAccessor(accIdx: Int): ShortArray {
            val acc = accessors.getJSONObject(accIdx)
            val count = acc.getInt("count")
            val compType = acc.getInt("componentType") // 5121 = UBYTE, 5123 = USHORT
            val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
            val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
            val compSize = if (compType == 5121) 1 else 2
            val stride = bv.optInt("byteStride", 4 * compSize).coerceAtLeast(4 * compSize)
            val out = ShortArray(count * 4)
            for (i in 0 until count) {
                val off = baseOffset + i * stride
                for (c in 0 until 4) {
                    out[i * 4 + c] = if (compType == 5121) {
                        (bin.get(off + c).toInt() and 0xFF).toShort()
                    } else {
                        bin.getShort(off + c * 2)
                    }
                }
            }
            return out
        }

        fun readIndicesAccessor(accIdx: Int): ShortArray {
            val acc = accessors.getJSONObject(accIdx)
            val count = acc.getInt("count")
            val compType = acc.getInt("componentType")
            val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
            val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
            val out = ShortArray(count)
            for (i in 0 until count) {
                out[i] = when (compType) {
                    5121 -> (bin.get(baseOffset + i).toInt() and 0xFF).toShort()
                    5123 -> bin.getShort(baseOffset + i * 2)
                    else -> bin.getInt(baseOffset + i * 4).toShort()
                }
            }
            return out
        }

        val skinsArr = gltf.optJSONArray("skins")
        val skinJoints: IntArray
        val inverseBindMatrices: FloatArray
        if (skinsArr != null && skinsArr.length() > 0) {
            val skin = skinsArr.getJSONObject(0)
            val jArr = skin.getJSONArray("joints")
            skinJoints = IntArray(jArr.length()) { jArr.getInt(it) }
            val ibmIdx = skin.optInt("inverseBindMatrices", -1)
            inverseBindMatrices = if (ibmIdx >= 0) {
                readFloatAccessor(ibmIdx, 16)
            } else {
                FloatArray(skinJoints.size * 16).also { arr ->
                    for (j in skinJoints.indices) Matrix.setIdentityM(arr, j * 16)
                }
            }
        } else {
            skinJoints = IntArray(0)
            inverseBindMatrices = FloatArray(0)
        }

        val materialsArr = gltf.optJSONArray("materials")
        val meshesArr = gltf.getJSONArray("meshes")
        val primitives = mutableListOf<GlbPrimitiveMesh>()

        for (m in 0 until meshesArr.length()) {
            val prims = meshesArr.getJSONObject(m).getJSONArray("primitives")
            for (p in 0 until prims.length()) {
                val prim = prims.getJSONObject(p)
                val attrs = prim.getJSONObject("attributes")
                val pos = readFloatAccessor(attrs.getInt("POSITION"), 3)
                val norm = if (attrs.has("NORMAL")) {
                    readFloatAccessor(attrs.getInt("NORMAL"), 3)
                } else {
                    FloatArray(pos.size) { if (it % 3 == 1) 1f else 0f }
                }
                val joints = if (attrs.has("JOINTS_0")) readJointsAccessor(attrs.getInt("JOINTS_0")) else ShortArray((pos.size / 3) * 4)
                val weights = if (attrs.has("WEIGHTS_0")) readFloatAccessor(attrs.getInt("WEIGHTS_0"), 4) else FloatArray((pos.size / 3) * 4) { if (it % 4 == 0) 1f else 0f }
                val indices = readIndicesAccessor(prim.getInt("indices"))

                // Sampled wireframe edge list for fast crisp GL_LINES rendering
                val wireList = ShortArray((indices.size / 3) * 6)
                var wi = 0
                var t = 0
                while (t + 2 < indices.size) {
                    val a = indices[t]
                    val b = indices[t + 1]
                    val c = indices[t + 2]
                    wireList[wi++] = a; wireList[wi++] = b
                    wireList[wi++] = b; wireList[wi++] = c
                    wireList[wi++] = c; wireList[wi++] = a
                    t += 3
                }

                var baseColor = floatArrayOf(0.76f, 0.80f, 0.86f, 1f)
                var isJointMat = false
                val matIdx = prim.optInt("material", -1)
                if (matIdx >= 0 && materialsArr != null) {
                    val mat = materialsArr.getJSONObject(matIdx)
                    val matName = mat.optString("name", "").lowercase()
                    isJointMat = "joint" in matName
                    val pbr = mat.optJSONObject("pbrMetallicRoughness")
                    val factor = pbr?.optJSONArray("baseColorFactor")
                    if (factor != null && factor.length() >= 3) {
                        baseColor = floatArrayOf(
                            factor.getDouble(0).toFloat(),
                            factor.getDouble(1).toFloat(),
                            factor.getDouble(2).toFloat(),
                            if (factor.length() > 3) factor.getDouble(3).toFloat() else 1f
                        )
                    }
                }

                // Override Xbot reddish default tones with sleek athletic titanium & slate finish
                val styledColor = if (isJointMat) {
                    floatArrayOf(0.22f, 0.25f, 0.30f, 1f)
                } else {
                    floatArrayOf(0.78f, 0.83f, 0.90f, 1f)
                }

                primitives.add(
                    GlbPrimitiveMesh(
                        positions = pos,
                        normals = norm,
                        joints = joints,
                        weights = weights,
                        indices = indices,
                        wireIndices = wireList,
                        baseColor = styledColor,
                        isJointMaterial = isJointMat
                    )
                )
            }
        }

        val roleMap = buildBoneRoleMap(nodes)
        return GlbModelData(
            nodes = nodes,
            rootNodes = rootNodes,
            skinJoints = skinJoints,
            inverseBindMatrices = inverseBindMatrices,
            primitives = primitives,
            boneRoleMap = roleMap
        )
    }

    private fun buildBoneRoleMap(nodes: List<GlbNode>): Map<String, Int> {
        val patterns = mapOf(
            "hips" to listOf("hips", "pelvis"),
            "spine" to listOf("spine"),
            "spine1" to listOf("spine1", "chest"),
            "spine2" to listOf("spine2", "upperchest"),
            "neck" to listOf("neck"),
            "head" to listOf("head"),
            "lShoulder" to listOf("leftshoulder", "clavicle_l"),
            "lArm" to listOf("leftarm", "upperarm_l", "l_upperarm"),
            "lForeArm" to listOf("leftforearm", "lowerarm_l", "l_forearm"),
            "rShoulder" to listOf("rightshoulder", "clavicle_r"),
            "rArm" to listOf("rightarm", "upperarm_r", "r_upperarm"),
            "rForeArm" to listOf("rightforearm", "lowerarm_r", "r_forearm"),
            "lUpLeg" to listOf("leftupleg", "thigh_l", "l_thigh"),
            "lLeg" to listOf("leftleg", "shin_l", "calf_l", "l_calf"),
            "rUpLeg" to listOf("rightupleg", "thigh_r", "r_thigh"),
            "rLeg" to listOf("rightleg", "shin_r", "calf_r", "r_calf")
        )
        val result = mutableMapOf<String, Int>()
        for (node in nodes) {
            val clean = node.name.lowercase().replace("mixamorig", "").replace(Regex("[^a-z0-9_]"), "")
            for ((role, aliases) in patterns) {
                if (role !in result && aliases.any { clean == it || clean.endsWith(it) }) {
                    result[role] = node.index
                }
            }
        }
        return result
    }
}

class GlbSkinningAnimator(val model: GlbModelData) {
    private val nodeCount = model.nodes.size
    private val localMatrices = FloatArray(nodeCount * 16)
    private val worldMatrices = FloatArray(nodeCount * 16)
    private val bonePalette = FloatArray(model.skinJoints.size * 16)
    private val boneOffsetsEuler = FloatArray(nodeCount * 3) // rx, ry, rz in degrees
    private val boneScaleOverride = FloatArray(nodeCount * 3) { 1f }
    private val rootMatrix = FloatArray(16)
    private val tempQuatMat = FloatArray(16)
    private val tempMat = FloatArray(16)
    private val tempMul = FloatArray(16)

    // Pre-allocated skinned vertex output per primitive
    val skinnedPositions: List<FloatArray> = model.primitives.map { FloatArray(it.positions.size) }
    val skinnedNormals: List<FloatArray> = model.primitives.map { FloatArray(it.normals.size) }

    fun updatePose(
        animKey: AnimationKey,
        phase: Float,
        bodyProfile: BodyProfile,
        targetMuscle: MuscleGroup?
    ) {
        boneOffsetsEuler.fill(0f)
        boneScaleOverride.fill(1f)
        Matrix.setIdentityM(rootMatrix, 0)

        // Anatomical proportion scaling driven by BodyProfile sliders
        val hScale = (bodyProfile.heightCm / 176f).coerceIn(0.84f, 1.20f)
        val bulk = (0.84f + bodyProfile.muscleFactor * 0.24f + bodyProfile.fatFactor * 0.18f + (bodyProfile.weightKg - 75f) * 0.0022f).coerceIn(0.78f, 1.32f)
        Matrix.scaleM(rootMatrix, 0, bulk, hScale, bulk * 0.96f)

        val torsoBoost = 1f + (bodyProfile.muscleFactor - 0.5f) * 0.20f
        setRoleScale("spine1", torsoBoost, 1f, torsoBoost)
        val limbBoost = 1f + (bodyProfile.muscleFactor - 0.5f) * 0.16f
        setRoleScale("lArm", 1f, limbBoost, limbBoost)
        setRoleScale("rArm", 1f, limbBoost, limbBoost)
        setRoleScale("lUpLeg", limbBoost, 1f, limbBoost)
        setRoleScale("rUpLeg", limbBoost, 1f, limbBoost)

        val s = 0.5f - 0.5f * cos(phase * 2f * PI.toFloat())
        val breath = sin(phase * 2f * PI.toFloat()) * 1.8f

        // Mixamo Xbot T-pose baseline: arms extend horizontally (+X left, -X right).
        // Negative Z rotation drops LeftArm down; Positive Z rotation drops RightArm down.
        when (animKey) {
            AnimationKey.IDLE -> {
                setRoleRot("spine1", breath, 0f, 0f)
                setRoleRot("lArm", 4f, -8f, -74f)
                setRoleRot("rArm", 4f, 8f, 74f)
                setRoleRot("lForeArm", 0f, -14f, 0f)
                setRoleRot("rForeArm", 0f, 14f, 0f)
                setRoleRot("lUpLeg", 0f, 0f, 4f)
                setRoleRot("rUpLeg", 0f, 0f, -4f)
            }
            AnimationKey.BENCH_PRESS -> {
                // Supine on bench pad (pad top y = 0.44m, pad spans z in [-0.62, +0.62])
                Matrix.setIdentityM(rootMatrix, 0)
                Matrix.translateM(rootMatrix, 0, 0f, 0.48f, 1.18f * hScale)
                Matrix.rotateM(rootMatrix, 0, -90f, 1f, 0f, 0f)
                Matrix.scaleM(rootMatrix, 0, bulk, hScale, bulk * 0.96f)
                // Thighs extend off bench; knees bend ~85 deg so shins & feet rest near floor y = 0
                setRoleRot("lUpLeg", 6f, 0f, 6f)
                setRoleRot("lLeg", 84f, 0f, 0f)
                setRoleRot("rUpLeg", 6f, 0f, -6f)
                setRoleRot("rLeg", 84f, 0f, 0f)
                // Press arc: elbows tucked ~30 deg, forearms push straight up (+Z_local = +Y_world)
                val push = s
                setRoleRot("lArm", 0f, -34f - push * 48f, -32f + push * 18f)
                setRoleRot("lForeArm", 0f, -58f + push * 50f, 0f)
                setRoleRot("rArm", 0f, 34f + push * 48f, 32f - push * 18f)
                setRoleRot("rForeArm", 0f, 58f - push * 50f, 0f)
            }
            AnimationKey.SQUAT, AnimationKey.GOBLET_SQUAT -> {
                Matrix.translateM(rootMatrix, 0, 0f, -s * 0.34f, 0f)
                val depth = s * 68f
                setRoleRot("spine", depth * 0.38f, 0f, 0f)
                setRoleRot("spine1", depth * 0.14f, 0f, 0f)
                setRoleRot("lUpLeg", -depth * 1.15f, 0f, 8f)
                setRoleRot("lLeg", depth * 1.72f, 0f, 0f)
                setRoleRot("rUpLeg", -depth * 1.15f, 0f, -8f)
                setRoleRot("rLeg", depth * 1.72f, 0f, 0f)
                setRoleRot("lArm", -15f, -55f - s * 22f, -58f)
                setRoleRot("rArm", -15f, 55f + s * 22f, 58f)
                setRoleRot("lForeArm", 0f, -68f, 0f)
                setRoleRot("rForeArm", 0f, 68f, 0f)
            }
            AnimationKey.DEADLIFT, AnimationKey.BARBELL_ROW, AnimationKey.KETTLEBELL_SWING -> {
                val hinge = if (animKey == AnimationKey.BARBELL_ROW) 48f else (1f - s) * 52f
                Matrix.translateM(rootMatrix, 0, 0f, -hinge * 0.0022f, 0f)
                setRoleRot("spine", hinge * 0.72f, 0f, 0f)
                setRoleRot("spine1", hinge * 0.35f, 0f, 0f)
                setRoleRot("lUpLeg", -hinge * 0.50f, 0f, 4f)
                setRoleRot("lLeg", hinge * 0.45f, 0f, 0f)
                setRoleRot("rUpLeg", -hinge * 0.50f, 0f, -4f)
                setRoleRot("rLeg", hinge * 0.45f, 0f, 0f)
                val pull = if (animKey == AnimationKey.BARBELL_ROW) s * 55f else 0f
                setRoleRot("lArm", 12f, -20f - hinge * 0.65f, -72f + pull * 0.45f)
                setRoleRot("rArm", 12f, 20f + hinge * 0.65f, 72f - pull * 0.45f)
                setRoleRot("lForeArm", 0f, -15f - pull, 0f)
                setRoleRot("rForeArm", 0f, 15f + pull, 0f)
            }
            AnimationKey.OVERHEAD_PRESS, AnimationKey.PULL_UP, AnimationKey.LAT_PULLDOWN -> {
                val lift = s
                setRoleRot("lArm", -10f, -45f, -48f + lift * 105f)
                setRoleRot("rArm", -10f, 45f, 48f - lift * 105f)
                setRoleRot("lForeArm", 0f, -80f + lift * 62f, 0f)
                setRoleRot("rForeArm", 0f, 80f - lift * 62f, 0f)
            }
            AnimationKey.BICEP_CURL, AnimationKey.TRICEP_PUSHDOWN -> {
                setRoleRot("lArm", 6f, -12f, -76f)
                setRoleRot("rArm", 6f, 12f, 76f)
                val flex = 18f + s * 98f
                setRoleRot("lForeArm", 0f, -flex, 0f)
                setRoleRot("rForeArm", 0f, flex, 0f)
            }
            AnimationKey.LATERAL_RAISE -> {
                val raise = s * 78f
                setRoleRot("lArm", 4f, -10f, -76f + raise)
                setRoleRot("rArm", 4f, 10f, 76f - raise)
                setRoleRot("lForeArm", 0f, -15f, 0f)
                setRoleRot("rForeArm", 0f, 15f, 0f)
            }
            AnimationKey.PUSH_UP, AnimationKey.PLANK -> {
                val drop = if (animKey == AnimationKey.PUSH_UP) s * 10f else 0f
                Matrix.setIdentityM(rootMatrix, 0)
                Matrix.translateM(rootMatrix, 0, 0f, if (animKey == AnimationKey.PUSH_UP) 0.16f - s * 0.06f else 0.14f, -0.82f * hScale)
                Matrix.rotateM(rootMatrix, 0, 82f - drop, 1f, 0f, 0f)
                Matrix.scaleM(rootMatrix, 0, bulk, hScale, bulk * 0.96f)
                setRoleRot("lArm", 0f, -68f - (if (animKey == AnimationKey.PUSH_UP) s * 16f else 0f), -26f)
                setRoleRot("rArm", 0f, 68f + (if (animKey == AnimationKey.PUSH_UP) s * 16f else 0f), 26f)
                setRoleRot("lForeArm", 0f, if (animKey == AnimationKey.PUSH_UP) -52f + s * 42f else -78f, 0f)
                setRoleRot("rForeArm", 0f, if (animKey == AnimationKey.PUSH_UP) 52f - s * 42f else 78f, 0f)
            }
            AnimationKey.LUNGE -> {
                Matrix.translateM(rootMatrix, 0, 0f, -s * 0.26f, 0f)
                setRoleRot("lUpLeg", -s * 68f, 0f, 4f)
                setRoleRot("lLeg", s * 84f, 0f, 0f)
                setRoleRot("rUpLeg", s * 36f, 0f, -4f)
                setRoleRot("rLeg", s * 76f, 0f, 0f)
                setRoleRot("lArm", 0f, -10f, -72f)
                setRoleRot("rArm", 0f, 10f, 72f)
            }
            AnimationKey.DIP -> {
                Matrix.translateM(rootMatrix, 0, 0f, 0.28f - s * 0.18f, 0f)
                setRoleRot("spine", 12f, 0f, 0f)
                setRoleRot("lArm", 24f, 18f, -64f + s * 28f)
                setRoleRot("rArm", 24f, -18f, 64f - s * 28f)
                setRoleRot("lForeArm", 0f, -20f - s * 65f, 0f)
                setRoleRot("rForeArm", 0f, 20f + s * 65f, 0f)
                setRoleRot("lLeg", 55f, 0f, 0f)
                setRoleRot("rLeg", 55f, 0f, 0f)
            }
        }

        // Compute local & world matrices in topological root->child order
        for (i in 0 until nodeCount) {
            val node = model.nodes[i]
            val off = i * 16
            Matrix.setIdentityM(localMatrices, off)
            Matrix.translateM(localMatrices, off, node.translation[0], node.translation[1], node.translation[2])
            quatToMatrix(node.rotation, tempQuatMat)
            Matrix.multiplyMM(tempMat, 0, localMatrices, off, tempQuatMat, 0)

            // Apply procedural pose rotation offset
            val rx = boneOffsetsEuler[i * 3]
            val ry = boneOffsetsEuler[i * 3 + 1]
            val rz = boneOffsetsEuler[i * 3 + 2]
            if (rx != 0f || ry != 0f || rz != 0f) {
                Matrix.setRotateEulerM(tempQuatMat, 0, rx, ry, rz)
                Matrix.multiplyMM(tempMul, 0, tempMat, 0, tempQuatMat, 0)
                System.arraycopy(tempMul, 0, tempMat, 0, 16)
            }

            val sx = node.scale[0] * boneScaleOverride[i * 3]
            val sy = node.scale[1] * boneScaleOverride[i * 3 + 1]
            val sz = node.scale[2] * boneScaleOverride[i * 3 + 2]
            Matrix.scaleM(tempMat, 0, sx, sy, sz)
            System.arraycopy(tempMat, 0, localMatrices, off, 16)
        }

        // Recursive world transform from scene root nodes (zero allocations)
        for (rootIdx in model.rootNodes) {
            val off = rootIdx * 16
            Matrix.multiplyMM(worldMatrices, off, rootMatrix, 0, localMatrices, off)
            for (childIdx in model.nodes[rootIdx].children) {
                updateWorldChild(childIdx, off)
            }
        }

        // Build skinning palette: skinMat[j] = world[joint] * IBM[j]
        for (j in model.skinJoints.indices) {
            val nodeIdx = model.skinJoints[j]
            Matrix.multiplyMM(
                bonePalette,
                j * 16,
                worldMatrices,
                nodeIdx * 16,
                model.inverseBindMatrices,
                j * 16
            )
        }

        // Fast 4-bone Linear Blend Skinning into direct FloatArrays (zero per-vertex allocation)
        for (pIdx in model.primitives.indices) {
            val prim = model.primitives[pIdx]
            val outPos = skinnedPositions[pIdx]
            val outNorm = skinnedNormals[pIdx]
            val srcPos = prim.positions
            val srcNorm = prim.normals
            val jArr = prim.joints
            val wArr = prim.weights
            val vCount = prim.vertexCount

            for (v in 0 until vCount) {
                val pBase = v * 3
                val wBase = v * 4
                val vx = srcPos[pBase]; val vy = srcPos[pBase + 1]; val vz = srcPos[pBase + 2]
                val nx = srcNorm[pBase]; val ny = srcNorm[pBase + 1]; val nz = srcNorm[pBase + 2]

                var sx = 0f; var sy = 0f; var sz = 0f
                var snx = 0f; var sny = 0f; var snz = 0f

                for (k in 0 until 4) {
                    val w = wArr[wBase + k]
                    if (w <= 0.0005f) continue
                    val jIdx = jArr[wBase + k].toInt() and 0xFFFF
                    if (jIdx >= model.skinJoints.size) continue
                    val mOff = jIdx * 16

                    sx += w * (bonePalette[mOff] * vx + bonePalette[mOff + 4] * vy + bonePalette[mOff + 8] * vz + bonePalette[mOff + 12])
                    sy += w * (bonePalette[mOff + 1] * vx + bonePalette[mOff + 5] * vy + bonePalette[mOff + 9] * vz + bonePalette[mOff + 13])
                    sz += w * (bonePalette[mOff + 2] * vx + bonePalette[mOff + 6] * vy + bonePalette[mOff + 10] * vz + bonePalette[mOff + 14])

                    snx += w * (bonePalette[mOff] * nx + bonePalette[mOff + 4] * ny + bonePalette[mOff + 8] * nz)
                    sny += w * (bonePalette[mOff + 1] * nx + bonePalette[mOff + 5] * ny + bonePalette[mOff + 9] * nz)
                    snz += w * (bonePalette[mOff + 2] * nx + bonePalette[mOff + 6] * ny + bonePalette[mOff + 10] * nz)
                }

                outPos[pBase] = sx; outPos[pBase + 1] = sy; outPos[pBase + 2] = sz
                val nLen = kotlin.math.sqrt(snx * snx + sny * sny + snz * snz).coerceAtLeast(1e-5f)
                outNorm[pBase] = snx / nLen
                outNorm[pBase + 1] = sny / nLen
                outNorm[pBase + 2] = snz / nLen
            }
        }
    }

    private fun updateWorldChild(nodeIdx: Int, parentWorldOff: Int) {
        val off = nodeIdx * 16
        Matrix.multiplyMM(worldMatrices, off, worldMatrices, parentWorldOff, localMatrices, off)
        val children = model.nodes[nodeIdx].children
        for (childIdx in children) {
            updateWorldChild(childIdx, off)
        }
    }

    private fun setRoleRot(role: String, rxDeg: Float, ryDeg: Float, rzDeg: Float) {
        val idx = model.boneRoleMap[role] ?: return
        boneOffsetsEuler[idx * 3] = rxDeg
        boneOffsetsEuler[idx * 3 + 1] = ryDeg
        boneOffsetsEuler[idx * 3 + 2] = rzDeg
    }

    private fun setRoleScale(role: String, sx: Float, sy: Float, sz: Float) {
        val idx = model.boneRoleMap[role] ?: return
        boneScaleOverride[idx * 3] = sx
        boneScaleOverride[idx * 3 + 1] = sy
        boneScaleOverride[idx * 3 + 2] = sz
    }

    private fun quatToMatrix(q: FloatArray, out: FloatArray) {
        val x = q[0]; val y = q[1]; val z = q[2]; val w = q[3]
        val xx = x * x; val yy = y * y; val zz = z * z
        val xy = x * y; val xz = x * z; val yz = y * z
        val wx = w * x; val wy = w * y; val wz = w * z
        Matrix.setIdentityM(out, 0)
        out[0] = 1f - 2f * (yy + zz)
        out[1] = 2f * (xy + wz)
        out[2] = 2f * (xz - wy)
        out[4] = 2f * (xy - wz)
        out[5] = 1f - 2f * (xx + zz)
        out[6] = 2f * (yz + wx)
        out[8] = 2f * (xz + wy)
        out[9] = 2f * (yz - wx)
        out[10] = 1f - 2f * (xx + yy)
    }
}
