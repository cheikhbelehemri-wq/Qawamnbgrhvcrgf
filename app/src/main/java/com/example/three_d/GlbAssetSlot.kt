package com.example.three_d

import android.content.Context
import android.net.Uri
import com.example.model.AnimationKey

enum class CameraPreset(
    val yaw: Float,
    val pitch: Float,
    val labelEn: String,
    val labelAr: String
) {
    THREE_QUARTER(0.62f, 0.24f, "3/4 View", "منظور 3/4"),
    SIDE_FORM(1.57f, 0.06f, "Side Form", "جانبي"),
    TOP_VIEW(0.0f, 1.18f, "Top", "علوي");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

sealed interface GlbSlotState {
    data object ProceduralMannequinFallback : GlbSlotState
    data class GlbAssetReady(
        val assetLabel: String,
        val byteSize: Long,
        val sourcePath: String
    ) : GlbSlotState
}

/**
 * Clean GLB/GLTF asset loader slot.
 * Checks bundled `assets/models/<animationKey>.glb` (or `body_twin.glb`) or a user-picked URI,
 * verifies the binary glTF v2 magic header (`0x46546C67` == "glTF"), and gracefully falls back
 * to the hierarchical articulated mannequin rig when no external GLB mesh is present.
 */
object GlbAssetLoader {
    private const val GLB_MAGIC = 0x46546C67 // "glTF" in little-endian

    fun resolveForExercise(
        context: Context,
        animationKey: AnimationKey,
        customGlbUri: Uri? = null
    ): GlbSlotState {
        if (customGlbUri != null) {
            try {
                context.contentResolver.openInputStream(customGlbUri)?.use { stream ->
                    val header = ByteArray(12)
                    val read = stream.read(header)
                    if (read >= 8 && isValidGlbHeader(header)) {
                        val size = stream.available().toLong() + read
                        return GlbSlotState.GlbAssetReady(
                            assetLabel = customGlbUri.lastPathSegment ?: "custom.glb",
                            byteSize = size,
                            sourcePath = customGlbUri.toString()
                        )
                    }
                }
            } catch (_: Exception) {
                // Fall back cleanly to articulated mannequin
            }
        }

        val candidates = listOf(
            "models/${animationKey.name.lowercase()}.glb",
            "models/body_twin.glb"
        )
        for (assetPath in candidates) {
            try {
                context.assets.open(assetPath).use { stream ->
                    val header = ByteArray(12)
                    val read = stream.read(header)
                    if (read >= 8 && isValidGlbHeader(header)) {
                        val size = stream.available().toLong() + read
                        return GlbSlotState.GlbAssetReady(
                            assetLabel = assetPath.substringAfterLast('/'),
                            byteSize = size,
                            sourcePath = "asset:///$assetPath"
                        )
                    }
                }
            } catch (_: Exception) {
                // Asset not bundled yet; graceful fallback
            }
        }
        return GlbSlotState.ProceduralMannequinFallback
    }

    fun isValidGlbHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 8) return false
        val magic = (bytes[0].toInt() and 0xFF) or
            ((bytes[1].toInt() and 0xFF) shl 8) or
            ((bytes[2].toInt() and 0xFF) shl 16) or
            ((bytes[3].toInt() and 0xFF) shl 24)
        return magic == GLB_MAGIC
    }
}
