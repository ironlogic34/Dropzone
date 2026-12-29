package com.ironlogic.dropzone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironlogic.dropzone.ui.AppSection

@Composable
fun NavigationIsland(
    selected: AppSection,
    onSelect: (AppSection) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0xE61A2940))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(30.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavigationItem(AppSection.NEARBY, selected, Icons.Outlined.Devices, onSelect)
        NavigationItem(AppSection.TRANSFERS, selected, Icons.Outlined.SwapHoriz, onSelect)
        NavigationItem(AppSection.SETTINGS, selected, Icons.Outlined.Tune, onSelect)
    }
}

@Composable
private fun NavigationItem(
    section: AppSection,
    selected: AppSection,
    icon: ImageVector,
    onSelect: (AppSection) -> Unit
) {
    val isSelected = section == selected
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (isSelected) Color(0xFF315D7D) else Color.Transparent)
            .clickable { onSelect(section) }
            .padding(horizontal = 15.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = section.label,
            tint = if (isSelected) Color.White else Color(0xFFB4C3D8)
        )
        Text(
            text = section.label,
            color = if (isSelected) Color.White else Color(0xFFB4C3D8),
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}
