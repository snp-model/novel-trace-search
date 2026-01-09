package com.example.novel_trace_search.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.PixelFormat
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.*
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.novel_trace_search.domain.model.GestureState
import com.example.novel_trace_search.domain.model.TouchPoint
import com.example.novel_trace_search.presentation.ui.overlay.GestureHighlightView
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OverlayManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var windowManager: WindowManager? = null
    private var composeView: ComposeView? = null

    private var currentState by mutableStateOf(GestureState.IDLE)
    private var currentPoints by mutableStateOf<List<TouchPoint>>(emptyList())
    private var onTouchListener: ((MotionEvent) -> Unit)? = null

    fun setTouchListener(listener: (MotionEvent) -> Unit) {
        onTouchListener = listener
    }

    fun setup(service: AccessibilityService) {
        if (composeView != null) return
        windowManager = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createOverlay(service)
    }

    fun updateState(state: GestureState, points: List<TouchPoint>) {
        currentState = state
        currentPoints = points
        
        if (state == GestureState.CONFIRMED || state == GestureState.CANCELLING) {
            composeView?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    private fun createOverlay(service: AccessibilityService) {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )

        composeView = ComposeView(service).apply {
            val lifecycleOwner = MyLifecycleOwner()
            lifecycleOwner.performRestore(null)
            lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            
            setContent {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // 重要：ほぼ透明な背景を置くことでタッチイベントを物理的に受け取れるようにする
                        .background(Color.Black.copy(alpha = 0.01f))
                        .pointerInteropFilter {
                            Log.d("OverlayManager", "Touch detected on Overlay! Action: ${it.action}")
                            onTouchListener?.invoke(it)
                            true // 一旦すべて奪う（下のアプリが動かなくなるのが正解）
                        }
                ) {
                    GestureHighlightView(
                        state = currentState,
                        points = currentPoints,
                        onFadeEnd = {
                            currentState = GestureState.IDLE
                        }
                    )
                }
            }
        }

        try {
            windowManager?.addView(composeView, params)
            Log.d("OverlayManager", "Transparent wall overlay added successfully.")
        } catch (e: Exception) {
            Log.e("OverlayManager", "Failed to add overlay", e)
        }
    }

    private class MyLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateRegistryController = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle = lifecycleRegistry
        override val savedStateRegistry: SavedStateRegistry = savedStateRegistryController.savedStateRegistry
        fun handleLifecycleEvent(event: Lifecycle.Event) = lifecycleRegistry.handleLifecycleEvent(event)
        fun performRestore(savedState: android.os.Bundle?) = savedStateRegistryController.performRestore(savedState)
    }
}
