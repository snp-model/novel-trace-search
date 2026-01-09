package com.example.novel_trace_search.service

import android.view.MotionEvent
import com.example.novel_trace_search.domain.model.GestureResult
import com.example.novel_trace_search.domain.model.GestureState
import com.example.novel_trace_search.domain.model.TouchPoint
import kotlin.math.abs
import kotlin.math.sqrt

class GestureDetector {

    private val touchPoints = mutableListOf<TouchPoint>()
    private var currentState = GestureState.IDLE
    
    // 1回目のなぞり情報
    private var firstPassStartPoint: TouchPoint? = null
    private var firstPassHeight = 0f
    private var lastPassEndTime = 0L

    // 2回目なぞり中の状態フラグ
    private var isAwayFromStart = false

    // 閾値
    private val minVerticalFirstPass = 150f   // 1回目の最小縦移動
    private val horizontalCancelLimit = 200f // 横移動キャンセル (少し遊びを持たせる)
    private val returnThreshold = 120f       // 戻り判定距離 (px)
    private val timeoutMs = 3000L

    fun onTouchEvent(event: MotionEvent): GestureResult {
        val x = event.rawX
        val y = event.rawY
        val currentTime = System.currentTimeMillis()

        return when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                // 3秒タイムアウト
                if (currentState == GestureState.WAITING_SECOND && (currentTime - lastPassEndTime) > timeoutMs) {
                    reset()
                }

                if (currentState == GestureState.IDLE) {
                    currentState = GestureState.FIRST_PASS
                } else if (currentState == GestureState.WAITING_SECOND) {
                    currentState = GestureState.SECOND_PASS
                }
                
                isAwayFromStart = false
                touchPoints.clear()
                val point = TouchPoint(x, y, currentTime)
                touchPoints.add(point)
                
                if (currentState == GestureState.FIRST_PASS) {
                    firstPassStartPoint = point
                }
                
                GestureResult.StateChanged(currentState, touchPoints.toList())
            }

            MotionEvent.ACTION_MOVE -> {
                if (currentState == GestureState.IDLE || currentState == GestureState.WAITING_SECOND) return GestureResult.Idle
                
                touchPoints.add(TouchPoint(x, y, currentTime))
                val start = touchPoints.first()
                val diffX = abs(x - start.x)
                
                // キャンセル判定
                if (diffX > horizontalCancelLimit) {
                    currentState = GestureState.CANCELLING
                    return GestureResult.StateChanged(GestureState.CANCELLING, touchPoints.toList())
                }

                // 2回目なぞり中：往復判定
                if (currentState == GestureState.SECOND_PASS) {
                    val firstStart = firstPassStartPoint
                    if (firstStart != null) {
                        val dist = distance(x, y, firstStart.x, firstStart.y)
                        // 1回目の高さの半分以上離れたら「離れた」とみなす
                        if (!isAwayFromStart && dist > (firstPassHeight * 0.5f).coerceAtLeast(minVerticalFirstPass)) {
                            isAwayFromStart = true
                        }
                    }
                }

                GestureResult.StateChanged(currentState, touchPoints.toList())
            }

            MotionEvent.ACTION_UP -> {
                val result = when (currentState) {
                    GestureState.FIRST_PASS -> {
                        val minY = touchPoints.minOf { it.y }
                        val maxY = touchPoints.maxOf { it.y }
                        firstPassHeight = abs(maxY - minY)
                        if (firstPassHeight > minVerticalFirstPass) {
                            lastPassEndTime = currentTime
                            currentState = GestureState.WAITING_SECOND
                            GestureResult.StateChanged(GestureState.WAITING_SECOND, emptyList())
                        } else {
                            reset()
                            GestureResult.Reset
                        }
                    }
                    GestureState.SECOND_PASS -> {
                        // 指を離した場所が開始地点に近いかチェック
                        val currentDist = firstPassStartPoint?.let { distance(x, y, it.x, it.y) } ?: Float.MAX_VALUE
                        
                        // 「一度離れた実績」があり、かつ「離した場所が開始地点に近い」場合のみ成功
                        if (isAwayFromStart && currentDist < returnThreshold) {
                            currentState = GestureState.CONFIRMED
                            GestureResult.Confirmed(touchPoints.toList())
                        } else {
                            reset()
                            GestureResult.Reset
                        }
                    }
                    else -> {
                        reset()
                        GestureResult.Reset
                    }
                }
                result
            }
            else -> GestureResult.Idle
        }
    }

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        return sqrt((dx * dx + dy * dy).toDouble()).toFloat()
    }

    private fun reset() {
        currentState = GestureState.IDLE
        touchPoints.clear()
        firstPassStartPoint = null
        firstPassHeight = 0f
        isAwayFromStart = false
    }
}
