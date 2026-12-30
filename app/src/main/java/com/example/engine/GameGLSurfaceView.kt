package com.example.engine

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.GameScreen

class GameGLSurfaceView(
    context: Context,
    val glRenderer: NaserGLRenderer
) : GLSurfaceView(context) {

    private var lastTouchX = 0f

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(glRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (glRenderer.currentScreen == GameScreen.GARAGE) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> lastTouchX = event.x
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - lastTouchX
                    lastTouchX = event.x
                    glRenderer.garageOrbitOffsetDeg += dx * 0.45f
                }
            }
            return true
        }
        return super.onTouchEvent(event)
    }
}

@Composable
fun Naser3DViewport(
    renderer: NaserGLRenderer,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val glViewHolder = remember { arrayOfNulls<GameGLSurfaceView>(1) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewHolder[0]?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewHolder[0]?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glViewHolder[0]?.onPause()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            GameGLSurfaceView(ctx, renderer).also { glViewHolder[0] = it }
        }
    )
}
