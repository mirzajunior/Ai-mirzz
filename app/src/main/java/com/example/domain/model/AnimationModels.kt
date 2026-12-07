package com.example.domain.model

import com.squareup.moshi.JsonClass
import java.util.UUID

enum class AnimationMode(val title: String, val subtitle: String, val badge: String) {
    KINEMATIC_KEYFRAME(
        title = "Kinematic Rig",
        subtitle = "Keyframe transform, multi-axis rotation & easing",
        badge = "M1"
    ),
    HARMONIC_PHYSICS(
        title = "Harmonic Wave",
        subtitle = "Vertex sine displacement, torsion twist & gravity bounce",
        badge = "M2"
    ),
    AI_REACTIVE_ORBIT(
        title = "AI-Reactive Orbit",
        subtitle = "Vision-driven motion, satellite nodes & holographic pulse",
        badge = "M3"
    )
}

enum class ModelGeometry(val displayName: String, val polyLabel: String) {
    CYBER_CUBE("Cyber Tesseract", "Subdivided Cube"),
    GEODESIC_SPHERE("Geodesic Core", "Ico-Sphere Grid"),
    TORUS_REACTOR("Torus Reactor", "Parametric Torus"),
    HELIX_MATRIX("Helix Matrix", "Double Twist Ribbon"),
    CRYSTAL_OCTAHEDRON("Crystal Prism", "Faceted Octahedron"),
    MECH_DRONE("Mech Drone Rig", "Multi-Part Articulated"),
    WAVE_TERRAIN("Neural Terrain", "Dynamic 3D Mesh")
}

enum class ParameterTarget(
    val displayName: String,
    val defaultMin: Float,
    val defaultMax: Float,
    val defaultBase: Float,
    val unit: String
) {
    ROTATE_X("Rotation X", -360f, 360f, 18f, "°/s"),
    ROTATE_Y("Rotation Y", -360f, 360f, 42f, "°/s"),
    ROTATE_Z("Rotation Z", -360f, 360f, 8f, "°/s"),
    SCALE_UNIFORM("Uniform Scale", 0.25f, 2.5f, 1.0f, "x"),
    SCALE_X("Stretch X", 0.3f, 2.5f, 1.0f, "x"),
    SCALE_Y("Stretch Y", 0.3f, 2.5f, 1.0f, "x"),
    SCALE_Z("Stretch Z", 0.3f, 2.5f, 1.0f, "x"),
    WAVE_AMPLITUDE("Wave Amplitude", 0f, 1.2f, 0.22f, "m"),
    WAVE_FREQUENCY("Wave Frequency", 0.1f, 12f, 2.4f, "Hz"),
    TWIST_ANGLE("Torsion Twist", -180f, 180f, 35f, "°"),
    ORBIT_RADIUS("Satellite Orbit Radius", 0.8f, 3.5f, 1.7f, "m"),
    ORBIT_SPEED("Satellite Orbit Speed", -360f, 360f, 75f, "°/s"),
    SPECULAR_GLOW("Specular Shininess", 4f, 128f, 48f, "pw"),
    RIM_INTENSITY("Fresnel Rim Glow", 0f, 2.0f, 0.95f, "lum"),
    HUE_SHIFT("Hologram Hue", 0f, 360f, 190f, "°"),
    WIREFRAME_MIX("Wireframe Density", 0f, 1f, 0.35f, "%"),
    GRAVITY_BOUNCE("Elastic Bounce", 0f, 1.5f, 0.35f, "m"),
    SCATTER_EXPLODE("Facet Scatter", 0f, 1.5f, 0f, "m"),
    LIGHT_AZIMUTH("Key Light Angle", 0f, 360f, 45f, "°"),
    PARTICLE_COUNT("Orbit Node Count", 0f, 16f, 6f, "pts")
}

enum class WaveDriver(val label: String) {
    CONSTANT("Constant"),
    SINE("Sine Wave"),
    COSINE("Cosine Wave"),
    TRIANGLE("Triangle"),
    SAWTOOTH("Sawtooth"),
    PULSE("Digital Pulse"),
    SPRING("Elastic Spring"),
    VISION_REACTIVE("Vision AI Reactive")
}

@JsonClass(generateAdapter = true)
data class AnimationParameter(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val target: ParameterTarget,
    val driver: WaveDriver,
    val baseValue: Float,
    val minValue: Float,
    val maxValue: Float,
    val frequencyHz: Float = 1.0f,
    val phaseDeg: Float = 0f,
    val amplitude: Float = 0.25f,
    val enabled: Boolean = true
)

data class Studio3DState(
    val geometry: ModelGeometry = ModelGeometry.TORUS_REACTOR,
    val mode: AnimationMode = AnimationMode.KINEMATIC_KEYFRAME,
    val isPlaying: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val motionSmoothness: Float = 0.85f,
    val timelineTimeSec: Float = 0f,
    val wireframeOverlay: Boolean = true,
    val showGrid: Boolean = true,
    val autoOrbitCamera: Boolean = true,
    val parameters: List<AnimationParameter> = defaultUnlimitedParameters(),
    val lastDetectedLabel: String? = null,
    val lastDetectedCount: Int = 0,
    val lastConfidence: Float = 0f
)

fun defaultUnlimitedParameters(): List<AnimationParameter> = listOf(
    AnimationParameter(
        name = "Primary Spin Y",
        target = ParameterTarget.ROTATE_Y,
        driver = WaveDriver.CONSTANT,
        baseValue = 48f,
        minValue = -360f,
        maxValue = 360f,
        frequencyHz = 1.0f,
        amplitude = 0f
    ),
    AnimationParameter(
        name = "Gyro Tilt X",
        target = ParameterTarget.ROTATE_X,
        driver = WaveDriver.SINE,
        baseValue = 15f,
        minValue = -180f,
        maxValue = 180f,
        frequencyHz = 0.45f,
        amplitude = 28f
    ),
    AnimationParameter(
        name = "Harmonic Pulse Wave",
        target = ParameterTarget.WAVE_AMPLITUDE,
        driver = WaveDriver.SINE,
        baseValue = 0.16f,
        minValue = 0f,
        maxValue = 1.2f,
        frequencyHz = 1.2f,
        amplitude = 0.14f
    ),
    AnimationParameter(
        name = "Torsion Twist Rig",
        target = ParameterTarget.TWIST_ANGLE,
        driver = WaveDriver.COSINE,
        baseValue = 0f,
        minValue = -180f,
        maxValue = 180f,
        frequencyHz = 0.5f,
        amplitude = 45f
    ),
    AnimationParameter(
        name = "AI Vision Rim Glow",
        target = ParameterTarget.RIM_INTENSITY,
        driver = WaveDriver.VISION_REACTIVE,
        baseValue = 0.85f,
        minValue = 0f,
        maxValue = 2.0f,
        frequencyHz = 1.5f,
        amplitude = 0.8f
    ),
    AnimationParameter(
        name = "Satellite Orbit Speed",
        target = ParameterTarget.ORBIT_SPEED,
        driver = WaveDriver.CONSTANT,
        baseValue = 85f,
        minValue = -360f,
        maxValue = 360f,
        frequencyHz = 1.0f,
        amplitude = 0f
    ),
    AnimationParameter(
        name = "Hologram Spectrum",
        target = ParameterTarget.HUE_SHIFT,
        driver = WaveDriver.SAWTOOTH,
        baseValue = 190f,
        minValue = 0f,
        maxValue = 360f,
        frequencyHz = 0.15f,
        amplitude = 90f
    )
)
