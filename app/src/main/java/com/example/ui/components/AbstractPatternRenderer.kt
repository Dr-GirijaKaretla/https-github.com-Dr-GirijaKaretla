package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.CoralRed

@Composable
fun AbstractPatternRenderer(
    patternId: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(240.dp)
            .border(2.dp, CyanNeon.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            when (patternId) {
                "set_a_4_shapes" -> {
                    // Draw a 2x2 grid with 4 blue circles
                    val radius = width / 10f
                    val positions = listOf(
                        Offset(width * 0.3f, height * 0.3f),
                        Offset(width * 0.7f, height * 0.3f),
                        Offset(width * 0.3f, height * 0.7f),
                        Offset(width * 0.7f, height * 0.7f)
                    )
                    positions.forEach { center ->
                        drawCircle(
                            color = CyanNeon,
                            radius = radius,
                            center = center,
                            style = Stroke(width = 4f)
                        )
                    }
                }
                "set_b_1_sq_circles" -> {
                    // Draw 1 large outer square and 3 small circles inside/around
                    val rectSize = width * 0.5f
                    val topLeft = Offset((width - rectSize) / 2f, (height - rectSize) / 2f)
                    
                    drawRect(
                        color = EmeraldMint,
                        topLeft = topLeft,
                        size = Size(rectSize, rectSize),
                        style = Stroke(width = 4f)
                    )

                    // 3 small circles
                    val radius = width * 0.05f
                    val circles = listOf(
                        Offset(width * 0.35f, height * 0.5f),
                        Offset(width * 0.65f, height * 0.5f),
                        Offset(width * 0.5f, height * 0.35f)
                    )
                    circles.forEach { center ->
                        drawCircle(
                            color = EmeraldMint,
                            radius = radius,
                            center = center
                        )
                    }
                }
                "neither_3_green_squares" -> {
                    // Draw 3 horizontal green squares
                    val sqlSize = width * 0.15f
                    val y = (height - sqlSize) / 2f
                    val xCoords = listOf(width * 0.2f, width * 0.5f - sqlSize / 2f, width * 0.8f - sqlSize)
                    
                    xCoords.forEach { x ->
                        drawRect(
                            color = EmeraldMint,
                            topLeft = Offset(x, y),
                            size = Size(sqlSize, sqlSize)
                        )
                    }
                }
                "set_b_diff_horizontal" -> {
                    // Draw interlocking chain horizontally
                    val radius = width * 0.12f
                    drawLine(
                        color = Color.White,
                        start = Offset(width * 0.1f, height * 0.5f),
                        end = Offset(width * 0.9f, height * 0.5f),
                        strokeWidth = 3f
                    )

                    // Draw circle
                    drawCircle(
                        color = CyanNeon,
                        radius = radius,
                        center = Offset(width * 0.25f, height * 0.5f),
                        style = Stroke(width = 4f)
                    )

                    // Draw square
                    val sqSize = radius * 1.6f
                    drawRect(
                        color = EmeraldMint,
                        topLeft = Offset(width * 0.5f - sqSize / 2f, height * 0.5f - sqSize / 2f),
                        size = Size(sqSize, sqSize),
                        style = Stroke(width = 4f)
                    )

                    // Draw triangle
                    val path = Path().apply {
                        moveTo(width * 0.75f, height * 0.5f - radius)
                        lineTo(width * 0.75f - radius, height * 0.5f + radius)
                        lineTo(width * 0.75f + radius, height * 0.5f + radius)
                        close()
                    }
                    drawPath(
                        path = path,
                        color = CoralRed,
                        style = Stroke(width = 4f)
                    )
                }
                "set_a_2_striped_circles" -> {
                    // Draw 2 circles with diagonal stripes
                    val radius = width * 0.18f
                    val centers = listOf(
                        Offset(width * 0.35f, height * 0.5f),
                        Offset(width * 0.65f, height * 0.5f)
                    )
                    
                    centers.forEach { center ->
                        // Draw outer circle
                        drawCircle(
                            color = CyanNeon,
                            radius = radius,
                            center = center,
                            style = Stroke(width = 4f)
                        )
                        // Draw diagonal stripes across each circle
                        for (i in -4..4) {
                            val offsetVal = i * (radius / 4f)
                            drawLine(
                                color = CyanNeon.copy(alpha = 0.5f),
                                start = Offset(center.x - radius + offsetVal, center.y + radius),
                                end = Offset(center.x + radius + offsetVal, center.y - radius),
                                strokeWidth = 2f
                            )
                        }
                    }
                }
                else -> {
                    // Default fallback generic pattern: simple polygon mesh
                    val radius = width * 0.15f
                    drawCircle(
                        color = Color.White,
                        radius = radius,
                        center = Offset(width * 0.5f, height * 0.5f),
                        style = Stroke(width = 4f)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.7f),
                        topLeft = Offset(width * 0.4f, height * 0.4f),
                        size = Size(width * 0.2f, height * 0.2f),
                        style = Stroke(width = 2f)
                    )
                }
            }
        }
    }
}
