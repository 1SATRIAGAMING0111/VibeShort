package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.VibeViewModel
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.PrimaryNeon
import com.example.ui.theme.SecondaryNeon
import com.example.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadScreen(
    viewModel: VibeViewModel,
    onUploadComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()

    var isRecording by remember { mutableStateOf(false) }
    var recordingProgress by remember { mutableStateOf(0f) }
    var hasRecordedVideo by remember { mutableStateOf(false) }

    // Editor configurations
    var selectedFilter by remember { mutableStateOf("None") }
    val filters = listOf("None", "Vintage", "Cinematic", "Cyberpunk", "Glow")

    var selectedMusic by remember { mutableStateOf("Tidak Ada Musik") }
    var showMusicDialog by remember { mutableStateOf(false) }
    val musicTracks = listOf(
        "Aura Kartika - Chill Morning Beats",
        "Bobi Jajaki - Adventure awaits us",
        "Chef Kurniawan - ASMR Cooking Vibes",
        "Synthwave Runner - Sunset Cyber",
        "Lofi Rain - Cozy Bedroom"
    )

    // Form inputs
    var captionText by remember { mutableStateOf("") }
    var hashtagText by remember { mutableStateOf("#vibeshort #kreator") }

    // Upload simulation states
    var isUploading by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf(0f) }

    // Simulation of active recording timing
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingProgress = 0f
            while (recordingProgress < 1f && isRecording) {
                delay(100)
                recordingProgress += 0.02f
            }
            if (isRecording) {
                isRecording = false
                hasRecordedVideo = true
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        if (!hasRecordedVideo && !isUploading) {
            // CAMERA RECORDING SIMULATOR
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.DarkGray)
            ) {
                // Gradient simulating camera viewfinder context
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                            )
                        )
                )

                // Top Viewfinder controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { /* Flip camera */ }) {
                        Icon(imageVector = Icons.Default.FlipCameraAndroid, contentDescription = "Flip", tint = White)
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isRecording) Color.Red else Color.Gray)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRecording) "RECORDING" else "VIEWFINDER",
                            color = White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(onClick = { /* Flash switch */ }) {
                        Icon(imageVector = Icons.Default.FlashOn, contentDescription = "Flash", tint = White)
                    }
                }

                // Camera overlay grid / helper
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Camera",
                        tint = White.copy(alpha = 0.15f),
                        modifier = Modifier.size(120.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Simulasi Kamera Aktif",
                        color = White.copy(alpha = 0.4f),
                        fontSize = 13.sp
                    )
                }

                // Recording timeline progress bar
                if (isRecording) {
                    LinearProgressIndicator(
                        progress = { recordingProgress },
                        color = PrimaryNeon,
                        trackColor = Color.LightGray.copy(alpha = 0.3f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 140.dp)
                    )
                }

                // Bottom Record buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 40.dp)
                        .padding(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Gallery Select
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            hasRecordedVideo = true
                        }
                    ) {
                        Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = "Galeri", tint = White)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Galeri", color = White, fontSize = 12.sp)
                    }

                    // Main Shutter / Record Button
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .border(4.dp, Color.White, CircleShape)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) Color.Red else PrimaryNeon)
                            .clickable { isRecording = !isRecording }
                            .testTag("record_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRecording) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White)
                            )
                        }
                    }

                    // Quick Effects / Timer
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { /* Timer select */ }
                    ) {
                        Icon(imageVector = Icons.Default.Timer, contentDescription = "Timer", tint = White)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Waktu", color = White, fontSize = 12.sp)
                    }
                }
            }
        } else if (hasRecordedVideo && !isUploading) {
            // VIDEO EDITOR & SUBMISSION FORM
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { hasRecordedVideo = false }) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = White)
                    }
                    Text(
                        text = "Edit & Upload",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = White
                    )
                    Text(
                        text = "Langkah 2/2",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Split layout: Video simulation thumbnail & Filter tools
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Video Cover box
                    Box(
                        modifier = Modifier
                            .width(130.dp)
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.DarkGray),
                        contentAlignment = Alignment.Center
                    ) {
                        // Apply filter tints using solid colors overlays
                        val overlayColor = when (selectedFilter) {
                            "Vintage" -> Color(0xFFE5A93B).copy(alpha = 0.2f)
                            "Cinematic" -> Color(0xFF3B82E5).copy(alpha = 0.15f)
                            "Cyberpunk" -> Color(0xFFE53BCE).copy(alpha = 0.25f)
                            "Glow" -> Color.White.copy(alpha = 0.2f)
                            else -> Color.Transparent
                        }

                        Icon(
                            imageVector = Icons.Default.PlayCircle,
                            contentDescription = "Preview",
                            tint = White,
                            modifier = Modifier.size(36.dp)
                        )

                        // Filter effect simulator overlay
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(overlayColor)
                        )
                    }

                    // Side controls for Filters & Music
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Music Button selector
                        OutlinedButton(
                            onClick = { showMusicDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SecondaryNeon),
                            border = BorderStroke(1.dp, SecondaryNeon),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(imageVector = Icons.Default.MusicNote, contentDescription = "Music")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = selectedMusic, maxLines = 1, fontSize = 11.sp)
                        }

                        // Sticker Selector placeholder
                        OutlinedButton(
                            onClick = { /* Stickers placeholder */ },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = White),
                            border = BorderStroke(1.dp, Color.Gray),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(imageVector = Icons.Default.AddReaction, contentDescription = "Sticker")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Tambahkan Stiker", fontSize = 12.sp)
                        }

                        // Filters lists
                        Text("Pilih Filter Video:", color = Color.Gray, fontSize = 12.sp)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            filters.forEach { filter ->
                                val isSelected = filter == selectedFilter
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) PrimaryNeon else DarkSurface)
                                        .clickable { selectedFilter = filter }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = filter,
                                        color = if (isSelected) Color.White else Color.Gray,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Caption & Hashtag Input fields
                Text("Bagikan Kreasimu:", color = Color.Gray, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = captionText,
                    onValueChange = { captionText = it },
                    placeholder = { Text("Tulis caption menarik untuk videomu...", color = Color.Gray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = White,
                        unfocusedTextColor = White,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface,
                        focusedBorderColor = PrimaryNeon,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = hashtagText,
                    onValueChange = { hashtagText = it },
                    label = { Text("Hashtags") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = White,
                        unfocusedTextColor = White,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface,
                        focusedBorderColor = SecondaryNeon,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tags_input")
                )

                Spacer(modifier = Modifier.height(30.dp))

                // Main Submit Button
                Button(
                    onClick = {
                        isUploading = true
                        coroutineScope.launch {
                            uploadProgress = 0f
                            while (uploadProgress < 1f) {
                                delay(200)
                                uploadProgress += 0.1f
                            }
                            // Save video inside ViewModel
                            viewModel.uploadVideo(
                                title = captionText,
                                musicTitle = selectedMusic,
                                tags = hashtagText,
                                filterName = selectedFilter
                            )
                            isUploading = false
                            onUploadComplete()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("upload_button")
                ) {
                    Icon(imageVector = Icons.Default.CloudUpload, contentDescription = "Upload", tint = White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Publikasikan Video", color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        } else {
            // UPLOADING PROGRESS VIEW
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    progress = { uploadProgress },
                    color = PrimaryNeon,
                    strokeWidth = 6.dp,
                    trackColor = Color.Gray.copy(alpha = 0.3f),
                    modifier = Modifier.size(90.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Mengunggah Video...",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = White
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "${(uploadProgress * 100).toInt()}% selesai",
                    color = Color.Gray,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                LinearProgressIndicator(
                    progress = { uploadProgress },
                    color = SecondaryNeon,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }

        // Music Selection Dialog
        if (showMusicDialog) {
            AlertDialog(
                onDismissRequest = { showMusicDialog = false },
                title = { Text("Pilih Musik Latar", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        musicTracks.forEach { track ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (track == selectedMusic) PrimaryNeon.copy(alpha = 0.15f) else Color.Transparent)
                                    .clickable {
                                        selectedMusic = track
                                        showMusicDialog = false
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = "Track",
                                    tint = if (track == selectedMusic) PrimaryNeon else Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = track,
                                    color = if (track == selectedMusic) PrimaryNeon else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = if (track == selectedMusic) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showMusicDialog = false }) {
                        Text("Tutup", color = PrimaryNeon)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}
