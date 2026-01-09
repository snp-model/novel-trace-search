package com.example.novel_trace_search.presentation.ui.overlay

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.example.novel_trace_search.domain.model.GestureState
import com.example.novel_trace_search.domain.model.TouchPoint

@Composable
fun GestureHighlightView(
    state: GestureState,
    points: List<TouchPoint>,
    onFadeEnd: () -> Unit = {}
) {
    // 1回目はサイレント（非表示）
    if (state == GestureState.IDLE || state == GestureState.FIRST_PASS || state == GestureState.WAITING_SECOND) {
        return
    }

    // パルスアニメーション (800ms周期)
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    // 確定・キャンセル時のアニメーション
    val animScale = remember { Animatable(0.8f) }
    val animAlpha = remember { Animatable(1f) }
    val offsetX = remember { Animatable(0f) }

    LaunchedEffect(state) {
        when (state) {
            GestureState.CONFIRMED -> {
                animScale.animateTo(1.0f, animationSpec = overshootTween())
                kotlinx.coroutines.delay(500)
                animAlpha.animateTo(0f, animationSpec = tween(300))
                onFadeEnd()
            }
            GestureState.CANCELLING -> {
                // 横に流れて消えるアニメーション
                offsetX.animateTo(500f, animationSpec = tween(200))
                animAlpha.animateTo(0f, animationSpec = tween(200))
                onFadeEnd()
            }
            else -> {
                animAlpha.snapTo(1f)
                animScale.snapTo(1f)
                offsetX.snapTo(0f)
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        if (points.size < 2) return@Canvas

        val color = when (state) {
            GestureState.SECOND_PASS -> Color(0xFFFF9800).copy(alpha = 0.6f * animAlpha.value)
            GestureState.CONFIRMED -> Color(0xFF4CAF50).copy(alpha = 0.8f * animAlpha.value)
            GestureState.CANCELLING -> Color(0xFFFF9800).copy(alpha = 0.4f * animAlpha.value)
            else -> Color.Transparent
        }

        // 太さを半分に調整 (50dp -> 24dp, 60dp -> 32dp)
        val baseWidth = if (state == GestureState.CONFIRMED) 32.dp.toPx() else 24.dp.toPx()
        val currentWidth = if (state == GestureState.SECOND_PASS) baseWidth * pulseScale else baseWidth * animScale.value

        translate(left = offsetX.value) {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.forEach { lineTo(it.x, it.y) }
            }

            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = currentWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // 確定時にチェックマークを描画
            if (state == GestureState.CONFIRMED) {
                val center = points[points.size / 2]
                drawCheckmark(center, color, animScale.value)
            }
        }
    }
}

private fun <T> overshootTween() = tween<T>(200, easing = {
    val t = it - 1.0f
    t * t * ((2.0f + 1.0f) * t + 2.0f) + 1.0f
})

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCheckmark(
    center: TouchPoint,
    color: Color,
    scale: Float
) {
    val size = 20.dp.toPx() * scale
    val path = Path().apply {
        moveTo(center.x - size / 2, center.y)
        lineTo(center.x - size / 6, center.y + size / 3)
        lineTo(center.x + size / 2, center.y - size / 3)
    }
    drawPath(path, Color.White.copy(alpha = color.alpha), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
}
