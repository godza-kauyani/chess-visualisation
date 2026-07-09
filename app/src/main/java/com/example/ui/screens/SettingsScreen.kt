package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.SavedSettings
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SavedSettings,
    onSave: (SavedSettings) -> Unit,
    onClearMissed: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var boardTheme by remember(settings.boardTheme) { mutableStateOf(settings.boardTheme) }
    var pieceStyle by remember(settings.pieceStyle) { mutableStateOf(settings.pieceStyle) }
    var showCoordinates by remember(settings.showCoordinates) { mutableStateOf(settings.showCoordinates) }
    var soundEffects by remember(settings.soundEffectsEnabled) { mutableStateOf(settings.soundEffectsEnabled) }
    var ttsSpeed by remember(settings.ttsSpeed) { mutableStateOf(settings.ttsSpeed) }

    fun triggerSave() {
        onSave(
            SavedSettings(
                id = 1,
                boardTheme = boardTheme,
                pieceStyle = pieceStyle,
                showCoordinates = showCoordinates,
                soundEffectsEnabled = soundEffects,
                ttsSpeed = ttsSpeed
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Themes", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- 1. Section: Theme & Styles ---
            Text(
                text = "Board Theme & Appearance",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Select Board Style:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val themes = listOf(
                        Triple("slate", "Elegant Dark (Default)", ElegantDarkPrimary),
                        Triple("classic", "Classic Green (Club)", ClassicPrimary),
                        Triple("wood", "Walnut Wood (Oak)", WoodPrimary),
                        Triple("cosmic", "Cosmic Space (Neon)", CosmicSpaceLight)
                    )

                    themes.forEach { (key, title, color) ->
                        val isSelected = boardTheme == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) color.copy(alpha = 0.15f)
                                    else Color.Transparent
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) color else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    boardTheme = key
                                    triggerSave()
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(color)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Palette, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // --- 2. Section: Board Preferences ---
            Text(
                text = "Board Preferences",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SettingsSuggest, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Show Board Coordinates", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Displays letters a-h and ranks 1-8", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                        Switch(
                            checked = showCoordinates,
                            onCheckedChange = {
                                showCoordinates = it
                                triggerSave()
                            },
                            modifier = Modifier.testTag("coordinates_toggle_switch")
                        )
                    }
                }
            }

            // --- 3. Section: Voice & Sounds ---
            Text(
                text = "Voice Mode & Audio Settings",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Text-to-Speech (TTS)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Reads game coordinates and moves aloud", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                        Switch(
                            checked = soundEffects,
                            onCheckedChange = {
                                soundEffects = it
                                triggerSave()
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Speech Reading Speed:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Slider(
                            value = ttsSpeed,
                            onValueChange = {
                                ttsSpeed = it
                                triggerSave()
                            },
                            valueRange = 0.5f..2.0f,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = String.format("%.1fx", ttsSpeed),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(36.dp)
                        )
                    }
                }
            }

            // --- 4. Section: Spaced Repetition Maintenance ---
            Text(
                text = "Maintenance & Reset",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Clear Missed Exercises", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.error)
                            Text("Resets adaptive learning spaced repetition logs.", fontSize = 11.sp, color = Color.Gray)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onClearMissed,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.align(Alignment.End).testTag("clear_missed_exercises_button")
                    ) {
                        Text("Reset Logs", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
