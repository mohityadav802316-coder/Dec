package com.peewee.block.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

object AppRadii {
    val field = 12.dp
    val card = 16.dp
    val button = 26.dp
    val pill = 50.dp
}
