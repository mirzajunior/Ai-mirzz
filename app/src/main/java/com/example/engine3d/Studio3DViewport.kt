package com.example.engine3d

import android.opengl.GLSurfaceView
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.domain.model.Studio3DState

@Composable
fun Studio3DViewport(
    state: Studio3DState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val renderer = remember { OmniGLRenderer() }
    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    LaunchedEffect(state) {
        renderer.studioState = state
    }

    DisposableEffect(Unit) {
        glView.onResume()
        onDispose {
            glView.onPause()
        }
    }

    Box(
        modifier = modifier
            .testTag("studio_3d_viewport")
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    renderer.targetYawDeg += pan.x * 0.35f
                    renderer.targetPitchDeg = (renderer.targetPitchDeg + pan.y * 0.3f).coerceIn(-75f, 75f)
                    renderer.targetZoom = (renderer.targetZoom * zoom).coerceIn(0.45f, 2.5f)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        renderer.targetPitchDeg = 18f
                        renderer.targetYawDeg = -24f
                        renderer.targetZoom = 1.0f
                    }
                )
            }
    ) {
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxSize()
        )
    }
}
