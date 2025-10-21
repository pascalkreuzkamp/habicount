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
    // Zustand nur anzeigen, wenn nicht IDLE
    if (timerState == TimerState.IDLE) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f)) // Halbtransparenter Hintergrund
            .clickable(enabled = false) {}, // Verhindert Klicks auf Elemente dahinter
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
                        text = "Bereit machen...",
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
                        text = "Fertig!",
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                         color = Color.White.copy(alpha = 0.8f)
                    )
                }
                else -> {} // IDLE wird oben behandelt
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Abbrechen-Button (nicht im FINISHED State)
            if (timerState != TimerState.FINISHED) {
                Button(
                    onClick = onCancel,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Clear, contentDescription = "Cancel Timer")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Abbrechen")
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
    val animatedProgress = remember { Animatable(1f) } // Startet voll

    LaunchedEffect(progress) {
        // Animiere nur, wenn sich der Wert ändert (verhindert Ruckeln am Ende)
        if (animatedProgress.targetValue != progress) {
             animatedProgress.animateTo(
                targetValue = progress,
                animationSpec = tween(durationMillis = 150, easing = LinearEasing) // Kurze Animation für flüssige Updates
             )
        }
    }


    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Hintergrundkreis
            drawArc(
                color = backgroundColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
            // Vordergrundkreis (Fortschritt)
            drawArc(
                color = foregroundColor,
                startAngle = -90f,
                sweepAngle = animatedProgress.value * 360f, // animierter Wert
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
        }
        // Zeit in der Mitte anzeigen (aufgerundet)
        Text(
            text = "${ceil(remainingSeconds).toInt()}",
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
         Text(
            text = "Sek.",
            fontSize = 18.sp,
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp) // Unter der Zahl
        )
    }
}