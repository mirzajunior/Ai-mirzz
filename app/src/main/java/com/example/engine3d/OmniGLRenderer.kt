package com.example.engine3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.domain.model.ModelGeometry
import com.example.domain.model.Studio3DState
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class OmniGLRenderer : GLSurfaceView.Renderer {

    @Volatile
    var studioState: Studio3DState = Studio3DState()

    @Volatile
    var targetPitchDeg: Float = 18f

    @Volatile
    var targetYawDeg: Float = -24f

    @Volatile
    var targetZoom: Float = 1.0f

    private var currentPitchDeg: Float = 18f
    private var currentYawDeg: Float = -24f
    private var currentZoom: Float = 1.0f
    private var smoothedRig: EvaluatedRig? = null

    private var program = 0
    private var lineProgram = 0

    private var currentGeometry: ModelGeometry? = null
    private lateinit var mainMesh: MeshBuffers
    private lateinit var satelliteMesh: MeshBuffers
    private lateinit var gridBuffers: GridBuffers

    private val modelMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(16)

    private var lastFrameNs = System.nanoTime()
    private var accumulatedTimeSec = 0f

    private class MeshBuffers(mesh: MeshData) {
        val vertexBuffer: FloatBuffer = ByteBuffer.allocateDirect(mesh.vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(mesh.vertices)
                position(0)
            }
        val normalBuffer: FloatBuffer = ByteBuffer.allocateDirect(mesh.normals.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(mesh.normals)
                position(0)
            }
        val triIndexBuffer: ShortBuffer = ByteBuffer.allocateDirect(mesh.triangleIndices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                put(mesh.triangleIndices)
                position(0)
            }
        val lineIndexBuffer: ShortBuffer = ByteBuffer.allocateDirect(mesh.lineIndices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                put(mesh.lineIndices)
                position(0)
            }
        val triCount = mesh.triangleIndices.size
        val lineCount = mesh.lineIndices.size
    }

    private class GridBuffers {
        val vertexBuffer: FloatBuffer
        val count: Int

        init {
            val coords = ArrayList<Float>()
            val extent = 3.5f
            val step = 0.5f
            var v = -extent
            while (v <= extent + 0.01f) {
                coords.add(-extent); coords.add(-1.25f); coords.add(v)
                coords.add(extent); coords.add(-1.25f); coords.add(v)
                coords.add(v); coords.add(-1.25f); coords.add(-extent)
                coords.add(v); coords.add(-1.25f); coords.add(extent)
                v += step
            }
            count = coords.size / 3
            vertexBuffer = ByteBuffer.allocateDirect(coords.size * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                    put(coords.toFloatArray())
                    position(0)
                }
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.027f, 0.039f, 0.071f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        lineProgram = createProgram(LINE_VERTEX_SHADER, LINE_FRAGMENT_SHADER)

        satelliteMesh = MeshBuffers(MeshGenerator.generate(ModelGeometry.CRYSTAL_OCTAHEDRON))
        gridBuffers = GridBuffers()
        ensureMeshLoaded(studioState.geometry)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / height.coerceAtLeast(1)
        Matrix.perspectiveM(projMatrix, 0, 48f, ratio, 0.2f, 40f)
    }

    private fun damp(current: Float, target: Float, alpha: Float): Float {
        return current + (target - current) * alpha
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val state = studioState
        ensureMeshLoaded(state.geometry)

        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        if (state.isPlaying) {
            accumulatedTimeSec += dt * state.playbackSpeed
        }

        val targetRig = ParameterEvaluator.evaluate(state, accumulatedTimeSec)

        // Frame-rate independent exponential smoothing for ultra-smooth 3D motion
        val responsiveness = (1.0f - state.motionSmoothness.coerceIn(0f, 0.96f)) * 28f + 2.5f
        val rigAlpha = (1.0 - kotlin.math.exp((-responsiveness * dt).toDouble())).toFloat().coerceIn(0.03f, 1f)
        val camAlpha = (1.0 - kotlin.math.exp((-12.0 * dt).toDouble())).toFloat().coerceIn(0.05f, 1f)

        currentPitchDeg = damp(currentPitchDeg, targetPitchDeg, camAlpha)
        currentYawDeg = damp(currentYawDeg, targetYawDeg, camAlpha)
        currentZoom = damp(currentZoom, targetZoom, camAlpha)

        val prev = smoothedRig ?: targetRig
        val rig = EvaluatedRig(
            rotXDeg = damp(prev.rotXDeg, targetRig.rotXDeg, rigAlpha),
            rotYDeg = damp(prev.rotYDeg, targetRig.rotYDeg, rigAlpha),
            rotZDeg = damp(prev.rotZDeg, targetRig.rotZDeg, rigAlpha),
            scaleX = damp(prev.scaleX, targetRig.scaleX, rigAlpha),
            scaleY = damp(prev.scaleY, targetRig.scaleY, rigAlpha),
            scaleZ = damp(prev.scaleZ, targetRig.scaleZ, rigAlpha),
            waveAmp = damp(prev.waveAmp, targetRig.waveAmp, rigAlpha),
            waveFreq = damp(prev.waveFreq, targetRig.waveFreq, rigAlpha),
            twistDeg = damp(prev.twistDeg, targetRig.twistDeg, rigAlpha),
            orbitRadius = damp(prev.orbitRadius, targetRig.orbitRadius, rigAlpha),
            orbitAngleDeg = damp(prev.orbitAngleDeg, targetRig.orbitAngleDeg, rigAlpha),
            specularPow = damp(prev.specularPow, targetRig.specularPow, rigAlpha),
            rimIntensity = damp(prev.rimIntensity, targetRig.rimIntensity, rigAlpha),
            hueDeg = damp(prev.hueDeg, targetRig.hueDeg, rigAlpha),
            wireframeMix = damp(prev.wireframeMix, targetRig.wireframeMix, rigAlpha),
            bounceY = damp(prev.bounceY, targetRig.bounceY, rigAlpha),
            scatterExplode = damp(prev.scatterExplode, targetRig.scatterExplode, rigAlpha),
            lightAzimuthDeg = damp(prev.lightAzimuthDeg, targetRig.lightAzimuthDeg, rigAlpha),
            particleCount = targetRig.particleCount
        )
        smoothedRig = rig

        // Camera Orbit View Matrix with smooth interpolation
        val yaw = if (state.autoOrbitCamera) {
            currentYawDeg + accumulatedTimeSec * 20f
        } else {
            currentYawDeg
        }
        val camDist = (4.6f / currentZoom.coerceIn(0.45f, 2.5f))
        val pitchRad = currentPitchDeg.coerceIn(-75f, 75f) * (PI.toFloat() / 180f)
        val yawRad = yaw * (PI.toFloat() / 180f)
        val eyeX = camDist * cos(pitchRad) * sin(yawRad)
        val eyeY = camDist * sin(pitchRad)
        val eyeZ = camDist * cos(pitchRad) * cos(yawRad)

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)

        // 1. Draw Holographic Floor Grid
        if (state.showGrid) {
            drawGrid()
        }

        // 2. Draw Main Animated 3D Model
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, rig.bounceY, 0f)
        Matrix.rotateM(modelMatrix, 0, rig.rotYDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, rig.rotXDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, rig.rotZDeg, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, rig.scaleX, rig.scaleY, rig.scaleZ)

        drawLitMesh(
            buffers = mainMesh,
            rig = rig,
            timeSec = accumulatedTimeSec,
            eyePos = floatArrayOf(eyeX, eyeY, eyeZ),
            drawWireframe = state.wireframeOverlay || rig.wireframeMix > 0.05f,
            wireAlpha = if (state.wireframeOverlay) maxOf(0.45f, rig.wireframeMix) else rig.wireframeMix
        )

        // 3. Draw Orbiting Satellite Nodes (Mode 3 & Parameter-driven)
        val satCount = rig.particleCount
        if (satCount > 0) {
            for (i in 0 until satCount) {
                val angle = (rig.orbitAngleDeg + i * (360f / satCount)) * (PI.toFloat() / 180f)
                val elev = sin(accumulatedTimeSec * 2f + i) * 0.45f
                val sx = rig.orbitRadius * cos(angle)
                val sz = rig.orbitRadius * sin(angle)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sx, elev + rig.bounceY * 0.5f, sz)
                Matrix.rotateM(modelMatrix, 0, accumulatedTimeSec * 90f + i * 40f, 0f, 1f, 1f)
                Matrix.scaleM(modelMatrix, 0, 0.14f, 0.14f, 0.14f)

                drawLitMesh(
                    buffers = satelliteMesh,
                    rig = rig.copy(
                        waveAmp = 0f,
                        twistDeg = 0f,
                        scatterExplode = 0f,
                        hueDeg = (rig.hueDeg + 95f + i * 18f) % 360f
                    ),
                    timeSec = accumulatedTimeSec,
                    eyePos = floatArrayOf(eyeX, eyeY, eyeZ),
                    drawWireframe = true,
                    wireAlpha = 0.7f
                )
            }
        }
    }

    private fun ensureMeshLoaded(geometry: ModelGeometry) {
        if (currentGeometry != geometry) {
            currentGeometry = geometry
            mainMesh = MeshBuffers(MeshGenerator.generate(geometry))
        }
    }

    private fun drawGrid() {
        GLES20.glUseProgram(lineProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        val vp = FloatArray(16)
        Matrix.multiplyMM(vp, 0, projMatrix, 0, viewMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vp, 0, modelMatrix, 0)

        val mvpHandle = GLES20.glGetUniformLocation(lineProgram, "uMVPMatrix")
        val colorHandle = GLES20.glGetUniformLocation(lineProgram, "uColor")
        val posHandle = GLES20.glGetAttribLocation(lineProgram, "aPosition")

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(colorHandle, 0.0f, 0.85f, 1.0f, 0.22f)
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 0, gridBuffers.vertexBuffer)
        GLES20.glLineWidth(1.5f)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, gridBuffers.count)
        GLES20.glDisableVertexAttribArray(posHandle)
    }

    private fun drawLitMesh(
        buffers: MeshBuffers,
        rig: EvaluatedRig,
        timeSec: Float,
        eyePos: FloatArray,
        drawWireframe: Boolean,
        wireAlpha: Float
    ) {
        val vp = FloatArray(16)
        Matrix.multiplyMM(vp, 0, projMatrix, 0, viewMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vp, 0, modelMatrix, 0)
        Matrix.invertM(normalMatrix, 0, modelMatrix, 0)

        val rgb = hsvToRgb(rig.hueDeg, 0.82f, 0.96f)
        val rimRgb = hsvToRgb((rig.hueDeg + 75f) % 360f, 0.92f, 1.0f)
        val lightAzRad = rig.lightAzimuthDeg * (PI.toFloat() / 180f)
        val lx = cos(lightAzRad) * 2.5f
        val lz = sin(lightAzRad) * 2.5f

        GLES20.glUseProgram(program)

        val posHandle = GLES20.glGetAttribLocation(program, "aPosition")
        val normHandle = GLES20.glGetAttribLocation(program, "aNormal")

        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "uMVPMatrix"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "uModelMatrix"), 1, false, modelMatrix, 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uTime"), timeSec)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uWaveAmp"), rig.waveAmp)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uWaveFreq"), rig.waveFreq)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uTwistRad"), rig.twistDeg * (PI.toFloat() / 180f))
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uScatter"), rig.scatterExplode)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uLightPos"), lx, 2.8f, lz)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uViewPos"), eyePos[0], eyePos[1], eyePos[2])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uBaseColor"), rgb[0], rgb[1], rgb[2])
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uRimColor"), rimRgb[0], rimRgb[1], rimRgb[2])
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uSpecularPow"), rig.specularPow)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uRimIntensity"), rig.rimIntensity)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uWireMode"), 0.0f)

        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 0, buffers.vertexBuffer)
        GLES20.glEnableVertexAttribArray(normHandle)
        GLES20.glVertexAttribPointer(normHandle, 3, GLES20.GL_FLOAT, false, 0, buffers.normalBuffer)

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, buffers.triCount, GLES20.GL_UNSIGNED_SHORT, buffers.triIndexBuffer)

        if (drawWireframe && buffers.lineCount > 0) {
            GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uWireMode"), wireAlpha.coerceIn(0.1f, 1.0f))
            GLES20.glLineWidth(2.0f)
            GLES20.glDrawElements(GLES20.GL_LINES, buffers.lineCount, GLES20.GL_UNSIGNED_SHORT, buffers.lineIndexBuffer)
        }

        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDisableVertexAttribArray(normHandle)
    }

    private fun hsvToRgb(h: Float, s: Float, v: Float): FloatArray {
        val hue = ((h % 360f) + 360f) % 360f
        val c = v * s
        val x = c * (1f - kotlin.math.abs((hue / 60f) % 2f - 1f))
        val m = v - c
        val (r1, g1, b1) = when {
            hue < 60f -> Triple(c, x, 0f)
            hue < 120f -> Triple(x, c, 0f)
            hue < 180f -> Triple(0f, c, x)
            hue < 240f -> Triple(0f, x, c)
            hue < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return floatArrayOf(r1 + m, g1 + m, b1 + m)
    }

    private fun createProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            uniform float uTime;
            uniform float uWaveAmp;
            uniform float uWaveFreq;
            uniform float uTwistRad;
            uniform float uScatter;
            uniform float uWireMode;
            attribute vec4 aPosition;
            attribute vec3 aNormal;
            varying vec3 vWorldPos;
            varying vec3 vNormal;

            void main() {
                vec3 pos = aPosition.xyz;
                // Harmonic 3D wave displacement
                float wave = sin(pos.y * uWaveFreq + uTime * 3.0) * cos(pos.x * uWaveFreq + uTime * 2.1);
                pos += aNormal * (wave * uWaveAmp + uScatter);

                // Torsion twist around Y axis
                float twist = uTwistRad * pos.y;
                float c = cos(twist);
                float s = sin(twist);
                vec3 twistedPos = vec3(pos.x * c - pos.z * s, pos.y, pos.x * s + pos.z * c);
                vec3 twistedNorm = vec3(aNormal.x * c - aNormal.z * s, aNormal.y, aNormal.x * s + aNormal.z * c);

                // Slight outward push in wireframe pass to avoid z-fighting
                twistedPos += twistedNorm * (step(0.01, uWireMode) * 0.008);

                vec4 world = uModelMatrix * vec4(twistedPos, 1.0);
                vWorldPos = world.xyz;
                mat3 normalMat = mat3(
                    uModelMatrix[0].xyz,
                    uModelMatrix[1].xyz,
                    uModelMatrix[2].xyz
                );
                vNormal = normalize(normalMat * twistedNorm);
                gl_Position = uMVPMatrix * vec4(twistedPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uLightPos;
            uniform vec3 uViewPos;
            uniform vec3 uBaseColor;
            uniform vec3 uRimColor;
            uniform float uSpecularPow;
            uniform float uRimIntensity;
            uniform float uWireMode;
            varying vec3 vWorldPos;
            varying vec3 vNormal;

            void main() {
                if (uWireMode > 0.01) {
                    gl_FragColor = vec4(uRimColor, uWireMode);
                    return;
                }
                vec3 norm = normalize(vNormal);
                vec3 lightDir = normalize(uLightPos - vWorldPos);
                vec3 viewDir = normalize(uViewPos - vWorldPos);
                vec3 halfDir = normalize(lightDir + viewDir);

                float diff = max(dot(norm, lightDir), 0.15);
                float spec = pow(max(dot(norm, halfDir), 0.0), uSpecularPow);
                float fresnel = pow(1.0 - max(dot(norm, viewDir), 0.0), 2.5) * uRimIntensity;

                vec3 ambient = uBaseColor * 0.24;
                vec3 color = ambient + uBaseColor * diff * 0.82 + vec3(1.0) * spec * 0.65 + uRimColor * fresnel;
                gl_FragColor = vec4(color, 0.96);
            }
        """

        private const val LINE_VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            attribute vec4 aPosition;
            void main() {
                gl_Position = uMVPMatrix * aPosition;
            }
        """

        private const val LINE_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """
    }
}
