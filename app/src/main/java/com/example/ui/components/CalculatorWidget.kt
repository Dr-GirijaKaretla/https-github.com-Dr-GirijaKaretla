package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun CalculatorWidget(
    expression: String,
    result: String,
    onKeyPress: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(280.dp)
            .border(2.dp, CyanNeon.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .testTag("calculator_container"),
        colors = CardDefaults.cardColors(containerColor = DarkAccentBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            // Calculator Header with close and description
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Practice Calculator",
                    style = MaterialTheme.typography.titleMedium,
                    color = CyanNeon,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("calculator_close")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Calculator",
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Displays
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(DeepSlateBg)
                    .padding(10.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = expression.ifEmpty { "0" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    maxLines = 1,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = result,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
                    color = PureWhite,
                    maxLines = 1,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("calculator_result")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Buttons Pad
            val rows = listOf(
                listOf("C", "⌫", "(", ")"),
                listOf("7", "8", "9", "/"),
                listOf("4", "5", "6", "*"),
                listOf("1", "2", "3", "-"),
                listOf("0", ".", "=", "+")
            )

            rows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { char ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.2f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when (char) {
                                        "C" -> CoralRed.copy(alpha = 0.2f)
                                        "⌫" -> Color.White.copy(alpha = 0.08f)
                                        "=", "+", "-", "*", "/" -> CyanNeon.copy(alpha = 0.2f)
                                        else -> SurfaceSlate
                                    }
                                )
                                .clickable { onKeyPress(char) }
                                .testTag("calc_key_$char"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (char) {
                                    "*" -> "×"
                                    "/" -> "÷"
                                    else -> char
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = when (char) {
                                    "C" -> CoralRed
                                    "=", "+", "-", "*", "/" -> CyanNeon
                                    else -> PureWhite
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
