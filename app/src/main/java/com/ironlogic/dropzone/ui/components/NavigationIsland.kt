package com.ironlogic.dropzone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
    onSelect: (AppSection) -> Unit,
    labelMode: String = "Selected only",
    markerMode: String = "Pill",
    cornerRadius: Float = 30f,
    glassEnabled: Boolean = true
) {
    val shape = RoundedCornerShape(cornerRadius.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (glassEnabled) Color(0xE61A2940) else Color(0xFF101827))
            .border(1.dp, Color.White.copy(alpha = if (glassEnabled) 0.12f else 0.06f), shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavigationItem(AppSection.NEARBY, selected, Icons.Outlined.Devices, labelMode, markerMode, onSelect)
        NavigationItem(AppSection.TRANSFERS, selected, Icons.Outlined.SwapHoriz, labelMode, markerMode, onSelect)
        NavigationItem(AppSection.SETTINGS, selected, Icons.Outlined.Tune, labelMode, markerMode, onSelect)
    }
}

@Composable
private fun NavigationItem(
    section: AppSection,
    selected: AppSection,
    icon: ImageVector,
    labelMode: String,
    markerMode: String,
    onSelect: (AppSection) -> Unit
) {
    val isSelected = section == selected
    val showLabel = labelMode == "Always" || (labelMode == "Selected only" && isSelected)
    val selectedFill = isSelected && markerMode == "Pill"
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (selectedFill) Color(0xFF315D7D) else Color.Transparent)
            .clickable { onSelect(section) }
            .padding(horizontal = if (showLabel) 14.dp else 16.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = section.label,
                tint = if (isSelected) Color.White else Color(0xFFB4C3D8),
                modifier = Modifier.size(20.dp)
            )
            if (showLabel) {
                Spacer(Modifier.width(7.dp))
                Text(
                    text = section.label,
                    color = if (isSelected) Color.White else Color(0xFFB4C3D8),
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
        if (isSelected) {
            when (markerMode) {
                "Dot" -> {
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.size(4.dp).background(Color(0xFF83D9FF), CircleShape))
                }
                "Line" -> {
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.width(18.dp).height(2.dp).background(Color(0xFF83D9FF), CircleShape))
                }
                "Glow" -> {
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.width(22.dp).height(3.dp).background(Color(0xFF83D9FF).copy(alpha = 0.75f), CircleShape))
                }
            }
        }
    }
}
