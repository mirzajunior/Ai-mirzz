package com.example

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

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun unlimitedParametersStackAcrossThreeModes() {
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
    fun allSevenGeometriesGenerateValidMeshes() {
        ModelGeometry.entries.forEach { geom ->
            val mesh = MeshGenerator.generate(geom)
            assertTrue(mesh.vertices.isNotEmpty())
            assertEquals(mesh.vertices.size, mesh.normals.size)
            assertTrue(mesh.triangleIndices.isNotEmpty())
        }
    }
}
