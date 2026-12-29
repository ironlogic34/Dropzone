package com.ironlogic.dropzone.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironlogic.dropzone.ui.components.GlassPanel
import com.ironlogic.dropzone.ui.components.NavigationIsland

enum class AppSection(val label: String) {
    NEARBY("Nearby"),
    TRANSFERS("Transfers"),
    SETTINGS("Settings")
}

data class AppearancePrefs(
    val background: String = "Liquid",
    val palette: String = "Ocean",
    val glass: String = "Auto",
    val density: Float = 0.62f,
    val motion: String = "Smooth",
    val touch: String = "Glow",
    val transition: String = "Slide",
    val splash: String = "Classic",
    val accent: String = "Cyan",
    val cornerRadius: Float = 24f,
    val ambientGlow: Boolean = true,
    val haptics: Boolean = true
) {
    fun save(context: Context) {
        context.getSharedPreferences("dropzone_appearance", Context.MODE_PRIVATE)
            .edit()
            .putString("background", background)
            .putString("palette", palette)
            .putString("glass", glass)
            .putFloat("density", density)
            .putString("motion", motion)
            .putString("touch", touch)
            .putString("transition", transition)
            .putString("splash", splash)
            .putString("accent", accent)
            .putFloat("cornerRadius", cornerRadius)
            .putBoolean("ambientGlow", ambientGlow)
            .putBoolean("haptics", haptics)
            .apply()
    }

    companion object {
        fun load(context: Context): AppearancePrefs {
            val p = context.getSharedPreferences("dropzone_appearance", Context.MODE_PRIVATE)
            return AppearancePrefs(
                background = p.getString("background", "Liquid") ?: "Liquid",
                palette = p.getString("palette", "Ocean") ?: "Ocean",
                glass = p.getString("glass", "Auto") ?: "Auto",
                density = p.getFloat("density", 0.62f),
                motion = p.getString("motion", "Smooth") ?: "Smooth",
                touch = p.getString("touch", "Glow") ?: "Glow",
                transition = p.getString("transition", "Slide") ?: "Slide",
                splash = p.getString("splash", "Classic") ?: "Classic",
                accent = p.getString("accent", "Cyan") ?: "Cyan",
                cornerRadius = p.getFloat("cornerRadius", 24f),
                ambientGlow = p.getBoolean("ambientGlow", true),
                haptics = p.getBoolean("haptics", true)
            )
        }
    }
}

@Composable
fun DropzoneApp() {
    val context = LocalContext.current
    var section by remember { mutableStateOf(AppSection.NEARBY) }
    var prefs by remember { mutableStateOf(AppearancePrefs.load(context)) }
    var selectedFiles by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> selectedFiles = uris }

    val names = selectedFiles.mapIndexed { index, uri ->
        uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Selected file " + (index + 1)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush(prefs))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Header()
            Spacer(Modifier.height(14.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (maxWidth >= 840.dp) {
                    TabletWorkspace(
                        section = section,
                        prefs = prefs,
                        onPrefsChange = {
                            prefs = it
                            it.save(context)
                        },
                        selectedFiles = names,
                        onPickFiles = { picker.launch(arrayOf("*/*")) }
                    )
                } else if (maxWidth >= 600.dp && maxHeight > maxWidth) {
                    TabletPortraitWorkspace(
                        section = section,
                        prefs = prefs,
                        onPrefsChange = {
                            prefs = it
                            it.save(context)
                        },
                        selectedFiles = names,
                        onPickFiles = { picker.launch(arrayOf("*/*")) }
                    )
                } else {
                    PhoneWorkspace(
                        section = section,
                        prefs = prefs,
                        onPrefsChange = {
                            prefs = it
                            it.save(context)
                        },
                        selectedFiles = names,
                        onPickFiles = { picker.launch(arrayOf("*/*")) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            NavigationIsland(selected = section, onSelect = { section = it })
            Spacer(Modifier.height(5.dp))
        }
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 5.dp, start = 3.dp, end = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("Dropzone", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("Your devices. Your files. Direct.", color = Color(0xFFB5C5DA), fontSize = 12.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0x5530D6A0))
                .border(1.dp, Color(0x6630D6A0), CircleShape)
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(7.dp).background(Color(0xFF68E0B0), CircleShape))
            Text("LOCAL-FIRST", color = Color(0xFFB6F2D9), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PhoneWorkspace(
    section: AppSection,
    prefs: AppearancePrefs,
    onPrefsChange: (AppearancePrefs) -> Unit,
    selectedFiles: List<String>,
    onPickFiles: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        when (section) {
            AppSection.NEARBY -> NearbyPhone(selectedFiles, onPickFiles)
            AppSection.TRANSFERS -> TransfersPhone(selectedFiles)
            AppSection.SETTINGS -> {
                SettingsControls(prefs, onPrefsChange)
                AppearancePreview(prefs)
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun NearbyPhone(selectedFiles: List<String>, onPickFiles: () -> Unit) {
    GlassPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.WifiTethering, null, tint = Color(0xFF83D9FF))
            Spacer(Modifier.width(9.dp))
            Text("Nearby devices", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Find devices connected to the same local network.",
            color = Color(0xFFB4C3D8),
            fontSize = 13.sp
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0x442D83A8))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Devices, null, tint = Color(0xFF91DFFF), modifier = Modifier.size(25.dp))
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("No devices discovered", fontWeight = FontWeight.SemiBold)
                Text("Network discovery is the next engine milestone.", color = Color(0xFFB4C3D8), fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onPickFiles,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF347FA4))
        ) {
            Icon(Icons.Outlined.FolderOpen, null)
            Spacer(Modifier.width(8.dp))
            Text("Choose files to send")
        }
        Row(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Info, null, tint = Color(0xFFB4C3D8), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Receive mode will arrive with device discovery", color = Color(0xFFB4C3D8), fontSize = 11.sp)
        }
    }

    GlassPanel {
        Text("Selected files", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        if (selectedFiles.isEmpty()) {
            Text("Choose files above to prepare a local send selection.", color = Color(0xFFB4C3D8), fontSize = 13.sp)
        } else {
            Text(selectedFiles.size.toString() + " file(s) selected", color = Color(0xFF91DFFF), fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(7.dp))
            selectedFiles.take(5).forEach { name ->
                Text("• " + name, color = Color(0xFFDCE7F7), fontSize = 12.sp, modifier = Modifier.padding(vertical = 3.dp))
            }
            if (selectedFiles.size > 5) {
                Text("and " + (selectedFiles.size - 5) + " more", color = Color(0xFFB4C3D8), fontSize = 12.sp)
            }
            Text("Selection only for now. No files are transferred in this build.", color = Color(0xFFF0C987), fontSize = 11.sp)
        }
    }

    GlassPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Lock, null, tint = Color(0xFF8DE4C0))
            Spacer(Modifier.width(9.dp))
            Text("Local-first by design", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "The initial transfer design targets direct device-to-device communication. No cloud upload is part of this starter build.",
            color = Color(0xFFB4C3D8),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun TransfersPhone(selectedFiles: List<String>) {
    GlassPanel {
        Text("Transfer activity", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        Text("Nothing is transferring yet.", color = Color(0xFFB4C3D8), fontSize = 13.sp)
        Spacer(Modifier.height(15.dp))
        EmptyStateRow(
            icon = Icons.Outlined.ArrowForward,
            title = "Outgoing",
            detail = selectedFiles.size.toString() + " file(s) selected on Nearby"
        )
        Spacer(Modifier.height(10.dp))
        EmptyStateRow(
            icon = Icons.Outlined.CheckCircle,
            title = "Completed",
            detail = "Completed transfers will appear here."
        )
    }
    GlassPanel {
        Text("Transfer engine", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            "The interface is in place. Device pairing, chunked transfer, resume, and integrity verification are not implemented yet.",
            color = Color(0xFFB4C3D8),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun EmptyStateRow(icon: ImageVector, title: String, detail: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x331F3550))
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color(0xFF91DFFF))
        Spacer(Modifier.width(11.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(detail, color = Color(0xFFB4C3D8), fontSize = 11.sp)
        }
    }
}

@Composable
private fun TabletPortraitWorkspace(
    section: AppSection,
    prefs: AppearancePrefs,
    onPrefsChange: (AppearancePrefs) -> Unit,
    selectedFiles: List<String>,
    onPickFiles: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1.25f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (section) {
                AppSection.NEARBY -> NearbyPhone(selectedFiles, onPickFiles)
                AppSection.TRANSFERS -> TransfersPhone(selectedFiles)
                AppSection.SETTINGS -> SettingsControls(prefs, onPrefsChange)
            }
        }
        Column(
            modifier = Modifier
                .weight(0.85f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (section) {
                AppSection.NEARBY -> {
                    GlassPanel {
                        Text("Connection panel", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text("No devices discovered", color = Color(0xFF91DFFF), fontWeight = FontWeight.Medium)
                        Text(
                            "Nearby devices and pairing details will appear here when the discovery engine is added.",
                            color = Color(0xFFB4C3D8),
                            fontSize = 12.sp
                        )
                    }
                    GlassPanel {
                        Text("Selected files", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(7.dp))
                        Text(
                            selectedFiles.size.toString() + " file(s) queued for selection",
                            color = Color(0xFF91DFFF),
                            fontSize = 12.sp
                        )
                        selectedFiles.take(8).forEach {
                            Text(it, color = Color(0xFFDCE7F7), fontSize = 11.sp, modifier = Modifier.padding(vertical = 3.dp))
                        }
                    }
                }
                AppSection.TRANSFERS -> {
                    GlassPanel {
                        Text("Transfer details", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text("No active transfer", color = Color(0xFF91DFFF), fontWeight = FontWeight.Medium)
                        Text(
                            "Per-device status, progress, and verification details will appear here.",
                            color = Color(0xFFB4C3D8),
                            fontSize = 12.sp
                        )
                    }
                }
                AppSection.SETTINGS -> AppearancePreview(prefs)
            }
        }
    }
}

@Composable
private fun TabletWorkspace(
    section: AppSection,
    prefs: AppearancePrefs,
    onPrefsChange: (AppearancePrefs) -> Unit,
    selectedFiles: List<String>,
    onPickFiles: () -> Unit
) {
    var leftCollapsed by remember(section) { mutableStateOf(false) }
    var middleCollapsed by remember(section) { mutableStateOf(false) }
    var rightCollapsed by remember(section) { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AdaptivePane(
            title = when (section) {
                AppSection.NEARBY -> "Devices"
                AppSection.TRANSFERS -> "Queue"
                AppSection.SETTINGS -> "Categories"
            },
            icon = Icons.Outlined.Devices,
            collapsed = leftCollapsed,
            onToggle = { leftCollapsed = !leftCollapsed },
            modifier = if (leftCollapsed) Modifier.width(62.dp) else Modifier.weight(0.95f)
        ) {
            when (section) {
                AppSection.NEARBY -> {
                    Text("DISCOVERY", color = Color(0xFF83D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(9.dp))
                    Text("No nearby devices yet", fontWeight = FontWeight.SemiBold)
                    Text("The local discovery service will populate this pane.", color = Color(0xFFB4C3D8), fontSize = 12.sp)
                }
                AppSection.TRANSFERS -> {
                    Text("OUTGOING", color = Color(0xFF83D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(9.dp))
                    Text(selectedFiles.size.toString() + " selected file(s)")
                    Text("Transfer jobs will appear here.", color = Color(0xFFB4C3D8), fontSize = 12.sp)
                }
                AppSection.SETTINGS -> {
                    listOf("Appearance", "Effects", "Navigation", "Performance").forEach {
                        Text(it, modifier = Modifier.padding(vertical = 9.dp), color = Color(0xFFDCE7F7))
                    }
                }
            }
        }

        AdaptivePane(
            title = when (section) {
                AppSection.NEARBY -> "Session"
                AppSection.TRANSFERS -> "Activity"
                AppSection.SETTINGS -> "Controls"
            },
            icon = Icons.Outlined.WifiTethering,
            collapsed = middleCollapsed,
            onToggle = { middleCollapsed = !middleCollapsed },
            modifier = if (middleCollapsed) Modifier.width(62.dp) else Modifier.weight(1.3f)
        ) {
            when (section) {
                AppSection.NEARBY -> {
                    Text("READY TO CONNECT", color = Color(0xFF83D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text("Waiting for a device", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Discovery and pairing are not active in this first UI build.", color = Color(0xFFB4C3D8), fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onPickFiles, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.FolderOpen, null)
                        Spacer(Modifier.width(7.dp))
                        Text("Choose files")
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(selectedFiles.size.toString() + " selected file(s)", color = Color(0xFFB4C3D8), fontSize = 12.sp)
                }
                AppSection.TRANSFERS -> {
                    Text("LIVE ACTIVITY", color = Color(0xFF83D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text("No active sessions", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Progress, speed, and verification status will be shown here.", color = Color(0xFFB4C3D8), fontSize = 12.sp)
                }
                AppSection.SETTINGS -> SettingsControls(prefs, onPrefsChange)
            }
        }

        AdaptivePane(
            title = when (section) {
                AppSection.NEARBY -> "Details"
                AppSection.TRANSFERS -> "Transfer details"
                AppSection.SETTINGS -> "Preview"
            },
            icon = Icons.Outlined.Info,
            collapsed = rightCollapsed,
            onToggle = { rightCollapsed = !rightCollapsed },
            modifier = if (rightCollapsed) Modifier.width(62.dp) else Modifier.weight(1f)
        ) {
            when (section) {
                AppSection.NEARBY -> {
                    Text("DEVICE DETAILS", color = Color(0xFF83D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text("Select a discovered device", fontWeight = FontWeight.SemiBold)
                    Text("Device identity, connection quality, and trust status will live here.", color = Color(0xFFB4C3D8), fontSize = 12.sp)
                }
                AppSection.TRANSFERS -> {
                    Text("TRANSFER DETAILS", color = Color(0xFF83D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text("Nothing selected", fontWeight = FontWeight.SemiBold)
                    Text("Per-file details and chunk progress will live here.", color = Color(0xFFB4C3D8), fontSize = 12.sp)
                }
                AppSection.SETTINGS -> AppearancePreview(prefs)
            }
        }
    }
}

@Composable
private fun AdaptivePane(
    title: String,
    icon: ImageVector,
    collapsed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassPanel(modifier.fillMaxHeight()) {
        if (collapsed) {
            IconButton(onClick = onToggle) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = "Expand " + title)
            }
            Icon(icon, contentDescription = null, tint = Color(0xFF83D9FF), modifier = Modifier.padding(top = 8.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = Color(0xFF83D9FF))
                Spacer(Modifier.width(8.dp))
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onToggle) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Collapse " + title)
                }
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsControls(
    prefs: AppearancePrefs,
    onChange: (AppearancePrefs) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Text("Appearance", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Text("Changes save automatically and apply across the app.", color = Color(0xFFB4C3D8), fontSize = 12.sp)

        ChoiceGroup("Background", listOf("Liquid", "Aurora", "Plain", "AMOLED"), prefs.background) {
            onChange(prefs.copy(background = it))
        }
        ChoiceGroup("Liquid palette", listOf("Theme", "Ocean", "Lava", "Forest", "Candy", "Ink"), prefs.palette) {
            onChange(prefs.copy(palette = it))
        }
        ChoiceGroup("Glass", listOf("Auto", "Full", "Light", "Off"), prefs.glass) {
            onChange(prefs.copy(glass = it))
        }
        Text("Glass intensity", color = Color(0xFFCFD9E8), fontSize = 12.sp)
        Slider(value = prefs.density, onValueChange = { onChange(prefs.copy(density = it)) })
        ChoiceGroup("Accent", listOf("Cyan", "Violet", "Mint", "Amber"), prefs.accent) {
            onChange(prefs.copy(accent = it))
        }
        ChoiceGroup("Motion", listOf("Smooth", "Snappy", "Bouncy", "Minimal"), prefs.motion) {
            onChange(prefs.copy(motion = it))
        }
        ChoiceGroup("Touch response", listOf("Water", "Glow", "Press", "Off"), prefs.touch) {
            onChange(prefs.copy(touch = it))
        }
        ChoiceGroup("Page transition", listOf("Slide", "Fade", "Scale"), prefs.transition) {
            onChange(prefs.copy(transition = it))
        }
        ChoiceGroup("Splash", listOf("Classic", "Minimal", "Off"), prefs.splash) {
            onChange(prefs.copy(splash = it))
        }
        Text("Button corner radius", color = Color(0xFFCFD9E8), fontSize = 12.sp)
        Slider(
            value = prefs.cornerRadius,
            onValueChange = { onChange(prefs.copy(cornerRadius = it)) },
            valueRange = 8f..36f
        )
        PreferenceSwitch("Ambient glow", prefs.ambientGlow) {
            onChange(prefs.copy(ambientGlow = it))
        }
        PreferenceSwitch("Haptic feedback", prefs.haptics) {
            onChange(prefs.copy(haptics = it))
        }
        Text("Plain, AMOLED, Light glass, and Minimal motion are intended as lower-overhead modes.", color = Color(0xFFB4C3D8), fontSize = 11.sp)
    }
}

@Composable
private fun ChoiceGroup(
    title: String,
    choices: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = Color(0xFFCFD9E8), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            choices.forEach { choice ->
                FilterChip(
                    selected = choice == selected,
                    onClick = { onSelect(choice) },
                    label = { Text(choice, fontSize = 11.sp) }
                )
            }
        }
    }
}

@Composable
private fun PreferenceSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), color = Color(0xFFCFD9E8), fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AppearancePreview(prefs: AppearancePrefs) {
    GlassPanel {
        Text("Live preview", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        Text(prefs.background + " · " + prefs.palette, color = Color(0xFF91DFFF), fontSize = 12.sp)
        Text("Glass: " + prefs.glass + " · Motion: " + prefs.motion, color = Color(0xFFB4C3D8), fontSize = 11.sp)
        Spacer(Modifier.height(15.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(prefs.cornerRadius.dp))
                .background(Brush.linearGradient(listOf(accentColor(prefs.accent), Color(0xFF493F83))))
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.FolderOpen, null, tint = Color.White)
            Spacer(Modifier.width(9.dp))
            Column {
                Text("Dropzone surface", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("Accent and shape preview", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun backgroundBrush(prefs: AppearancePrefs): Brush {
    return when (prefs.background) {
        "AMOLED" -> Brush.verticalGradient(listOf(Color.Black, Color(0xFF050505)))
        "Plain" -> Brush.verticalGradient(listOf(Color(0xFF111827), Color(0xFF090F1C)))
        "Aurora" -> Brush.linearGradient(listOf(Color(0xFF101D38), Color(0xFF29335A), Color(0xFF17152F)))
        else -> Brush.linearGradient(listOf(Color(0xFF0B172A), Color(0xFF172D48), Color(0xFF171A35)))
    }
}

private fun accentColor(accent: String): Color {
    return when (accent) {
        "Violet" -> Color(0xFF9C8AFF)
        "Mint" -> Color(0xFF69D7B0)
        "Amber" -> Color(0xFFFFC477)
        else -> Color(0xFF45B6E8)
    }
}
