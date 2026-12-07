package com.example.engine3d

import com.example.domain.model.AnimationMode
import com.example.domain.model.AnimationParameter
import com.example.domain.model.ParameterTarget
import com.example.domain.model.Studio3DState
import com.example.domain.model.WaveDriver
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

data class EvaluatedRig(
    val rotXDeg: Float = 0f,
    val rotYDeg: Float = 0f,
    val rotZDeg: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val scaleZ: Float = 1f,
    val waveAmp: Float = 0.12f,
    val waveFreq: Float = 2.2f,
    val twistDeg: Float = 0f,
    val orbitRadius: Float = 1.7f,
    val orbitAngleDeg: Float = 0f,
    val specularPow: Float = 48f,
    val rimIntensity: Float = 0.9f,
    val hueDeg: Float = 190f,
    val wireframeMix: Float = 0.35f,
    val bounceY: Float = 0f,
    val scatterExplode: Float = 0f,
    val lightAzimuthDeg: Float = 45f,
    val particleCount: Int = 6
)

object ParameterEvaluator {
    fun evaluate(state: Studio3DState, timeSec: Float): EvaluatedRig {
        val visionSignal = (state.lastDetectedCount.coerceAtMost(5) * 0.16f +
            state.lastConfidence * 0.65f).coerceIn(0f, 1.5f)

        val accum = mutableMapOf<ParameterTarget, Float>()
        // Initialize neutral baselines
        accum[ParameterTarget.SCALE_UNIFORM] = 1f
        accum[ParameterTarget.SCALE_X] = 1f
        accum[ParameterTarget.SCALE_Y] = 1f
        accum[ParameterTarget.SCALE_Z] = 1f
        accum[ParameterTarget.ORBIT_RADIUS] = 1.65f
        accum[ParameterTarget.SPECULAR_GLOW] = 48f
        accum[ParameterTarget.RIM_INTENSITY] = 0.75f
        accum[ParameterTarget.HUE_SHIFT] = 185f
        accum[ParameterTarget.WIREFRAME_MIX] = if (state.wireframeOverlay) 0.4f else 0f
        accum[ParameterTarget.WAVE_FREQUENCY] = 2.0f
        accum[ParameterTarget.LIGHT_AZIMUTH] = 45f
        accum[ParameterTarget.PARTICLE_COUNT] = 6f

        val touchedScaleUniform = BooleanArray(1)
        val hasTarget = mutableSetOf<ParameterTarget>()

        for (param in state.parameters) {
            if (!param.enabled) continue
            val wave = evalWave(param, timeSec, visionSignal)
            val value = (param.baseValue + wave).coerceIn(param.minValue, param.maxValue)
            if (param.target !in hasTarget) {
                hasTarget.add(param.target)
                accum[param.target] = value
            } else {
                // Combine unlimited stacked parameters cleanly
                when (param.target) {
                    ParameterTarget.SCALE_UNIFORM,
                    ParameterTarget.SCALE_X,
                    ParameterTarget.SCALE_Y,
                    ParameterTarget.SCALE_Z -> {
                        accum[param.target] = (accum[param.target] ?: 1f) * value
                    }
                    else -> {
                        accum[param.target] = (accum[param.target] ?: 0f) + value
                    }
                }
            }
            if (param.target == ParameterTarget.SCALE_UNIFORM) {
                touchedScaleUniform[0] = true
            }
        }

        val uniformScale = accum[ParameterTarget.SCALE_UNIFORM] ?: 1f
        val sx = (accum[ParameterTarget.SCALE_X] ?: 1f) * uniformScale
        val sy = (accum[ParameterTarget.SCALE_Y] ?: 1f) * uniformScale
        val sz = (accum[ParameterTarget.SCALE_Z] ?: 1f) * uniformScale

        val rawRotX = (accum[ParameterTarget.ROTATE_X] ?: 0f)
        val rawRotY = (accum[ParameterTarget.ROTATE_Y] ?: 35f) * timeSec * 0.4f
        val rawRotZ = (accum[ParameterTarget.ROTATE_Z] ?: 0f)

        val rawBounceAmp = accum[ParameterTarget.GRAVITY_BOUNCE] ?: 0f
        val bounceY = abs(sin(timeSec * 2.8f)) * rawBounceAmp * 0.45f

        val baseWaveAmp = accum[ParameterTarget.WAVE_AMPLITUDE] ?: 0f
        val baseTwist = accum[ParameterTarget.TWIST_ANGLE] ?: 0f
        val baseRim = accum[ParameterTarget.RIM_INTENSITY] ?: 0.8f
        val baseOrbitSpeed = accum[ParameterTarget.ORBIT_SPEED] ?: 75f
        val baseParticles = (accum[ParameterTarget.PARTICLE_COUNT] ?: 6f).toInt().coerceIn(0, 16)

        // Apply Three-Mode Signature Behavior
        return when (state.mode) {
            AnimationMode.KINEMATIC_KEYFRAME -> {
                // Mode 1: Crisp keyframe step-easing, articulated spin & subtle bounce
                val easedStep = sin(timeSec * 1.4f) * 18f
                EvaluatedRig(
                    rotXDeg = rawRotX + easedStep * 0.35f,
                    rotYDeg = rawRotY + easedStep,
                    rotZDeg = rawRotZ,
                    scaleX = sx,
                    scaleY = sy,
                    scaleZ = sz,
                    waveAmp = baseWaveAmp * 0.35f,
                    waveFreq = accum[ParameterTarget.WAVE_FREQUENCY] ?: 2f,
                    twistDeg = baseTwist * 0.3f,
                    orbitRadius = accum[ParameterTarget.ORBIT_RADIUS] ?: 1.65f,
                    orbitAngleDeg = baseOrbitSpeed * timeSec * 0.5f,
                    specularPow = accum[ParameterTarget.SPECULAR_GLOW] ?: 48f,
                    rimIntensity = baseRim,
                    hueDeg = accum[ParameterTarget.HUE_SHIFT] ?: 190f,
                    wireframeMix = accum[ParameterTarget.WIREFRAME_MIX] ?: 0.3f,
                    bounceY = bounceY,
                    scatterExplode = accum[ParameterTarget.SCATTER_EXPLODE] ?: 0f,
                    lightAzimuthDeg = accum[ParameterTarget.LIGHT_AZIMUTH] ?: 45f,
                    particleCount = baseParticles
                )
            }
            AnimationMode.HARMONIC_PHYSICS -> {
                // Mode 2: Full vertex wave deformation, torsion twist & harmonic bounce
                EvaluatedRig(
                    rotXDeg = rawRotX * 0.8f,
                    rotYDeg = rawRotY * 0.85f,
                    rotZDeg = rawRotZ + sin(timeSec * 1.7f) * 12f,
                    scaleX = sx,
                    scaleY = sy,
                    scaleZ = sz,
                    waveAmp = (baseWaveAmp + 0.14f).coerceAtMost(1.3f),
                    waveFreq = (accum[ParameterTarget.WAVE_FREQUENCY] ?: 2.4f) * 1.25f,
                    twistDeg = baseTwist + sin(timeSec * 1.3f) * 35f,
                    orbitRadius = accum[ParameterTarget.ORBIT_RADIUS] ?: 1.65f,
                    orbitAngleDeg = baseOrbitSpeed * timeSec * 0.65f,
                    specularPow = accum[ParameterTarget.SPECULAR_GLOW] ?: 48f,
                    rimIntensity = baseRim * 1.15f,
                    hueDeg = accum[ParameterTarget.HUE_SHIFT] ?: 270f,
                    wireframeMix = accum[ParameterTarget.WIREFRAME_MIX] ?: 0.45f,
                    bounceY = bounceY + abs(sin(timeSec * 3.4f)) * 0.15f,
                    scatterExplode = accum[ParameterTarget.SCATTER_EXPLODE] ?: 0f,
                    lightAzimuthDeg = accum[ParameterTarget.LIGHT_AZIMUTH] ?: 45f,
                    particleCount = baseParticles
                )
            }
            AnimationMode.AI_REACTIVE_ORBIT -> {
                // Mode 3: Vision-reactive acceleration, pulse rim glow & orbital swarm
                val pulseBoost = 1f + visionSignal * 0.85f
                EvaluatedRig(
                    rotXDeg = rawRotX + visionSignal * 22f,
                    rotYDeg = rawRotY * pulseBoost,
                    rotZDeg = rawRotZ + cos(timeSec * 2.2f) * (10f + visionSignal * 15f),
                    scaleX = sx * (1f + sin(timeSec * 4f) * 0.05f * pulseBoost),
                    scaleY = sy * (1f + sin(timeSec * 4f) * 0.05f * pulseBoost),
                    scaleZ = sz * (1f + sin(timeSec * 4f) * 0.05f * pulseBoost),
                    waveAmp = baseWaveAmp * (0.6f + visionSignal * 0.8f),
                    waveFreq = (accum[ParameterTarget.WAVE_FREQUENCY] ?: 2.2f) * pulseBoost,
                    twistDeg = baseTwist * pulseBoost,
                    orbitRadius = (accum[ParameterTarget.ORBIT_RADIUS] ?: 1.75f) + sin(timeSec * 2f) * 0.25f,
                    orbitAngleDeg = baseOrbitSpeed * timeSec * (0.8f + visionSignal * 0.7f),
                    specularPow = accum[ParameterTarget.SPECULAR_GLOW] ?: 64f,
                    rimIntensity = (baseRim + visionSignal * 0.65f).coerceAtMost(2.2f),
                    hueDeg = ((accum[ParameterTarget.HUE_SHIFT] ?: 180f) + visionSignal * 60f) % 360f,
                    wireframeMix = accum[ParameterTarget.WIREFRAME_MIX] ?: 0.5f,
                    bounceY = bounceY,
                    scatterExplode = (accum[ParameterTarget.SCATTER_EXPLODE] ?: 0f) + visionSignal * 0.08f,
                    lightAzimuthDeg = (accum[ParameterTarget.LIGHT_AZIMUTH] ?: 45f) + timeSec * 25f,
                    particleCount = (baseParticles + state.lastDetectedCount).coerceIn(2, 16)
                )
            }
        }
    }

    private fun evalWave(
        param: AnimationParameter,
        timeSec: Float,
        visionSignal: Float
    ): Float {
        val phaseRad = param.phaseDeg * (PI.toFloat() / 180f)
        val omega = 2f * PI.toFloat() * param.frequencyHz * timeSec + phaseRad
        val norm = when (param.driver) {
            WaveDriver.CONSTANT -> 0f
            WaveDriver.SINE -> sin(omega)
            WaveDriver.COSINE -> cos(omega)
            WaveDriver.TRIANGLE -> {
                val t = ((param.frequencyHz * timeSec + param.phaseDeg / 360f) % 1f + 1f) % 1f
                1f - 4f * abs(t - 0.5f)
            }
            WaveDriver.SAWTOOTH -> {
                val t = ((param.frequencyHz * timeSec + param.phaseDeg / 360f) % 1f + 1f) % 1f
                2f * t - 1f
            }
            WaveDriver.PULSE -> {
                if (sin(omega) >= 0f) 1f else -1f
            }
            WaveDriver.SPRING -> {
                val cycle = (timeSec * param.frequencyHz) % 1f
                exp(-3.5f * cycle) * cos(omega * 3f)
            }
            WaveDriver.VISION_REACTIVE -> {
                sin(omega) * (0.35f + visionSignal)
            }
        }
        return norm * param.amplitude
    }
}
