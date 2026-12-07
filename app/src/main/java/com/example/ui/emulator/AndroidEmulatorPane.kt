package com.example.ui.emulator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AndroidEmulatorPane(
    sourceText: String,
    onSwitchToEditor: () -> Unit
) {
    val spec = remember(sourceText) { parseAndroidUiSpec(sourceText) }
    var darkDeviceTheme by remember { mutableStateOf(false) }
    var selectedNavIdx by remember { mutableIntStateOf(0) }
    var lastDeviceToast by remember { mutableStateOf<String?>(null) }

    val inputValues = remember(sourceText) { mutableStateMapOf<Int, String>() }
    val switchValues = remember(sourceText) { mutableStateMapOf<Int, Boolean>() }

    LaunchedEffect(lastDeviceToast) {
        if (lastDeviceToast != null) {
            delay(2200L)
            lastDeviceToast = null
        }
    }

    if (sourceText.isBlank()) {
        EmptyEmulatorNotice(
            title = "Belum ada kode aplikasi Android",
            description = "Buat layar atau komponen Jetpack Compose melalui tab Pembuat Android, lalu lihat simulasi interaktifnya di emulator ponsel ini.",
            onSwitchToEditor = onSwitchToEditor
        )
        return
    }

    val deviceBg = if (darkDeviceTheme) Color(0xFF071226) else Color(0xFFFFFFFF)
    val deviceSurfaceLow = if (darkDeviceTheme) Color(0xFF0E2042) else Color(0xFFF5F9FF)
    val deviceOnSurface = if (darkDeviceTheme) Color(0xFFF8FAFC) else Color(0xFF0A1A3A)
    val deviceMuted = if (darkDeviceTheme) Color(0xFFBFDBFE) else Color(0xFF3B527A)
    val devicePrimary = if (darkDeviceTheme) Color(0xFF60A5FA) else Color(0xFF0044CC)
    val deviceOutline = if (darkDeviceTheme) Color(0xFF2B4D8C) else Color(0xFFDBEAFE)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Emulator Device Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = !darkDeviceTheme,
                    onClick = { darkDeviceTheme = false },
                    label = { Text("Biru Putih") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.LightMode,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                FilterChip(
                    selected = darkDeviceTheme,
                    onClick = { darkDeviceTheme = true },
                    label = { Text("Gelap") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.DarkMode,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            Text(
                text = "Pratinjau Compose",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Authentic Android Phone Bezel
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = Color(0xFF0B1A38),
            border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .widthIn(max = 355.dp)
                .weight(1f)
                .fillMaxWidth()
                .testTag("android_phone_emulator_frame")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(deviceBg)
            ) {
                // Virtual Android Status Bar with punch-hole camera
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(deviceSurfaceLow)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "09:41",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = deviceOnSurface
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF091326))
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SignalCellularAlt,
                            contentDescription = null,
                            tint = deviceOnSurface,
                            modifier = Modifier.size(13.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = deviceOnSurface,
                            modifier = Modifier.size(13.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.BatteryFull,
                            contentDescription = null,
                            tint = deviceOnSurface,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                // Virtual App TopBar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(devicePrimary)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = spec.screenTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Virtual Phone Screen Content
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (spec.elements.isNotEmpty()) {
                            spec.elements.forEachIndexed { idx, node ->
                                when (node) {
                                    is AndroidUiNode.Heading -> {
                                        Text(
                                            text = node.text,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = deviceOnSurface
                                        )
                                    }
                                    is AndroidUiNode.BodyText -> {
                                        Text(
                                            text = node.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = deviceMuted
                                        )
                                    }
                                    is AndroidUiNode.InputField -> {
                                        val value = inputValues[idx].orEmpty()
                                        OutlinedTextField(
                                            value = value,
                                            onValueChange = { inputValues[idx] = it },
                                            label = { Text(node.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = devicePrimary,
                                                unfocusedBorderColor = deviceOutline,
                                                focusedTextColor = deviceOnSurface,
                                                unfocusedTextColor = deviceOnSurface,
                                                focusedLabelColor = devicePrimary,
                                                unfocusedLabelColor = deviceMuted
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    is AndroidUiNode.ActionButton -> {
                                        if (node.outlined) {
                                            OutlinedButton(
                                                onClick = { lastDeviceToast = "Tombol \"${node.label}\" ditekan" },
                                                border = BorderStroke(1.dp, devicePrimary),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = devicePrimary),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(node.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        } else {
                                            Button(
                                                onClick = { lastDeviceToast = "Tombol \"${node.label}\" ditekan" },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = devicePrimary,
                                                    contentColor = Color.White
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(node.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                    is AndroidUiNode.ToggleSwitch -> {
                                        val checked = switchValues[idx] ?: node.initialChecked
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = node.label,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = deviceOnSurface
                                            )
                                            Switch(
                                                checked = checked,
                                                onCheckedChange = {
                                                    switchValues[idx] = it
                                                    lastDeviceToast = "${node.label}: ${if (it) "Aktif" else "Nonaktif"}"
                                                }
                                            )
                                        }
                                    }
                                    is AndroidUiNode.InfoCard -> {
                                        Card(
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = deviceSurfaceLow),
                                            border = BorderStroke(1.dp, deviceOutline),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = node.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = deviceOnSurface
                                                )
                                                if (node.subtitle.isNotBlank()) {
                                                    Text(
                                                        text = node.subtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = deviceMuted
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Non-UI Kotlin/Gradle summary inside the emulator screen
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = deviceSurfaceLow,
                                border = BorderStroke(1.dp, deviceOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Komponen Kotlin / Android",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = devicePrimary
                                    )
                                    Text(
                                        text = "Kode ini berfokus pada logika arsitektur atau konfigurasi. Komponen yang terdeteksi:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = deviceMuted
                                    )
                                    if (spec.detectedComponents.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            spec.detectedComponents.forEach { name ->
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = devicePrimary.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = name,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = devicePrimary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    TextButton(
                                        onClick = onSwitchToEditor,
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text("Lihat Kode Kotlin", color = devicePrimary)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(52.dp))
                    }

                    if (spec.hasFab) {
                        FloatingActionButton(
                            onClick = { lastDeviceToast = "FAB ditekan" },
                            containerColor = devicePrimary,
                            contentColor = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(14.dp)
                                .size(46.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.Add, contentDescription = "Aksi tambah")
                        }
                    }

                    // Live in-emulator Toast feedback banner
                    androidx.compose.animation.AnimatedVisibility(
                        visible = lastDeviceToast != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp, start = 14.dp, end = 14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0A1A3A),
                            shadowElevation = 4.dp
                        ) {
                            Text(
                                text = lastDeviceToast.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Virtual NavigationBar if present in code
                if (spec.navItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(deviceSurfaceLow)
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        spec.navItems.forEachIndexed { idx, label ->
                            val selected = idx == selectedNavIdx
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                TextButton(
                                    onClick = {
                                        selectedNavIdx = idx
                                        lastDeviceToast = "Tab \"$label\" aktif"
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Rounded.Circle,
                                            contentDescription = null,
                                            tint = if (selected) devicePrimary else deviceMuted,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) devicePrimary else deviceMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Virtual Gesture Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(deviceSurfaceLow)
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(78.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(deviceMuted.copy(alpha = 0.45f))
                    )
                }
            }
        }
    }
}
