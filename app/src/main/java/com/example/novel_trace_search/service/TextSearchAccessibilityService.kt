package com.example.novel_trace_search.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.util.Log
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent
import com.example.novel_trace_search.domain.model.GestureResult
import com.example.novel_trace_search.domain.model.GestureState
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class TextSearchAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var overlayManager: OverlayManager
    
    @Inject
    lateinit var searchLauncher: SearchLauncher

    private val gestureDetector = GestureDetector()

    companion object {
        private const val TAG = "TextSearchService"
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "onServiceConnected")

        // サービスの設定をシンプルに保つ
        val info = serviceInfo ?: AccessibilityServiceInfo()
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_VISUAL
        info.flags = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or
                     AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        serviceInfo = info

        // OverlayManager のセットアップ (透明な壁を常駐させる)
        overlayManager.setup(this)
        
        overlayManager.setTouchListener { event ->
            // 全てのタッチをここで拾う
            Log.d(TAG, "Touch from Overlay: action=${event.action}, x=${event.rawX}, y=${event.rawY}")
            handleTouch(event)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {
        overlayManager.updateState(GestureState.IDLE, emptyList())
    }

    private fun handleTouch(event: MotionEvent) {
        val result = gestureDetector.onTouchEvent(event)
        when (result) {
            is GestureResult.StateChanged -> {
                overlayManager.updateState(result.state, result.points)
            }
            is GestureResult.Confirmed -> {
                Log.d(TAG, "Gesture Confirmed!")
                overlayManager.updateState(GestureState.CONFIRMED, result.points)
                searchLauncher.launchSearch("なぞって即検索")
            }
            is GestureResult.Reset -> {
                overlayManager.updateState(GestureState.IDLE, emptyList())
            }
            else -> {}
        }
    }
}
