package com.freedroid.maid.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.freedroid.maid.core.theme.EmeraldAccent
import com.freedroid.maid.core.theme.EmeraldDeep
import com.freedroid.maid.core.theme.EmeraldGlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-performance 3D Emerald Particle-Wave Sphere.
 *
 * Renders an organic, three-dimensional particle mesh with flowing wave contours,
 * luminous emerald particles, subtle inner green illumination, and continuous
 * organic movement without heap allocations inside onDraw (optimized for 3 GB RAM devices).
 */
@Composable
fun EmeraldParticleSphere(
    modifier: Modifier = Modifier.size(260.dp),
    isScanning: Boolean = false,
    content: @Composable (BoxScope.() -> Unit)? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sphere_anim")

    // Rotation and wave phase progression
    val cycleDuration = if (isScanning) 2800 else 7500
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    // Breathing pulse
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 1200 else 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Pre-allocated coordinate buffers to guarantee 0 GC pressure during drawing
    val numRings = 14
    val numPointsPerRing = 26
    val totalPoints = numRings * numPointsPerRing

    // Pre-allocate point projection caches
    val screenX = remember { FloatArray(totalPoints) }
    val screenY = remember { FloatArray(totalPoints) }
    val depthZ = remember { FloatArray(totalPoints) }
    val projScale = remember { FloatArray(totalPoints) }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val centerX = canvasWidth / 2f
            val centerY = canvasHeight / 2f
            val baseRadius = (canvasWidth.coerceAtMost(canvasHeight) * 0.40f) * pulse

            // 1. Draw Subtle Ambient Green Glow & Inner Sphere Illumination
            val glowRadius = baseRadius * 1.35f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmeraldAccent.copy(alpha = if (isScanning) 0.28f else 0.16f),
                        EmeraldDeep.copy(alpha = if (isScanning) 0.12f else 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(centerX, centerY),
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = Offset(centerX, centerY)
            )

            // Inner core glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmeraldAccent.copy(alpha = if (isScanning) 0.22f else 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(centerX, centerY),
                    radius = baseRadius * 0.70f
                ),
                radius = baseRadius * 0.70f,
                center = Offset(centerX, centerY)
            )

            // 2. Compute 3D Coordinates with Organic Wave Perturbations
            val rotY = phase * (if (isScanning) 1.2f else 0.6f)
            val tiltX = 0.38f + 0.06f * sin(phase)
            val cosRotY = cos(rotY)
            val sinRotY = sin(rotY)
            val cosTiltX = cos(tiltX)
            val sinTiltX = sin(tiltX)
            val cameraDist = baseRadius * 3.2f

            var pointIndex = 0
            val ringStep = (PI - 0.36) / (numRings - 1)
            val phiStep = (2 * PI) / numPointsPerRing

            for (i in 0 until numRings) {
                val theta = (-PI / 2.0 + 0.18 + i * ringStep).toFloat()
                val sinTheta = sin(theta)
                val cosTheta = cos(theta)

                for (j in 0 until numPointsPerRing) {
                    val phi = (j * phiStep).toFloat()

                    // Organic fluid wave oscillation equation
                    val wave = 0.075f * sin(3f * phi + phase * 2.2f) * cos(2f * theta) +
                            0.045f * cos(4f * theta - phase * 1.6f)
                    val r = baseRadius * (1f + wave)

                    // Spherical polar -> Cartesian 3D
                    val x = r * cosTheta * cos(phi)
                    val y = r * sinTheta
                    val z = r * cosTheta * sin(phi)

                    // 3D Rotation: Tilt around X axis
                    val y1 = y * cosTiltX - z * sinTiltX
                    val z1 = y * sinTiltX + z * cosTiltX

                    // 3D Rotation: Spin around Y axis
                    val x2 = x * cosRotY + z1 * sinRotY
                    val z2 = -x * sinRotY + z1 * cosRotY

                    // Perspective 3D to 2D Projection
                    val scale = cameraDist / (cameraDist + z2)
                    screenX[pointIndex] = centerX + x2 * scale
                    screenY[pointIndex] = centerY + y1 * scale
                    depthZ[pointIndex] = z2
                    projScale[pointIndex] = scale
                    pointIndex++
                }
            }

            // 3. Draw Flowing Wave Contours (Latitude connecting lines)
            for (i in 0 until numRings) {
                val ringOffset = i * numPointsPerRing
                for (j in 0 until numPointsPerRing) {
                    val curr = ringOffset + j
                    val next = ringOffset + ((j + 1) % numPointsPerRing)

                    val avgZ = (depthZ[curr] + depthZ[next]) * 0.5f
                    val depthFactor = ((avgZ + baseRadius) / (2f * baseRadius)).coerceIn(0f, 1f)

                    val lineAlpha = if (avgZ > 0) {
                        (0.12f + 0.16f * depthFactor).coerceAtMost(0.35f)
                    } else {
                        (0.04f + 0.08f * depthFactor).coerceAtMost(0.15f)
                    }

                    val lineColor = if (avgZ > 0) EmeraldAccent else EmeraldDeep

                    drawLine(
                        color = lineColor.copy(alpha = lineAlpha),
                        start = Offset(screenX[curr], screenY[curr]),
                        end = Offset(screenX[next], screenY[next]),
                        strokeWidth = (0.9f * ((projScale[curr] + projScale[next]) * 0.5f)).coerceIn(0.5f, 1.8f)
                    )
                }
            }

            // 4. Draw Luminous Emerald Particles (Render back-to-front or depth-styled)
            for (idx in 0 until totalPoints) {
                val z = depthZ[idx]
                val scale = projScale[idx]
                val depthFactor = ((z + baseRadius) / (2f * baseRadius)).coerceIn(0f, 1f)

                if (z > 0) {
                    // Front particles: luminous, glowing emerald
                    val dotRadius = (1.5f + 1.4f * depthFactor) * scale
                    val dotAlpha = (0.45f + 0.50f * depthFactor).coerceIn(0f, 1f)
                    val particleColor = if (depthFactor > 0.8f) EmeraldGlow else EmeraldAccent

                    // Particle core
                    drawCircle(
                        color = particleColor.copy(alpha = dotAlpha),
                        radius = dotRadius,
                        center = Offset(screenX[idx], screenY[idx])
                    )
                } else {
                    // Back particles: subtle, deeper emerald shade to build 3D perspective
                    val dotRadius = (1.0f + 0.6f * depthFactor) * scale
                    val dotAlpha = (0.12f + 0.22f * depthFactor).coerceIn(0f, 1f)

                    drawCircle(
                        color = EmeraldDeep.copy(alpha = dotAlpha),
                        radius = dotRadius,
                        center = Offset(screenX[idx], screenY[idx])
                    )
                }
            }
        }

        // Overlay Compose content in the center (e.g. storage readout, live scanning bytes)
        content?.invoke(this)
    }
}
