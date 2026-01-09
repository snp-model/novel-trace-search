package com.example.novel_trace_search.domain.model

data class TouchPoint(
    val x: Float,
    val y: Float,
    val timestamp: Long
)

enum class GestureState {
    IDLE,
    FIRST_PASS,     // 1回目のなぞり（サイレント）
    WAITING_SECOND, // 1回目終了後、2回目を待機中
    SECOND_PASS,    // 2回目のなぞり（オレンジハイライト）
    CONFIRMED,      // 確定（緑ハイライト）
    CANCELLING      // キャンセル中（横に流れるアニメーション用）
}

sealed class GestureResult {
    object Idle : GestureResult()
    data class StateChanged(val state: GestureState, val points: List<TouchPoint>) : GestureResult()
    data class Confirmed(val points: List<TouchPoint>) : GestureResult()
    object Reset : GestureResult()
}
