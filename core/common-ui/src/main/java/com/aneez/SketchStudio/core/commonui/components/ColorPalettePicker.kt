package com.aneez.SketchStudio.core.commonui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp

/**
 * Premium presets for drawing colors.
 */
val PresetColors = listOf(
    Color(0xFF000000), // Black
    Color(0xFF4A4A4A), // Slate Grey
    Color(0xFFED1C24), // Red
    Color(0xFFE67E22), // Orange
    Color(0xFFF1C40F), // Yellow
    Color(0xFF2ECC71), // Green
    Color(0xFF1ABC9C), // Teal
    Color(0xFF3498DB), // Blue
    Color(0xFF9B5DE5), // Purple
    Color(0xFFE84393), // Pink
    Color(0xFFFFFFFF), // White
    Color(0xFFBDC3C7), // Light Grey
    Color(0xFFFF7675), // Soft Red
    Color(0xFFFDCB6E), // Soft Yellow
    Color(0xFF55EFC4), // Soft Green
    Color(0xFF81ECEC), // Soft Teal
    Color(0xFF74B9FF), // Soft Blue
    Color(0xFFA29BFE), // Soft Purple
    Color(0xFFD63031), // Crimson Red
    Color(0xFF2C3E50)  // Deep Midnight
)

/**
 * Grid-based color picker preset widget.
 */
@Composable
fun ColorPalettePicker(
    selectedColor: Int,
    onColorSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        modifier = modifier.padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(PresetColors.size) { index ->
            val color = PresetColors[index]
            val colorArgb = color.toArgb()
            val isSelected = colorArgb == selectedColor

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) Color(0xFF9B5DE5) else Color.Gray.copy(alpha = 0.3f),
                        shape = CircleShape
                    )
                    .clickable { onColorSelected(colorArgb) }
            )
        }
    }
}
