package com.example.ecosystem.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun type(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = tracking.sp)

val Typography = Typography(
    headlineLarge = type(34, 40, FontWeight.Bold, -1.1),
    headlineMedium = type(29, 35, FontWeight.Bold, -0.8),
    headlineSmall = type(25, 31, FontWeight.Bold, -0.6),
    titleLarge = type(21, 27, FontWeight.Bold, -0.4),
    titleMedium = type(17, 23, FontWeight.SemiBold, -0.2),
    titleSmall = type(15, 21, FontWeight.SemiBold),
    bodyLarge = type(16, 23, FontWeight.Normal),
    bodyMedium = type(14, 20, FontWeight.Normal),
    bodySmall = type(13, 18, FontWeight.Normal),
    labelLarge = type(15, 20, FontWeight.SemiBold),
    labelMedium = type(13, 18, FontWeight.Medium),
    labelSmall = type(11, 16, FontWeight.Bold, 1.1)
)
