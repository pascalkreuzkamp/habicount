package com.example.repcount.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil

 @Composable
fun TimerOverlay(
    timerState: TimerState,
    countdownRemainingSeconds: Int,
    timerRemainingSeconds: Float,
    timerTargetSeconds: Int,
    onCancel: () -> Unit
) {
    if (timerState == TimerState.IDLE) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f))
            .clickable(enabled = false) {}, // blocks clicks on the content behind the overlay
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            when (timerState) {
                TimerState.COUNTDOWN -> {
                    Text(
                        text = "$countdownRemainingSeconds",
                        fontSize = 96.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Get ready...",
                        fontSize = 24.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                TimerState.RUNNING -> {
                    TimerProgressIndicator(
                        remainingSeconds = timerRemainingSeconds,
                        targetSeconds = timerTargetSeconds
                    )
                }
                TimerState.FINISHED -> {
                     Text(
                        text = "Done",
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                         color = Color.White.copy(alpha = 0.8f)
                    )
                }
                else -> {}
            }

            Spacer(modifier = Modifier.height(32.dp))

            // No cancel button once the timer has finished
            if (timerState != TimerState.FINISHED) {
                Button(
                    onClick = onCancel,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Clear, contentDescription = "Cancel Timer")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cancel")
                }
            }
        }
    }
}

 @Composable
fun TimerProgressIndicator(
    remainingSeconds: Float,
    targetSeconds: Int,
    size: Dp = 200.dp,
    strokeWidth: Dp = 12.dp,
    foregroundColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = Color.Gray.copy(alpha = 0.5f)
) {
    val progress = remember(remainingSeconds) { (remainingSeconds / targetSeconds).coerceIn(0f, 1f) }
    val animatedProgress = remember { Animatable(1f) }

    LaunchedEffect(progress) {
        // Only animate on value changes to avoid jitter at the end
        if (animatedProgress.targetValue != progress) {
             animatedProgress.animateTo(
                targetValue = progress,
                animationSpec = tween(durationMillis = 150, easing = LinearEasing)
             )
        }
    }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(
                color = backgroundColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = foregroundColor,
                startAngle = -90f,
                sweepAngle = animatedProgress.value * 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
        }
        // Remaining time, rounded up
        Text(
            text = "${ceil(remainingSeconds).toInt()}",
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
         Text(
            text = "s",
            fontSize = 18.sp,
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp)
        )
    }
}