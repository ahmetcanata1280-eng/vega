package com.aca.vega.domain.space3d

import com.aca.vega.domain.model.Camera3DState
import com.aca.vega.domain.model.CelestialBodyType
import com.aca.vega.domain.model.GhostNodePreview
import com.aca.vega.domain.model.ProjectedPoint2D
import com.aca.vega.domain.model.SpaceNodeRenderModel
import com.aca.vega.domain.model.Vec3
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class ProjectedSectorLabel(
    val folderId: Long?,
    val name: String,
    val colorHex: String,
    val worldCenter: Vec3,
    val projected: ProjectedPoint2D
)

object Projection3DEngine {

    private const val BASE_FOCAL_LENGTH = 940f
    private const val NEAR_CLIP_PLANE = 35f
    private const val FAR_CLIP_PLANE = 5200f
    private const val BASE_CAMERA_DISTANCE = 1150f

    private const val MIN_PITCH_RAD = -1.38f
    private const val MAX_PITCH_RAD = 1.38f
    private const val MIN_ZOOM = 240f
    private const val MAX_ZOOM = 3000f

    private val Camera3DState.yawRadCompat: Float
        get() = yawRadians

    private val Camera3DState.pitchRadCompat: Float
        get() = pitchRadians

    private val Camera3DState.zoomDistanceCompat: Float
        get() = if (zoom <= 10f) {
            (BASE_CAMERA_DISTANCE / zoom.coerceAtLeast(0.15f)).coerceIn(MIN_ZOOM, MAX_ZOOM)
        } else {
            zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        }

    fun clampPitch(pitchRad: Float): Float = pitchRad.coerceIn(MIN_PITCH_RAD, MAX_PITCH_RAD)

    fun clampZoom(zoomDistance: Float): Float = zoomDistance.coerceIn(MIN_ZOOM, MAX_ZOOM)

    fun project3DTo2D(
        point: Vec3,
        camera: Camera3DState,
        viewportWidth: Float,
        viewportHeight: Float
    ): ProjectedPoint2D {
        if (viewportWidth <= 1f || viewportHeight <= 1f) {
            return ProjectedPoint2D(
                screenX = 0f,
                screenY = 0f,
                depthZ = 0f,
                scale = 1f,
                isVisible = false
            )
        }

        val relX = point.x - camera.target.x
        val relY = point.y - camera.target.y
        val relZ = point.z - camera.target.z

        val cosYaw = cos(camera.yawRadCompat)
        val sinYaw = sin(camera.yawRadCompat)
        val cosPitch = cos(camera.pitchRadCompat)
        val sinPitch = sin(camera.pitchRadCompat)

        // Yaw rotation around Y-axis
        val x1 = relX * cosYaw - relZ * sinYaw
        val z1 = relX * sinYaw + relZ * cosYaw
        val y1 = relY

        // Pitch rotation around X-axis
        val y2 = y1 * cosPitch - z1 * sinPitch
        val z2 = y1 * sinPitch + z1 * cosPitch
        val x2 = x1

        val cameraSpaceZ = z2 + camera.zoomDistanceCompat

        if (cameraSpaceZ < NEAR_CLIP_PLANE || cameraSpaceZ > FAR_CLIP_PLANE) {
            return ProjectedPoint2D(
                screenX = viewportWidth * 0.5f,
                screenY = viewportHeight * 0.5f,
                depthZ = cameraSpaceZ,
                scale = 0.01f,
                isVisible = false
            )
        }

        val viewportFactor = min(viewportWidth, viewportHeight) / 410f
        val effectiveFocal = BASE_FOCAL_LENGTH * viewportFactor.coerceIn(0.75f, 1.55f)
        val perspectiveScale = (effectiveFocal / cameraSpaceZ).coerceIn(0.08f, 4.2f)

        val centerX = viewportWidth * 0.5f + camera.panOffsetX
        val centerY = viewportHeight * 0.5f + camera.panOffsetY

        val screenX = centerX + x2 * perspectiveScale
        val screenY = centerY + y2 * perspectiveScale

        val margin = 160f
        val withinBounds = screenX >= -margin &&
            screenX <= viewportWidth + margin &&
            screenY >= -margin &&
            screenY <= viewportHeight + margin

        return ProjectedPoint2D(
            screenX = screenX,
            screenY = screenY,
            depthZ = cameraSpaceZ,
            scale = perspectiveScale,
            isVisible = withinBounds
        )
    }

    fun projectAndSortNodes(
        nodes: List<SpaceNodeRenderModel>,
        camera: Camera3DState,
        viewportWidth: Float,
        viewportHeight: Float
    ): List<SpaceNodeRenderModel> {
        if (nodes.isEmpty()) return emptyList()

        val projectedWithDepth = ArrayList<Pair<SpaceNodeRenderModel, Float>>(nodes.size)
        for (i in nodes.indices) {
            val node = nodes[i]
            val p = project3DTo2D(
                point = node.position,
                camera = camera,
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight
            )
            projectedWithDepth.add(node to p.depthZ)
        }

        // Painter's Algorithm: draw furthest (largest depthZ) first, nearest (smallest depthZ) last
        projectedWithDepth.sortByDescending { it.second }
        return projectedWithDepth.map { it.first }
    }

    fun projectGhostPreviews(
        ghosts: List<GhostNodePreview>,
        camera: Camera3DState,
        viewportWidth: Float,
        viewportHeight: Float
    ): List<Pair<GhostNodePreview, Pair<ProjectedPoint2D, ProjectedPoint2D>>> {
        if (ghosts.isEmpty()) return emptyList()
        return ghosts.map { ghost ->
            val fromP = project3DTo2D(ghost.currentPos, camera, viewportWidth, viewportHeight)
            val toP = project3DTo2D(ghost.proposedPos, camera, viewportWidth, viewportHeight)
            ghost to (fromP to toP)
        }
    }

    fun baseVisualRadiusPx(bodyType: CelestialBodyType, densityScale: Float = 1f): Float {
        val base = when (bodyType) {
            CelestialBodyType.PLANET -> 24f
            CelestialBodyType.STAR -> 14.5f
            CelestialBodyType.SATELLITE -> 9.2f
        }
        return base * densityScale
    }

    fun computeScreenRadiusPx(
        node: SpaceNodeRenderModel,
        densityScale: Float = 1f,
        screenScale: Float = 1f
    ): Float {
        val base = baseVisualRadiusPx(node.bodyType, densityScale)
        val scaled = base * screenScale
        val minR = when (node.bodyType) {
            CelestialBodyType.PLANET -> 10f * densityScale
            CelestialBodyType.STAR -> 6.5f * densityScale
            CelestialBodyType.SATELLITE -> 4.5f * densityScale
        }
        val maxR = when (node.bodyType) {
            CelestialBodyType.PLANET -> 52f * densityScale
            CelestialBodyType.STAR -> 32f * densityScale
            CelestialBodyType.SATELLITE -> 20f * densityScale
        }
        return scaled.coerceIn(minR, maxR)
    }

    fun hitTestNode(
        touchX: Float,
        touchY: Float,
        sortedNodesBackToFront: List<SpaceNodeRenderModel>,
        densityScale: Float = 1f,
        touchPaddingPx: Float = 18f,
        camera: Camera3DState = Camera3DState(),
        viewportWidth: Float = 1080f,
        viewportHeight: Float = 1920f
    ): SpaceNodeRenderModel? {
        if (sortedNodesBackToFront.isEmpty()) return null

        var bestCandidate: SpaceNodeRenderModel? = null
        var bestNormalizedDistance = Float.MAX_VALUE

        // Iterate front-to-back (nearest to camera first)
        for (i in sortedNodesBackToFront.size - 1 downTo 0) {
            val node = sortedNodesBackToFront[i]
            val projected = project3DTo2D(node.position, camera, viewportWidth, viewportHeight)
            if (!projected.isVisible) continue

            val visualRadius = computeScreenRadiusPx(node, densityScale, projected.scale)
            val hitRadius = max(visualRadius + touchPaddingPx * densityScale, 26f * densityScale)

            val dx = touchX - projected.screenX
            val dy = touchY - projected.screenY
            val dist = hypot(dx, dy)

            if (dist <= hitRadius) {
                if (dist <= visualRadius * 1.15f) {
                    return node
                }
                val normalized = dist / hitRadius
                if (normalized < bestNormalizedDistance) {
                    bestNormalizedDistance = normalized
                    bestCandidate = node
                }
            }
        }

        return bestCandidate
    }

    fun screenDeltaToWorldDelta(
        deltaScreenX: Float,
        deltaScreenY: Float,
        nodeDepthZ: Float,
        camera: Camera3DState,
        viewportWidth: Float,
        viewportHeight: Float
    ): Vec3 {
        val safeW = max(viewportWidth, 1f)
        val safeH = max(viewportHeight, 1f)
        val viewportFactor = (min(safeW, safeH) / 410f).coerceIn(0.75f, 1.55f)
        val effectiveFocal = BASE_FOCAL_LENGTH * viewportFactor
        val effectiveDepth = nodeDepthZ.coerceIn(NEAR_CLIP_PLANE + 20f, FAR_CLIP_PLANE)
        val perspectiveScale = (effectiveFocal / effectiveDepth).coerceIn(0.08f, 4.2f)

        // Camera-plane delta
        val dxCam = deltaScreenX / perspectiveScale
        val dyCam = deltaScreenY / perspectiveScale
        val dzCam = 0f

        val cosYaw = cos(camera.yawRadCompat)
        val sinYaw = sin(camera.yawRadCompat)
        val cosPitch = cos(camera.pitchRadCompat)
        val sinPitch = sin(camera.pitchRadCompat)

        // Inverse Pitch (rotate by -pitch around X-axis)
        val x1 = dxCam
        val y1 = dyCam * cosPitch + dzCam * sinPitch
        val z1 = -dyCam * sinPitch + dzCam * cosPitch

        // Inverse Yaw (rotate by -yaw around Y-axis)
        val worldDX = x1 * cosYaw + z1 * sinYaw
        val worldDY = y1
        val worldDZ = -x1 * sinYaw + z1 * cosYaw

        return Vec3(worldDX, worldDY, worldDZ)
    }

    fun panScreenDeltaToTargetDelta(
        deltaScreenX: Float,
        deltaScreenY: Float,
        camera: Camera3DState,
        viewportWidth: Float,
        viewportHeight: Float
    ): Vec3 {
        return screenDeltaToWorldDelta(
            deltaScreenX = -deltaScreenX,
            deltaScreenY = -deltaScreenY,
            nodeDepthZ = camera.zoomDistanceCompat,
            camera = camera,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight
        )
    }

    fun applyOrbitGesture(
        camera: Camera3DState,
        dragDeltaX: Float,
        dragDeltaY: Float,
        sensitivity: Float = 0.0058f
    ): Camera3DState {
        val nextYaw = camera.yawRadians - dragDeltaX * sensitivity
        val nextPitch = clampPitch(camera.pitchRadians - dragDeltaY * sensitivity)
        return camera.copy(
            yawRadians = nextYaw,
            pitchRadians = nextPitch
        )
    }

    fun applyZoomAndPanGesture(
        camera: Camera3DState,
        zoomChange: Float,
        panX: Float,
        panY: Float
    ): Camera3DState {
        val safeZoomFactor = if (zoomChange > 0.05f) zoomChange else 1f
        val nextZoom = if (camera.zoom <= 10f) {
            (camera.zoom * safeZoomFactor).coerceIn(0.22f, 3.8f)
        } else {
            clampZoom(camera.zoom / safeZoomFactor)
        }
        return camera.copy(
            zoom = nextZoom,
            panOffsetX = (camera.panOffsetX + panX).coerceIn(-1800f, 1800f),
            panOffsetY = (camera.panOffsetY + panY).coerceIn(-1800f, 1800f)
        )
    }

    fun interpolateCamera(
        from: Camera3DState,
        to: Camera3DState,
        fraction: Float
    ): Camera3DState {
        val t = fraction.coerceIn(0f, 1f)
        val smoothT = t * t * (3f - 2f * t)
        return Camera3DState(
            yawRadians = lerp(from.yawRadians, to.yawRadians, smoothT),
            pitchRadians = clampPitch(lerp(from.pitchRadians, to.pitchRadians, smoothT)),
            zoom = lerp(from.zoom, to.zoom, smoothT),
            target = from.target.lerp(to.target, smoothT),
            panOffsetX = lerp(from.panOffsetX, to.panOffsetX, smoothT),
            panOffsetY = lerp(from.panOffsetY, to.panOffsetY, smoothT)
        )
    }

    fun depthAlphaFactor(depthZ: Float, zoomDistance: Float): Float {
        val effectiveZoomDistance = if (zoomDistance <= 10f) {
            (BASE_CAMERA_DISTANCE / zoomDistance.coerceAtLeast(0.15f)).coerceIn(MIN_ZOOM, MAX_ZOOM)
        } else {
            zoomDistance
        }
        val relative = (depthZ - effectiveZoomDistance) / 950f
        return (1f - relative * 0.42f).coerceIn(0.28f, 1f)
    }

    private fun lerp(start: Float, stop: Float, fraction: Float): Float {
        return start + (stop - start) * fraction
    }
}
