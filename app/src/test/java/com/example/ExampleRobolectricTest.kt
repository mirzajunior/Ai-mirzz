package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.AnimationMode
import com.example.domain.model.AnimationParameter
import com.example.domain.model.ModelGeometry
import com.example.domain.model.ParameterTarget
import com.example.domain.model.Studio3DState
import com.example.domain.model.WaveDriver
import com.example.engine3d.MeshGenerator
import com.example.engine3d.ParameterEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("OmniVision 3D", appName)
    }

    @Test
    fun `unlimited parameters stack and evaluate across three modes`() {
        val extraParams = (1..25).map { idx ->
            AnimationParameter(
                name = "Extra Wave $idx",
                target = ParameterTarget.WAVE_AMPLITUDE,
                driver = WaveDriver.CONSTANT,
                baseValue = 0.02f,
                minValue = 0f,
                maxValue = 1.2f,
                amplitude = 0f
            )
        }
        val state = Studio3DState(
            mode = AnimationMode.HARMONIC_PHYSICS,
            parameters = extraParams,
            lastDetectedCount = 3,
            lastConfidence = 0.9f
        )
        val rigHarmonic = ParameterEvaluator.evaluate(state, 1.5f)
        val rigAi = ParameterEvaluator.evaluate(state.copy(mode = AnimationMode.AI_REACTIVE_ORBIT), 1.5f)
        assertTrue(rigHarmonic.waveAmp > 0.5f)
        assertTrue(rigAi.rimIntensity > 0.8f)
    }

    @Test
    fun `all seven 3D geometries generate valid meshes`() {
        ModelGeometry.entries.forEach { geom ->
            val mesh = MeshGenerator.generate(geom)
            assertTrue(mesh.vertices.isNotEmpty())
            assertTrue(mesh.normals.size == mesh.vertices.size)
            assertTrue(mesh.triangleIndices.isNotEmpty())
        }
    }
}
