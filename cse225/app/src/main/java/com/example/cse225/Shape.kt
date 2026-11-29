package com.example.myfirstapplication

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val AppShapes = Shapes(

    // Small elements (chips, small buttons)
    small = RoundedCornerShape(8.dp),

    // Medium elements (cards, textfields)
    medium = RoundedCornerShape(16.dp),

    // Large elements (containers, dialogs)
    large = RoundedCornerShape(24.dp)
)