package com.example.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Joystick(
    modifier: Modifier = Modifier,
    onDirectionChanged: (Offset) -> Unit
) {
    val maxRadius = 100f
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(120.dp)
            .background(Color.DarkGray.copy(alpha = 0.5f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { },
                    onDragEnd = {
                        dragOffset = Offset.Zero
                        onDirectionChanged(Offset.Zero)
                    },
                    onDragCancel = {
                        dragOffset = Offset.Zero
                        onDirectionChanged(Offset.Zero)
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val newOffset = dragOffset + dragAmount
                    val distance = newOffset.getDistance()
                    
                    if (distance <= maxRadius) {
                        dragOffset = newOffset
                    } else {
                        val angle = atan2(newOffset.y, newOffset.x)
                        dragOffset = Offset(
                            x = cos(angle) * maxRadius,
                            y = sin(angle) * maxRadius
                        )
                    }
                    
                    val normalized = Offset(
                        x = dragOffset.x / maxRadius,
                        y = dragOffset.y / maxRadius
                    )
                    onDirectionChanged(normalized)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(dragOffset.x.toInt(), dragOffset.y.toInt()) }
                .size(40.dp)
                .background(Color.White.copy(alpha = 0.8f), CircleShape)
        )
    }
}
