package com.freedroid.maid.ui.components

import android.content.Context
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.freedroid.maid.core.theme.CosmicCardSecondary
import com.freedroid.maid.core.theme.DesignTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Kinematic and shader choreography style applied to a Forma 3D GLB mesh.
 */
enum class FormaMotionStyle {
    AUTO,
    EMBLEM_FLOAT,
    SCANNER_GYRO,
    CELEBRATION_ORBIT,
    ROCKET_THRUST,
    SHIELD_SWEEP,
    COMPANION_ALIVE;

    companion object {
        fun resolve(assetName: String, requested: FormaMotionStyle): FormaMotionStyle {
            if (requested != AUTO) return requested
            val key = assetName.lowercase()
            return when {
                "scanner" in key || "cube" in key -> SCANNER_GYRO
                "celebration" in key || "badge" in key -> CELEBRATION_ORBIT
                "rocket" in key -> ROCKET_THRUST
                "shield" in key -> SHIELD_SWEEP
                "companion" in key || "droid_" in key -> COMPANION_ALIVE
                else -> EMBLEM_FLOAT
            }
        }
    }
}

private const val ROLE_DEFAULT: Byte = 0
private const val ROLE_EMBLEM_BODY: Byte = 1
private const val ROLE_EMBLEM_CORE: Byte = 2
private const val ROLE_CRYSTAL_CORE: Byte = 3
private const val ROLE_ORBIT_OUTER: Byte = 4
private const val ROLE_ORBIT_INNER: Byte = 5
private const val ROLE_SATELLITE: Byte = 6
private const val ROLE_CHECKMARK: Byte = 7
private const val ROLE_HALO_RING: Byte = 8
private const val ROLE_BOT_HEAD: Byte = 9
private const val ROLE_BOT_EYE: Byte = 10
private const val ROLE_BOT_ANTENNA: Byte = 11
private const val ROLE_BOT_ARM_L: Byte = 12
private const val ROLE_BOT_ARM_R: Byte = 13
private const val ROLE_BOT_REACTOR: Byte = 14
private const val ROLE_ROCKET_PLUME: Byte = 15
private const val ROLE_ROCKET_NOZZLE: Byte = 16
private const val ROLE_ROCKET_BODY: Byte = 17
private const val ROLE_SHIELD_BODY: Byte = 18
private const val ROLE_SCANNER_CAGE: Byte = 19

/**
 * Compact parsed Forma GLB mesh with smooth per-vertex normals, semantic part roles,
 * anatomical joint pivots, and PBR shading parameters.
 * Memory-bounded and GC-free during frame rendering on 3GB Unisoc T603 targets.
 */
class FormaTriangleMesh(
    val triCount: Int,
    val vertices: FloatArray,
    val normals: FloatArray,
    val matProps: FloatArray,
    val doubleSided: BooleanArray,
    val partRoles: ByteArray,
    val originX: Float,
    val originY: Float,
    val originZ: Float,
    val neckPivotY: Float,
    val armLPivotX: Float,
    val armLPivotY: Float,
    val armLPivotZ: Float,
    val armRPivotX: Float,
    val armRPivotY: Float,
    val armRPivotZ: Float,
    val eyeLPivotY: Float,
    val eyeRPivotY: Float,
    val plumeTopY: Float
) {
    val sizeInKb: Int
        get() = max(
            1,
            ((vertices.size + normals.size + matProps.size) * 4 + doubleSided.size + partRoles.size) / 1024
        )
}

/**
 * Bounded in-memory LRU mesh cache (max 1024 KB) with background asset decoding on Dispatchers.IO.
 */
object FormaMeshRepository {
    private val cache = object : LruCache<String, FormaTriangleMesh>(1024) {
        override fun sizeOf(key: String, value: FormaTriangleMesh): Int = value.sizeInKb
    }

    suspend fun load(context: Context, assetName: String): FormaTriangleMesh? {
        cache.get(assetName)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("models/$assetName").use { stream ->
                    GlbMeshParser.parse(stream.readBytes())
                }
            }.getOrNull()?.also { parsed ->
                cache.put(assetName, parsed)
            }
        }
    }
}

/**
 * glTF 2.0 binary (.glb) mesh parser supporting full node TRS/matrix hierarchy,
 * smooth vertex normals, PBR material factors, semantic part tagging, and joint pivots.
 */
object GlbMeshParser {
    private const val GLB_MAGIC = 0x46546C67
    private const val CHUNK_JSON = 0x4E4F534A
    private const val CHUNK_BIN = 0x004E4942

    private data class RawTri(
        val x0: Float, val y0: Float, val z0: Float,
        val x1: Float, val y1: Float, val z1: Float,
        val x2: Float, val y2: Float, val z2: Float,
        val nx0: Float, val ny0: Float, val nz0: Float,
        val nx1: Float, val ny1: Float, val nz1: Float,
        val nx2: Float, val ny2: Float, val nz2: Float,
        val r: Float, val g: Float, val b: Float,
        val er: Float, val eg: Float, val eb: Float,
        val metallic: Float, val roughness: Float, val alpha: Float,
        val doubleSided: Boolean,
        val role: Byte,
        val nodeName: String
    )

    private class PivotAccum {
        var count = 0
        var sumX = 0f
        var sumY = 0f
        var sumZ = 0f
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        fun add(x: Float, y: Float, z: Float) {
            sumX += x
            sumY += y
            sumZ += z
            if (y < minY) minY = y
            if (y > maxY) maxY = y
            count++
        }
    }

    fun parse(bytes: ByteArray): FormaTriangleMesh {
        require(bytes.size >= 20) { "Invalid GLB header" }
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.getInt(0)
        require(magic == GLB_MAGIC) { "Not a GLB file" }

        var offset = 12
        var jsonStr: String? = null
        var binOffset = -1

        while (offset + 8 <= bytes.size) {
            val chunkLen = buf.getInt(offset)
            val chunkType = buf.getInt(offset + 4)
            val payloadOffset = offset + 8
            if (chunkType == CHUNK_JSON) {
                jsonStr = String(bytes, payloadOffset, min(chunkLen, bytes.size - payloadOffset), Charsets.UTF_8)
            } else if (chunkType == CHUNK_BIN) {
                binOffset = payloadOffset
            }
            offset = payloadOffset + chunkLen
        }

        val json = JSONObject(jsonStr ?: "{}")
        val accessors = json.optJSONArray("accessors") ?: JSONArray()
        val bufferViews = json.optJSONArray("bufferViews") ?: JSONArray()
        val materials = json.optJSONArray("materials") ?: JSONArray()
        val meshes = json.optJSONArray("meshes") ?: JSONArray()
        val nodes = json.optJSONArray("nodes") ?: JSONArray()
        val scenes = json.optJSONArray("scenes")

        val collected = ArrayList<RawTri>(2048)

        val identityMat = floatArrayOf(
            1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, 0f, 1f
        )

        val hasChild = BooleanArray(nodes.length())
        for (i in 0 until nodes.length()) {
            val children = nodes.getJSONObject(i).optJSONArray("children") ?: continue
            for (c in 0 until children.length()) {
                val idx = children.optInt(c, -1)
                if (idx in hasChild.indices) hasChild[idx] = true
            }
        }

        fun visitNode(nodeIdx: Int, parentMat: FloatArray) {
            if (nodeIdx !in 0 until nodes.length()) return
            val node = nodes.getJSONObject(nodeIdx)
            val localMat = extractNodeMatrix(node)
            val worldMat = multiplyMat4(parentMat, localMat)
            val meshIdx = node.optInt("mesh", -1)
            if (meshIdx in 0 until meshes.length() && binOffset >= 0) {
                val nodeName = node.optString("name", "")
                val role = classifyRole(nodeName)
                appendMeshPrimitives(
                    meshJson = meshes.getJSONObject(meshIdx),
                    worldMat = worldMat,
                    accessors = accessors,
                    bufferViews = bufferViews,
                    materials = materials,
                    buf = buf,
                    binOffset = binOffset,
                    role = role,
                    nodeName = nodeName,
                    out = collected
                )
            }
            val children = node.optJSONArray("children")
            if (children != null) {
                for (c in 0 until children.length()) {
                    visitNode(children.optInt(c, -1), worldMat)
                }
            }
        }

        val defaultSceneIdx = json.optInt("scene", 0)
        val sceneNodes = if (scenes != null && defaultSceneIdx in 0 until scenes.length()) {
            scenes.getJSONObject(defaultSceneIdx).optJSONArray("nodes")
        } else null

        if (sceneNodes != null && sceneNodes.length() > 0) {
            for (i in 0 until sceneNodes.length()) {
                visitNode(sceneNodes.optInt(i, -1), identityMat)
            }
        } else {
            for (i in 0 until nodes.length()) {
                if (!hasChild[i]) visitNode(i, identityMat)
            }
        }

        if (collected.isEmpty()) {
            for (m in 0 until meshes.length()) {
                if (binOffset < 0) break
                val meshObj = meshes.getJSONObject(m)
                val meshName = meshObj.optString("name", "")
                appendMeshPrimitives(
                    meshJson = meshObj,
                    worldMat = identityMat,
                    accessors = accessors,
                    bufferViews = bufferViews,
                    materials = materials,
                    buf = buf,
                    binOffset = binOffset,
                    role = classifyRole(meshName),
                    nodeName = meshName,
                    out = collected
                )
            }
        }

        if (collected.isEmpty()) {
            return FormaTriangleMesh(
                triCount = 0,
                vertices = FloatArray(0),
                normals = FloatArray(0),
                matProps = FloatArray(0),
                doubleSided = BooleanArray(0),
                partRoles = ByteArray(0),
                originX = 0f,
                originY = 0f,
                originZ = 0f,
                neckPivotY = 0.04f,
                armLPivotX = -0.5f,
                armLPivotY = -0.18f,
                armLPivotZ = 0f,
                armRPivotX = 0.5f,
                armRPivotY = -0.18f,
                armRPivotZ = 0f,
                eyeLPivotY = 0.32f,
                eyeRPivotY = 0.32f,
                plumeTopY = -0.7f
            )
        }

        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY

        val headAcc = PivotAccum()
        val neckAcc = PivotAccum()
        val armLAcc = PivotAccum()
        val armRAcc = PivotAccum()
        val eyeLAcc = PivotAccum()
        val eyeRAcc = PivotAccum()
        val plumeAcc = PivotAccum()

        for (t in collected) {
            minX = min(minX, min(t.x0, min(t.x1, t.x2)))
            minY = min(minY, min(t.y0, min(t.y1, t.y2)))
            minZ = min(minZ, min(t.z0, min(t.z1, t.z2)))
            maxX = max(maxX, max(t.x0, max(t.x1, t.x2)))
            maxY = max(maxY, max(t.y0, max(t.y1, t.y2)))
            maxZ = max(maxZ, max(t.z0, max(t.z1, t.z2)))

            val cx = (t.x0 + t.x1 + t.x2) / 3f
            val cy = (t.y0 + t.y1 + t.y2) / 3f
            val cz = (t.z0 + t.z1 + t.z2) / 3f
            val nm = t.nodeName.lowercase()
            when {
                "neck" in nm -> neckAcc.add(cx, cy, cz)
                "head" in nm -> headAcc.add(cx, cy, cz)
                nm == "arm_l" -> armLAcc.add(cx, cy, cz)
                nm == "arm_r" -> armRAcc.add(cx, cy, cz)
                nm == "eye_l" -> eyeLAcc.add(cx, cy, cz)
                nm == "eye_r" -> eyeRAcc.add(cx, cy, cz)
                "plume" in nm -> {
                    plumeAcc.add(cx, t.y0, cz)
                    plumeAcc.add(cx, t.y1, cz)
                    plumeAcc.add(cx, t.y2, cz)
                }
            }
        }

        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val span = max(maxX - minX, max(maxY - minY, maxZ - minZ)).coerceAtLeast(0.001f)
        val normScale = 2f / span

        val n = collected.size
        val vertices = FloatArray(n * 9)
        val normals = FloatArray(n * 9)
        val matProps = FloatArray(n * 9)
        val doubleSided = BooleanArray(n)
        val partRoles = ByteArray(n)

        for (i in 0 until n) {
            val t = collected[i]
            val vi = i * 9
            vertices[vi] = (t.x0 - cx) * normScale
            vertices[vi + 1] = (t.y0 - cy) * normScale
            vertices[vi + 2] = (t.z0 - cz) * normScale
            vertices[vi + 3] = (t.x1 - cx) * normScale
            vertices[vi + 4] = (t.y1 - cy) * normScale
            vertices[vi + 5] = (t.z1 - cz) * normScale
            vertices[vi + 6] = (t.x2 - cx) * normScale
            vertices[vi + 7] = (t.y2 - cy) * normScale
            vertices[vi + 8] = (t.z2 - cz) * normScale

            normals[vi] = t.nx0
            normals[vi + 1] = t.ny0
            normals[vi + 2] = t.nz0
            normals[vi + 3] = t.nx1
            normals[vi + 4] = t.ny1
            normals[vi + 5] = t.nz1
            normals[vi + 6] = t.nx2
            normals[vi + 7] = t.ny2
            normals[vi + 8] = t.nz2

            matProps[vi] = t.r
            matProps[vi + 1] = t.g
            matProps[vi + 2] = t.b
            matProps[vi + 3] = t.er
            matProps[vi + 4] = t.eg
            matProps[vi + 5] = t.eb
            matProps[vi + 6] = t.metallic
            matProps[vi + 7] = t.roughness
            matProps[vi + 8] = t.alpha

            doubleSided[i] = t.doubleSided
            partRoles[i] = t.role
        }

        val neckY = when {
            neckAcc.count > 0 -> ((neckAcc.sumY / neckAcc.count) - cy) * normScale
            headAcc.count > 0 -> (headAcc.minY - cy) * normScale
            else -> 0.04f
        }

        val armLPx = if (armLAcc.count > 0) ((armLAcc.sumX / armLAcc.count) - cx) * normScale else -0.5f
        val armLPy = if (armLAcc.count > 0) ((armLAcc.minY + (armLAcc.maxY - armLAcc.minY) * 0.80f) - cy) * normScale else -0.18f
        val armLPz = if (armLAcc.count > 0) ((armLAcc.sumZ / armLAcc.count) - cz) * normScale else 0f

        val armRPx = if (armRAcc.count > 0) ((armRAcc.sumX / armRAcc.count) - cx) * normScale else 0.5f
        val armRPy = if (armRAcc.count > 0) ((armRAcc.minY + (armRAcc.maxY - armRAcc.minY) * 0.80f) - cy) * normScale else -0.18f
        val armRPz = if (armRAcc.count > 0) ((armRAcc.sumZ / armRAcc.count) - cz) * normScale else 0f

        val eyeLPy = if (eyeLAcc.count > 0) ((eyeLAcc.sumY / eyeLAcc.count) - cy) * normScale else 0.32f
        val eyeRPy = if (eyeRAcc.count > 0) ((eyeRAcc.sumY / eyeRAcc.count) - cy) * normScale else 0.32f
        val plumeTopY = if (plumeAcc.count > 0) (plumeAcc.maxY - cy) * normScale else -0.65f

        return FormaTriangleMesh(
            triCount = n,
            vertices = vertices,
            normals = normals,
            matProps = matProps,
            doubleSided = doubleSided,
            partRoles = partRoles,
            originX = -cx * normScale,
            originY = -cy * normScale,
            originZ = -cz * normScale,
            neckPivotY = neckY,
            armLPivotX = armLPx,
            armLPivotY = armLPy,
            armLPivotZ = armLPz,
            armRPivotX = armRPx,
            armRPivotY = armRPy,
            armRPivotZ = armRPz,
            eyeLPivotY = eyeLPy,
            eyeRPivotY = eyeRPy,
            plumeTopY = plumeTopY
        )
    }

    private fun classifyRole(rawName: String): Byte {
        val nm = rawName.lowercase()
        return when {
            nm == "crest_plate" || nm == "outer_hex" -> ROLE_EMBLEM_BODY
            nm == "inner_bezel" -> ROLE_EMBLEM_CORE
            nm == "core_crystal" -> ROLE_CRYSTAL_CORE
            nm == "orbit_outer" || nm == "orbit_ring_outer" || nm == "guard_ring" -> ROLE_ORBIT_OUTER
            nm == "orbit_inner" || nm == "orbit_ring_inner" -> ROLE_ORBIT_INNER
            nm == "sat_a" || nm == "sat_b" -> ROLE_SATELLITE
            nm == "check_badge" || nm == "shield_check" -> ROLE_CHECKMARK
            nm == "halo_ring" -> ROLE_HALO_RING
            nm == "head" || nm == "visor" -> ROLE_BOT_HEAD
            nm == "eye_l" || nm == "eye_r" -> ROLE_BOT_EYE
            nm.startsWith("ant_") || nm.startsWith("tip_") -> ROLE_BOT_ANTENNA
            nm == "arm_l" -> ROLE_BOT_ARM_L
            nm == "arm_r" -> ROLE_BOT_ARM_R
            nm == "chest_core" || nm == "neck_collar" -> ROLE_BOT_REACTOR
            nm == "plume" -> ROLE_ROCKET_PLUME
            nm == "nozzle_ring" -> ROLE_ROCKET_NOZZLE
            nm == "rocket_body" || nm == "porthole" || nm.startsWith("fin_") -> ROLE_ROCKET_BODY
            nm == "shield_body" || nm == "shield_plate" -> ROLE_SHIELD_BODY
            nm.startsWith("fx") || nm.startsWith("fy") || nm.startsWith("fz") || nm.startsWith("n_") -> ROLE_SCANNER_CAGE
            else -> ROLE_DEFAULT
        }
    }

    private fun extractNodeMatrix(node: JSONObject): FloatArray {
        val matArr = node.optJSONArray("matrix")
        if (matArr != null && matArr.length() == 16) {
            return FloatArray(16) { idx -> matArr.optDouble(idx, if (idx % 5 == 0) 1.0 else 0.0).toFloat() }
        }
        val tArr = node.optJSONArray("translation")
        val rArr = node.optJSONArray("rotation")
        val sArr = node.optJSONArray("scale")

        val tx = tArr?.optDouble(0, 0.0)?.toFloat() ?: 0f
        val ty = tArr?.optDouble(1, 0.0)?.toFloat() ?: 0f
        val tz = tArr?.optDouble(2, 0.0)?.toFloat() ?: 0f

        val qx = rArr?.optDouble(0, 0.0)?.toFloat() ?: 0f
        val qy = rArr?.optDouble(1, 0.0)?.toFloat() ?: 0f
        val qz = rArr?.optDouble(2, 0.0)?.toFloat() ?: 0f
        val qw = rArr?.optDouble(3, 1.0)?.toFloat() ?: 1f

        val sx = sArr?.optDouble(0, 1.0)?.toFloat() ?: 1f
        val sy = sArr?.optDouble(1, 1.0)?.toFloat() ?: 1f
        val sz = sArr?.optDouble(2, 1.0)?.toFloat() ?: 1f

        val xx = qx * qx
        val yy = qy * qy
        val zz = qz * qz
        val xy = qx * qy
        val xz = qx * qz
        val yz = qy * qz
        val wx = qw * qx
        val wy = qw * qy
        val wz = qw * qz

        // Column-major glTF matrix T * R * S
        return floatArrayOf(
            (1f - 2f * (yy + zz)) * sx, (2f * (xy + wz)) * sx, (2f * (xz - wy)) * sx, 0f,
            (2f * (xy - wz)) * sy, (1f - 2f * (xx + zz)) * sy, (2f * (yz + wx)) * sy, 0f,
            (2f * (xz + wy)) * sz, (2f * (yz - wx)) * sz, (1f - 2f * (xx + yy)) * sz, 0f,
            tx, ty, tz, 1f
        )
    }

    private fun multiplyMat4(a: FloatArray, b: FloatArray): FloatArray {
        val r = FloatArray(16)
        for (col in 0 until 4) {
            val c4 = col * 4
            for (row in 0 until 4) {
                r[c4 + row] =
                    a[row] * b[c4] +
                    a[4 + row] * b[c4 + 1] +
                    a[8 + row] * b[c4 + 2] +
                    a[12 + row] * b[c4 + 3]
            }
        }
        return r
    }

    private fun appendMeshPrimitives(
        meshJson: JSONObject,
        worldMat: FloatArray,
        accessors: JSONArray,
        bufferViews: JSONArray,
        materials: JSONArray,
        buf: ByteBuffer,
        binOffset: Int,
        role: Byte,
        nodeName: String,
        out: ArrayList<RawTri>
    ) {
        val primitives = meshJson.optJSONArray("primitives") ?: return
        // Normal matrix: upper 3x3 normalized column-wise / inverted if mirrored
        val m00 = worldMat[0]; val m01 = worldMat[4]; val m02 = worldMat[8]
        val m10 = worldMat[1]; val m11 = worldMat[5]; val m12 = worldMat[9]
        val m20 = worldMat[2]; val m21 = worldMat[6]; val m22 = worldMat[10]
        val det = m00 * (m11 * m22 - m12 * m21) - m01 * (m10 * m22 - m12 * m20) + m02 * (m10 * m21 - m11 * m20)
        val mirrored = det < 0f

        for (p in 0 until primitives.length()) {
            val prim = primitives.getJSONObject(p)
            if (prim.optInt("mode", 4) != 4) continue
            val attrs = prim.optJSONObject("attributes") ?: continue
            val posAccIdx = attrs.optInt("POSITION", -1)
            if (posAccIdx < 0) continue

            val positions = readVec3Accessor(posAccIdx, accessors, bufferViews, buf, binOffset)
            val normAccIdx = attrs.optInt("NORMAL", -1)
            val rawNormals = if (normAccIdx >= 0) {
                readVec3Accessor(normAccIdx, accessors, bufferViews, buf, binOffset)
            } else null

            val matIdx = prim.optInt("material", -1)
            val mat = if (matIdx in 0 until materials.length()) materials.getJSONObject(matIdx) else null
            val pbr = mat?.optJSONObject("pbrMetallicRoughness")
            val baseCol = pbr?.optJSONArray("baseColorFactor")
            val emCol = mat?.optJSONArray("emissiveFactor")

            val r = baseCol?.optDouble(0, 0.85)?.toFloat() ?: 0.85f
            val g = baseCol?.optDouble(1, 0.90)?.toFloat() ?: 0.90f
            val b = baseCol?.optDouble(2, 0.96)?.toFloat() ?: 0.96f
            val alpha = baseCol?.optDouble(3, 1.0)?.toFloat() ?: 1.0f
            val er = emCol?.optDouble(0, 0.0)?.toFloat() ?: 0f
            val eg = emCol?.optDouble(1, 0.0)?.toFloat() ?: 0f
            val eb = emCol?.optDouble(2, 0.0)?.toFloat() ?: 0f
            val metallic = pbr?.optDouble("metallicFactor", 0.25)?.toFloat() ?: 0.25f
            val roughness = pbr?.optDouble("roughnessFactor", 0.35)?.toFloat() ?: 0.35f
            val dblSided = mat?.optBoolean("doubleSided", false) ?: false

            val idxAccIdx = prim.optInt("indices", -1)
            val indices = if (idxAccIdx >= 0) {
                readScalarAccessor(idxAccIdx, accessors, bufferViews, buf, binOffset)
            } else {
                IntArray(positions.size / 3) { it }
            }

            var t = 0
            while (t + 2 < indices.size) {
                val i0 = indices[t] * 3
                val i1 = if (mirrored) indices[t + 2] * 3 else indices[t + 1] * 3
                val i2 = if (mirrored) indices[t + 1] * 3 else indices[t + 2] * 3
                if (i0 + 2 >= positions.size || i1 + 2 >= positions.size || i2 + 2 >= positions.size) {
                    t += 3
                    continue
                }

                val ax = positions[i0]; val ay = positions[i0 + 1]; val az = positions[i0 + 2]
                val bx = positions[i1]; val by = positions[i1 + 1]; val bz = positions[i1 + 2]
                val cx = positions[i2]; val cy = positions[i2 + 1]; val cz = positions[i2 + 2]

                val x0 = worldMat[0] * ax + worldMat[4] * ay + worldMat[8] * az + worldMat[12]
                val y0 = worldMat[1] * ax + worldMat[5] * ay + worldMat[9] * az + worldMat[13]
                val z0 = worldMat[2] * ax + worldMat[6] * ay + worldMat[10] * az + worldMat[14]

                val x1 = worldMat[0] * bx + worldMat[4] * by + worldMat[8] * bz + worldMat[12]
                val y1 = worldMat[1] * bx + worldMat[5] * by + worldMat[9] * bz + worldMat[13]
                val z1 = worldMat[2] * bx + worldMat[6] * by + worldMat[10] * bz + worldMat[14]

                val x2 = worldMat[0] * cx + worldMat[4] * cy + worldMat[8] * cz + worldMat[12]
                val y2 = worldMat[1] * cx + worldMat[5] * cy + worldMat[9] * cz + worldMat[13]
                val z2 = worldMat[2] * cx + worldMat[6] * cy + worldMat[10] * cz + worldMat[14]

                val ex1 = x1 - x0; val ey1 = y1 - y0; val ez1 = z1 - z0
                val ex2 = x2 - x0; val ey2 = y2 - y0; val ez2 = z2 - z0
                var fnx = ey1 * ez2 - ez1 * ey2
                var fny = ez1 * ex2 - ex1 * ez2
                var fnz = ex1 * ey2 - ey1 * ex2
                val flen = sqrt(fnx * fnx + fny * fny + fnz * fnz).coerceAtLeast(1e-6f)
                fnx /= flen; fny /= flen; fnz /= flen

                var nx0 = fnx; var ny0 = fny; var nz0 = fnz
                var nx1 = fnx; var ny1 = fny; var nz1 = fnz
                var nx2 = fnx; var ny2 = fny; var nz2 = fnz

                if (rawNormals != null && i0 + 2 < rawNormals.size && i1 + 2 < rawNormals.size && i2 + 2 < rawNormals.size) {
                    val rnx0 = rawNormals[i0]; val rny0 = rawNormals[i0 + 1]; val rnz0 = rawNormals[i0 + 2]
                    val tnx0 = m00 * rnx0 + m01 * rny0 + m02 * rnz0
                    val tny0 = m10 * rnx0 + m11 * rny0 + m12 * rnz0
                    val tnz0 = m20 * rnx0 + m21 * rny0 + m22 * rnz0
                    val l0 = sqrt(tnx0 * tnx0 + tny0 * tny0 + tnz0 * tnz0)
                    if (l0 > 1e-5f) {
                        nx0 = tnx0 / l0; ny0 = tny0 / l0; nz0 = tnz0 / l0
                    }

                    val rnx1 = rawNormals[i1]; val rny1 = rawNormals[i1 + 1]; val rnz1 = rawNormals[i1 + 2]
                    val tnx1 = m00 * rnx1 + m01 * rny1 + m02 * rnz1
                    val tny1 = m10 * rnx1 + m11 * rny1 + m12 * rnz1
                    val tnz1 = m20 * rnx1 + m21 * rny1 + m22 * rnz1
                    val l1 = sqrt(tnx1 * tnx1 + tny1 * tny1 + tnz1 * tnz1)
                    if (l1 > 1e-5f) {
                        nx1 = tnx1 / l1; ny1 = tny1 / l1; nz1 = tnz1 / l1
                    }

                    val rnx2 = rawNormals[i2]; val rny2 = rawNormals[i2 + 1]; val rnz2 = rawNormals[i2 + 2]
                    val tnx2 = m00 * rnx2 + m01 * rny2 + m02 * rnz2
                    val tny2 = m10 * rnx2 + m11 * rny2 + m12 * rnz2
                    val tnz2 = m20 * rnx2 + m21 * rny2 + m22 * rnz2
                    val l2 = sqrt(tnx2 * tnx2 + tny2 * tny2 + tnz2 * tnz2)
                    if (l2 > 1e-5f) {
                        nx2 = tnx2 / l2; ny2 = tny2 / l2; nz2 = tnz2 / l2
                    }
                }

                out.add(
                    RawTri(
                        x0, y0, z0, x1, y1, z1, x2, y2, z2,
                        nx0, ny0, nz0, nx1, ny1, nz1, nx2, ny2, nz2,
                        r, g, b, er, eg, eb, metallic, roughness, alpha,
                        dblSided, role, nodeName
                    )
                )
                t += 3
            }
        }
    }

    private fun readVec3Accessor(
        accIdx: Int,
        accessors: JSONArray,
        bufferViews: JSONArray,
        buf: ByteBuffer,
        binOffset: Int
    ): FloatArray {
        val acc = accessors.getJSONObject(accIdx)
        val count = acc.getInt("count")
        val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
        val byteOffset = binOffset + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val stride = bv.optInt("byteStride", 12).coerceAtLeast(12)
        val out = FloatArray(count * 3)
        for (i in 0 until count) {
            val base = byteOffset + i * stride
            out[i * 3] = buf.getFloat(base)
            out[i * 3 + 1] = buf.getFloat(base + 4)
            out[i * 3 + 2] = buf.getFloat(base + 8)
        }
        return out
    }

    private fun readScalarAccessor(
        accIdx: Int,
        accessors: JSONArray,
        bufferViews: JSONArray,
        buf: ByteBuffer,
        binOffset: Int
    ): IntArray {
        val acc = accessors.getJSONObject(accIdx)
        val count = acc.getInt("count")
        val compType = acc.getInt("componentType")
        val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
        val byteOffset = binOffset + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val elemSize = when (compType) {
            5121 -> 1 // UNSIGNED_BYTE
            5123 -> 2 // UNSIGNED_SHORT
            else -> 4 // UNSIGNED_INT
        }
        val stride = bv.optInt("byteStride", elemSize).coerceAtLeast(elemSize)
        val out = IntArray(count)
        for (i in 0 until count) {
            val base = byteOffset + i * stride
            out[i] = when (compType) {
                5121 -> buf.get(base).toInt() and 0xFF
                5123 -> buf.getShort(base).toInt() and 0xFFFF
                else -> buf.getInt(base)
            }
        }
        return out
    }
}

/**
 * Interactive holographic 3D Forma mesh component with articulated per-node kinematics,
 * smooth per-vertex Gouraud + Fresnel + holographic vertex scan-wave shader,
 * inertial drag-fling + tap energy ripple, batched Canvas.drawPoints cosmic/thruster sparks,
 * and strict 0% idle background CPU lifecycle gating.
 */
@Composable
fun Forma3DModelView(
    assetName: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    initialPitchDeg: Float = 16f,
    initialYawDeg: Float = -24f,
    animateRotation: Boolean = true,
    interactive: Boolean = true,
    motionStyle: FormaMotionStyle = FormaMotionStyle.AUTO,
    speedMultiplier: Float = 1f,
    showParticles: Boolean = true,
    enableHologramScan: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val resolvedStyle = remember(assetName, motionStyle) {
        FormaMotionStyle.resolve(assetName, motionStyle)
    }
    var mesh by remember(assetName) { mutableStateOf<FormaTriangleMesh?>(null) }

    LaunchedEffect(assetName) {
        mesh = FormaMeshRepository.load(context, assetName)
    }

    if (mesh == null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(DesignTokens.Radius.cardShape)
                .background(CosmicCardSecondary.copy(alpha = 0.55f))
                .semantics { this.contentDescription = contentDescription }
        )
        return
    }

    val loaded = mesh ?: return
    val buffers = remember(loaded) { RenderBuffers(loaded.triCount) }
    val paint = remember {
        Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
        }
    }
    val particlePaint = remember {
        Paint().apply {
            isAntiAlias = true
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
    }

    var dragYawDeg by remember(assetName) { mutableFloatStateOf(0f) }
    var dragPitchDeg by remember(assetName) { mutableFloatStateOf(0f) }
    var velYaw by remember(assetName) { mutableFloatStateOf(0f) }
    var velPitch by remember(assetName) { mutableFloatStateOf(0f) }
    var tapPulse by remember(assetName) { mutableFloatStateOf(0f) }
    var animTimeSec by remember(assetName) { mutableFloatStateOf(0f) }

    // Enforce strict 0% CPU when app is backgrounded or screen stops
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val shouldAnimate = isResumed && (animateRotation || abs(velYaw) > 0.25f || abs(velPitch) > 0.25f || tapPulse > 0.01f)
    LaunchedEffect(shouldAnimate, animateRotation, speedMultiplier, resolvedStyle) {
        if (!shouldAnimate) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    if (animateRotation) {
                        animTimeSec += dt * speedMultiplier
                    }
                    if (abs(velYaw) > 0.1f || abs(velPitch) > 0.1f) {
                        dragYawDeg += velYaw * dt
                        dragPitchDeg = (dragPitchDeg + velPitch * dt).coerceIn(-68f, 68f)
                        val damping = exp(-4.8f * dt)
                        velYaw *= damping
                        velPitch *= damping
                    } else {
                        velYaw = 0f
                        velPitch = 0f
                    }
                    if (tapPulse > 0f) {
                        tapPulse = max(0f, tapPulse - dt * 1.45f)
                    }
                }
                lastNanos = frameNanos
            }
        }
    }

    var gestureMod = modifier
        .size(size)
        .semantics {
            this.contentDescription = contentDescription
            if (onClick != null) role = Role.Button
        }

    if (interactive) {
        gestureMod = gestureMod
            .pointerInput(assetName, onClick) {
                detectTapGestures(
                    onTap = {
                        tapPulse = 1f
                        velYaw += 85f
                        onClick?.invoke()
                    }
                )
            }
            .pointerInput(assetName) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragYawDeg += dragAmount.x * 0.55f
                        dragPitchDeg = (dragPitchDeg + dragAmount.y * 0.45f).coerceIn(-68f, 68f)
                        velYaw = (dragAmount.x * 16f).coerceIn(-320f, 320f)
                        velPitch = (dragAmount.y * 12f).coerceIn(-240f, 240f)
                    }
                )
            }
    } else if (onClick != null) {
        gestureMod = gestureMod.clickable(onClick = onClick)
    }

    Canvas(modifier = gestureMod) {
        val triCount = loaded.triCount
        if (triCount <= 0) return@Canvas

        val t = animTimeSec
        val pulse = tapPulse
        val pulseKick = sin(pulse * PI.toFloat())
        val cxScreen = this.size.width * 0.5f
        val cyScreen = this.size.height * 0.5f
        val baseScale = min(this.size.width, this.size.height) * 0.365f * (1f + pulseKick * 0.085f)

        val kinematics = computeGlobalKinematics(
            style = resolvedStyle,
            t = t,
            pulse = pulse,
            baseYawDeg = initialYawDeg + dragYawDeg,
            basePitchDeg = initialPitchDeg + dragPitchDeg
        )

        val cy = cos(kinematics.yawRad); val sy = sin(kinematics.yawRad)
        val cp = cos(kinematics.pitchRad); val sp = sin(kinematics.pitchRad)
        val cr = cos(kinematics.rollRad); val sr = sin(kinematics.rollRad)

        // Precompute dynamic per-part articulation trig once per frame (not per vertex)
        val partState = computePartMotionState(resolvedStyle, t, pulse)

        // Rotating secondary light for subtle metallic bevel shimmer
        val key2Angle = t * 1.15f
        val l2x = cos(key2Angle) * 0.68f
        val l2y = 0.42f
        val l2z = sin(key2Angle) * 0.68f + 0.35f
        val l2Inv = 1f / sqrt(l2x * l2x + l2y * l2y + l2z * l2z)
        val nl2x = l2x * l2Inv; val nl2y = l2y * l2Inv; val nl2z = l2z * l2Inv

        val scanPlaneY = sin(t * 1.9f) * 1.18f
        val camZ = 4.35f

        var visCount = 0
        val vArr = loaded.vertices
        val nArr = loaded.normals
        val mArr = loaded.matProps
        val roles = loaded.partRoles
        val dblArr = loaded.doubleSided

        for (tri in 0 until triCount) {
            val base = tri * 9
            val role = roles[tri]

            // Articulated Vertex 0
            transformPartPoint(
                loaded, role, partState, t,
                vArr[base], vArr[base + 1], vArr[base + 2],
                nArr[base], nArr[base + 1], nArr[base + 2],
                kinematics.bobY, cy, sy, cp, sp, cr, sr,
                buffers.tmp0
            )
            // Articulated Vertex 1
            transformPartPoint(
                loaded, role, partState, t,
                vArr[base + 3], vArr[base + 4], vArr[base + 5],
                nArr[base + 3], nArr[base + 4], nArr[base + 5],
                kinematics.bobY, cy, sy, cp, sp, cr, sr,
                buffers.tmp1
            )
            // Articulated Vertex 2
            transformPartPoint(
                loaded, role, partState, t,
                vArr[base + 6], vArr[base + 7], vArr[base + 8],
                nArr[base + 6], nArr[base + 7], nArr[base + 8],
                kinematics.bobY, cy, sy, cp, sp, cr, sr,
                buffers.tmp2
            )

            val z0 = buffers.tmp0[2]
            val z1 = buffers.tmp1[2]
            val z2 = buffers.tmp2[2]

            val w0 = camZ / (camZ - z0).coerceAtLeast(1.2f)
            val w1 = camZ / (camZ - z1).coerceAtLeast(1.2f)
            val w2 = camZ / (camZ - z2).coerceAtLeast(1.2f)

            val px0 = buffers.tmp0[0] * w0; val py0 = buffers.tmp0[1] * w0
            val px1 = buffers.tmp1[0] * w1; val py1 = buffers.tmp1[1] * w1
            val px2 = buffers.tmp2[0] * w2; val py2 = buffers.tmp2[1] * w2

            val crossZ = (px1 - px0) * (py2 - py0) - (py1 - py0) * (px2 - px0)
            if (!dblArr[tri] && crossZ <= -0.0002f) continue

            val vi = visCount * 6
            buffers.visXY[vi] = cxScreen + px0 * baseScale
            buffers.visXY[vi + 1] = cyScreen - py0 * baseScale
            buffers.visXY[vi + 2] = cxScreen + px1 * baseScale
            buffers.visXY[vi + 3] = cyScreen - py1 * baseScale
            buffers.visXY[vi + 4] = cxScreen + px2 * baseScale
            buffers.visXY[vi + 5] = cyScreen - py2 * baseScale

            val ci = visCount * 3
            buffers.visCol[ci] = shadeVertex(
                buffers.tmp0, mArr, base, role, resolvedStyle,
                nl2x, nl2y, nl2z, scanPlaneY, enableHologramScan, t, pulse, crossZ < 0f
            )
            buffers.visCol[ci + 1] = shadeVertex(
                buffers.tmp1, mArr, base, role, resolvedStyle,
                nl2x, nl2y, nl2z, scanPlaneY, enableHologramScan, t, pulse, crossZ < 0f
            )
            buffers.visCol[ci + 2] = shadeVertex(
                buffers.tmp2, mArr, base, role, resolvedStyle,
                nl2x, nl2y, nl2z, scanPlaneY, enableHologramScan, t, pulse, crossZ < 0f
            )

            buffers.triOrder[visCount] = visCount
            buffers.triDepth[visCount] = (z0 + z1 + z2) / 3f
            visCount++
        }

        if (visCount > 1) {
            quickSortDepth(buffers.triOrder, buffers.triDepth, 0, visCount - 1)
        }

        // Pack sorted visible triangles into contiguous GPU arrays
        for (s in 0 until visCount) {
            val orig = buffers.triOrder[s]
            val srcV = orig * 6
            val dstV = s * 6
            buffers.drawVerts[dstV] = buffers.visXY[srcV]
            buffers.drawVerts[dstV + 1] = buffers.visXY[srcV + 1]
            buffers.drawVerts[dstV + 2] = buffers.visXY[srcV + 2]
            buffers.drawVerts[dstV + 3] = buffers.visXY[srcV + 3]
            buffers.drawVerts[dstV + 4] = buffers.visXY[srcV + 4]
            buffers.drawVerts[dstV + 5] = buffers.visXY[srcV + 5]

            val srcC = orig * 3
            val dstC = s * 3
            buffers.drawColors[dstC] = buffers.visCol[srcC]
            buffers.drawColors[dstC + 1] = buffers.visCol[srcC + 1]
            buffers.drawColors[dstC + 2] = buffers.visCol[srcC + 2]
        }

        if (showParticles) {
            drawBatchedParticles(
                canvas = drawContext.canvas.nativeCanvas,
                style = resolvedStyle,
                t = t,
                pulse = pulse,
                cxScreen = cxScreen,
                cyScreen = cyScreen,
                scale = baseScale,
                bobY = kinematics.bobY,
                buffers = buffers,
                paint = particlePaint,
                drawBackLayer = true
            )
        }

        if (visCount > 0) {
            drawContext.canvas.nativeCanvas.drawVertices(
                AndroidCanvas.VertexMode.TRIANGLES,
                visCount * 6,
                buffers.drawVerts,
                0,
                null,
                0,
                buffers.drawColors,
                0,
                null,
                0,
                0,
                paint
            )
        }

        if (showParticles) {
            drawBatchedParticles(
                canvas = drawContext.canvas.nativeCanvas,
                style = resolvedStyle,
                t = t,
                pulse = pulse,
                cxScreen = cxScreen,
                cyScreen = cyScreen,
                scale = baseScale,
                bobY = kinematics.bobY,
                buffers = buffers,
                paint = particlePaint,
                drawBackLayer = false
            )
        }
    }
}

private class GlobalKinematics(
    val yawRad: Float,
    val pitchRad: Float,
    val rollRad: Float,
    val bobY: Float
)

private fun computeGlobalKinematics(
    style: FormaMotionStyle,
    t: Float,
    pulse: Float,
    baseYawDeg: Float,
    basePitchDeg: Float
): GlobalKinematics {
    val deg2Rad = (PI / 180.0).toFloat()
    var yaw = baseYawDeg
    var pitch = basePitchDeg
    var roll = 0f
    var bob = 0f

    when (style) {
        FormaMotionStyle.EMBLEM_FLOAT -> {
            // Pitch crest (+Y face) ~28 deg toward camera so isometric hex crest + inner core gleam clearly
            yaw += sin(t * 0.95f) * 24f
            pitch += 28f + cos(t * 1.25f) * 6f
            roll = sin(t * 0.7f) * 5f
            bob = sin(t * 2.1f) * 0.045f
        }
        FormaMotionStyle.SCANNER_GYRO -> {
            yaw += sin(t * 0.75f) * 20f
            pitch += 8f + sin(t * 1.1f) * 5f
            roll = sin(t * 0.6f) * 4f
            bob = sin(t * 2.2f) * 0.045f
        }
        FormaMotionStyle.CELEBRATION_ORBIT -> {
            yaw += sin(t * 1.3f) * 22f
            pitch -= 8f + cos(t * 1.6f) * 5f
            roll = sin(t * 1.4f) * 6f
            bob = sin(t * 2.8f) * 0.065f + sin(pulse * PI.toFloat()) * 0.08f
        }
        FormaMotionStyle.ROCKET_THRUST -> {
            yaw += sin(t * 1.15f) * 18f
            pitch += -6f + sin(t * 2.1f) * 4f
            roll = sin(t * 1.5f) * 11f
            bob = sin(t * 3.2f) * 0.06f + sin(t * 19f) * 0.008f + sin(pulse * PI.toFloat()) * 0.14f
        }
        FormaMotionStyle.SHIELD_SWEEP -> {
            yaw += sin(t * 1.1f) * 20f
            pitch -= 6f + cos(t * 1.4f) * 4f
            roll = sin(t * 0.9f) * 4f
            bob = sin(t * 2.0f) * 0.045f
        }
        FormaMotionStyle.COMPANION_ALIVE -> {
            yaw += sin(t * 0.85f) * 16f
            pitch -= 6f + cos(t * 1.3f) * 3f
            roll = sin(t * 0.9f) * 3.5f
            bob = sin(t * 2.3f) * 0.045f
        }
        FormaMotionStyle.AUTO -> Unit
    }

    return GlobalKinematics(
        yawRad = yaw * deg2Rad,
        pitchRad = pitch * deg2Rad,
        rollRad = roll * deg2Rad,
        bobY = bob
    )
}

private class PartMotionState(
    val cosInner: Float, val sinInner: Float,
    val cosOuter: Float, val sinOuter: Float,
    val cosCore: Float, val sinCore: Float,
    val cosCoreTilt: Float, val sinCoreTilt: Float,
    val coreScale: Float,
    val cosHeadY: Float, val sinHeadY: Float,
    val cosHeadX: Float, val sinHeadX: Float,
    val cosHeadZ: Float, val sinHeadZ: Float,
    val eyeBlinkY: Float,
    val armWaveCos: Float, val armWaveSin: Float,
    val armLCos: Float, val armLSin: Float,
    val plumeStretchY: Float,
    val plumeRipple: Float,
    val emblemCoreScale: Float
)

private fun computePartMotionState(
    style: FormaMotionStyle,
    t: Float,
    pulse: Float
): PartMotionState {
    val outerAngle = when (style) {
        FormaMotionStyle.SCANNER_GYRO -> t * 1.25f
        FormaMotionStyle.CELEBRATION_ORBIT -> t * 1.45f
        FormaMotionStyle.SHIELD_SWEEP -> t * 1.55f
        else -> t * 0.8f
    }
    val innerAngle = when (style) {
        FormaMotionStyle.SCANNER_GYRO -> -t * 1.85f
        FormaMotionStyle.CELEBRATION_ORBIT -> -t * 2.05f
        else -> -t * 1.1f
    }

    val coreSpin = t * 1.6f + pulse * 2.4f
    val coreTilt = sin(t * 1.4f) * 0.42f
    val coreScale = 1f + 0.08f * sin(t * 3.6f) + 0.16f * sin(pulse * PI.toFloat())

    val headYaw = sin(t * 1.15f) * 0.24f
    val headPitch = sin(t * 1.85f) * 0.09f - pulse * 0.22f
    val headRoll = sin(t * 0.9f) * 0.11f

    // Crisp digital eye blink every ~3.4 seconds
    val blinkCycle = t % 3.4f
    val eyeBlink = if (blinkCycle > 3.22f) {
        val u = (blinkCycle - 3.22f) / 0.18f
        1f - 0.88f * sin(u * PI.toFloat())
    } else 1f

    val armR = 0.58f + sin(t * 3.4f) * 0.42f + sin(pulse * PI.toFloat()) * 0.45f
    val armL = -0.14f + sin(t * 2.1f + 1.4f) * 0.18f

    val plumeLen = 1.0f + 0.36f * sin(t * 16f) + 0.16f * cos(t * 27f) + pulse * 0.5f
    val plumeWave = 1.0f + 0.11f * sin(t * 24f)

    return PartMotionState(
        cosInner = cos(innerAngle), sinInner = sin(innerAngle),
        cosOuter = cos(outerAngle), sinOuter = sin(outerAngle),
        cosCore = cos(coreSpin), sinCore = sin(coreSpin),
        cosCoreTilt = cos(coreTilt), sinCoreTilt = sin(coreTilt),
        coreScale = coreScale,
        cosHeadY = cos(headYaw), sinHeadY = sin(headYaw),
        cosHeadX = cos(headPitch), sinHeadX = sin(headPitch),
        cosHeadZ = cos(headRoll), sinHeadZ = sin(headRoll),
        eyeBlinkY = eyeBlink,
        armWaveCos = cos(armR), armWaveSin = sin(armR),
        armLCos = cos(armL), armLSin = sin(armL),
        plumeStretchY = plumeLen,
        plumeRipple = plumeWave,
        emblemCoreScale = 1f + 0.055f * sin(t * 3.0f) + pulse * 0.14f
    )
}

/**
 * Computes articulated 3D vertex + normal transform + camera Euler + perspective inputs in out[0..6].
 * out[0..2] = rotated camera-space (x, y, z)
 * out[3..5] = rotated camera-space unit normal (nx, ny, nz)
 * out[6]    = articulated object-space height for scan-wave shader
 */
private fun transformPartPoint(
    mesh: FormaTriangleMesh,
    role: Byte,
    p: PartMotionState,
    t: Float,
    vxIn: Float, vyIn: Float, vzIn: Float,
    nxIn: Float, nyIn: Float, nzIn: Float,
    bobY: Float,
    cy: Float, sy: Float,
    cp: Float, sp: Float,
    cr: Float, sr: Float,
    out: FloatArray
) {
    var x = vxIn
    var y = vyIn
    var z = vzIn
    var nx = nxIn
    var ny = nyIn
    var nz = nzIn

    when (role) {
        ROLE_EMBLEM_CORE -> {
            val ox = mesh.originX; val oz = mesh.originZ
            x = ox + (x - ox) * p.emblemCoreScale
            z = oz + (z - oz) * p.emblemCoreScale
        }
        ROLE_CRYSTAL_CORE -> {
            val ox = mesh.originX; val oy = mesh.originY; val oz = mesh.originZ
            var dx = (x - ox) * p.coreScale
            var dy = (y - oy) * p.coreScale
            var dz = (z - oz) * p.coreScale
            // Spin crystal Y then oblique Z tilt
            val rx1 = dx * p.cosCore + dz * p.sinCore
            val rz1 = -dx * p.sinCore + dz * p.cosCore
            val rx2 = rx1 * p.cosCoreTilt - dy * p.sinCoreTilt
            val ry2 = rx1 * p.sinCoreTilt + dy * p.cosCoreTilt
            x = ox + rx2; y = oy + ry2; z = oz + rz1

            val nrx1 = nx * p.cosCore + nz * p.sinCore
            val nrz1 = -nx * p.sinCore + nz * p.cosCore
            nx = nrx1 * p.cosCoreTilt - ny * p.sinCoreTilt
            ny = nrx1 * p.sinCoreTilt + ny * p.cosCoreTilt
            nz = nrz1
        }
        ROLE_ORBIT_OUTER, ROLE_SATELLITE -> {
            val ox = mesh.originX; val oy = mesh.originY; val oz = mesh.originZ
            val dx = x - ox; val dy = y - oy; val dz = z - oz
            // Dual-axis orbital ring gyroscope around origin
            val rx = dx * p.cosOuter + dz * p.sinOuter
            val rz = -dx * p.sinOuter + dz * p.cosOuter
            val ry2 = dy * 0.96f - rz * 0.28f
            val rz2 = dy * 0.28f + rz * 0.96f
            x = ox + rx; y = oy + ry2; z = oz + rz2

            val nrx = nx * p.cosOuter + nz * p.sinOuter
            val nrz = -nx * p.sinOuter + nz * p.cosOuter
            val nry2 = ny * 0.96f - nrz * 0.28f
            val nrz2 = ny * 0.28f + nrz * 0.96f
            nx = nrx; ny = nry2; nz = nrz2
        }
        ROLE_ORBIT_INNER -> {
            val ox = mesh.originX; val oy = mesh.originY; val oz = mesh.originZ
            val dx = x - ox; val dy = y - oy; val dz = z - oz
            val rx = dx * p.cosInner - dy * p.sinInner * 0.35f
            val ry = dx * p.sinInner * 0.35f + dy * p.cosInner
            val rx2 = rx * p.cosInner + dz * p.sinInner
            val rz2 = -rx * p.sinInner + dz * p.cosInner
            x = ox + rx2; y = oy + ry; z = oz + rz2

            val nrx = nx * p.cosInner - ny * p.sinInner * 0.35f
            val nry = nx * p.sinInner * 0.35f + ny * p.cosInner
            nx = nrx * p.cosInner + nz * p.sinInner
            ny = nry
            nz = -nrx * p.sinInner + nz * p.cosInner
        }
        ROLE_HALO_RING -> {
            val cHalo = cos(sin(t * 1.4f) * 0.24f)
            val sHalo = sin(sin(t * 1.4f) * 0.24f)
            val rx = x * cHalo + z * sHalo
            val rz = -x * sHalo + z * cHalo
            x = rx; z = rz
            val nrx = nx * cHalo + nz * sHalo
            val nrz = -nx * sHalo + nz * cHalo
            nx = nrx; nz = nrz
        }
        ROLE_CHECKMARK -> {
            val sCheck = 1f + 0.055f * sin(t * 3.1f)
            x *= sCheck; y *= sCheck; z *= sCheck
        }
        ROLE_BOT_HEAD, ROLE_BOT_EYE, ROLE_BOT_ANTENNA -> {
            if (role == ROLE_BOT_EYE) {
                val eyePivot = if (x < 0f) mesh.eyeLPivotY else mesh.eyeRPivotY
                y = eyePivot + (y - eyePivot) * p.eyeBlinkY
            } else if (role == ROLE_BOT_ANTENNA) {
                val sway = sin(t * 4.2f + if (x < 0f) 0f else 1.2f) * 0.025f
                x += sway * (y - mesh.neckPivotY).coerceAtLeast(0f)
            }
            val py = y - mesh.neckPivotY
            // Pitch -> Yaw -> Roll around neck joint
            val y1 = py * p.cosHeadX - z * p.sinHeadX
            val z1 = py * p.sinHeadX + z * p.cosHeadX
            val x2 = x * p.cosHeadY + z1 * p.sinHeadY
            val z2 = -x * p.sinHeadY + z1 * p.cosHeadY
            val x3 = x2 * p.cosHeadZ - y1 * p.sinHeadZ
            val y3 = x2 * p.sinHeadZ + y1 * p.cosHeadZ
            x = x3; y = mesh.neckPivotY + y3; z = z2

            val ny1 = ny * p.cosHeadX - nz * p.sinHeadX
            val nz1 = ny * p.sinHeadX + nz * p.cosHeadX
            val nx2 = nx * p.cosHeadY + nz1 * p.sinHeadY
            val nz2 = -nx * p.sinHeadY + nz1 * p.cosHeadY
            nx = nx2 * p.cosHeadZ - ny1 * p.sinHeadZ
            ny = nx2 * p.sinHeadZ + ny1 * p.cosHeadZ
            nz = nz2
        }
        ROLE_BOT_ARM_R -> {
            val dx = x - mesh.armRPivotX
            val dy = y - mesh.armRPivotY
            val dz = z - mesh.armRPivotZ
            // Cheerful wave outward + slightly forward around right shoulder
            val ax = dx * p.armWaveCos - dy * p.armWaveSin
            val ay = dx * p.armWaveSin + dy * p.armWaveCos
            x = mesh.armRPivotX + ax
            y = mesh.armRPivotY + ay
            z = mesh.armRPivotZ + dz

            val nax = nx * p.armWaveCos - ny * p.armWaveSin
            val nay = nx * p.armWaveSin + ny * p.armWaveCos
            nx = nax; ny = nay
        }
        ROLE_BOT_ARM_L -> {
            val dx = x - mesh.armLPivotX
            val dy = y - mesh.armLPivotY
            val dz = z - mesh.armLPivotZ
            val ax = dx * p.armLCos - dy * p.armLSin
            val ay = dx * p.armLSin + dy * p.armLCos
            x = mesh.armLPivotX + ax
            y = mesh.armLPivotY + ay
            z = mesh.armLPivotZ + dz

            val nax = nx * p.armLCos - ny * p.armLSin
            val nay = nx * p.armLSin + ny * p.armLCos
            nx = nax; ny = nay
        }
        ROLE_ROCKET_PLUME -> {
            val top = mesh.plumeTopY
            if (y < top) {
                val distBelow = top - y
                val radial = p.plumeRipple * (1f + 0.08f * sin(t * 26f + distBelow * 9f))
                x *= radial
                z *= radial
                y = top - distBelow * p.plumeStretchY
            }
        }
        ROLE_ROCKET_BODY, ROLE_ROCKET_NOZZLE -> {
            // Subtle aerodynamic axial roll shimmer around rocket vertical centerline
            val rollAngle = sin(t * 2.2f) * 0.22f
            val rc = cos(rollAngle); val rs = sin(rollAngle)
            val rx = x * rc + z * rs
            val rz = -x * rs + z * rc
            x = rx; z = rz
            val nrx = nx * rc + nz * rs
            val nrz = -nx * rs + nz * rc
            nx = nrx; nz = nrz
        }
    }

    out[6] = y
    y += bobY

    // Global camera rotation: Yaw (Y) -> Pitch (X) -> Roll (Z)
    val x1 = x * cy + z * sy
    val z1 = -x * sy + z * cy
    val y2 = y * cp - z1 * sp
    val z2 = y * sp + z1 * cp
    out[0] = x1 * cr - y2 * sr
    out[1] = x1 * sr + y2 * cr
    out[2] = z2

    val nx1 = nx * cy + nz * sy
    val nz1 = -nx * sy + nz * cy
    val ny2 = ny * cp - nz1 * sp
    val nz2 = ny * sp + nz1 * cp
    out[3] = nx1 * cr - ny2 * sr
    out[4] = nx1 * sr + ny2 * cr
    out[5] = nz2
}

/**
 * Per-vertex Gouraud Blinn-Phong + Fresnel rim + traveling holographic vertex scan shader.
 */
private fun shadeVertex(
    vData: FloatArray,
    matProps: FloatArray,
    matOffset: Int,
    role: Byte,
    style: FormaMotionStyle,
    l2x: Float, l2y: Float, l2z: Float,
    scanPlaneY: Float,
    enableHologramScan: Boolean,
    t: Float,
    pulse: Float,
    flipNormal: Boolean
): Int {
    val nx = if (flipNormal) -vData[3] else vData[3]
    val ny = if (flipNormal) -vData[4] else vData[4]
    val nz = if (flipNormal) -vData[5] else vData[5]
    val objY = vData[6]

    // Key directional light (top-left-front) normalized (-0.42, 0.68, 0.60)
    val ndotl1 = max(0f, nx * -0.42f + ny * 0.68f + nz * 0.60f)
    // Secondary rotating cyber rim light
    val ndotl2 = max(0f, nx * l2x + ny * l2y + nz * l2z)

    // Half-vector H = normalize(L1 + V(0,0,1)) = (-0.23, 0.37, 0.90)
    val ndoth = max(0f, nx * -0.23f + ny * 0.37f + nz * 0.90f)
    val metallic = matProps[matOffset + 6]
    val roughness = matProps[matOffset + 7].coerceIn(0.05f, 1f)
    val shininess = (1f - roughness) * 42f + 6f
    val spec = ndoth.pow(shininess) * (0.28f + metallic * 0.55f)

    // Fresnel holographic rim highlight at grazing angles
    val fresnel = (1f - nz.coerceIn(0f, 1f)).pow(2.3f) * (0.35f + metallic * 0.30f)

    var baseR = matProps[matOffset]
    var baseG = matProps[matOffset + 1]
    var baseB = matProps[matOffset + 2]
    var emR = matProps[matOffset + 3]
    var emG = matProps[matOffset + 4]
    var emB = matProps[matOffset + 5]
    val alpha = matProps[matOffset + 8]

    // Dynamic reactor & thruster shader modulation
    if (role == ROLE_BOT_REACTOR || role == ROLE_CRYSTAL_CORE || role == ROLE_EMBLEM_CORE) {
        val boost = 1.0f + 0.45f * sin(t * 3.6f) + pulse * 0.75f
        emR *= boost; emG *= boost; emB *= boost
    } else if (role == ROLE_BOT_EYE) {
        val eyeBoost = 1.25f + 0.25f * sin(t * 5.0f) + pulse * 0.8f
        emR *= eyeBoost; emG *= eyeBoost; emB *= eyeBoost
    } else if (role == ROLE_ROCKET_PLUME) {
        val hotMix = ((objY + 1.2f) * 1.4f).coerceIn(0f, 1f)
        baseR = 1.0f; baseG = 0.55f + hotMix * 0.42f; baseB = 0.12f + hotMix * 0.75f
        emR = 0.92f; emG = 0.42f + hotMix * 0.5f; emB = 0.08f + hotMix * 0.6f
    }

    // Traveling holographic energy wave + tap burst ripple
    var scanIntensity = 0f
    if (enableHologramScan) {
        val dy = objY - scanPlaneY
        scanIntensity = exp(-dy * dy * 28f) * when (style) {
            FormaMotionStyle.SHIELD_SWEEP -> 0.42f
            FormaMotionStyle.SCANNER_GYRO -> 0.36f
            FormaMotionStyle.EMBLEM_FLOAT -> 0.28f
            else -> 0.18f
        }
    }
    val tapWave = if (pulse > 0.02f) {
        val waveRadius = (1f - pulse) * 1.6f
        val d = abs(sqrt(vData[0] * vData[0] + vData[1] * vData[1]) - waveRadius)
        exp(-d * d * 24f) * pulse * 0.65f
    } else 0f

    val ambient = 0.26f
    val diffuse = ambient + ndotl1 * 0.74f + ndotl2 * 0.26f

    val outR = (baseR * diffuse + spec * 0.88f + emR + fresnel * 0.14f + scanIntensity * 0.16f + tapWave * 0.35f)
        .coerceIn(0f, 1f)
    val outG = (baseG * diffuse + spec * 0.94f + emG + fresnel * 0.78f + scanIntensity * 0.86f + tapWave * 0.92f)
        .coerceIn(0f, 1f)
    val outB = (baseB * diffuse + spec * 1.00f + emB + fresnel * 1.00f + scanIntensity * 1.00f + tapWave * 1.00f)
        .coerceIn(0f, 1f)

    val aInt = (alpha * 255f).toInt().coerceIn(0, 255)
    val rInt = (outR * 255f).toInt().coerceIn(0, 255)
    val gInt = (outG * 255f).toInt().coerceIn(0, 255)
    val bInt = (outB * 255f).toInt().coerceIn(0, 255)
    return (aInt shl 24) or (rInt shl 16) or (gInt shl 8) or bInt
}

/**
 * Emits 1 batched Canvas.drawPoints call per layer (behind/front of 3D mesh) with zero heap allocations.
 */
private fun drawBatchedParticles(
    canvas: AndroidCanvas,
    style: FormaMotionStyle,
    t: Float,
    pulse: Float,
    cxScreen: Float,
    cyScreen: Float,
    scale: Float,
    bobY: Float,
    buffers: RenderBuffers,
    paint: Paint,
    drawBackLayer: Boolean
) {
    val count = 14
    var writeIdx = 0
    val xy = buffers.particleXY

    for (i in 0 until count) {
        val phase = i.toFloat() / count.toFloat()
        var px = 0f
        var py = 0f
        var pz = 0f

        when (style) {
            FormaMotionStyle.ROCKET_THRUST -> {
                val life = (t * 2.4f + phase) % 1f
                px = sin(i * 17.3f + t * 8f) * (0.08f + life * 0.24f)
                py = -0.62f - life * 0.78f + bobY
                pz = cos(i * 11.7f + t * 6f) * (0.06f + life * 0.16f)
            }
            FormaMotionStyle.CELEBRATION_ORBIT -> {
                val lift = (t * 0.75f + phase) % 1f
                val angle = phase * 6.283f + t * 1.8f
                val r = 0.72f + 0.42f * sin(lift * 3.1416f) + pulse * 0.2f
                px = cos(angle) * r
                py = -0.85f + lift * 1.70f + bobY
                pz = sin(angle) * r
            }
            else -> {
                val angle = phase * 6.283f + t * (1.1f + (i % 3) * 0.25f)
                val r = 1.05f + 0.18f * sin(phase * 12f + t) + pulse * 0.18f
                val tilt = (i % 2 * 2 - 1) * 0.42f
                px = cos(angle) * r
                py = sin(angle * 2f + phase) * 0.38f + cos(angle) * r * tilt + bobY
                pz = sin(angle) * r
            }
        }

        val isBack = pz < 0f
        if (isBack != drawBackLayer) continue

        xy[writeIdx * 2] = cxScreen + px * scale
        xy[writeIdx * 2 + 1] = cyScreen - py * scale
        writeIdx++
    }

    if (writeIdx <= 0) return

    val col = when (style) {
        FormaMotionStyle.ROCKET_THRUST -> if (drawBackLayer) 0x88FF9E2C.toInt() else 0xCC22D3EE.toInt()
        FormaMotionStyle.CELEBRATION_ORBIT -> if (drawBackLayer) 0x7734D399.toInt() else 0xDD67E8F9.toInt()
        else -> if (drawBackLayer) 0x554E56F5.toInt() else 0xBB22D3EE.toInt()
    }
    paint.color = col
    paint.strokeWidth = (scale * if (drawBackLayer) 0.042f else 0.056f).coerceIn(2.2f, 6.5f)
    canvas.drawPoints(xy, 0, writeIdx * 2, paint)
}

private class RenderBuffers(maxTris: Int) {
    val visXY = FloatArray(maxTris * 6)
    val visCol = IntArray(maxTris * 3)
    val drawVerts = FloatArray(maxTris * 6)
    val drawColors = IntArray(maxTris * 3)
    val triOrder = IntArray(maxTris)
    val triDepth = FloatArray(maxTris)
    val particleXY = FloatArray(32)
    val tmp0 = FloatArray(7)
    val tmp1 = FloatArray(7)
    val tmp2 = FloatArray(7)
}

private fun quickSortDepth(order: IntArray, depth: FloatArray, low: Int, high: Int) {
    var l = low
    var h = high
    while (l < h) {
        val mid = (l + h) ushr 1
        val pivot = depth[order[mid]]
        var i = l
        var j = h
        while (i <= j) {
            while (depth[order[i]] < pivot) i++
            while (depth[order[j]] > pivot) j--
            if (i <= j) {
                val tmp = order[i]
                order[i] = order[j]
                order[j] = tmp
                i++
                j--
            }
        }
        if (j - l < h - i) {
            if (l < j) quickSortDepth(order, depth, l, j)
            l = i
        } else {
            if (i < h) quickSortDepth(order, depth, i, h)
            h = j
        }
    }
}
